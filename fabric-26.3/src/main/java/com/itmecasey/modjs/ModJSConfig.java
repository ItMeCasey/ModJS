package com.itmecasey.modjs;

import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.settings.ModSettings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import java.nio.file.Path;

/**
 * ModJS's own settings on Fabric: {@code config/modjs-common.toml}, written and read by the shared {@link ModSettings}. Fabric has no
 * config system to hand the file to, so an edited file is picked up by checking its timestamp once a second.
 */
final class ModJSConfig {
    private ModJSConfig() {
    }

    static void register(Path configDir) {
        ModSettings.configure(configDir, ScriptManager.root());
        ModSettings.load();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 == 0) {
                ModSettings.reloadIfChanged();
            }
        });
    }
}
