package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.ExplosionEvent;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts the explosion start and detonate events. A cancelled explosion neither hurts nor breaks anything, and makes no sound. */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    @Shadow @Final private Level level;
    @Unique private boolean modjs$cancelled;

    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void modjs$start(CallbackInfo ci) {
        if (!this.level.isClientSide() && Bus.post(new ExplosionEvent.Start(this.level)).isCanceled()) {
            this.modjs$cancelled = true;
            ci.cancel();
        }
    }

    @Inject(method = "explode", at = @At("TAIL"))
    private void modjs$detonate(CallbackInfo ci) {
        if (!this.level.isClientSide()) {
            Bus.post(new ExplosionEvent.Detonate(this.level));
        }
    }

    @Inject(method = "finalizeExplosion", at = @At("HEAD"), cancellable = true)
    private void modjs$finish(boolean particles, CallbackInfo ci) {
        if (this.modjs$cancelled) {
            ci.cancel();
        }
    }
}
