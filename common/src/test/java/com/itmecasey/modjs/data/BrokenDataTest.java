package com.itmecasey.modjs.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.itmecasey.modjs.pack.GeneratedData;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Test;

class BrokenDataTest {
    private static final List<String> LOADING = List.of("minecraft:advancement", "minecraft:loot_table", "minecraft:enchantment");

    private static void put(GeneratedData data, String path, String json) {
        data.putJson("pack", path, JsonParser.parseString(json));
    }

    private static Exception parseError(String from) {
        return new IllegalStateException("Failed to parse pack:root from pack " + from,
            new IllegalStateException("Unknown registry key: missing:item"));
    }

    @Test
    void aBrokenFileGoesWithItsChildrenAndNamesTheMissingItem() {
        GeneratedData data = new GeneratedData();
        put(data, "advancement/root", "{}");
        put(data, "advancement/child", "{\"parent\":\"pack:root\"}");
        put(data, "advancement/grandchild", "{\"parent\":\"pack:child\"}");
        put(data, "advancement/other", "{\"parent\":\"minecraft:story/root\"}");
        List<String> messages = BrokenData.drop(data,
            Map.of("ResourceKey[minecraft:advancement / pack:root]", parseError("modjs_data")), LOADING);
        assertEquals(3, messages.size());
        assertEquals("Skipped advancement pack:root: Unknown registry key: missing:item", messages.get(0));
        assertEquals(List.of("pack/advancement/other.json"), data.keys());
    }

    @Test
    void anotherPacksErrorsAreLeftAlone() {
        GeneratedData data = new GeneratedData();
        put(data, "advancement/root", "{}");
        assertTrue(BrokenData.drop(data,
            Map.of("ResourceKey[minecraft:advancement / pack:root]", parseError("file/other.zip")), LOADING).isEmpty());
        assertTrue(data.has("pack", "advancement/root.json"));
    }

    @Test
    void aFileReferringToAMissingIdOrTagGoes() {
        GeneratedData data = new GeneratedData();
        put(data, "advancement/reward", "{\"rewards\":{\"loot\":[\"pack:gone\"]}}");
        put(data, "enchantment/tagged", "{\"exclusive_set\":\"#pack:no_tag\"}");
        put(data, "advancement/fine", "{}");
        // A recipe is not part of this load, so the same id there means something else.
        put(data, "recipe/other", "{\"result\":\"pack:gone\"}");
        List<String> messages = BrokenData.drop(data, Map.of(
            "ResourceKey[minecraft:root / minecraft:loot_table]", new IllegalStateException(
                "Unbound values in registry ResourceKey[minecraft:root / minecraft:loot_table]: [pack:gone]"),
            "ResourceKey[minecraft:root / minecraft:enchantment]", new IllegalStateException(
                "Unbound tags in registry ResourceKey[minecraft:root / minecraft:enchantment]: [pack:no_tag]")),
            LOADING);
        assertEquals(2, messages.size());
        assertFalse(data.has("pack", "advancement/reward.json"));
        assertFalse(data.has("pack", "enchantment/tagged.json"));
        assertTrue(data.has("pack", "advancement/fine.json"));
        assertTrue(data.has("pack", "recipe/other.json"));
    }

    @Test
    void theLoadIsTriedAgainUntilItWorks() {
        GeneratedData.SERVER.clear();
        put(GeneratedData.SERVER, "advancement/bad", "{}");
        List<String> loading = List.of("ResourceKey[minecraft:root / minecraft:advancement]");
        String result = BrokenDataRetry.now(loading, () -> {
            assertTrue(BrokenDataRetry.inside());
            if (GeneratedData.SERVER.has("pack", "advancement/bad.json")) {
                BrokenDataRetry.record(Map.of("ResourceKey[minecraft:advancement / pack:bad]", parseError("modjs_data")), null);
                throw new IllegalStateException("Failed to load registries due to above errors");
            }
            return "loaded";
        });
        assertEquals("loaded", result);
        assertFalse(BrokenDataRetry.inside());
    }

    @Test
    void aFailureThatIsNotOursIsPassedOn() {
        GeneratedData.SERVER.clear();
        IllegalStateException report = new IllegalStateException("Failed to load registries due to errors");
        BrokenDataRetry.record(Map.of("ResourceKey[minecraft:advancement / pack:x]", parseError("file/other.zip")), report);
        CompletableFuture<Object> future = BrokenDataRetry.later(List.of(), () -> CompletableFuture.failedFuture(report));
        CompletionException thrown = assertThrows(CompletionException.class, future::join);
        assertEquals(report, thrown.getCause());
    }
}
