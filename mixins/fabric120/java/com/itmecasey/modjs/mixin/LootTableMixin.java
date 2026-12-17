package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.unify.UnifyLootModifier;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Runs loot unification and the script loot changes on everything a loot table drops, where Forge and NeoForge run their loot modifiers. */
@Mixin(LootTable.class)
public abstract class LootTableMixin {
    @WrapMethod(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V")
    private void modjs$drops(LootContext context, Consumer<ItemStack> output, Operation<Void> original) {
        List<ItemStack> drops = new ArrayList<>();
        Consumer<ItemStack> collect = drops::add;
        original.call(context, collect);
        UnifyLootModifier.apply(drops, context, UnifyLootModifier.idOf((LootTable) (Object) this, context));
        drops.forEach(output);
    }
}
