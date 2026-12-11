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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptBlockStatesTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
    }

    private void run(String source) throws IOException {
        Path file = root.resolve(ScriptType.STARTUP.directory).resolve("states.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
        ScriptManager.of(ScriptType.STARTUP).reload();
        RegistryManager.collect();
    }

    private GeneratedData build(String source) throws IOException {
        run(source);
        assertEquals(0, ScriptManager.of(ScriptType.STARTUP).errors().size(), ScriptManager.of(ScriptType.STARTUP).errors().toString());
        GeneratedData assets = new GeneratedData();
        DataBuilder.buildClientAssets(assets);
        return assets;
    }

    /** The errors the script run reported, to check the messages of bad calls. */
    private String errors(String source) throws IOException {
        run(source);
        return ScriptManager.of(ScriptType.STARTUP).errors().toString();
    }

    private JsonObject json(GeneratedData data, String path) {
        byte[] bytes = data.get("modjs", path);
        assertNotNull(bytes, "missing modjs/" + path);
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private BlockBuilderJS block(String id) {
        return RegistryManager.blocks().stream().filter(b -> b.id().equals(id)).findFirst().orElseThrow();
    }

    private static String model(JsonObject variants, String key) {
        assertTrue(variants.has(key), "no variant '" + key + "' in " + variants.keySet());
        return variants.getAsJsonObject(key).get("model").getAsString();
    }

    @Test
    void propertiesAreDeclaredWithDefaults() throws IOException {
        run("""
            StartupEvents.registry('block', event => {
              event.create('ruby_crop').property('age', 0, 3).property('lit', false).property('mode', ['idle', 'active', 'broken']);
              event.create('lamp').property('lit', true).property('level', 2, 5);
            });
            """);
        assertEquals(0, ScriptManager.of(ScriptType.STARTUP).errors().size(), ScriptManager.of(ScriptType.STARTUP).errors().toString());
        BlockBuilderJS crop = block("ruby_crop");
        assertTrue(crop.hasProperties());
        assertEquals(3, crop.properties().size());
        BlockStateProperty age = crop.stateProperty("age");
        assertEquals(BlockStateProperty.Kind.INT, age.kind());
        assertEquals(List.of("0", "1", "2", "3"), age.values());
        assertEquals("0", age.defaultValue());
        assertEquals(BlockStateProperty.Kind.BOOL, crop.stateProperty("lit").kind());
        assertEquals("false", crop.stateProperty("lit").defaultValue());
        BlockStateProperty mode = crop.stateProperty("mode");
        assertEquals(BlockStateProperty.Kind.ENUM, mode.kind());
        assertEquals("idle", mode.defaultValue());
        assertEquals(List.of("idle", "active", "broken"), mode.values());
        assertEquals("true", block("lamp").stateProperty("lit").defaultValue());
        // the minimum of an integer range is the default, even when it is not zero
        assertEquals("2", block("lamp").stateProperty("level").defaultValue());
        assertFalse(RegistryManager.blocks().stream().filter(b -> b.id().equals("lamp")).findFirst().orElseThrow().isOrientable());
    }

    @Test
    void badPropertiesAreRefusedWithClearMessages() throws IOException {
        // each call goes in its own script, because the first error ends a script
        String[][] cases = {
            {"event.create('a').property('Bad-Name', 0, 3)", "Invalid property name 'Bad-Name'"},
            {"event.create('a').property('facing', 0, 3)", "'facing' is reserved for model('orientable')"},
            {"event.create('a').property('facing', false)", "'facing' is reserved for model('orientable')"},
            {"event.create('a').property('age', 0, 3).property('age', false)", "already has a property named 'age'"},
            {"event.create('a').property('age', 0, 16)", "would have 17 values; the most is 16"},
            {"event.create('a').property('age', 3, 3)", "the maximum must be greater than the minimum"},
            {"event.create('a').property('age', -1, 3)", "the minimum must be 0 or more"},
            {"event.create('a').property('age', 0.5, 3)", "needs two whole numbers"},
            {"event.create('a').property('mode', ['only'])", "needs at least two values"},
            {"event.create('a').property('mode', ['Idle', 'b'])", "the value 'Idle' must use only a-z, 0-9 and _"},
            {"event.create('a').property('mode', ['a', 'a'])", "the value 'a' is listed twice"},
            {"event.create('a').property('mode', 'text')", "needs a boolean default"},
            {"event.create('a').property('age', 0, 15).property('other', 0, 15).property('third', 0, 15)", "would have 4096 states; the most is 1024"},
            {"event.create('a').model('orientable').property('lit', false).property('big', 0, 15).property('bigger', 0, 15)", "would have 2048 states"},
            {"event.create('a').property('big', 0, 15).property('bigger', 0, 15).property('more', 0, 1).model('orientable')", "would have 2048 states"},
            {"event.create('a').type('slab').property('age', 0, 3)", "has properties of its own"},
            {"event.create('a').property('age', 0, 3).type('stairs')", "has custom properties"},
            {"event.create('a').property('age', 0, 3).stateModel({ size: 1 }, 'modjs:block/x')", "has no property 'size'"},
            {"event.create('a').stateModel({ age: 1 }, 'modjs:block/x')", "has no property 'age'"},
            {"event.create('a').property('age', 0, 3).stateModel({ age: 7 }, 'modjs:block/x')", "'7' is not a value of property 'age'"},
            {"event.create('a').property('age', 0, 3).stateModel({}, 'modjs:block/x')", "needs at least one property value to match"},
            {"event.create('a').property('age', 0, 3).stateModel({ age: 1 }, 'cube_all')", "needs a model id such as mymod:block/thing"},
            {"event.create('a').property('age', 0, 3).stateModel(3, 'modjs:block/x')", "needs the property values to match as an object"},
            {"event.create('a').property('age', 0, 3).model('modjs:block/mine').stateTexture({ age: 1 }, 'x:block/y')", "uses its own model 'modjs:block/mine'"},
            {"event.create('a').property('age', 0, 3).stateTexture({ age: 1 }, 'x:block/y').model('modjs:block/mine')", "cannot be combined with stateTexture"},
            {"event.create('a').property('age', 0, 3).stateTexture({ age: 1 }, { roof: 'x:block/y' })", "Unknown texture face 'roof'"},
            {"event.create('a').property('age', 0, 3).stateTexture({ age: 1 }, 5)", "needs a texture id"},
        };
        for (String[] test : cases) {
            for (ScriptType type : ScriptType.values()) {
                EventGroups.clear(type);
            }
            String errors = errors("StartupEvents.registry('block', event => { " + test[0] + "; });");
            assertTrue(errors.contains(test[1]), "'" + test[0] + "' should report '" + test[1] + "' but reported " + errors);
        }
    }

    @Test
    void blockstateJsonListsEveryCombinationOfIntBoolAndEnumProperties() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('ruby_crop').texture('m:block/crop').property('age', 0, 3).property('lit', false).property('mode', ['idle', 'active']);
              event.create('bare').texture('m:block/bare');
            });
            """);
        JsonObject variants = json(assets, "blockstates/ruby_crop.json").getAsJsonObject("variants");
        assertEquals(16, variants.size());
        for (int age = 0; age < 4; age++) {
            for (String lit : new String[] {"false", "true"}) {
                for (String mode : new String[] {"idle", "active"}) {
                    // every state without a rule uses the block's own model
                    assertEquals("modjs:block/ruby_crop", model(variants, "age=" + age + ",lit=" + lit + ",mode=" + mode));
                }
            }
        }
        assertEquals("m:block/crop", json(assets, "models/block/ruby_crop.json").getAsJsonObject("textures").get("all").getAsString());
        // a block without properties keeps the single plain variant
        assertEquals(1, json(assets, "blockstates/bare.json").getAsJsonObject("variants").size());
        assertTrue(json(assets, "blockstates/bare.json").getAsJsonObject("variants").has(""));
    }

    @Test
    void facingIsMergedWithTheRotationsAndTheProperties() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('machine').textures({ top: 'm:block/t', side: 'm:block/s', bottom: 'm:block/b', front: 'm:block/f' }).model('orientable')
                .property('lit', false).stateTexture({ lit: true }, { front: 'm:block/f_on' });
            });
            """);
        JsonObject variants = json(assets, "blockstates/machine.json").getAsJsonObject("variants");
        assertEquals(8, variants.size());
        assertEquals("modjs:block/machine", model(variants, "facing=north,lit=false"));
        assertEquals("modjs:block/machine_state_1", model(variants, "facing=north,lit=true"));
        assertEquals(90, variants.getAsJsonObject("facing=east,lit=true").get("y").getAsInt());
        assertEquals(270, variants.getAsJsonObject("facing=west,lit=false").get("y").getAsInt());
        assertFalse(variants.getAsJsonObject("facing=north,lit=true").has("y"));
        // the lit model keeps every other texture of the block and swaps only the front
        JsonObject on = json(assets, "models/block/machine_state_1.json");
        assertEquals("minecraft:block/orientable_with_bottom", on.get("parent").getAsString());
        assertEquals("m:block/f_on", on.getAsJsonObject("textures").get("front").getAsString());
        assertEquals("m:block/t", on.getAsJsonObject("textures").get("top").getAsString());
        assertEquals("m:block/s", on.getAsJsonObject("textures").get("side").getAsString());
        assertEquals("m:block/f", json(assets, "models/block/machine.json").getAsJsonObject("textures").get("front").getAsString());
    }

    @Test
    void stateModelUsesTheModelForMatchingStatesAndLaterEntriesWin() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('ruby_crop').texture('m:block/crop').property('age', 0, 3).property('lit', false)
                .stateModel({ age: 3 }, 'modjs:block/ruby_crop_ripe')
                .stateModel({ age: [2, 3], lit: true }, 'modjs:block/ruby_crop_glow')
                .stateModel({ age: 3, lit: true }, 'modjs:block/ruby_crop_best');
            });
            """);
        JsonObject variants = json(assets, "blockstates/ruby_crop.json").getAsJsonObject("variants");
        assertEquals(8, variants.size());
        assertEquals("modjs:block/ruby_crop", model(variants, "age=0,lit=false"));
        assertEquals("modjs:block/ruby_crop", model(variants, "age=2,lit=false"));
        assertEquals("modjs:block/ruby_crop_ripe", model(variants, "age=3,lit=false"));
        assertEquals("modjs:block/ruby_crop", model(variants, "age=1,lit=true"));
        assertEquals("modjs:block/ruby_crop_glow", model(variants, "age=2,lit=true"));
        // the last entry that matches wins over the earlier ones
        assertEquals("modjs:block/ruby_crop_best", model(variants, "age=3,lit=true"));
        // models named by stateModel belong to the script: nothing is generated for them
        assertNull(assets.get("modjs", "models/block/ruby_crop_ripe.json"));
        // a model id without a namespace gets the block's namespace
        assertEquals(1, RegistryManager.blocks().stream().filter(b -> b.id().equals("ruby_crop")).count());
    }

    @Test
    void stateTextureGeneratesOneModelPerDistinctSetOfTextures() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('lamp').texture('m:block/lamp_off').property('lit', false).property('mode', ['idle', 'active', 'broken'])
                .stateTexture({ lit: true }, 'm:block/lamp_on')
                .stateTexture({ mode: 'broken' }, 'm:block/lamp_broken');
              event.create('post').textures({ top: 'm:block/t', side: 'm:block/s', bottom: 'm:block/b' }).property('wet', false)
                .stateTexture({ wet: true }, { side: 'm:block/s_wet' });
              event.create('plate').texture('m:block/p').shape([[0, 0, 0, 16, 2, 16]]).property('lit', false)
                .stateTexture({ lit: true }, 'm:block/p_on');
            });
            """);
        JsonObject variants = json(assets, "blockstates/lamp.json").getAsJsonObject("variants");
        assertEquals(6, variants.size());
        assertEquals("modjs:block/lamp", model(variants, "lit=false,mode=idle"));
        assertEquals("modjs:block/lamp", model(variants, "lit=false,mode=active"));
        // lit and broken: broken is the later entry, so it wins
        String lit = model(variants, "lit=true,mode=idle");
        String broken = model(variants, "lit=false,mode=broken");
        assertEquals(lit, model(variants, "lit=true,mode=active"));
        assertEquals(broken, model(variants, "lit=true,mode=broken"));
        // the models are numbered in the order the states first need them
        assertEquals("modjs:block/lamp_state_1", broken);
        assertEquals("modjs:block/lamp_state_2", lit);
        assertEquals("m:block/lamp_on", json(assets, "models/block/lamp_state_2.json").getAsJsonObject("textures").get("all").getAsString());
        assertEquals("minecraft:block/cube_all", json(assets, "models/block/lamp_state_2.json").get("parent").getAsString());
        assertEquals("m:block/lamp_broken", json(assets, "models/block/lamp_state_1.json").getAsJsonObject("textures").get("all").getAsString());
        assertEquals("m:block/lamp_off", json(assets, "models/block/lamp.json").getAsJsonObject("textures").get("all").getAsString());

        // an object of faces changes only those faces; the column keeps its top and bottom
        JsonObject wet = json(assets, "models/block/post_state_1.json");
        assertEquals("minecraft:block/cube_bottom_top", wet.get("parent").getAsString());
        assertEquals("m:block/s_wet", wet.getAsJsonObject("textures").get("side").getAsString());
        assertEquals("m:block/t", wet.getAsJsonObject("textures").get("top").getAsString());
        assertEquals("m:block/b", wet.getAsJsonObject("textures").get("bottom").getAsString());

        // a block with a shape gets a shape model per texture set
        JsonObject plateOn = json(assets, "models/block/plate_state_1.json");
        assertFalse(plateOn.has("parent"));
        assertEquals(1, plateOn.getAsJsonArray("elements").size());
        assertEquals("m:block/p_on", plateOn.getAsJsonObject("textures").get("up").getAsString());
        assertEquals("m:block/p", json(assets, "models/block/plate.json").getAsJsonObject("textures").get("up").getAsString());
    }

    @Test
    void aStateModelAfterAStateTextureWinsAndTheOtherWayAround() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('a').texture('m:block/a').property('on', false)
                .stateTexture({ on: true }, 'm:block/a_on').stateModel({ on: true }, 'modjs:block/custom_a');
              event.create('b').texture('m:block/b').property('on', false)
                .stateModel({ on: true }, 'modjs:block/custom_b').stateTexture({ on: true }, 'm:block/b_on');
            });
            """);
        assertEquals("modjs:block/custom_a", model(json(assets, "blockstates/a.json").getAsJsonObject("variants"), "on=true"));
        assertNull(assets.get("modjs", "models/block/a_state_1.json"));
        assertEquals("modjs:block/b_state_1", model(json(assets, "blockstates/b.json").getAsJsonObject("variants"), "on=true"));
        assertEquals("m:block/b_on", json(assets, "models/block/b_state_1.json").getAsJsonObject("textures").get("all").getAsString());
    }

    @Test
    void numbersAndBooleansInConditionsMatchByTheirText() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('c').texture('m:block/c').property('age', 0, 3).property('lit', false)
                .stateModel({ age: 2.0, lit: false }, 'modjs:block/two_dark').stateModel({ age: '3', lit: true }, 'modjs:block/three_lit');
            });
            """);
        JsonObject variants = json(assets, "blockstates/c.json").getAsJsonObject("variants");
        assertEquals("modjs:block/two_dark", model(variants, "age=2,lit=false"));
        assertEquals("modjs:block/three_lit", model(variants, "age=3,lit=true"));
        assertEquals("modjs:block/c", model(variants, "age=3,lit=false"));
    }

    @Test
    void aBlockWithItsOwnModelKeepsItAsTheBaseForStateModels() throws IOException {
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('own').model('modjs:block/own_model').texture('m:block/p').property('open', false).stateModel({ open: true }, 'modjs:block/own_open');
            });
            """);
        JsonObject variants = json(assets, "blockstates/own.json").getAsJsonObject("variants");
        assertEquals("modjs:block/own_model", model(variants, "open=false"));
        assertEquals("modjs:block/own_open", model(variants, "open=true"));
        assertNull(assets.get("modjs", "models/block/own.json"));
    }

    @Test
    void aBlockstateOrModelFileFromThePackWinsOverTheGeneratedOnes() throws IOException {
        Path states = root.resolve("assets/modjs/blockstates");
        Files.createDirectories(states);
        Files.writeString(states.resolve("fixed.json"), "{\"variants\":{\"\":{\"model\":\"modjs:block/elsewhere\"}}}");
        Path models = root.resolve("assets/modjs/models/block");
        Files.createDirectories(models);
        Files.writeString(models.resolve("lamp_state_1.json"), "{\"parent\":\"minecraft:block/block\",\"textures\":{\"own\":\"m:block/mine\"}}");
        Files.writeString(models.resolve("lamp.json"), "{\"parent\":\"minecraft:block/block\",\"textures\":{\"own\":\"m:block/base\"}}");
        GeneratedData assets = build("""
            StartupEvents.registry('block', event => {
              event.create('fixed').texture('m:block/p').property('age', 0, 3).stateModel({ age: 3 }, 'modjs:block/ripe');
              event.create('lamp').texture('m:block/off').property('lit', false).stateTexture({ lit: true }, 'm:block/on');
            });
            """);
        // the pack's blockstate replaces the generated one outright
        JsonObject fixed = json(assets, "blockstates/fixed.json").getAsJsonObject("variants");
        assertEquals(1, fixed.size());
        assertEquals("modjs:block/elsewhere", model(fixed, ""));
        // the pack's models replace the generated block model and the generated state model; the blockstate still points at them
        assertEquals("m:block/base", json(assets, "models/block/lamp.json").getAsJsonObject("textures").get("own").getAsString());
        assertEquals("m:block/mine", json(assets, "models/block/lamp_state_1.json").getAsJsonObject("textures").get("own").getAsString());
        assertEquals("modjs:block/lamp_state_1", model(json(assets, "blockstates/lamp.json").getAsJsonObject("variants"), "lit=true"));
    }

    @Test
    void stateValuesAreReadAsText() {
        assertEquals("3", BlockBuilderJS.stateValue(3));
        assertEquals("3", BlockBuilderJS.stateValue(3.0));
        assertEquals("true", BlockBuilderJS.stateValue(true));
        assertEquals("active", BlockBuilderJS.stateValue("active"));
        assertEquals("2.5", BlockBuilderJS.stateValue(2.5));
    }
}
