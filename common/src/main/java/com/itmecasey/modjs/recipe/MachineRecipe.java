package com.itmecasey.modjs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The plain data of a recipe of a script-registered recipe type (see {@code StartupEvents.registry('recipe_type', ...)}):
 * ingredients (an item or a tag, with a count), results (an item, a count and a chance), a time and free-form data.
 * It holds no Minecraft classes, so every loader and version reads recipe JSON the same way.
 */
public record MachineRecipe(String type, List<Input> ingredients, List<Output> results, int time, JsonObject data) {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    /** The largest count an ingredient or result may ask for. */
    public static final int MAX_COUNT = 1_000_000;

    public MachineRecipe {
        ingredients = List.copyOf(ingredients);
        results = List.copyOf(results);
        data = data == null ? new JsonObject() : data.deepCopy();
    }

    /** One ingredient: exactly one of {@code item} and {@code tag} is set; the tag has no leading {@code #}. */
    public record Input(String item, String tag, int count) {
        public boolean isTag() {
            return tag != null;
        }

        /** The item id, or the tag with a leading {@code #}. */
        public String token() {
            return isTag() ? "#" + tag : item;
        }
    }

    /** One result: an item, how many, and the chance (0 to 1) that it is produced. */
    public record Output(String id, int count, double chance) {
    }

    /** Adds {@code minecraft:} to an id without a namespace and checks the result; throws {@link IllegalArgumentException} when it is not an id. */
    public static String normalizeId(String raw, String what) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(what + " cannot be empty");
        }
        String id = raw.trim();
        if (id.indexOf(':') < 0) {
            id = "minecraft:" + id;
        }
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid " + what + " '" + raw + "': use lowercase letters, digits, _ . - and one ':'");
        }
        return id;
    }

    /**
     * Reads recipe JSON. {@code maxInputs} and {@code maxOutputs} are the type's hints (0 or less means no limit).
     * Ingredients are objects {@code {"item": id | "tag": id, "count": n}} or the strings {@code "id"}, {@code "#tag"}, {@code "id*4"};
     * results are {@code {"id": id, "count": n, "chance": 0..1}} or strings. Throws {@link IllegalArgumentException} with a readable message.
     */
    public static MachineRecipe parse(String type, JsonObject json, int maxInputs, int maxOutputs) {
        JsonElement rawIngredients = json.get("ingredients");
        if (rawIngredients == null || !rawIngredients.isJsonArray() || rawIngredients.getAsJsonArray().isEmpty()) {
            throw new IllegalArgumentException("'ingredients' must be a list with at least one entry");
        }
        List<Input> inputs = new ArrayList<>();
        int index = 0;
        for (JsonElement entry : rawIngredients.getAsJsonArray()) {
            inputs.add(parseInput(entry, "ingredients[" + index++ + "]"));
        }
        if (maxInputs > 0 && inputs.size() > maxInputs) {
            throw new IllegalArgumentException(type + " takes at most " + maxInputs + " ingredients, this recipe has " + inputs.size());
        }
        List<Output> outputs = new ArrayList<>();
        JsonElement rawResults = json.get("results");
        if (rawResults != null) {
            if (!rawResults.isJsonArray()) {
                throw new IllegalArgumentException("'results' must be a list");
            }
            index = 0;
            for (JsonElement entry : rawResults.getAsJsonArray()) {
                outputs.add(parseOutput(entry, "results[" + index++ + "]"));
            }
        }
        if (maxOutputs > 0 && outputs.size() > maxOutputs) {
            throw new IllegalArgumentException(type + " gives at most " + maxOutputs + " results, this recipe has " + outputs.size());
        }
        int time = 0;
        JsonElement rawTime = json.get("time");
        if (rawTime != null) {
            time = wholeNumber(rawTime, "time", 0);
        }
        JsonObject data = new JsonObject();
        JsonElement rawData = json.get("data");
        if (rawData != null) {
            if (!rawData.isJsonObject()) {
                throw new IllegalArgumentException("'data' must be an object");
            }
            data = rawData.getAsJsonObject();
        }
        return new MachineRecipe(type, inputs, outputs, time, data);
    }

    private static int wholeNumber(JsonElement element, String name, int min) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("'" + name + "' must be a number");
        }
        double value = element.getAsDouble();
        if (value != Math.rint(value) || value > MAX_COUNT * 1000.0) {
            throw new IllegalArgumentException("'" + name + "' must be a whole number, got " + element.getAsString());
        }
        if (value < min) {
            throw new IllegalArgumentException("'" + name + "' must be at least " + min + ", got " + element.getAsString());
        }
        return (int) value;
    }

    private static int count(JsonObject object, String where) {
        JsonElement raw = object.get("count");
        if (raw == null) {
            return 1;
        }
        int count = wholeNumber(raw, where + ".count", 1);
        if (count > MAX_COUNT) {
            throw new IllegalArgumentException(where + ".count is above " + MAX_COUNT);
        }
        return count;
    }

    private static Input parseInput(JsonElement entry, String where) {
        if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
            String text = entry.getAsString().trim();
            int count = 1;
            int star = text.lastIndexOf('*');
            if (star > 0) {
                count = shortCount(text.substring(star + 1), where);
                text = text.substring(0, star).trim();
            }
            return text.startsWith("#")
                ? new Input(null, normalizeId(text.substring(1), where + " tag"), count)
                : new Input(normalizeId(text, where + " item"), null, count);
        }
        if (!entry.isJsonObject()) {
            throw new IllegalArgumentException(where + " must be an item id, a #tag or an object with item or tag");
        }
        JsonObject object = entry.getAsJsonObject();
        boolean hasItem = object.has("item");
        boolean hasTag = object.has("tag");
        if (hasItem == hasTag) {
            throw new IllegalArgumentException(where + " needs exactly one of 'item' and 'tag'");
        }
        int count = count(object, where);
        if (hasItem) {
            return new Input(normalizeId(string(object.get("item"), where + ".item"), where + ".item"), null, count);
        }
        String tag = string(object.get("tag"), where + ".tag");
        return new Input(null, normalizeId(tag.startsWith("#") ? tag.substring(1) : tag, where + ".tag"), count);
    }

    private static Output parseOutput(JsonElement entry, String where) {
        if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
            String text = entry.getAsString().trim();
            int count = 1;
            int star = text.lastIndexOf('*');
            if (star > 0) {
                count = shortCount(text.substring(star + 1), where);
                text = text.substring(0, star).trim();
            }
            return new Output(normalizeId(text, where + " id"), count, 1.0);
        }
        if (!entry.isJsonObject()) {
            throw new IllegalArgumentException(where + " must be an item id or an object with id");
        }
        JsonObject object = entry.getAsJsonObject();
        JsonElement id = object.has("id") ? object.get("id") : object.get("item");
        if (id == null) {
            throw new IllegalArgumentException(where + " needs an 'id'");
        }
        double chance = 1.0;
        JsonElement rawChance = object.get("chance");
        if (rawChance != null) {
            if (!rawChance.isJsonPrimitive() || !rawChance.getAsJsonPrimitive().isNumber()) {
                throw new IllegalArgumentException(where + ".chance must be a number from 0 to 1");
            }
            chance = rawChance.getAsDouble();
            if (!(chance >= 0.0 && chance <= 1.0)) {
                throw new IllegalArgumentException(where + ".chance must be from 0 to 1, got " + rawChance.getAsString());
            }
        }
        return new Output(normalizeId(string(id, where + ".id"), where + ".id"), count(object, where), chance);
    }

    private static int shortCount(String text, String where) {
        try {
            int count = Integer.parseInt(text.trim());
            if (count >= 1 && count <= MAX_COUNT) {
                return count;
            }
        } catch (NumberFormatException ignored) {
            // falls through to the message below
        }
        throw new IllegalArgumentException(where + " has a bad count '" + text + "'");
    }

    private static String string(JsonElement element, String where) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(where + " must be a string");
        }
        return element.getAsString();
    }

    /** The recipe as JSON in the canonical form {@link #parse} reads. */
    public JsonObject toJson() {
        JsonObject out = new JsonObject();
        out.addProperty("type", type);
        JsonArray inputs = new JsonArray();
        for (Input input : ingredients) {
            JsonObject object = new JsonObject();
            object.addProperty(input.isTag() ? "tag" : "item", input.isTag() ? input.tag() : input.item());
            object.addProperty("count", input.count());
            inputs.add(object);
        }
        out.add("ingredients", inputs);
        JsonArray outputs = new JsonArray();
        for (Output output : results) {
            JsonObject object = new JsonObject();
            object.addProperty("id", output.id());
            object.addProperty("count", output.count());
            if (output.chance() < 1.0) {
                object.add("chance", new JsonPrimitive(output.chance()));
            }
            outputs.add(object);
        }
        out.add("results", outputs);
        out.addProperty("time", time);
        if (data.size() > 0) {
            out.add("data", data.deepCopy());
        }
        return out;
    }
}
