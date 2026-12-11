package com.itmecasey.modjs.worldcraft;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.itmecasey.modjs.data.FolderImporter;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.format.DataFolders;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StructureOptionsTest {
    private static String error(Map<String, Object> raw) {
        return assertThrows(IllegalArgumentException.class, () -> StructureOptions.parse(raw)).getMessage();
    }

    @Test
    void defaultsAreWhatTheDocsSay() {
        StructureOptions options = StructureOptions.parse(new HashMap<>());
        assertEquals(0, options.rotation);
        assertEquals(StructureOptions.Mirror.NONE, options.mirror);
        assertEquals(1.0, options.integrity);
        assertNull(options.seed);
        assertFalse(options.ignoreEntities);
        assertTrue(options.replaceAir);
        assertEquals(options.rotation, StructureOptions.parse(null).rotation);
    }

    @Test
    void validValuesAreRead() {
        Map<String, Object> raw = new HashMap<>();
        raw.put("rotation", 270.0);
        raw.put("mirror", "front_back");
        raw.put("integrity", 0);
        raw.put("seed", 12345678901.0);
        raw.put("ignoreEntities", true);
        raw.put("replaceAir", false);
        StructureOptions options = StructureOptions.parse(raw);
        assertEquals(270, options.rotation);
        assertTrue(options.swapsAxes());
        assertEquals(StructureOptions.Mirror.FRONT_BACK, options.mirror);
        assertEquals(0.0, options.integrity);
        assertEquals(12345678901L, options.seed);
        assertTrue(options.ignoreEntities);
        assertFalse(options.replaceAir);
        assertFalse(StructureOptions.parse(Map.of("rotation", 180)).swapsAxes());
    }

    @Test
    void invalidValuesGetClearMessages() {
        assertEquals("placeStructure rotation must be 0, 90, 180 or 270 (degrees clockwise), not 45", error(Map.of("rotation", 45)));
        assertEquals("placeStructure rotation must be 0, 90, 180 or 270 (degrees clockwise), not 90.5", error(Map.of("rotation", 90.5)));
        assertEquals("placeStructure rotation must be 0, 90, 180 or 270 (degrees clockwise), not left", error(Map.of("rotation", "left")));
        assertEquals("placeStructure mirror must be 'none', 'left_right' or 'front_back', not 'sideways'", error(Map.of("mirror", "sideways")));
        assertEquals("placeStructure integrity must be a number from 0 to 1 (the chance each block is kept), not 1.5", error(Map.of("integrity", 1.5)));
        assertEquals("placeStructure integrity must be a number from 0 to 1 (the chance each block is kept), not -0.1", error(Map.of("integrity", -0.1)));
        assertEquals("placeStructure seed must be a number, not abc", error(Map.of("seed", "abc")));
        assertEquals("placeStructure ignoreEntities must be true or false, not yes", error(Map.of("ignoreEntities", "yes")));
        assertTrue(error(Map.of("rotate", 90)).startsWith("placeStructure has no option 'rotate'; the options are rotation, mirror"));
    }

    @Test
    void idsGetTheirNamespaceAndBadOnesAreRefused() {
        assertEquals("modjs:ruins", StructureOptions.normalizeId("modjs:ruins"));
        assertEquals("minecraft:igloo/top", StructureOptions.normalizeId("igloo/top"));
        assertEquals("my_mod:a/b-c.d", StructureOptions.normalizeId("my_mod:a/b-c.d"));
        for (String bad : new String[] {"", "  ", "Modjs:Ruins", "modjs:", "modjs:a b", "modjs:/ruins", "modjs:../x", "modjs:a//b", "a:b:c"}) {
            String message = assertThrows(IllegalArgumentException.class, () -> StructureOptions.normalizeId(bad)).getMessage();
            assertTrue(message.contains("structure id"), message);
        }
        assertThrows(IllegalArgumentException.class, () -> StructureOptions.normalizeId(null));
    }

    @Test
    void structureFolderFollowsTheBuild() {
        assertEquals("structure", StructureOptions.folder(false));
        assertEquals("structures", StructureOptions.folder(true));
        assertEquals("structures/ruins.nbt", StructureOptions.structureFolderPath("structure/ruins.nbt", true));
        assertEquals("structure/a/ruins.nbt", StructureOptions.structureFolderPath("structures/a/ruins.nbt", false));
        assertEquals("structure/ruins.nbt", StructureOptions.structureFolderPath("structure/ruins.nbt", false));
        assertEquals("worldgen/structure/x.json", StructureOptions.structureFolderPath("worldgen/structure/x.json", true));
        assertEquals("recipe/x.json", StructureOptions.structureFolderPath("recipe/x.json", true));
    }

    @Test
    void binaryStructureFilesImportUnchangedAndLandInTheBuildsFolder(@TempDir Path root) throws IOException {
        byte[] nbt = {0x1f, (byte) 0x8b, 8, 0, 0, 0, (byte) 0xff, (byte) 0xfe, 0, 10};
        Path folder = Files.createDirectories(root.resolve("modjs/structure/inner"));
        Files.write(folder.resolve("ruins.nbt"), nbt);
        boolean before = DataFolders.isPlural();
        try {
            DataFolders.usePlural(true);
            GeneratedData data = new GeneratedData();
            assertEquals(1, FolderImporter.importInto(root, data, true));
            assertArrayEquals(nbt, data.get("modjs", "structures/inner/ruins.nbt"));
            assertFalse(data.has("modjs", "structure/inner/ruins.nbt"));
            DataFolders.usePlural(false);
            GeneratedData modern = new GeneratedData();
            FolderImporter.importInto(root, modern, true);
            assertArrayEquals(nbt, modern.get("modjs", "structure/inner/ruins.nbt"));
            GeneratedData assets = new GeneratedData();
            DataFolders.usePlural(true);
            FolderImporter.importInto(root, assets);
            assertArrayEquals(nbt, assets.get("modjs", "structure/inner/ruins.nbt")); // asset roots are never renamed
        } finally {
            DataFolders.usePlural(before);
        }
    }
}
