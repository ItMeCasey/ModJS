package com.itmecasey.modjs.recipe;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shared helpers for discovering recipes and generating helpful suggestions when a literal
 * {@code event.remove('namespace:id')} matches no loaded recipes (like Issue #10).
 */
public final class RecipeDiscovery {
    private RecipeDiscovery() {
    }

    /**
     * Finds up to {@code limit} recipe IDs whose ID contains the requested path/id or whose result
     * item matches the requested ID.
     */
    public static List<String> suggest(String missingId, Map<String, JsonObject> sources, int limit) {
        String needle = missingId.toLowerCase(Locale.ROOT);
        int colon = needle.indexOf(':');
        String path = colon >= 0 ? needle.substring(colon + 1) : needle;
        List<String> byOutput = new ArrayList<>();
        List<String> bySubstring = new ArrayList<>();
        for (Map.Entry<String, JsonObject> entry : sources.entrySet()) {
            String id = entry.getKey();
            String output = RecipeFilter.resultId(entry.getValue());
            if (output != null && output.equalsIgnoreCase(missingId)) {
                byOutput.add(id);
            } else if (id.toLowerCase(Locale.ROOT).contains(path)) {
                bySubstring.add(id);
            }
        }
        List<String> out = new ArrayList<>(Math.min(limit, byOutput.size() + bySubstring.size()));
        for (String id : byOutput) {
            if (out.size() >= limit) {
                return out;
            }
            out.add(id);
        }
        for (String id : bySubstring) {
            if (out.size() >= limit) {
                return out;
            }
            if (!out.contains(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** Formats matching recipe IDs for {@code /modjs recipes [query]}. */
    public static List<String> search(Collection<String> loadedIds, Map<String, JsonObject> sources, String query, int limit) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String id : loadedIds) {
            JsonObject json = sources.get(id);
            String output = json == null ? null : RecipeFilter.resultId(json);
            String type = json != null && json.has("type") && json.get("type").isJsonPrimitive()
                ? json.get("type").getAsString() : "unknown";
            boolean hit = needle.isEmpty()
                || id.toLowerCase(Locale.ROOT).contains(needle)
                || (output != null && output.toLowerCase(Locale.ROOT).contains(needle))
                || type.toLowerCase(Locale.ROOT).contains(needle);
            if (hit) {
                matches.add(id + " [" + type + "]" + (output == null ? "" : " -> " + output));
                if (matches.size() >= limit) {
                    break;
                }
            }
        }
        return matches;
    }
}
