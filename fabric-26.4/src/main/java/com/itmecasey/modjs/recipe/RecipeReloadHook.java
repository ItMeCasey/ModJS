package com.itmecasey.modjs.recipe;

import com.google.gson.JsonElement;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies {@link RecipeChanges} to the recipes the game just loaded. The listener is appended to the server's reload listeners, so it applies after the vanilla {@link RecipeManager}, and the derived recipe data
 * (stonecutter lists, recipe book) is built after every listener finished, so swapping the map here is safe.
 * <p>
 * Filters run on each recipe's source JSON, read from the resource manager. Re-encoding loaded recipes is not
 * possible while their tags are still unbound, and the source JSON also covers recipe types that cannot be encoded.
 */
public final class RecipeReloadHook {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final FileToIdConverter RECIPE_FILES = FileToIdConverter.json("recipe");
    private static volatile Map<String, JsonObject> cachedSources = Map.of();

    /** Last captured recipe source JSON map, keyed by full recipe ID. */
    public static Map<String, JsonObject> cachedSources() {
        return cachedSources;
    }

    private RecipeReloadHook() {
    }

    /** The listener that runs after vanilla's own; the reloadable resources mixin appends it. */
    public static net.minecraft.server.packs.resources.PreparableReloadListener listener(net.minecraft.server.ReloadableServerResources resources) {
        return new Listener(resources.getRecipeManager());
    }

    private static RecipeMap mapOf(List<RecipeHolder<?>> recipes) {
        Map<net.minecraft.resources.ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = new java.util.LinkedHashMap<>();
        for (RecipeHolder<?> holder : recipes) {
            byKey.put(holder.id(), holder);
        }
        net.minecraft.core.HolderOwner<Recipe<?>> owner = new net.minecraft.core.HolderOwner<>() {
        };
        List<net.minecraft.core.Holder.Reference<Recipe<?>>> refs = new ArrayList<>(byKey.size());
        for (RecipeHolder<?> holder : byKey.values()) {
            refs.add(new BoundRecipeReference(owner, holder.id(), holder.value()));
        }
        // Go through RecipeMap.create so Fabric API's RecipeMapMixin initializes bySyncedSerializer.
        return RecipeMap.create(new net.minecraft.core.HolderLookup<>() {
            @Override
            public java.util.stream.Stream<net.minecraft.core.Holder.Reference<Recipe<?>>> listElements() {
                return refs.stream();
            }

            @Override
            public java.util.stream.Stream<net.minecraft.core.HolderSet.Named<Recipe<?>>> listTags() {
                return java.util.stream.Stream.empty();
            }

            @Override
            public java.util.Optional<net.minecraft.core.Holder.Reference<Recipe<?>>> get(net.minecraft.resources.ResourceKey<Recipe<?>> key) {
                return java.util.Optional.empty();
            }

            @Override
            public java.util.Optional<net.minecraft.core.HolderSet.Named<Recipe<?>>> get(net.minecraft.tags.TagKey<Recipe<?>> tag) {
                return java.util.Optional.empty();
            }
        });
    }

    private static final class BoundRecipeReference extends net.minecraft.core.Holder.Reference<Recipe<?>> {
        BoundRecipeReference(net.minecraft.core.HolderOwner<Recipe<?>> owner, net.minecraft.resources.ResourceKey<Recipe<?>> key, Recipe<?> value) {
            super(Type.STAND_ALONE, owner, key, value);
        }
    }

    private static Map<Identifier, JsonObject> readSources(ResourceManager resources) {
        Map<Identifier, JsonObject> sources = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : RECIPE_FILES.listMatchingResources(resources).entrySet()) {
            Identifier id = RECIPE_FILES.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement element = JsonParser.parseReader(reader);
                if (element.isJsonObject()) {
                    sources.put(id, element.getAsJsonObject());
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.debug("ModJS could not read recipe source {}", entry.getKey(), e);
            }
        }
        return sources;
    }

    private static final class Listener extends SimplePreparableReloadListener<Void> {
        private final RecipeManager manager;
        private net.minecraft.core.HolderLookup.Provider registries;

        Listener(RecipeManager manager) {
            this.manager = manager;
        }

        /** The registries with the tags of this reload; the ones the server resources hold do not have those yet. */
        @Override
        public void prepareSharedState(SharedState state) {
            registries = state.get(net.fabricmc.fabric.api.resource.v1.DataResourceLoader.REGISTRY_LOOKUP_KEY);
        }

        @Override
        protected Void prepare(ResourceManager resources, ProfilerFiller profiler) {
            return null;
        }

        @Override
        protected void apply(Void prepared, ResourceManager resources, ProfilerFiller profiler) {
            com.itmecasey.modjs.fabric.FabricBiomeModifiers.capture(resources);
            RecipeChanges changes = RecipeChanges.current();
            com.itmecasey.modjs.unify.Unifier unifier = com.itmecasey.modjs.unify.UnifyReload.prepare(resources);
            if (changes.isEmpty() && !unifier.active()) {
                Map<String, JsonObject> idleSources = new java.util.LinkedHashMap<>();
                for (Map.Entry<Identifier, JsonObject> entry : readSources(resources).entrySet()) {
                    idleSources.put(entry.getKey().toString(), entry.getValue());
                }
                cachedSources = java.util.Collections.unmodifiableMap(idleSources);
                if (com.itmecasey.modjs.game.ServerState.get() != null) { com.itmecasey.modjs.network.ModJSNetwork.sendToAll("modjs:sync_machine_recipes", com.google.gson.JsonParser.parseString(com.itmecasey.modjs.recipe.MachineRecipeViewer.toSyncJson())); }
                EventGroups.SERVER.post("afterRecipes", new EventJS());
                return;
            }
            Map<Identifier, JsonObject> sources = readSources(resources);
            RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
            List<RecipeHolder<?>> result = new ArrayList<>();
            int before = manager.getRecipes().size();
            int withoutSource = 0;
            for (RecipeHolder<?> holder : manager.getRecipes()) {
                Identifier id = holder.id().identifier();
                JsonObject source = sources.get(id);
                if (source == null) {
                    // Recipes with no file (for example generated ones) can still be removed by id or mod.
                    withoutSource++;
                    if (changes.apply(id.toString(), new JsonObject()) != null) {
                        result.add(holder);
                    }
                    continue;
                }
                JsonObject changed = changes.apply(id.toString(), source);
                if (changed == null) {
                    continue;
                }
                changed = unifier.apply(id.toString(), changed);
                if (changed == source) {
                    result.add(holder);
                    continue;
                }
                DataResult<Recipe<?>> decoded = Recipe.DIRECT_CODEC.parse(ops, changed);
                Recipe<?> recipe = decoded.result().orElse(null);
                if (recipe == null) {
                    LOGGER.error("ModJS could not rebuild recipe {}: {}", id, decoded.error().map(e -> e.message()).orElse("unknown error"));
                    result.add(holder);
                } else {
                    result.add(new RecipeHolder<>(holder.id(), recipe));
                }
            }
            for (Map.Entry<String, JsonObject> conversion : unifier.conversionRecipes().entrySet()) {
                Recipe<?> recipe = Recipe.DIRECT_CODEC.parse(ops, conversion.getValue()).result().orElse(null);
                if (recipe != null) {
                    result.add(new RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                        Identifier.parse(conversion.getKey())), recipe));
                } else {
                    LOGGER.error("ModJS could not build conversion recipe {}", conversion.getKey());
                }
            }
            manager.recipes = mapOf(result);
            Map<String, JsonObject> stringSources = new java.util.LinkedHashMap<>();
            for (Map.Entry<Identifier, JsonObject> entry : sources.entrySet()) {
                stringSources.put(entry.getKey().toString(), entry.getValue());
            }
            cachedSources = java.util.Collections.unmodifiableMap(stringSources);
            for (String missingId : changes.unmatchedRemovalIds()) {
                List<String> suggestions = RecipeDiscovery.suggest(missingId, stringSources, 5);
                if (suggestions.isEmpty()) {
                    LOGGER.warn("ModJS recipe removal matched 0 recipes: '{}' (try event.remove({ output: '...' }) or /modjs recipes)", missingId);
                } else {
                    LOGGER.warn("ModJS recipe removal matched 0 recipes: '{}'. Did you mean: {}", missingId, String.join(", ", suggestions));
                }
            }            for (String missingId : changes.unmatchedReplacementIds()) {
                List<String> suggestions = RecipeDiscovery.suggest(missingId, stringSources, 5);
                if (suggestions.isEmpty()) {
                    LOGGER.warn("ModJS recipe replacement matched 0 recipes: '{}' (check the recipe id or use /modjs recipes)", missingId);
                } else {
                    LOGGER.warn("ModJS recipe replacement matched 0 recipes: '{}'. Did you mean: {}", missingId, String.join(", ", suggestions));
                }
            }
            if (com.itmecasey.modjs.game.ServerState.get() != null) { com.itmecasey.modjs.network.ModJSNetwork.sendToAll("modjs:sync_machine_recipes", com.google.gson.JsonParser.parseString(com.itmecasey.modjs.recipe.MachineRecipeViewer.toSyncJson())); }
            EventGroups.SERVER.post("afterRecipes", new EventJS());
            LOGGER.info("ModJS recipes: {} loaded, {} removed, {} rewritten, {} without a source file; unify rewrote {} outputs and {} inputs, added {} conversions",
                before, changes.removedCount(), changes.replacedCount(), withoutSource, unifier.outputsRewritten(), unifier.inputsRewritten(),
                unifier.conversionRecipes().size());
        }
    }
}
