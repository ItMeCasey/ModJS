package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public abstract class PlayerEvent {
    private final Player player;

    protected PlayerEvent(Player player) {
        this.player = player;
    }

    public Player getEntity() { return player; }

    public static final class ItemCraftedEvent extends PlayerEvent {
        private final ItemStack stack;

        public ItemCraftedEvent(Player player, ItemStack stack) {
            super(player);
            this.stack = stack;
        }

        public ItemStack getCrafting() { return stack; }
    }

    public static final class ItemSmeltedEvent extends PlayerEvent {
        private final ItemStack stack;

        public ItemSmeltedEvent(Player player, ItemStack stack) {
            super(player);
            this.stack = stack;
        }

        public ItemStack getSmelting() { return stack; }
    }

    public static final class PlayerLoggedInEvent extends PlayerEvent {
        public PlayerLoggedInEvent(Player player) { super(player); }
    }

    public static final class PlayerLoggedOutEvent extends PlayerEvent {
        public PlayerLoggedOutEvent(Player player) { super(player); }
    }

    public static final class PlayerRespawnEvent extends PlayerEvent {
        public PlayerRespawnEvent(Player player) { super(player); }
    }
}
