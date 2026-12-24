package com.itmecasey.modjs;

import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.settings.ModSettings;
import com.itmecasey.modjs.settings.Setting;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ModJS's own settings as a NeoForge {@link ModConfigSpec} ({@code config/modjs-common.toml}), built from the one list in {@link ModSettings}. The values are
 * pushed into common code whenever the config loads or reloads; common code also reads the file itself at startup, because it is needed before the loader
 * loads configs.
 */
final class ModJSConfig {
    private static final Map<String, ModConfigSpec.ConfigValue<?>> VALUES = new LinkedHashMap<>();
    private static ModConfigSpec spec;

    private ModJSConfig() {
    }

    static void register(IEventBus modBus, ModContainer container) {
        ModSettings.configure(FMLPaths.CONFIGDIR.get(), ScriptManager.root());
        ModSettings.load();
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        String section = null;
        for (Setting setting : ModSettings.definitions()) {
            if (!setting.section().equals(section)) {
                if (section != null) {
                    builder.pop();
                }
                section = setting.section();
                builder.push(section);
            }
            builder.comment(setting.comment());
            VALUES.put(setting.path(), define(builder, setting));
        }
        if (section != null) {
            builder.pop();
        }
        // a value the spec does not know is removed from the player's file
        builder.push(ModSettings.SCRIPT_SECTION);
        builder.comment(ModSettings.SCRIPT_TIMEOUT_COMMENT);
        VALUES.put(ModSettings.SCRIPT_TIMEOUT_PATH, builder.define(ModSettings.SCRIPT_TIMEOUT_KEY, Integer.valueOf(ModSettings.SCRIPT_TIMEOUT_DEFAULT)));
        builder.pop();
        spec = builder.build();
        container.registerConfig(ModConfig.Type.COMMON, spec, ModSettings.FILE);
        modBus.addListener((ModConfigEvent.Loading event) -> push(event.getConfig()));
        modBus.addListener((ModConfigEvent.Reloading event) -> push(event.getConfig()));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            ModJSConfigScreen.register(container);
        }
    }

    @SuppressWarnings("unchecked")
    private static ModConfigSpec.ConfigValue<?> define(ModConfigSpec.Builder builder, Setting setting) {
        return switch (setting.type()) {
            case BOOLEAN -> builder.define(setting.key(), (boolean) (Boolean) setting.fallback());
            case CHOICE -> builder.defineInList(setting.key(), (String) setting.fallback(), new ArrayList<>(setting.choices()));
            default -> builder.defineListAllowEmpty(setting.key(), (List<String>) setting.fallback(), () -> "", item -> item instanceof String);
        };
    }

    private static void push(ModConfig config) {
        if (config.getSpec() != spec) {
            return;
        }
        Map<String, Object> raw = new LinkedHashMap<>();
        VALUES.forEach((path, value) -> {
            Object current = value.get();
            raw.put(path, current instanceof List<?> list ? new ArrayList<>(list) : current);
        });
        ModSettings.apply(raw);
    }
}
