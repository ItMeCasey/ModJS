package com.itmecasey.modjs;

import com.google.gson.JsonObject;
import com.itmecasey.modjs.event.EventProfiler;
import com.itmecasey.modjs.library.PackExporter;
import com.itmecasey.modjs.recipe.RecipeSnippets;
import com.itmecasey.modjs.script.GeneratedTypes;
import com.itmecasey.modjs.script.ScriptPackTestRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

class DevSuperpowersTest {
    @Test
    void eventProfilerTracksAndReports() {
        EventProfiler.reset();
        EventProfiler.stop();
        EventProfiler.record("PlayerEvents.tick", 5_000_000L);
        assertTrue(EventProfiler.top(5).isEmpty());

        EventProfiler.start();
        EventProfiler.record("PlayerEvents.tick", 2_000_000L);
        EventProfiler.record("BlockEvents.broken", 8_000_000L);
        EventProfiler.record("PlayerEvents.tick", 3_000_000L);
        EventProfiler.stop();

        var top = EventProfiler.top(5);
        assertEquals("BlockEvents.broken", top.get(0).key);
        assertEquals(2L, top.get(1).calls());
        assertTrue(EventProfiler.report(5).get(0).contains("top 2"));
    }

    @Test
    void generatedTypesBuildsUnions(@TempDir Path tempDir) throws Exception {
        String dts = GeneratedTypes.buildDts(
            List.of("minecraft:diamond", "minecraft:apple"),
            List.of("minecraft:stone"),
            List.of("minecraft:water"),
            List.of("minecraft:pig"),
            List.of("minecraft:bread")
        );
        assertTrue(dts.contains("type KnownItemId ="));
        assertTrue(dts.contains("\"minecraft:apple\""));
        assertTrue(dts.contains("| (string & {});"));
        Path written = GeneratedTypes.write(tempDir, dts);
        assertTrue(Files.exists(written));
    }

    @Test
    void recipeSnippetsGeneratesAndDumps(@TempDir Path tempDir) throws Exception {
        JsonObject bread = new JsonObject();
        JsonObject result = new JsonObject();
        result.addProperty("id", "minecraft:bread");
        bread.add("result", result);

        Map<String, JsonObject> sources = new LinkedHashMap<>();
        sources.put("minecraft:bread", bread);

        assertEquals("event.remove({ id: 'minecraft:bread' }); // -> minecraft:bread", RecipeSnippets.removeSnippet("minecraft:bread", bread));
        Path out = RecipeSnippets.dumpMod(tempDir, "minecraft", sources);
        assertTrue(Files.readString(out).contains("event.remove({ id: 'minecraft:bread' });"));
        assertEquals(1, RecipeSnippets.forOutput("minecraft:bread", sources, 5).size());
    }

    @Test
    void scriptPackTestRunnerExecutesTests(@TempDir Path tempDir) throws Exception {
        Path testsDir = tempDir.resolve("tests");
        Files.createDirectories(testsDir);
        Files.writeString(testsDir.resolve("sample.js"), """
            test('math works', () => assert(2 + 2 === 4, 'bad math'));
            test('intentional fail', () => assert(false, 'boom'));
            """);
        var res = ScriptPackTestRunner.runAll(tempDir);
        assertEquals(1, res.passed());
        assertEquals(1, res.failed());
        assertFalse(res.ok());
    }

    @Test
    void packExporterCreatesManifestZip(@TempDir Path tempDir) throws Exception {
        Path srv = tempDir.resolve("server_scripts");
        Files.createDirectories(srv);
        Files.writeString(srv.resolve("hello.js"), "console.log('hi');");
        Path zipPath = PackExporter.export(tempDir, "my-pack");
        assertTrue(Files.exists(zipPath));
        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            assertNotNull(zip.getEntry("modjs-pack.json"));
            assertNotNull(zip.getEntry("server_scripts/hello.js"));
        }
    }
}
