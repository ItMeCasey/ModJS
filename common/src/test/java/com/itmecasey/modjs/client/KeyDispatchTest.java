package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyDispatchTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        EventGroups.clear(ScriptType.CLIENT);
        KeyDispatch.reset();
    }

    private String run(String script, int... keyActionPairs) throws IOException {
        Path file = root.resolve(ScriptType.CLIENT.directory).resolve("keys.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "global.log = '';\n" + script);
        ScriptManager client = ScriptManager.of(ScriptType.CLIENT);
        client.reload();
        assertTrue(client.errors().isEmpty(), client.errors().toString());
        for (int i = 0; i < keyActionPairs.length; i += 2) {
            KeyDispatch.fire(keyActionPairs[i], keyActionPairs[i + 1]);
        }
        return String.valueOf(client.eval("global.log", "read"));
    }

    private static final int T = 84, CTRL = 341, SHIFT = 340;

    @Test
    void comboFiresOnlyWithExactlyItsModifiers() throws IOException {
        String log = run("ClientEvents.keyPressed('ctrl+t', e => { if (e.action === 1) global.log += 'C'; });"
                + "ClientEvents.keyPressed('t', e => { if (e.action === 1) global.log += 't'; });",
            T, 1, T, 0,                       // T alone: plain handler only
            CTRL, 1, T, 1, T, 0,              // Ctrl+T: both
            SHIFT, 1, T, 1, T, 0, SHIFT, 0,   // Ctrl+Shift+T: plain only, the combo wants exactly ctrl
            CTRL, 0,
            T, 1);                            // modifiers released: plain only
        assertEquals("t" + "tC" + "t" + "t", log); // the plain handler runs before the combo handler
    }

    @Test
    void modifierStateReachesTheEvent() throws IOException {
        String log = run("ClientEvents.keyPressed('t', e => { if (e.action === 1) global.log += (e.ctrl ? 'c' : '-') + (e.shift ? 's' : '-') + e.modifiers + ';'; });",
            T, 1, CTRL, 1, SHIFT, 1, T, 1, SHIFT, 0, CTRL, 0, T, 1);
        assertEquals("--0;cs3;--0;", log);
    }

    @Test
    void aModifierComboFiresWhenTheSecondModifierGoesDown() throws IOException {
        String log = run("ClientEvents.keyPressed('ctrl+shift', e => { if (e.action === 1) global.log += 'x'; });",
            SHIFT, 1, SHIFT, 0, CTRL, 1, SHIFT, 1);
        assertEquals("x", log);
        assertEquals(3, KeyDispatch.modifiers());
        assertFalse(KeyDispatch.modifiersMatch(2));
        KeyDispatch.fire(CTRL, 0);
        KeyDispatch.fire(SHIFT, 0);
        assertEquals(0, KeyDispatch.modifiers());
    }

    @Test
    void keyBindingModifiersAreKeptAndMatchedExactly() {
        KeyBindingEventJS event = new KeyBindingEventJS();
        event.register("pack:open", "ctrl+t", "Open");
        event.register("pack:plain", "t", "Plain");
        assertEquals(84, event.definitions().get(0).defaultKey());
        assertEquals(KeyCodes.CTRL, event.definitions().get(0).modifiers());
        assertEquals(0, event.definitions().get(1).modifiers());
        assertTrue(KeyDispatch.modifiersMatch(0));
        KeyDispatch.fire(CTRL, 1);
        assertTrue(KeyDispatch.modifiersMatch(KeyCodes.CTRL));
        assertFalse(KeyDispatch.modifiersMatch(0));
    }
}
