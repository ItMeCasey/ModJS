package com.itmecasey.modjs.compat.viewer;

import com.itmecasey.modjs.client.RecipeViewerEventJS;
import com.itmecasey.modjs.event.EventGroups;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import java.util.*;

/** Shared item selectors and script callbacks for optional recipe viewers. */
public final class ViewerItems {
    private ViewerItems() {}

    public static Set<Item> hiddenItems() {
        RecipeViewerEventJS.HideItems event = new RecipeViewerEventJS.HideItems();
        EventGroups.RECIPE_VIEWER.post("hideItems", event);
        Set<Item> hidden = new LinkedHashSet<>();
        event.selectors().forEach(selector -> hidden.addAll(resolve(selector)));
        com.itmecasey.modjs.unify.Unifier.current().groups().forEach(group ->
            group.members().forEach(member -> hidden.addAll(resolve(member))));
        return hidden;
    }

    public static Map<String, List<String>> information() {
        RecipeViewerEventJS.AddInformation event = new RecipeViewerEventJS.AddInformation();
        EventGroups.RECIPE_VIEWER.post("addInformation", event);
        return event.info();
    }

    public static Set<String> hiddenCategories() {
        RecipeViewerEventJS.HideCategories event = new RecipeViewerEventJS.HideCategories();
        EventGroups.RECIPE_VIEWER.post("hideCategories", event);
        return new LinkedHashSet<>(event.ids());
    }

    public static Map<String, Set<String>> hiddenRecipes() {
        RecipeViewerEventJS.HideRecipes event = new RecipeViewerEventJS.HideRecipes();
        EventGroups.RECIPE_VIEWER.post("hideRecipes", event);
        Map<String, Set<String>> out = new LinkedHashMap<>();
        event.byCategory().forEach((cat, ids) -> out.put(cat, new LinkedHashSet<>(ids)));
        return out;
    }
    /** Items for an id, a {@code #tag}, or an {@code @mod} selector. */
    public static List<Item> resolve(String selector) {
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
