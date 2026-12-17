package com.itmecasey.modjs.fabric.event;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class PlayerContainerEvent {
    private final Player player;
    private final AbstractContainerMenu container;

    protected PlayerContainerEvent(Player player, AbstractContainerMenu container) {
        this.player = player;
        this.container = container;
    }

    public Player getEntity() { return player; }
    public AbstractContainerMenu getContainer() { return container; }

    public static final class Open extends PlayerContainerEvent {
        public Open(Player player, AbstractContainerMenu container) { super(player, container); }
    }

    public static final class Close extends PlayerContainerEvent {
        public Close(Player player, AbstractContainerMenu container) { super(player, container); }
    }
}
