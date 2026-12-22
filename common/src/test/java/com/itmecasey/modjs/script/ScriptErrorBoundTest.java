package com.itmecasey.modjs.script;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A runtime event handler fed hostile input (for example a {@code NetworkEvents.dataReceived} handler spammed with
 * invalid {@code modjs:data} packets) reports an error on every failure, and those errors are shown to players on join.
 * This asserts the retained list is capped so the spam cannot grow it without bound.
 */
class ScriptErrorBoundTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        ScriptManager.of(ScriptType.SERVER).reload(); // empty folder: clears errors, loads nothing
    }

    @Test
    void errorListStaysBoundedUnderManyFailures() {
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());

        int flood = ScriptManager.MAX_ERRORS * 10 + 7;
        for (int i = 0; i < flood; i++) {
            manager.addError("NetworkEvents.dataReceived: bad payload #" + i);
        }

        assertEquals(ScriptManager.MAX_ERRORS, manager.errors().size());
        // The most recent errors are the ones kept.
        assertEquals("NetworkEvents.dataReceived: bad payload #" + (flood - 1),
            manager.errors().get(manager.errors().size() - 1));
    }
}
