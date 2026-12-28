package com.itmecasey.modjs.recipe;

import com.itmecasey.modjs.registry.RecipeTypeBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates recipe viewer information pages (JEI, EMI, REI, BEI) for script-registered custom
 * recipe types ({@code StartupEvents.registry('recipe_type', ...)}) and their loaded recipes.
 */
public final class MachineRecipeViewer {
    private static final List<MachineRecipe> RECIPES = new ArrayList<>();

    private MachineRecipeViewer() {
    }

    /** Clears recorded custom machine recipes before a script reload. */
    public static synchronized void reset() {
        RECIPES.clear();
    }

    /** Records a custom machine recipe so recipe viewers can display its inputs, outputs and time. */
    public static synchronized void record(MachineRecipe recipe) {
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    /** Returns recorded custom machine recipes. */
    public static synchronized List<MachineRecipe> recipes() {
        return List.copyOf(RECIPES);
    }

    /**
     * Builds viewer information pages keyed by item selector (inputs and outputs), using the same
     * format {@code WorldRecipes.viewerInformation()} supplies to {@code RecipeViewerEvents.AddInformation}.
     */
    public static synchronized Map<String, List<String>> viewerInformation() {
        Map<String, List<String>> pages = new LinkedHashMap<>();
        for (MachineRecipe recipe : RECIPES) {
            RecipeTypeBuilderJS type = RegistryManager.recipeType(recipe.type());
            String title = type != null ? type.fullId() : recipe.type();
            String line = formatLine(title, recipe);
            for (MachineRecipe.Input input : recipe.ingredients()) {
                pages.computeIfAbsent(input.token(), k -> new ArrayList<>()).add(line);
            }
            for (MachineRecipe.Output output : recipe.results()) {
                pages.computeIfAbsent(output.id(), k -> new ArrayList<>()).add(line);
            }
        }
        return pages;
    }

    /** Formats a single readable line describing a custom machine recipe. */
    public static String formatLine(String typeId, MachineRecipe recipe) {
        StringBuilder sb = new StringBuilder(typeId).append(": ");
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            if (i > 0) {
                sb.append(" + ");
            }
            MachineRecipe.Input in = recipe.ingredients().get(i);
            if (in.count() > 1) {
                sb.append(in.count()).append("x ");
            }
            sb.append(in.token());
        }
        sb.append(" -> ");
        if (recipe.results().isEmpty()) {
            sb.append("(no output)");
        } else {
            for (int i = 0; i < recipe.results().size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                MachineRecipe.Output out = recipe.results().get(i);
                if (out.count() > 1) {
                    sb.append(out.count()).append("x ");
                }
                sb.append(out.id());
                if (out.chance() < 1.0) {
                    sb.append(" (").append((int) Math.round(out.chance() * 100.0)).append("%)");
                }
            }
        }
        if (recipe.time() > 0) {
            sb.append(" [").append(recipe.time()).append("t]");
        }
        return sb.toString();
    }
}
