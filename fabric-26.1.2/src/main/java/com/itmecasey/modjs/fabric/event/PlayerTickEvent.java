package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.entity.player.Player;

public final class PlayerTickEvent {
    private PlayerTickEvent() {
    }

    public static final class Post {
        private final Player player;

        public Post(Player player) {
            this.player = player;
        }

        public Player getEntity() { return player; }
    }
}
