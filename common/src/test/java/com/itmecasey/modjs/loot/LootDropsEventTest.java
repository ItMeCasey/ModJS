package com.itmecasey.modjs.loot;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootDropsEventTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        EventGroups.clear(ScriptType.SERVER);
    }

    private LootDropsEventJS run(String script, String table, String block, List<LootDropsEventJS.Drop> drops) throws IOException {
        Path file = root.resolve(ScriptType.SERVER.directory).resolve("loot.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, script);
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        return LootDropsEventJS.run(table, block, "", "minecraft:iron_pickaxe", drops);
    }

    private static List<LootDropsEventJS.Drop> drops() {
        return List.of(new LootDropsEventJS.Drop("minecraft:cobblestone", 2, "stack-a"), new LootDropsEventJS.Drop("minecraft:coal", 1, "stack-b"));
    }

    @Test
    void noHandlerMeansNothingIsWanted() {
        assertFalse(LootDropsEventJS.wanted());
    }

    @Test
    void scriptsAddRemoveReplaceAndMultiply() throws IOException {
        LootDropsEventJS event = run("""
            ServerEvents.lootDrops(e => {
              if (e.tableMatches('minecraft:blocks/*') && e.block === 'minecraft:stone') {
                e.add('minecraft:flint', 3);
                e.replace('minecraft:coal', 'minecraft:diamond');
                e.multiply('minecraft:cobblestone', 2);
              }
            });""", "minecraft:blocks/stone", "minecraft:stone", drops());
        assertTrue(LootDropsEventJS.wanted());
        assertTrue(event.changed());
        assertEquals(3, event.drops().size());
        assertEquals("minecraft:cobblestone", event.drops().get(0).getId());
        assertEquals(4, event.drops().get(0).getCount());
        assertEquals("stack-a", event.drops().get(0).stack(), "an unchanged item keeps its stack");
        assertEquals("minecraft:diamond", event.drops().get(1).getId());
        assertEquals(null, event.drops().get(1).stack(), "a replaced item gets a new stack");
        assertEquals("minecraft:flint", event.drops().get(2).getId());
        assertEquals(3, event.drops().get(2).getCount());
    }

    @Test
    void aHandlerThatChangesNothingLeavesTheEventUnchanged() throws IOException {
        LootDropsEventJS event = run("ServerEvents.lootDrops(e => { if (e.has('minecraft:gold_ingot')) e.clear(); });",
            "minecraft:blocks/stone", "minecraft:stone", drops());
        assertFalse(event.changed());
        assertEquals(2, event.drops().size());
    }

    @Test
    void removeAndClearAndCounts() throws IOException {
        LootDropsEventJS event = run("""
            ServerEvents.lootDrops(e => {
              if (e.count('minecraft:*') !== 3) throw new Error('count ' + e.count('minecraft:*'));
              if (e.getDrops().length !== 2) throw new Error('drops');
              if (e.tool !== 'minecraft:iron_pickaxe') throw new Error('tool');
              e.remove('minecraft:co*');
            });""", "minecraft:blocks/coal_ore", "minecraft:coal_ore", drops());
        assertTrue(event.changed());
        assertEquals(0, event.drops().size());
    }

    @Test
    void wildcardMatching() {
        assertTrue(LootDropsEventJS.matches("minecraft:blocks/*", "minecraft:blocks/stone"));
        assertTrue(LootDropsEventJS.matches("*_ore", "minecraft:iron_ore"));
        assertTrue(LootDropsEventJS.matches("*", "anything"));
        assertFalse(LootDropsEventJS.matches("minecraft:blocks/*", "minecraft:chests/x"));
        assertFalse(LootDropsEventJS.matches("a.b", "aXb"));
        assertTrue(LootDropsEventJS.matches("a.b", "a.b"));
    }
}
