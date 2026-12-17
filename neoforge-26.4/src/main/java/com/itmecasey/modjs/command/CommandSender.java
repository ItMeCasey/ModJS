package com.itmecasey.modjs.command;

import net.minecraft.world.entity.Entity;

/**
 * Who is running the command that the game's command event is about. From 26.4 the event's parse results only know the
 * sender's permissions, so a mixin on {@code Commands.performCommand} notes the sender.
 */
public final class CommandSender {
    private static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();

    private CommandSender() {
    }

    public static void set(Entity entity) {
        CURRENT.set(entity);
    }

    public static Entity current() {
        return CURRENT.get();
    }
}
