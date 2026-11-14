package com.itmecasey.modjs.unify;

import com.itmecasey.modjs.recipe.RecipeFilter;
import com.itmecasey.modjs.settings.ModSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Applies the {@code [unify]} settings of {@code config/modjs-common.toml}, the no-script way to set up unification (they used to be read from
 * {@code modjs/config/unify.json}; see {@link ModSettings}). Scripts run after it and can override anything in it.
 */
public final class UnifyFile {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");

    private UnifyFile() {
    }

    /** Parses {@code "tin=#c9d3d9"}, {@code "tin=0xc9d3d9"} or {@code "tin=13226969"}; null when it is not a color entry. */
    public static Object[] color(String entry) {
        int equals = entry.indexOf('=');
        if (equals <= 0) {
            return null;
        }
        String name = entry.substring(0, equals).trim().toLowerCase();
        String text = entry.substring(equals + 1).trim();
        try {
            long value;
            if (text.startsWith("#")) {
                value = Long.parseLong(text.substring(1), 16);
            } else if (text.startsWith("0x") || text.startsWith("0X")) {
                value = Long.parseLong(text.substring(2), 16);
            } else {
                value = Long.parseLong(text);
            }
            return name.isEmpty() ? null : new Object[] {name, (int) value};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Startup part: registers the materials. Call once before registry events are collected. */
    public static void applyStartup(Path root) {
        ModSettings.ensureLoaded(root);
        for (String entry : ModSettings.list("unify.colors")) {
            Object[] color = color(entry);
            if (color == null) {
                LOGGER.warn("[settings] unify.colors: '{}' is not a color entry such as \"tin=#c9d3d9\"", entry);
            } else {
                UnifyConfig.setColor((String) color[0], (Integer) color[1]);
            }
        }
        if (ModSettings.bool("unify.registerMaterials")) {
            UnifyConfig.addMaterials(ModSettings.list("unify.materials"), ModSettings.list("unify.kinds"), ModSettings.bool("unify.includeVanilla"));
        }
    }

    /** Server part: preferences, groups and skips. Call after {@link UnifyConfig#resetServer()} and before server scripts run. */
    public static void applyServer(Path root) {
        ModSettings.ensureLoaded(root);
        ModSettings.reloadIfChanged();
        UnifyConfig.Binding binding = new UnifyConfig.Binding();
        List<String> prefer = ModSettings.list("unify.prefer");
        if (!prefer.isEmpty()) {
            binding.prefer(prefer);
        }
        List<String> auto = ModSettings.list("unify.auto");
        if (!auto.isEmpty()) {
            binding.auto(auto);
        }
        binding.autoFluids(ModSettings.bool("unify.autoFluids"));
        UnifyConfig.setOres(ModSettings.bool("unify.oreWorldgen"), ModSettings.bool("unify.oreChunks"));
        try {
            binding.inputs(ModSettings.string("unify.inputs"));
        } catch (RuntimeException e) {
            LOGGER.error("[settings] unify.inputs: {}", e.getMessage());
        }
        List<String> skipItems = ModSettings.list("unify.skipItems");
        for (String mod : ModSettings.list("unify.skipMods")) {
            skipItems.add("@" + mod);
        }
        if (!skipItems.isEmpty()) {
            binding.skipItems(skipItems);
        }
        for (String id : ModSettings.list("unify.skipRecipes")) {
            UnifyConfig.skipRecipe(RecipeFilter.of(id));
        }
        binding.swapInventories(ModSettings.bool("unify.swapInventories"));
        binding.convertRecipes(ModSettings.bool("unify.convertRecipes"));
    }

    /** For tests: the settings of unification, by path. */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>();
        ModSettings.definitions().forEach(s -> keys.add(s.path()));
        return keys;
    }
}
