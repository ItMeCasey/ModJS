package com.itmecasey.modjs.fabric.event;

import net.minecraft.commands.ParseBox;
import net.minecraft.world.entity.Entity;

public final class CommandEvent extends Cancellable {
    private final ParseBox.Result results;
    private final Entity sender;

    public CommandEvent(ParseBox.Result results, Entity sender) {
        this.results = results;
        this.sender = sender;
    }

    public ParseBox.Result getParseResults() { return results; }

    /** Who runs the command, or null for the console, a command block and the like. */
    public Entity getSender() { return sender; }
}
