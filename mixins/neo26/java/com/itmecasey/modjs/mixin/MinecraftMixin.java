package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.client.WindowBranding;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "createTitle", at = @At("HEAD"), cancellable = true)
    private void modjs$customWindowTitle(CallbackInfoReturnable<String> cir) {
        String custom = WindowBranding.title();
        if (custom != null) {
            cir.setReturnValue(custom);
        }
    }

    @Inject(method = "updateTitle", at = @At("HEAD"))
    private void modjs$applyPendingIcon(CallbackInfo ci) {
        if (WindowBranding.needsIconApply()) {
            WindowBranding.reapplyIcon();
        }
    }
}
