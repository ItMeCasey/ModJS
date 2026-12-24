package com.itmecasey.modjs.game;

import com.itmecasey.modjs.ResourceIds;
import com.itmecasey.modjs.registry.EffectRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;

/** The effect helpers behind {@code Utils.addEffect}, {@code removeEffect}, {@code hasEffect} and {@code getEffectAmplifier}. */
final class EntityEffects {
    private EntityEffects() {
    }

    private static LivingEntity living(Object target) {
        if (target instanceof LivingEntity entity) {
            return entity;
        }
        throw new IllegalArgumentException("Expected a living entity or player, got " + target);
    }

    private static MobEffect effect(String id) {
        String full = EffectRules.resourceId(id, "effect");
        ResourceLocation key = ResourceIds.of(full);
        if (!ForgeRegistries.MOB_EFFECTS.containsKey(key)) {
            throw new IllegalArgumentException("Unknown effect '" + full + "'");
        }
        return ForgeRegistries.MOB_EFFECTS.getValue(key);
    }

    static boolean add(Object target, String id, int duration, int amplifier) {
        return living(target).addEffect(new MobEffectInstance(effect(id), EffectRules.duration(duration), EffectRules.amplifier(amplifier)));
    }

    static boolean remove(Object target, String id) {
        return living(target).removeEffect(effect(id));
    }

    static boolean has(Object target, String id) {
        return living(target).hasEffect(effect(id));
    }

    /** The amplifier (0 is level I), or -1 when the entity does not have the effect. */
    static int amplifier(Object target, String id) {
        MobEffectInstance instance = living(target).getEffect(effect(id));
        return instance == null ? -1 : instance.getAmplifier();
    }
}
