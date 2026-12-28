package com.itmecasey.modjs.compat.emi;

import com.itmecasey.modjs.recipe.MachineRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/** Native graphical EMI recipe card for a script-registered custom recipe type. */
public final class ModJSMachineEmiRecipe implements EmiRecipe {
    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final MachineRecipe recipe;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final List<EmiStack> outputs = new ArrayList<>();

    public ModJSMachineEmiRecipe(EmiRecipeCategory category, ResourceLocation id, MachineRecipe recipe) {
        this.category = category;
        this.id = id;
        this.recipe = recipe;
        for (MachineRecipe.Input in : recipe.ingredients()) {
            inputs.add(resolveInput(in.token(), in.count()));
        }
        for (MachineRecipe.Output out : recipe.results()) {
            Item item = resolveSingle(out.id());
            if (item != null) {
                EmiStack stack = EmiStack.of(new ItemStack(item, Math.max(1, out.count())));
                if (out.chance() < 1.0) {
                    stack.setChance((float) out.chance());
                }
                outputs.add(stack);
            }
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 152;
    }

    @Override
    public int getDisplayHeight() {
        return 46;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int i = 0; i < inputs.size() && i < 6; i++) {
            widgets.addSlot(inputs.get(i), 4 + (i % 3) * 18, 4 + (i / 3) * 18);
        }
        widgets.addFillingArrow(62, 14, Math.max(20, recipe.time()) * 50);
        if (recipe.time() > 0) {
            widgets.addText(Component.literal(recipe.time() + "t"), 64, 34, 0xFF666666, false);
        }
        for (int i = 0; i < outputs.size() && i < 6; i++) {
            widgets.addSlot(outputs.get(i), 92 + (i % 3) * 18, 4 + (i / 3) * 18).recipeContext(this);
        }
    }

    private static Item resolveSingle(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? null : BuiltInRegistries.ITEM.getOptional(parsed).orElse(null);
    }

    private static EmiIngredient resolveInput(String selector, int count) {
        int qty = Math.max(1, count);
        if (selector.startsWith("#")) {
            ResourceLocation id = ResourceLocation.tryParse(selector.substring(1));
            if (id != null) {
                return EmiIngredient.of(TagKey.create(Registries.ITEM, id), qty);
            }
        }
        Item item = resolveSingle(selector);
        return item == null ? EmiStack.EMPTY : EmiStack.of(new ItemStack(item, qty));
    }
}
