package com.itmecasey.modjs.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.format.LegacyFormat;
import com.itmecasey.modjs.format.ModernFormat;
import com.itmecasey.modjs.format.VersionFormat;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityTypesTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        EventGroups.clear(ScriptType.STARTUP);
        ScriptManager.of(ScriptType.STARTUP).reload();
    }

    @AfterEach
    void tearDown() {
        EventGroups.clear(ScriptType.STARTUP);
        VersionFormat.use(new ModernFormat());
    }

    private static List<String> collect(String source) {
        ScriptManager.of(ScriptType.STARTUP).eval(source, "entity-test.js");
        RegistryManager.collect();
        return ScriptManager.of(ScriptType.STARTUP).errors();
    }

    @Test
    void anEntityComesFromTheRegistryEventWithItsDefaultsAndSettings() {
        assertEquals(List.of(), collect("StartupEvents.registry('entity_type', e => {"
            + " e.create('mypack:ruby_golem').name('Ruby Golem').ai('neutral').model('pig').category('creature').size(1.2, 1.4).health(40).speed(0.3).attackDamage(6)"
            + ".followRange(24).knockbackResistance(0.5).armor(4).fireImmune().spawnEgg(0xff0000, '#00ff00').trackingRange(10);"
            + " e.create('plain'); });"));
        EntityBuilderJS golem = RegistryManager.entity("mypack:ruby_golem");
        assertNotNull(golem);
        assertEquals("Ruby Golem", golem.displayName());
        assertEquals("neutral", golem.ai());
        assertEquals("pig", golem.model());
        assertEquals("creature", golem.category());
        assertEquals(1.2f, golem.width(), 1e-6);
        assertEquals(1.4f, golem.height(), 1e-6);
        assertEquals(40.0, golem.health());
        assertEquals(0.3, golem.speed());
        assertEquals(6.0, golem.attackDamage());
        assertEquals(24.0, golem.followRange());
        assertEquals(0.5, golem.knockbackResistance());
        assertEquals(4.0, golem.armor());
        assertTrue(golem.isFireImmune());
        assertEquals(0xff0000, golem.eggPrimary());
        assertEquals(0x00ff00, golem.eggSecondary());
        assertEquals(10, golem.trackingRange());
        assertEquals("mypack:textures/entity/ruby_golem.png", golem.textureId());
        assertEquals("mypack:ruby_golem_spawn_egg", golem.eggFullId());

        EntityBuilderJS plain = RegistryManager.entity("modjs:plain");
        assertNotNull(plain, "a plain id goes to modjs");
        assertEquals("hostile", plain.ai());
        assertEquals("humanoid", plain.model());
        assertEquals("monster", plain.category());
        assertEquals(20.0, plain.health());
        assertTrue(plain.hasSpawnEgg());
        assertEquals(2, RegistryManager.entities().size());
    }

    @Test
    void mistakesAreReportedWithTheEntityId() {
        List<String> errors = collect("StartupEvents.registry('entity_type', e => {"
            + " const a = e.create('mypack:a'); try { a.ai('angry'); } catch (x) { console.log(String(x)); throw x; } });");
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("mypack:a") && errors.get(0).contains("ai must be one of"), errors.toString());

        errors = collect("StartupEvents.registry('entity_type', e => { e.create('mypack:b').model('dragon'); });");
        assertTrue(errors.stream().anyMatch(m -> m.contains("model must be one of")), errors.toString());
        errors = collect("StartupEvents.registry('entity_type', e => { e.create('mypack:c').size(0, 2); });");
        assertTrue(errors.stream().anyMatch(m -> m.contains("size must be between")), errors.toString());
        errors = collect("StartupEvents.registry('entity_type', e => { e.create('mypack:d').health(-1); });");
        assertTrue(errors.stream().anyMatch(m -> m.contains("health must be above 0")), errors.toString());
        errors = collect("StartupEvents.registry('entity_type', e => { e.create('mypack:e').spawnEgg('red', 0); });");
        assertTrue(errors.stream().anyMatch(m -> m.contains("is not a color")), errors.toString());
        errors = collect("StartupEvents.registry('entity_type', e => { e.create('mypack:f').texture('mypack:golem'); });");
        assertTrue(errors.stream().anyMatch(m -> m.contains("texture must be an id")), errors.toString());
        errors = collect("StartupEvents.registry('entity_type', e => { e.create('mypack:g'); e.create('mypack:g'); });");
        assertTrue(errors.stream().anyMatch(m -> m.contains("Duplicate entity type id")), errors.toString());
    }

    private static JsonObject json(GeneratedData data, String namespace, String path) {
        byte[] bytes = data.get(namespace, path);
        assertNotNull(bytes, path + " was not written");
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void assetsHaveNamesAnEggModelAndAPlaceholderSkin() throws IOException {
        VersionFormat.use(new LegacyFormat());
        assertEquals(List.of(), collect("StartupEvents.registry('entity_type', e => { e.create('mypack:ruby_golem').name('Ruby Golem').model('pig').spawnEgg(0x336699, 0xffcc00);"
            + " e.create('mypack:ghost').noSpawnEgg().texture('mypack:textures/entity/spooky.png'); });"));
        GeneratedData data = new GeneratedData();
        RegistryManager.writeAssets(data);
        JsonObject lang = json(data, "mypack", "lang/en_us.json");
        assertEquals("Ruby Golem", lang.get("entity.mypack.ruby_golem").getAsString());
        assertEquals("Ruby Golem Spawn Egg", lang.get("item.mypack.ruby_golem_spawn_egg").getAsString());
        assertFalse(lang.has("item.mypack.ghost_spawn_egg"));
        assertEquals("minecraft:item/template_spawn_egg", json(data, "mypack", "models/item/ruby_golem_spawn_egg.json").get("parent").getAsString());
        assertFalse(data.has("mypack", "models/item/ghost_spawn_egg.json"));

        BufferedImage skin = ImageIO.read(new ByteArrayInputStream(data.get("mypack", "textures/entity/ruby_golem.png")));
        assertEquals(64, skin.getWidth());
        assertEquals(32, skin.getHeight(), "the pig model's skin is 64x32");
        assertNotNull(data.get("mypack", "textures/entity/spooky.png"), "a chosen texture path gets the placeholder too");
        assertEquals(64, ImageIO.read(new ByteArrayInputStream(data.get("mypack", "textures/entity/spooky.png"))).getHeight(), "humanoid skins are 64x64");
    }

    @Test
    void aSkinThePackAlreadyHasIsKept() {
        collect("StartupEvents.registry('entity_type', e => { e.create('mypack:golem'); });");
        GeneratedData data = new GeneratedData();
        data.putBytes("mypack", "textures/entity/golem.png", new byte[] {1, 2, 3});
        RegistryManager.writeAssets(data);
        assertEquals(3, data.get("mypack", "textures/entity/golem.png").length);
    }

    @Test
    void newerVersionsGetAnItemDefinitionAndAnEggPicture() throws IOException {
        VersionFormat.use(new ModernFormat());
        collect("StartupEvents.registry('entity_type', e => { e.create('mypack:golem').spawnEgg(0xff0000, 0x00ff00); });");
        GeneratedData data = new GeneratedData();
        RegistryManager.writeAssets(data);
        assertEquals("mypack:item/golem_spawn_egg", json(data, "mypack", "items/golem_spawn_egg.json").getAsJsonObject("model").get("model").getAsString());
        assertEquals("mypack:item/golem_spawn_egg", json(data, "mypack", "models/item/golem_spawn_egg.json").getAsJsonObject("textures").get("layer0").getAsString());
        BufferedImage egg = ImageIO.read(new ByteArrayInputStream(data.get("mypack", "textures/item/golem_spawn_egg.png")));
        assertEquals(16, egg.getWidth());
        int center = egg.getRGB(8, 9);
        assertTrue((center >>> 24) == 0xFF, "the middle of the egg is opaque");
        assertEquals(0, egg.getRGB(0, 0) >>> 24, "the corners are clear");
    }

    private static final String GEO = "{ \"minecraft:geometry\": [ { \"description\": { \"identifier\": \"geometry.golem\", \"texture_width\": 128, \"texture_height\": 96 },"
        + " \"bones\": [ { \"name\": \"root\", \"pivot\": [0, 0, 0] }, { \"name\": \"head\", \"parent\": \"root\", \"pivot\": [0, 24, 0],"
        + " \"cubes\": [ { \"origin\": [-4, 24, -4], \"size\": [8, 8, 8], \"uv\": [0, 0] } ] } ] } ] }";
    private static final String ANIMS = "{ \"animations\": { \"animation.golem.idle\": { \"loop\": true, \"animation_length\": 2, \"bones\": { \"head\": { \"rotation\": [0, 5, 0] } } },"
        + " \"animation.golem.walk\": { \"loop\": true, \"animation_length\": 1, \"bones\": { \"head\": { \"rotation\": [0, 10, 0] }, \"tail\": { \"rotation\": [1, 0, 0] } } },"
        + " \"animation.golem.bite\": { \"animation_length\": 1, \"bones\": { \"head\": { \"rotation\": [30, 0, 0] } } } } }";

    @Test
    void aCustomModelAndItsAnimationsAreReadFromTheAssets() {
        assertEquals(List.of(), collect("StartupEvents.registry('entity_type', e => { e.create('mypack:golem').geometry('mypack:models/entity/golem.geo.json')"
            + ".animations('mypack:animations/golem.animation.json').animation('attack', 'animation.golem.bite'); });"));
        GeneratedData data = new GeneratedData();
        data.putText("mypack", "models/entity/golem.geo.json", GEO);
        data.putText("mypack", "animations/golem.animation.json", ANIMS);
        RegistryManager.writeAssets(data);
        com.itmecasey.modjs.model.EntityModels.Bundle bundle = com.itmecasey.modjs.model.EntityModels.get("mypack:golem");
        assertNotNull(bundle);
        assertEquals("geometry.golem", bundle.model().identifier());
        assertEquals(java.util.Set.of("head", "tail"), bundle.animations().bones());
        double[] out = new double[9];
        bundle.animations().evaluate("head", 0, 0, 0, out);
        assertEquals(5.0, out[1], 1e-9, "idle is found by its name");
        bundle.animations().evaluate("head", 0, 1, 0, out);
        assertEquals(10.0, out[1], 1e-9, "walk is found by its name");
        bundle.animations().evaluate("head", 0, 0, 0.5, out);
        assertEquals(30.0, out[0], 1e-9, "attack uses the animation chosen with animation('attack', ...)");
        // the placeholder skin takes the model's texture size
        try {
            BufferedImage skin = ImageIO.read(new ByteArrayInputStream(data.get("mypack", "textures/entity/golem.png")));
            assertEquals(128, skin.getWidth());
            assertEquals(96, skin.getHeight());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void aMissingOrBrokenModelFallsBackToTheGamesModel() {
        collect("StartupEvents.registry('entity_type', e => { e.create('mypack:a').geometry('mypack:models/entity/nope.geo.json');"
            + " e.create('mypack:b').geometry('mypack:models/entity/b.geo.json'); });");
        GeneratedData data = new GeneratedData();
        data.putText("mypack", "models/entity/b.geo.json", "{ \"not\": \"geometry\" }");
        RegistryManager.writeAssets(data);
        assertEquals(null, com.itmecasey.modjs.model.EntityModels.get("mypack:a"));
        assertEquals(null, com.itmecasey.modjs.model.EntityModels.get("mypack:b"));
        assertNotNull(data.get("mypack", "textures/entity/a.png"), "the placeholder skin is still written");
    }

    @Test
    void goalsAndTargetsAreValidatedAndKept() {
        assertEquals(List.of(), collect("StartupEvents.registry('entity_type', e => { e.create('mypack:a').clearGoals().goal(1, 'panic', { speed: 2 }).goal(2, 'wander')"
            + ".goal(3, 'avoid', { type: 'minecraft:zombie', distance: 6 }).goal(4, { flags: ['move'], canUse: m => true, tick: m => {} }).target(1, 'hurt_by')"
            + ".target(2, 'nearest', { type: 'minecraft:villager', mustSee: false }); });"));
        EntityBuilderJS a = RegistryManager.entity("mypack:a");
        assertTrue(a.clearsPresetGoals());
        assertEquals(6, a.goals().size());
        assertEquals("panic", a.goals().get(0).name());
        assertEquals(2.0, a.goals().get(0).number("speed", 1.0));
        assertEquals(1.0, a.goals().get(1).number("speed", 1.0), "the default is used when no option is given");
        assertEquals("minecraft:zombie", a.goals().get(2).string("type", ""));
        assertEquals("script", a.goals().get(3).name());
        assertEquals(java.util.Set.of("move"), a.goals().get(3).script().flags());
        assertTrue(a.goals().get(4).target());
        assertFalse(a.goals().get(5).bool("mustSee", true));

        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:b').goal(1, 'dance'); });").stream().anyMatch(m -> m.contains("unknown goal 'dance'")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:c').target(1, 'panic'); });").stream().anyMatch(m -> m.contains("unknown target 'panic'")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:d').goal(1, { tick: m => {} }); });").stream().anyMatch(m -> m.contains("needs a canUse")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:e').goal(500, 'panic'); });").stream().anyMatch(m -> m.contains("priority is 0 to 100")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:f').goal(1, { canUse: m => true, flags: ['fly'] }); });").stream().anyMatch(m -> m.contains("goal flags are")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:g').animation('run', 'x'); });").stream().anyMatch(m -> m.contains("animation states are")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:h').geometry('golem'); });").stream().anyMatch(m -> m.contains("must be a file id")));
    }

    @Test
    void movementDefaultsToWalkingAndSwimmersGetTheWaterCategory() {
        assertEquals(List.of(), collect("StartupEvents.registry('entity_type', e => { e.create('mypack:walker'); e.create('mypack:flyer').movement('fly');"
            + " e.create('mypack:fish').movement('swim'); e.create('mypack:eel').category('monster').movement('swim'); e.create('mypack:ray').movement('swim').category('water_ambient'); });"));
        assertEquals("walk", RegistryManager.entity("mypack:walker").movement());
        assertEquals("monster", RegistryManager.entity("mypack:walker").category());
        assertEquals("fly", RegistryManager.entity("mypack:flyer").movement());
        assertEquals("monster", RegistryManager.entity("mypack:flyer").category());
        assertEquals("water_creature", RegistryManager.entity("mypack:fish").category());
        assertEquals("monster", RegistryManager.entity("mypack:eel").category(), "a category picked first is kept");
        assertEquals("water_ambient", RegistryManager.entity("mypack:ray").category(), "a category picked after movement wins");
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:x').movement('teleport'); });").stream().anyMatch(m -> m.contains("movement must be one of")));
    }

    @Test
    void spawnRulesDefaultByCategoryAndMovementAndAreValidated() {
        assertEquals(List.of(), collect("StartupEvents.registry('entity_type', e => {"
            + " e.create('mypack:zombie').spawn({ weight: 40 });"
            + " e.create('mypack:cow').category('creature').spawn({ biomes: ['minecraft:plains', '#minecraft:is_forest'], minCount: 2, maxCount: 4 }).spawn({ biomes: 'minecraft:meadow', weight: 5, rule: 'any' });"
            + " e.create('mypack:fish').movement('swim').spawn({});"
            + " e.create('mypack:bat').category('ambient').movement('fly').spawn({ biomes: 'minecraft:caves' });"
            + " e.create('mypack:none'); });"));
        EntityBuilderJS zombie = RegistryManager.entity("mypack:zombie");
        assertEquals(1, zombie.spawns().size());
        assertEquals(40, zombie.spawns().get(0).weight());
        assertEquals(1, zombie.spawns().get(0).minCount());
        assertEquals(3, zombie.spawns().get(0).maxCount());
        assertEquals("#minecraft:is_overworld", zombie.spawns().get(0).biomes().getAsString());
        assertEquals("monster", zombie.spawnRule());

        EntityBuilderJS cow = RegistryManager.entity("mypack:cow");
        assertEquals(2, cow.spawns().size());
        assertEquals(2, cow.spawns().get(0).biomes().getAsJsonArray().size());
        assertEquals(2, cow.spawns().get(0).minCount());
        assertEquals(4, cow.spawns().get(0).maxCount());
        assertEquals("any", cow.spawnRule(), "a rule given in any spawn call wins");

        EntityBuilderJS fish = RegistryManager.entity("mypack:fish");
        assertEquals("water", fish.spawnRule());
        assertEquals("#minecraft:is_ocean", fish.spawns().get(0).biomes().getAsString(), "swimmers spawn in oceans by default");
        assertEquals("any", RegistryManager.entity("mypack:bat").spawnRule());
        assertTrue(RegistryManager.entity("mypack:none").spawns().isEmpty());
        assertEquals("animal", EntityBuilderJS.of("mypack:x").category("creature").spawnRule());

        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:a').spawn({ weight: 0 }); });").stream().anyMatch(m -> m.contains("weight 1 or more")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:b').spawn({ minCount: 5, maxCount: 2 }); });").stream().anyMatch(m -> m.contains("minCount <= maxCount")));
        assertTrue(collect("StartupEvents.registry('entity_type', e => { e.create('mypack:c').spawn({ rule: 'sky' }); });").stream().anyMatch(m -> m.contains("spawn rule must be one of")));
    }
}
