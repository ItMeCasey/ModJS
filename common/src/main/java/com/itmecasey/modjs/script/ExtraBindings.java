package com.itmecasey.modjs.script;

import com.itmecasey.modjs.item.IngredientBinding;
import com.itmecasey.modjs.item.ItemBinding;
import com.itmecasey.modjs.persistent.JsonIOBinding;
import com.itmecasey.modjs.persistent.PersistentBinding;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Helper namespaces available to every script type, plus the hook platform modules use to add their own. */
public final class ExtraBindings {
    private static final List<BindingProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    private ExtraBindings() {
    }

    /** Registers a provider; platform modules call this once during mod construction. */
    public static void register(BindingProvider provider) {
        PROVIDERS.add(provider);
    }

    static void install(ScriptType type, Context cx, ScriptableObject scope) {
        ScriptableObject.putProperty(scope, "Item", Context.javaToJS(new ItemBinding(), scope));
        ScriptableObject.putProperty(scope, "Ingredient", Context.javaToJS(new IngredientBinding(), scope));
        ScriptableObject.putProperty(scope, "Color", Context.javaToJS(new ColorBinding(), scope));
        ScriptableObject.putProperty(scope, "Fluid", Context.javaToJS(new FluidBinding(), scope));
        ScriptableObject.putProperty(scope, "BlockStatePredicate", Context.javaToJS(new BlockStatePredicateBinding(), scope));
        ScriptableObject.putProperty(scope, "Platform", Context.javaToJS(new PlatformBinding(scope), scope));
        ScriptableObject.putProperty(scope, "SECOND", 1000);
        ScriptableObject.putProperty(scope, "MINUTE", 60_000);
        ScriptableObject.putProperty(scope, "HOUR", 3_600_000);
        ScriptableObject.putProperty(scope, "Keys", Context.javaToJS(new com.itmecasey.modjs.client.KeyCodes.Binding(), scope));
        ScriptableObject.putProperty(scope, "JsonIO", Context.javaToJS(new JsonIOBinding(), scope));
        if (type != ScriptType.CLIENT) {
            ScriptableObject.putProperty(scope, "Villagers", Context.javaToJS(new com.itmecasey.modjs.villager.VillagerBinding(), scope));
        }
        ScriptableObject.putProperty(scope, "Config", new com.itmecasey.modjs.config.ConfigBinding(scope));
        ScriptableObject.putProperty(scope, "Persistent", Context.javaToJS(new PersistentBinding(), scope));
        ScriptableObject.putProperty(scope, "Unify", Context.javaToJS(new com.itmecasey.modjs.unify.UnifyConfig.Binding(), scope));
        ScriptableObject.putProperty(scope, "Client", Context.javaToJS(new com.itmecasey.modjs.client.ScriptedScreens.Binding(), scope));
        if (type == ScriptType.CLIENT) {
            ScriptableObject.putProperty(scope, "Overlay", Context.javaToJS(new com.itmecasey.modjs.client.overlay.Overlay.Binding(), scope));
        }
        ClassGlobals.install(scope);
        for (BindingProvider provider : PROVIDERS) {
            provider.install(type, cx, scope);
        }
    }
}
