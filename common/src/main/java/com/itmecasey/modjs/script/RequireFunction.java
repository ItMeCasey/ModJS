package com.itmecasey.modjs.script;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

import java.nio.file.Path;

/**
 * The {@code require} function scripts see. Inside a module it resolves {@code './x'} against that module's folder; the global
 * one resolves against the script that is loading right now, or the script type's folder when nothing is loading.
 */
final class RequireFunction extends BaseFunction {
    private final ScriptManager manager;
    /** The folder relative requires resolve against, or null for "the script that is running now". */
    private final Path baseDir;

    RequireFunction(ScriptManager manager, Path baseDir) {
        this.manager = manager;
        this.baseDir = baseDir;
    }

    @Override
    public String getFunctionName() {
        return "require";
    }

    @Override
    public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
        if (args.length != 1 || !(args[0] instanceof CharSequence)) {
            throw Context.reportRuntimeError("require expects one string, for example require('./lib/util')");
        }
        return manager.require(cx, args[0].toString(), baseDir);
    }
}
