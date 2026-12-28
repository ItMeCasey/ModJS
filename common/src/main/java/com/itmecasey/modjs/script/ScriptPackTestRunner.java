package com.itmecasey.modjs.script;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.ScriptableObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Runs pack-author self-check scripts in {@code modjs/tests/*.js} via {@code /modjs test}.
 * Scripts receive {@code test(name, fn)} and {@code assert(cond, message)} helpers.
 */
public final class ScriptPackTestRunner {
    public record Result(int passed, int failed, List<String> lines) {
        public boolean ok() {
            return failed == 0;
        }
    }

    private ScriptPackTestRunner() {
    }

    public static Result runAll(Path modjsRoot) {
        Path dir = modjsRoot.resolve("tests");
        if (!Files.isDirectory(dir)) {
            return new Result(0, 0, List.of("No modjs/tests/ folder found. Add *.js test files using test(name, fn) and assert(cond, msg)."));
        }
        List<Path> files;
        try (Stream<Path> stream = Files.walk(dir)) {
            files = stream.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".js"))
                .sorted(Comparator.comparing(Path::toString))
                .toList();
        } catch (IOException e) {
            return new Result(0, 1, List.of("Could not scan modjs/tests/: " + e.getMessage()));
        }
        if (files.isEmpty()) {
            return new Result(0, 0, List.of("modjs/tests/ has no .js files."));
        }
        int[] counts = new int[2];
        List<String> lines = new ArrayList<>();
        Context cx = ModJSContextFactory.INSTANCE.enterContext();
        try {
            ScriptableObject scope = cx.initSafeStandardObjects();
            ScriptableObject.putProperty(scope, "assert", new org.mozilla.javascript.BaseFunction() {
                @Override
                public Object call(Context ctx, org.mozilla.javascript.Scriptable s, org.mozilla.javascript.Scriptable thisObj, Object[] args) {
                    boolean cond = args.length > 0 && Context.toBoolean(args[0]);
                    if (!cond) {
                        String msg = args.length > 1 ? Context.toString(args[1]) : "assertion failed";
                        throw Context.reportRuntimeError(msg);
                    }
                    return org.mozilla.javascript.Undefined.instance;
                }
            });
            ScriptableObject.putProperty(scope, "test", new org.mozilla.javascript.BaseFunction() {
                @Override
                public Object call(Context ctx, org.mozilla.javascript.Scriptable s, org.mozilla.javascript.Scriptable thisObj, Object[] args) {
                    String name = args.length > 0 ? Context.toString(args[0]) : "(unnamed)";
                    if (args.length < 2 || !(args[1] instanceof Function fn)) {
                        counts[1]++;
                        lines.add("FAIL " + name + ": second argument must be a function");
                        return org.mozilla.javascript.Undefined.instance;
                    }
                    try {
                        fn.call(ctx, s, thisObj, new Object[0]);
                        counts[0]++;
                        lines.add("PASS " + name);
                    } catch (Throwable t) {
                        counts[1]++;
                        lines.add("FAIL " + name + ": " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
                    }
                    return org.mozilla.javascript.Undefined.instance;
                }
            });
            for (Path file : files) {
                String rel = dir.relativize(file).toString().replace('\\', '/');
                try {
                    String src = Files.readString(file, StandardCharsets.UTF_8);
                    cx.evaluateString(scope, src, rel, 1, null);
                } catch (Throwable t) {
                    counts[1]++;
                    lines.add("FAIL " + rel + ": " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
                }
            }
        } finally {
            Context.exit();
        }
        lines.add("ModJS tests: " + counts[0] + " passed, " + counts[1] + " failed");
        return new Result(counts[0], counts[1], lines);
    }
}
