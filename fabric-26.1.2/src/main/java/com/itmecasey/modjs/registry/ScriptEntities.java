package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** The two generic mobs behind {@code StartupEvents.registry('entity_type')}: a hostile one and a creature, both set up from the script's builder. */
public final class ScriptEntities {
    private ScriptEntities() {
    }

    static EntityBuilderJS definition(net.minecraft.world.entity.Entity entity) {
        return RegistryManager.entity(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
    }

    /** Adds the goals the builder's AI preset asks for, then the ones the script added. */
    static void addGoals(PathfinderMob mob) {
        EntityBuilderJS def = definition(mob);
        if (def == null) {
            return;
        }
        if (!def.clearsPresetGoals()) {
            addPreset(mob, def.ai());
        }
        for (EntityBuilderJS.GoalSpec spec : def.goals()) {
            Goal goal = spec.script() != null ? new ScriptGoal(mob, spec.script()) : builtin(mob, spec);
            (spec.target() ? mob.targetSelector : mob.goalSelector).addGoal(spec.priority(), goal);
        }
    }

    private static void addPreset(PathfinderMob mob, String ai) {
        String movement = definition(mob) == null ? "walk" : definition(mob).movement();
        if (movement.equals("walk")) {
            mob.goalSelector.addGoal(0, new FloatGoal(mob));
        }
        switch (ai) {
            case "hostile" -> {
                mob.goalSelector.addGoal(2, new MeleeAttackGoal(mob, 1.0, false));
                mob.goalSelector.addGoal(5, wander(mob, 0.8));
                mob.goalSelector.addGoal(6, new LookAtPlayerGoal(mob, Player.class, 8.0F));
                mob.goalSelector.addGoal(7, new RandomLookAroundGoal(mob));
                mob.targetSelector.addGoal(1, new HurtByTargetGoal(mob));
                mob.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, true));
            }
            case "neutral" -> {
                mob.goalSelector.addGoal(2, new MeleeAttackGoal(mob, 1.0, false));
                mob.goalSelector.addGoal(5, wander(mob, 0.8));
                mob.goalSelector.addGoal(6, new LookAtPlayerGoal(mob, Player.class, 8.0F));
                mob.goalSelector.addGoal(7, new RandomLookAroundGoal(mob));
                mob.targetSelector.addGoal(1, new HurtByTargetGoal(mob));
            }
            case "passive" -> {
                mob.goalSelector.addGoal(1, new PanicGoal(mob, 1.25));
                mob.goalSelector.addGoal(5, wander(mob, 1.0));
                mob.goalSelector.addGoal(6, new LookAtPlayerGoal(mob, Player.class, 6.0F));
                mob.goalSelector.addGoal(7, new RandomLookAroundGoal(mob));
            }
            default -> {
            }
        }
    }

    /** The wandering goal that fits how the mob moves. */
    static Goal wander(PathfinderMob mob, double speed) {
        EntityBuilderJS def = definition(mob);
        String movement = def == null ? "walk" : def.movement();
        return switch (movement) {
            case "fly" -> new WaterAvoidingRandomFlyingGoal(mob, speed);
            case "swim" -> new RandomSwimmingGoal(mob, speed, 10);
            default -> new WaterAvoidingRandomStrollGoal(mob, speed);
        };
    }

    /** The navigation a mob moves with: flying and swimming mobs get the game's own. */
    static PathNavigation navigation(PathfinderMob mob, Level level) {
        EntityBuilderJS def = definition(mob);
        String movement = def == null ? "walk" : def.movement();
        if (movement.equals("fly")) {
            FlyingPathNavigation navigation = new FlyingPathNavigation(mob, level);
            navigation.setCanOpenDoors(false);
            navigation.setCanFloat(true);
            return navigation;
        }
        if (movement.equals("swim")) {
            return new WaterBoundPathNavigation(mob, level);
        }
        return null;
    }

    private static String typeId(net.minecraft.world.entity.Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    private static String qualified(String id) {
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static Goal builtin(PathfinderMob mob, EntityBuilderJS.GoalSpec spec) {
        return switch (spec.name()) {
            case "float" -> new FloatGoal(mob);
            case "melee_attack" -> new MeleeAttackGoal(mob, spec.number("speed", 1.0), spec.bool("followUnseen", false));
            case "wander" -> wander(mob, spec.number("speed", 1.0));
            case "look_at_player" -> new LookAtPlayerGoal(mob, Player.class, (float) spec.number("range", 8.0));
            case "look_around" -> new RandomLookAroundGoal(mob);
            case "panic" -> new PanicGoal(mob, spec.number("speed", 1.25));
            case "leap_at_target" -> new LeapAtTargetGoal(mob, (float) spec.number("height", 0.4));
            case "avoid" -> {
                String type = qualified(spec.string("type", "minecraft:player"));
                yield new AvoidEntityGoal<>(mob, LivingEntity.class, living -> typeId(living).equals(type), (float) spec.number("distance", 8.0),
                    spec.number("walkSpeed", 1.0), spec.number("sprintSpeed", 1.2), living -> true);
            }
            case "hurt_by" -> new HurtByTargetGoal(mob);
            case "nearest" -> {
                String type = qualified(spec.string("type", "minecraft:player"));
                yield new NearestAttackableTargetGoal<>(mob, LivingEntity.class, (int) spec.number("interval", 10), spec.bool("mustSee", true), false,
                    (living, serverLevel) -> typeId(living).equals(type));
            }
            default -> throw new IllegalStateException("Unknown goal " + spec.name());
        };
    }

    /** The hostile preset's class: counts as a monster (hostile spawn rules, no peaceful spawning). Also the flying hostile mob. */
    public static final class ScriptMonster extends Monster {
        public ScriptMonster(EntityType<? extends Monster> type, Level level) {
            super(type, level);
            EntityBuilderJS def = definition(this);
            if (def != null && def.movement().equals("fly")) {
                this.moveControl = new FlyingMoveControl(this, 20, true);
            }
        }

        @Override
        protected PathNavigation createNavigation(Level level) {
            PathNavigation custom = navigation(this, level);
            return custom != null ? custom : super.createNavigation(level);
        }

        @Override
        protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
            EntityBuilderJS def = definition(this);
            if (def == null || !def.movement().equals("fly")) {
                super.checkFallDamage(y, onGround, state, pos);
            }
        }

        @Override
        protected void registerGoals() {
            addGoals(this);
        }
    }

    /** Every other preset's class. Also the flying creature. */
    public static final class ScriptCreature extends PathfinderMob {
        public ScriptCreature(EntityType<? extends PathfinderMob> type, Level level) {
            super(type, level);
            EntityBuilderJS def = definition(this);
            if (def != null && def.movement().equals("fly")) {
                this.moveControl = new FlyingMoveControl(this, 20, true);
            }
        }

        @Override
        protected PathNavigation createNavigation(Level level) {
            PathNavigation custom = navigation(this, level);
            return custom != null ? custom : super.createNavigation(level);
        }

        @Override
        protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
            EntityBuilderJS def = definition(this);
            if (def == null || !def.movement().equals("fly")) {
                super.checkFallDamage(y, onGround, state, pos);
            }
        }

        @Override
        protected void registerGoals() {
            addGoals(this);
        }
    }

    /** The swimming mob: a water animal, so it breathes under water and suffocates on land. */
    public static final class ScriptSwimmer extends WaterAnimal {
        public ScriptSwimmer(EntityType<? extends WaterAnimal> type, Level level) {
            super(type, level);
            this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
            this.lookControl = new SmoothSwimmingLookControl(this, 10);
        }

        @Override
        protected PathNavigation createNavigation(Level level) {
            return new WaterBoundPathNavigation(this, level);
        }

        @Override
        public void travel(Vec3 travelVector) {
            if (this.isEffectiveAi() && this.isInWater()) {
                this.moveRelative(this.getSpeed(), travelVector);
                this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
                if (this.getTarget() == null) {
                    this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.005, 0.0));
                }
            } else {
                super.travel(travelVector);
            }
        }

        @Override
        protected void registerGoals() {
            addGoals(this);
        }
    }

    /** The attributes of a builder, as the game needs them registered for the entity type. */
    static AttributeSupplier attributes(EntityBuilderJS def) {
        AttributeSupplier.Builder builder = (def.ai().equals("hostile") && !def.movement().equals("swim") ? Monster.createMonsterAttributes() : Mob.createMobAttributes())
            .add(Attributes.MAX_HEALTH, def.health())
            .add(Attributes.MOVEMENT_SPEED, def.speed())
            .add(Attributes.FLYING_SPEED, def.speed())
            .add(Attributes.ATTACK_DAMAGE, def.attackDamage())
            .add(Attributes.FOLLOW_RANGE, def.followRange())
            .add(Attributes.KNOCKBACK_RESISTANCE, def.knockbackResistance())
            .add(Attributes.ARMOR, def.armor());
        return builder.build();
    }
}
