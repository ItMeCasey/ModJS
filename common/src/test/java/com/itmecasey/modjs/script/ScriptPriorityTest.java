package com.itmecasey.modjs.script;

import com.itmecasey.modjs.event.EventGroups;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptPriorityTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
    }

    private void write(String name, String source) throws IOException {
        Path file = root.resolve(ScriptType.SERVER.directory).resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }

    private static final String APPEND = "global.order = global.order + '%s';";

    @Test
    void readsThePriorityLineFromTheLeadingComments() {
        assertEquals(0, ScriptManager.priorityOf("console.log(1);"));
        assertEquals(10, ScriptManager.priorityOf("// priority: 10\nconsole.log(1);"));
        assertEquals(-5, ScriptManager.priorityOf("\n// my script\n//PRIORITY:   -5  \nlet x = 1;"));
        assertEquals(3, ScriptManager.priorityOf("﻿// priority: 3\nlet x = 1;"));
        assertEquals(0, ScriptManager.priorityOf("let x = 1;\n// priority: 10"), "only the leading comments count");
        assertNull(ScriptManager.priorityOf("// priority: high\nlet x = 1;"));
    }

    @Test
    void higherPriorityLoadsFirstAndTiesKeepPathOrder() throws IOException {
        write("a.js", String.format(APPEND, "a"));
        write("b.js", "// priority: 5\n" + String.format(APPEND, "b"));
        write("c.js", "// priority: -1\n" + String.format(APPEND, "c"));
        write("d.js", "// priority: 5\n" + String.format(APPEND, "d"));
        write("e.js", "// priority: 100\n" + String.format(APPEND, "e"));
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.eval("global.order = '';", "reset");
        manager.reload();

        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        assertEquals(5, manager.loadedCount());
        assertEquals("ebdac", String.valueOf(manager.eval("global.order", "read")));
    }

    @Test
    void keysGlobalAndKeyNameHandlersWorkInScripts() throws IOException {
        ScriptManager server = ScriptManager.of(ScriptType.SERVER);
        assertEquals(71, ((Number) server.eval("Keys.code('G')", "keys")).intValue());
        assertEquals("space", String.valueOf(server.eval("Keys.name(32)", "keys")));

        Path file = root.resolve(ScriptType.CLIENT.directory).resolve("keys.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "ClientEvents.keyPressed('g', e => {}); ClientEvents.keyPressed(Keys.code('f5'), e => {});");
        ScriptManager client = ScriptManager.of(ScriptType.CLIENT);
        client.reload();
        assertTrue(client.errors().isEmpty(), client.errors().toString());
        assertEquals(java.util.Set.of("71", "294"), EventGroups.CLIENT.extraIds("keyPressed"));

        Files.writeString(file, "ClientEvents.keyPressed('banana', e => {});");
        client.reload();
        assertEquals(1, client.errors().size(), client.errors().toString());
    }

    @Test
    void aBadPriorityIsReportedAndTheScriptStillLoads() throws IOException {
        write("a.js", "// priority: soon\n" + String.format(APPEND, "a"));
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.eval("global.order = '';", "reset");
        manager.reload();

        assertEquals(1, manager.loadedCount());
        assertEquals(1, manager.errors().size());
        assertTrue(manager.errors().get(0).contains("priority must be a whole number"), manager.errors().toString());
        assertEquals("a", String.valueOf(manager.eval("global.order", "read")));
    }
}
