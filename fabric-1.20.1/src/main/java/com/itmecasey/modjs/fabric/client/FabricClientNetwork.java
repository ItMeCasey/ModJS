package com.itmecasey.modjs.fabric.client;

import com.itmecasey.modjs.network.ModJSNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** The client half of {@link ModJSNetwork}; only loaded on a client. */
public final class FabricClientNetwork {
    private FabricClientNetwork() {
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ModJSNetwork.ID, (client, handler, buffer, sender) -> {
            ModJSNetwork.DataMessage message = ModJSNetwork.DataMessage.decode(buffer);
            client.execute(() -> ModJSNetwork.receivedOnClient(message));
        });
    }

    public static void send(ModJSNetwork.DataMessage message) {
        if (ClientPlayNetworking.canSend(ModJSNetwork.ID)) {
            ClientPlayNetworking.send(ModJSNetwork.ID, message.encode());
        }
    }
}
