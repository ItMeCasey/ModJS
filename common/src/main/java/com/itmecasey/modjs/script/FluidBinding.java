package com.itmecasey.modjs.script;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fluid reference helper exposed to scripts as the {@code Fluid} global.
 * Mirrors {@code Item.of(id, count)} for recipes and data packs without requiring raw loader fluid classes.
 */
public final class FluidBinding {
    /** Plain descriptor accessible from both JS ({@code f.fluid}, {@code f.tag}, {@code f.amount}) and Java. */
    public static final class FluidDescriptor {
        public final String fluid;
        public final String tag;
        public final int amount;

        FluidDescriptor(String fluid, String tag, int amount) {
            this.fluid = fluid;
            this.tag = tag;
            this.amount = amount;
        }

        public String fluid() {
            return fluid;
        }

        public String tag() {
            return tag;
        }

        public int amount() {
            return amount;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> out = new LinkedHashMap<>();
            if (fluid != null) {
                out.put("fluid", fluid);
            }
            if (tag != null) {
                out.put("tag", tag);
            }
            out.put("amount", amount);
            return out;
        }
    }

    /** Builds a fluid stack descriptor ({@code { fluid, amount }}) defaulting to 1000 mB (1 bucket). */
    public FluidDescriptor of(String id) {
        return of(id, 1000);
    }

    /** Builds a fluid stack descriptor ({@code { fluid, amount }}). */
    public FluidDescriptor of(String id, int amount) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Fluid id must not be empty");
        }
        String normalized = id.contains(":") ? id : "minecraft:" + id;
        if (amount <= 0) {
            throw new IllegalArgumentException("Fluid amount must be positive, got " + amount);
        }
        return new FluidDescriptor(normalized, null, amount);
    }

    /** Builds a fluid descriptor for one bucket (1000 mB). */
    public FluidDescriptor bucket(String id) {
        return of(id, 1000);
    }

    /** Builds a fluid descriptor from a tag like {@code #c:water}. */
    public FluidDescriptor tag(String tagId, int amount) {
        if (tagId == null || tagId.isBlank()) {
            throw new IllegalArgumentException("Fluid tag must not be empty");
        }
        String bare = tagId.startsWith("#") ? tagId.substring(1) : tagId;
        String normalized = bare.contains(":") ? bare : "minecraft:" + bare;
        if (amount <= 0) {
            throw new IllegalArgumentException("Fluid amount must be positive, got " + amount);
        }
        return new FluidDescriptor(null, normalized, amount);
    }
}
