package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.client.OutlineHook;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    // Entity submission runs once per world frame, including when the crosshair misses.
    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void modjs$submitOutlines(PoseStack stack, LevelRenderState state, SubmitNodeCollector collector,
                                      CallbackInfo ci) {
        OutlineHook.submit(stack, collector, state.cameraRenderState.pos);
    }
}
