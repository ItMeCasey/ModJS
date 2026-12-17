package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class ChunkEvent {
    private ChunkEvent() {
    }

    public static final class Load {
        private final Level level;
        private final ChunkAccess chunk;

        public Load(Level level, ChunkAccess chunk) {
            this.level = level;
            this.chunk = chunk;
        }

        public Level getLevel() { return level; }
        public ChunkAccess getChunk() { return chunk; }
    }
}
