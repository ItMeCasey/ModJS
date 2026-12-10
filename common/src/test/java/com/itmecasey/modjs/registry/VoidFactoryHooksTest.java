package com.itmecasey.modjs.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.block.ScriptBlockEntityJS;
import com.itmecasey.modjs.block.ScriptBlockLogic;
import com.itmecasey.modjs.data.DataBuilder;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import com.itmecasey.modjs.worldcraft.LevelJS;
import com.itmecasey.modjs.worldcraft.LevelJSTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hooks added for scripted-game packs: script packs from other mods, tick staggering, block look and shape, fill. */
class VoidFactoryHooksTest {
    @TempDir
    Path root;
    @TempDir
    Path pack;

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

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private void loadStartup(String source) throws IOException {
        write(root.resolve(ScriptType.STARTUP.directory).resolve("blocks.js"), source);
        ScriptManager.of(ScriptType.STARTUP).reload();
        RegistryManager.collect();
        assertEquals(0, ScriptManager.of(ScriptType.STARTUP).errors().size(), ScriptManager.of(ScriptType.STARTUP).errors().toString());
    }

    // -- script packs ------------------------------------------------------------------------------------------------

    @Test
    void aPackRunsBeforeTheGameFolderAndRequireFindsItsFiles() throws IOException {
        ScriptManager.addRoot(pack);
        write(pack.resolve("server_scripts/lib/data.js"), "module.exports = { who: 'pack' };");
        write(pack.resolve("server_scripts/a_pack.js"), "global.log = 'P:' + require('lib/data').who;");
        write(root.resolve("server_scripts/b_game.js"), "global.log += ' G:' + require('./lib/data').who;");
        write(root.resolve("server_scripts/lib/data.js"), "module.exports = { who: 'game' };");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.eval("global.log = '';", "reset");
        manager.reload();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        assertEquals("P:game G:game", String.valueOf(manager.eval("global.log", "read")),
            "a bare require finds the game folder first, so players can override pack data");
        assertEquals(2, manager.loadedCount());
    }

    @Test
    void aPackIsUsedWhenTheGameFolderHasNoSuchFile() throws IOException {
        ScriptManager.addRoot(pack);
        write(pack.resolve("server_scripts/lib/only_pack.json"), "{\"n\": 7}");
        write(pack.resolve("server_scripts/main.js"), "global.log = 'n=' + require('lib/only_pack.json').n;");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.eval("global.log = '';", "reset");
        manager.reload();
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());
        assertEquals("n=7", String.valueOf(manager.eval("global.log", "read")));
    }

    @Test
    void packAssetsAreImportedAndTheGameFolderWins() throws IOException {
        ScriptManager.addRoot(pack);
        write(pack.resolve("assets/mypack/textures/block/a.txt"), "pack");
        write(pack.resolve("assets/mypack/textures/block/b.txt"), "pack");
        write(root.resolve("assets/mypack/textures/block/b.txt"), "game");
        GeneratedData assets = new GeneratedData();
        DataBuilder.buildClientAssets(assets);
        assertEquals("pack", new String(assets.get("mypack", "textures/block/a.txt"), StandardCharsets.UTF_8));
        assertEquals("game", new String(assets.get("mypack", "textures/block/b.txt"), StandardCharsets.UTF_8));
    }

    // -- tick staggering ---------------------------------------------------------------------------------------------

    private static ScriptBlockEntityJS entityAt(int x, int y, int z) {
        return (ScriptBlockEntityJS) Proxy.newProxyInstance(ScriptBlockEntityJS.class.getClassLoader(), new Class<?>[] {ScriptBlockEntityJS.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getX" -> x;
                case "getY" -> y;
                case "getZ" -> z;
                case "getBlockId" -> "modjs:belt";
                case "toString" -> "entity";
                case "hashCode" -> 1;
                case "equals" -> proxy == args[0];
                default -> method.getReturnType() == boolean.class ? Boolean.FALSE : method.getReturnType() == int.class ? Integer.valueOf(0) : null;
            });
    }

    private int ticksOver(String name, ScriptBlockEntityJS be, int from, int to) {
        BlockBuilderJS def = ScriptBlockLogic.definition(name);
        assertNotNull(def);
        ScriptManager.of(ScriptType.STARTUP).eval("global.count = 0;", "reset");
        for (int t = from; t < to; t++) {
            ScriptBlockLogic.tick(def, be, t);
        }
        return ((Number) ScriptManager.of(ScriptType.STARTUP).eval("global.count", "read")).intValue();
    }

    @Test
    void staggeredBlocksRunOncePerIntervalButOnDifferentTicks() throws IOException {
        loadStartup("StartupEvents.registry('block', e => {"
            + "e.create('belt').entity().stagger(true).onTick(4, be => { global.count++; });"
            + "e.create('plain').entity().onTick(4, be => { global.count++; });"
            + "});");
        ScriptBlockEntityJS a = entityAt(0, 0, 0);
        ScriptBlockEntityJS b = entityAt(1, 0, 0);
        assertEquals(2, ticksOver("modjs:belt", a, 0, 8), "once per 4 ticks");
        assertEquals(2, ticksOver("modjs:belt", b, 0, 8));
        int firstA = -1;
        int firstB = -1;
        for (int t = 0; t < 4 && (firstA < 0 || firstB < 0); t++) {
            if (firstA < 0 && ticksOver("modjs:belt", a, t, t + 1) == 1) {
                firstA = t;
            }
            if (firstB < 0 && ticksOver("modjs:belt", b, t, t + 1) == 1) {
                firstB = t;
            }
        }
        assertTrue(firstA != firstB, "neighbors start on different ticks");
        assertEquals(0, ticksOver("modjs:plain", a, 1, 4), "unstaggered blocks still run on multiples of the interval");
        assertEquals(1, ticksOver("modjs:plain", a, 4, 5));
    }

    // -- block look and shape ----------------------------------------------------------------------------------------

    @Test
    void shapeAndRenderTypeAreStoredAndRenderTypeIsWrittenToTheModel() throws IOException {
        loadStartup("StartupEvents.registry('block', e => {"
            + "e.create('ghost').noOcclusion().noCollision().renderType('translucent').shape([[0,0,0,16,8,16],[4,8,4,12,16,12]]);"
            + "e.create('slim').shape([2,0,2,14,16,14]);"
            + "});");
        BlockBuilderJS ghost = ScriptBlockLogic.definition("modjs:ghost");
        assertTrue(ghost.isNoOcclusion());
        assertTrue(ghost.isNoCollision());
        assertEquals(2, ghost.shapeBoxes().size());
        assertEquals(1, ScriptBlockLogic.definition("modjs:slim").shapeBoxes().size());
        GeneratedData assets = new GeneratedData();
        DataBuilder.buildClientAssets(assets);
        JsonObject model = JsonParser.parseString(new String(assets.get("modjs", "models/block/ghost.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("minecraft:translucent", model.get("render_type").getAsString());
    }

    @Test
    void badShapesAndRenderTypesAreRejected() {
        BlockBuilderJS builder = new BlockBuilderJS("x");
        assertThrows(IllegalArgumentException.class, () -> builder.shape("no"));
        assertThrows(IllegalArgumentException.class, () -> builder.shape(java.util.List.of()));
        assertThrows(IllegalArgumentException.class, () -> builder.shape(java.util.List.of(1, 2, 3)));
        assertThrows(IllegalArgumentException.class, () -> builder.renderType("shiny"));
        assertFalse(builder.hasShape());
    }

    // -- fill --------------------------------------------------------------------------------------------------------

    @Test
    void fillChangesEveryBlockOfTheBoxInAnyCornerOrder() {
        LevelJSTest.Fake fake = new LevelJSTest.Fake();
        LevelJS level = new LevelJS(fake);
        assertEquals(27, level.fill(3, 3, 3, 1, 1, 1, "modjs:tile"));
        assertEquals("modjs:tile", fake.blocks.get("2,2,2"));
        assertEquals("modjs:tile", fake.blocks.get("1,1,1"));
        assertEquals("modjs:tile", fake.blocks.get("3,3,3"));
        assertFalse(fake.blocks.containsKey("4,3,3"));
    }

    @Test
    void fillRefusesABoxLargerThanTheLimit() {
        LevelJS level = new LevelJS(new LevelJSTest.Fake());
        assertThrows(org.mozilla.javascript.EvaluatorException.class, () -> level.fill(0, 0, 0, 1000, 1000, 1000, "modjs:tile"));
    }

    @Test
    void forceLoadIsFalseWhenTheBuildCannotDoIt() {
        assertFalse(new LevelJS(new LevelJSTest.Fake()).forceLoad(0, 0, true));
    }

    // -- slot rules ----------------------------------------------------------------------------------------------------

    @Test
    void slotRulesMarkOutputsAndAcceptedItems() throws IOException {
        loadStartup("StartupEvents.registry('block', e => {"
            + "e.create('machine').inventory({ slots: [{ x: 10, y: 10, accepts: ['mod:ore'] }, { x: 30, y: 10 }, { x: 50, y: 10, output: true }] });"
            + "});");
        BlockBuilderJS def = ScriptBlockLogic.definition("modjs:machine");
        assertTrue(def.slotAccepts(0, "mod:ore"));
        assertFalse(def.slotAccepts(0, "mod:other"));
        assertTrue(def.slotAccepts(1, "anything:at_all"));
        assertFalse(def.slotAccepts(2, "mod:ore"), "an output slot takes nothing from players or insert");
        assertTrue(def.isSlotOutput(2));
        assertFalse(def.isSlotOutput(1));
        assertFalse(def.slotAccepts(9, "mod:ore"));
    }
}
