package com.itmecasey.modjs.fabric.event;

import net.minecraft.client.gui.screens.Screen;

public final class ScreenEvent {
    private ScreenEvent() {
    }

    public static final class Opening extends Cancellable {
        private Screen newScreen;

        public Opening(Screen newScreen) {
            this.newScreen = newScreen;
        }

        public Screen getNewScreen() { return newScreen; }
        public void setNewScreen(Screen screen) { this.newScreen = screen; }
    }
}
