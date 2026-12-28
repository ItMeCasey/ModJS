package com.itmecasey.modjs.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.json.JsonUtil;
import org.junit.jupiter.api.Test;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RealModpackRecipesTest {
    private static final String CREATE_CRUSHING = """
        {"type":"create:crushing","ingredients":[{"item":"minecraft:cobblestone"}],"results":[{"item":"minecraft:gravel"},{"chance":0.12,"item":"minecraft:flint"}],"processingTime":250}
        """;
    private static final String FARMERS_DELIGHT_CUTTING = """
        {"type":"farmersdelight:cutting","ingredients":[{"item":"minecraft:beef"}],"tool":{"tag":"forge:tools/knives"},"result":[{"item":"farmersdelight:minced_beef","count":2}]}
        """;
    private static final String MEKANISM_ENRICHING = """
        {"type":"mekanism:enriching","input":{"ingredient":{"tag":"forge:ores/iron"}},"output":{"item":"mekanism:dust_iron","count":2}}
        """;
    private static final String THERMAL_SMELTER = """
        {"type":"thermal:smelter","ingredients":[{"item":"minecraft:copper_ingot","count":3},{"item":"minecraft:tin_ingot"}],"result":[{"item":"thermal:bronze_ingot","count":4}],"energy":4000}
        """;
    private static final String IE_CRUSHER = """
        {"type":"immersiveengineering:crusher","input":{"item":"minecraft:sandstone"},"result":{"item":"minecraft:sand","count":4},"energy":1600}
        """;
    private static final String AE2_INSCRIBER = """
        {"type":"ae2:inscriber","mode":"press","ingredients":{"top":{"item":"ae2:calculation_processor_press"},"middle":{"item":"ae2:certus_quartz_crystal"}},"result":{"item":"ae2:printed_calculation_processor"}}
        """;

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    void jsonUtilPropertySupportsBothJavaMapAndRhinoScriptable() {
        assertEquals("create:crushing", JsonUtil.property(Map.of("type", "create:crushing"), "type"));
        Context cx = Context.enter();
        try {
            Scriptable scope = cx.initSafeStandardObjects();
            Object obj = cx.evaluateString(scope, "({ type: 'ae2:inscriber', count: 4 })", "test.js", 1, null);
            assertEquals("ae2:inscriber", JsonUtil.property(obj, "type"));
            assertNull(JsonUtil.property(obj, "missing"));
        } finally {
            Context.exit();
        }
    }

    @Test
    void recipeFilterMatchesRealModpackRecipeShapes() {
        RecipeFilter fCreate = RecipeFilter.of(Map.of("type", "create:crushing", "input", "minecraft:cobblestone"));
        assertTrue(fCreate.matches("create:crushing/cobblestone", parse(CREATE_CRUSHING)));
        assertFalse(fCreate.matches("ae2:inscriber/calc", parse(AE2_INSCRIBER)));

        RecipeFilter fMultiMod = RecipeFilter.of(Map.of("mod", List.of("farmersdelight", "thermal")));
        assertTrue(fMultiMod.matches("farmersdelight:cutting/beef", parse(FARMERS_DELIGHT_CUTTING)));
        assertTrue(fMultiMod.matches("thermal:machines/smelter/bronze", parse(THERMAL_SMELTER)));
        assertFalse(fMultiMod.matches("mekanism:enriching/iron", parse(MEKANISM_ENRICHING)));

        RecipeFilter fMultiType = RecipeFilter.of(Map.of("type", List.of("immersiveengineering:crusher", "ae2:inscriber")));
        assertTrue(fMultiType.matches("immersiveengineering:crusher/sandstone", parse(IE_CRUSHER)));
        assertTrue(fMultiType.matches("ae2:inscriber/calc", parse(AE2_INSCRIBER)));
        assertFalse(fMultiType.matches("create:crushing/cobblestone", parse(CREATE_CRUSHING)));
    }

    @Test
    void recipeChangesTracksUnmatchedExactIdReplacements() {
        RecipeChanges.reset();
        RecipeChanges changes = RecipeChanges.current();
        changes.replaceInput(RecipeFilter.of(Map.of("id", "mypack:nonexistent_recipe")), "minecraft:clay_ball", "minecraft:brick");
        changes.apply("create:crushing/cobblestone", parse(CREATE_CRUSHING));
        assertEquals(List.of("mypack:nonexistent_recipe"), changes.unmatchedReplacementIds());
    }

    @Test
    void moddedRecipeBuildersEmitValidJson() {
        RecipesEventJS event = new RecipesEventJS();
        event.modded("create").crushing(List.of("minecraft:gravel"), "minecraft:cobblestone").id("pack:crush_cobble");
        event.modded("mekanism").enriching("2x mekanism:dust_iron", "#forge:ores/iron").id("pack:enrich_iron");
        event.modded("thermal").pulverizer("2x minecraft:sand", "minecraft:sandstone").id("pack:pulv_sandstone");
        event.modded("farmersdelight").cutting("2x farmersdelight:minced_beef", "minecraft:beef", "#forge:tools/knives").id("pack:cut_beef");
        assertEquals(4, event.count());
    }
}
