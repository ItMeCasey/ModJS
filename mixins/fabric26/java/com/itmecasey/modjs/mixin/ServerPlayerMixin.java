package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.ItemTossEvent;
import com.itmecasey.modjs.fabric.event.PlayerContainerEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

/** Posts the item toss and container open and close events. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @WrapMethod(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;")
    private ItemEntity modjs$toss(ItemStack stack, boolean traceItem, Prediction prediction, Operation<ItemEntity> original) {
        ItemEntity entity = original.call(stack, traceItem, prediction);
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (entity != null && self.isAlive() && Bus.post(new ItemTossEvent(entity, self)).isCanceled()) {
            // As on NeoForge: the stack has left the inventory already, and a cancelled toss keeps it out of the world.
            entity.discard();
            return null;
        }
        return entity;
    }

    @Inject(method = "openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;", at = @At("RETURN"))
    private void modjs$opened(MenuProvider provider, CallbackInfoReturnable cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (((OptionalInt) cir.getReturnValue()).isPresent()) {
            Bus.post(new PlayerContainerEvent.Open(self, self.containerMenu));
        }
    }

    @Inject(method = "doCloseContainer", at = @At("HEAD"))
    private void modjs$closed(CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        Bus.post(new PlayerContainerEvent.Close(self, self.containerMenu));
    }
}
