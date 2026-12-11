package com.itmecasey.modjs.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobEffectsTest {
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
    }

    private static List<String> collect(String source) {
        ScriptManager.of(ScriptType.STARTUP).eval(source, "effects-test.js");
        RegistryManager.collect();
        return ScriptManager.of(ScriptType.STARTUP).errors();
    }

    private static MobEffectBuilderJS effect(String id) {
        return RegistryManager.mobEffect(id);
    }

    private static PotionBuilderJS potion(String id) {
        return RegistryManager.potions().stream().filter(p -> p.fullId().equals(id)).findFirst().orElse(null);
    }

    @Test
    void anEffectComesFromTheRegistryEventWithItsSettingsAndCallbacks() {
        assertEquals(List.of(), collect("StartupEvents.registry('mob_effect', event => {"
            + " event.create('frost').displayName('Frost').category('harmful').color(0x88CCFF).instant(false)"
            + ".attribute('minecraft:movement_speed', -0.15, 'multiply_base').attribute('attack_damage', 2)"
            + ".onTick(20, (entity, amplifier) => {}).onApplied((e, a) => {}).onRemoved((e, a) => {});"
            + " event.create('mypack:plain'); });"));
        MobEffectBuilderJS frost = effect("modjs:frost");
        assertNotNull(frost);
        assertEquals("Frost", frost.displayName());
        assertEquals("harmful", frost.category());
        assertEquals(0x88CCFF, frost.color());
        assertFalse(frost.isInstant());
        assertEquals(20, frost.tickInterval());
        assertNotNull(frost.tickFunction());
        assertNotNull(frost.appliedFunction());
        assertNotNull(frost.removedFunction());
        assertEquals(List.of(new MobEffectBuilderJS.AttributeChange("minecraft:movement_speed", -0.15, "multiply_base"),
            new MobEffectBuilderJS.AttributeChange("minecraft:attack_damage", 2.0, "add")), frost.attributes());
        MobEffectBuilderJS plain = effect("mypack:plain");
        assertNotNull(plain);
        assertEquals("Plain", plain.displayName());
        assertEquals("neutral", plain.category());
        assertNull(plain.tickFunction());
        assertEquals(1, plain.tickInterval());
    }

    @Test
    void aPotionHasEffectsAndBrewingRecipes() {
        assertEquals(List.of(), collect("StartupEvents.registry('potion', event => {"
            + " event.create('frost_brew').displayName('Potion of Frost').effect('modjs:frost', 1800, 0).effect('speed', 600, 1)"
            + ".brewedFrom('minecraft:awkward', 'minecraft:snowball').brewedFrom('mypack:other', 'ice'); });"));
        PotionBuilderJS brew = potion("modjs:frost_brew");
        assertNotNull(brew);
        assertEquals("Potion of Frost", brew.displayName());
        assertEquals("modjs.frost_brew", brew.potionName());
        assertEquals(List.of(new PotionBuilderJS.EffectSpec("modjs:frost", 1800, 0), new PotionBuilderJS.EffectSpec("minecraft:speed", 600, 1)), brew.effects());
        assertEquals(List.of(new PotionBuilderJS.BrewSpec("minecraft:awkward", "minecraft:snowball"), new PotionBuilderJS.BrewSpec("mypack:other", "minecraft:ice")),
            brew.brews());
    }

    @Test
    void badValuesAreReportedAsScriptErrors() {
        String[] effects = {
            "event.create('a').category('sparkly')",
            "event.create('b').attribute('minecraft:armor', 1, 'multiply')",
            "event.create('c').onTick(0, () => {})",
            "event.create('d').attribute('minecraft:armor', 1).attribute('minecraft:armor', 2)",
            "event.create('e').attribute('Bad Id', 1)"};
        String[] potions = {
            "event.create('p1').effect('modjs:frost', 0, 0)",
            "event.create('p2').effect('modjs:frost', 100, 256)",
            "event.create('p3').effect('#tag', 100, 0)",
            "event.create('p4').brewedFrom('minecraft:awkward', '')",
            "event.create('p5').brewedFrom('minecraft:awkward', 'minecraft:snowball').brewedFrom('minecraft:awkward', 'minecraft:snowball')"};
        StringBuilder script = new StringBuilder();
        for (String call : effects) {
            script.append("StartupEvents.registry('mob_effect', event => ").append(call).append(");\n");
        }
        for (String call : potions) {
            script.append("StartupEvents.registry('potion', event => ").append(call).append(");\n");
        }
        List<String> errors = collect(script.toString());
        assertEquals(10, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("mob effect modjs:a") && errors.get(0).contains("category"), errors.get(0));
        assertTrue(errors.get(1).contains("operation"), errors.get(1));
        assertTrue(errors.get(2).contains("onTick"), errors.get(2));
        assertTrue(errors.get(3).contains("already changed"), errors.get(3));
        assertTrue(errors.get(5).contains("potion modjs:p1") && errors.get(5).contains("duration"), errors.get(5));
        assertTrue(errors.get(6).contains("amplifier"), errors.get(6));
        assertTrue(errors.get(9).contains("already given"), errors.get(9));
    }

    @Test
    void idsAreCheckedLikeOtherRegistries() {
        List<String> errors = collect("StartupEvents.registry('mob_effect', event => event.create('Bad Id'));"
            + " StartupEvents.registry('mob_effect', event => { event.create('x'); event.create('x'); });"
            + " StartupEvents.registry('potion', event => event.create('minecraft:nope'));");
        assertEquals(3, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("Invalid mob effect id"));
        assertTrue(errors.get(1).contains("Duplicate mob effect id 'modjs:x'"));
        assertTrue(errors.get(2).contains("Invalid potion id"));
    }

    @Test
    void rulesNormalizeAndValidate() {
        assertEquals("minecraft:speed", EffectRules.resourceId("speed", "effect"));
        assertEquals("mypack:frost", EffectRules.resourceId(" mypack:frost ", "effect"));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.resourceId("a:b:c", "effect"));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.resourceId("Upper", "effect"));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.resourceId("", "effect"));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.resourceId(null, "effect"));
        assertEquals("beneficial", EffectRules.category("Beneficial"));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.category("good"));
        assertEquals("multiply_total", EffectRules.operation("MULTIPLY_TOTAL"));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.operation("set"));
        assertEquals(-1, EffectRules.duration(-1));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.duration(0));
        assertEquals(255, EffectRules.amplifier(255));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.amplifier(-1));
        assertThrows(IllegalArgumentException.class, () -> EffectRules.tickInterval(0));
        assertEquals("mypack:effect.frost.movement_speed", EffectRules.modifierId("mypack", "frost", "minecraft:movement_speed"));
        assertEquals("modjs.frost.brew", EffectRules.potionName("modjs", "frost/brew"));
        assertEquals(0x112233, EffectRules.normalizeColor(0xFF112233));
    }

    @Test
    void potionNamesFollowTheVanillaPattern() {
        assertEquals(new EffectRules.Forms("Potion of Frost", "Splash Potion of Frost", "Lingering Potion of Frost", "Arrow of Frost"),
            EffectRules.potionForms("Potion of Frost"));
        assertEquals(new EffectRules.Forms("Frost Draught", "Splash Frost Draught", "Lingering Frost Draught", "Arrow of Frost Draught"),
            EffectRules.potionForms("Frost Draught"));
    }

    @Test
    void namesAndIconsAreWritten() {
        collect("StartupEvents.registry('mob_effect', event => { event.create('mypack:frost').displayName('Frost').color(0x88CCFF); event.create('own').displayName('Own'); });"
            + " StartupEvents.registry('potion', event => { event.create('mypack:frost_brew').displayName('Potion of Frost'); event.create('plain'); });");
        GeneratedData data = new GeneratedData();
        byte[] own = {1, 2, 3};
        data.putBytes("modjs", "textures/mob_effect/own.png", own);
        RegistryManager.writeAssets(data);
        JsonObject mypack = JsonParser.parseString(new String(data.get("mypack", "lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("Frost", mypack.get("effect.mypack.frost").getAsString());
        assertEquals("Potion of Frost", mypack.get("item.minecraft.potion.effect.mypack.frost_brew").getAsString());
        assertEquals("Splash Potion of Frost", mypack.get("item.minecraft.splash_potion.effect.mypack.frost_brew").getAsString());
        assertEquals("Lingering Potion of Frost", mypack.get("item.minecraft.lingering_potion.effect.mypack.frost_brew").getAsString());
        assertEquals("Arrow of Frost", mypack.get("item.minecraft.tipped_arrow.effect.mypack.frost_brew").getAsString());
        JsonObject modjs = JsonParser.parseString(new String(data.get("modjs", "lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("Own", modjs.get("effect.modjs.own").getAsString());
        assertEquals("Potion of Plain", modjs.get("item.minecraft.potion.effect.modjs.plain").getAsString());
        assertTrue(data.has("mypack", "textures/mob_effect/frost.png"), "a default icon is written when the pack has none");
        assertArrayEquals(own, data.get("modjs", "textures/mob_effect/own.png"), "the pack's own icon is kept");
    }
}
