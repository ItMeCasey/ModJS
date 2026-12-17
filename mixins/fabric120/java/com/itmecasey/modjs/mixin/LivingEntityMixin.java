package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.LivingEntityUseItemEvent;
import com.itmecasey.modjs.fabric.event.LivingIncomingDamageEvent;
import com.itmecasey.modjs.fabric.event.MobEffectEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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
    @WrapMethod(method = "hurt")
    private boolean modjs$incomingDamage(DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide() || self.isInvulnerableTo(source) || self.isDeadOrDying()) {
            return original.call(source, amount);
        }
        LivingIncomingDamageEvent event = Bus.post(new LivingIncomingDamageEvent(self, source, amount));
        if (event.isCanceled()) {
            return false;
        }
        return original.call(source, event.getAmount());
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

    @Inject(method = "onEffectAdded", at = @At("HEAD"))
    private void modjs$effectAdded(MobEffectInstance effect, net.minecraft.world.entity.Entity source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide()) {
            Bus.post(new MobEffectEvent.Added(self, effect));
        }
    }

    @Inject(method = "onEffectRemoved", at = @At("HEAD"))
    private void modjs$effectRemoved(MobEffectInstance effect, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide()) {
            Bus.post(new MobEffectEvent.Remove(self, effect));
        }
    }
}
