package com.itmecasey.modjs.fabric.event;

import java.util.List;

/** The two columns of the F3 overlay, posted while the game collects them; listeners add their lines. */
public final class DebugTextEvent {
    private final List<String> lines;
    private final boolean left;

    public DebugTextEvent(List<String> lines, boolean left) {
        this.lines = lines;
        this.left = left;
    }

    public boolean isLeft() {
        return left;
    }

    public List<String> getLeft() {
        return left ? lines : new java.util.ArrayList<>();
    }

    public List<String> getRight() {
        return left ? new java.util.ArrayList<>() : lines;
    }
}
