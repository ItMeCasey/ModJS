package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.BlockBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.registry.ScriptBlocks;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Registers the screen of every scripted block that has slots. */
public final class ScriptScreens {
    private ScriptScreens() {
    }

    public static void register() {
        for (BlockBuilderJS block : RegistryManager.blocks()) {
            if (block.containerRows() == 0 && block.hasScriptInventory() && ScriptBlocks.menu(block.fullId()) != null) {
                // 26.4 keeps screens in a client registry; Fabric API leaves it open until the client entrypoints have run
                Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ScriptBlocks.menu(block.fullId())), constructor(block.fullId()));
            }
        }
    }

    /** A constructor of its own for each block: the screen registry refuses the same object under two ids. */
    private static MenuScreens.ScreenConstructor<ScriptBlocks.ScriptMenu, ScriptContainerScreen> constructor(String block) {
        return (menu, inventory, title) -> {
            java.util.Objects.requireNonNull(block);
            return new ScriptContainerScreen(menu, inventory, title);
        };
    }
}
