package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class EntityJoinLevelEvent extends Cancellable {
    private final Entity entity;
    private final boolean loadedFromDisk;

    public EntityJoinLevelEvent(Entity entity, boolean loadedFromDisk) {
        this.entity = entity;
        this.loadedFromDisk = loadedFromDisk;
    }

    public Entity getEntity() { return entity; }
    public Level getLevel() { return entity.level(); }
    public boolean loadedFromDisk() { return loadedFromDisk; }
}
