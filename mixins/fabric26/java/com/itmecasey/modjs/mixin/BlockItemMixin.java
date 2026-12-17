package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.BlockEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts {@code BlockEvent.EntityPlaceEvent} before a block item puts its block into the world. */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @Inject(method = "placeBlock", at = @At("HEAD"), cancellable = true)
    private void modjs$beforePlace(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        Level level = context.getLevel();
        if (!level.isClientSide()
            && Bus.post(new BlockEvent.EntityPlaceEvent(context.getPlayer(), level, context.getClickedPos(), state)).isCanceled()) {
            if (context.getPlayer() != null) {
                context.getPlayer().containerMenu.sendAllDataToRemote();
            }
            cir.setReturnValue(false);
        }
    }
}
