package com.itmecasey.modjs.script;

import com.itmecasey.modjs.settings.ModSettings;
import org.mozilla.javascript.Callable;
import org.mozilla.javascript.ClassShutter;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.WrapFactory;

import java.util.List;
import java.util.Set;

/**
 * Creates sandboxed Rhino contexts. Scripts run interpreted (no bytecode generation) so they work under
 * Forge's module class loaders, and they can only see classes that pass {@link #isVisible(String)}.
 *
 * <p>It also enforces a per-invocation execution budget: Rhino's instruction observer ({@link #observeInstructionCount})
 * fires every so many bytecode instructions, and once a top-level script call has run past the configured wall-clock
 * limit it throws a {@link ScriptAbortError} to unwind the runaway script. This is an availability guard, not a security
 * boundary — scripts are trusted, like KubeJS — so the default is generous and a normal heavy script is never hit; it only
 * stops a buggy {@code while (true) {}} from pinning the server thread. The budget is anchored at {@link #doTopCall}, the
 * one hook Rhino runs for the outermost script call, so a nested call keeps the parent's budget instead of resetting it.
 */
public final class ModJSContextFactory extends ContextFactory {
    public static final ModJSContextFactory INSTANCE = new ModJSContextFactory();

    /**
     * How many bytecode instructions Rhino runs between budget checks. Small enough that a runaway loop is caught within
     * a few milliseconds of the limit, large enough that the per-check overhead is negligible for ordinary scripts.
     */
    private static final int OBSERVER_THRESHOLD = 100_000;

    /** Per-thread budget of the outermost script call running on this thread. */
    private static final class Budget {
        int depth;
        long startNanos;
    }

    private static final ThreadLocal<Budget> BUDGET = ThreadLocal.withInitial(Budget::new);

    /**
     * A wall-clock limit in milliseconds that overrides the config, for tests that need a short limit without hanging.
     * {@code null} means read the limit from {@link ModSettings}. Set it back to {@code null} to restore normal behavior.
     */
    private static volatile Long limitMillisOverride;

    /** Sets or clears the test-only wall-clock limit override. Pass {@code null} to go back to the configured value. */
    public static void setLimitMillisForTest(Long millis) {
        limitMillisOverride = millis;
    }

    /** The current wall-clock budget in milliseconds, or {@code 0} when the guard is disabled. */
    static long limitMillis() {
        Long override = limitMillisOverride;
        if (override != null) {
            return override;
        }
        int seconds = ModSettings.scriptTimeoutSeconds();
        return seconds <= 0 ? 0L : seconds * 1000L;
    }

    private static final List<String> DENIED_PREFIXES = List.of(
        "java.io.", "java.nio.", "java.net.", "java.lang.reflect.", "java.lang.invoke.", "java.lang.foreign.",
        "java.lang.management.", "java.lang.instrument.", "java.sql.", "java.rmi.", "javax.script.",
        "sun.", "jdk.", "org.mozilla.javascript.", "java.util.concurrent.ThreadPool",
        "net.minecraftforge.fml.loading.", "net.neoforged.fml.loading.", "cpw.mods."
    );

    private static final Set<String> DENIED_CLASSES = Set.of(
        "java.lang.Runtime", "java.lang.ProcessBuilder", "java.lang.Process", "java.lang.ProcessHandle",
        "java.lang.System", "java.lang.Thread", "java.lang.ThreadGroup", "java.lang.ClassLoader", "java.lang.Class",
        "java.lang.Module", "java.lang.ModuleLayer", "java.lang.SecurityManager", "java.lang.StackWalker",
        "com.itmecasey.modjs.script.ScriptManager", "com.itmecasey.modjs.script.ModJSContextFactory"
    );

    private static final java.util.List<java.util.function.UnaryOperator<Object>> WRAP_ADAPTERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static final WrapFactory WRAP_FACTORY = new WrapFactory() {
        {
            setJavaPrimitiveWrap(false);
        }

        @Override
        public Object wrap(Context cx, org.mozilla.javascript.Scriptable scope, Object obj, Class<?> staticType) {
            Object adapted = obj;
            if (adapted != null) {
                for (java.util.function.UnaryOperator<Object> adapter : WRAP_ADAPTERS) {
                    Object replacement = adapter.apply(adapted);
                    if (replacement != null) {
                        adapted = replacement;
                    }
                }
            }
            return super.wrap(cx, scope, adapted, adapted == obj ? staticType : null);
        }

        @Override
        public org.mozilla.javascript.Scriptable wrapAsJavaObject(Context cx, org.mozilla.javascript.Scriptable scope, Object javaObject, Class<?> staticType) {
            com.itmecasey.modjs.script.names.NameMap names = com.itmecasey.modjs.script.names.NameMap.get();
            if (names == null) {
                return super.wrapAsJavaObject(cx, scope, javaObject, staticType);
            }
            return new com.itmecasey.modjs.script.names.MappedJavaObject(names, scope, javaObject, staticType);
        }

        @Override
        public org.mozilla.javascript.Scriptable wrapJavaClass(Context cx, org.mozilla.javascript.Scriptable scope, Class<?> javaClass) {
            return com.itmecasey.modjs.script.names.NameMap.classObject(scope, javaClass);
        }
    };

    private ModJSContextFactory() {
    }

    /**
     * Lets a platform swap Java objects for script-friendly stand-ins before scripts see them. The adapter returns null
     * to leave an object alone. Used where the engine's own classes cannot be inspected safely.
     */
    public static void addWrapAdapter(java.util.function.UnaryOperator<Object> adapter) {
        WRAP_ADAPTERS.add(adapter);
    }

    public static boolean isVisible(String className) {
        if (className.startsWith("jdk.proxy") || className.startsWith("$Proxy")) {
            // Rhino adapts script functions to Java interfaces (Consumer, Command, ...) with dynamic proxies.
            return true;
        }
        if (DENIED_CLASSES.contains(className)) {
            return false;
        }
        for (String prefix : DENIED_PREFIXES) {
            if (className.startsWith(prefix)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected Context makeContext() {
        Context cx = super.makeContext();
        cx.setLanguageVersion(Context.VERSION_ES6);
        cx.setOptimizationLevel(-1);
        // Count instructions so observeInstructionCount can enforce the execution budget (only works interpreted, which we are).
        cx.setInstructionObserverThreshold(OBSERVER_THRESHOLD);
        cx.setWrapFactory(WRAP_FACTORY);
        cx.setClassShutter(new ClassShutter() {
            @Override
            public boolean visibleToScripts(String fullClassName) {
                return isVisible(fullClassName);
            }
        });
        return cx;
    }

    /** Rhino calls this once for the outermost script call on a thread; nested calls do not re-enter it. */
    @Override
    protected Object doTopCall(Callable callable, Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
        Budget budget = BUDGET.get();
        boolean outermost = budget.depth == 0;
        if (outermost) {
            budget.startNanos = System.nanoTime();
        }
        budget.depth++;
        try {
            return super.doTopCall(callable, cx, scope, thisObj, args);
        } finally {
            if (--budget.depth < 0) {
                budget.depth = 0;
            }
        }
    }

    @Override
    protected void observeInstructionCount(Context cx, int instructionCount) {
        Budget budget = BUDGET.get();
        if (budget.depth == 0) {
            return;
        }
        long limit = limitMillis();
        if (limit <= 0) {
            return;
        }
        long elapsed = (System.nanoTime() - budget.startNanos) / 1_000_000L;
        if (elapsed > limit) {
            throw new ScriptAbortError(limit, elapsed);
        }
    }
}
