package com.itmecasey.modjs.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeyCodesTest {
    @Test
    void commonKeysMapToTheScancodesTheGameUses() {
        // values from Minecraft 26.3's InputConstants: KEY_A = 4, KEY_G = 10, KEY_0 = 39, KEY_GRAVE = 53, KEY_RIGHT = 79, KEY_RALT = 230
        assertEquals(4, KeyCodes.glfwToScancode(65));
        assertEquals(10, KeyCodes.glfwToScancode(71));
        assertEquals(30, KeyCodes.glfwToScancode(49));
        assertEquals(39, KeyCodes.glfwToScancode(48));
        assertEquals(53, KeyCodes.glfwToScancode(96));
        assertEquals(79, KeyCodes.glfwToScancode(262));
        assertEquals(230, KeyCodes.glfwToScancode(346));
        assertEquals(58, KeyCodes.glfwToScancode(290));
    }

    @Test
    void keyNamesResolveToGlfwCodes() {
        assertEquals(71, KeyCodes.fromName("g"));
        assertEquals(71, KeyCodes.fromName("G"));
        assertEquals(53, KeyCodes.fromName("5"));
        assertEquals(32, KeyCodes.fromName("space"));
        assertEquals(257, KeyCodes.fromName("Enter"));
        assertEquals(294, KeyCodes.fromName("f5"));
        assertEquals(340, KeyCodes.fromName("Left Shift"));
        assertEquals(340, KeyCodes.fromName("left_shift"));
        assertEquals(341, KeyCodes.fromName("ctrl"));
        assertEquals(266, KeyCodes.fromName("page up"));
        assertEquals(327, KeyCodes.fromName("keypad 7"));
        assertEquals(45, KeyCodes.fromName("-"));
        assertEquals(96, KeyCodes.fromName("`"));
        assertEquals(71, KeyCodes.fromName("71"));
        assertEquals(-1, KeyCodes.fromName("banana"));
        assertEquals(-1, KeyCodes.fromName(""));
        assertEquals(-1, KeyCodes.fromName("9999"));
        assertEquals("g", KeyCodes.nameOf(71));
        assertEquals("space", KeyCodes.nameOf(32));
    }

    @Test
    void everyNamedKeyRoundTripsAndEveryMappedKeyHasAName() {
        for (int glfw = 0; glfw <= 348; glfw++) {
            String name = KeyCodes.nameOf(glfw);
            if (name != null) {
                assertEquals(glfw, KeyCodes.fromName(name), name);
            }
            if (KeyCodes.glfwToScancode(glfw) >= 0) {
                assertEquals(true, name != null, "no name for GLFW key " + glfw);
            }
        }
    }

    @Test
    void scriptsPassNamesAndNumbersThroughTheBinding() {
        KeyCodes.Binding keys = new KeyCodes.Binding();
        assertEquals(71, keys.code("g"));
        assertEquals(71, keys.code(71.0));
        assertEquals(-1, keys.code(-1));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> keys.code("banana"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> keys.code(400));
        assertEquals("g", keys.name(71));
    }

    @Test
    void combosParseModifiersAndKey() {
        KeyCodes.Combo plain = KeyCodes.parseCombo("t");
        assertEquals(84, plain.key());
        assertEquals(0, plain.modifiers());
        KeyCodes.Combo ctrlT = KeyCodes.parseCombo("Ctrl+T");
        assertEquals(84, ctrlT.key());
        assertEquals(KeyCodes.CTRL, ctrlT.modifiers());
        KeyCodes.Combo many = KeyCodes.parseCombo("ctrl + shift+alt+f5");
        assertEquals(294, many.key());
        assertEquals(KeyCodes.CTRL | KeyCodes.SHIFT | KeyCodes.ALT, many.modifiers());
        assertEquals(KeyCodes.SUPER, KeyCodes.parseCombo("super+space").modifiers());
        assertEquals(340, KeyCodes.parseCombo("shift").key(), "a lone modifier is just a key");
        assertEquals(0, KeyCodes.parseCombo("shift").modifiers());
        assertEquals(KeyCodes.CTRL, KeyCodes.parseCombo("ctrl+shift").modifiers() & KeyCodes.CTRL);
        assertEquals(71, KeyCodes.resolveCombo(71.0).key());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> KeyCodes.parseCombo("banana+t"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> KeyCodes.parseCombo("ctrl+banana"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> KeyCodes.parseCombo("ctrl+"));
    }

    @Test
    void modifierKeysMapToTheirBits() {
        assertEquals(KeyCodes.SHIFT, KeyCodes.modifierBit(340));
        assertEquals(KeyCodes.SHIFT, KeyCodes.modifierBit(344));
        assertEquals(KeyCodes.CTRL, KeyCodes.modifierBit(341));
        assertEquals(KeyCodes.CTRL, KeyCodes.modifierBit(345));
        assertEquals(KeyCodes.ALT, KeyCodes.modifierBit(346));
        assertEquals(KeyCodes.SUPER, KeyCodes.modifierBit(343));
        assertEquals(0, KeyCodes.modifierBit(84));
    }

    @Test
    void unboundAndUnknownKeysStayUnbound() {
        assertEquals(-1, KeyCodes.glfwToScancode(-1));
        assertEquals(-1, KeyCodes.glfwToScancode(9999));
    }

    @Test
    void everyMappedKeyRoundTrips() {
        for (int glfw = 0; glfw <= 348; glfw++) {
            int scancode = KeyCodes.glfwToScancode(glfw);
            if (scancode >= 0) {
                assertEquals(glfw, KeyCodes.scancodeToGlfw(scancode), "glfw " + glfw);
                assertEquals(true, scancode < 512, "scancode " + scancode + " must fit the SDL keyboard state");
            }
        }
        assertEquals(500, KeyCodes.scancodeToGlfw(500));
    }
}
