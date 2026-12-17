package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.ScreenEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;

/** Posts {@code ScreenEvent.Opening}: the scripted title screen replaces the vanilla one here. */
@Mixin(Minecraft.class)
public abstract class GuiScreenMixin {
    @WrapMethod(method = "setScreen")
    private void modjs$opening(Screen screen, Operation<Void> original) {
        ScreenEvent.Opening event = Bus.post(new ScreenEvent.Opening(screen));
        if (!event.isCanceled()) {
            original.call(event.getNewScreen());
        }
    }
}
