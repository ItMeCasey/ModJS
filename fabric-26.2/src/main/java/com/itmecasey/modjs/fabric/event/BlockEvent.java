package com.itmecasey.modjs.fabric.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockEvent {
    private BlockEvent() {
    }

    public static final class EntityPlaceEvent extends Cancellable {
        private final Entity entity;
        private final Level level;
        private final BlockPos pos;
        private final BlockState placed;

        public EntityPlaceEvent(Entity entity, Level level, BlockPos pos, BlockState placed) {
            this.entity = entity;
            this.level = level;
            this.pos = pos;
            this.placed = placed;
        }

        public Entity getEntity() { return entity; }
        public Level getLevel() { return level; }
        public BlockPos getPos() { return pos; }
        public BlockState getPlacedBlock() { return placed; }
    }

    public static final class FarmlandTrampleEvent extends Cancellable {
        private final Entity entity;
        private final Level level;
        private final BlockPos pos;
        private final BlockState state;

        public FarmlandTrampleEvent(Entity entity, Level level, BlockPos pos, BlockState state) {
            this.entity = entity;
            this.level = level;
            this.pos = pos;
            this.state = state;
        }

        public Entity getEntity() { return entity; }
        public Level getLevel() { return level; }
        public BlockPos getPos() { return pos; }
        public BlockState getState() { return state; }
    }
}
