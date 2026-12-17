package com.itmecasey.modjs.fabric.client;

import com.itmecasey.modjs.client.OutlineHook;
import com.itmecasey.modjs.client.WorldOverlayHook;
import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.ClientPlayerNetworkEvent;
import com.itmecasey.modjs.fabric.event.ClientTickEvent;
import com.itmecasey.modjs.fabric.event.ItemTooltipEvent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

/**
 * Connects Fabric API's client events to ModJS's {@link Bus}. Key presses, screen changes and the F3 lines are posted by the client mixins
 * in {@code mixins/fabric1x}. Only loaded on a client.
 */
public final class FabricClientEvents {
    private FabricClientEvents() {
    }

    /**
     * For the client tour: hands a key press to the game's own keyboard handler, so no desktop input is needed. The call is compiled
     * against the game, so it keeps working when the game's names are remapped.
     */
    public static void pressKeyForTests(int key) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key, 0, 1, 0);
    }

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> Bus.post(new ClientPlayerNetworkEvent.LoggingIn(client.player))));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Bus.post(new ClientPlayerNetworkEvent.LoggingOut()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> Bus.post(new ClientTickEvent.Post()));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> Bus.post(new ItemTooltipEvent(stack, lines)));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
            if (blockEntity instanceof com.itmecasey.modjs.registry.ScriptBlocks.ScriptEntity scripted) {
                scripted.onLoad();
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            WorldOverlayHook.render(context);
            OutlineHook.render(context);
        });
    }
}
