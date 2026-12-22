package com.itmecasey.modjs.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModSettingsTest {
    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        ModSettings.reset();
    }

    @TempDir
    Path root;

    @TempDir
    Path gameConfig;

    private Path toml() {
        return gameConfig.resolve("modjs-common.toml");
    }

    private Path legacy() {
        return root.resolve("config").resolve("unify.json");
    }

    /** One of the files in src/test/resources/modjs-legacy, which are the files the released versions wrote or that users edited from them. */
    private byte[] fixture(String name) throws IOException {
        try (InputStream in = ModSettingsTest.class.getResourceAsStream("/modjs-legacy/" + name)) {
            return in.readAllBytes();
        }
    }

    private Path back(int number) {
        return legacy().resolveSibling(number == 1 ? "unify.json.back" : "unify.json.back" + number);
    }

    /** The old file is gone and the .back holds a header line and then the original bytes. */
    private void assertMigrated(byte[] original) throws IOException {
        assertFalse(Files.exists(legacy()), "the old file was moved");
        byte[] copy = Files.readAllBytes(back(1));
        String text = new String(copy, StandardCharsets.UTF_8);
        int end = text.indexOf('\n');
        String header = text.substring(0, end);
        assertTrue(header.startsWith("# Migrated by ModJS "), header);
        assertTrue(header.endsWith(" to config/modjs-common.toml; this file is no longer read. Kept as a backup."), header);
        assertArrayEquals(original, java.util.Arrays.copyOfRange(copy, end + 1, copy.length));
        assertTrue(hasNote("; the old file is kept as "));
    }

    private void assertLeftInPlace(byte[] original) throws IOException {
        assertArrayEquals(original, Files.readAllBytes(legacy()));
        assertFalse(Files.exists(back(1)), "no .back for a migration that did not check out");
    }

    private void putLegacy(String fixture) throws IOException {
        Files.createDirectories(legacy().getParent());
        Files.write(legacy(), fixture(fixture));
    }

    private void start() {
        ModSettings.configure(gameConfig, root);
        ModSettings.load();
    }

    private boolean hasNote(String part) {
        return ModSettings.notes().stream().anyMatch(n -> n.contains(part));
    }

    // -- a new install -----------------------------------------------------------------------------------------------------------------

    @Test
    void aNewInstallGetsATomlWithCommentsAndTheDefaults() throws IOException {
        start();
        assertTrue(Files.isRegularFile(toml()));
        String text = Files.readString(toml());
        assertTrue(text.contains("[unify]"));
        assertTrue(text.contains("\t#Swap non-canonical items in inventories for the canonical item."));
        assertTrue(text.contains("\tswapInventories = true"));
        assertTrue(text.contains("#Allowed values: canonical, tag"));
        assertFalse(ModSettings.bool("unify.registerMaterials"));
        assertEquals(List.of("modjs"), ModSettings.list("unify.prefer"));
        assertEquals("canonical", ModSettings.string("unify.inputs"));
        // the file reads back to the same values
        Map<String, Object> read = null;
        try {
            read = ModSettings.flatten(Toml.parse(text));
        } catch (Toml.ParseException e) {
            throw new AssertionError(e);
        }
        for (Setting setting : ModSettings.definitions()) {
            assertEquals(setting.fallback(), read.get(setting.path()), setting.path());
        }
        assertFalse(Files.exists(legacy()), "nothing is created in the old place");
    }

    @Test
    void theScriptTimeoutIsWrittenWithItsDefaultAndReadBack() throws IOException {
        start();
        String text = Files.readString(toml());
        assertTrue(text.contains("[script]"), text);
        assertTrue(text.contains("\ttimeoutSeconds = 5"), text);
        assertEquals(5, ModSettings.scriptTimeoutSeconds());
    }

    @Test
    void aUserSetScriptTimeoutIsReadAndZeroDisablesTheGuard() throws IOException {
        Files.writeString(toml(), "[script]\ntimeoutSeconds = 2\n");
        ModSettings.configure(gameConfig, root);
        ModSettings.load();
        assertEquals(2, ModSettings.scriptTimeoutSeconds());

        Files.writeString(toml(), "[script]\ntimeoutSeconds = 0\n");
        Files.setLastModifiedTime(toml(), FileTime.fromMillis(System.currentTimeMillis() + 5000));
        ModSettings.reloadIfChanged();
        assertEquals(0, ModSettings.scriptTimeoutSeconds());
    }

    // -- migration from the old file ----------------------------------------------------------------------------------------------------

    @Test
    void theFileEveryReleaseWroteImportsAsTheDefaultsAndIsMovedToABackup() throws IOException {
        putLegacy("unify-released-default.json");
        byte[] before = Files.readAllBytes(legacy());
        start();
        assertTrue(Files.isRegularFile(toml()));
        assertEquals(List.of("modjs"), ModSettings.list("unify.prefer"));
        assertTrue(ModSettings.bool("unify.swapInventories"));
        assertTrue(hasNote("created modjs-common.toml from unify.json"));
        assertMigrated(before);
    }

    @Test
    void everyValueAUserSetIsImportedExactlyAndTheOldFileIsKeptAsABackup() throws IOException {
        putLegacy("unify-edited-all-keys.json");
        byte[] before = Files.readAllBytes(legacy());
        start();
        assertTrue(ModSettings.bool("unify.registerMaterials"));
        assertEquals(List.of("tin", "mythril"), ModSettings.list("unify.materials"));
        assertEquals(List.of("ingot", "dust", "plate"), ModSettings.list("unify.kinds"));
        assertTrue(ModSettings.bool("unify.includeVanilla"));
        assertEquals(List.of("tin=13226969", "mythril=8374005"), ModSettings.list("unify.colors"));
        assertEquals(List.of("create", "mekanism", "modjs"), ModSettings.list("unify.prefer"));
        assertEquals(List.of("ingots", "ores"), ModSettings.list("unify.auto"));
        assertTrue(ModSettings.bool("unify.autoFluids"));
        assertTrue(ModSettings.bool("unify.oreWorldgen"));
        assertTrue(ModSettings.bool("unify.oreChunks"));
        assertEquals("tag", ModSettings.string("unify.inputs"));
        assertEquals(List.of("thermal"), ModSettings.list("unify.skipMods"));
        assertEquals(List.of("minecraft:copper_ingot", "#c:dusts"), ModSettings.list("unify.skipItems"));
        assertEquals(List.of("mymod:special", "minecraft:iron_ingot_from_nuggets"), ModSettings.list("unify.skipRecipes"));
        assertFalse(ModSettings.bool("unify.swapInventories"));
        assertFalse(ModSettings.bool("unify.convertRecipes"));
        assertTrue(hasNote("imported colors -> unify.colors"));
        assertMigrated(before);
        // the toml that was written holds the same values
        Map<String, Object> fromFile;
        try {
            fromFile = ModSettings.flatten(Toml.parse(Files.readString(toml())));
        } catch (Toml.ParseException e) {
            throw new AssertionError(e);
        }
        assertEquals(List.of("create", "mekanism", "modjs"), fromFile.get("unify.prefer"));
        assertEquals(Boolean.FALSE, fromFile.get("unify.convertRecipes"));
    }

    @Test
    void aPartialOldFileImportsWhatItHoldsAndTheRestIsDefault() throws IOException {
        putLegacy("unify-partial.json");
        start();
        assertTrue(ModSettings.bool("unify.registerMaterials"));
        assertEquals(List.of("tin"), ModSettings.list("unify.materials"));
        assertEquals("tag", ModSettings.string("unify.inputs"));
        assertEquals(List.of("modjs"), ModSettings.list("unify.prefer"));
        assertTrue(ModSettings.bool("unify.convertRecipes"));
    }

    @Test
    void anEmptyOldFileImportsNothing() throws IOException {
        putLegacy("unify-empty.json");
        start();
        assertTrue(hasNote("is empty"));
        assertTrue(Files.exists(legacy()));
        assertFalse(Files.exists(back(1)));
        assertEquals(List.of("modjs"), ModSettings.list("unify.prefer"));
        assertTrue(Files.isRegularFile(toml()));
        assertEquals(0, Files.size(legacy()));
    }

    @Test
    void aCorruptOldFileFallsBackToTheDefaultsAndIsLeftAlone() throws IOException {
        putLegacy("unify-corrupt.json");
        byte[] before = Files.readAllBytes(legacy());
        start();
        assertTrue(hasNote("could not read the old unify.json"));
        assertFalse(ModSettings.bool("unify.registerMaterials"));
        assertTrue(Files.isRegularFile(toml()));
        assertLeftInPlace(before);
    }

    @Test
    void wrongTypesInTheOldFileFallBackToTheDefaultAndAreLogged() throws IOException {
        putLegacy("unify-wrong-types.json");
        byte[] before = Files.readAllBytes(legacy());
        start();
        assertLeftInPlace(before); // partly readable: the original stays where it is
        assertFalse(ModSettings.bool("unify.registerMaterials"));
        assertEquals(List.of(), ModSettings.list("unify.materials"));
        assertEquals(List.of(), ModSettings.list("unify.kinds"));
        assertEquals(List.of(), ModSettings.list("unify.colors"));
        assertEquals("canonical", ModSettings.string("unify.inputs"));
        assertTrue(ModSettings.bool("unify.swapInventories"));
        assertTrue(ModSettings.bool("unify.autoFluids")); // a valid value next to the bad ones is still imported
        assertTrue(hasNote("invalid value for 'registerMaterials'"));
        assertTrue(hasNote("invalid value for 'inputs'"));
        assertTrue(hasNote("invalid value for 'swapInventories'"));
        assertTrue(hasNote("ignored the unknown key 'futureKey'"));
        assertFalse(hasNote("'_help'"));
    }

    @Test
    void anExistingTomlIsNeverOverwrittenByTheOldFile() throws IOException {
        putLegacy("unify-edited-all-keys.json");
        String mine = "[unify]\n\tautoFluids = true\n\tprefer = [\"mine\"]\n";
        Files.createDirectories(gameConfig);
        Files.writeString(toml(), mine);
        start();
        assertEquals(mine, Files.readString(toml()));
        assertTrue(ModSettings.bool("unify.autoFluids"));
        assertEquals(List.of("mine"), ModSettings.list("unify.prefer"));
        assertFalse(ModSettings.bool("unify.registerMaterials")); // not imported: the toml decides, missing keys take the default
        assertFalse(hasNote("imported"));
    }

    @Test
    void anExistingBackupIsNeverOverwritten() throws IOException {
        putLegacy("unify-partial.json");
        byte[] before = Files.readAllBytes(legacy());
        Files.writeString(back(1), "first backup");
        Files.writeString(back(2), "second backup");
        start();
        assertEquals("first backup", Files.readString(back(1)));
        assertEquals("second backup", Files.readString(back(2)));
        byte[] copy = Files.readAllBytes(back(3));
        assertTrue(new String(copy, StandardCharsets.UTF_8).startsWith("# Migrated by ModJS "));
        assertTrue(copy.length > before.length);
        assertFalse(Files.exists(legacy()));
    }

    @Test
    void aSecondLaunchDoesNothing() throws IOException {
        putLegacy("unify-edited-all-keys.json");
        byte[] before = Files.readAllBytes(legacy());
        start();
        assertMigrated(before);
        byte[] tomlBytes = Files.readAllBytes(toml());
        byte[] backBytes = Files.readAllBytes(back(1));
        ModSettings.configure(gameConfig, root);
        ModSettings.load();
        assertArrayEquals(tomlBytes, Files.readAllBytes(toml()));
        assertArrayEquals(backBytes, Files.readAllBytes(back(1)));
        assertFalse(Files.exists(back(2)));
        assertFalse(Files.exists(legacy()));
        assertEquals(List.of("tin", "mythril"), ModSettings.list("unify.materials"));
    }

    @Test
    void theOldFileIsNotReadAgainAfterTheTomlExists() throws IOException {
        putLegacy("unify-partial.json");
        start();
        assertEquals(List.of("tin"), ModSettings.list("unify.materials"));
        Files.write(legacy(), fixture("unify-edited-all-keys.json"));
        ModSettings.configure(gameConfig, root);
        ModSettings.load();
        assertEquals(List.of("tin"), ModSettings.list("unify.materials")); // still the first import, from the toml
    }

    // -- the toml itself -----------------------------------------------------------------------------------------------------------------

    @Test
    void aBrokenTomlKeepsTheValuesAndIsLeftAlone() throws IOException {
        start();
        Files.writeString(toml(), "[unify]\n\tautoFluids = tru\n");
        byte[] before = Files.readAllBytes(toml());
        ModSettings.load();
        assertTrue(hasNote("is not valid"));
        assertFalse(ModSettings.bool("unify.autoFluids"));
        assertArrayEquals(before, Files.readAllBytes(toml()));
    }

    @Test
    void wrongTypesAndMissingKeysInTheTomlUseTheDefaultsWithoutRewritingTheFile() throws IOException {
        start();
        String text = "[unify]\n\tregisterMaterials = \"yes\"\n\tinputs = \"bogus\"\n\tprefer = [1, 2]\n\tswapInventories = false\n";
        Files.writeString(toml(), text);
        ModSettings.load();
        assertFalse(ModSettings.bool("unify.registerMaterials"));
        assertEquals("canonical", ModSettings.string("unify.inputs"));
        assertEquals(List.of("modjs"), ModSettings.list("unify.prefer"));
        assertFalse(ModSettings.bool("unify.swapInventories"));
        assertTrue(ModSettings.bool("unify.convertRecipes"));
        assertTrue(hasNote("invalid value for unify.registerMaterials"));
        assertEquals(text, Files.readString(toml()));
    }

    @Test
    void aChoiceMatchesIgnoringCaseAndAnEmptyTomlIsAllDefaults() throws IOException {
        start();
        Files.writeString(toml(), "[unify]\n\tinputs = \"TAG\"\n");
        ModSettings.load();
        assertEquals("tag", ModSettings.string("unify.inputs"));
        Files.writeString(toml(), "");
        ModSettings.load();
        assertEquals("canonical", ModSettings.string("unify.inputs"));
    }

    @Test
    void theLoaderPushesValuesAndBadOnesAreReplaced() {
        ModSettings.configure(gameConfig, root);
        ModSettings.apply(Map.of("unify.autoFluids", true, "unify.inputs", "nonsense", "unify.prefer", List.of("a", "b"), "other.thing", 5));
        assertTrue(ModSettings.bool("unify.autoFluids"));
        assertEquals("canonical", ModSettings.string("unify.inputs"));
        assertEquals(List.of("a", "b"), ModSettings.list("unify.prefer"));
        assertEquals(ModSettings.definitions().size(), ModSettings.snapshot().size());
    }

    @Test
    void editsToTheFileAreSeenByReloadIfChanged() throws IOException {
        start();
        assertFalse(ModSettings.bool("unify.autoFluids"));
        Files.writeString(toml(), "[unify]\n\tautoFluids = true\n");
        Files.setLastModifiedTime(toml(), FileTime.fromMillis(System.currentTimeMillis() + 5000));
        ModSettings.reloadIfChanged();
        assertTrue(ModSettings.bool("unify.autoFluids"));
    }

    // -- the toml reader -----------------------------------------------------------------------------------------------------------------

    @Test
    void theTomlReaderUnderstandsTheFilesTheLoadersWrite() throws Exception {
        Map<String, Object> doc = Toml.parse("""
            # a comment
            top = 1

            [unify] # trailing comment
            \t#another
            \tflag = true
            \tcount = 1_000
            \tratio = 1.5
            \tname = "a \\"quoted\\" \\u00e9 text"
            \tliteral = 'no \\escapes'
            \tlist = [
            \t  "a", # first
            \t  "b",
            \t]
            \tempty = []
            \thex = 0xFF

            [other.deep]
            \tvalue = -3
            """);
        assertEquals(1L, doc.get("top"));
        @SuppressWarnings("unchecked")
        Map<String, Object> unify = (Map<String, Object>) doc.get("unify");
        assertEquals(Boolean.TRUE, unify.get("flag"));
        assertEquals(1000L, unify.get("count"));
        assertEquals(1.5, unify.get("ratio"));
        assertEquals("a \"quoted\" é text", unify.get("name"));
        assertEquals("no \\escapes", unify.get("literal"));
        assertEquals(List.of("a", "b"), unify.get("list"));
        assertEquals(List.of(), unify.get("empty"));
        assertEquals(255L, unify.get("hex"));
        @SuppressWarnings("unchecked")
        Map<String, Object> other = (Map<String, Object>) ((Map<String, Object>) doc.get("other")).get("deep");
        assertEquals(-3L, other.get("value"));
    }

    @Test
    void theTomlReaderRefusesWhatIsNotValid() {
        for (String bad : List.of("a = ", "a = tru", "a = \"open", "[t\na = 1", "a = 1\na = 2", "a = [1, 2", "a = 1 b = 2", "a = {x = 1}", "a.b = 1", "a = 1.2.3", "= 1")) {
            assertThrows(Toml.ParseException.class, () -> Toml.parse(bad), bad);
        }
    }

    @Test
    void theTomlWriterRoundTripsValues() throws Exception {
        String text = "a = " + Toml.value("it's \"q\"\n") + "\nb = " + Toml.value(List.of("x", "y")) + "\nc = " + Toml.value(2.0) + "\nd = " + Toml.value(true) + "\n";
        Map<String, Object> doc = Toml.parse(text);
        assertEquals("it's \"q\"\n", doc.get("a"));
        assertEquals(List.of("x", "y"), doc.get("b"));
        assertEquals(2.0, doc.get("c"));
        assertEquals(Boolean.TRUE, doc.get("d"));
        assertEquals("\"a b\"", Toml.key("a b"));
        assertEquals("ab-c_1", Toml.key("ab-c_1"));
    }

    @Test
    void theColorsOfTheFileAreParsedInAllThreeForms() {
        assertArrayEquals(new Object[] {"tin", 0xC9D3D9}, com.itmecasey.modjs.unify.UnifyFile.color("tin=#c9d3d9"));
        assertArrayEquals(new Object[] {"tin", 0xC9D3D9}, com.itmecasey.modjs.unify.UnifyFile.color("Tin=0xC9D3D9"));
        assertArrayEquals(new Object[] {"tin", 13226969}, com.itmecasey.modjs.unify.UnifyFile.color("tin=13226969"));
        assertEquals(null, com.itmecasey.modjs.unify.UnifyFile.color("tin"));
        assertEquals(null, com.itmecasey.modjs.unify.UnifyFile.color("tin=red"));
    }

    @Test
    void everySettingHasACommentAndADefaultThatFitsItsOwnType() {
        for (Setting setting : ModSettings.definitions()) {
            assertFalse(setting.comment().isBlank(), setting.path());
            assertEquals(setting.fallback(), ModSettings.check(setting, setting.fallback()), setting.path());
        }
        // the old file's keys are all mapped
        for (String key : LegacyUnify.releasedDefaults().keySet()) {
            if (!key.equals("_help")) {
                assertTrue(ModSettings.definition("unify." + key) != null, key);
            }
        }
        assertEquals(StandardCharsets.UTF_8, StandardCharsets.UTF_8);
    }
}
