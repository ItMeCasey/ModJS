package com.itmecasey.modjs.script;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.format.LoaderNames;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeaturesTest {
    @TempDir
    Path root;

    private static final String[] VERSIONS = {"1.20.1", "1.21.1", "26.1.2", "26.2", "26.3"};

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
        ScriptManager.of(ScriptType.SERVER).reload();
    }

    @AfterEach
    void tearDown() {
        PlatformBinding.configure("unknown", false, id -> false);
        LoaderNames.use("forge");
    }

    private static Features.Build build(String version, String loader) {
        return new Features.Build(version, loader);
    }

    private static Object eval(String source) {
        return ScriptManager.of(ScriptType.SERVER).eval(source, "features-test");
    }

    @Test
    void idsAreUniqueAndNamedInSnakeCase() {
        Set<String> seen = new HashSet<>();
        for (Features.Feature feature : Features.all()) {
            assertTrue(feature.id().matches("[a-z][a-z0-9_]*"), feature.id());
            assertTrue(seen.add(feature.id()), "duplicate " + feature.id());
            assertFalse(feature.description().isBlank(), feature.id());
        }
        for (String id : List.of("mob_effect", "potion", "brewing", "sound_event", "particle_type", "damage_type", "enchantment", "block_states",
            "recipe_types", "shape_model", "button_sprites", "script_packs", "scripted_block_neighbors", "slot_rules", "force_load", "structure_placement", "sided_item_access",
            "creative_tab_removal", "dirt_background")) {
            assertTrue(seen.contains(id), id);
        }
    }

    @Test
    void enchantmentsAreSupportedFromMinecraft121OnAndNowhereElse() {
        for (String loader : List.of("forge", "neoforge")) {
            assertFalse(Features.supports(build("1.20.1", loader), "enchantment"));
            assertFalse(Features.supports(build("1.20.4", loader), "enchantment"));
            assertTrue(Features.supports(build("1.21.1", loader), "enchantment"));
            assertTrue(Features.supports(build("26.1.2", loader), "enchantment"));
            assertTrue(Features.supports(build("26.2", loader), "enchantment"));
            assertTrue(Features.supports(build("26.3", loader), "enchantment"));
        }
        assertFalse(Features.supports(build("unknown", "forge"), "enchantment"));
    }

    @Test
    void everyOtherFeatureIsSupportedOnEveryBuild() {
        for (String version : VERSIONS) {
            for (String loader : List.of("forge", "neoforge")) {
                for (Features.Status status : Features.statuses(build(version, loader))) {
                    if (!status.id().equals("enchantment")) {
                        assertTrue(status.supported(), status.id() + " on " + version + " " + loader);
                    }
                }
            }
        }
    }

    @Test
    void notesNameTheLoaderAndVersionDifferences() {
        String forgeNote = Features.status(build("26.2", "forge"), Features.find("creative_tab_removal")).note();
        assertTrue(forgeNote.contains("every variant") && forgeNote.contains("search tab"), forgeNote);
        assertEquals("", Features.status(build("26.2", "neoforge"), Features.find("creative_tab_removal")).note());
        String spriteNote = Features.status(build("1.20.1", "forge"), Features.find("button_sprites")).note();
        assertTrue(spriteNote.contains("nine slices") && spriteNote.contains("mcmeta"), spriteNote);
        assertEquals("", Features.status(build("1.21.1", "forge"), Features.find("button_sprites")).note());
        assertEquals("", Features.status(build("1.21.1", "forge"), Features.find("enchantment")).note());
        assertTrue(Features.status(build("1.20.1", "forge"), Features.find("enchantment")).note().contains("1.21"));
    }

    @Test
    void unsupportedMessageUsesTheFeatureData() {
        String message = Features.unsupportedMessage(build("1.20.1", "forge"), "enchantment");
        assertTrue(message.contains("'enchantment'") && message.contains("1.20.1") && message.contains("forge")
            && message.contains("Enchantments are data-driven from Minecraft 1.21 on"), message);
    }

    @Test
    void unknownIdNamesItAndListsNearbyIds() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> Features.supports(build("26.2", "forge"), "enchantmnt"));
        assertTrue(error.getMessage().contains("'enchantmnt'"), error.getMessage());
        String nearby = error.getMessage().substring(error.getMessage().indexOf("Nearby ids: ") + "Nearby ids: ".length());
        assertTrue(nearby.startsWith("enchantment"), nearby);
        IllegalArgumentException partial = assertThrows(IllegalArgumentException.class, () -> Features.find("sound"));
        assertTrue(partial.getMessage().contains("sound_event"), partial.getMessage());
    }

    @Test
    void commandLinesListEveryFeatureWithItsState() {
        List<String> lines = Features.lines(build("1.20.1", "forge"));
        assertEquals(Features.all().size() + 1, lines.size());
        assertEquals("ModJS features on Minecraft 1.20.1 (forge): " + (Features.all().size() - 1) + " of " + Features.all().size() + " supported", lines.get(0));
        assertTrue(lines.contains("mob_effect: supported"), lines.toString());
        assertTrue(lines.contains("enchantment: not supported - Enchantments are data-driven from Minecraft 1.21 on"), lines.toString());
        assertTrue(Features.lines(build("1.20.1", "neoforge")).contains("creative_tab_removal: supported"));
        List<String> forge262 = Features.lines(build("26.2", "forge"));
        assertTrue(forge262.stream().anyMatch(line -> line.startsWith("creative_tab_removal: supported - Removes every variant")), forge262.toString());
        assertTrue(forge262.contains("enchantment: supported"), forge262.toString());
    }

    @Test
    void scriptsAskWithPlatformSupports() {
        PlatformBinding.configure("26.2", false, id -> false);
        LoaderNames.use("neoforge");
        assertEquals(Boolean.TRUE, eval("Platform.supports('enchantment')"));
        PlatformBinding.configure("1.20.1", false, id -> false);
        LoaderNames.use("forge");
        assertEquals(Boolean.FALSE, eval("Platform.supports('enchantment')"));
        assertEquals(Boolean.TRUE, eval("Platform.supports('mob_effect')"));
    }

    @Test
    void platformFeaturesIsARealScriptArray() {
        PlatformBinding.configure("1.20.1", false, id -> false);
        LoaderNames.use("forge");
        assertEquals(Features.all().size(), ((Number) eval("Platform.features().length")).intValue());
        assertEquals(Boolean.TRUE, eval("Array.isArray(Platform.features())"));
        assertEquals("mob_effect", String.valueOf(eval("Platform.features().map(f => f.id)[0]")));
        assertEquals(Boolean.FALSE, eval("Platform.features().filter(f => f.id === 'enchantment')[0].supported"));
        assertEquals(Boolean.TRUE, eval("typeof Platform.features()[0].note === 'string' && typeof Platform.features()[0].supported === 'boolean'"));
        String note = String.valueOf(eval("Platform.features().filter(f => f.id === 'button_sprites')[0].note"));
        assertTrue(note.contains("nine slices"), note);
        assertEquals(Boolean.TRUE, eval("Platform.features().every(f => f.id === 'enchantment' || f.supported)"));
    }

    @Test
    void unknownFeatureInAScriptIsAnErrorWithTheIdAndNearbyIds() {
        PlatformBinding.configure("26.2", false, id -> false);
        eval("Platform.supports('potions')");
        List<String> errors = ScriptManager.of(ScriptType.SERVER).errors();
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("'potions'") && errors.get(0).contains("potion"), errors.get(0));
    }
}
