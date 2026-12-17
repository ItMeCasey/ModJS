package com.itmecasey.modjs.fabric.event;

public final class InputEvent {
    private InputEvent() {
    }

    public static final class Key {
        private final int key;
        private final int action;

        public Key(int key, int action) {
            this.key = key;
            this.action = action;
        }

        public int getKey() { return key; }
        public int getAction() { return action; }
    }
}
