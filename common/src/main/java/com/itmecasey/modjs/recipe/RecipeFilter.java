package com.itmecasey.modjs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.format.VersionFormat;
import com.itmecasey.modjs.json.JsonUtil;
import org.mozilla.javascript.NativeArray;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Selects recipes the way KubeJS does: an object whose keys must all match ({@code id}, {@code mod}, {@code type},
 * {@code group}, {@code output}, {@code input}), an array meaning "any of", or {@code {not: filter}}.
 * Matching runs on the recipe's serialized JSON, so it works for every recipe type.
 */
public final class RecipeFilter {
    public record Target(String id, JsonObject json) {
    }

    private final Predicate<Target> predicate;
    private final String exactId;

    private RecipeFilter(Predicate<Target> predicate) {
        this(predicate, null);
    }

    private RecipeFilter(Predicate<Target> predicate, String exactId) {
        this.predicate = predicate;
        this.exactId = exactId;
    }

    /** Returns the normalized recipe ID when this filter matches a single literal ID, or {@code null} otherwise. */
    public String exactId() {
        return exactId;
    }

    public boolean matches(String id, JsonObject json) {
        return predicate.test(new Target(id, json));
    }

    public static RecipeFilter of(Object raw) {
        Object value = JsonUtil.unwrap(raw);
        if (value instanceof NativeArray || value instanceof List<?>) {
            List<RecipeFilter> any = new ArrayList<>();
            for (Object entry : RecipeJson.asList(value)) {
                any.add(of(entry));
            }
            return new RecipeFilter(target -> any.stream().anyMatch(f -> f.predicate.test(target)));
        }
        String text = JsonUtil.asString(value);
        if (text != null) {
            String normalized = text.contains(":") ? text : "minecraft:" + text;
            return new RecipeFilter(target -> target.id().equals(normalized), normalized);
        }
        List<Predicate<Target>> all = new ArrayList<>();
        Object id = JsonUtil.property(value, "id");
        String singleExactId = null;
        if (id != null) {
            List<String> wantedIds = new ArrayList<>();
            for (Object entry : RecipeJson.asList(id)) {
                String wanted = JsonUtil.asString(entry);
                if (wanted == null || wanted.isBlank()) {
                    throw new IllegalArgumentException("Expected a recipe id string for 'id', got " + entry);
                }
                wantedIds.add(wanted.contains(":") ? wanted : "minecraft:" + wanted);
            }
            if (wantedIds.isEmpty()) {
                throw new IllegalArgumentException("Empty 'id' list in recipe filter");
            }
            if (wantedIds.size() == 1) {
                singleExactId = wantedIds.get(0);
            }
            java.util.Set<String> idSet = java.util.Set.copyOf(wantedIds);
            all.add(t -> idSet.contains(t.id()));
        }
        Object modRaw = JsonUtil.property(value, "mod");
        if (modRaw != null) {
            List<String> prefixes = new ArrayList<>();
            for (Object entry : RecipeJson.asList(modRaw)) {
                String m = JsonUtil.asString(entry);
                if (m != null && !m.isBlank()) {
                    prefixes.add(m + ":");
                }
            }
            if (!prefixes.isEmpty()) {
                all.add(t -> prefixes.stream().anyMatch(p -> t.id().startsWith(p)));
            }
        }
        Object typeRaw = JsonUtil.property(value, "type");
        if (typeRaw != null) {
            java.util.Set<String> types = new java.util.HashSet<>();
            for (Object entry : RecipeJson.asList(typeRaw)) {
                String tp = JsonUtil.asString(entry);
                if (tp != null && !tp.isBlank()) {
                    types.add(tp.contains(":") ? tp : "minecraft:" + tp);
                }
            }
            if (!types.isEmpty()) {
                all.add(t -> types.contains(string(t.json(), "type")));
            }
        }
        Object groupRaw = JsonUtil.property(value, "group");
        if (groupRaw != null) {
            java.util.Set<String> groups = new java.util.HashSet<>();
            for (Object entry : RecipeJson.asList(groupRaw)) {
                String g = JsonUtil.asString(entry);
                if (g != null && !g.isBlank()) {
                    groups.add(g);
                }
            }
            if (!groups.isEmpty()) {
                all.add(t -> groups.contains(string(t.json(), "group")));
            }
        }
        Object output = JsonUtil.property(value, "output");
        if (output != null) {
            java.util.Set<String> wantedOutputs = new java.util.HashSet<>();
            for (Object entry : RecipeJson.asList(output)) {
                wantedOutputs.add(outputId(entry));
            }
            if (!wantedOutputs.isEmpty()) {
                all.add(t -> wantedOutputs.contains(resultId(t.json()))
                    || (MachineRecipeJson.isCustom(t.json()) && MachineRecipeJson.outputIds(t.json()).stream().anyMatch(wantedOutputs::contains)));
            }
        }
        Object input = JsonUtil.property(value, "input");
        if (input != null) {
            List<String> wantedInputs = new ArrayList<>();
            for (Object entry : RecipeJson.asList(input)) {
                String textIn = JsonUtil.asString(entry);
                if (textIn == null) {
                    throw new IllegalArgumentException("Expected an item id or #tag for 'input', got " + entry);
                }
                wantedInputs.add(textIn.startsWith("#") ? textIn : com.itmecasey.modjs.item.ItemRef.of(textIn).id());
            }
            if (wantedInputs.isEmpty()) {
                throw new IllegalArgumentException("Empty 'input' list in recipe filter");
            }
            all.add(t -> {
                if (MachineRecipeJson.isCustom(t.json())) {
                    List<String> tokens = MachineRecipeJson.inputTokens(t.json());
                    return wantedInputs.stream().anyMatch(tokens::contains);
                }
                return wantedInputs.stream().anyMatch(w -> containsIngredient(t.json(), w));
            });
        }
        Object not = JsonUtil.property(value, "not");
        if (not != null) {
            RecipeFilter inner = of(not);
            all.add(t -> !inner.predicate.test(t));
        }
        Object or = JsonUtil.property(value, "or");
        if (or != null) {
            RecipeFilter inner = of(or);
            all.add(inner.predicate);
        }
        if (all.isEmpty()) {
            throw new IllegalArgumentException("Empty recipe filter");
        }
        return new RecipeFilter(target -> all.stream().allMatch(p -> p.test(target)), all.size() == 1 ? singleExactId : null);
    }

    private static String outputId(Object output) {
        String text = JsonUtil.asString(output);
        if (text != null) {
            return text.startsWith("#") ? text : com.itmecasey.modjs.item.ItemRef.of(text).id();
        }
        return com.itmecasey.modjs.item.ItemRef.parse(output).id();
    }

    private static String string(JsonObject json, String key) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
    }

    /** The id of the recipe result, handling both {@code "result": "id"} and {@code "result": {"id": ...}}. */
    public static String resultId(JsonObject json) {
        JsonElement result = json.get("result");
        if (result == null) {
            if (MachineRecipeJson.isCustom(json)) {
                List<String> outputs = MachineRecipeJson.outputIds(json);
                return outputs.isEmpty() ? null : outputs.get(0);
            }
            return null;
        }
        if (result.isJsonPrimitive()) {
            return result.getAsString();
        }
        if (result.isJsonObject()) {
            JsonObject object = result.getAsJsonObject();
            JsonElement id = object.has("id") ? object.get("id") : object.get("item");
            return id != null && id.isJsonPrimitive() ? id.getAsString() : null;
        }
        return null;
    }

    private static boolean containsIngredient(JsonElement element, String wanted) {
        String token = VersionFormat.current().ingredientToken(element);
        if (token != null) {
            return token.equals(wanted);
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                if (containsIngredient(child, wanted)) {
                    return true;
                }
            }
            return false;
        }
        if (element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("result") || entry.getKey().equals("type")) {
                    continue;
                }
                if (containsIngredient(entry.getValue(), wanted)) {
                    return true;
                }
            }
        }
        return false;
    }
}
