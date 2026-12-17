package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class MobEffectEvent {
    private MobEffectEvent() {
    }

    /** An entity got an effect it did not have. This version of the game has no hook on the effect itself. */
    public static final class Added {
        private final LivingEntity entity;
        private final MobEffectInstance effect;

        public Added(LivingEntity entity, MobEffectInstance effect) {
            this.entity = entity;
            this.effect = effect;
        }

        public LivingEntity getEntity() { return entity; }
        public MobEffectInstance getEffectInstance() { return effect; }
    }

    /** An effect left an entity, by removal or because it ran out. */
    public static final class Remove {
        private final LivingEntity entity;
        private final MobEffectInstance effect;

        public Remove(LivingEntity entity, MobEffectInstance effect) {
            this.entity = entity;
            this.effect = effect;
        }

        public LivingEntity getEntity() { return entity; }
        public MobEffectInstance getEffectInstance() { return effect; }
    }
}
