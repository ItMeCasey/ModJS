package com.itmecasey.modjs.fabric.event;

import net.minecraft.server.MinecraftServer;

public final class ServerStartedEvent {
    private final MinecraftServer server;

    public ServerStartedEvent(MinecraftServer server) {
        this.server = server;
    }

    public MinecraftServer getServer() { return server; }
}
