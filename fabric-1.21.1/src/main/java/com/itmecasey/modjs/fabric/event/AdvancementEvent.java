package com.itmecasey.modjs.fabric.event;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.world.entity.player.Player;

public final class AdvancementEvent {
    private AdvancementEvent() {
    }

    public static final class AdvancementEarnEvent {
        private final Player player;
        private final AdvancementHolder advancement;

        public AdvancementEarnEvent(Player player, AdvancementHolder advancement) {
            this.player = player;
            this.advancement = advancement;
        }

        public Player getEntity() { return player; }
        public AdvancementHolder getAdvancement() { return advancement; }
    }
}
