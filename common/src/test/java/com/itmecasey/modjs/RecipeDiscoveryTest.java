package com.itmecasey.modjs;

import com.google.gson.JsonObject;
import com.itmecasey.modjs.recipe.RecipeChanges;
import com.itmecasey.modjs.recipe.RecipeDiscovery;
import com.itmecasey.modjs.recipe.RecipeFilter;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RecipeDiscoveryTest {
    @Test
    void tracksUnmatchedLiteralRemovalsAndSuggestsMatches() {
        RecipeChanges.reset();
        RecipeFilter missing = RecipeFilter.of("crabbersdelight:fish_bones");
        assertEquals("crabbersdelight:fish_bones", missing.exactId());

        JsonObject cutting = new JsonObject();
        cutting.addProperty("type", "farmersdelight:cutting");
        JsonObject result = new JsonObject();
        result.addProperty("id", "crabbersdelight:fish_bones");
        cutting.add("result", result);

        Map<String, JsonObject> sources = new LinkedHashMap<>();
        sources.put("crabbersdelight:cutting/cod", cutting);

        List<String> suggestions = RecipeDiscovery.suggest("crabbersdelight:fish_bones", sources, 5);
        assertEquals(List.of("crabbersdelight:cutting/cod"), suggestions);

        List<String> search = RecipeDiscovery.search(sources.keySet(), sources, "fish_bones", 10);
        assertEquals(1, search.size());
        assertTrue(search.get(0).contains("crabbersdelight:cutting/cod"));
    }
}
