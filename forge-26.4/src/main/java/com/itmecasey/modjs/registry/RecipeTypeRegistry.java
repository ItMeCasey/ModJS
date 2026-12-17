package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;

/** Registers the recipe types scripts declared, each with a data-driven serializer under the same id. Runs from {@link ContentRegistry#register}. */
final class RecipeTypeRegistry {
    private static final NsRegisters<RecipeType<?>> TYPES = new NsRegisters<>(ns -> DeferredRegister.create(Registries.RECIPE_TYPE, ns));
    private static final NsRegisters<RecipeSerializer<?>> SERIALIZERS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.RECIPE_SERIALIZER, ns));

    private RecipeTypeRegistry() {
    }

    static void register(BusGroup bus) {
        MachineRecipeSource.install();
        for (RecipeTypeBuilderJS builder : RegistryManager.recipeTypes()) {
            ScriptMachineRecipe.Kind kind = new ScriptMachineRecipe.Kind(builder);
            TYPES.register(builder.namespace(), builder.id(), kind::type);
            SERIALIZERS.register(builder.namespace(), builder.id(), kind::serializer);
        }
        TYPES.registerAll(r -> r.register(bus));
        SERIALIZERS.registerAll(r -> r.register(bus));
    }
}
