package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.BlockBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.registry.ScriptBlocks;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** Registers the screen of every scripted block that has slots. */
@Mod.EventBusSubscriber(modid = "modjs", value = Dist.CLIENT)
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
