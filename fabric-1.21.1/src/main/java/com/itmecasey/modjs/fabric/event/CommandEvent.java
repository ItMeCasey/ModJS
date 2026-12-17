package com.itmecasey.modjs.fabric.event;

import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;

public final class CommandEvent extends Cancellable {
    private final ParseResults<CommandSourceStack> results;

    public CommandEvent(ParseResults<CommandSourceStack> results) {
        this.results = results;
    }

    public ParseResults<CommandSourceStack> getParseResults() { return results; }
}
