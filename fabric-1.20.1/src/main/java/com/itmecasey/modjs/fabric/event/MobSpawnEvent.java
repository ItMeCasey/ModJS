package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;

public final class MobSpawnEvent {
    private MobSpawnEvent() {
    }

    public static final class PositionCheck {
        public enum Result { DEFAULT, SUCCEED, FAIL }

        private final Mob mob;
        private final ServerLevelAccessor level;
        private Result result = Result.DEFAULT;

        public PositionCheck(Mob mob, ServerLevelAccessor level) {
            this.mob = mob;
            this.level = level;
        }

        public Mob getEntity() { return mob; }
        public ServerLevelAccessor getLevel() { return level; }
        public Result getResult() { return result; }
        public void setResult(Result result) { this.result = result; }
    }
}
