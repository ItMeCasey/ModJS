package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;

/** What a script goal gets as {@code mob}: the things goals usually do, without the game's classes. {@code mob.entity} is the real mob. */
public final class MobJS {
    private final PathfinderMob mob;

    MobJS(PathfinderMob mob) {
        this.mob = mob;
    }

    /** The mob itself, for anything not listed here. */
    public PathfinderMob getEntity() {
        return mob;
    }

    public double getX() {
        return mob.getX();
    }

    public double getY() {
        return mob.getY();
    }

    public double getZ() {
        return mob.getZ();
    }

    public int getAge() {
        return mob.tickCount;
    }

    public float getHealth() {
        return mob.getHealth();
    }

    /** The id of the mob's entity type, for example {@code mypack:ruby_golem}. */
    public String getType() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
    }

    /** The entity it is targeting (an attack goal), or null. */
    public LivingEntity getTarget() {
        return mob.getTarget();
    }

    public void setTarget(LivingEntity target) {
        mob.setTarget(target);
    }

    public double distanceTo(Entity other) {
        return Math.sqrt(mob.distanceToSqr(other));
    }

    /** True when it can see the entity (nothing solid in between). */
    public boolean canSee(Entity other) {
        return mob.getSensing().hasLineOfSight(other);
    }

    /** Turns its head toward an entity. */
    public void lookAt(Entity other) {
        mob.getLookControl().setLookAt(other, 30.0F, 30.0F);
    }

    /** Walks toward a position at a speed (1.0 is its normal walking speed); returns whether a path was found. */
    public boolean moveTo(double x, double y, double z, double speed) {
        return mob.getNavigation().moveTo(x, y, z, speed);
    }

    public boolean moveTo(double x, double y, double z) {
        return moveTo(x, y, z, 1.0);
    }

    public boolean moveToEntity(Entity other, double speed) {
        return mob.getNavigation().moveTo(other, speed);
    }

    public boolean moveToEntity(Entity other) {
        return moveToEntity(other, 1.0);
    }

    public void stopMoving() {
        mob.getNavigation().stop();
    }

    /** True while it is following a path. */
    public boolean isMoving() {
        return !mob.getNavigation().isDone();
    }

    /** Swings its arm and hits the entity with its attack damage. */
    public boolean attack(Entity other) {
        mob.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
        return mob.level() instanceof net.minecraft.server.level.ServerLevel server && mob.doHurtTarget(server, other);
    }

    /** A whole number from 0 up to, not including, {@code bound}. */
    public int randomInt(int bound) {
        return mob.getRandom().nextInt(Math.max(1, bound));
    }

    /** A random decimal between 0 and 1. */
    public double random() {
        return mob.getRandom().nextDouble();
    }
}
