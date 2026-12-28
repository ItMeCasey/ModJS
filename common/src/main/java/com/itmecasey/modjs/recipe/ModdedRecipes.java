package com.itmecasey.modjs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.item.ItemRef;
import com.itmecasey.modjs.json.JsonUtil;
import org.mozilla.javascript.Context;

import java.util.List;
import java.util.Locale;

/**
 * Lightweight, dependency-free JSON recipe builders for popular content mods
 * ({@code event.modded('create').crushing(...)}), returning standard {@link RecipeBuilderJS}
 * instances so {@code .id(...)} works identically to vanilla recipe builders.
 */
public final class ModdedRecipes {
    private final RecipesEventJS event;
    private final String modId;

    ModdedRecipes(RecipesEventJS event, String rawModId) {
        if (rawModId == null || rawModId.isBlank()) {
            throw Context.reportRuntimeError("event.modded(modId) requires a mod id such as 'create'");
        }
        this.event = event;
        this.modId = rawModId.trim().toLowerCase(Locale.ROOT);
    }

    public String modId() {
        return modId;
    }

    /** Create/Mekanism crushing helper. */
    public RecipeBuilderJS crushing(Object output, Object input) {
        return switch (modId) {
            case "create" -> createProcessing("create:crushing", output, input, 250);
            case "mekanism" -> mekanismItemToItem("mekanism:crushing", output, input);
            default -> throw Context.reportRuntimeError("modded('" + modId + "').crushing is not defined; use event.custom(...)");
        };
    }

    /** Create milling helper. */
    public RecipeBuilderJS milling(Object output, Object input) {
        if (!"create".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').milling is only defined for 'create'");
        }
        return createProcessing("create:milling", output, input, 150);
    }

    /** Create pressing helper. */
    public RecipeBuilderJS pressing(Object output, Object input) {
        if (!"create".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').pressing is only defined for 'create'");
        }
        return createProcessing("create:pressing", output, input, 0);
    }

    /** Create mixing helper. */
    public RecipeBuilderJS mixing(Object output, Object inputs) {
        if (!"create".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').mixing is only defined for 'create'");
        }
        return createProcessing("create:mixing", output, inputs, 0);
    }

    /** Mekanism enriching helper. */
    public RecipeBuilderJS enriching(Object output, Object input) {
        if (!"mekanism".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').enriching is only defined for 'mekanism'");
        }
        return mekanismItemToItem("mekanism:enriching", output, input);
    }

    /** Thermal pulverizer helper. */
    public RecipeBuilderJS pulverizer(Object outputs, Object input) {
        if (!"thermal".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').pulverizer is only defined for 'thermal'");
        }
        JsonObject json = new JsonObject();
        json.addProperty("type", "thermal:pulverizer");
        json.add("ingredient", RecipeJson.ingredient(input));
        json.add("result", resultArray(outputs));
        return event.custom(json);
    }

    /** Thermal induction smelter helper. */
    public RecipeBuilderJS smelter(Object outputs, Object inputs) {
        if (!"thermal".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').smelter is only defined for 'thermal'");
        }
        JsonObject json = new JsonObject();
        json.addProperty("type", "thermal:smelter");
        json.add("ingredients", ingredientArray(inputs));
        json.add("result", resultArray(outputs));
        return event.custom(json);
    }

    /** Create / Farmer's Delight cutting helper. */
    public RecipeBuilderJS cutting(Object outputs, Object input, Object tool) {
        if (!"farmersdelight".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').cutting(outputs, input, tool) is only defined for 'farmersdelight'");
        }
        JsonObject json = new JsonObject();
        json.addProperty("type", "farmersdelight:cutting");
        json.add("ingredients", ingredientArray(input));
        json.add("tool", RecipeJson.ingredient(tool));
        json.add("result", resultArray(outputs));
        return event.custom(json);
    }

    /** Create cutting helper (2-arg form). */
    public RecipeBuilderJS cutting(Object outputs, Object input) {
        if (!"create".equals(modId)) {
            throw Context.reportRuntimeError("modded('" + modId + "').cutting(outputs, input) is only defined for 'create'");
        }
        return createProcessing("create:cutting", outputs, input, 50);
    }

    private RecipeBuilderJS createProcessing(String type, Object outputs, Object inputs, int processingTime) {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        json.add("ingredients", ingredientArray(inputs));
        json.add("results", resultArray(outputs));
        if (processingTime > 0) {
            json.addProperty("processingTime", processingTime);
        }
        return event.custom(json);
    }

    private RecipeBuilderJS mekanismItemToItem(String type, Object output, Object input) {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        JsonObject inputObj = new JsonObject();
        inputObj.add("ingredient", RecipeJson.ingredient(input));
        json.add("input", inputObj);
        ItemRef ref = ItemRef.parse(output);
        JsonObject outObj = new JsonObject();
        outObj.addProperty("item", ref.id());
        if (ref.count() > 1) {
            outObj.addProperty("count", ref.count());
        }
        json.add("output", outObj);
        return event.custom(json);
    }

    private static JsonArray ingredientArray(Object raw) {
        JsonArray arr = new JsonArray();
        List<Object> list = RecipeJson.asList(raw);
        for (Object item : list) {
            arr.add(RecipeJson.ingredient(item));
        }
        return arr;
    }

    private static JsonArray resultArray(Object raw) {
        JsonArray arr = new JsonArray();
        List<Object> list = RecipeJson.asList(raw);
        for (Object item : list) {
            String text = JsonUtil.asString(item);
            if (text != null) {
                ItemRef ref = ItemRef.parse(text);
                JsonObject obj = new JsonObject();
                obj.addProperty("item", ref.id());
                if (ref.count() > 1) {
                    obj.addProperty("count", ref.count());
                }
                arr.add(obj);
            } else {
                arr.add(JsonUtil.toJson(item));
            }
        }
        return arr;
    }
}
