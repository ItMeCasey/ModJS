package com.itmecasey.modjs.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.event.brewing.BrewingRecipeRegisterEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Registers the mob effects and potions scripts declared, and their brewing recipes. Runs from {@link ContentRegistry#register}.
 * Effects go in before potions (the game's registry order), so a potion can name an effect of the same script.
 */
final class MobEffectRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final NsRegisters<MobEffect> EFFECTS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.MOB_EFFECT, ns));
    private static final NsRegisters<Potion> POTIONS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.POTION, ns));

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
            BrewingRecipeRegisterEvent.BUS.addListener(MobEffectRegistry::brewing);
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

    private static void brewing(BrewingRecipeRegisterEvent event) {
        for (PotionBuilderJS potion : RegistryManager.potions()) {
            Optional<Holder.Reference<Potion>> output = BuiltInRegistries.POTION.get(Identifier.parse(potion.fullId()));
            for (PotionBuilderJS.BrewSpec brew : potion.brews()) {
                Optional<Holder.Reference<Potion>> input = BuiltInRegistries.POTION.get(Identifier.parse(brew.inputPotion()));
                Optional<Holder.Reference<Item>> ingredient = BuiltInRegistries.ITEM.get(Identifier.parse(brew.ingredient()));
                if (output.isEmpty() || input.isEmpty() || ingredient.isEmpty()) {
                    LOGGER.warn("[potion] {}: the brewing recipe {} + {} is left out because {} does not exist", potion.fullId(), brew.inputPotion(),
                        brew.ingredient(), input.isEmpty() ? brew.inputPotion() : ingredient.isEmpty() ? brew.ingredient() : potion.fullId());
                    continue;
                }
                event.getBuilder().addMix(input.get(), ingredient.get().value(), output.get());
            }
        }
    }
}
