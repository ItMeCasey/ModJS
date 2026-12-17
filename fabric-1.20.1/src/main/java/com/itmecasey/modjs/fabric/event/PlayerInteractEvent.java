package com.itmecasey.modjs.fabric.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public abstract class PlayerInteractEvent extends Cancellable {
    private final Player player;
    private final Level level;
    private final InteractionHand hand;
    private final BlockPos pos;
    private final Direction face;
    private InteractionResult result = InteractionResult.FAIL;

    protected PlayerInteractEvent(Player player, Level level, InteractionHand hand, BlockPos pos, Direction face) {
        this.player = player;
        this.level = level;
        this.hand = hand;
        this.pos = pos;
        this.face = face;
    }

    public Player getEntity() { return player; }
    public Level getLevel() { return level; }
    public InteractionHand getHand() { return hand; }
    public ItemStack getItemStack() { return player.getItemInHand(hand); }
    public BlockPos getPos() { return pos; }
    public Direction getFace() { return face; }
    public InteractionResult getCancellationResult() { return result; }
    public void setCancellationResult(InteractionResult result) { this.result = result; }

    public static final class RightClickBlock extends PlayerInteractEvent {
        public RightClickBlock(Player player, Level level, InteractionHand hand, BlockPos pos, Direction face) {
            super(player, level, hand, pos, face);
        }
    }

    public static final class LeftClickBlock extends PlayerInteractEvent {
        /** Fabric's attack callback fires once, when digging starts. */
        public enum Action { START }

        public LeftClickBlock(Player player, Level level, InteractionHand hand, BlockPos pos, Direction face) {
            super(player, level, hand, pos, face);
        }

        public Action getAction() { return Action.START; }
    }

    public static final class RightClickItem extends PlayerInteractEvent {
        public RightClickItem(Player player, Level level, InteractionHand hand) {
            super(player, level, hand, player.blockPosition(), null);
        }
    }

    public static final class EntityInteract extends PlayerInteractEvent {
        private final Entity target;

        public EntityInteract(Player player, Level level, InteractionHand hand, Entity target) {
            super(player, level, hand, target.blockPosition(), null);
            this.target = target;
        }

        public Entity getTarget() { return target; }
    }
}
