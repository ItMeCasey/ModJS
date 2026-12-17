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
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/**
 * Connects Fabric API's client events to ModJS's {@link Bus}. Key presses and screen changes are posted by the client mixins
 * in {@code mixins/fabric26}. Only loaded on a client.
 */
public final class FabricClientEvents {
    private FabricClientEvents() {
    }

    /** For the client tour: hands a key press to the game's own keyboard handler, which is private, so no desktop input is needed. */
    public static void pressKeyForTests(int key) throws ReflectiveOperationException {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        java.lang.reflect.Method method = net.minecraft.client.KeyboardHandler.class.getDeclaredMethod("keyPress", long.class, int.class, net.minecraft.client.input.KeyEvent.class);
        method.setAccessible(true);
        method.invoke(mc.keyboardHandler, mc.getWindow().handle(), 1, new net.minecraft.client.input.KeyEvent(key, key, 0, false));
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
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            WorldOverlayHook.render(context);
            OutlineHook.render(context);
        });
    }
}
