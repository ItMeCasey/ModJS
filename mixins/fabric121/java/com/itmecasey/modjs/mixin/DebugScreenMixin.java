package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.DebugTextEvent;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Posts {@code DebugTextEvent} for each column of the F3 overlay. */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenMixin {
    @Inject(method = "getGameInformation", at = @At("RETURN"), cancellable = true)
    private void modjs$left(CallbackInfoReturnable<List<String>> cir) {
        List<String> lines = new ArrayList<>(cir.getReturnValue());
        Bus.post(new DebugTextEvent(lines, true));
        cir.setReturnValue(lines);
    }

    @Inject(method = "getSystemInformation", at = @At("RETURN"), cancellable = true)
    private void modjs$right(CallbackInfoReturnable<List<String>> cir) {
        List<String> lines = new ArrayList<>(cir.getReturnValue());
        Bus.post(new DebugTextEvent(lines, false));
        cir.setReturnValue(lines);
    }
}
