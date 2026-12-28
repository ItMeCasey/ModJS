package com.itmecasey.modjs.compat.jei;

import com.itmecasey.modjs.ResourceIds;
import com.itmecasey.modjs.client.RecipeViewerEventJS;
import com.itmecasey.modjs.event.EventGroups;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Connects {@code RecipeViewerEvents} to JEI. JEI discovers this class by its annotation, so it only loads when JEI is
 * installed; nothing else in ModJS refers to it.
 */
@JeiPlugin
public final class ModJSJeiPlugin implements IModPlugin {
    private static IJeiRuntime activeRuntime;

    /** The active optional viewer, or null while JEI is stopped. */
    public static IJeiRuntime runtime() { return activeRuntime; }

    @Override
    public void onRuntimeUnavailable() { activeRuntime = null; }

    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
        private final java.util.Map<String, ModJSMachineCategory> machineCategories = new java.util.LinkedHashMap<>();
    private static final ResourceLocation UID = ResourceIds.of("modjs", "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }


    @Override
    public void registerCategories(mezz.jei.api.registration.IRecipeCategoryRegistration registration) {
        machineCategories.clear();
        com.itmecasey.modjs.recipe.MachineRecipeViewer.byType().forEach((typeId, recipes) -> {
            ModJSMachineCategory category = new ModJSMachineCategory(typeId, registration.getJeiHelpers().getGuiHelper(), recipes);
            machineCategories.put(typeId, category);
            registration.addRecipeCategories(category);
        });
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        com.itmecasey.modjs.recipe.MachineRecipeViewer.byType().forEach((typeId, recipes) -> {
            ModJSMachineCategory category = machineCategories.get(typeId);
            if (category != null && !recipes.isEmpty()) {
                registration.addRecipes(category.getRecipeType(), recipes);
            }
        });

        if (!EventGroups.RECIPE_VIEWER.hasHandlers("addInformation") && !com.itmecasey.modjs.recipe.MachineRecipeViewer.hasAny()) {
            return;
        }
        RecipeViewerEventJS.AddInformation event = new RecipeViewerEventJS.AddInformation();
        EventGroups.RECIPE_VIEWER.post("addInformation", event);
        for (Map.Entry<String, List<String>> entry : event.info().entrySet()) {
            List<Item> items = resolve(entry.getKey());
            if (items.isEmpty()) {
                LOGGER.warn("RecipeViewerEvents.addInformation: nothing matches '{}'", entry.getKey());
                continue;
            }
            Component[] text = entry.getValue().stream().map(Component::literal).toArray(Component[]::new);
            List<ItemStack> stacks = items.stream().map(ItemStack::new).toList();
            registration.addIngredientInfo(stacks, VanillaTypes.ITEM_STACK, text);
            LOGGER.info("RecipeViewerEvents.addInformation: added a page for {} item(s) matching '{}'", stacks.size(), entry.getKey());
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        activeRuntime = runtime;
        com.itmecasey.modjs.unify.Unifier unifier = com.itmecasey.modjs.unify.Unifier.current();
        if (unifier.active()) {
            List<ItemStack> replaced = new ArrayList<>();
            unifier.groups().forEach(group -> group.members().forEach(member -> {
                ResourceLocation id = ResourceLocation.tryParse(member);
                if (id != null) {
                    BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> replaced.add(new ItemStack(item)));
                }
            }));
            if (!replaced.isEmpty()) {
                runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, replaced);
            }
        }
        if (EventGroups.RECIPE_VIEWER.hasHandlers("hideItems")) {
            RecipeViewerEventJS.HideItems event = new RecipeViewerEventJS.HideItems();
            EventGroups.RECIPE_VIEWER.post("hideItems", event);
            Set<Item> hidden = new LinkedHashSet<>();
            for (String selector : event.selectors()) {
                List<Item> matches = resolve(selector);
                if (matches.isEmpty()) {
                    LOGGER.warn("RecipeViewerEvents.hideItems: nothing matches '{}'", selector);
                }
                hidden.addAll(matches);
            }
            if (!hidden.isEmpty()) {
                List<ItemStack> stacks = hidden.stream().map(ItemStack::new).toList();
                runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
                LOGGER.info("RecipeViewerEvents.hideItems: hid {} item(s)", stacks.size());
            }
        }
        if (EventGroups.RECIPE_VIEWER.hasHandlers("hideCategories")) {
            RecipeViewerEventJS.HideCategories event = new RecipeViewerEventJS.HideCategories();
            EventGroups.RECIPE_VIEWER.post("hideCategories", event);
            IRecipeManager manager = runtime.getRecipeManager();
            Set<String> wanted = new LinkedHashSet<>();
            for (String id : event.ids()) wanted.add(switch (id) {
                case "minecraft:smelting" -> "minecraft:furnace";
                case "minecraft:campfire_cooking" -> "minecraft:campfire";
                case "minecraft:composting" -> "minecraft:compostable";
                default -> id;
            });
            List<IRecipeCategory<?>> categories = manager.createRecipeCategoryLookup().includeHidden().get().toList();
            for (IRecipeCategory<?> category : categories) {
                if (wanted.remove(category.getRecipeType().getUid().toString())) {
                    manager.hideRecipeCategory(category.getRecipeType());
                    LOGGER.info("RecipeViewerEvents.hideCategories: hid {}", category.getRecipeType().getUid());
                }
            }
            wanted.forEach(id -> LOGGER.warn("RecipeViewerEvents.hideCategories: no recipe category '{}'", id));
        }
        if (EventGroups.RECIPE_VIEWER.hasHandlers("hideRecipes")) {
            RecipeViewerEventJS.HideRecipes event = new RecipeViewerEventJS.HideRecipes();
            EventGroups.RECIPE_VIEWER.post("hideRecipes", event);
            IRecipeManager manager = runtime.getRecipeManager();
            List<IRecipeCategory<?>> categories = manager.createRecipeCategoryLookup().includeHidden().get().toList();
            for (Map.Entry<String, List<String>> entry : event.byCategory().entrySet()) {
                Set<String> wanted = new LinkedHashSet<>(entry.getValue());
                for (IRecipeCategory<?> category : categories) {
                    if (category.getRecipeType().getUid().toString().equals(entry.getKey())) {
                        hideMatchingRecipes(manager, category, wanted);
                    }
                }
                wanted.forEach(id -> LOGGER.warn("RecipeViewerEvents.hideRecipes: no recipe '{}' in '{}'", id, entry.getKey()));
            }
        }
    }

    
    private static <T> void hideMatchingRecipes(IRecipeManager manager, IRecipeCategory<T> category, Set<String> wanted) {
        List<T> toHide = new ArrayList<>();
        manager.createRecipeLookup(category.getRecipeType()).includeHidden().get().forEach(recipe -> {
            var id = category.getRegistryName(recipe);
            if (id != null && wanted.remove(id.toString())) {
                toHide.add(recipe);
            }
        });
        if (!toHide.isEmpty()) {
            manager.hideRecipes(category.getRecipeType(), toHide);
        }
    }

    /** Items for an id, a {@code #tag}, or an {@code @mod} selector. */
    private static List<Item> resolve(String selector) {
        List<Item> out = new ArrayList<>();
        if (selector.startsWith("#")) {
            ResourceLocation id = ResourceLocation.tryParse(selector.substring(1));
            if (id != null) {
                BuiltInRegistries.ITEM.getTag(TagKey.create(net.minecraft.core.registries.Registries.ITEM, id))
                    .ifPresent(tag -> tag.forEach(holder -> out.add(holder.value())));
            }
        } else if (selector.startsWith("@")) {
            String mod = selector.substring(1);
            BuiltInRegistries.ITEM.entrySet().forEach(entry -> {
                if (entry.getKey().location().getNamespace().equals(mod)) {
                    out.add(entry.getValue());
                }
            });
        } else {
            ResourceLocation id = ResourceLocation.tryParse(selector);
            if (id != null) {
                BuiltInRegistries.ITEM.getOptional(id).ifPresent(out::add);
            }
        }
        return out;
    }
}
