package com.itmecasey.modjs.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.script.PlatformBinding;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sound events, particle types, damage types and enchantments: the builders, their validation and the files they generate. */
class ScriptContentTypesTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        EventGroups.clear(ScriptType.STARTUP);
        ScriptManager.of(ScriptType.STARTUP).reload();
        PlatformBinding.configure("26.2", false, id -> false);
        com.itmecasey.modjs.format.DataFolders.usePlural(false);
    }

    @AfterEach
    void tearDown() {
        EventGroups.clear(ScriptType.STARTUP);
        PlatformBinding.configure("unknown", false, id -> false);
        com.itmecasey.modjs.format.DataFolders.usePlural(false);
    }

    private static List<String> collect(String source) {
        ScriptManager.of(ScriptType.STARTUP).eval(source, "content-test.js");
        RegistryManager.collect();
        return ScriptManager.of(ScriptType.STARTUP).errors();
    }

    private static JsonObject json(GeneratedData data, String namespace, String path) {
        byte[] bytes = data.get(namespace, path);
        assertNotNull(bytes, namespace + "/" + path + " was not written");
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static GeneratedData assets() {
        GeneratedData data = new GeneratedData();
        RegistryManager.writeAssets(data);
        return data;
    }

    private static GeneratedData serverData() {
        GeneratedData data = new GeneratedData();
        RegistryManager.writeData(data);
        return data;
    }

    // -- sound events -------------------------------------------------------------------------------------------------

    @Test
    void aSoundEventHasItsSettingsAndWritesSoundsJson() {
        assertEquals(List.of(), collect("StartupEvents.registry('sound_event', event => {"
            + " event.create('chime');"
            + " event.create('mypack:song').stream(true).volume(0.8).pitch(1.5).subtitle('Song');"
            + " event.create('rustle').variants('rustle_a', 'rustle_b', 'other:rustle_c'); });"));
        assertEquals(3, RegistryManager.soundEvents().size());
        SoundEventBuilderJS song = RegistryManager.soundEvent("mypack:song");
        assertNotNull(song);
        assertTrue(song.isStream());
        assertEquals(0.8f, song.volume());
        assertEquals(1.5f, song.pitch());
        assertEquals("subtitles.mypack.song", song.subtitleKey());
        assertEquals(List.of("modjs:chime"), RegistryManager.soundEvent("modjs:chime").files());
        assertEquals(List.of("modjs:rustle_a", "modjs:rustle_b", "other:rustle_c"), RegistryManager.soundEvent("modjs:rustle").files());

        GeneratedData data = assets();
        JsonObject modjs = json(data, "modjs", "sounds.json");
        assertEquals(List.of("chime", "rustle"), List.copyOf(modjs.keySet()));
        JsonArray chime = modjs.getAsJsonObject("chime").getAsJsonArray("sounds");
        assertEquals(1, chime.size());
        assertEquals("modjs:chime", chime.get(0).getAsString(), "a plain file is written as a name");
        assertFalse(modjs.getAsJsonObject("chime").has("subtitle"));
        JsonArray rustle = modjs.getAsJsonObject("rustle").getAsJsonArray("sounds");
        assertEquals(3, rustle.size());
        assertEquals("other:rustle_c", rustle.get(2).getAsString());

        JsonObject mypack = json(data, "mypack", "sounds.json");
        JsonObject songEntry = mypack.getAsJsonObject("song");
        assertEquals("mypack.song".replace("mypack.", "subtitles.mypack."), songEntry.get("subtitle").getAsString());
        JsonObject file = songEntry.getAsJsonArray("sounds").get(0).getAsJsonObject();
        assertEquals("mypack:song", file.get("name").getAsString());
        assertTrue(file.get("stream").getAsBoolean());
        assertEquals(0.8f, file.get("volume").getAsFloat());
        assertEquals(1.5f, file.get("pitch").getAsFloat());
        assertEquals("Song", json(data, "mypack", "lang/en_us.json").get("subtitles.mypack.song").getAsString());
    }

    @Test
    void aSoundsJsonFromThePackIsKeptAndTheScriptEntriesAreAdded() {
        collect("StartupEvents.registry('sound_event', event => { event.create('chime'); event.create('bell').volume(0.5); });");
        GeneratedData data = new GeneratedData();
        data.putText("modjs", "sounds.json", "{\"bell\":{\"sounds\":[\"modjs:old\"]},\"keep\":{\"sounds\":[\"modjs:keep\"]}}");
        RegistryManager.writeAssets(data);
        JsonObject merged = json(data, "modjs", "sounds.json");
        assertTrue(merged.has("keep"), "an entry only the pack has stays");
        assertEquals("modjs:bell", merged.getAsJsonObject("bell").getAsJsonArray("sounds").get(0).getAsJsonObject().get("name").getAsString(),
            "the script's entry replaces the pack's entry of the same name");
        assertTrue(merged.has("chime"));
    }

    @Test
    void badSoundValuesAreScriptErrors() {
        List<String> errors = collect("StartupEvents.registry('sound_event', event => event.create('a').volume(3));"
            + " StartupEvents.registry('sound_event', event => event.create('b').pitch(0));"
            + " StartupEvents.registry('sound_event', event => event.create('c').variants());"
            + " StartupEvents.registry('sound_event', event => event.create('d').variants('x', 'x'));"
            + " StartupEvents.registry('sound_event', event => event.create('Bad Id'));"
            + " StartupEvents.registry('sound_event', event => { event.create('e'); event.create('e'); });");
        assertEquals(6, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("sound event modjs:a") && errors.get(0).contains("volume"), errors.get(0));
        assertTrue(errors.get(1).contains("pitch"), errors.get(1));
        assertTrue(errors.get(2).contains("at least one"), errors.get(2));
        assertTrue(errors.get(3).contains("already listed"), errors.get(3));
        assertTrue(errors.get(4).contains("Invalid sound event id"), errors.get(4));
        assertTrue(errors.get(5).contains("Duplicate sound event id 'modjs:e'"), errors.get(5));
    }

    @Test
    void soundFileNamesKeepTheirNamespace() {
        assertEquals("modjs:a", ContentRules.soundFile("a", "modjs"));
        assertEquals("modjs:a/b", ContentRules.soundFile(" a/b.ogg ", "modjs"));
        assertEquals("other:a", ContentRules.soundFile("other:a", "modjs"));
        assertThrows(IllegalArgumentException.class, () -> ContentRules.soundFile("", "modjs"));
        assertThrows(IllegalArgumentException.class, () -> ContentRules.soundFile("Upper", "modjs"));
    }

    // -- particle types -----------------------------------------------------------------------------------------------

    @Test
    void aParticleTypeWritesItsParticleJsonFromThePackPicture() {
        assertEquals(List.of(), collect("StartupEvents.registry('particle_type', event => {"
            + " event.create('spark').alwaysShow(true).lifetime(30).gravity(0.02).scale(0.2);"
            + " event.create('mypack:puff'); event.create('mypack:flash'); event.create('bare'); });"));
        ParticleTypeBuilderJS spark = RegistryManager.particleType("modjs:spark");
        assertNotNull(spark);
        assertTrue(spark.isAlwaysShow());
        assertEquals(30, spark.lifetime());
        assertEquals(0.02f, spark.gravity());
        assertEquals(0.2f, spark.scale());
        assertFalse(RegistryManager.particleType("mypack:puff").isAlwaysShow());
        assertEquals(20, RegistryManager.particleType("mypack:puff").lifetime());

        GeneratedData data = new GeneratedData();
        byte[] picture = {9, 9, 9};
        data.putBytes("modjs", "textures/particle/spark.png", picture);
        data.putBytes("mypack", "textures/particle/puff_0.png", picture);
        data.putBytes("mypack", "textures/particle/puff_1.png", picture);
        data.putBytes("mypack", "textures/particle/puff_2.png", picture);
        data.putBytes("mypack", "textures/particle/flash_1.png", picture);
        RegistryManager.writeAssets(data);

        JsonArray single = json(data, "modjs", "particles/spark.json").getAsJsonArray("textures");
        assertEquals(List.of("modjs:spark"), List.of(single.get(0).getAsString()));
        assertEquals(1, single.size());
        JsonArray frames = json(data, "mypack", "particles/puff.json").getAsJsonArray("textures");
        assertEquals(3, frames.size());
        assertEquals("mypack:puff_0", frames.get(0).getAsString());
        assertEquals("mypack:puff_2", frames.get(2).getAsString());
        assertTrue(data.get("modjs", "textures/particle/spark.png")[0] == 9, "the pack's picture is kept");
        // frames must start at 0; a picture that starts at 1 does not count, so the default picture is written
        assertTrue(data.get("mypack", "textures/particle/flash.png").length > 8, "a default picture is written when the pack has none");
        assertEquals("mypack:flash", json(data, "mypack", "particles/flash.json").getAsJsonArray("textures").get(0).getAsString());
        assertTrue(data.has("modjs", "textures/particle/bare.png"));
        byte[] png = data.get("modjs", "textures/particle/bare.png");
        assertEquals((byte) 0x89, png[0]);
        assertEquals((byte) 'P', png[1]);
    }

    @Test
    void badParticleValuesAreScriptErrors() {
        List<String> errors = collect("StartupEvents.registry('particle_type', event => event.create('a').lifetime(0));"
            + " StartupEvents.registry('particle_type', event => event.create('b').gravity(5));"
            + " StartupEvents.registry('particle_type', event => event.create('c').scale(0));"
            + " StartupEvents.registry('particle_type', event => event.create('Bad Id'));");
        assertEquals(4, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("particle type modjs:a") && errors.get(0).contains("lifetime"), errors.get(0));
        assertTrue(errors.get(1).contains("gravity"), errors.get(1));
        assertTrue(errors.get(2).contains("scale"), errors.get(2));
        assertTrue(errors.get(3).contains("Invalid particle type id"), errors.get(3));
    }

    // -- damage types -------------------------------------------------------------------------------------------------

    @Test
    void aDamageTypeWritesItsDataAndDeathMessage() {
        assertEquals(List.of(), collect("StartupEvents.registry('damage_type', event => {"
            + " event.create('frostbite').exhaustion(0.1).scaling('never').effects('freezing').messageId('frostbite_msg').deathMessage('%1$s froze solid');"
            + " event.create('mypack:plain'); });"));
        DamageTypeBuilderJS frostbite = RegistryManager.damageTypes().iterator().next();
        assertEquals("modjs:frostbite", frostbite.fullId());
        GeneratedData server = serverData();
        JsonObject json = json(server, "modjs", "damage_type/frostbite.json");
        assertEquals("frostbite_msg", json.get("message_id").getAsString());
        assertEquals("never", json.get("scaling").getAsString());
        assertEquals(0.1f, json.get("exhaustion").getAsFloat());
        assertEquals("freezing", json.get("effects").getAsString());
        assertEquals(4, json.size());
        JsonObject plain = json(server, "mypack", "damage_type/plain.json");
        assertEquals("plain", plain.get("message_id").getAsString());
        assertEquals("when_caused_by_living_non_player", plain.get("scaling").getAsString());
        assertEquals(0.0f, plain.get("exhaustion").getAsFloat());
        assertFalse(plain.has("effects"), "the default hurt effects are left out");

        JsonObject lang = json(assets(), "modjs", "lang/en_us.json");
        assertEquals("%1$s froze solid", lang.get("death.attack.frostbite_msg").getAsString());
        assertEquals("%1$s froze solid", lang.get("death.attack.frostbite_msg.player").getAsString());
        assertEquals("%1$s froze solid", lang.get("death.attack.frostbite_msg.item").getAsString());
    }

    @Test
    void theDamageTypeFolderIsTheSameOnOldAndNewVersions() {
        collect("StartupEvents.registry('damage_type', event => event.create('frostbite'));");
        // 1.20.1 uses plural folders for recipes, loot tables and tags; a dynamic registry folder is the registry name and stays damage_type
        com.itmecasey.modjs.format.DataFolders.usePlural(true);
        GeneratedData server = serverData();
        assertNotNull(server.get("modjs", "damage_type/frostbite.json"));
        assertNull(server.get("modjs", "damage_types/frostbite.json"));
    }

    @Test
    void badDamageTypeValuesAreScriptErrors() {
        List<String> errors = collect("StartupEvents.registry('damage_type', event => event.create('a').scaling('sometimes'));"
            + " StartupEvents.registry('damage_type', event => event.create('b').effects('explode'));"
            + " StartupEvents.registry('damage_type', event => event.create('c').exhaustion(-1));"
            + " StartupEvents.registry('damage_type', event => event.create('d').messageId('no spaces'));"
            + " StartupEvents.registry('damage_type', event => event.create('e').deathMessage(' '));");
        assertEquals(5, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("damage type modjs:a") && errors.get(0).contains("scaling"), errors.get(0));
        assertTrue(errors.get(1).contains("effects"), errors.get(1));
        assertTrue(errors.get(2).contains("exhaustion"), errors.get(2));
        assertTrue(errors.get(3).contains("message id"), errors.get(3));
        assertTrue(errors.get(4).contains("death message"), errors.get(4));
    }

    // -- enchantments -------------------------------------------------------------------------------------------------

    @Test
    void anEnchantmentWritesItsDataAndTags() {
        assertEquals(List.of(), collect("StartupEvents.registry('enchantment', event => {"
            + " event.create('frostbite_touch').displayName('Frostbite Touch').maxLevel(3).weight(5).anvilCost(4).minCost(10, 8).maxCost(40, 8)"
            + ".slots('mainhand', 'offhand').supportedItems('#minecraft:enchantable/weapon').primaryItems('#minecraft:enchantable/sharp_weapon')"
            + ".exclusiveWith('minecraft:sharpness', 'smite').damageBonus(1, 0.5)"
            + ".attribute('minecraft:attack_speed', 0.1, 0.05, 'multiply_base').attribute('armor', 1, 0);"
            + " event.create('mypack:lone').supportedItems('stick', 'minecraft:bone').inEnchantingTable(false).tradeable(false); });"));
        GeneratedData server = serverData();
        JsonObject json = json(server, "modjs", "enchantment/frostbite_touch.json");
        assertEquals("enchantment.modjs.frostbite_touch", json.getAsJsonObject("description").get("translate").getAsString());
        assertEquals("#minecraft:enchantable/weapon", json.get("supported_items").getAsString());
        assertEquals("#minecraft:enchantable/sharp_weapon", json.get("primary_items").getAsString());
        JsonArray exclusive = json.getAsJsonArray("exclusive_set");
        assertEquals("minecraft:sharpness", exclusive.get(0).getAsString());
        assertEquals("minecraft:smite", exclusive.get(1).getAsString());
        assertEquals(5, json.get("weight").getAsInt());
        assertEquals(3, json.get("max_level").getAsInt());
        assertEquals(4, json.get("anvil_cost").getAsInt());
        assertEquals(10, json.getAsJsonObject("min_cost").get("base").getAsInt());
        assertEquals(8, json.getAsJsonObject("min_cost").get("per_level_above_first").getAsInt());
        assertEquals(40, json.getAsJsonObject("max_cost").get("base").getAsInt());
        assertEquals("mainhand", json.getAsJsonArray("slots").get(0).getAsString());
        assertEquals("offhand", json.getAsJsonArray("slots").get(1).getAsString());
        JsonObject damage = json.getAsJsonObject("effects").getAsJsonArray("minecraft:damage").get(0).getAsJsonObject().getAsJsonObject("effect");
        assertEquals("minecraft:add", damage.get("type").getAsString());
        assertEquals("minecraft:linear", damage.getAsJsonObject("value").get("type").getAsString());
        assertEquals(1.0f, damage.getAsJsonObject("value").get("base").getAsFloat());
        assertEquals(0.5f, damage.getAsJsonObject("value").get("per_level_above_first").getAsFloat());
        JsonArray attributes = json.getAsJsonObject("effects").getAsJsonArray("minecraft:attributes");
        assertEquals(2, attributes.size());
        JsonObject speed = attributes.get(0).getAsJsonObject();
        assertEquals("modjs:enchantment.frostbite_touch.attack_speed", speed.get("id").getAsString());
        assertEquals("minecraft:attack_speed", speed.get("attribute").getAsString());
        assertEquals("add_multiplied_base", speed.get("operation").getAsString());
        assertEquals("add_value", attributes.get(1).getAsJsonObject().get("operation").getAsString());
        assertEquals("minecraft:armor", attributes.get(1).getAsJsonObject().get("attribute").getAsString());

        JsonObject lone = json(server, "mypack", "enchantment/lone.json");
        assertEquals(2, lone.getAsJsonArray("supported_items").size());
        assertEquals("minecraft:bone", lone.getAsJsonArray("supported_items").get(1).getAsString());
        assertEquals("any", lone.getAsJsonArray("slots").get(0).getAsString());
        assertFalse(lone.has("effects"));
        assertFalse(lone.has("primary_items"));
        assertFalse(lone.has("exclusive_set"));

        JsonArray table = json(server, "minecraft", "tags/enchantment/in_enchanting_table.json").getAsJsonArray("values");
        assertEquals(1, table.size());
        assertEquals("modjs:frostbite_touch", table.get(0).getAsString());
        assertEquals("modjs:frostbite_touch", json(server, "minecraft", "tags/enchantment/tradeable.json").getAsJsonArray("values").get(0).getAsString());
        assertEquals("Frostbite Touch", json(assets(), "modjs", "lang/en_us.json").get("enchantment.modjs.frostbite_touch").getAsString());
    }

    @Test
    void badEnchantmentValuesAreScriptErrors() {
        List<String> errors = collect("StartupEvents.registry('enchantment', event => event.create('a').maxLevel(0).supportedItems('stick'));"
            + " StartupEvents.registry('enchantment', event => event.create('b').weight(2000));"
            + " StartupEvents.registry('enchantment', event => event.create('c').slots('head', 'tail'));"
            + " StartupEvents.registry('enchantment', event => event.create('d').supportedItems('#a:b', 'stick'));"
            + " StartupEvents.registry('enchantment', event => event.create('e').supportedItems());"
            + " StartupEvents.registry('enchantment', event => event.create('f').supportedItems('stick').attribute('armor', 1, 0, 'times'));"
            + " StartupEvents.registry('enchantment', event => event.create('g').supportedItems('stick').attribute('armor', 1, 0).attribute('armor', 2, 0));"
            + " StartupEvents.registry('enchantment', event => event.create('h'));"
            + " StartupEvents.registry('enchantment', event => event.create('i').supportedItems('stick').minCost(30, 1).maxCost(10, 1));");
        assertEquals(14, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("enchantment modjs:a") && errors.get(0).contains("maximum level"), errors.get(0));
        assertTrue(errors.get(1).contains("weight"), errors.get(1));
        assertTrue(errors.get(2).contains("slot"), errors.get(2));
        assertTrue(errors.get(3).contains("tag stands alone"), errors.get(3));
        assertTrue(errors.get(4).contains("at least one"), errors.get(4));
        assertTrue(errors.get(5).contains("operation"), errors.get(5));
        assertTrue(errors.get(6).contains("already changed"), errors.get(6));
        assertTrue(errors.get(12).contains("modjs:h") && errors.get(12).contains("supportedItems is required"), errors.get(12));
        assertTrue(errors.get(13).contains("modjs:i") && errors.get(13).contains("maximum cost"), errors.get(13));
        assertTrue(RegistryManager.enchantments().isEmpty() || RegistryManager.enchantments().stream().noneMatch(e -> e.id().equals("h")),
            "an enchantment without supported items is dropped");
    }

    @Test
    void enchantmentsNeedMinecraft121() {
        PlatformBinding.configure("1.20.1", false, id -> false);
        List<String> errors = collect("StartupEvents.registry('enchantment', event => event.create('frostbite_touch').supportedItems('stick'));");
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("1.21") && errors.get(0).contains("1.20.1"), errors.get(0));
        assertTrue(RegistryManager.enchantments().isEmpty());
        PlatformBinding.configure("1.21.1", false, id -> false);
        EventGroups.clear(ScriptType.STARTUP);
        ScriptManager.of(ScriptType.STARTUP).reload();
        assertEquals(List.of(), collect("StartupEvents.registry('enchantment', event => event.create('frostbite_touch').supportedItems('stick'));"));
        assertEquals(1, RegistryManager.enchantments().size());
    }

    @Test
    void rulesNormalizeAndValidate() {
        assertEquals("add_value", ContentRules.dataOperation("add"));
        assertEquals("add_multiplied_base", ContentRules.dataOperation("Multiply_Base"));
        assertEquals("add_multiplied_total", ContentRules.dataOperation("multiply_total"));
        assertThrows(IllegalArgumentException.class, () -> ContentRules.dataOperation("set"));
        assertEquals("always", ContentRules.scaling(" ALWAYS "));
        assertEquals("poking", ContentRules.damageEffects("poking"));
        assertEquals("armor", ContentRules.slotGroup("armor"));
        assertThrows(IllegalArgumentException.class, () -> ContentRules.range(Double.NaN, 0, 1, "x"));
        assertEquals(3, ContentRules.intRange(3, 1, 5, "x"));
        assertThrows(IllegalArgumentException.class, () -> ContentRules.intRange(6, 1, 5, "x"));
    }
}
