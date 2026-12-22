package com.itmecasey.modjs.network;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import com.itmecasey.modjs.script.ModJSContextFactory;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.Scriptable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The {@code modjs:data} channel carries attacker-controlled payloads (any player to the server, a server to a client).
 * These tests feed {@link NetworkData} the hostile shapes a security test found and assert each fails as a safe script
 * error — never a {@link StackOverflowError} or other {@link Error} thrown into the game.
 */
class NetworkDataTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
    }

    private static Object parse(String json) {
        return ModJSContextFactory.INSTANCE.call(cx -> {
            Scriptable scope = cx.initStandardObjects();
            return NetworkData.parse(cx, scope, json);
        });
    }

    @Test
    void parsesAnOrdinaryPayload() {
        assertNotNull(parse("{\"id\":\"diamond\",\"count\":3,\"tags\":[\"a\",\"b\"]}"));
    }

    @Test
    void rejectsADeeplyNestedPayloadWithoutOverflowing() {
        // Without a depth cap this overflows the parser's stack (an Error, not a RhinoException).
        int depth = NetworkData.MAX_DEPTH + 5_000;
        String json = "[".repeat(depth) + "]".repeat(depth);
        RhinoException e = assertThrows(RhinoException.class, () -> parse(json));
        assertNotNull(e.getMessage());
    }

    @Test
    void rejectsAnOversizedPayloadWithoutParsingIt() {
        String json = "\"" + "a".repeat(NetworkData.MAX_LENGTH) + "\"";
        assertThrows(RhinoException.class, () -> parse(json));
    }

    @Test
    void acceptsAPayloadRightAtTheDepthLimit() {
        int depth = NetworkData.MAX_DEPTH;
        assertDoesNotThrow(() -> parse("[".repeat(depth) + "]".repeat(depth)));
    }

    /** An event whose data access blows the stack, standing in for a hostile payload reaching a handler. */
    private static final class BoomEvent extends EventJS {
        public Object getData() {
            throw new StackOverflowError("simulated deep-payload parse");
        }
    }

    @Test
    void dispatchSwallowsAnErrorThrownByAHandler() throws IOException {
        // A server script reads event.data, which blows up; dispatch must log and drop, not throw into the caller.
        Path file = root.resolve(ScriptType.SERVER.directory).resolve("net.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "NetworkEvents.dataReceived('demo', e => e.data);");
        ScriptManager.of(ScriptType.SERVER).reload();

        assertDoesNotThrow(() -> NetworkData.dispatch("demo", new BoomEvent()));
    }
}
