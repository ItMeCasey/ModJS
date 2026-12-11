package com.itmecasey.modjs.recipe;

import com.itmecasey.modjs.item.ItemRef;
import com.itmecasey.modjs.json.JsonUtil;
import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;

import java.util.ArrayList;
import java.util.List;

/**
 * The script side of recipe types: {@code Utils.findRecipe(type, items)} and {@code Utils.recipesOfType(type)}. The loader
 * module supplies a {@link Source} that reads the running server's recipes; matching and the script objects are built here.
 */
public final class MachineRecipeScripts {
    /** Where recipes come from while a world is loaded. */
    public interface Source {
        /** Every loaded recipe of a recipe type (full id), in any order. */
        List<MachineMatcher.Entry> recipes(String type);

        /** Tag membership as the running game has it. */
        MachineMatcher.TagResolver tags();
    }

    private static volatile Source source;

    private MachineRecipeScripts() {
    }

    public static void setSource(Source newSource) {
        source = newSource;
    }

    private static String checkedType(String type) {
        String full = type == null ? "" : type.contains(":") ? type : "modjs:" + type;
        if (RegistryManager.recipeType(full) == null) {
            throw new IllegalArgumentException("Unknown recipe type '" + type + "'; register it with StartupEvents.registry('recipe_type', ...)");
        }
        return full;
    }

    /** The best matching recipe as a script object, or null. */
    public static Object find(String type, Object items) {
        String full = checkedType(type);
        Source current = source;
        if (current == null) {
            return null;
        }
        MachineMatcher.Entry found = MachineMatcher.find(current.recipes(full), parseOffered(items), current.tags());
        if (found == null) {
            return null;
        }
        Context cx = Context.getCurrentContext();
        return toScript(found, cx, scope());
    }

    /** Every recipe of the type as a real script array. */
    public static Object recipesOfType(String type) {
        String full = checkedType(type);
        Source current = source;
        List<MachineMatcher.Entry> entries = current == null ? new ArrayList<>() : new ArrayList<>(current.recipes(full));
        entries.sort(java.util.Comparator.comparing(MachineMatcher.Entry::id));
        Context cx = Context.getCurrentContext();
        Scriptable scope = scope();
        Object[] rows = new Object[entries.size()];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = toScript(entries.get(i), cx, scope);
        }
        return cx.newArray(scope, rows);
    }

    private static Scriptable scope() {
        return ScriptManager.of(ScriptType.SERVER).scope();
    }

    /** The items a machine offers: a list of {@code "id"}, {@code "id*4"}, {@code {id, count}} (empty entries are skipped), or one of those. */
    public static List<MachineMatcher.Stack> parseOffered(Object items) {
        List<MachineMatcher.Stack> out = new ArrayList<>();
        for (Object entry : RecipeJson.asList(items)) {
            Object value = JsonUtil.unwrap(entry);
            if (value == null || value instanceof Undefined) {
                continue;
            }
            if (value instanceof ItemRef ref) {
                out.add(new MachineMatcher.Stack(ref.id(), ref.count()));
                continue;
            }
            String text = JsonUtil.asString(value);
            if (text != null) {
                MachineMatcher.Stack stack = MachineMatcher.parseStack(text);
                if (stack != null) {
                    out.add(stack);
                }
                continue;
            }
            Object id = JsonUtil.property(value, "id");
            if (id == null) {
                id = JsonUtil.property(value, "item");
            }
            String idText = JsonUtil.asString(id);
            if (idText == null) {
                throw new IllegalArgumentException("Not an item: " + value);
            }
            if (idText.isBlank()) {
                continue;
            }
            Object count = JsonUtil.property(value, "count");
            out.add(new MachineMatcher.Stack(MachineRecipe.normalizeId(idText, "item id"), count instanceof Number n ? n.intValue() : 1));
        }
        return out;
    }

    /** {@code {id, type, time, ingredients: [{id|tag, count}], results: [{id, count, chance}], data}} as plain script values. */
    public static Scriptable toScript(MachineMatcher.Entry entry, Context cx, Scriptable scope) {
        MachineRecipe recipe = entry.recipe();
        Scriptable out = cx.newObject(scope);
        ScriptableObject.putProperty(out, "id", entry.id());
        ScriptableObject.putProperty(out, "type", recipe.type());
        ScriptableObject.putProperty(out, "time", (double) recipe.time());
        Object[] inputs = new Object[recipe.ingredients().size()];
        for (int i = 0; i < inputs.length; i++) {
            MachineRecipe.Input input = recipe.ingredients().get(i);
            Scriptable row = cx.newObject(scope);
            if (input.isTag()) {
                ScriptableObject.putProperty(row, "tag", input.tag());
            } else {
                ScriptableObject.putProperty(row, "id", input.item());
            }
            ScriptableObject.putProperty(row, "count", (double) input.count());
            inputs[i] = row;
        }
        ScriptableObject.putProperty(out, "ingredients", cx.newArray(scope, inputs));
        Object[] outputs = new Object[recipe.results().size()];
        for (int i = 0; i < outputs.length; i++) {
            MachineRecipe.Output output = recipe.results().get(i);
            Scriptable row = cx.newObject(scope);
            ScriptableObject.putProperty(row, "id", output.id());
            ScriptableObject.putProperty(row, "count", (double) output.count());
            ScriptableObject.putProperty(row, "chance", output.chance());
            outputs[i] = row;
        }
        ScriptableObject.putProperty(out, "results", cx.newArray(scope, outputs));
        ScriptableObject.putProperty(out, "data", data(recipe, cx, scope));
        return out;
    }

    private static Object data(MachineRecipe recipe, Context cx, Scriptable scope) {
        Object parsed = org.mozilla.javascript.NativeJSON.parse(cx, scope, recipe.data().toString(), (c, s, thisObj, args) -> args[1]);
        return parsed;
    }
}
