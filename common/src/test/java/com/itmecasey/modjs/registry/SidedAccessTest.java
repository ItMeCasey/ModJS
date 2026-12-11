package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.block.ScriptBlockLogic;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The {@code sides} and {@code noExtract} options of {@code inventory}: parsing, face names, rules and errors. */
class SidedAccessTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        ScriptManager.clearRoots();
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
    }

    @AfterEach
    void tearDown() {
        ScriptManager.clearRoots();
    }

    private List<String> load(String inventoryOptions) throws IOException {
        Path file = root.resolve(ScriptType.STARTUP.directory).resolve("blocks.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "StartupEvents.registry('block', e => { e.create('machine').inventory(" + inventoryOptions + "); });", StandardCharsets.UTF_8);
        ScriptManager.of(ScriptType.STARTUP).reload();
        RegistryManager.collect();
        return ScriptManager.of(ScriptType.STARTUP).errors();
    }

    private static final String SLOTS = "slots: [{ x: 44, y: 35, accepts: ['minecraft:cobblestone'] }, { x: 116, y: 35, output: true }, { x: 80, y: 35, noExtract: true }]";

    @Test
    void withoutSidesEveryFaceExposesEverySlot() throws IOException {
        assertEquals(0, load("{ " + SLOTS + " }").size());
        BlockBuilderJS def = ScriptBlockLogic.definition("modjs:machine");
        assertFalse(def.hasSides());
        for (String face : List.of("down", "up", "north", "south", "east", "west")) {
            assertArrayEquals(new int[] {0, 1, 2}, def.slotsForFace(face));
        }
    }

    @Test
    void sidesMapFacesToSlotsAndAcceptBothFaceNames() throws IOException {
        assertEquals(0, load("{ " + SLOTS + ", sides: { top: [0], bottom: [1], north: [0, 1], south: [], east: [0], west: [2] } }").size());
        BlockBuilderJS def = ScriptBlockLogic.definition("modjs:machine");
        assertTrue(def.hasSides());
        assertArrayEquals(new int[] {0}, def.slotsForFace("up"));
        assertArrayEquals(new int[] {1}, def.slotsForFace("down"));
        assertArrayEquals(new int[] {0, 1}, def.slotsForFace("north"));
        assertArrayEquals(new int[0], def.slotsForFace("south"));
        assertArrayEquals(new int[] {0}, def.slotsForFace("east"));
        assertArrayEquals(new int[] {2}, def.slotsForFace("west"));
        assertTrue(load("{ " + SLOTS + ", sides: { up: [0], down: [1] } }").isEmpty());
        def = ScriptBlockLogic.definition("modjs:machine");
        assertArrayEquals(new int[] {0}, def.slotsForFace("up"));
        assertArrayEquals(new int[] {1}, def.slotsForFace("down"));
    }

    @Test
    void aFaceThatIsNotListedExposesNothing() throws IOException {
        assertEquals(0, load("{ " + SLOTS + ", sides: { top: [0] } }").size());
        BlockBuilderJS def = ScriptBlockLogic.definition("modjs:machine");
        assertArrayEquals(new int[0], def.slotsForFace("west"));
        assertFalse(def.faceExposes("west", 0));
        assertTrue(def.faceExposes("up", 0));
    }

    @Test
    void insertionHonorsFacesAndSlotRules() throws IOException {
        assertEquals(0, load("{ " + SLOTS + ", sides: { top: [0, 1, 2], bottom: [1] } }").size());
        BlockBuilderJS def = ScriptBlockLogic.definition("modjs:machine");
        assertTrue(def.canInsertThroughFace("up", 0, "minecraft:cobblestone"));
        assertFalse(def.canInsertThroughFace("up", 0, "minecraft:dirt"), "accepts still applies");
        assertFalse(def.canInsertThroughFace("up", 1, "minecraft:cobblestone"), "nothing goes into an output slot");
        assertFalse(def.canInsertThroughFace("down", 0, "minecraft:cobblestone"), "slot 0 is not exposed on the bottom");
        assertTrue(def.canInsertThroughFace("up", 2, "minecraft:dirt"), "noExtract slots still take items");
    }

    @Test
    void noExtractBlocksAutomationOnly() throws IOException {
        assertEquals(0, load("{ " + SLOTS + ", sides: { top: [0, 1, 2] } }").size());
        BlockBuilderJS def = ScriptBlockLogic.definition("modjs:machine");
        assertTrue(def.isSlotNoExtract(2));
        assertFalse(def.isSlotNoExtract(0));
        assertFalse(def.canExtractThroughFace("up", 2));
        assertTrue(def.canExtractThroughFace("up", 1), "an output slot can be emptied");
        assertTrue(def.canExtractThroughFace("up", 0));
        assertFalse(def.canExtractThroughFace("north", 0), "not exposed on that face");
    }

    @Test
    void withoutSidesNoExtractStillApplies() throws IOException {
        assertEquals(0, load("{ " + SLOTS + " }").size());
        BlockBuilderJS def = ScriptBlockLogic.definition("modjs:machine");
        assertFalse(def.canExtractThroughFace("east", 2));
        assertTrue(def.canExtractThroughFace("east", 0));
    }

    private void assertError(String options, String... fragments) throws IOException {
        List<String> errors = load(options);
        assertFalse(errors.isEmpty(), "expected an error for " + options);
        String all = errors.toString();
        for (String fragment : fragments) {
            assertTrue(all.contains(fragment), "error should mention '" + fragment + "': " + all);
        }
    }

    @Test
    void anOutOfRangeSlotNamesTheOptionAndTheIndex() throws IOException {
        assertError("{ " + SLOTS + ", sides: { top: [0, 7] } }", "sides.top", "slot 7", "out of range");
        assertError("{ " + SLOTS + ", sides: { top: [-1] } }", "sides.top", "slot -1");
    }

    @Test
    void anUnknownFaceIsAnError() throws IOException {
        assertError("{ " + SLOTS + ", sides: { left: [0] } }", "unknown face 'left'");
    }

    @Test
    void aFaceListedTwiceIsAnError() throws IOException {
        assertError("{ " + SLOTS + ", sides: { top: [0], up: [1] } }", "up face twice");
        assertError("{ " + SLOTS + ", sides: { down: [0], bottom: [1] } }", "down face twice");
    }

    @Test
    void duplicateAndNonNumericSlotsAreErrors() throws IOException {
        assertError("{ " + SLOTS + ", sides: { top: [1, 1] } }", "sides.top", "slot 1 twice");
        assertError("{ " + SLOTS + ", sides: { top: ['a'] } }", "sides.top", "not a slot index");
        assertError("{ " + SLOTS + ", sides: { top: 0 } }", "sides.top", "list of slot indices");
        assertError("{ " + SLOTS + ", sides: [0] }", "'sides' must be an object");
    }
}
