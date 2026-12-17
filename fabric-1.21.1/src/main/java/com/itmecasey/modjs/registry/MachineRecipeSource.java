package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.game.ServerState;
import com.itmecasey.modjs.recipe.MachineMatcher;
import com.itmecasey.modjs.recipe.MachineRecipeScripts;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads the script recipe types' recipes from the running server's recipe manager, and item tags from the item registry. */
public final class MachineRecipeSource implements MachineRecipeScripts.Source {
    /** Tag membership from the item registry. */
    static final MachineMatcher.TagResolver TAGS = (tag, itemId) -> {
        ResourceLocation tagId = ResourceLocation.tryParse(tag);
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (tagId == null || id == null) {
            return false;
        }
        return BuiltInRegistries.ITEM.getHolder(id).map(holder -> holder.is(TagKey.<Item>create(Registries.ITEM, tagId))).orElse(false);
    };

    private Collection<RecipeHolder<?>> cachedFrom;
    private Map<String, List<MachineMatcher.Entry>> cached = Map.of();

    /** Connects {@code Utils.findRecipe} and {@code Utils.recipesOfType} to this source. */
    static void install() {
        MachineRecipeScripts.setSource(new MachineRecipeSource());
    }

    @Override
    public synchronized List<MachineMatcher.Entry> recipes(String type) {
        MinecraftServer server = ServerState.get();
        if (server == null) {
            return List.of();
        }
        Collection<RecipeHolder<?>> all = server.getRecipeManager().getRecipes();
        if (all != cachedFrom) {
            Map<String, List<MachineMatcher.Entry>> byType = new HashMap<>();
            for (RecipeHolder<?> holder : all) {
                if (holder.value() instanceof ScriptMachineRecipe recipe) {
                    byType.computeIfAbsent(recipe.kind().id(), k -> new ArrayList<>())
                        .add(new MachineMatcher.Entry(holder.id().toString(), recipe.data()));
                }
            }
            cached = byType;
            cachedFrom = all;
        }
        return cached.getOrDefault(type, List.of());
    }

    @Override
    public MachineMatcher.TagResolver tags() {
        return TAGS;
    }
}
