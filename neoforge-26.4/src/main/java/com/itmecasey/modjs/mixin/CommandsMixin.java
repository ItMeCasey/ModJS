package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.command.CommandSender;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 26.x from 26.4: the command event no longer knows the sender, so it is noted before the event is posted. */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Inject(method = "performCommand", at = @At("HEAD"))
    private static void modjs$noteSender(CommandSourceStack source, ParseBox.Result command, String commandString, CallbackInfo callback) {
        CommandSender.set(source.getEntity());
    }
}
