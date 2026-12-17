package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.BlockEvent;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Posts {@code BlockEvent.FarmlandTrampleEvent} where an entity landing on farmland would turn it to dirt. */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandMixin {
    @WrapOperation(method = "fallOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/FarmlandBlock;turnToBaseBlock(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void modjs$trample(FarmlandBlock self, Entity entity, BlockState state, Level level, BlockPos pos, Operation<Void> original) {
        if (level.isClientSide() || !Bus.post(new BlockEvent.FarmlandTrampleEvent(entity, level, pos, state)).isCanceled()) {
            original.call(self, entity, state, level, pos);
        }
    }
}
