package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.FluidRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The client's half of the mod: its listeners on the mod bus. */
@Mod(value = "modjs", dist = Dist.CLIENT)
public final class NeoForgeClient {
    public NeoForgeClient(IEventBus modBus) {
        modBus.register(ScriptedHud.class);
        modBus.register(ScriptedKeys.class);
        modBus.register(ScriptEntityRenderers.class);
        modBus.register(ScriptParticles.class);
        modBus.register(ScriptScreens.class);
        modBus.addListener((RegisterClientExtensionsEvent event) ->
                FluidRegistry.TINTS.forEach((type, tint) -> event.registerFluidType(new Tinted(tint), type.get())));
    }

    /** Vanilla's water textures in a script fluid's color. */
    private record Tinted(int tint) implements IClientFluidTypeExtensions {
        @Override
        public ResourceLocation getStillTexture() {
            return ResourceLocation.withDefaultNamespace("block/water_still");
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return ResourceLocation.withDefaultNamespace("block/water_flow");
        }

        @Override
        public ResourceLocation getOverlayTexture() {
            return ResourceLocation.withDefaultNamespace("block/water_overlay");
        }

        @Override
        public int getTintColor() {
            return tint;
        }

        @Override
        public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return tint;
        }
    }
}
