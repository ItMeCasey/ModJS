package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.fabric.reg.DeferredHolder;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/**
 * A script fluid gets the vanilla water textures tinted with its color. Kept apart from {@link FluidRegistry} because it names
 * client-only classes: it is only loaded on a client.
 */
final class FluidModels {
    record Entry(DeferredHolder<Fluid, FlowingFluid> source, DeferredHolder<Fluid, FlowingFluid> flowing, int color) {
    }

    private FluidModels() {
    }

    static void register(List<Entry> entries) {
        for (Entry entry : entries) {
            FluidRenderHandlerRegistry.INSTANCE.register(entry.source().get(), entry.flowing().get(), SimpleFluidRenderHandler.coloredWater(entry.color()));
        }
    }
}
