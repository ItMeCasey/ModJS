package com.itmecasey.modjs.registry;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for a mob effect created by {@code StartupEvents.registry('mob_effect', ...)}. The callbacks run on the server with the
 * affected entity and the amplifier (0 is level I).
 */
public final class MobEffectBuilderJS {
    /** One attribute change an effect makes while it is on an entity. The amount is multiplied by (amplifier + 1). */
    public record AttributeChange(String attribute, double amount, String operation) {
    }

    private final String id;
    private final String namespace;
    private String displayName;
    private String category = "neutral";
    private int color = 0xFFFFFF;
    private boolean instant;
    private final List<AttributeChange> attributes = new ArrayList<>();
    private int tickInterval = 1;
    private Function onTick;
    private Function onApplied;
    private Function onRemoved;

    MobEffectBuilderJS(String rawId) {
        RegistryNames.Id parsed = RegistryNames.parse(rawId);
        this.namespace = parsed.namespace();
        this.id = parsed.path();
    }

    /** The path part of the id ({@code frost} in {@code mypack:frost}). */
    public String id() {
        return id;
    }

    public String namespace() {
        return namespace;
    }

    /** The full registry id, such as {@code mypack:frost}. */
    public String fullId() {
        return namespace + ":" + id;
    }

    public String displayName() {
        return displayName != null ? displayName : RegistryNames.titleCase(id);
    }

    public String category() {
        return category;
    }

    /** The effect color as 0xRRGGBB (the particles and the potion color). */
    public int color() {
        return color;
    }

    public boolean isInstant() {
        return instant;
    }

    public List<AttributeChange> attributes() {
        return attributes;
    }

    public int tickInterval() {
        return tickInterval;
    }

    public Function tickFunction() {
        return onTick;
    }

    public Function appliedFunction() {
        return onApplied;
    }

    public Function removedFunction() {
        return onRemoved;
    }

    private RuntimeException problem(IllegalArgumentException e) {
        return Context.reportRuntimeError("mob effect " + fullId() + ": " + e.getMessage());
    }

    public MobEffectBuilderJS displayName(String name) {
        this.displayName = name;
        return this;
    }

    /** {@code beneficial}, {@code harmful} or {@code neutral}. */
    public MobEffectBuilderJS category(String category) {
        try {
            this.category = EffectRules.category(category);
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    public MobEffectBuilderJS color(int color) {
        this.color = EffectRules.normalizeColor(color);
        return this;
    }

    /** An instant effect applies once, like instant health, instead of lasting. */
    public MobEffectBuilderJS instant(boolean instant) {
        this.instant = instant;
        return this;
    }

    /**
     * Changes an attribute while the effect lasts. {@code operation} is {@code add}, {@code multiply_base} or {@code multiply_total}; the
     * amount grows with the amplifier. Can be repeated for more attributes.
     */
    public MobEffectBuilderJS attribute(String attribute, double amount, String operation) {
        try {
            String attributeId = EffectRules.resourceId(attribute, "attribute");
            String op = EffectRules.operation(operation);
            if (Double.isNaN(amount) || Double.isInfinite(amount)) {
                throw new IllegalArgumentException("The amount of an attribute change must be a number");
            }
            for (AttributeChange existing : attributes) {
                if (existing.attribute().equals(attributeId)) {
                    throw new IllegalArgumentException("The attribute " + attributeId + " is already changed by this effect");
                }
            }
            attributes.add(new AttributeChange(attributeId, amount, op));
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    public MobEffectBuilderJS attribute(String attribute, double amount) {
        return attribute(attribute, amount, "add");
    }

    /** Runs {@code fn(entity, amplifier)} on the server every {@code interval} ticks while the effect is on a living entity. */
    public MobEffectBuilderJS onTick(int interval, Function fn) {
        try {
            this.tickInterval = EffectRules.tickInterval(interval);
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        this.onTick = fn;
        return this;
    }

    public MobEffectBuilderJS onTick(Function fn) {
        return onTick(1, fn);
    }

    /** Runs {@code fn(entity, amplifier)} on the server when the effect is put on an entity. */
    public MobEffectBuilderJS onApplied(Function fn) {
        this.onApplied = fn;
        return this;
    }

    /** Runs {@code fn(entity, amplifier)} on the server when the effect ends or is taken off an entity. */
    public MobEffectBuilderJS onRemoved(Function fn) {
        this.onRemoved = fn;
        return this;
    }
}
