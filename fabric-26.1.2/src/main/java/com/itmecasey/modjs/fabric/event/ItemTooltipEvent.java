package com.itmecasey.modjs.fabric.event;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ItemTooltipEvent {
    private final ItemStack stack;
    private final List<Component> lines;

    public ItemTooltipEvent(ItemStack stack, List<Component> lines) {
        this.stack = stack;
        this.lines = lines;
    }

    public ItemStack getItemStack() { return stack; }
    public List<Component> getToolTip() { return lines; }
}
