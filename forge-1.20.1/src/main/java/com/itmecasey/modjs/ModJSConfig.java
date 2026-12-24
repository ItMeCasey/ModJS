package com.itmecasey.modjs;

import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.settings.ModSettings;
import com.itmecasey.modjs.settings.Setting;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ModJS's own settings as a Forge {@link ForgeConfigSpec} ({@code config/modjs-common.toml}), built from the one list in {@link ModSettings}. The values are
 * pushed into common code whenever the config loads or reloads; common code also reads the file itself at startup, because it is needed before the loader
 * loads configs.
 */
final class ModJSConfig {
    private static final Map<String, ForgeConfigSpec.ConfigValue<?>> VALUES = new LinkedHashMap<>();
    private static ForgeConfigSpec spec;

    private ModJSConfig() {
    }

    @SuppressWarnings("removal") // NeoForge 1.20.1, where this jar also runs, has no other way
    static void register(FMLJavaModLoadingContext context) {
        ModSettings.configure(FMLPaths.CONFIGDIR.get(), ScriptManager.root());
        ModSettings.load();
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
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
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, spec, ModSettings.FILE);
        IEventBus modBus = context.getModEventBus();
        modBus.addListener((ModConfigEvent.Loading event) -> push(event.getConfig()));
        modBus.addListener((ModConfigEvent.Reloading event) -> push(event.getConfig()));
    }

    @SuppressWarnings("unchecked")
    private static ForgeConfigSpec.ConfigValue<?> define(ForgeConfigSpec.Builder builder, Setting setting) {
        return switch (setting.type()) {
            case BOOLEAN -> builder.define(setting.key(), (boolean) (Boolean) setting.fallback());
            case CHOICE -> builder.defineInList(setting.key(), (String) setting.fallback(), new ArrayList<>(setting.choices()));
            default -> builder.defineListAllowEmpty(setting.key(), (List<String>) setting.fallback(), item -> item instanceof String);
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
