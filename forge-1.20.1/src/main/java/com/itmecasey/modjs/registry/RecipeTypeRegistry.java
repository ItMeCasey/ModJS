package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** Registers the recipe types scripts declared, each with a data-driven serializer under the same id. Runs from {@link ContentRegistry#register}. */
final class RecipeTypeRegistry {
    private static final NsRegisters<RecipeType<?>> TYPES = new NsRegisters<>(ns -> DeferredRegister.create(Registries.RECIPE_TYPE, ns));
    private static final NsRegisters<RecipeSerializer<?>> SERIALIZERS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.RECIPE_SERIALIZER, ns));

    private static final java.util.Map<String, ScriptMachineRecipe.Kind> KINDS = new java.util.HashMap<>();

    private RecipeTypeRegistry() {
    }

    /** The registered kind of a script recipe type (full id), or null. */
    static ScriptMachineRecipe.Kind kind(String fullId) {
        return KINDS.get(fullId);
    }

    static void register(IEventBus bus) {
        MachineRecipeSource.install();
        for (RecipeTypeBuilderJS builder : RegistryManager.recipeTypes()) {
            ScriptMachineRecipe.Kind kind = new ScriptMachineRecipe.Kind(builder);
            KINDS.put(kind.id(), kind);
            TYPES.register(builder.namespace(), builder.id(), kind::type);
            SERIALIZERS.register(builder.namespace(), builder.id(), kind::serializer);
        }
        TYPES.registerAll(r -> r.register(bus));
        SERIALIZERS.registerAll(r -> r.register(bus));
    }
}
