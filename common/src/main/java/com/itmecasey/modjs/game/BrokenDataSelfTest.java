package com.itmecasey.modjs.game;

import com.google.gson.JsonParser;
import com.itmecasey.modjs.data.DataBuilder;
import com.itmecasey.modjs.format.DataFolders;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.script.PlatformBinding;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Self test for broken data: files that would fail a registry load go into the data pack before the server loads. A server
 * that starts at all is most of the proof; {@link #run} checks which files were taken out.
 */
public final class BrokenDataSelfTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final String NAMESPACE = "modjs_broken";
    private static final String MISSING = "modjs:selftest_missing";
    private static int failures;

    private BrokenDataSelfTest() {
    }

    public static void register() {
        DataBuilder.addServerContributor(data -> {
            // Does not parse: an unknown processor, a damage type without its fields, a trim material with a missing item.
            put(data, "worldgen/processor_list/bad", "{\"processors\":[{\"processor_type\":\"" + MISSING + "\"}]}");
            put(data, "damage_type/bad", "{\"message_id\":\"bad\"}");
            put(data, "trim_material/bad", "{\"asset_name\":\"bad\",\"ingredient\":\"" + MISSING + "\",\"item_model_index\":0.5,"
                + "\"description\":{\"text\":\"bad\"}}");
            // Refers to a skipped file, and to an id that does not exist.
            put(data, "worldgen/template_pool/uses_bad", "{\"fallback\":\"minecraft:empty\",\"elements\":[{\"weight\":1,\"element\":"
                + "{\"element_type\":\"minecraft:single_pool_element\",\"location\":\"minecraft:empty\",\"processors\":\"" + NAMESPACE
                + ":bad\",\"projection\":\"rigid\"}}]}");
            put(data, "worldgen/placed_feature/dangling", "{\"feature\":\"" + MISSING + "\",\"placement\":[]}");
            put(data, "worldgen/processor_list/good", "{\"processors\":[]}");
            if (PlatformBinding.atLeast(1, 21)) {
                put(data, "enchantment/bad", "{\"description\":\"bad\",\"supported_items\":\"" + MISSING + "\",\"weight\":1,"
                    + "\"max_level\":1,\"min_cost\":{\"base\":1,\"per_level_above_first\":1},\"max_cost\":{\"base\":1,"
                    + "\"per_level_above_first\":1},\"anvil_cost\":1,\"slots\":[\"mainhand\"]}");
            }
            if (PlatformBinding.atLeast(26, 3)) {
                // From 26.3 these load with the registries too.
                put(data, "advancement/bad", advancement(null, MISSING, null));
                put(data, "advancement/child", advancement(NAMESPACE + ":bad", "minecraft:stone", null));
                put(data, "advancement/reward", advancement(null, "minecraft:stone", NAMESPACE + ":nowhere"));
                put(data, "loot_table/bad", "{\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:item\",\"name\":\""
                    + MISSING + "\"}]}]}");
                put(data, DataFolders.advancement() + "/good", advancement(null, "minecraft:stone", null));
            }
        });
    }

    private static void put(GeneratedData data, String path, String json) {
        data.putJson(NAMESPACE, path, JsonParser.parseString(json));
    }

    private static String advancement(String parent, String icon, String loot) {
        return "{" + (parent == null ? "" : "\"parent\":\"" + parent + "\",")
            + "\"display\":{\"icon\":{\"id\":\"" + icon + "\"},\"title\":\"t\",\"description\":\"d\""
            + (parent == null ? ",\"background\":\"minecraft:gui/advancements/backgrounds/stone\"" : "") + "},"
            + (loot == null ? "" : "\"rewards\":{\"loot\":[\"" + loot + "\"]},")
            + "\"criteria\":{\"a\":{\"trigger\":\"minecraft:impossible\"}}}";
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("SELFTEST {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static boolean skipped(String path) {
        return !GeneratedData.SERVER.has(NAMESPACE, path + ".json")
            && ScriptManager.of(ScriptType.SERVER).errors().stream().anyMatch(error -> error.startsWith("Skipped "));
    }

    public static int run() {
        failures = 0;
        check("broken data: a good file stays", GeneratedData.SERVER.has(NAMESPACE, "worldgen/processor_list/good.json"));
        check("broken data: a file that does not parse is left out", skipped("worldgen/processor_list/bad")
            && skipped("damage_type/bad") && skipped("trim_material/bad"));
        check("broken data: a file that uses a skipped one is left out", skipped("worldgen/template_pool/uses_bad"));
        check("broken data: a file that names a missing id is left out", skipped("worldgen/placed_feature/dangling"));
        if (PlatformBinding.atLeast(1, 21)) {
            check("broken data: an enchantment with a missing item is left out", skipped("enchantment/bad"));
        }
        if (PlatformBinding.atLeast(26, 3)) {
            check("broken data: broken advancements and loot tables are left out", skipped("advancement/bad")
                && skipped("advancement/child") && skipped("advancement/reward") && skipped("loot_table/bad")
                && GeneratedData.SERVER.has(NAMESPACE, "advancement/good.json"));
        }
        failures += GuardSelfTest.run();
        return failures;
    }
}
