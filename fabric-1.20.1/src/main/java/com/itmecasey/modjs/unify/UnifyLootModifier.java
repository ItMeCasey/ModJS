package com.itmecasey.modjs.unify;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.List;

/** Replaces non-canonical items in every loot drop (blocks, mobs, chests, fishing) with the canonical item, then runs the script loot changes. */
public final class UnifyLootModifier {
    /** Loaded tables do not know their own id on this version. Weak keys, so a reload lets the old tables go. */
    private static final java.util.Map<net.minecraft.world.level.storage.loot.LootTable, String> IDS = new java.util.WeakHashMap<>();

    private UnifyLootModifier() {
    }

    /** Changes a list of drops in place. */
    public static void apply(List<ItemStack> drops, LootContext context, String tableId) {
        ObjectArrayList<ItemStack> loot = new ObjectArrayList<>(drops);
        Unifier unifier = Unifier.current();
        if (unifier.active()) {
            for (int i = 0; i < loot.size(); i++) {
                ItemStack stack = loot.get(i);
                String canonical = unifier.canonicalFor(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                if (canonical != null) {
                    ResourceLocation id = ResourceLocation.tryParse(canonical);
                    Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                    if (item != null) {
                        loot.set(i, new ItemStack(item, stack.getCount()));
                    }
                }
            }
        }
        ObjectArrayList<ItemStack> result = com.itmecasey.modjs.game.ScriptLoot.apply(loot, context, tableId);
        drops.clear();
        drops.addAll(result);
    }

    /** The id of a loaded loot table, for the script event. Called by the loot table mixin. */
    public static String idOf(net.minecraft.world.level.storage.loot.LootTable table, LootContext context) {
        net.minecraft.world.level.storage.loot.LootDataManager tables = context.getLevel().getServer().getLootData();
        synchronized (IDS) {
            String known = IDS.get(table);
            if (known != null) {
                return known;
            }
            for (net.minecraft.resources.ResourceLocation id : tables.getKeys(net.minecraft.world.level.storage.loot.LootDataType.TABLE)) {
                IDS.put(tables.getLootTable(id), id.toString());
            }
            return IDS.getOrDefault(table, "minecraft:empty");
        }
    }
}
