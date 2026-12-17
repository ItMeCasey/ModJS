package com.itmecasey.modjs.game;

import com.itmecasey.modjs.block.ScriptBlockEntityJS;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Script-friendly view of a block entity (chest, furnace, barrel, sign...). Exposes ids and counts instead of Minecraft
 * objects, so scripts never touch the engine classes directly.
 */
public final class BlockEntityJS {
    private final Level level;
    private final BlockPos pos;
    private final BlockEntity entity;

    private BlockEntityJS(Level level, BlockPos pos, BlockEntity entity) {
        this.level = level;
        this.pos = pos;
        this.entity = entity;
    }

    /** The block entity at a position, or null if the block has none. */
    public static BlockEntityJS at(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        return entity == null ? null : new BlockEntityJS(level, pos, entity);
    }

    /** Type id such as {@code minecraft:chest}. */
    public String getId() {
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType());
        return key == null ? "unknown" : key.toString();
    }

    public String getBlockId() {
        return BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).toString();
    }

    public int getX() {
        return pos.getX();
    }

    public int getY() {
        return pos.getY();
    }

    public int getZ() {
        return pos.getZ();
    }

    /** True for chests, barrels, furnaces, hoppers and other block entities with item slots. */
    public boolean hasInventory() {
        return entity instanceof Container;
    }

    /** Number of item slots, or 0 without an inventory. */
    public int getSize() {
        return entity instanceof Container container ? container.getContainerSize() : 0;
    }

    /** Item id in a slot ({@code minecraft:air} when empty). */
    public String getItemId(int slot) {
        return BuiltInRegistries.ITEM.getKey(stack(slot).getItem()).toString();
    }

    public int getCount(int slot) {
        return stack(slot).getCount();
    }

    /** Puts {@code count} of an item in a slot, replacing what was there. */
    public void setItem(int slot, String itemId, int count) {
        Container container = container();
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            throw new IllegalArgumentException("Unknown item '" + itemId + "'");
        }
        container.setItem(checkSlot(container, slot), new ItemStack(item, count));
        entity.setChanged();
    }

    public void clearSlot(int slot) {
        Container container = container();
        container.setItem(checkSlot(container, slot), ItemStack.EMPTY);
        entity.setChanged();
    }

    /** Every non-empty slot as {@code {slot, id, count}}. */
    public List<java.util.Map<String, Object>> getItems() {
        List<java.util.Map<String, Object>> out = new ArrayList<>();
        for (int slot = 0; slot < getSize(); slot++) {
            ItemStack stack = stack(slot);
            if (!stack.isEmpty()) {
                java.util.Map<String, Object> row = new java.util.LinkedHashMap<>();
                row.put("slot", slot);
                row.put("id", getItemId(slot));
                row.put("count", stack.getCount());
                out.add(row);
            }
        }
        return out;
    }

    /**
     * Puts items into the first slots that take them and returns how many did not fit. Works on any block entity with slots; a
     * scripted block uses its own stack limit.
     */
    public int insert(String itemId, int count) {
        if (entity instanceof ScriptBlockEntityJS scripted) {
            return scripted.insert(itemId, count);
        }
        Container container = container();
        ResourceLocation id = ResourceLocation.tryParse(itemId.contains(":") ? itemId : "minecraft:" + itemId);
        Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            throw new IllegalArgumentException("Unknown item '" + itemId + "'");
        }
        int left = Math.max(0, count);
        for (int slot = 0; slot < container.getContainerSize() && left > 0; slot++) {
            ItemStack stack = container.getItem(slot);
            int room = Math.min(container.getMaxStackSize(), new ItemStack(item).getMaxStackSize());
            if (stack.isEmpty()) {
                int put = Math.min(room, left);
                container.setItem(slot, new ItemStack(item, put));
                left -= put;
            } else if (stack.is(item) && stack.getCount() < room) {
                int put = Math.min(room - stack.getCount(), left);
                stack.grow(put);
                left -= put;
            }
        }
        if (left != count) {
            entity.setChanged();
        }
        return left;
    }

    /** The way a scripted block with an {@code orientable} model faces, or null. */
    public String getFacing() {
        return entity instanceof ScriptBlockEntityJS scripted ? scripted.getFacing() : null;
    }

    /** True when this is a scripted block's entity, which has saved data and named values. */
    public boolean isScripted() {
        return entity instanceof ScriptBlockEntityJS;
    }

    /** A saved, synced value of a scripted block ({@code null} when unset or when this is not a scripted block). */
    public Object getData(String key) {
        return entity instanceof ScriptBlockEntityJS scripted ? scripted.getData(key) : null;
    }

    /** Sets (or with null removes) a saved, synced value on a scripted block. */
    public void setData(String key, Object value) {
        scripted().setData(key, value);
    }

    /** Reads a value a scripted block declared in {@code inventory({ values: [...] })}. */
    public int getValue(String name) {
        return scripted().getValue(name);
    }

    public void setValue(String name, int value) {
        scripted().setValue(name, value);
    }

    private ScriptBlockEntityJS scripted() {
        if (!(entity instanceof ScriptBlockEntityJS scripted)) {
            throw new IllegalStateException(getId() + " is not a scripted block");
        }
        return scripted;
    }

    /** The full saved data as SNBT text, for reading custom names, lock codes, sign text and similar. */
    public String getNbt() {
        return entity.saveWithFullMetadata(level.registryAccess()).toString();
    }

    BlockEntity entity() {
        return entity;
    }

    Level level() {
        return level;
    }

    BlockPos pos() {
        return pos;
    }

    private Container container() {
        if (!(entity instanceof Container container)) {
            throw new IllegalStateException(getId() + " has no inventory");
        }
        return container;
    }

    private static int checkSlot(Container container, int slot) {
        if (slot < 0 || slot >= container.getContainerSize()) {
            throw new IllegalArgumentException("Slot " + slot + " is out of range 0-" + (container.getContainerSize() - 1));
        }
        return slot;
    }

    private ItemStack stack(int slot) {
        Container container = container();
        return container.getItem(checkSlot(container, slot));
    }
}
