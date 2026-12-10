package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventJS;

/** What {@code ClientEvents.keyPressed} handlers see: the key, what happened to it, and which modifier keys are held. */
public final class KeyEventJS extends EventJS {
    private final int key;
    private final int action;
    private final int modifiers;

    public KeyEventJS(int key, int action, int modifiers) {
        this.key = key;
        this.action = action;
        this.modifiers = modifiers;
    }

    /** GLFW key code, for example 65 for A. */
    public int getKey() {
        return key;
    }

    /** 0 = release, 1 = press, 2 = repeat. */
    public int getAction() {
        return action;
    }

    /** Held modifiers as a mask: shift 1, ctrl 2, alt 4, super 8. */
    public int getModifiers() {
        return modifiers;
    }

    public boolean isCtrl() {
        return (modifiers & KeyCodes.CTRL) != 0;
    }

    public boolean isShift() {
        return (modifiers & KeyCodes.SHIFT) != 0;
    }

    public boolean isAlt() {
        return (modifiers & KeyCodes.ALT) != 0;
    }

    public boolean isSuper() {
        return (modifiers & KeyCodes.SUPER) != 0;
    }
}
