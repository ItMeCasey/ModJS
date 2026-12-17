package com.itmecasey.modjs.worldcraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import com.itmecasey.modjs.fabric.event.EntityJoinLevelEvent;
import com.itmecasey.modjs.fabric.event.EntityLeaveLevelEvent;
import com.itmecasey.modjs.fabric.event.PlayerInteractEvent;
import com.itmecasey.modjs.fabric.event.BreakBlockEvent;
import com.itmecasey.modjs.fabric.event.LevelTickEvent;

/** Registers the game events in-world crafting listens to. */
public final class WorldCraftHooks {
    private WorldCraftHooks() {
    }

    public static void register() {
        com.itmecasey.modjs.fabric.Bus.on(PlayerInteractEvent.RightClickBlock.class, e -> {
            if (!e.getLevel().isClientSide() && e.getEntity() instanceof ServerPlayer player && WorldCraftAdapters.click(player, e.getPos(), false, e.getHand())) {
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        com.itmecasey.modjs.fabric.Bus.on(PlayerInteractEvent.LeftClickBlock.class, e -> {
            if (!e.getLevel().isClientSide() && e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && e.getEntity() instanceof ServerPlayer player
                && WorldCraftAdapters.click(player, e.getPos(), true, e.getHand())) {
                e.setCanceled(true);
            }
        });
        com.itmecasey.modjs.fabric.Bus.on(BreakBlockEvent.class, e -> {
            if (e.getPlayer() instanceof ServerPlayer player && WorldCraftAdapters.breakBlock(player, e.getPos())) {
                e.setCanceled(true);
            }
        });
        com.itmecasey.modjs.fabric.Bus.on(EntityLeaveLevelEvent.class, e -> {
            if (!e.getLevel().isClientSide()) {
                WorldCraftAdapters.entityLeft(e.getEntity());
            }
        });
        com.itmecasey.modjs.fabric.Bus.on(EntityJoinLevelEvent.class, e -> {
            if (!e.getLevel().isClientSide() && !e.loadedFromDisk()) {
                WorldCraftAdapters.entityJoined(e.getEntity());
            }
        });
        com.itmecasey.modjs.fabric.Bus.on(LevelTickEvent.Post.class, e -> {
            if (e.getLevel() instanceof ServerLevel level) {
                WorldCraftAdapters.levelTick(level);
            }
        });
    }
}
