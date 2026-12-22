package com.itmecasey.modjs.game;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import com.itmecasey.modjs.script.ModJSContextFactory;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Runtime self test for the script-availability guards that live in {@code common/}: the per-invocation execution budget
 * ({@link ModJSContextFactory}) and the uniform {@link Throwable} catch at every script-dispatch site
 * ({@link com.itmecasey.modjs.event.EventGroup#post} and the other dispatch paths). The guards are covered by unit tests
 * on one build; this posts real events through the running server's {@code ServerEvents} group so each loader confirms the
 * same behavior live: a runaway handler is aborted by the budget, a handler that throws an {@link Error} is caught and
 * dropped, and neither escapes the dispatch or pins the server thread. Paired with
 * {@code run/modjs/server_scripts/selftest_guards.js}, which registers the two handlers.
 */
public final class GuardSelfTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static int failures;

    private GuardSelfTest() {
    }

    /**
     * An event whose {@code boom()} throws a {@link StackOverflowError} — a {@link java.lang.Error}, not a RhinoException —
     * standing in for a handler that blows the stack. It proves the dispatch catches {@link Throwable}, not only exceptions.
     */
    public static final class Boom extends EventJS {
        public Object boom() {
            throw new StackOverflowError("modjs selftest: forced handler error");
        }
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("SELFTEST {} {}", ok ? "PASS" : "FAIL", name);
    }

    static int run() {
        failures = 0;
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);

        check("guards: the selftest_guards.js handlers are registered",
            EventGroups.SERVER.hasHandlers("selftestRunaway") && EventGroups.SERVER.hasHandlers("selftestThrow"));

        // Guard 1: the per-invocation execution budget aborts a runaway handler. A short test-only limit so it aborts in a
        // fraction of a second and the self test never hangs; the budget throws a ScriptAbortError and the dispatch catches it.
        int errorsBeforeRunaway = manager.errors().size();
        boolean runawayEscaped = false;
        long start = System.nanoTime();
        ModJSContextFactory.setLimitMillisForTest(200L);
        try {
            EventGroups.SERVER.post("selftestRunaway", new Boom());
        } catch (Throwable escaped) {
            runawayEscaped = true;
            LOGGER.error("SELFTEST guards: a runaway handler escaped the dispatch", escaped);
        } finally {
            ModJSContextFactory.setLimitMillisForTest(null);
        }
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000L;
        List<String> afterRunaway = manager.errors();
        boolean abortRecorded = afterRunaway.size() > errorsBeforeRunaway
            && afterRunaway.stream().anyMatch(e -> e.contains("selftestRunaway") && e.contains("aborted"));
        check("guards: the execution budget aborts a runaway handler and records a script error", !runawayEscaped && abortRecorded);
        check("guards: the runaway dispatch returned promptly, so the server thread was not pinned", !runawayEscaped && elapsedMillis < 15_000L);

        // Guard 2: a handler that throws an Error (not a RhinoException) is caught by the Throwable catch, logged and dropped.
        int errorsBeforeThrow = manager.errors().size();
        boolean throwEscaped = false;
        try {
            EventGroups.SERVER.post("selftestThrow", new Boom());
        } catch (Throwable escaped) {
            throwEscaped = true;
            LOGGER.error("SELFTEST guards: a throwing handler escaped the dispatch", escaped);
        }
        List<String> afterThrow = manager.errors();
        boolean throwRecorded = afterThrow.size() > errorsBeforeThrow
            && afterThrow.stream().anyMatch(e -> e.contains("selftestThrow") && e.contains("StackOverflowError"));
        check("guards: a handler that throws an Error is caught and recorded on the ScriptManager", !throwEscaped && throwRecorded);

        // Reaching here, on the server thread, after both dispatches returned without escaping, is the proof the server survived.
        check("guards: neither guard let the failure escape the dispatch, so the server thread kept running", !runawayEscaped && !throwEscaped);
        return failures;
    }
}
