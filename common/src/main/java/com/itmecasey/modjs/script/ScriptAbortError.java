package com.itmecasey.modjs.script;

/**
 * Thrown to unwind a script that ran past its per-invocation budget (see {@link ModJSContextFactory}). Scripts are a
 * trusted-author model, like KubeJS, so this is not a security cage: it is an availability guard that stops a <em>buggy</em>
 * trusted script — a {@code while (true) {}}, a runaway recursion — from pinning the server thread forever. It extends
 * {@link Error} so a normal {@code try/catch} in a script cannot swallow the abort and keep looping; the engine's own
 * dispatch sites catch {@link Throwable}, log it and drop the handler.
 */
public final class ScriptAbortError extends Error {
    private final long limitMillis;
    private final long elapsedMillis;

    ScriptAbortError(long limitMillis, long elapsedMillis) {
        super("script aborted (timed out after " + elapsedMillis + " ms; limit " + limitMillis + " ms)");
        this.limitMillis = limitMillis;
        this.elapsedMillis = elapsedMillis;
    }

    public long limitMillis() {
        return limitMillis;
    }

    public long elapsedMillis() {
        return elapsedMillis;
    }
}
