package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.fabric.reg.DeferredHolder;
import com.itmecasey.modjs.fabric.reg.DeferredRegister;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

/** Registers the fluids scripts declared: fluid (source and flowing states in one), liquid block and bucket. */
final class FluidRegistry {
    private static final NsRegisters<Fluid> FLUIDS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.FLUID, ns));

    private static final java.util.List<FluidModels.Entry> MODELS = new java.util.ArrayList<>();

    private FluidRegistry() {
    }

    static void register(NsRegisters<Block> blocks, NsRegisters<Item> items, java.util.List<ContentRegistry.TabEntry> tabEntries) {
        for (FluidBuilderJS builder : RegistryManager.fluids()) {
            FluidBuilderJS b = builder;
            @SuppressWarnings("unchecked")
            DeferredHolder<Block, LiquidBlock>[] blockRef = new DeferredHolder[1];
            DeferredHolder<Fluid, FlowingFluid> fluid = FLUIDS.<FlowingFluid>register(b.namespace(), b.id(), () -> {
                Fluid.Properties properties = Fluid.Properties.of().explosionResistance(1.0f);
                if (!b.isNoBucket()) {
                    properties.bucketItem(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(b.namespace(), b.id() + "_bucket")));
                }
                return new ScriptFluid(properties, () -> blockRef[0].get());
            });
            DeferredHolder<Block, LiquidBlock> block = blocks.<LiquidBlock>register(b.namespace(), b.id(), () -> new LiquidBlock(fluid.get(), BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(b.namespace(), b.id())))
                .noCollision().strength(100.0f).noLootTable().replaceable().liquid().lightLevel(s -> b.luminosity())));
            blockRef[0] = block;
            if (!b.isNoBucket()) {
                DeferredHolder<Item, BucketItem> bucket = items.<BucketItem>register(b.namespace(), b.id() + "_bucket", () -> new BucketItem(fluid.get(), new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(b.namespace(), b.id() + "_bucket")))
                    .craftRemainder(Items.BUCKET).stacksTo(1)));
                tabEntries.add(new ContentRegistry.TabEntry("minecraft:tools_and_utilities", bucket));
            }
            MODELS.add(new FluidModels.Entry(fluid, b.color()));
        }
        FLUIDS.registerAll(r -> r.register());
    }

    /** Client rendering needs the registered fluids. */
    static void afterRegistration() {
        if (!MODELS.isEmpty() && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            FluidModels.register(MODELS);
        }
    }
}
