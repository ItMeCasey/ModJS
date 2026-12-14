package com.itmecasey.modjs;

import com.itmecasey.modjs.client.KeyBindingEventJS;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KeyBindingTest {
    @Test
    void shippedLanguageNamesScriptCategoriesInLegacyAndModernControls() throws java.io.IOException {
        try (var stream = KeyBindingTest.class.getResourceAsStream("/assets/modjs/lang/en_us.json")) {
            var language = com.google.gson.JsonParser.parseString(new String(
                java.util.Objects.requireNonNull(stream).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("ModJS", language.get(KeyBindingEventJS.LEGACY_CATEGORY).getAsString());
            assertEquals("ModJS", language.get("key.category.modjs." + KeyBindingEventJS.CATEGORY_PATH).getAsString());
        }
    }

    @Test
    void displayNameChangesPreserveTheSavedBindingKey() {
        var before = new KeyBindingEventJS.Spec("pack:open_menu", 71, "Open menu");
        var renamed = new KeyBindingEventJS.Spec("pack:open_menu", 71, "Open pack menu");
        assertEquals(before.translationKey(), renamed.translationKey());
        assertFalse(before.translationKey().contains(":"), "Options uses colon as its key/value separator");
        assertNotEquals(new KeyBindingEventJS.Spec("a.b:c", 71, "A").translationKey(),
            new KeyBindingEventJS.Spec("a:b.c", 71, "B").translationKey());
    }

    @Test
    void keyBindingsAcceptKeyNames() {
        KeyBindingEventJS event = new KeyBindingEventJS();
        event.register("pack:menu", "g", "Menu");
        event.register("pack:fast", "left shift", "Fast");
        assertEquals(71, event.definitions().get(0).defaultKey());
        assertEquals(340, event.definitions().get(1).defaultKey());
        assertThrows(IllegalArgumentException.class, () -> event.register("pack:bad", "banana", "Bad"));
        assertEquals(2, event.definitions().size());
    }

    @Test
    void invalidAndDuplicateKeysCannotReplaceAValidDefinition() {
        KeyBindingEventJS event = new KeyBindingEventJS();
        event.register("pack:menu", 71, "Menu");
        assertThrows(IllegalArgumentException.class, () -> event.register("pack:menu", 72, "Replacement"));
        assertThrows(IllegalArgumentException.class, () -> event.register("not namespaced", 71));
        assertThrows(IllegalArgumentException.class, () -> event.register("pack:bad", 349));
        assertEquals(1, event.definitions().size());
        assertEquals(71, event.definitions().get(0).defaultKey());
    }
}
