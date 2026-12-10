package com.itmecasey.modjs.game;

import com.itmecasey.modjs.loot.LootDropsEventJS;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Lets {@code ServerEvents.lootDrops} scripts change the items of every loot roll; called from the global loot modifier. */
public final class ScriptLoot {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("modjs");

    private ScriptLoot() {
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!LootDropsEventJS.wanted()) {
            return loot;
        }
        try {
            Entity entity = param(context, LootContextParams.THIS_ENTITY);
            BlockState state = param(context, LootContextParams.BLOCK_STATE);
            Object tool = param(context, LootContextParams.TOOL);
            String toolId = tool instanceof ItemStack stack && !stack.isEmpty() ? id(stack) : "";
            List<LootDropsEventJS.Drop> drops = new ArrayList<>();
            for (ItemStack stack : loot) {
                drops.add(new LootDropsEventJS.Drop(id(stack), stack.getCount(), stack));
            }
            LootDropsEventJS event = LootDropsEventJS.run(context.getQueriedLootTableId().toString(),
                state == null ? "" : BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(),
                entity == null ? "" : BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), toolId, drops);
            if (!event.changed()) {
                return loot;
            }
            ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
            for (LootDropsEventJS.Drop drop : event.drops()) {
                ItemStack base = drop.stack() instanceof ItemStack original ? original : null;
                if (base == null) {
                    ResourceLocation location = ResourceLocation.tryParse(drop.getId());
                    Item item = location == null ? null : BuiltInRegistries.ITEM.getOptional(location).orElse(null);
                    if (item == null) {
                        LOGGER.warn("[lootDrops] unknown item '{}' was left out", drop.getId());
                        continue;
                    }
                    base = new ItemStack(item, 1);
                }
                int remaining = drop.getCount();
                int stackSize = Math.max(1, base.getMaxStackSize());
                boolean first = true;
                while (remaining > 0) {
                    ItemStack piece = first && drop.stack() == base ? base : base.copy();
                    first = false;
                    piece.setCount(Math.min(remaining, stackSize));
                    remaining -= piece.getCount();
                    result.add(piece);
                }
            }
            return result;
        } catch (RuntimeException e) {
            LOGGER.error("[lootDrops] failed, the loot is left as it was", e);
            return loot;
        }
    }

    private static <T> T param(LootContext context, net.minecraft.world.level.storage.loot.parameters.LootContextParam<T> key) {
        return context.getParamOrNull(key);
    }
}
