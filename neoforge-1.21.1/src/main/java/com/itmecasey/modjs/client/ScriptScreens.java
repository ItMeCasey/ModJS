package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.registry.ScriptBlocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Registers the screen of every scripted block that has slots. */
public final class ScriptScreens {
    private ScriptScreens() {
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        for (com.itmecasey.modjs.registry.BlockBuilderJS block : RegistryManager.blocks()) {
            if (block.containerRows() == 0 && block.hasScriptInventory() && ScriptBlocks.menu(block.fullId()) != null) {
                event.register(ScriptBlocks.menu(block.fullId()), ScriptContainerScreen::new);
            }
        }
    }
}
