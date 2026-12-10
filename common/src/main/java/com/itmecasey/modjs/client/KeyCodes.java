package com.itmecasey.modjs.client;

import java.util.HashMap;
import java.util.Map;

/**
 * Script key codes are GLFW codes on every version. Minecraft 26.3 switched its input to SDL, where a key mapping holds an SDL
 * scancode (the game reads {@code SDL_GetKeyboardState} by that number), so on 26.3 the codes are translated at the two edges:
 * key bindings registered by scripts ({@link #glfwToScancode}) and the {@code keyPressed} event ({@link #scancodeToGlfw}).
 */
public final class KeyCodes {
    private static final Map<Integer, Integer> TO_SCANCODE = new HashMap<>();
    private static final Map<Integer, Integer> TO_GLFW = new HashMap<>();

    private KeyCodes() {
    }

    private static void map(int glfw, int scancode) {
        TO_SCANCODE.put(glfw, scancode);
        TO_GLFW.put(scancode, glfw);
    }

    static {
        for (int i = 0; i < 26; i++) {
            map(65 + i, 4 + i); // A-Z
        }
        for (int i = 1; i <= 9; i++) {
            map(48 + i, 29 + i); // 1-9
        }
        map(48, 39); // 0
        map(257, 40); // enter
        map(256, 41); // escape
        map(259, 42); // backspace
        map(258, 43); // tab
        map(32, 44); // space
        map(45, 45); // minus
        map(61, 46); // equal
        map(91, 47); // [
        map(93, 48); // ]
        map(92, 49); // backslash
        map(59, 51); // ;
        map(39, 52); // '
        map(96, 53); // grave accent
        map(44, 54); // ,
        map(46, 55); // .
        map(47, 56); // /
        map(280, 57); // caps lock
        for (int i = 0; i < 12; i++) {
            map(290 + i, 58 + i); // F1-F12
        }
        map(283, 70); // print screen
        map(281, 71); // scroll lock
        map(284, 72); // pause
        map(260, 73); // insert
        map(268, 74); // home
        map(266, 75); // page up
        map(261, 76); // delete
        map(269, 77); // end
        map(267, 78); // page down
        map(262, 79); // right
        map(263, 80); // left
        map(264, 81); // down
        map(265, 82); // up
        map(282, 83); // num lock
        map(331, 84); // keypad /
        map(332, 85); // keypad *
        map(333, 86); // keypad -
        map(334, 87); // keypad +
        map(335, 88); // keypad enter
        for (int i = 1; i <= 9; i++) {
            map(320 + i, 88 + i); // keypad 1-9
        }
        map(320, 98); // keypad 0
        map(330, 99); // keypad .
        map(348, 101); // menu
        map(341, 224); // left control
        map(340, 225); // left shift
        map(342, 226); // left alt
        map(343, 227); // left super
        map(345, 228); // right control
        map(344, 229); // right shift
        map(346, 230); // right alt
        map(347, 231); // right super
    }

    private static final Map<String, Integer> BY_NAME = new HashMap<>();
    private static final Map<Integer, String> NAME_OF = new HashMap<>();

    private static void name(int glfw, String canonical, String... aliases) {
        BY_NAME.put(canonical, glfw);
        NAME_OF.put(glfw, canonical);
        for (String alias : aliases) {
            BY_NAME.put(alias, glfw);
        }
    }

    static {
        for (int i = 0; i < 26; i++) {
            name(65 + i, String.valueOf((char) ('a' + i)));
        }
        for (int i = 0; i <= 9; i++) {
            name(48 + i, String.valueOf(i));
            name(320 + i, "keypad" + i, "kp" + i, "numpad" + i);
        }
        for (int i = 1; i <= 25; i++) {
            name(289 + i, "f" + i);
        }
        name(32, "space", "spacebar");
        name(257, "enter", "return");
        name(256, "escape", "esc");
        name(258, "tab");
        name(259, "backspace");
        name(260, "insert", "ins");
        name(261, "delete", "del");
        name(262, "right", "rightarrow");
        name(263, "left", "leftarrow");
        name(264, "down", "downarrow");
        name(265, "up", "uparrow");
        name(266, "pageup", "pgup");
        name(267, "pagedown", "pgdn", "pgdown");
        name(268, "home");
        name(269, "end");
        name(280, "capslock", "caps");
        name(281, "scrolllock");
        name(282, "numlock");
        name(283, "printscreen", "prtsc");
        name(284, "pause");
        name(45, "minus", "-");
        name(61, "equal", "equals", "=");
        name(91, "leftbracket", "[");
        name(93, "rightbracket", "]");
        name(92, "backslash", "\\");
        name(59, "semicolon", ";");
        name(39, "apostrophe", "quote", "'");
        name(96, "grave", "backtick", "`");
        name(44, "comma", ",");
        name(46, "period", "dot", ".");
        name(47, "slash", "/");
        name(330, "keypaddecimal", "kpdecimal");
        name(331, "keypaddivide", "kpdivide");
        name(332, "keypadmultiply", "kpmultiply");
        name(333, "keypadsubtract", "kpsubtract", "kpminus");
        name(334, "keypadadd", "kpadd", "kpplus");
        name(335, "keypadenter", "kpenter");
        name(340, "leftshift", "lshift", "shift");
        name(341, "leftcontrol", "lcontrol", "leftctrl", "lctrl", "ctrl", "control");
        name(342, "leftalt", "lalt", "alt");
        name(343, "leftsuper", "lsuper", "super", "leftwindows", "windows", "leftcommand", "command");
        name(344, "rightshift", "rshift");
        name(345, "rightcontrol", "rcontrol", "rightctrl", "rctrl");
        name(346, "rightalt", "ralt");
        name(347, "rightsuper", "rsuper", "rightwindows", "rightcommand");
        name(348, "menu");
    }

    /**
     * The key code (GLFW, the one scripts use) for a key's name: a character ({@code "g"}, {@code "G"}, {@code "5"},
     * {@code "-"}) or a name such as {@code "space"}, {@code "enter"}, {@code "f5"}, {@code "left shift"}, {@code "ctrl"},
     * {@code "page up"}, {@code "keypad 7"}. Case, spaces, underscores and hyphens in names are ignored. A number string
     * passes through. Returns -1 when the name is not a key.
     */
    public static int fromName(String text) {
        if (text == null) {
            return -1;
        }
        String trimmed = text.strip();
        if (trimmed.isEmpty()) {
            return -1;
        }
        String lower = trimmed.toLowerCase(java.util.Locale.ROOT);
        if (lower.length() == 1) {
            Integer single = BY_NAME.get(lower);
            return single == null ? -1 : single;
        }
        if (lower.matches("\\d+")) {
            if (lower.length() > 3) {
                return -1;
            }
            int value = Integer.parseInt(lower);
            return value <= 348 ? value : -1;
        }
        Integer code = BY_NAME.get(lower.replaceAll("[\\s_-]+", ""));
        return code == null ? -1 : code;
    }

    /** The name of a key code ({@code 71} is {@code "g"}), or null when the code has none. */
    public static String nameOf(int glfw) {
        return NAME_OF.get(glfw);
    }

    /** The {@code Keys} global: {@code Keys.code('g')} is 71, so scripts never need a table of key numbers. */
    public static final class Binding {
        /** The key code for a key name or character; throws when the name is not a key, so a typo shows up at once. */
        public int code(Object key) {
            if (key instanceof Number number) {
                int value = number.intValue();
                if (value < -1 || value > 348) {
                    throw new IllegalArgumentException("Invalid key code: " + value);
                }
                return value;
            }
            String text = key == null ? "" : key.toString();
            int code = fromName(text);
            if (code < 0) {
                throw new IllegalArgumentException("Unknown key: '" + text + "' (use a letter, digit, or a name like space, enter, f5, left shift)");
            }
            return code;
        }

        /** Parses {@code 'ctrl+t'} into {@code {key, ctrl, shift, alt, super, modifiers}}; throws on an unknown name. */
        public Combo combo(Object key) {
            return resolveCombo(key);
        }

        /** The name of a key code, or null. */
        public String name(int code) {
            return nameOf(code);
        }
    }

    /** Resolves a script's key argument (a code or a key name) for registrations; throws on an unknown name. */
    public static int resolve(Object key) {
        return new Binding().code(key);
    }

    /** Modifier bits, the same values GLFW uses. */
    public static final int SHIFT = 1;
    public static final int CTRL = 2;
    public static final int ALT = 4;
    public static final int SUPER = 8;

    /** The modifier bit a key code stands for (either side), or 0 when it is not a modifier key. */
    public static int modifierBit(int glfw) {
        return switch (glfw) {
            case 340, 344 -> SHIFT;
            case 341, 345 -> CTRL;
            case 342, 346 -> ALT;
            case 343, 347 -> SUPER;
            default -> 0;
        };
    }

    private static int modifierFromName(String name) {
        return switch (name.toLowerCase(java.util.Locale.ROOT).replaceAll("[\\s_-]+", "")) {
            case "ctrl", "control" -> CTRL;
            case "shift" -> SHIFT;
            case "alt", "option" -> ALT;
            case "super", "meta", "windows", "win", "command", "cmd" -> SUPER;
            default -> 0;
        };
    }

    /** A key with the modifiers that must be held with it. {@code modifiers} is a mask of {@link #SHIFT}, {@link #CTRL}, {@link #ALT}, {@link #SUPER}. */
    public record Combo(int key, int modifiers) {
        public int getKey() { return key; }
        public int getModifiers() { return modifiers; }
        public boolean isCtrl() { return (modifiers & CTRL) != 0; }
        public boolean isShift() { return (modifiers & SHIFT) != 0; }
        public boolean isAlt() { return (modifiers & ALT) != 0; }
        public boolean isSuper() { return (modifiers & SUPER) != 0; }
    }

    /**
     * Parses a key or a combination: {@code "t"}, {@code "ctrl+t"}, {@code "ctrl+shift+f5"}. Every part before the last must be a
     * modifier (ctrl, shift, alt, super); the last is any key name. Throws IllegalArgumentException for an unknown name.
     */
    public static Combo parseCombo(String text) {
        String[] parts = text == null ? new String[] {""} : text.strip().split("\\s*\\+\\s*", -1);
        int mask = 0;
        for (int i = 0; i < parts.length - 1; i++) {
            int bit = modifierFromName(parts[i]);
            if (bit == 0) {
                throw new IllegalArgumentException("Unknown modifier '" + parts[i] + "' in '" + text + "' (use ctrl, shift, alt or super)");
            }
            mask |= bit;
        }
        String last = parts[parts.length - 1];
        int key = new Binding().code(last);
        return new Combo(key, mask);
    }

    /** A script's key argument as a combo: a number is a key with no modifiers, text may hold modifiers ({@code "ctrl+t"}). */
    public static Combo resolveCombo(Object key) {
        if (key instanceof Number) {
            return new Combo(resolve(key), 0);
        }
        return parseCombo(key == null ? "" : key.toString());
    }

    /** The SDL scancode for a GLFW key code; -1 (unbound) for -1 and for keys without a scancode. */
    public static int glfwToScancode(int glfw) {
        return TO_SCANCODE.getOrDefault(glfw, -1);
    }

    /** The GLFW key code for an SDL scancode, or the scancode itself when there is no GLFW equivalent. */
    public static int scancodeToGlfw(int scancode) {
        return TO_GLFW.getOrDefault(scancode, scancode);
    }
}
