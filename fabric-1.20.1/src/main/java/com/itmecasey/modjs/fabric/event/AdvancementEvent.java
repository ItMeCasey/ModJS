package com.itmecasey.modjs.fabric.event;

import net.minecraft.advancements.Advancement;
import net.minecraft.world.entity.player.Player;

public final class AdvancementEvent {
    private AdvancementEvent() {
    }

    public static final class AdvancementEarnEvent {
        private final Player player;
        private final Advancement advancement;

        public AdvancementEarnEvent(Player player, Advancement advancement) {
            this.player = player;
            this.advancement = advancement;
        }

        public Player getEntity() { return player; }
        public Advancement getAdvancement() { return advancement; }
    }
}
