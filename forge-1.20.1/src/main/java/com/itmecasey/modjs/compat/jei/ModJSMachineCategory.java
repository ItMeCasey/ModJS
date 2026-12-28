package com.itmecasey.modjs.compat.jei;

import com.itmecasey.modjs.recipe.MachineRecipe;
import com.itmecasey.modjs.recipe.MachineRecipeViewer;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Native graphical JEI category for a script-registered custom recipe type. */
public final class ModJSMachineCategory implements IRecipeCategory<MachineRecipe> {
    public static final int WIDTH = 152;
    public static final int HEIGHT = 54;

    private final RecipeType<MachineRecipe> recipeType;
    private final Component title;
    private final IDrawable icon;

    public ModJSMachineCategory(String typeId, IGuiHelper guiHelper, List<MachineRecipe> sampleRecipes) {
        ResourceLocation uid = ResourceLocation.tryParse(typeId);
        if (uid == null) {
            uid = com.itmecasey.modjs.compat.ResourceIds.of("modjs", "custom_machine");
        }
        this.recipeType = RecipeType.create(uid.getNamespace(), uid.getPath(), MachineRecipe.class);
        this.title = Component.literal(MachineRecipeViewer.displayName(typeId));
        ItemStack iconStack = new ItemStack(Items.CRAFTING_TABLE);
        String customIcon = MachineRecipeViewer.icon(typeId);
        Item customIconItem = customIcon != null ? resolveSingle(customIcon) : null;
        if (customIconItem != null) {
            iconStack = new ItemStack(customIconItem);
        } else if (sampleRecipes != null) {
            for (MachineRecipe r : sampleRecipes) {
                if (!r.results().isEmpty()) {
                    Item item = resolveSingle(r.results().get(0).id());
                    if (item != null) {
                        iconStack = new ItemStack(item);
                        break;
                    }
                }
            }
        }
        this.icon = guiHelper.createDrawableItemStack(iconStack);
    }

    @Override
    public RecipeType<MachineRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MachineRecipe recipe, IFocusGroup focuses) {
        int inX = 4;
        int inY = 6;
        for (int i = 0; i < recipe.ingredients().size() && i < 6; i++) {
            MachineRecipe.Input input = recipe.ingredients().get(i);
            int col = i % 3;
            int row = i / 3;
            IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT, inX + col * 18, inY + row * 18);
            List<ItemStack> stacks = resolveStacks(input.token(), input.count());
            if (!stacks.isEmpty()) {
                slot.addIngredients(VanillaTypes.ITEM_STACK, stacks);
            }
        }
        int outX = 94;
        int outY = 6;
        for (int i = 0; i < recipe.results().size() && i < 6; i++) {
            MachineRecipe.Output output = recipe.results().get(i);
            int col = i % 3;
            int row = i / 3;
            IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.OUTPUT, outX + col * 18, outY + row * 18);
            Item item = resolveSingle(output.id());
            if (item != null) {
                slot.addIngredient(VanillaTypes.ITEM_STACK, new ItemStack(item, Math.max(1, output.count())));
                if (output.chance() < 1.0) {
                    int pct = (int) Math.round(output.chance() * 100.0);
                    slot.addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.literal("Chance: " + pct + "%")));
                }
            }
        }
    }

    @Override
    public void draw(MachineRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                int sx = 4 + col * 18;
                int sy = 6 + row * 18;
                graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF8B8B8B);
                graphics.fill(sx, sy, sx + 16, sy + 16, 0xFFC6C6C6);
                int ox = 94 + col * 18;
                graphics.fill(ox - 1, sy - 1, ox + 17, sy + 17, 0xFF8B8B8B);
                graphics.fill(ox, sy, ox + 16, sy + 16, 0xFFC6C6C6);
            }
        }
        Font font = Minecraft.getInstance().font;
        int arrowX = 68;
        graphics.drawString(font, "->", arrowX, 19, 0xFF555555, false);
        if (recipe.time() > 0) {
            String timeText = recipe.time() + "t";
            graphics.drawString(font, timeText, arrowX - 4, 30, 0xFF777777, false);
        }
    }

    private static Item resolveSingle(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? null : BuiltInRegistries.ITEM.getOptional(parsed).orElse(null);
    }

    private static List<ItemStack> resolveStacks(String selector, int count) {
        List<ItemStack> out = new ArrayList<>();
        int qty = Math.max(1, count);
        if (selector.startsWith("#")) {
            ResourceLocation id = ResourceLocation.tryParse(selector.substring(1));
            if (id != null) {
                BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, id))
                    .ifPresent(tag -> tag.forEach(holder -> out.add(new ItemStack(holder.value(), qty))));
            }
        } else {
            Item item = resolveSingle(selector);
            if (item != null) {
                out.add(new ItemStack(item, qty));
            }
        }
        return out;
    }
}
