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

import java.util.ArrayList;
import java.util.List;

/** Reads the script recipe types' recipes from the running server's recipe manager, and item tags from the item registry. */
public final class MachineRecipeSource implements MachineRecipeScripts.Source {
    /** Tag membership from the item registry. */
    static final MachineMatcher.TagResolver TAGS = (tag, itemId) -> {
        ResourceLocation tagId = ResourceLocation.tryParse(tag);
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (tagId == null || id == null) {
            return false;
        }
        return BuiltInRegistries.ITEM.getHolder(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id)).map(holder -> holder.is(TagKey.<Item>create(Registries.ITEM, tagId))).orElse(false);
    };

    /** Connects {@code Utils.findRecipe} and {@code Utils.recipesOfType} to this source. */
    static void install() {
        MachineRecipeScripts.setSource(new MachineRecipeSource());
    }

    @Override
    public List<MachineMatcher.Entry> recipes(String type) {
        MinecraftServer server = ServerState.get();
        ScriptMachineRecipe.Kind kind = RecipeTypeRegistry.kind(type);
        if (server == null || kind == null) {
            return List.of();
        }
        List<MachineMatcher.Entry> entries = new ArrayList<>();
        for (ScriptMachineRecipe recipe : server.getRecipeManager().getAllRecipesFor(kind.type())) {
            entries.add(new MachineMatcher.Entry(recipe.getId().toString(), recipe.data()));
        }
        return entries;
    }

    @Override
    public MachineMatcher.TagResolver tags() {
        return TAGS;
    }
}
