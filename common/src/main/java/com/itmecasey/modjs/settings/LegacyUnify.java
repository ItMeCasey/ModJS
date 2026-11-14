package com.itmecasey.modjs.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads the old settings file {@code modjs/config/unify.json} (written by every release since 2026.11.24) into the paths of {@code modjs-common.toml}.
 * Values keep exactly what the user set; a value of the wrong type is reported and left out (the default then applies), unknown keys are ignored.
 * The file is only read.
 */
public final class LegacyUnify {
    private LegacyUnify() {
    }

    /** The values found, by setting path, and a line for everything imported or refused. */
    public record Result(Map<String, Object> values, List<String> notes) {
    }

    /** Old key to new path; a key that was renamed would be listed here (none was, in any release). */
    private static final Map<String, String> KEYS = new LinkedHashMap<>();
    private static final Set<String> IGNORED = Set.of("_help");

    static {
        for (String key : List.of("registerMaterials", "materials", "kinds", "includeVanilla", "colors", "prefer", "auto", "autoFluids", "oreWorldgen", "oreChunks",
            "inputs", "skipMods", "skipItems", "skipRecipes", "swapInventories", "convertRecipes")) {
            KEYS.put(key, "unify." + key);
        }
    }

    public static Result read(Path file) {
        Map<String, Object> values = new LinkedHashMap<>();
        List<String> notes = new ArrayList<>();
        JsonObject json;
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (text.isBlank()) {
                notes.add("the old " + file.getFileName() + " is empty; nothing to import");
                return new Result(values, notes);
            }
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) {
                notes.add("invalid: the old " + file.getFileName() + " does not hold an object; nothing imported");
                return new Result(values, notes);
            }
            json = parsed.getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            notes.add("could not read the old " + file.getFileName() + " (" + (e.getMessage() == null ? e.toString() : e.getMessage().replace('\n', ' ')) + "); nothing imported");
            return new Result(values, notes);
        }
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String old = entry.getKey();
            if (IGNORED.contains(old)) {
                continue;
            }
            String path = KEYS.get(old);
            if (path == null) {
                notes.add("ignored the unknown key '" + old + "' of the old " + file.getFileName());
                continue;
            }
            Setting setting = ModSettings.definition(path);
            Object converted = convert(old, entry.getValue(), setting, notes);
            if (converted != null) {
                values.put(path, converted);
                notes.add("imported " + old + " -> " + path);
            }
        }
        return new Result(values, notes);
    }

    private static Object convert(String old, JsonElement value, Setting setting, List<String> notes) {
        Object raw;
        if (old.equals("colors")) {
            raw = colors(value, notes);
            if (raw == null) {
                return null;
            }
        } else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
            raw = value.getAsBoolean();
        } else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            raw = value.getAsString();
        } else if (value.isJsonArray()) {
            List<Object> items = new ArrayList<>();
            for (JsonElement item : value.getAsJsonArray()) {
                items.add(item.isJsonPrimitive() ? item.getAsString() : null);
            }
            raw = items;
        } else {
            raw = null;
        }
        Object checked = raw == null ? null : ModSettings.check(setting, raw);
        if (checked == null) {
            notes.add("invalid value for '" + old + "' in the old file: " + value + "; the default applies");
        }
        return checked;
    }

    /** {@code {"copper": 13394234}} becomes {@code ["copper=13394234"]}. */
    private static List<Object> colors(JsonElement value, List<String> notes) {
        if (!value.isJsonObject()) {
            notes.add("invalid value for 'colors' in the old file: " + value + "; the default applies");
            return null;
        }
        List<Object> out = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : value.getAsJsonObject().entrySet()) {
            if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isNumber()) {
                out.add(entry.getKey() + "=" + entry.getValue().getAsLong());
            } else {
                notes.add("invalid color '" + entry.getKey() + "' in the old file: " + entry.getValue() + "; left out");
            }
        }
        return out;
    }

    /** Used by tests: the old file's default contents as written by the releases. */
    public static JsonObject releasedDefaults() {
        JsonObject json = new JsonObject();
        json.addProperty("_help", "Unify items like the old Ore Dictionary. Set registerMaterials to true to add ModJS items for the materials below. See docs/REFERENCE.md.");
        json.addProperty("registerMaterials", false);
        json.add("materials", new JsonArray());
        json.add("kinds", new JsonArray());
        json.addProperty("includeVanilla", false);
        json.add("colors", new JsonObject());
        JsonArray prefer = new JsonArray();
        prefer.add("modjs");
        json.add("prefer", prefer);
        json.add("auto", new JsonArray());
        json.addProperty("autoFluids", false);
        json.addProperty("oreWorldgen", false);
        json.addProperty("oreChunks", false);
        json.addProperty("inputs", "canonical");
        json.add("skipMods", new JsonArray());
        json.add("skipItems", new JsonArray());
        json.add("skipRecipes", new JsonArray());
        json.addProperty("swapInventories", true);
        json.addProperty("convertRecipes", true);
        return json;
    }
}
