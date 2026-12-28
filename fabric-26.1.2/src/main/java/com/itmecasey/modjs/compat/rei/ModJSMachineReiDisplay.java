package com.itmecasey.modjs.compat.rei;

import com.itmecasey.modjs.recipe.MachineRecipe;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Native REI display for a script-registered custom recipe type. */
public final class ModJSMachineReiDisplay implements Display {
    private final CategoryIdentifier<ModJSMachineReiDisplay> categoryId;
    private final MachineRecipe recipe;
    private final List<EntryIngredient> inputs = new ArrayList<>();
    private final List<EntryIngredient> outputs = new ArrayList<>();

    public ModJSMachineReiDisplay(CategoryIdentifier<ModJSMachineReiDisplay> categoryId, MachineRecipe recipe) {
        this.categoryId = categoryId;
        this.recipe = recipe;
        for (MachineRecipe.Input in : recipe.ingredients()) {
            inputs.add(resolveInput(in.token(), in.count()));
        }
        for (MachineRecipe.Output out : recipe.results()) {
            Item item = resolveSingle(out.id());
            if (item != null) {
                outputs.add(EntryIngredients.of(new ItemStack(item, Math.max(1, out.count()))));
            }
        }
    }

    public MachineRecipe recipe() {
        return recipe;
    }

    @Override
    public List<EntryIngredient> getInputEntries() {
        return inputs;
    }

    @Override
    public List<EntryIngredient> getOutputEntries() {
        return outputs;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return categoryId;
    }

    
    @Override
    public java.util.Optional<net.minecraft.resources.Identifier> getDisplayLocation() {
        return java.util.Optional.empty();
    }

    @Override
    public me.shedaniel.rei.api.common.display.DisplaySerializer<? extends me.shedaniel.rei.api.common.display.Display> getSerializer() {
        return null;
    }

    private static Item resolveSingle(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? null : BuiltInRegistries.ITEM.getOptional(parsed).orElse(null);
    }

    private static EntryIngredient resolveInput(String selector, int count) {
        int qty = Math.max(1, count);
        if (selector.startsWith("#")) {
            Identifier id = Identifier.tryParse(selector.substring(1));
            if (id != null) {
                List<ItemStack> stacks = new ArrayList<>();
                BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, id))
                    .ifPresent(tag -> tag.forEach(h -> stacks.add(new ItemStack(h.value(), qty))));
                return EntryIngredients.ofItemStacks(stacks);
            }
        }
        Item item = resolveSingle(selector);
        return item == null ? EntryIngredient.empty() : EntryIngredients.of(new ItemStack(item, qty));
    }
}
