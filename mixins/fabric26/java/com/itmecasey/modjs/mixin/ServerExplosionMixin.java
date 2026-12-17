package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.ExplosionEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts the explosion start and detonate events. */
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    @Shadow @Final private ServerLevel level;

    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void modjs$start(CallbackInfoReturnable<Integer> cir) {
        if (Bus.post(new ExplosionEvent.Start(this.level)).isCanceled()) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "hurtEntities", at = @At("HEAD"))
    private void modjs$detonate(CallbackInfo ci) {
        Bus.post(new ExplosionEvent.Detonate(this.level));
    }
}
