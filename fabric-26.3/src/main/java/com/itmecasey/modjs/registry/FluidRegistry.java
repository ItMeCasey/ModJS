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

/** Registers the fluids scripts declared: source, flowing, liquid block and bucket. */
final class FluidRegistry {
    private static final NsRegisters<Fluid> FLUIDS = new NsRegisters<>(ns -> DeferredRegister.create(Registries.FLUID, ns));

    private static final java.util.List<FluidModels.Entry> MODELS = new java.util.ArrayList<>();

    private FluidRegistry() {
    }

    static void register(NsRegisters<Block> blocks, NsRegisters<Item> items, java.util.List<ContentRegistry.TabEntry> tabEntries) {
        for (FluidBuilderJS builder : RegistryManager.fluids()) {
            FluidBuilderJS b = builder;
            ScriptFluid.Family family = new ScriptFluid.Family(b.viscosity(), b.temperature(), b.luminosity());
            DeferredHolder<Fluid, FlowingFluid> source = FLUIDS.<FlowingFluid>register(b.namespace(), b.id(), () -> {
                family.source = new ScriptFluid.Source(family);
                return family.source;
            });
            DeferredHolder<Fluid, FlowingFluid> flowing = FLUIDS.<FlowingFluid>register(b.namespace(), b.id() + "_flowing", () -> {
                family.flowing = new ScriptFluid.Flowing(family);
                return family.flowing;
            });
            DeferredHolder<Block, LiquidBlock> block = blocks.<LiquidBlock>register(b.namespace(), b.id(), () -> new LiquidBlock(source.get(), BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(b.namespace(), b.id())))
                .noCollision().strength(100.0f).noLootTable().replaceable().liquid().lightLevel(s -> b.luminosity())));
            family.block = block;
            if (!b.isNoBucket()) {
                DeferredHolder<Item, BucketItem> bucket = items.<BucketItem>register(b.namespace(), b.id() + "_bucket", () -> new BucketItem(source.get(), new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(b.namespace(), b.id() + "_bucket")))
                    .craftRemainder(Items.BUCKET).stacksTo(1)));
                family.bucket = bucket;
                tabEntries.add(new ContentRegistry.TabEntry("minecraft:tools_and_utilities", bucket));
            }
            MODELS.add(new FluidModels.Entry(source, flowing, b.color()));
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
