package com.itmecasey.modjs.game;

import com.itmecasey.modjs.registry.EffectRules;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/** The helper behind {@code Utils.hurt}: damage from any damage type in the registry, including the ones scripts registered. */
final class EntityDamage {
    private EntityDamage() {
    }

    private static Entity entity(Object target, String what) {
        if (target instanceof Entity entity) {
            return entity;
        }
        throw new IllegalArgumentException("Expected " + what + " (an entity or player), got " + target);
    }

    static Holder<DamageType> type(ServerLevel level, String id) {
        String full = EffectRules.resourceId(id, "damage type");
        ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse(full));
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(key)
            .orElseThrow(() -> new IllegalArgumentException("Unknown damage type '" + full + "'"));
    }

    /** Hurts an entity; the attacker may be null. True when the entity took damage. */
    static boolean hurt(Object target, String damageType, float amount, Object attacker) {
        Entity victim = entity(target, "the entity to hurt");
        if (!(victim.level() instanceof ServerLevel level)) {
            return false;
        }
        if (Float.isNaN(amount) || amount < 0.0f) {
            throw new IllegalArgumentException("The damage amount is 0 or more, got " + amount);
        }
        Entity source = attacker == null ? null : entity(attacker, "the attacker");
        return victim.hurt(new DamageSource(type(level, damageType), source), amount);
    }
}
