package com.itmecasey.modjs.worldcraft;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import com.itmecasey.modjs.event.SneakTracker;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mozilla.javascript.NativeArray;
import org.mozilla.javascript.NativeObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LevelJSTest {
    /** A level made of a map of block ids with a loaded area from 0 to 50 on every axis. */
    public static class Fake implements WorldHandles.LevelHandle {
        public final Map<String, String> blocks = new HashMap<>();
        final List<String> destroyed = new ArrayList<>();
        final List<String> grown = new ArrayList<>();
        final List<String> propertyCalls = new ArrayList<>();

        @Override
        public boolean setBlockProperty(int x, int y, int z, String name, String value) {
            if (!name.equals("age")) {
                throw new IllegalArgumentException("Block has no property '" + name + "'");
            }
            propertyCalls.add(key(x, y, z) + " " + name + "=" + value);
            return true;
        }

        private static String key(int x, int y, int z) {
            return x + "," + y + "," + z;
        }

        private boolean loaded(int x, int y, int z) {
            return x >= 0 && x <= 50 && y >= 0 && y <= 50 && z >= 0 && z <= 50;
        }

        @Override
        public boolean blockMatches(int x, int y, int z, String matcher) {
            String id = blockId(x, y, z);
            if (id == null) {
                return false;
            }
            if (matcher.startsWith("#minecraft:logs")) {
                return id.endsWith("_log");
            }
            return id.equals(matcher);
        }

        @Override
        public String blockId(int x, int y, int z) {
            return loaded(x, y, z) ? blocks.getOrDefault(key(x, y, z), "minecraft:air") : null;
        }

        @Override
        public boolean setBlock(int x, int y, int z, String spec) {
            blocks.put(key(x, y, z), spec);
            return true;
        }

        @Override
        public void removeBlock(int x, int y, int z) {
            blocks.remove(key(x, y, z));
        }

        @Override
        public boolean destroyBlock(int x, int y, int z, boolean drop) {
            String id = blockId(x, y, z);
            if (id == null || id.equals("minecraft:air")) {
                return false;
            }
            destroyed.add(key(x, y, z) + (drop ? " drops" : " nodrops"));
            blocks.remove(key(x, y, z));
            return true;
        }

        @Override
        public boolean bonemeal(int x, int y, int z) {
            boolean crop = "minecraft:wheat".equals(blockId(x, y, z));
            if (crop) {
                grown.add(key(x, y, z));
            }
            return crop;
        }

        @Override
        public String dimension() {
            return "minecraft:overworld";
        }

        @Override
        public Map<String, String> describe(int x, int y, int z) {
            return "minecraft:wheat".equals(blockId(x, y, z)) ? Map.of("age", "3") : Map.of();
        }

        @Override
        public void spawnItem(double x, double y, double z, String itemId, int count) {
        }

        @Override
        public void runCommand(int x, int y, int z, String command) {
        }

        @Override
        public double random() {
            return 0;
        }
    }

    private static Object field(Object scriptObject, String name) {
        return ((NativeObject) scriptObject).get(name, (NativeObject) scriptObject);
    }

    @Test
    void readsABlockWithItsStateAndNullWhenUnloaded() {
        Fake fake = new Fake();
        fake.blocks.put("5,5,5", "minecraft:wheat");
        LevelJS level = new LevelJS(fake);
        NativeObject block = level.getBlock(5, 5, 5);
        assertEquals("minecraft:wheat", field(block, "id"));
        assertEquals("3", field(field(block, "properties"), "age"));
        assertEquals("minecraft:air", level.getBlockId(6, 5, 5));
        assertNull(level.getBlock(99, 5, 5));
        assertFalse(level.isLoaded(99, 5, 5));
        assertTrue(level.isLoaded(1, 1, 1));
        assertEquals("minecraft:overworld", level.getDimension());
    }

    @Test
    void findsBlocksInABoxAndAroundAPosition() {
        Fake fake = new Fake();
        fake.blocks.put("1,1,1", "minecraft:oak_log");
        fake.blocks.put("3,1,1", "minecraft:oak_log");
        fake.blocks.put("20,1,1", "minecraft:birch_log");
        LevelJS level = new LevelJS(fake);
        assertEquals(2, level.findBlocks(0, 0, 0, 5, 5, 5, "#minecraft:logs").getLength());
        assertEquals(1, level.findBlocksAround(1, 1, 1, 1, "minecraft:oak_log").getLength());
        assertEquals(3, level.findBlocksAround(5, 1, 1, 20, "#minecraft:logs").getLength());
        NativeArray one = level.findBlocks(1, 1, 1, 1, 1, 1, "minecraft:oak_log");
        assertEquals(1, ((Number) field(one.get(0), "x")).intValue());
        assertThrows(IllegalArgumentException.class, () -> level.findBlocks(0, 0, 0, 200, 200, 200, "minecraft:stone"));
    }

    @Test
    void floodFillFollowsFacesOrAlsoDiagonalsAndHonorsTheLimit() {
        Fake fake = new Fake();
        for (int y = 1; y <= 4; y++) {
            fake.blocks.put("10," + y + ",10", "minecraft:oak_log");
        }
        fake.blocks.put("11,5,11", "minecraft:oak_log"); // touches the trunk's top only at a corner
        fake.blocks.put("12,1,10", "minecraft:oak_log"); // two blocks away: never connected
        LevelJS level = new LevelJS(fake);
        assertEquals(4, level.connected(10, 1, 10, "minecraft:oak_log", false, 0).getLength());
        assertEquals(5, level.connected(10, 1, 10, "#minecraft:logs", true, 0).getLength());
        assertEquals(2, level.connected(10, 1, 10, "minecraft:oak_log", false, 2).getLength());
        assertEquals(0, level.connected(10, 10, 10, "minecraft:oak_log", false, 0).getLength());
        assertEquals(5, level.connectedSame(10, 4, 10, true, 0).getLength());
        NativeArray first = level.connected(10, 1, 10, "minecraft:oak_log", false, 0);
        assertEquals(1, ((Number) field(first.get(0), "y")).intValue());
    }

    @Test
    void destroyAndBonemealGoThroughTheGame() {
        Fake fake = new Fake();
        fake.blocks.put("2,2,2", "minecraft:wheat");
        fake.blocks.put("3,2,2", "minecraft:stone");
        LevelJS level = new LevelJS(fake);
        assertTrue(level.bonemeal(2, 2, 2));
        assertFalse(level.bonemeal(3, 2, 2));
        assertTrue(level.destroyBlock(3, 2, 2, true));
        assertFalse(level.destroyBlock(3, 2, 2, true));
        assertEquals(List.of("3,2,2 drops"), fake.destroyed);
        assertEquals(List.of("2,2,2"), fake.grown);
    }

    public static final class Marks extends EventJS {
        public final List<String> calls = new ArrayList<>();

        public void mark(String text) {
            calls.add(text);
        }
    }

    @TempDir
    Path root;

    @Test
    void blockEventsReachIdTagAndPlainHandlersOnceEach() throws IOException {
        ScriptManager.setRoot(root);
        EventGroups.clear(ScriptType.SERVER);
        Path file = root.resolve("server_scripts/tags.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, """
            BlockEvents.broken('minecraft:oak_log', e => e.mark('id'));
            BlockEvents.broken('#minecraft:logs', e => e.mark('tag'));
            BlockEvents.broken('#minecraft:leaves', e => e.mark('other tag'));
            BlockEvents.broken(e => e.mark('all'));
            """);
        ScriptManager.of(ScriptType.SERVER).reload();
        assertEquals(List.of(), ScriptManager.of(ScriptType.SERVER).errors());
        assertTrue(EventGroups.BLOCK.hasTagHandlers("broken"));
        assertFalse(EventGroups.BLOCK.hasTagHandlers("placed"));
        Marks event = new Marks();
        EventGroups.BLOCK.post("broken", List.of("minecraft:oak_log", "#minecraft:logs", "#minecraft:overworld_natural_logs"), event);
        assertEquals(Set.of("id", "tag", "all"), Set.copyOf(event.calls));
        assertEquals(3, event.calls.size());
        EventGroups.clear(ScriptType.SERVER);
    }

    @Test
    void setBlockPropertyPassesTheValueAsTextAndKeepsErrorsClear() {
        Fake fake = new Fake();
        LevelJS world = new LevelJS(fake);
        assertTrue(world.setBlockProperty(1, 2, 3, "age", 2.0));
        assertTrue(world.setBlockProperty(1, 2, 3, "age", "3"));
        assertEquals(List.of("1,2,3 age=2", "1,2,3 age=3"), fake.propertyCalls);
        assertEquals("Block has no property 'mode'", assertThrows(IllegalArgumentException.class, () -> world.setBlockProperty(1, 2, 3, "mode", "x")).getMessage());
        // the client's world is read-only
        LevelJS readOnly = new LevelJS(fake, ScriptType.CLIENT, true);
        assertThrows(RuntimeException.class, () -> readOnly.setBlockProperty(1, 2, 3, "age", 1));
    }

    /** A level with one structure, 4 wide, 2 tall and 6 deep, that records what was placed. */
    private static final class StructureFake extends Fake {
        final List<String> placed = new ArrayList<>();

        @Override
        public int[] structureSize(String id) {
            if (!id.equals("modjs:ruins")) {
                throw new IllegalArgumentException("Unknown structure '" + id + "'");
            }
            return new int[] {4, 2, 6};
        }

        @Override
        public boolean placeStructure(String id, int x, int y, int z, StructureOptions options) {
            placed.add(id + "@" + x + "," + y + "," + z + " rot=" + options.rotation + " mirror=" + options.mirror + " integrity=" + options.integrity
                + " seed=" + options.seed + " entities=" + !options.ignoreEntities + " air=" + options.replaceAir);
            return true;
        }
    }

    @Test
    void placeStructureValidatesAndPassesTheOptions() {
        StructureFake fake = new StructureFake();
        LevelJS world = new LevelJS(fake);
        assertTrue(world.placeStructure("modjs:ruins", 1, 2, 3, null));
        assertTrue(world.placeStructure("modjs:ruins", 4, 5, 6, new HashMap<String, Object>(Map.of("rotation", 90, "mirror", "left_right", "integrity", 0.5, "seed", 7.0,
            "ignoreEntities", true, "replaceAir", false))));
        assertEquals(List.of("modjs:ruins@1,2,3 rot=0 mirror=NONE integrity=1.0 seed=null entities=true air=true",
            "modjs:ruins@4,5,6 rot=90 mirror=LEFT_RIGHT integrity=0.5 seed=7 entities=false air=false"), fake.placed);
        NativeObject size = world.structureSize("modjs:ruins");
        assertEquals(4, ((Number) size.get("x", size)).intValue());
        assertEquals(6, ((Number) size.get("z", size)).intValue());
        assertEquals("Unknown structure 'modjs:nope'", assertThrows(IllegalArgumentException.class, () -> world.placeStructure("modjs:nope", 1, 2, 3, null)).getMessage());
        assertEquals("Unknown structure 'modjs:nope'", assertThrows(IllegalArgumentException.class, () -> world.structureSize("modjs:nope")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> world.placeStructure("Bad Id", 1, 2, 3, null));
        assertThrows(IllegalArgumentException.class, () -> world.placeStructure("modjs:ruins", 1, 2, 3, "rot"));
        assertEquals(2, fake.placed.size());
        // the read-only client world cannot place
        assertThrows(RuntimeException.class, () -> new LevelJS(fake, ScriptType.CLIENT, true).placeStructure("modjs:ruins", 1, 2, 3, null));
        // a build without the feature says so
        assertThrows(UnsupportedOperationException.class, () -> new LevelJS(new Fake()).placeStructure("modjs:ruins", 1, 2, 3, null));
    }

    @Test
    void placeStructureNeedsEveryChunkOfTheRotatedFootprintLoaded() {
        StructureFake fake = new StructureFake(); // loaded: 0 to 50, which is chunks 0 to 3 (block 48 to 63)
        LevelJS world = new LevelJS(fake);
        assertTrue(world.placeStructure("modjs:ruins", 46, 0, 46, null)); // x 46..49, z 46..51: chunk 2 and 3
        String message = assertThrows(IllegalArgumentException.class, () -> world.placeStructure("modjs:ruins", 62, 0, 10, null)).getMessage(); // x 62..65 reaches chunk 4
        assertTrue(message.contains("chunk 4 0") && message.contains("not loaded") && message.contains("forceLoad(4, 0, true)"), message);
        // 4 x 6 at z 60: unrotated it covers z 60..65 (chunk 4); turned 90 degrees it covers z 60..63 (chunk 3 only)
        String unrotated = assertThrows(IllegalArgumentException.class, () -> world.placeStructure("modjs:ruins", 0, 0, 60, null)).getMessage();
        assertTrue(unrotated.contains("chunk 0 4"), unrotated);
        assertTrue(world.placeStructure("modjs:ruins", 0, 0, 60, new HashMap<String, Object>(Map.of("rotation", 90))));
        assertEquals(2, fake.placed.size());
    }

    @Test
    void sneakStartsAndStopsOncePerChange() {
        UUID player = UUID.randomUUID();
        SneakTracker.clear();
        assertEquals(0, SneakTracker.update(player, false));
        assertEquals(1, SneakTracker.update(player, true));
        assertEquals(0, SneakTracker.update(player, true));
        assertEquals(-1, SneakTracker.update(player, false));
        assertEquals(0, SneakTracker.update(player, false));
    }
}
