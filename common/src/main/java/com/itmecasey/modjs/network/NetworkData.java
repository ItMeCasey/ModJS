package com.itmecasey.modjs.network;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import org.mozilla.javascript.Callable;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJSON;
import org.mozilla.javascript.Scriptable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared, hardened handling of the {@code modjs:data} script channel. The payload is untrusted: any player can send a
 * {@code modjs:data} packet to the server, and a server can send one to a connected client, so both the JSON it carries
 * and the script handlers it runs are treated as hostile input here. This logic lives in common so every loader shares
 * one implementation; the only per-loader code is the call that turns a received packet into {@link #dispatch}.
 */
public final class NetworkData {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");

    /** Largest payload string that will be parsed. Real script messages are tiny; this only caps a hostile one. */
    static final int MAX_LENGTH = 512 * 1024;
    /** Deepest nesting that will be parsed. JSON parsing recurses, so a deeper payload could overflow the stack. */
    static final int MAX_DEPTH = 64;

    private static final Callable IDENTITY = (cx, scope, thisObj, args) -> args[1];

    private NetworkData() {
    }

    /**
     * Parses a {@code modjs:data} payload into a script value, rejecting one that is too large or too deeply nested
     * before it can crash the parser. A rejection is reported as a script error (a
     * {@link org.mozilla.javascript.RhinoException}), so the handler that read {@code event.data} fails like any other
     * script error instead of throwing a {@link StackOverflowError} into the game.
     */
    public static Object parse(Context cx, Scriptable scope, String json) {
        if (json == null) {
            return null;
        }
        if (json.length() > MAX_LENGTH) {
            throw Context.reportRuntimeError(
                "modjs: network payload is too large (" + json.length() + " characters, limit " + MAX_LENGTH + ")");
        }
        checkDepth(json);
        return NativeJSON.parse(cx, scope, json, IDENTITY);
    }

    /** Rejects a payload nested deeper than {@link #MAX_DEPTH}, scanning the text once without recursing. */
    private static void checkDepth(String json) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            switch (c) {
                case '"' -> inString = true;
                case '{', '[' -> {
                    depth++;
                    if (depth > MAX_DEPTH) {
                        throw Context.reportRuntimeError(
                            "modjs: network payload is nested too deeply (limit " + MAX_DEPTH + ")");
                    }
                }
                case '}', ']' -> {
                    if (depth > 0) {
                        depth--;
                    }
                }
                default -> {
                }
            }
        }
    }

    /**
     * Posts a received payload to {@code NetworkEvents.dataReceived} handlers, catching anything they throw — a
     * {@link RuntimeException}, and also an {@link Error} such as {@link StackOverflowError} or {@link OutOfMemoryError}
     * that a hostile payload can provoke — so a bad message is logged and dropped instead of propagating into the
     * network thread and dropping the connection.
     */
    public static void dispatch(String channel, EventJS event) {
        try {
            EventGroups.NETWORK.post("dataReceived", channel, event);
        } catch (Throwable t) {
            LOGGER.warn("modjs: dropped a message on channel '{}' because a handler failed", channel, t);
        }
    }
}
