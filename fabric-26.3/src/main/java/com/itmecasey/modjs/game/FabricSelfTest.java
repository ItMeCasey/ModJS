package com.itmecasey.modjs.game;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.AdvancementEvent;
import com.itmecasey.modjs.fabric.event.BlockEvent;
import com.itmecasey.modjs.fabric.event.CommandEvent;
import com.itmecasey.modjs.fabric.event.EntityJoinLevelEvent;
import com.itmecasey.modjs.fabric.event.ExplosionEvent;
import com.itmecasey.modjs.fabric.event.ItemEntityPickupEvent;
import com.itmecasey.modjs.fabric.event.ItemTossEvent;
import com.itmecasey.modjs.fabric.event.LivingDeathEvent;
import com.itmecasey.modjs.fabric.event.LivingEntityUseItemEvent;
import com.itmecasey.modjs.fabric.event.LivingIncomingDamageEvent;
import com.itmecasey.modjs.fabric.event.MobEffectEvent;
import com.itmecasey.modjs.fabric.event.PlayerTickEvent;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The part of the self test only Fabric needs. On the other loaders the loader posts the game events; here Fabric API or a ModJS mixin
 * does, and the shared checks post to the bus themselves. These checks run the game's own code and look for the event on the other end.
 */
final class FabricSelfTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static int failures;
    /** Events seen on the bus while a check runs. */
    private static final Set<Class<?>> SEEN = new HashSet<>();
    private static boolean listening;

    private FabricSelfTest() {
    }

    private static <E> void watch(Class<E> type, Consumer<E> also) {
        Bus.on(type, event -> {
            if (listening) {
                SEEN.add(type);
                also.accept(event);
            }
        });
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("SELFTEST {} fabric: {}", ok ? "PASS" : "FAIL", name);
    }

    private static void expect(String name, Class<?> type, Runnable action) {
        SEEN.clear();
        listening = true;
        try {
            action.run();
            check(name, SEEN.contains(type));
        } catch (RuntimeException | Error e) {
            LOGGER.error("SELFTEST exception in {}", name, e);
            check(name, false);
        } finally {
            listening = false;
        }
    }

    static int run(MinecraftServer server, ServerPlayer player) {
        ServerLevel level = server.overworld();
        watch(BlockEvent.EntityPlaceEvent.class, e -> e.setCanceled(true));
        watch(BlockEvent.FarmlandTrampleEvent.class, e -> e.setCanceled(true));
        watch(CommandEvent.class, e -> e.setCanceled(true));
        watch(EntityJoinLevelEvent.class, e -> { });
        watch(ExplosionEvent.Start.class, e -> { });
        watch(ExplosionEvent.Detonate.class, e -> { });
        watch(ItemEntityPickupEvent.Pre.class, e -> e.setCanPickup(net.minecraft.util.TriState.FALSE));
        watch(ItemTossEvent.class, e -> e.setCanceled(true));
        watch(LivingDeathEvent.class, e -> { });
        watch(LivingEntityUseItemEvent.Finish.class, e -> { });
        watch(LivingIncomingDamageEvent.class, e -> e.setAmount(1.0f));
        watch(MobEffectEvent.Remove.class, e -> { });
        watch(PlayerTickEvent.Post.class, e -> { });
        watch(AdvancementEvent.AdvancementEarnEvent.class, e -> { });

        BlockPos base = new BlockPos(8, 120, 8);
        level.getChunk(base);
        level.setBlock(base, Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(base.above(), Blocks.AIR.defaultBlockState(), 3);
        expect("placing a block item posts EntityPlaceEvent and a cancel keeps the block out", BlockEvent.EntityPlaceEvent.class, () -> {
            ItemStack stack = new ItemStack(Items.COBBLESTONE, 1);
            ((BlockItem) Items.COBBLESTONE).place(new BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(base), Direction.UP, base, false)));
            if (!level.getBlockState(base.above()).isAir()) {
                throw new IllegalStateException("the block was placed");
            }
        });
        expect("running a command posts CommandEvent and a cancel stops it", CommandEvent.class, () -> {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "setblock 8 121 8 minecraft:gold_block");
            if (!level.getBlockState(base.above()).isAir()) {
                throw new IllegalStateException("the command ran");
            }
        });

        var pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        pig.setPos(Vec3.atCenterOf(base.above()));
        expect("adding an entity to the level posts EntityJoinLevelEvent", EntityJoinLevelEvent.class, () -> level.addFreshEntity(pig));
        float before = pig.getHealth();
        expect("damage posts LivingIncomingDamageEvent and a changed amount is the damage taken", LivingIncomingDamageEvent.class, () -> {
            pig.hurtServer(level, level.damageSources().generic(), 6.0f);
            if (Math.abs(before - pig.getHealth() - 1.0f) > 0.01f) {
                throw new IllegalStateException("health went from " + before + " to " + pig.getHealth());
            }
        });
        pig.addEffect(new MobEffectInstance(MobEffects.SPEED, 200));
        expect("removing an effect posts MobEffectEvent.Remove", MobEffectEvent.Remove.class, () -> pig.removeEffect(MobEffects.SPEED));
        expect("an explosion posts ExplosionEvent.Start", ExplosionEvent.Start.class, () ->
            level.explode(null, 4000.5, 200, 4000.5, 1.0f, Level.ExplosionInteraction.NONE));
        expect("an explosion posts ExplosionEvent.Detonate", ExplosionEvent.Detonate.class, () ->
            level.explode(null, 4000.5, 200, 4000.5, 1.0f, Level.ExplosionInteraction.NONE));

        player.setPos(Vec3.atCenterOf(base.above(3)));
        expect("a player drop posts ItemTossEvent and a cancel drops nothing", ItemTossEvent.class, () -> {
            if (player.drop(new ItemStack(Items.DIAMOND), false, Prediction.values()[0]) != null) {
                throw new IllegalStateException("an item entity was returned");
            }
        });
        ItemEntity loose = new ItemEntity(level, base.getX(), base.getY() + 3, base.getZ(), new ItemStack(Items.EMERALD, 5));
        loose.setNoPickUpDelay();
        expect("touching an item posts ItemEntityPickupEvent and FALSE leaves it in the world", ItemEntityPickupEvent.Pre.class, () -> {
            loose.playerTouch(player);
            if (loose.getItem().getCount() != 5) {
                throw new IllegalStateException("the item was picked up");
            }
        });
        expect("a player tick posts PlayerTickEvent.Post", PlayerTickEvent.Post.class, () -> {
            var connection = player.connection;
            player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(server,
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(), false));
            try {
                player.doTick();
            } finally {
                player.connection = connection;
            }
        });
        var root = server.getAdvancements().getAllAdvancements().stream()
            .filter(holder -> holder.value().criteria().size() == 1).findFirst().orElse(null);
        expect("finishing an advancement posts AdvancementEarnEvent", AdvancementEvent.AdvancementEarnEvent.class, () ->
            player.getAdvancements().award(root, root.value().criteria().keySet().iterator().next()));

        expect("finishing an item posts LivingEntityUseItemEvent.Finish", LivingEntityUseItemEvent.Finish.class, () -> {
            pig.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 2));
            pig.startUsingItem(InteractionHand.MAIN_HAND);
            try {
                var method = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("completeUsingItem");
                method.setAccessible(true);
                method.invoke(pig);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        expect("lethal damage posts LivingDeathEvent", LivingDeathEvent.class, () -> {
            var victim = EntityTypes.CHICKEN.create(level, EntitySpawnReason.COMMAND);
            victim.setPos(Vec3.atCenterOf(base.above()));
            victim.setHealth(0.5f);
            victim.hurtServer(level, level.damageSources().generic(), 6.0f);
        });

        level.setBlock(base, Blocks.FARMLAND.defaultBlockState(), 3);
        var cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setPos(Vec3.atCenterOf(base.above()));
        expect("trampling farmland posts FarmlandTrampleEvent and a cancel keeps the farmland", BlockEvent.FarmlandTrampleEvent.class, () -> {
            Blocks.FARMLAND.fallOn(level, level.getBlockState(base), base, cow, 10.0);
            if (!level.getBlockState(base).is(Blocks.FARMLAND)) {
                throw new IllegalStateException("the farmland is gone");
            }
        });
        level.setBlock(base, Blocks.AIR.defaultBlockState(), 3);

        var data = com.itmecasey.modjs.fabric.PersistentEntityData.of(cow);
        data.putInt("modjs_selftest", 42);
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        cow.saveWithoutId(output);
        var copy = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
        check("persistent entity data is saved and loaded with the entity",
            com.itmecasey.modjs.fabric.PersistentEntityData.of(copy).getIntOr("modjs_selftest", 0) == 42);
        try {
            var recipeMap = server.getRecipeManager().recipes;
            var syncedField = recipeMap.getClass().getDeclaredField("bySyncedSerializer");
            syncedField.setAccessible(true);
            check("rebuilt RecipeMap initializes Fabric bySyncedSerializer map", syncedField.get(recipeMap) != null);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST exception checking bySyncedSerializer", e);
            check("rebuilt RecipeMap initializes Fabric bySyncedSerializer map", false);
        }
        return failures;
    }
}
