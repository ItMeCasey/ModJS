package com.itmecasey.modjs.event;

import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link EventGroup#hasHandlers} is O(1) off a live-handler count; these prove the count stays correct. */
class HasHandlersTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
    }

    private void load(String source) throws IOException {
        Path file = root.resolve("server_scripts/s.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
        ScriptManager.of(ScriptType.SERVER).reload();
        assertTrue(ScriptManager.of(ScriptType.SERVER).errors().isEmpty(), ScriptManager.of(ScriptType.SERVER).errors().toString());
    }

    @Test
    void countStaysCorrectAcrossRegisterOnceOffAndClear() throws IOException {
        assertFalse(EventGroups.SERVER.hasHandlers("alpha"), "no handlers registered yet");
        load("""
            ServerEvents.alpha(e => {});
            ServerEvents.beta.once(e => {});
            const g = e => {};
            ServerEvents.gamma(g);
            ServerEvents.gamma.off(g);
            """);
        assertTrue(EventGroups.SERVER.hasHandlers("alpha"), "a plain handler is live");
        assertTrue(EventGroups.SERVER.hasHandlers("beta"), "a once handler is live until it fires");
        assertFalse(EventGroups.SERVER.hasHandlers("gamma"), "off() removed the only handler");

        // Firing a once handler auto-removes it: the count must drop back to zero.
        EventGroups.SERVER.post("beta", new EventJS());
        assertFalse(EventGroups.SERVER.hasHandlers("beta"), "once handler is gone after firing");
        assertTrue(EventGroups.SERVER.hasHandlers("alpha"), "unrelated handler is untouched");

        // clear(owner) (reload / server stop path) removes every handler of that owner.
        EventGroups.clear(ScriptType.SERVER);
        assertFalse(EventGroups.SERVER.hasHandlers("alpha"), "clear removed all handlers");
    }

    @Test
    void countIsCorrectWithManyIdFilteredHandlers() throws IOException {
        assertFalse(EventGroups.SERVER.hasHandlers("broken"));
        load("""
            for (let i = 0; i < 300; i++) ServerEvents.broken('block:' + i, e => {});
            """);
        // Hundreds of 'broken:id' keys all count under the base event 'broken'.
        assertTrue(EventGroups.SERVER.hasHandlers("broken"), "hundreds of id-filtered handlers register under the base event");
        assertFalse(EventGroups.SERVER.hasHandlers("placed"), "an unrelated event with no handlers is false");

        EventGroups.clear(ScriptType.SERVER);
        assertFalse(EventGroups.SERVER.hasHandlers("broken"), "clear removes every id-filtered handler too");
    }

    @Test
    void offAnExactHandlerLeavesIdFilteredHandlersCounted() throws IOException {
        load("""
            const g = e => {};
            ServerEvents.mixed(g);             // exact handler
            ServerEvents.mixed('stone', e => {}); // id-filtered handler
            ServerEvents.mixed.off(g);         // remove only the exact one
            """);
        assertTrue(EventGroups.SERVER.hasHandlers("mixed"), "the id-filtered handler keeps the base event live");
    }
}
