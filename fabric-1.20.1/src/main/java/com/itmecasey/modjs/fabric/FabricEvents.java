package com.itmecasey.modjs.fabric;

import com.itmecasey.modjs.fabric.event.BreakBlockEvent;
import com.itmecasey.modjs.fabric.event.ChunkEvent;
import com.itmecasey.modjs.fabric.event.EntityLeaveLevelEvent;
import com.itmecasey.modjs.fabric.event.LevelEvent;
import com.itmecasey.modjs.fabric.event.LevelTickEvent;
import com.itmecasey.modjs.fabric.event.LivingDeathEvent;
import com.itmecasey.modjs.fabric.event.PlayerEvent;
import com.itmecasey.modjs.fabric.event.PlayerInteractEvent;
import com.itmecasey.modjs.fabric.event.ServerStartedEvent;
import com.itmecasey.modjs.fabric.event.ServerStoppedEvent;
import com.itmecasey.modjs.fabric.event.ServerTickEvent;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.InteractionResult;

/**
 * Connects Fabric API's server-side events to ModJS's {@link Bus}. Events Fabric API does not have are posted by the mixins in
 * {@code mixins/fabric1x}. Interaction events are posted on the server only, like the script events they feed.
 */
public final class FabricEvents {
    private FabricEvents() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> Bus.post(new ServerStartedEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Bus.post(new ServerStoppedEvent(server)));
        ServerTickEvents.END_SERVER_TICK.register(server -> Bus.post(new ServerTickEvent.Post(server)));
        ServerTickEvents.END_WORLD_TICK.register(level -> Bus.post(new LevelTickEvent.Post(level)));
        ServerWorldEvents.LOAD.register((server, level) -> Bus.post(new LevelEvent.Load(level)));
        ServerWorldEvents.UNLOAD.register((server, level) -> Bus.post(new LevelEvent.Unload(level)));
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> Bus.post(new ChunkEvent.Load(level, chunk)));
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> Bus.post(new EntityLeaveLevelEvent(entity, level)));
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !Bus.post(new LivingDeathEvent(entity, source)).isCanceled());
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> Bus.post(new PlayerEvent.PlayerRespawnEvent(newPlayer)));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Bus.post(new PlayerEvent.PlayerLoggedInEvent(handler.getPlayer())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Bus.post(new PlayerEvent.PlayerLoggedOutEvent(handler.getPlayer())));

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
            level.isClientSide() || !Bus.post(new BreakBlockEvent(level, pos, state, player)).isCanceled());
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            return result(Bus.post(new PlayerInteractEvent.RightClickBlock(player, level, hand, hit.getBlockPos(), hit.getDirection())));
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (level.isClientSide() || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            return result(Bus.post(new PlayerInteractEvent.LeftClickBlock(player, level, hand, pos, direction)));
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() || player.isSpectator()) {
                return net.minecraft.world.InteractionResultHolder.pass(player.getItemInHand(hand));
            }
            return new net.minecraft.world.InteractionResultHolder<>(result(Bus.post(new PlayerInteractEvent.RightClickItem(player, level, hand))), player.getItemInHand(hand));
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            return result(Bus.post(new PlayerInteractEvent.EntityInteract(player, level, hand, entity)));
        });
    }

    private static InteractionResult result(PlayerInteractEvent event) {
        return event.isCanceled() ? event.getCancellationResult() : InteractionResult.PASS;
    }
}
