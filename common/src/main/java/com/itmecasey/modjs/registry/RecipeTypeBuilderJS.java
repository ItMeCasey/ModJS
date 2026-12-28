package com.itmecasey.modjs.registry;

import org.mozilla.javascript.Context;

/**
 * A recipe type created by {@code StartupEvents.registry('recipe_type', ...)}. ModJS registers the type and a data-driven
 * serializer; recipes of the type are datapack JSON or {@code ServerEvents.recipes} calls, and machines look them up with
 * {@code Utils.findRecipe} and {@code Utils.recipesOfType}. The limits are hints checked when a recipe loads.
 */
public final class RecipeTypeBuilderJS {
    private final String id;
    private final String namespace;
    private int maxInputs;
    private int maxOutputs;
    private String displayName;
    private String icon;

    RecipeTypeBuilderJS(String rawId) {
        RegistryNames.Id parsed = RegistryNames.parse(rawId);
        this.namespace = parsed.namespace();
        this.id = parsed.path();
    }

    public String id() {
        return id;
    }

    public String namespace() {
        return namespace;
    }

    /** The full registry id, such as {@code modjs:crushing}. */
    public String fullId() {
        return namespace + ":" + id;
    }

    /** The most ingredients a recipe of this type may have; 0 means no limit. */
    public int maxInputs() {
        return maxInputs;
    }

    /** The most results a recipe of this type may have; 0 means no limit. */
    public int maxOutputs() {
        return maxOutputs;
    }

    private int limit(int value, String what) {
        try {
            return ContentRules.intRange(value, 1, 256, what);
        } catch (IllegalArgumentException e) {
            throw Context.reportRuntimeError("recipe type " + fullId() + ": " + e.getMessage());
        }
    }

    /** Recipes of this type may have at most this many ingredients (1 to 256); longer ones are rejected when they load. */
    public RecipeTypeBuilderJS maxInputs(int count) {
        this.maxInputs = limit(count, "maxInputs");
        return this;
    }

    /** Optional custom display title shown in recipe viewer categories (JEI, REI, EMI, BEI). */
    public String displayName() {
        return displayName;
    }

    /** Optional custom item id used as the icon for recipe viewer categories (JEI, REI, EMI, BEI). */
    public String icon() {
        return icon;
    }

    /** Sets a custom category title shown in recipe viewers instead of the auto-formatted type id. */
    public RecipeTypeBuilderJS displayName(String name) {
        this.displayName = (name == null || name.isBlank()) ? null : name.trim();
        return this;
    }

    /** Sets a custom item id used as the category tab icon in recipe viewers. */
    public RecipeTypeBuilderJS icon(String itemId) {
        this.icon = (itemId == null || itemId.isBlank()) ? null : itemId.trim();
        return this;
    }

    /** Recipes of this type may have at most this many results (1 to 256); longer ones are rejected when they load. */
    public RecipeTypeBuilderJS maxOutputs(int count) {
        this.maxOutputs = limit(count, "maxOutputs");
        return this;
    }
}
