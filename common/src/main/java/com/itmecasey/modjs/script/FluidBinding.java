package com.itmecasey.modjs.script;

import com.google.gson.JsonObject;

/**
 * Fluid reference helper exposed to scripts as the {@code Fluid} global.
 * Mirrors {@code Item.of(id, count)} for recipes and data packs without requiring raw loader fluid classes.
 */
public final class FluidBinding {
    /** Builds a fluid stack descriptor map ({@code { fluid, amount }}) defaulting to 1000 mB (1 bucket). */
    public JsonObject of(String id) {
        return of(id, 1000);
    }

    /** Builds a fluid stack descriptor map ({@code { fluid, amount }}). */
    public JsonObject of(String id, int amount) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Fluid id must not be empty");
        }
        String normalized = id.contains(":") ? id : "minecraft:" + id;
        if (amount <= 0) {
            throw new IllegalArgumentException("Fluid amount must be positive, got " + amount);
        }
        JsonObject out = new JsonObject();
        out.addProperty("fluid", normalized);
        out.addProperty("amount", amount);
        return out;
    }

    /** Builds a fluid descriptor for one bucket (1000 mB). */
    public JsonObject bucket(String id) {
        return of(id, 1000);
    }

    /** Builds a fluid descriptor from a tag like {@code #c:water}. */
    public JsonObject tag(String tagId, int amount) {
        if (tagId == null || tagId.isBlank()) {
            throw new IllegalArgumentException("Fluid tag must not be empty");
        }
        String bare = tagId.startsWith("#") ? tagId.substring(1) : tagId;
        String normalized = bare.contains(":") ? bare : "minecraft:" + bare;
        if (amount <= 0) {
            throw new IllegalArgumentException("Fluid amount must be positive, got " + amount);
        }
        JsonObject out = new JsonObject();
        out.addProperty("tag", normalized);
        out.addProperty("amount", amount);
        return out;
    }
}
