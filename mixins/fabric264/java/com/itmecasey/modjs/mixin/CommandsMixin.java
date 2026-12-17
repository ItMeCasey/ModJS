package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.CommandEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts the command event; a cancelled command does not run. From 26.4 {@code performCommand} is static and takes the source. */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private static void modjs$command(CommandSourceStack source, ParseBox.Result command, String commandString, CallbackInfo ci) {
        if (Bus.post(new CommandEvent(command, source.getEntity())).isCanceled()) {
            ci.cancel();
        }
    }
}
