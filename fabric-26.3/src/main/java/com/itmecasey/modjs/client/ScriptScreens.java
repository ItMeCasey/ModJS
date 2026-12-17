package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.BlockBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.registry.ScriptBlocks;

/** Registers the screen of every scripted block that has slots. */
public final class ScriptScreens {
    private ScriptScreens() {
    }

    public static void register() {
        for (BlockBuilderJS block : RegistryManager.blocks()) {
            if (block.containerRows() == 0 && block.hasScriptInventory() && ScriptBlocks.menu(block.fullId()) != null) {
                net.minecraft.client.gui.screens.MenuScreens.register(ScriptBlocks.menu(block.fullId()), ScriptContainerScreen::new);
            }
        }
    }
}
