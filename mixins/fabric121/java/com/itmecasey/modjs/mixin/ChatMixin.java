package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.ServerChatEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Posts {@code ServerChatEvent} before a player's chat line is broadcast; a script may cancel or replace it. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ChatMixin {
    @Shadow public ServerPlayer player;

    @WrapMethod(method = "broadcastChatMessage")
    private void modjs$chat(PlayerChatMessage message, Operation<Void> original) {
        Component content = message.decoratedContent();
        ServerChatEvent event = Bus.post(new ServerChatEvent(this.player, message.signedContent(), content));
        if (event.isCanceled()) {
            return;
        }
        original.call(event.getMessage() == content ? message : message.withUnsignedContent(event.getMessage()));
    }
}
