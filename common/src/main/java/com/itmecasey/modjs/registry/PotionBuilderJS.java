package com.itmecasey.modjs.registry;

import org.mozilla.javascript.Context;

import java.util.ArrayList;
import java.util.List;

/** Configuration for a potion created by {@code StartupEvents.registry('potion', ...)}: its effects, its names and how it is brewed. */
public final class PotionBuilderJS {
    /** One effect a potion gives. The id is a full id such as {@code modjs:frost} or {@code minecraft:speed}. */
    public record EffectSpec(String effect, int duration, int amplifier) {
    }

    /** A brewing recipe: the input potion plus the ingredient item brews this potion. */
    public record BrewSpec(String inputPotion, String ingredient) {
    }

    private final String id;
    private final String namespace;
    private String displayName;
    private final List<EffectSpec> effects = new ArrayList<>();
    private final List<BrewSpec> brews = new ArrayList<>();

    PotionBuilderJS(String rawId) {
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

    public String fullId() {
        return namespace + ":" + id;
    }

    /** The name the game builds the potion's item names from ({@code item.minecraft.potion.effect.<name>}). */
    public String potionName() {
        return EffectRules.potionName(namespace, id);
    }

    public String displayName() {
        if (displayName != null) {
            return displayName;
        }
        return "Potion of " + RegistryNames.titleCase(id);
    }

    public List<EffectSpec> effects() {
        return effects;
    }

    public List<BrewSpec> brews() {
        return brews;
    }

    private RuntimeException problem(IllegalArgumentException e) {
        return Context.reportRuntimeError("potion " + fullId() + ": " + e.getMessage());
    }

    /** The name of the potion item; the splash, lingering and arrow names follow the vanilla pattern ("Potion of X" gives "Splash Potion of X"). */
    public PotionBuilderJS displayName(String name) {
        this.displayName = name;
        return this;
    }

    /** Adds an effect (a vanilla or script effect id), its duration in ticks and its amplifier (0 is level I). Can be repeated. */
    public PotionBuilderJS effect(String effectId, int duration, int amplifier) {
        try {
            effects.add(new EffectSpec(EffectRules.resourceId(effectId, "effect"), EffectRules.duration(duration), EffectRules.amplifier(amplifier)));
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    public PotionBuilderJS effect(String effectId, int duration) {
        return effect(effectId, duration, 0);
    }

    /** Brews this potion from another potion (such as {@code minecraft:awkward}) and an ingredient item, like a vanilla recipe. Can be repeated. */
    public PotionBuilderJS brewedFrom(String inputPotion, String ingredientItem) {
        try {
            BrewSpec spec = new BrewSpec(EffectRules.resourceId(inputPotion, "potion"), EffectRules.resourceId(ingredientItem, "item"));
            if (brews.contains(spec)) {
                throw new IllegalArgumentException("The recipe " + inputPotion + " + " + ingredientItem + " is already given");
            }
            brews.add(spec);
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }
}
