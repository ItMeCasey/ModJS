package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.LivingEntityUseItemEvent;
import com.itmecasey.modjs.fabric.event.LivingIncomingDamageEvent;
import com.itmecasey.modjs.fabric.event.MobEffectEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.List;

/** Posts the damage, item-use-finish and effect-removed events Fabric API has no event for. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @WrapMethod(method = "hurtServer")
    private boolean modjs$incomingDamage(ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isInvulnerableTo(level, source) || self.isDeadOrDying()) {
            return original.call(level, source, amount);
        }
        LivingIncomingDamageEvent event = Bus.post(new LivingIncomingDamageEvent(self, source, amount));
        if (event.isCanceled()) {
            return false;
        }
        return original.call(level, source, event.getAmount());
    }

    @WrapMethod(method = "completeUsingItem")
    private void modjs$finishUsing(Operation<Void> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack used = self.isUsingItem() ? self.getUseItem().copy() : ItemStack.EMPTY;
        original.call();
        if (!used.isEmpty() && !self.isUsingItem() && !self.level().isClientSide()) {
            Bus.post(new LivingEntityUseItemEvent.Finish(self, used));
        }
    }

    @Inject(method = "onEffectsRemoved", at = @At("HEAD"))
    private void modjs$effectsRemoved(Collection<MobEffectInstance> effects, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        for (MobEffectInstance effect : List.copyOf(effects)) {
            Bus.post(new MobEffectEvent.Remove(self, effect));
        }
    }
}
