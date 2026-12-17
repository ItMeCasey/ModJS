package com.itmecasey.modjs.registry;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Registers the fluids scripts declared: fluid, liquid block and bucket. From 26.4 the source and flowing forms are states of
 * one fluid and there is no FluidType, so {@code density}, {@code viscosity} and {@code temperature} have nothing to set.
 */
final class FluidRegistry {
    private static final NsRegisters<Fluid> FLUIDS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.FLUID, ns));

    private static final java.util.List<FluidModels.Entry> MODELS = new java.util.ArrayList<>();

    private FluidRegistry() {
    }

    static void register(IEventBus modBus, NsRegisters<Block> blocks, NsRegisters<Item> items, java.util.List<ContentRegistry.TabEntry> tabEntries) {
        for (FluidBuilderJS builder : RegistryManager.fluids()) {
            FluidBuilderJS b = builder;
            DeferredHolder<Fluid, ? extends Fluid>[] holder = newHolder();
            DeferredHolder<Block, ? extends Block> block = blocks.register(b.namespace(), b.id(), () -> new LiquidBlock((FlowingFluid) holder[0].get(), BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(b.namespace(), b.id())))
                .noCollision().strength(100.0f).noLootTable().replaceable().liquid().lightLevel(s -> b.luminosity())));
            if (!b.isNoBucket()) {
                DeferredHolder<Item, ? extends Item> bucket = items.register(b.namespace(), b.id() + "_bucket", () -> new BucketItem(holder[0].get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(b.namespace(), b.id() + "_bucket")))
                    .craftRemainder(Items.BUCKET).stacksTo(1)));
                tabEntries.add(new ContentRegistry.TabEntry("minecraft:tools_and_utilities", bucket));
            }
            holder[0] = FLUIDS.register(b.namespace(), b.id(), () -> {
                Fluid.Properties properties = Fluid.Properties.of().explosionResistance(100.0f);
                if (!b.isNoBucket()) {
                    properties.bucketItem(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(b.namespace(), b.id() + "_bucket")));
                }
                properties.getExtendedProperties().descriptionId("fluid_type." + b.namespace() + "." + b.id());
                properties.getExtendedProperties().lightEmission(b.luminosity());
                return new BaseFlowingFluid(properties, () -> (LiquidBlock) block.get());
            });
            MODELS.add(new FluidModels.Entry(holder[0], b.color()));
        }
        FLUIDS.registerAll(r -> r.register(modBus));
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            FluidModels.register(modBus, MODELS);
        }
    }

    @SuppressWarnings("unchecked")
    private static DeferredHolder<Fluid, ? extends Fluid>[] newHolder() {
        return (DeferredHolder<Fluid, ? extends Fluid>[]) new DeferredHolder[1];
    }
}
