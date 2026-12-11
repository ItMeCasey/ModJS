package com.itmecasey.modjs.registry;

import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** Registers the recipe types scripts declared, each with a data-driven serializer under the same id. Runs from {@link ContentRegistry#register}. */
final class RecipeTypeRegistry {
    private static final NsRegisters<RecipeType<?>> TYPES = new NsRegisters<>(ns -> DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, ns));
    private static final NsRegisters<RecipeSerializer<?>> SERIALIZERS = new NsRegisters<>(ns -> DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ns));

    private RecipeTypeRegistry() {
    }

    static void register(IEventBus bus) {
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
