package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.BlockBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.registry.ScriptBlocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the screen of every scripted block that has slots. */
@EventBusSubscriber(modid = "modjs", value = Dist.CLIENT)
public final class ScriptScreens {
    private ScriptScreens() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) {
            return;
        }
        for (BlockBuilderJS block : RegistryManager.blocks()) {
            if (block.containerRows() == 0 && block.hasScriptInventory() && ScriptBlocks.menu(block.fullId()) != null) {
                event.register(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ScriptBlocks.menu(block.fullId())),
                    () -> (MenuScreens.ScreenConstructor<ScriptBlocks.ScriptMenu, ScriptContainerScreen>) ScriptContainerScreen::new);
            }
        }
    }
}
