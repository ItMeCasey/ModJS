package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.entity.player.Player;

public final class ClientPlayerNetworkEvent {
    private ClientPlayerNetworkEvent() {
    }

    public static final class LoggingIn {
        private final Player player;

        public LoggingIn(Player player) {
            this.player = player;
        }

        public Player getPlayer() { return player; }
    }

    public static final class LoggingOut {
    }
}
