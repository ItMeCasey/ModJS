package com.itmecasey.modjs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.registry.RegistryManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Reads and rewrites the JSON of recipes whose type a script registered ({@code ingredients} and {@code results} lists). The
 * recipe filters, replacements and the unifier call it so those lists are handled as items and tags, never as free text.
 */
public final class MachineRecipeJson {
    private MachineRecipeJson() {
    }

    /** Whether the JSON is a recipe of a script-registered recipe type. */
    public static boolean isCustom(JsonObject json) {
        JsonElement type = json.get("type");
        return type != null && type.isJsonPrimitive() && RegistryManager.recipeType(type.getAsString()) != null;
    }

    /** The items and {@code #tags} the recipe takes. */
    public static List<String> inputTokens(JsonObject json) {
        List<String> out = new ArrayList<>();
        JsonElement list = json.get("ingredients");
        if (list != null && list.isJsonArray()) {
            for (JsonElement entry : list.getAsJsonArray()) {
                String token = tokenOf(entry);
                if (token != null) {
                    out.add(token);
                }
            }
        }
        return out;
    }

    /** The item ids the recipe gives. */
    public static List<String> outputIds(JsonObject json) {
        List<String> out = new ArrayList<>();
        JsonElement list = json.get("results");
        if (list != null && list.isJsonArray()) {
            for (JsonElement entry : list.getAsJsonArray()) {
                String id = resultOf(entry);
                if (id != null) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    private static String tokenOf(JsonElement entry) {
        if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
            return withoutCount(entry.getAsString());
        }
        if (entry.isJsonObject()) {
            JsonObject object = entry.getAsJsonObject();
            if (object.has("item") && object.get("item").isJsonPrimitive()) {
                return withoutCount(object.get("item").getAsString());
            }
            if (object.has("tag") && object.get("tag").isJsonPrimitive()) {
                String tag = object.get("tag").getAsString();
                return tag.startsWith("#") ? tag : "#" + tag;
            }
        }
        return null;
    }

    private static String resultOf(JsonElement entry) {
        if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
            return withoutCount(entry.getAsString());
        }
        if (entry.isJsonObject()) {
            JsonObject object = entry.getAsJsonObject();
            JsonElement id = object.has("id") ? object.get("id") : object.get("item");
            if (id != null && id.isJsonPrimitive()) {
                return id.getAsString();
            }
        }
        return null;
    }

    private static String withoutCount(String text) {
        int star = text.lastIndexOf('*');
        return (star > 0 ? text.substring(0, star) : text).trim();
    }

    /** Rewrites ingredient items and tags through {@code mapper} (null keeps one); counts stay. Returns whether anything changed. */
    public static boolean mapIngredients(JsonObject json, UnaryOperator<String> mapper) {
        JsonElement list = json.get("ingredients");
        if (list == null || !list.isJsonArray()) {
            return false;
        }
        boolean changed = false;
        JsonArray array = list.getAsJsonArray();
        for (int i = 0; i < array.size(); i++) {
            JsonElement entry = array.get(i);
            String token = tokenOf(entry);
            String mapped = token == null ? null : mapper.apply(token);
            if (mapped == null || mapped.equals(token)) {
                continue;
            }
            changed = true;
            if (entry.isJsonPrimitive()) {
                String text = entry.getAsString();
                int star = text.lastIndexOf('*');
                array.set(i, new com.google.gson.JsonPrimitive(star > 0 ? mapped + text.substring(star) : mapped));
            } else {
                JsonObject object = entry.getAsJsonObject();
                object.remove("item");
                object.remove("tag");
                if (mapped.startsWith("#")) {
                    object.addProperty("tag", mapped.substring(1));
                } else {
                    object.addProperty("item", mapped);
                }
            }
        }
        return changed;
    }

    /** Rewrites result item ids through {@code mapper} (null keeps one). Returns whether anything changed. */
    public static boolean mapResults(JsonObject json, UnaryOperator<String> mapper) {
        JsonElement list = json.get("results");
        if (list == null || !list.isJsonArray()) {
            return false;
        }
        boolean changed = false;
        JsonArray array = list.getAsJsonArray();
        for (int i = 0; i < array.size(); i++) {
            JsonElement entry = array.get(i);
            String id = resultOf(entry);
            String mapped = id == null ? null : mapper.apply(id);
            if (mapped == null || mapped.equals(id)) {
                continue;
            }
            changed = true;
            if (entry.isJsonPrimitive()) {
                String text = entry.getAsString();
                int star = text.lastIndexOf('*');
                array.set(i, new com.google.gson.JsonPrimitive(star > 0 ? mapped + text.substring(star) : mapped));
            } else {
                JsonObject object = entry.getAsJsonObject();
                object.addProperty(object.has("id") ? "id" : "item", mapped);
            }
        }
        return changed;
    }
}
