package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import com.itmecasey.modjs.fabric.event.MobEffectEvent;
import com.itmecasey.modjs.fabric.reg.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers the mob effects and potions scripts declared, and their brewing recipes. Runs from {@link ContentRegistry#register}.
 * Effects go in before potions (the game's registry order), so a potion can name an effect of the same script.
 */
final class MobEffectRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final NsRegisters<MobEffect> EFFECTS = new NsRegisters<>(ns -> DeferredRegister.create(net.minecraft.core.registries.Registries.MOB_EFFECT, ns));
    private static final NsRegisters<Potion> POTIONS = new NsRegisters<>(ns -> DeferredRegister.create(net.minecraft.core.registries.Registries.POTION, ns));

    private MobEffectRegistry() {
    }

    private static boolean brewingPending;

    static void afterRegistration() {
        if (brewingPending) {
            brewing();
        }
    }

    static void register() {
        for (MobEffectBuilderJS effect : RegistryManager.mobEffects()) {
            MobEffectBuilderJS def = effect;
            EFFECTS.register(def.namespace(), def.id(), () -> new ScriptMobEffect(def));
        }
        for (PotionBuilderJS potion : RegistryManager.potions()) {
            PotionBuilderJS def = potion;
            POTIONS.register(def.namespace(), def.id(), () -> create(def));
        }
        EFFECTS.registerAll(r -> r.register());
        POTIONS.registerAll(r -> r.register());
        if (!RegistryManager.mobEffects().isEmpty()) {
            com.itmecasey.modjs.fabric.Bus.on(com.itmecasey.modjs.fabric.event.MobEffectEvent.Added.class,
                event -> ScriptMobEffect.applied(event.getEntity(), event.getEffectInstance()));
            com.itmecasey.modjs.fabric.Bus.on(com.itmecasey.modjs.fabric.event.MobEffectEvent.Remove.class,
                event -> ScriptMobEffect.removed(event.getEntity(), event.getEffectInstance()));
        }
        if (RegistryManager.potions().stream().anyMatch(p -> !p.brews().isEmpty())) {
            brewingPending = true;
        }
    }

    private static MobEffect effect(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? null : net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.get(parsed);
    }

    private static Potion create(PotionBuilderJS def) {
        List<MobEffectInstance> instances = new ArrayList<>();
        for (PotionBuilderJS.EffectSpec spec : def.effects()) {
            MobEffect effect = effect(spec.effect());
            if (effect == null) {
                LOGGER.warn("[potion] {}: the effect {} does not exist and is left out", def.fullId(), spec.effect());
                continue;
            }
            instances.add(new MobEffectInstance(effect, spec.duration(), spec.amplifier()));
        }
        return new Potion(def.potionName(), instances.toArray(new MobEffectInstance[0]));
    }

    /** Adds the brewing steps of scripted potions to the game's own table; needs the potions in the registry. */
    static void brewing() {
        for (PotionBuilderJS potion : RegistryManager.potions()) {
            Potion output = net.minecraft.core.registries.BuiltInRegistries.POTION.get(new ResourceLocation(potion.fullId()));
            for (PotionBuilderJS.BrewSpec brew : potion.brews()) {
                ResourceLocation inputId = ResourceLocation.tryParse(brew.inputPotion());
                ResourceLocation ingredientId = ResourceLocation.tryParse(brew.ingredient());
                Potion input = inputId != null && net.minecraft.core.registries.BuiltInRegistries.POTION.containsKey(inputId) ? net.minecraft.core.registries.BuiltInRegistries.POTION.get(inputId) : null;
                Item ingredient = ingredientId != null && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(ingredientId) ? net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ingredientId) : null;
                if (output == null || input == null || ingredient == null || ingredient == Items.AIR) {
                    LOGGER.warn("[potion] {}: the brewing recipe {} + {} is left out because {} does not exist", potion.fullId(), brew.inputPotion(),
                        brew.ingredient(), input == null ? brew.inputPotion() : ingredient == null ? brew.ingredient() : potion.fullId());
                    continue;
                }
                net.minecraft.world.item.alchemy.PotionBrewing.addMix(input, ingredient, output);
            }
        }
    }
}
