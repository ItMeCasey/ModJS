package com.itmecasey.modjs.script;

import com.itmecasey.modjs.event.EventGroups;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptModulesTest {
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

    private ScriptManager load() {
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.eval("global.log = '';", "reset");
        manager.reload();
        return manager;
    }

    private static String log() {
        return String.valueOf(ScriptManager.of(ScriptType.SERVER).eval("global.log", "read"));
    }

    @Test
    void requireReturnsModuleExportsAndRunsEachFileOnce() throws IOException {
        write("lib/util.js", "global.log += 'u'; module.exports = { twice: n => n * 2 };");
        write("a.js", "const u = require('./lib/util'); global.log += u.twice(4);");
        write("b.js", "const u2 = require('lib/util.js'); global.log += u2.twice(5);");
        ScriptManager manager = load();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        assertEquals("u810", log());
        assertEquals(2, manager.loadedCount(), "lib/ files are not run on their own");
    }

    @Test
    void relativePathsResolveAgainstTheRequiringFileAndExportsWorks() throws IOException {
        write("pack/main.js", "const a = require('./sub/a'); global.log += a.name + a.other;");
        write("pack/sub/a.js", "// module\nexports.name = 'a'; exports.other = require('../b').v;");
        write("pack/b.js", "// module\nmodule.exports = { v: 'B' };");
        ScriptManager manager = load();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        assertEquals("aB", log());
        assertEquals(1, manager.loadedCount(), "a.js and b.js are marked as modules");
    }

    @Test
    void modulesCanBeCyclicAndIndexFilesLoad() throws IOException {
        write("lib/x/index.js", "exports.name = 'x'; const y = require('../y'); exports.sawY = y.name;");
        write("lib/y.js", "const x = require('./x'); exports.name = 'y'; exports.sawX = x.name;");
        write("main.js", "const x = require('lib/x'); const y = require('lib/y'); global.log += x.sawY + y.sawX;");
        ScriptManager manager = load();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        assertEquals("yx", log());
    }

    @Test
    void jsonModulesLoadAsObjects() throws IOException {
        write("lib/data.json", "{ \"n\": 3, \"list\": [1, 2] }");
        write("main.js", "const d = require('lib/data'); global.log += d.n + d.list.length;");
        ScriptManager manager = load();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        assertEquals("5", log());
    }

    @Test
    void aMissingModuleAndAnEscapeAreErrors() throws IOException {
        write("a.js", "require('./nope');");
        write("b.js", "require('../../outside');");
        ScriptManager manager = load();
        assertEquals(2, manager.errors().size(), manager.errors().toString());
        assertTrue(manager.errors().get(0).contains("Cannot find module './nope'"), manager.errors().toString());
        assertTrue(manager.errors().get(1).contains("Cannot find module"), manager.errors().toString());
        assertEquals(0, manager.loadedCount());
    }

    @Test
    void aFailingModuleIsReportedWithItsOwnFileAndLine() throws IOException {
        write("lib/bad.js", "let a = 1;\nthrow new Error('boom');");
        write("main.js", "require('lib/bad');");
        ScriptManager manager = load();
        assertEquals(1, manager.errors().size(), manager.errors().toString());
        assertTrue(manager.errors().get(0).contains("boom"), manager.errors().toString());
        assertTrue(manager.errors().get(0).contains("lib/bad.js#2"), manager.errors().toString());
        assertFalse(manager.errors().get(0).isEmpty());
    }

    @Test
    void modulesCanUseEventsOfTheirScriptType() throws IOException {
        write("lib/hook.js", "ServerEvents.recipes(e => e.add(7));");
        write("main.js", "require('lib/hook');");
        ScriptManager manager = load();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        ScriptEngineTest.TestEvent event = new ScriptEngineTest.TestEvent();
        EventGroups.SERVER.post("recipes", event);
        assertEquals(7, event.getValue());
    }

    @Test
    void moduleOnlyFilesAreDetected() {
        assertTrue(ScriptManager.isModuleOnly("lib/a.js", "x"));
        assertTrue(ScriptManager.isModuleOnly("pack/lib/a.js", "x"));
        assertTrue(ScriptManager.isModuleOnly("pack/a.js", "// module\nlet x;"));
        assertTrue(ScriptManager.isModuleOnly("a.js", "\n// priority: 3\n// MODULE\nlet x;"));
        assertFalse(ScriptManager.isModuleOnly("lib.js", "let x;"));
        assertFalse(ScriptManager.isModuleOnly("a.js", "let x;\n// module"));
    }
}
