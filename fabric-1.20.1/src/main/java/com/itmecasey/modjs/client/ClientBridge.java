package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import com.itmecasey.modjs.registry.ItemBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import com.itmecasey.modjs.fabric.event.ClientPlayerNetworkEvent;
import com.itmecasey.modjs.fabric.event.ClientTickEvent;
import com.itmecasey.modjs.fabric.event.InputEvent;
import com.itmecasey.modjs.fabric.event.ItemTooltipEvent;

/** Client-only bridges. Only loaded on the physical client. */
public final class ClientBridge {
    private ClientBridge() {
    }

    /** What a script sees for simple client events such as ticks and key presses. */
    public static final class ClientEventJS extends EventJS {
        private final int key;
        private final int action;

        ClientEventJS(int key, int action) {
            this.key = key;
            this.action = action;
        }

        /** GLFW key code, for example 65 for A. */
        public int getKey() {
            return key;
        }

        /** 0 = release, 1 = press, 2 = repeat. */
        public int getAction() {
            return action;
        }
    }

    public static void register() {
        ClientQueriesImpl.install();
        net.minecraft.client.Minecraft toastHost = net.minecraft.client.Minecraft.getInstance();
        toastHost.execute(() -> ClientTweaks.installToastComponent(new ScriptedToasts(toastHost)));

        com.itmecasey.modjs.fabric.client.FabricClientEvents.register();
        ScriptedHud.register();
        ScriptedKeys.register();
        ScriptEntityRenderers.register();
        ScriptParticles.register();
        ScriptScreens.register();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client ->
            EventGroups.CLIENT.post("init", new EventJS()));
        com.itmecasey.modjs.client.ScriptedScreens.setScreenshotHook(name -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            mc.execute(() -> net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {
            }));
        });

        com.itmecasey.modjs.client.ScriptedScreens.setHooks(name -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            com.itmecasey.modjs.client.TitleScreenConfig config = com.itmecasey.modjs.client.ScriptedScreens.get(name);
            if (config != null) {
                mc.execute(() -> mc.setScreen(new ScriptedTitleScreen(config, mc.screen)));
            }
        }, () -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            mc.execute(() -> mc.setScreen(null));
        });

        com.itmecasey.modjs.fabric.Bus.on(com.itmecasey.modjs.fabric.event.DebugTextEvent.class, e -> {
            for (boolean left : new boolean[] {true, false}) {
                String name = left ? "leftDebugInfo" : "rightDebugInfo";
                if (EventGroups.CLIENT.hasHandlers(name)) {
                    com.itmecasey.modjs.client.DebugInfoEventJS js = new com.itmecasey.modjs.client.DebugInfoEventJS();
                    EventGroups.CLIENT.post(name, js);
                    (left ? e.getLeft() : e.getRight()).addAll(js.lines());
                }
            }
        });

        com.itmecasey.modjs.fabric.Bus.on(ClientPlayerNetworkEvent.LoggingIn.class, e -> {
            for (String line : com.itmecasey.modjs.script.ErrorNotice.lines(com.itmecasey.modjs.script.ScriptType.CLIENT)) {
                e.getPlayer().sendSystemMessage(Component.literal(line).withStyle(net.minecraft.ChatFormatting.RED));
            }
            java.util.List<String> loaded = new java.util.ArrayList<>();
            net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().forEach(mod -> {
                loaded.add(mod.getMetadata().getId());
                loaded.add(mod.getMetadata().getName());
            });
            String hint = ClientTweaks.experimentalModHint(loaded);
            if (hint != null) {
                e.getPlayer().sendSystemMessage(Component.literal(hint).withStyle(net.minecraft.ChatFormatting.YELLOW));
            }
        });

        com.itmecasey.modjs.fabric.Bus.on(com.itmecasey.modjs.fabric.event.ScreenEvent.Opening.class, e -> {
            net.minecraft.client.gui.screens.Screen opening = e.getNewScreen();
            // The game asks about an experimental or old world while it still holds the world's lock, and an answer opens the world, so it has to wait
            if (opening instanceof net.minecraft.client.gui.screens.ConfirmScreen
                    || opening instanceof net.minecraft.client.gui.screens.BackupConfirmScreen) {
                net.minecraft.client.Minecraft game = net.minecraft.client.Minecraft.getInstance();
                game.tell(() -> {
                    if (game.screen == opening) {
                        com.itmecasey.modjs.client.ClientTweaks.autoConfirmExperimental(opening);
                    }
                });
                return;
            }
            if (com.itmecasey.modjs.client.ClientTweaks.autoConfirmExperimental(opening)) {
                e.setCanceled(true);
                return;
            }
            com.itmecasey.modjs.client.TitleScreenConfig config = com.itmecasey.modjs.client.TitleScreenConfig.current();
            if (config != null && e.getNewScreen() != null && e.getNewScreen().getClass() == net.minecraft.client.gui.screens.TitleScreen.class) {
                e.setNewScreen(new ScriptedTitleScreen(config));
            }
            com.itmecasey.modjs.client.TitleScreenConfig pconfig = PauseScreenConfig.current();
            if (pconfig != null && e.getNewScreen() != null && e.getNewScreen().getClass() == net.minecraft.client.gui.screens.PauseScreen.class) {
                e.setNewScreen(new ScriptedPauseScreen(pconfig));
            }
        });

        com.itmecasey.modjs.fabric.Bus.on(ItemTooltipEvent.class, e -> {
            ItemStack stack = e.getItemStack();
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            for (ItemBuilderJS builder : RegistryManager.items()) {
                if (builder.fullId().equals(id)) {
                    builder.tooltips().forEach(line -> e.getToolTip().add(Component.literal(line)));
                }
            }
            if (EventGroups.ITEM.hasHandlers("dynamicTooltips")) {
                EventGroups.ITEM.post("dynamicTooltips", id, new TooltipEventJS(stack, e.getToolTip()));
            }
            if (EventGroups.ITEM.hasHandlers("tooltip")) {
                EventGroups.ITEM.post("tooltip", new TooltipEventJS(stack, e.getToolTip()));
            }
        });

        com.itmecasey.modjs.fabric.Bus.on(ClientPlayerNetworkEvent.LoggingIn.class, e -> {
            if (EventGroups.CLIENT.hasHandlers("loggedIn")) {
                EventGroups.CLIENT.post("loggedIn", new ClientEventJS(0, 0));
            }
        });

        com.itmecasey.modjs.fabric.Bus.on(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            com.itmecasey.modjs.client.overlay.WorldOverlay.forgetBlocks();
            if (EventGroups.CLIENT.hasHandlers("loggedOut")) {
                EventGroups.CLIENT.post("loggedOut", new ClientEventJS(0, 0));
            }
        });

        com.itmecasey.modjs.fabric.Bus.on(ClientTickEvent.Post.class, e -> {
            ScriptedKeys.tick();
            com.itmecasey.modjs.config.ConfigManager.tickClient();
            if (EventGroups.CLIENT.hasHandlers("tick")) {
                EventGroups.CLIENT.post("tick", new ClientEventJS(0, 0));
            }
        });

        com.itmecasey.modjs.fabric.Bus.on(InputEvent.Key.class, e -> {
            KeyDispatch.fire(e.getKey(), e.getAction());
        });
    }

    /** Opens the ModJS Script Library screen on the client thread. */
    public static void openLibraryScreen() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(new ScriptLibraryScreen(mc.screen)));
    }

    /** Opens the ModJS Script Inspector screen on the client thread. */
    public static void openInspectorScreen(String serverLinesJson) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(new ScriptInspectorScreen(mc.screen, serverLinesJson)));
    }

    /** Hot-reloads client_scripts on the client thread without restarting the game. */
    public static void reloadClientScripts() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.execute(() -> {
            com.itmecasey.modjs.script.ScriptManager.of(com.itmecasey.modjs.script.ScriptType.CLIENT).reload();
            if (mc.player != null) { java.util.List<String> errs = com.itmecasey.modjs.script.ErrorNotice.lines(com.itmecasey.modjs.script.ScriptType.CLIENT); if (errs.isEmpty()) { mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("ModJS: client scripts reloaded (0 errors).")); } else { for (String line : errs) { mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal(line)); } } }
        });
    }
}