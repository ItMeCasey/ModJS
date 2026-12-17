package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.CommandEvent;
import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts {@code CommandEvent} before a command runs; a script may cancel it. */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private void modjs$command(ParseResults<CommandSourceStack> results, String command, CallbackInfoReturnable<Integer> cir) {
        if (Bus.post(new CommandEvent(results)).isCanceled()) {
            cir.setReturnValue(0);
        }
    }
}
