package com.itmecasey.modjs.fabric.event;

import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

public final class ItemEntityPickupEvent {
    private ItemEntityPickupEvent() {
    }

    public static final class Pre {
        private final Player player;
        private final ItemEntity item;
        private TriState canPickup = TriState.DEFAULT;

        public Pre(Player player, ItemEntity item) {
            this.player = player;
            this.item = item;
        }

        public Player getPlayer() { return player; }
        public ItemEntity getItemEntity() { return item; }
        public TriState canPickup() { return canPickup; }
        public void setCanPickup(TriState state) { this.canPickup = state; }
    }
}
