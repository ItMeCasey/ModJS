package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.MobSpawnEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts {@code MobSpawnEvent.PositionCheck} for natural spawns. */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @Inject(method = "isValidPositionForMob", at = @At("HEAD"), cancellable = true)
    private static void modjs$checkSpawn(ServerLevel level, Mob mob, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (Bus.post(new MobSpawnEvent.PositionCheck(mob, level)).getResult() == MobSpawnEvent.PositionCheck.Result.FAIL) {
            cir.setReturnValue(false);
        }
    }
}
