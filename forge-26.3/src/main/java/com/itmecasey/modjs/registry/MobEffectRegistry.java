package com.itmecasey.modjs.registry;

import com.google.gson.JsonObject;
import com.itmecasey.modjs.data.DataBuilder;
import com.itmecasey.modjs.pack.GeneratedData;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Registers the mob effects and potions scripts declared, and their brewing recipes. Runs from {@link ContentRegistry#register}.
 * Effects go in before potions (the game's registry order), so a potion can name an effect of the same script.
 * On 26.3 brewing is data: each brewing recipe becomes {@code minecraft:brewing} recipe files in the generated server pack.
 */
final class MobEffectRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final NsRegisters<MobEffect> EFFECTS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.MOB_EFFECT, ns));
    private static final NsRegisters<Potion> POTIONS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.POTION, ns));
    /** The bottle, splash and lingering containers; vanilla has a brewing recipe for each of them. */
    private static final String[] CONTAINERS = {"minecraft:potion", "minecraft:splash_potion", "minecraft:lingering_potion"};

    private MobEffectRegistry() {
    }

    static void register(BusGroup bus) {
        for (MobEffectBuilderJS effect : RegistryManager.mobEffects()) {
            MobEffectBuilderJS def = effect;
            EFFECTS.register(def.namespace(), def.id(), () -> new ScriptMobEffect(def));
        }
        for (PotionBuilderJS potion : RegistryManager.potions()) {
            PotionBuilderJS def = potion;
            POTIONS.register(def.namespace(), def.id(), () -> create(def));
        }
        EFFECTS.registerAll(r -> r.register(bus));
        POTIONS.registerAll(r -> r.register(bus));
        if (!RegistryManager.mobEffects().isEmpty()) {
            // Forge fires Remove twice for removeEffect (a check before the removal, then again from the entity's own removal step) and once for an
            // effect that ran out or was cleared (after Expired), always from that removal step. Only the call made after the effect left the entity runs
            // onRemoved, so every removal reaches the script exactly once. This listener never cancels and runs after every other one.
            MobEffectEvent.Remove.BUS.addListener(Priority.LOWEST,
                (MobEffectEvent.Remove event) -> {
                    MobEffectInstance instance = event.getEffectInstance();
                    if (instance != null && !event.getEntity().getActiveEffects().contains(instance)) {
                        ScriptMobEffect.removed(event.getEntity(), instance);
                    }
                    return false;
                });
        }
        if (RegistryManager.potions().stream().anyMatch(p -> !p.brews().isEmpty())) {
            DataBuilder.addServerContributor(MobEffectRegistry::brewing);
        }
    }

    private static Optional<Holder.Reference<MobEffect>> effect(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? Optional.empty() : BuiltInRegistries.MOB_EFFECT.get(parsed);
    }

    private static Potion create(PotionBuilderJS def) {
        List<MobEffectInstance> instances = new ArrayList<>();
        for (PotionBuilderJS.EffectSpec spec : def.effects()) {
            Optional<Holder.Reference<MobEffect>> effect = effect(spec.effect());
            if (effect.isEmpty()) {
                LOGGER.warn("[potion] {}: the effect {} does not exist and is left out", def.fullId(), spec.effect());
                continue;
            }
            instances.add(new MobEffectInstance(effect.get(), spec.duration(), spec.amplifier()));
        }
        return new Potion(def.potionName(), instances.toArray(new MobEffectInstance[0]));
    }

    /** Writes one {@code minecraft:brewing} recipe per container (bottle, splash, lingering) for each brewing recipe a script gave a potion. */
    private static void brewing(GeneratedData data) {
        for (PotionBuilderJS potion : RegistryManager.potions()) {
            int index = 0;
            for (PotionBuilderJS.BrewSpec brew : potion.brews()) {
                Optional<Holder.Reference<Potion>> input = BuiltInRegistries.POTION.get(Identifier.parse(brew.inputPotion()));
                Optional<Holder.Reference<Item>> ingredient = BuiltInRegistries.ITEM.get(Identifier.parse(brew.ingredient()));
                if (input.isEmpty() || ingredient.isEmpty()) {
                    LOGGER.warn("[potion] {}: the brewing recipe {} + {} is left out because {} does not exist", potion.fullId(), brew.inputPotion(),
                        brew.ingredient(), input.isEmpty() ? brew.inputPotion() : brew.ingredient());
                    continue;
                }
                for (String container : CONTAINERS) {
                    data.putJson(potion.namespace(), "recipe/brewing/" + potion.id() + "_" + index + "_" + container.substring(container.indexOf(':') + 1),
                        recipe(container, brew.inputPotion(), brew.ingredient(), potion.fullId()));
                }
                index++;
            }
        }
    }

    private static JsonObject recipe(String container, String inputPotion, String ingredient, String outputPotion) {
        JsonObject predicate = new JsonObject();
        predicate.addProperty("potions", inputPotion);
        JsonObject input = new JsonObject();
        input.addProperty("item", container);
        input.add("potion_contents", predicate);
        JsonObject reagent = new JsonObject();
        reagent.addProperty("item", ingredient);
        JsonObject contents = new JsonObject();
        contents.addProperty("potion", outputPotion);
        JsonObject components = new JsonObject();
        components.add("minecraft:potion_contents", contents);
        JsonObject output = new JsonObject();
        output.addProperty("id", container);
        output.add("components", components);
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:brewing");
        recipe.add("input", input);
        recipe.add("reagent", reagent);
        recipe.add("output", output);
        return recipe;
    }
}
