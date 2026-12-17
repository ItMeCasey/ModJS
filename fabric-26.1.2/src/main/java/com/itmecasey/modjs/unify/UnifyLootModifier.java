package com.itmecasey.modjs.unify;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.List;

/** Replaces non-canonical items in every loot drop (blocks, mobs, chests, fishing) with the canonical item, then runs the script loot changes. */
public final class UnifyLootModifier {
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
                    Identifier id = Identifier.tryParse(canonical);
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

    public static void register() {
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> apply(drops, context,
            table.unwrapKey().map(key -> key.identifier().toString()).orElse("minecraft:empty")));
    }
}
