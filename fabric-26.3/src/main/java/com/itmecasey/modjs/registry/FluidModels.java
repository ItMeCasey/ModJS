package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.fabric.reg.DeferredHolder;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/**
 * 26.x draws fluids from fluid models. A script fluid gets the vanilla water textures tinted with its color. Kept apart from
 * {@link FluidRegistry} because it names client-only classes: it is only loaded on a client.
 */
final class FluidModels {
    record Entry(DeferredHolder<Fluid, FlowingFluid> source, DeferredHolder<Fluid, FlowingFluid> flowing, int color) {
    }

    private FluidModels() {
    }

    static void register(List<Entry> entries) {
        for (Entry entry : entries) {
            FluidModel.Unbaked model = new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                new Material(Identifier.withDefaultNamespace("block/water_overlay")),
                BlockTintSources.constant(0xFF000000 | entry.color()));
            FluidRenderingRegistry.register(entry.source().get(), entry.flowing().get(), model);
        }
    }
}
