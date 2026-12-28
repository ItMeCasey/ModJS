package com.itmecasey.modjs.compat.rei;

import com.itmecasey.modjs.recipe.MachineRecipe;
import com.itmecasey.modjs.recipe.MachineRecipeViewer;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Native graphical REI category for a script-registered custom recipe type. */
public final class ModJSMachineReiCategory implements DisplayCategory<ModJSMachineReiDisplay> {
    private final CategoryIdentifier<ModJSMachineReiDisplay> categoryId;
    private final Component title;
    private final Renderer icon;

    public ModJSMachineReiCategory(String typeId, List<MachineRecipe> sampleRecipes) {
        ResourceLocation id = ResourceLocation.tryParse(typeId);
        if (id == null) {
            id = com.itmecasey.modjs.compat.ResourceIds.of("modjs", "custom_machine");
        }
        this.categoryId = CategoryIdentifier.of(id);
        this.title = Component.literal(MachineRecipeViewer.displayName(typeId));
        ItemStack iconStack = new ItemStack(Items.CRAFTING_TABLE);
        String customIcon = MachineRecipeViewer.icon(typeId);
        ResourceLocation customIconId = customIcon != null ? ResourceLocation.tryParse(customIcon) : null;
        Item customIconItem = customIconId != null ? BuiltInRegistries.ITEM.getOptional(customIconId).orElse(null) : null;
        if (customIconItem != null) {
            iconStack = new ItemStack(customIconItem);
        } else if (sampleRecipes != null) {
            for (MachineRecipe r : sampleRecipes) {
                if (!r.results().isEmpty()) {
                    ResourceLocation outId = ResourceLocation.tryParse(r.results().get(0).id());
                    if (outId != null) {
                        Item item = BuiltInRegistries.ITEM.getOptional(outId).orElse(null);
                        if (item != null) {
                            iconStack = new ItemStack(item);
                            break;
                        }
                    }
                }
            }
        }
        this.icon = EntryStacks.of(iconStack);
    }

    @Override
    public CategoryIdentifier<? extends ModJSMachineReiDisplay> getCategoryIdentifier() {
        return categoryId;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public Renderer getIcon() {
        return icon;
    }

    @Override
    public int getDisplayWidth(ModJSMachineReiDisplay display) {
        return 156;
    }

    @Override
    public int getDisplayHeight() {
        return 54;
    }

    @Override
    public List<Widget> setupDisplay(ModJSMachineReiDisplay display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        int x0 = bounds.x + 6;
        int y0 = bounds.y + 8;
        var inputs = display.getInputEntries();
        for (int i = 0; i < inputs.size() && i < 6; i++) {
            widgets.add(Widgets.createSlot(new Point(x0 + (i % 3) * 18, y0 + (i / 3) * 18))
                .entries(inputs.get(i)).markInput());
        }
        widgets.add(Widgets.createArrow(new Point(x0 + 60, y0 + 10)));
        if (display.recipe().time() > 0) {
            widgets.add(Widgets.createLabel(new Point(x0 + 72, y0 + 30),
                Component.literal(display.recipe().time() + "t")).noShadow().color(0xFF555555));
        }
        var outputs = display.getOutputEntries();
        for (int i = 0; i < outputs.size() && i < 6; i++) {
            widgets.add(Widgets.createSlot(new Point(x0 + 90 + (i % 3) * 18, y0 + (i / 3) * 18))
                .entries(outputs.get(i)).markOutput());
        }
        return widgets;
    }
}
