package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.client.WindowBranding;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.20.1 and 1.21.1 Forge/NeoForge: includes 1.20.1 SRG names so no refmap is needed. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = {"createTitle", "m_91270_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void modjs$customWindowTitle(CallbackInfoReturnable<String> cir) {
        String custom = WindowBranding.title();
        if (custom != null) {
            cir.setReturnValue(custom);
        }
    }

    @Inject(method = {"updateTitle", "m_91271_"}, at = @At("HEAD"), remap = false)
    private void modjs$applyPendingIcon(CallbackInfo ci) {
        if (WindowBranding.needsIconApply()) {
            WindowBranding.reapplyIcon();
        }
    }
}
