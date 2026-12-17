package com.itmecasey.modjs.fabric.client;

import com.itmecasey.modjs.network.ModJSNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** The client half of {@link ModJSNetwork}; only loaded on a client. */
public final class FabricClientNetwork {
    private FabricClientNetwork() {
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ModJSNetwork.DataMessage.TYPE, (message, context) -> ModJSNetwork.receivedOnClient(message));
    }

    public static void send(ModJSNetwork.DataMessage message) {
        if (ClientPlayNetworking.canSend(ModJSNetwork.DataMessage.TYPE)) {
            ClientPlayNetworking.send(message);
        }
    }
}
