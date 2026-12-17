package com.itmecasey.modjs;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** The in-game config screen (mod list, Config button). Client only; kept apart so a server never loads it. */
final class ModJSConfigScreen {
    private ModJSConfigScreen() {
    }

    static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
