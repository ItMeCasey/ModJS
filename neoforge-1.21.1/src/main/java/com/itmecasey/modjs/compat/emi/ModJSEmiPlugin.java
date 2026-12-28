package com.itmecasey.modjs.compat.emi;

import com.itmecasey.modjs.compat.viewer.ViewerItems;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.List;

/** EMI discovers this adapter only when EMI is installed. */
@EmiEntrypoint
public final class ModJSEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        var hidden = ViewerItems.hiddenItems();
        registry.removeEmiStacks(stack -> hidden.contains(stack.getItemStack().getItem()));
        int index = 0;
        for (var info : ViewerItems.information().entrySet()) {
            List<EmiIngredient> stacks = new ArrayList<>();
            ViewerItems.resolve(info.getKey()).forEach(item -> stacks.add(EmiStack.of(item)));
            if (!stacks.isEmpty()) registry.addRecipe(new EmiInfoRecipe(stacks,
                info.getValue().stream().<Component>map(Component::literal).toList(),
                ResourceLocation.fromNamespaceAndPath("modjs", "information/" + index++)));
        }
        var categories = ViewerItems.hiddenCategories();
        registry.removeRecipes(recipe -> categories.contains(recipe.getCategory().getId().toString()));
        var hiddenRecipes = ViewerItems.hiddenRecipes();
        if (!hiddenRecipes.isEmpty()) {
            registry.removeRecipes(recipe -> {
                var ids = hiddenRecipes.get(recipe.getCategory().getId().toString());
                return ids != null && recipe.getId() != null && ids.contains(recipe.getId().toString());
            });
        }
    
        com.itmecasey.modjs.recipe.MachineRecipeViewer.byType().forEach((typeId, recipes) -> {
            ResourceLocation catId = ResourceLocation.tryParse(typeId);
            if (catId == null) {
                return;
            }
            dev.emi.emi.api.stack.EmiStack icon = dev.emi.emi.api.stack.EmiStack.of(net.minecraft.world.item.Items.CRAFTING_TABLE);
            boolean hasCustomIcon = false;
            String customIcon = com.itmecasey.modjs.recipe.MachineRecipeViewer.icon(typeId);
            if (customIcon != null) {
                var cId = ResourceLocation.tryParse(customIcon);
                if (cId != null) {
                    var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(cId).orElse(null);
                    if (item != null) {
                        icon = dev.emi.emi.api.stack.EmiStack.of(item);
                        hasCustomIcon = true;
                    }
                }
            }
            if (!hasCustomIcon) for (com.itmecasey.modjs.recipe.MachineRecipe r : recipes) {
                if (!r.results().isEmpty()) {
                    ResourceLocation outId = ResourceLocation.tryParse(r.results().get(0).id());
                    if (outId != null) {
                        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(outId).orElse(null);
                        if (item != null) {
                            icon = dev.emi.emi.api.stack.EmiStack.of(item);
                            break;
                        }
                    }
                }
            }
            dev.emi.emi.api.recipe.EmiRecipeCategory cat = new dev.emi.emi.api.recipe.EmiRecipeCategory(catId, icon) {
                @Override
                public Component getName() {
                    return Component.literal(com.itmecasey.modjs.recipe.MachineRecipeViewer.displayName(typeId));
                }
            };
            registry.addCategory(cat);
            int idx = 0;
            for (com.itmecasey.modjs.recipe.MachineRecipe r : recipes) {
                ResourceLocation rId = ResourceLocation.fromNamespaceAndPath("modjs",
                    "machine/" + catId.getNamespace() + "/" + catId.getPath() + "/" + idx++);
                registry.addRecipe(new ModJSMachineEmiRecipe(cat, rId, r));
            }
        });
    }
}
