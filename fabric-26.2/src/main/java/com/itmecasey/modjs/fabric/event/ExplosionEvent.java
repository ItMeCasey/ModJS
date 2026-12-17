package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.level.Level;

public final class ExplosionEvent {
    private ExplosionEvent() {
    }

    public static final class Start extends Cancellable {
        private final Level level;

        public Start(Level level) {
            this.level = level;
        }

        public Level getLevel() { return level; }
    }

    public static final class Detonate {
        private final Level level;

        public Detonate(Level level) {
            this.level = level;
        }

        public Level getLevel() { return level; }
    }
}
