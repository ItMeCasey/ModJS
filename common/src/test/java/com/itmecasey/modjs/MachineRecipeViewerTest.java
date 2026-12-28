package com.itmecasey.modjs;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.client.RecipeViewerEventJS;
import com.itmecasey.modjs.recipe.MachineRecipe;
import com.itmecasey.modjs.recipe.MachineRecipeViewer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MachineRecipeViewerTest {
    @Test
    void generatesViewerPagesAndSupportsHideRecipes() {
        MachineRecipeViewer.reset();
        JsonObject json = new JsonObject();
        JsonArray ingredients = new JsonArray();
        ingredients.add("minecraft:iron_ore");
        json.add("ingredients", ingredients);
        JsonArray results = new JsonArray();
        JsonObject out = new JsonObject();
        out.addProperty("id", "minecraft:raw_iron");
        out.addProperty("count", 2);
        out.addProperty("chance", 0.5);
        results.add(out);
        json.add("results", results);
        json.addProperty("time", 100);

        MachineRecipe parsed = MachineRecipe.parse("modjs:crushing", json, 2, 2);
        MachineRecipeViewer.record(parsed);

        var pages = MachineRecipeViewer.viewerInformation();
        assertTrue(pages.containsKey("minecraft:iron_ore"));
        assertTrue(pages.containsKey("minecraft:raw_iron"));
        assertEquals("modjs:crushing: minecraft:iron_ore -> 2x minecraft:raw_iron (50%) [100t]", pages.get("minecraft:iron_ore").get(0));

        RecipeViewerEventJS.HideRecipes hide = new RecipeViewerEventJS.HideRecipes();
        hide.hide("crafting", "bread", "modjs:foo");
        assertEquals(List.of("minecraft:bread", "modjs:foo"), hide.byCategory().get("minecraft:crafting"));

        String encoded = MachineRecipeViewer.toSyncJson();
        MachineRecipeViewer.reset();
        assertFalse(MachineRecipeViewer.hasAny());
        MachineRecipeViewer.applySyncJson(encoded);
        assertTrue(MachineRecipeViewer.hasAny());
        assertEquals("modjs:crushing: minecraft:iron_ore -> 2x minecraft:raw_iron (50%) [100t]",
            MachineRecipeViewer.viewerInformation().get("minecraft:iron_ore").get(0));
    }
}
