package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventGroups;

import java.util.ArrayList;
import java.util.List;

/**
 * Receives every raw key event from the loader bridges (a GLFW key code and the action), keeps track of the modifier keys that
 * are held, and posts {@code ClientEvents.keyPressed}. Doing this here keeps combos such as {@code ctrl+t} identical on every build.
 * GLFW sends a release for every held key when the window loses focus, so the modifiers cannot stay stuck.
 */
public final class KeyDispatch {
    private static int held;

    private KeyDispatch() {
    }

    /** The id a {@code keyPressed} handler registers under: the plain key code, or {@code code+mask} for a combo. */
    public static String handlerId(KeyCodes.Combo combo) {
        return combo.modifiers() == 0 ? String.valueOf(combo.key()) : combo.key() + "+" + combo.modifiers();
    }

    /** The modifier mask held right now. */
    public static synchronized int modifiers() {
        return held;
    }

    /** True when exactly the modifiers in {@code required} are held, no more and no fewer. */
    public static boolean modifiersMatch(int required) {
        return modifiers() == required;
    }

    /** Clears the held modifiers, for when the player leaves a world. */
    public static synchronized void reset() {
        held = 0;
    }

    /** Called by the loader bridge for each key event; {@code glfw} is a GLFW key code. */
    public static void fire(int glfw, int action) {
        int mods;
        synchronized (KeyDispatch.class) {
            int bit = KeyCodes.modifierBit(glfw);
            if (bit != 0) {
                held = action == 0 ? held & ~bit : held | bit;
            }
            mods = held;
        }
        if (!EventGroups.CLIENT.hasHandlers("keyPressed")) {
            return;
        }
        // a plain handler ('t') runs for every press of T; a combo handler ('ctrl+t') only when exactly those modifiers are held
        List<String> ids = new ArrayList<>(2);
        ids.add(String.valueOf(glfw));
        // the pressed key's own modifier bit does not count towards its combo ('ctrl' alone is not 'ctrl+ctrl')
        int comboMods = mods & ~KeyCodes.modifierBit(glfw);
        if (comboMods != 0) {
            ids.add(glfw + "+" + comboMods);
        }
        EventGroups.CLIENT.post("keyPressed", ids, new KeyEventJS(glfw, action, mods));
    }
}
