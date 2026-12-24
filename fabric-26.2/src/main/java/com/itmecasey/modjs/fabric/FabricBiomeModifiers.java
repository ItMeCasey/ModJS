package com.itmecasey.modjs.fabric;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Fabric has no data-driven biome modifiers, so ModJS applies them itself: the files that {@code WorldgenEvents} (or a data pack) puts in
 * {@code data/<namespace>/fabric/biome_modifier/} use the same shape as NeoForge's, with the {@code fabric:} namespace on the type, and are
 * applied through Fabric API's biome modification API when a world's registries are finished.
 */
public final class FabricBiomeModifiers {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final FileToIdConverter FILES = FileToIdConverter.json("fabric/biome_modifier");

    private record Modifier(Identifier id, String type, JsonObject json) {
    }

    private static volatile List<Modifier> loaded = List.of();
    /** The registries of the loading world; this Fabric API has no registry access on the biome selection context. */
    private static volatile net.minecraft.core.HolderLookup.Provider registries;

    private FabricBiomeModifiers() {
    }

    /** Reads the modifier files of the data packs that are loading; called from ModJS's reload listener, before the server starts. */
    public static void capture(ResourceManager resources, net.minecraft.core.HolderLookup.Provider worldRegistries) {
        registries = worldRegistries;
        List<Modifier> out = new ArrayList<>();
        for (Map.Entry<Identifier, Resource> entry : FILES.listMatchingResources(resources).entrySet()) {
            Identifier id = FILES.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                out.add(new Modifier(id, json.get("type").getAsString(), json));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("ModJS could not read the biome modifier {}: {}", id, e.toString());
            }
        }
        loaded = List.copyOf(out);
    }

    public static void register() {
        var modification = BiomeModifications.create(Identifier.fromNamespaceAndPath("modjs", "biome_modifiers"));
        modification.add(ModificationPhase.ADDITIONS, biome -> !loaded.isEmpty(), (biome, context) -> apply(biome, context, true));
        modification.add(ModificationPhase.POST_PROCESSING, biome -> !loaded.isEmpty(), (biome, context) -> apply(biome, context, false));
    }

    private static void apply(BiomeSelectionContext biome, BiomeModificationContext context, boolean additions) {
        for (Modifier modifier : loaded) {
            boolean adds = modifier.type().equals("fabric:add_features") || modifier.type().equals("fabric:add_spawns");
            if (adds != additions || modifier.type().startsWith("modjs:") || !biomes(modifier.json().get("biomes")).test(biome)) {
                continue;
            }
            try {
                switch (modifier.type()) {
                    case "fabric:add_features" -> {
                        GenerationStep.Decoration step = step(modifier.json().get("step").getAsString());
                        for (ResourceKey<PlacedFeature> key : features(biome, modifier.json().get("features"))) {
                            context.getGenerationSettings().addFeature(step, key);
                        }
                    }
                    case "fabric:remove_features" -> {
                        for (ResourceKey<PlacedFeature> key : features(biome, modifier.json().get("features"))) {
                            context.getGenerationSettings().removeFeature(key);
                        }
                    }
                    case "fabric:add_spawns" -> {
                        for (JsonElement element : modifier.json().getAsJsonArray("spawners")) {
                            addSpawn(context, element.getAsJsonObject());
                        }
                    }
                    case "fabric:remove_spawns" -> {
                        Predicate<EntityType<?>> entities = entities(modifier.json().get("entity_types"));
                        context.getMobSpawnSettings().removeSpawns((category, data) -> entities.test(data.type()));
                    }
                    default -> LOGGER.warn("ModJS does not know the biome modifier type {} ({})", modifier.type(), modifier.id());
                }
            } catch (RuntimeException e) {
                LOGGER.error("ModJS could not apply the biome modifier {}: {}", modifier.id(), e.toString());
            }
        }
    }

    private static void addSpawn(BiomeModificationContext context, JsonObject spawner) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(spawner.get("type").getAsString()))
            .orElseThrow(() -> new IllegalArgumentException("Unknown entity type " + spawner.get("type").getAsString()));
        int min = spawner.has("minCount") ? spawner.get("minCount").getAsInt() : 1;
        int max = spawner.has("maxCount") ? spawner.get("maxCount").getAsInt() : min;
        context.getMobSpawnSettings().addSpawn(type.getCategory(), new MobSpawnSettings.SpawnerData(type, min, max), spawner.get("weight").getAsInt());
    }

    private static GenerationStep.Decoration step(String name) {
        return GenerationStep.Decoration.valueOf(name.toUpperCase(Locale.ROOT));
    }

    private static List<String> strings(JsonElement element) {
        List<String> out = new ArrayList<>();
        if (element == null) {
            return out;
        }
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(e -> out.add(e.getAsString()));
        } else {
            out.add(element.getAsString());
        }
        return out;
    }

    private static Predicate<BiomeSelectionContext> biomes(JsonElement element) {
        List<String> wanted = strings(element);
        return biome -> {
            for (String entry : wanted) {
                if (entry.startsWith("#")
                    ? biome.hasTag(TagKey.create(Registries.BIOME, Identifier.parse(entry.substring(1))))
                    : biome.getBiomeKey().identifier().equals(Identifier.parse(entry))) {
                    return true;
                }
            }
            return false;
        };
    }

    private static List<ResourceKey<PlacedFeature>> features(BiomeSelectionContext biome, JsonElement element) {
        List<ResourceKey<PlacedFeature>> out = new ArrayList<>();
        for (String entry : strings(element)) {
            if (entry.startsWith("#")) {
                TagKey<PlacedFeature> tag = TagKey.create(Registries.PLACED_FEATURE, Identifier.parse(entry.substring(1)));
                for (Holder<PlacedFeature> holder : registries.lookupOrThrow(Registries.PLACED_FEATURE).get(tag).<Iterable<Holder<PlacedFeature>>>map(named -> named).orElse(List.of())) {
                    holder.unwrapKey().ifPresent(out::add);
                }
            } else {
                out.add(ResourceKey.create(Registries.PLACED_FEATURE, Identifier.parse(entry)));
            }
        }
        return out;
    }

    private static Predicate<EntityType<?>> entities(JsonElement element) {
        List<String> wanted = strings(element);
        return type -> {
            for (String entry : wanted) {
                if (entry.startsWith("#")
                    ? BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(TagKey.create(Registries.ENTITY_TYPE, Identifier.parse(entry.substring(1))))
                    : BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(Identifier.parse(entry))) {
                    return true;
                }
            }
            return false;
        };
    }
}
