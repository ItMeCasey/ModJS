package com.itmecasey.modjs.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.data.DataBuilder;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptBlockModelsTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
    }

    private GeneratedData build(String source) throws IOException {
        Path file = root.resolve(ScriptType.STARTUP.directory).resolve("blocks.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
        ScriptManager.of(ScriptType.STARTUP).reload();
        RegistryManager.collect();
        assertEquals(0, ScriptManager.of(ScriptType.STARTUP).errors().size(), ScriptManager.of(ScriptType.STARTUP).errors().toString());
        GeneratedData assets = new GeneratedData();
        DataBuilder.buildClientAssets(assets);
        return assets;
    }

    private JsonObject json(GeneratedData data, String path) {
        byte[] bytes = data.get("modjs", path);
        assertNotNull(bytes, "missing modjs/" + path);
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private BlockBuilderJS block(String id) {
        return RegistryManager.blocks().stream().filter(b -> b.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void faceTexturesPickTheMostSpecificKey() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('all_six').textures({ top: 'm:block/t', bottom: 'm:block/b', north: 'm:block/n', south: 'm:block/s', east: 'm:block/e', west: 'm:block/w' });
              event.create('sided').textures({ top: 'm:block/t', side: 'm:block/side' }).texture('m:block/fallback');
              event.create('single').texture('m:block/one');
            });
            """);
        JsonObject six = json(assets, "models/block/all_six.json");
        assertEquals("minecraft:block/cube", six.get("parent").getAsString());
        JsonObject textures = six.getAsJsonObject("textures");
        assertEquals("m:block/t", textures.get("up").getAsString());
        assertEquals("m:block/b", textures.get("down").getAsString());
        assertEquals("m:block/n", textures.get("north").getAsString());
        assertEquals("m:block/w", textures.get("west").getAsString());

        // top plus side without a bottom: the bottom falls back to the plain texture
        JsonObject sided = json(assets, "models/block/sided.json");
        assertEquals("minecraft:block/cube", sided.get("parent").getAsString());
        assertEquals("m:block/side", sided.getAsJsonObject("textures").get("east").getAsString());
        assertEquals("m:block/fallback", sided.getAsJsonObject("textures").get("down").getAsString());

        JsonObject single = json(assets, "models/block/single.json");
        assertEquals("minecraft:block/cube_all", single.get("parent").getAsString());
        assertEquals("m:block/one", single.getAsJsonObject("textures").get("all").getAsString());
    }

    @Test
    void modelOptionsChooseTheParent() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('column').textures({ end: 'm:block/end', side: 'm:block/side' });
              event.create('bottomtop').textures({ top: 'm:block/t', bottom: 'm:block/b', side: 'm:block/s' });
              event.create('turning').textures({ top: 'm:block/t', bottom: 'm:block/b', side: 'm:block/s', front: 'm:block/f' }).model('orientable');
              event.create('custom').model('modjs:block/custom_model').texture('m:block/p');
            });
            """);
        assertEquals("minecraft:block/cube_column", json(assets, "models/block/column.json").get("parent").getAsString());
        assertEquals("m:block/end", json(assets, "models/block/column.json").getAsJsonObject("textures").get("end").getAsString());
        assertEquals("minecraft:block/cube_bottom_top", json(assets, "models/block/bottomtop.json").get("parent").getAsString());

        JsonObject turning = json(assets, "models/block/turning.json");
        assertEquals("minecraft:block/orientable_with_bottom", turning.get("parent").getAsString());
        assertEquals("m:block/f", turning.getAsJsonObject("textures").get("front").getAsString());
        JsonObject variants = json(assets, "blockstates/turning.json").getAsJsonObject("variants");
        assertEquals(4, variants.size());
        assertFalse(variants.getAsJsonObject("facing=north").has("y"));
        assertEquals(90, variants.getAsJsonObject("facing=east").get("y").getAsInt());
        assertEquals(180, variants.getAsJsonObject("facing=south").get("y").getAsInt());
        assertEquals(270, variants.getAsJsonObject("facing=west").get("y").getAsInt());
        assertTrue(block("turning").isOrientable());

        // a script-supplied model is only referenced, no model file is generated for it
        assertEquals("modjs:block/custom_model", json(assets, "blockstates/custom.json").getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
        assertNull(assets.get("modjs", "models/block/custom.json"));
    }

    @Test
    void inventoryDefinesSlotsValuesAndCallbacks() throws IOException {
        build("""
            StartupEvents.registry('block', event => {
              event.create('machine').inventory({ slots: [{ x: 56, y: 17 }, { x: 116, y: 35 }], stackLimit: 16, values: ['progress', 'max'] })
                .onTick(5, be => {}).onButton((id, be, player) => {}).screen(s => { s.size(180, 170); s.bar({ value: 'progress', max: 'max', x: 80, y: 35, width: 24, height: 6, color: 0x3fdc5a }); s.button('Go', { id: 'go', x: 10, y: 20 }); });
              event.create('row').inventory({ slots: 5 });
              event.create('plain');
              event.create('marker').entity();
            });
            """);
        BlockBuilderJS machine = block("machine");
        assertTrue(machine.hasEntity());
        assertTrue(machine.hasScriptInventory());
        assertEquals(2, machine.slotCount());
        assertEquals(56, machine.slotPositions().get(0)[0]);
        assertEquals(35, machine.slotPositions().get(1)[1]);
        assertEquals(16, machine.stackLimit());
        assertEquals(java.util.List.of("progress", "max"), machine.valueNames());
        assertEquals(5, machine.tickInterval());
        assertNotNull(machine.tickFunction());
        assertNotNull(machine.buttonFunction());
        com.itmecasey.modjs.client.TitleScreenConfig screen = machine.screenConfig();
        assertEquals(180, screen.panelWidth());
        assertEquals(1, screen.bars().size());
        assertEquals("progress", screen.bars().get(0).value());
        assertEquals("go", screen.buttons().get(0).id());

        assertEquals(5, block("row").slotCount());
        assertEquals(44, block("row").slotPositions().get(0)[0]);
        assertEquals(44 + 4 * 18, block("row").slotPositions().get(4)[0]);
        assertFalse(block("plain").hasEntity());
        assertTrue(block("marker").hasEntity());
        assertFalse(block("marker").hasScriptInventory());
    }

    @Test
    void badOptionsAreRefused() throws IOException {
        Path file = root.resolve(ScriptType.STARTUP.directory).resolve("bad.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, """
            StartupEvents.registry('block', event => {
              event.create('a').textures({ roof: 'x:y' });
              event.create('b').model('sphere');
              event.create('c').inventory({ slots: 99 });
            });
            """);
        ScriptManager.of(ScriptType.STARTUP).reload();
        RegistryManager.collect();
        String errors = ScriptManager.of(ScriptType.STARTUP).errors().toString();
        assertTrue(errors.contains("Unknown texture face 'roof'") || errors.contains("roof"), errors);
    }

    @Test
    void aModelOrBlockstateFileFromThePackWinsOverTheGeneratedOne() throws IOException {
        Path models = root.resolve("assets/modjs/models/block");
        Files.createDirectories(models);
        Files.writeString(models.resolve("belt.json"), "{\"parent\":\"minecraft:block/block\",\"textures\":{\"own\":\"m:block/mine\"}}");
        Path states = root.resolve("assets/modjs/blockstates");
        Files.createDirectories(states);
        Files.writeString(states.resolve("fixed.json"), "{\"variants\":{\"\":{\"model\":\"modjs:block/elsewhere\"}}}");
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('belt').textures({ top: 'm:block/t', side: 'm:block/s', front: 'm:block/f', bottom: 'm:block/b' }).model('orientable');
              event.create('plain').texture('m:block/p');
              event.create('fixed').texture('m:block/p');
            });
            """);
        // the pack's model replaces the generated one, and the block keeps its facing variants
        assertEquals("m:block/mine", json(assets, "models/block/belt.json").getAsJsonObject("textures").get("own").getAsString());
        assertFalse(json(assets, "models/block/belt.json").getAsJsonObject("textures").has("front"));
        assertEquals(4, json(assets, "blockstates/belt.json").getAsJsonObject("variants").size());
        // a block with no file from the pack is generated as before
        assertEquals("minecraft:block/cube_all", json(assets, "models/block/plain.json").get("parent").getAsString());
        // the pack's blockstate wins too
        assertEquals("modjs:block/elsewhere", json(assets, "blockstates/fixed.json").getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
    }

    @Test
    void aShapeMakesAPlateModelFromItsBox() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('plate').texture('m:block/p').shape([[0, 0, 0, 16, 2, 16]]);
            });
            """);
        JsonObject model = json(assets, "models/block/plate.json");
        assertFalse(model.has("parent"));
        assertEquals("m:block/p", model.getAsJsonObject("textures").get("particle").getAsString());
        assertEquals("m:block/p", model.getAsJsonObject("textures").get("up").getAsString());
        assertEquals(1, model.getAsJsonArray("elements").size());
        JsonObject element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals(2.0, element.getAsJsonArray("to").get(1).getAsDouble());
        assertEquals(16.0, element.getAsJsonArray("to").get(0).getAsDouble());
        JsonObject faces = element.getAsJsonObject("faces");
        assertEquals(6, faces.size());
        assertEquals("#up", faces.getAsJsonObject("up").get("texture").getAsString());
        // the bottom and the four sides lie on the block edge for a plate this wide; the top does not
        assertEquals("down", faces.getAsJsonObject("down").get("cullface").getAsString());
        assertEquals("north", faces.getAsJsonObject("north").get("cullface").getAsString());
        assertFalse(faces.getAsJsonObject("up").has("cullface"));
        // the side uv shows the 2 pixel strip at the bottom of the texture
        assertEquals(14.0, faces.getAsJsonObject("north").getAsJsonArray("uv").get(1).getAsDouble());
        assertEquals(16.0, faces.getAsJsonObject("north").getAsJsonArray("uv").get(3).getAsDouble());
        // the block state points at the generated model
        assertEquals("modjs:block/plate", json(assets, "blockstates/plate.json").getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
    }

    @Test
    void aShapeOfTwoBoxesMakesTwoElementsWithTheFaceTexturesAndRenderType() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('post').textures({ top: 'm:block/t', side: 'm:block/s', bottom: 'm:block/b' }).renderType('cutout')
                .shape([[6, 0, 6, 10, 12, 10], [2, 12, 2, 14, 16, 14]]);
              event.create('open_post').texture('m:block/p').noOcclusion().shape([0, 0, 0, 16, 16, 4]);
            });
            """);
        JsonObject post = json(assets, "models/block/post.json");
        assertEquals(2, post.getAsJsonArray("elements").size());
        assertEquals("minecraft:cutout", post.get("render_type").getAsString());
        assertEquals("m:block/t", post.getAsJsonObject("textures").get("up").getAsString());
        assertEquals("m:block/b", post.getAsJsonObject("textures").get("down").getAsString());
        assertEquals("m:block/s", post.getAsJsonObject("textures").get("west").getAsString());
        JsonObject stem = post.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals(6.0, stem.getAsJsonArray("from").get(0).getAsDouble());
        assertEquals(12.0, stem.getAsJsonArray("to").get(1).getAsDouble());
        // the stem stands inside the block, so only its bottom touches the edge
        assertEquals("down", stem.getAsJsonObject("faces").getAsJsonObject("down").get("cullface").getAsString());
        assertFalse(stem.getAsJsonObject("faces").getAsJsonObject("north").has("cullface"));
        JsonObject cap = post.getAsJsonArray("elements").get(1).getAsJsonObject();
        assertEquals("up", cap.getAsJsonObject("faces").getAsJsonObject("up").get("cullface").getAsString());
        // a single flat box works, and noOcclusion leaves out every cullface
        JsonObject open = json(assets, "models/block/open_post.json");
        assertEquals(1, open.getAsJsonArray("elements").size());
        for (var face : open.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces").entrySet()) {
            assertFalse(face.getValue().getAsJsonObject().has("cullface"), face.getKey());
        }
        assertFalse(open.has("render_type"));
    }

    @Test
    void aPackModelOrModelOptionStillWinsOverTheShapeModel() throws IOException {
        Path models = root.resolve("assets/modjs/models/block");
        Files.createDirectories(models);
        Files.writeString(models.resolve("ledge.json"), "{\"parent\":\"minecraft:block/block\",\"textures\":{\"own\":\"m:block/mine\"}}");
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('ledge').texture('m:block/p').shape([[0, 0, 0, 16, 4, 16]]);
              event.create('mine').texture('m:block/p').model('modjs:block/elsewhere').shape([[0, 0, 0, 16, 4, 16]]);
              event.create('full').texture('m:block/p');
            });
            """);
        JsonObject ledge = json(assets, "models/block/ledge.json");
        assertEquals("m:block/mine", ledge.getAsJsonObject("textures").get("own").getAsString());
        assertFalse(ledge.has("elements"));
        // a model(...) block gets no generated file and its state points at the named model
        assertNull(assets.get("modjs", "models/block/mine.json"));
        assertEquals("modjs:block/elsewhere", json(assets, "blockstates/mine.json").getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
        // a block without a shape keeps the parent cube
        assertEquals("minecraft:block/cube_all", json(assets, "models/block/full.json").get("parent").getAsString());
    }
}
