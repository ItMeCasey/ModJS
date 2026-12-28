package com.itmecasey.modjs.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.game.Scheduler;
import com.itmecasey.modjs.loot.LootEventJS;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.persistent.PersistentBinding;
import com.itmecasey.modjs.recipe.RecipeChanges;
import com.itmecasey.modjs.recipe.RecipesEventJS;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import com.itmecasey.modjs.tags.TagChanges;
import com.itmecasey.modjs.tags.TagsEventJS;
import com.itmecasey.modjs.worldgen.WorldgenEventJS;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Re-runs scripts and fills the generated packs. Called whenever the game scans for packs. */
public final class DataBuilder {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("modjs");

    /** Extra writers (for example registered items and blocks) that contribute to the client assets. */
    private static final List<Consumer<GeneratedData>> CLIENT_CONTRIBUTORS = new ArrayList<>();
    private static final List<Consumer<GeneratedData>> SERVER_CONTRIBUTORS = new ArrayList<>();

    private DataBuilder() {
    }

    public static void addClientContributor(Consumer<GeneratedData> contributor) {
        CLIENT_CONTRIBUTORS.add(contributor);
    }

    public static void addServerContributor(Consumer<GeneratedData> contributor) {
        SERVER_CONTRIBUTORS.add(contributor);
    }

    public static void buildServerData(GeneratedData data) {
        data.clear();
        RecipeChanges.reset();
        com.itmecasey.modjs.recipe.MachineRecipeViewer.reset();
        TagChanges.reset();
        for (java.nio.file.Path packRoot : ScriptManager.roots()) {
            FolderImporter.importInto(packRoot.resolve("data"), data, true);
        }
        Scheduler.reset();
        PersistentBinding.resetCache();
        com.itmecasey.modjs.unify.UnifyConfig.resetServer();
        com.itmecasey.modjs.unify.UnifyFile.applyServer(ScriptManager.root());
        ScriptManager.of(ScriptType.SERVER).reload();

        EventGroups.SERVER.post("highPriorityData", new DataEventJS(data));
        SERVER_CONTRIBUTORS.forEach(contributor -> contributor.accept(data));

        RecipesEventJS recipes = new RecipesEventJS();
        EventGroups.SERVER.post("recipes", recipes);
        recipes.writeTo(data);

        for (String registry : EventGroups.SERVER.extraIds("tags")) {
            TagsEventJS tags = new TagsEventJS(registry);
            EventGroups.SERVER.postExact("tags", registry, tags);
            tags.writeTo(data);
        }

        if (com.itmecasey.modjs.script.PlatformBinding.atLeast(26, 1)) {
            com.itmecasey.modjs.villager.TradeData.writeTo(data);
        }

        EventGroups.SERVER.post("blockLootTables", new LootEventJS("blocks", "minecraft:block", data));
        EventGroups.SERVER.post("entityLootTables", new LootEventJS("entities", "minecraft:entity", data));
        EventGroups.SERVER.post("chestLootTables", new LootEventJS("chests", "minecraft:chest", data));
        EventGroups.SERVER.post("genericLootTables", new LootEventJS("", "minecraft:generic", data));
        EventGroups.SERVER.post("advancements", new com.itmecasey.modjs.advancement.AdvancementEventJS(data));
        WorldgenEventJS worldgen = new WorldgenEventJS(data);
        EventGroups.WORLDGEN.post("add", worldgen);
        for (com.itmecasey.modjs.registry.EntityBuilderJS entity : com.itmecasey.modjs.registry.RegistryManager.entities()) {
            int index = 0;
            for (com.itmecasey.modjs.registry.EntityBuilderJS.SpawnSpec spawn : entity.spawns()) {
                worldgen.addSpawnEntry(entity.namespace() + "_" + entity.id().replace('/', '_') + "_spawn" + index++, entity.fullId(), spawn.weight(),
                    spawn.minCount(), spawn.maxCount(), spawn.biomes());
            }
        }
        EventGroups.DIMENSION.post("add", new com.itmecasey.modjs.worldgen.DimensionEventJS(data));
        com.itmecasey.modjs.worldgen.WorldTypes.writeTo(data);

        EventGroups.SERVER.post("generateData", new DataEventJS(data));
        writePackMetadata(data);
        LOGGER.info("ModJS generated {} data file(s)", data.size());
    }

    public static void buildClientAssets(GeneratedData data) {
        data.clear();
        for (java.nio.file.Path packRoot : ScriptManager.roots()) {
            FolderImporter.importInto(packRoot.resolve("assets"), data);
        }
        ScriptManager.of(ScriptType.CLIENT).reload();

        EventGroups.CLIENT.post("highPriorityAssets", new DataEventJS(data));
        CLIENT_CONTRIBUTORS.forEach(contributor -> contributor.accept(data));

        com.itmecasey.modjs.client.KeyBindingEventJS.rebuild();
        if (!com.itmecasey.modjs.client.KeyBindingEventJS.current().isEmpty()) {
            JsonObject keyNames = existingLang(data, "en_us");
            com.itmecasey.modjs.client.KeyBindingEventJS.addNames(keyNames);
            data.putJson("modjs", "lang/en_us", keyNames);
        }

        for (String language : EventGroups.CLIENT.extraIds("lang")) {
            LangEventJS lang = new LangEventJS(language);
            EventGroups.CLIENT.postExact("lang", language, lang);
            JsonObject json = existingLang(data, language);
            lang.entries().forEach(json::addProperty);
            data.putJson("modjs", "lang/" + language, json);
        }

        if (com.itmecasey.modjs.worldgen.WorldTypes.any()) {
            JsonObject json = existingLang(data, "en_us");
            com.itmecasey.modjs.worldgen.WorldTypes.addNames(json);
            data.putJson("modjs", "lang/en_us", json);
        }

        if (EventGroups.CLIENT.hasHandlers("splashes")) {
            com.itmecasey.modjs.client.SplashEventJS splashes = new com.itmecasey.modjs.client.SplashEventJS(com.itmecasey.modjs.client.SplashEventJS.readVanilla());
            EventGroups.CLIENT.post("splashes", splashes);
            data.putText("minecraft", "texts/splashes.txt", splashes.toFile());
        }
        com.itmecasey.modjs.client.TitleScreenConfig title = new com.itmecasey.modjs.client.TitleScreenConfig();
        EventGroups.CLIENT.post("titleScreen", title);
        com.itmecasey.modjs.client.ScriptedScreens.rebuild(EventGroups.CLIENT);
        com.itmecasey.modjs.client.TitleScreenConfig.set(EventGroups.CLIENT.hasHandlers("titleScreen") ? title : null);
        com.itmecasey.modjs.client.TitleScreenConfig pause = com.itmecasey.modjs.client.TitleScreenConfig.forPause();
        EventGroups.CLIENT.post("pauseScreen", pause);
        com.itmecasey.modjs.client.PauseScreenConfig.set(EventGroups.CLIENT.hasHandlers("pauseScreen") ? pause : null);

        EventGroups.CLIENT.post("generateAssets", new DataEventJS(data));
        LOGGER.info("ModJS generated {} asset file(s)", data.size());
    }

    private static JsonObject existingLang(GeneratedData data, String language) {
        byte[] bytes = data.get("modjs", "lang/" + language + ".json");
        if (bytes == null) {
            return new JsonObject();
        }
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void writePackMetadata(GeneratedData data) {
        // Nothing to add yet; kept as the single place for future pack-level files.
    }
}
