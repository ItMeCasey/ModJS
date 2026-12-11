package com.itmecasey.modjs.library;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Metadata for a versioned ModJS library package ({@code modjs-pack.json}).
 */
public record PackageManifest(
    String id,
    String name,
    String version,
    String description,
    String author,
    List<String> tags,
    List<String> sides,
    boolean requiresRestart,
    String settingsScreen,
    List<String> files
) {
    public static PackageManifest parse(String jsonText) {
        JsonObject obj = JsonParser.parseString(jsonText).getAsJsonObject();
        String id = string(obj, "id", "");
        if (id.isBlank()) {
            throw new IllegalArgumentException("modjs-pack.json missing required 'id'");
        }
        String name = string(obj, "name", id);
        String version = string(obj, "version", "1.0.0");
        String description = string(obj, "description", "");
        String author = string(obj, "author", "ModJS");
        List<String> tags = stringList(obj, "tags");
        List<String> sides = stringList(obj, "sides");
        boolean requiresRestart = obj.has("requires_restart") && obj.get("requires_restart").getAsBoolean();
        String settingsScreen = obj.has("settings_screen") && !obj.get("settings_screen").isJsonNull()
            ? obj.get("settings_screen").getAsString()
            : null;
        List<String> files = stringList(obj, "files");
        return new PackageManifest(id, name, version, description, author, tags, sides, requiresRestart, settingsScreen, files);
    }

    /** Compares two semver-like strings (e.g. "1.2.0" vs "1.10.0"). Returns >0 if a > b, <0 if a < b, 0 if equal. */
    public static int compareVersion(String a, String b) {
        if (a == null) a = "0";
        if (b == null) b = "0";
        String[] pa = a.split("[^0-9]+");
        String[] pb = b.split("[^0-9]+");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length && !pa[i].isEmpty() ? Integer.parseInt(pa[i]) : 0;
            int vb = i < pb.length && !pb[i].isEmpty() ? Integer.parseInt(pb[i]) : 0;
            if (va != vb) {
                return Integer.compare(va, vb);
            }
        }
        return 0;
    }

    private static String string(JsonObject obj, String key, String fallback) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : fallback;
    }

    private static List<String> stringList(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) {
            return List.of();
        }
        JsonArray arr = obj.getAsJsonArray(key);
        List<String> out = new ArrayList<>(arr.size());
        for (JsonElement el : arr) {
            if (!el.isJsonNull()) {
                out.add(el.getAsString());
            }
        }
        return Collections.unmodifiableList(out);
    }
}
