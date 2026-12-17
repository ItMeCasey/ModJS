package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.level.Level;

public final class LevelTickEvent {
    private LevelTickEvent() {
    }

    public static final class Post {
        private final Level level;

        public Post(Level level) {
            this.level = level;
        }

        public Level getLevel() { return level; }
    }
}
