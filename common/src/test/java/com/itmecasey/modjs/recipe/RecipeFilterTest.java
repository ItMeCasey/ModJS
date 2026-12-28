package com.itmecasey.modjs.recipe;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

import static org.junit.jupiter.api.Assertions.*;

class RecipeFilterTest {
    private static final String CLAY_CUP = """
        {"type":"minecraft:crafting_shaped","key":{"C":{"item":"minecraft:clay_ball"}},"pattern":["C"],"result":{"item":"java_delight:cup_empty"}}
        """;
    private static final String CLAY_BOWL = """
        {"type":"minecraft:crafting_shaped","key":{"C":{"item":"minecraft:clay_ball"}},"pattern":["C"],"result":{"item":"java_delight:bowl_empty"}}
        """;

    private static RecipeFilter evalFilter(String js) {
        Context cx = Context.enter();
        try {
            Scriptable scope = cx.initSafeStandardObjects();
            return RecipeFilter.of(cx.evaluateString(scope, "(" + js + ")", "test.js", 1, null));
        } finally {
            Context.exit();
        }
    }

    @Test
    void singleIdWithInputMatchesOnlyTargetRecipe() {
        RecipeFilter filter = evalFilter("{ id: 'java_delight:cup_empty', input: 'minecraft:clay_ball' }");
        assertTrue(filter.matches("java_delight:cup_empty", JsonParser.parseString(CLAY_CUP).getAsJsonObject()));
        assertFalse(filter.matches("java_delight:bowl_empty", JsonParser.parseString(CLAY_BOWL).getAsJsonObject()));
    }

    @Test
    void arrayOfIdsMatchesAnyListedRecipeOnly() {
        RecipeFilter filter = evalFilter("{ id: ['java_delight:cup_empty', 'other:item'], input: 'minecraft:clay_ball' }");
        assertTrue(filter.matches("java_delight:cup_empty", JsonParser.parseString(CLAY_CUP).getAsJsonObject()));
        assertFalse(filter.matches("java_delight:bowl_empty", JsonParser.parseString(CLAY_BOWL).getAsJsonObject()));
    }

    @Test
    void outputArrayMatchesAnyListedOutput() {
        RecipeFilter filter = evalFilter("{ output: ['java_delight:cup_empty', 'other:item'], input: 'minecraft:clay_ball' }");
        assertTrue(filter.matches("java_delight:crafting/cup", JsonParser.parseString(CLAY_CUP).getAsJsonObject()));
        assertFalse(filter.matches("java_delight:crafting/bowl", JsonParser.parseString(CLAY_BOWL).getAsJsonObject()));
    }
}
