package com.itmecasey.modjs.recipe;

import com.itmecasey.modjs.registry.RecipeTypeBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates recipe viewer information pages (JEI, EMI, REI, BEI) for script-registered custom
 * recipe types ({@code StartupEvents.registry('recipe_type', ...)}) and their loaded recipes.
 */
public final class MachineRecipeViewer {
    private static final List<MachineRecipe> RECIPES = new ArrayList<>();

    private MachineRecipeViewer() {
    }

    /** Clears recorded custom machine recipes before a script reload. */
    public static synchronized void reset() {
        RECIPES.clear();
    }

    /** Records a custom machine recipe so recipe viewers can display its inputs, outputs and time. */
    public static synchronized void record(MachineRecipe recipe) {
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    /** Returns recorded custom machine recipes. */
    public static synchronized List<MachineRecipe> recipes() {
        return List.copyOf(RECIPES);
    }

    /** Groups recorded custom machine recipes by their full type ID (e.g. {@code modjs:crushing}). */
    public static synchronized Map<String, List<MachineRecipe>> byType() {
        Map<String, List<MachineRecipe>> grouped = new LinkedHashMap<>();
        for (MachineRecipe recipe : RECIPES) {
            grouped.computeIfAbsent(recipe.type(), k -> new ArrayList<>()).add(recipe);
        }
        return grouped;
    }

    /** Returns the custom item id configured via {@code .icon(...)} for this type, or {@code null}. */
    public static String icon(String typeId) {
        if (typeId == null || typeId.isBlank()) {
            return null;
        }
        RecipeTypeBuilderJS type = RegistryManager.recipeType(typeId);
        return type != null ? type.icon() : null;
    }

    /** Returns the custom title configured via {@code .displayName(...)}, or formats the type ID cleanly. */
    public static String displayName(String typeId) {
        if (typeId == null || typeId.isBlank()) {
            return "Custom Recipe";
        }
        RecipeTypeBuilderJS type = RegistryManager.recipeType(typeId);
        if (type != null && type.displayName() != null && !type.displayName().isBlank()) {
            return type.displayName();
        }
        int colon = typeId.indexOf(':');
        String path = colon >= 0 ? typeId.substring(colon + 1) : typeId;
        int slash = path.lastIndexOf('/');
        if (slash >= 0) {
            path = path.substring(slash + 1);
        }
        StringBuilder out = new StringBuilder();
        for (String part : path.split("[_.-]+")) {
            if (part.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.length() == 0 ? typeId : out.toString();
    }

    /** Replaces the recorded custom machine recipes with pre-formatted lines received from a server sync packet. */
    private static final Map<String, List<String>> SYNCED_PAGES = new LinkedHashMap<>();

    public static synchronized void replaceSynced(Map<String, List<String>> pages) {
        SYNCED_PAGES.clear();
        if (pages != null) {
            pages.forEach((item, lines) -> {
                if (item != null && lines != null && !lines.isEmpty()) {
                    SYNCED_PAGES.put(item, new ArrayList<>(lines));
                }
            });
        }
    }

    public static synchronized boolean hasAny() {
        return !RECIPES.isEmpty() || !SYNCED_PAGES.isEmpty();
    }

    /** Encodes current recipe viewer information pages as a JSON object string for server-to-client sync. */
    public static synchronized String toSyncJson() {
        com.google.gson.JsonObject root = new com.google.gson.JsonObject();
        viewerInformation().forEach((item, lines) -> {
            com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
            for (String line : lines) {
                arr.add(line);
            }
            root.add(item, arr);
        });
        return root.toString();
    }

    /** Decodes and stores recipe viewer information pages sent from the server. */
    public static synchronized void applySyncJson(String json) {
        if (json == null || json.isBlank()) {
            replaceSynced(Map.of());
            return;
        }
        try {
            com.google.gson.JsonElement parsed = com.google.gson.JsonParser.parseString(json);
            if (!parsed.isJsonObject()) {
                return;
            }
            Map<String, List<String>> pages = new LinkedHashMap<>();
            for (Map.Entry<String, com.google.gson.JsonElement> entry : parsed.getAsJsonObject().entrySet()) {
                if (entry.getValue().isJsonArray()) {
                    List<String> lines = new ArrayList<>();
                    for (com.google.gson.JsonElement el : entry.getValue().getAsJsonArray()) {
                        if (el.isJsonPrimitive()) {
                            lines.add(el.getAsString());
                        }
                    }
                    if (!lines.isEmpty()) {
                        pages.put(entry.getKey(), lines);
                    }
                }
            }
            replaceSynced(pages);
        } catch (RuntimeException ignored) {
            // Keep existing synced pages if a malformed packet arrives.
        }
    }

    /**
     * Builds viewer information pages keyed by item selector (inputs and outputs), using the same
     * format {@code WorldRecipes.viewerInformation()} supplies to {@code RecipeViewerEvents.AddInformation}.
     */
    public static synchronized Map<String, List<String>> viewerInformation() {
        Map<String, List<String>> pages = new LinkedHashMap<>();
        SYNCED_PAGES.forEach((item, lines) -> pages.computeIfAbsent(item, k -> new ArrayList<>()).addAll(lines));
        for (MachineRecipe recipe : RECIPES) {
            RecipeTypeBuilderJS type = RegistryManager.recipeType(recipe.type());
            String title = type != null ? type.fullId() : recipe.type();
            String line = formatLine(title, recipe);
            for (MachineRecipe.Input input : recipe.ingredients()) {
                pages.computeIfAbsent(input.token(), k -> new ArrayList<>()).add(line);
            }
            for (MachineRecipe.Output output : recipe.results()) {
                pages.computeIfAbsent(output.id(), k -> new ArrayList<>()).add(line);
            }
        }
        return pages;
    }

    /** Formats a single readable line describing a custom machine recipe. */
    public static String formatLine(String typeId, MachineRecipe recipe) {
        StringBuilder sb = new StringBuilder(typeId).append(": ");
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            if (i > 0) {
                sb.append(" + ");
            }
            MachineRecipe.Input in = recipe.ingredients().get(i);
            if (in.count() > 1) {
                sb.append(in.count()).append("x ");
            }
            sb.append(in.token());
        }
        sb.append(" -> ");
        if (recipe.results().isEmpty()) {
            sb.append("(no output)");
        } else {
            for (int i = 0; i < recipe.results().size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                MachineRecipe.Output out = recipe.results().get(i);
                if (out.count() > 1) {
                    sb.append(out.count()).append("x ");
                }
                sb.append(out.id());
                if (out.chance() < 1.0) {
                    sb.append(" (").append((int) Math.round(out.chance() * 100.0)).append("%)");
                }
            }
        }
        if (recipe.time() > 0) {
            sb.append(" [").append(recipe.time()).append("t]");
        }
        return sb.toString();
    }
}
