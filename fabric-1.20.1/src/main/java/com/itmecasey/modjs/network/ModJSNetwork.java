package com.itmecasey.modjs.network;

import com.itmecasey.modjs.fabric.client.FabricClientNetwork;
import com.itmecasey.modjs.game.ServerState;
import com.itmecasey.modjs.json.JsonUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * One channel for script messages, in both directions. Scripts give a name and any data that converts to JSON.
 * Messages are only sent to sides that know the channel, so players without ModJS can still join servers that use it.
 */
public final class ModJSNetwork {
    public static final ResourceLocation ID = new ResourceLocation("modjs", "data");

    /** A message from a script. */
    public record DataMessage(String channel, String json) {
        public FriendlyByteBuf encode() {
            FriendlyByteBuf buffer = PacketByteBufs.create();
            buffer.writeUtf(channel);
            buffer.writeUtf(json, 1 << 20);
            return buffer;
        }

        public static DataMessage decode(FriendlyByteBuf buffer) {
            return new DataMessage(buffer.readUtf(), buffer.readUtf(1 << 20));
        }
    }

    private ModJSNetwork() {
    }

    public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buffer, sender) -> {
            DataMessage message = DataMessage.decode(buffer);
            server.execute(() -> NetworkData.dispatch(message.channel(), new NetworkEventJS(message.channel(), message.json(), player)));
        });
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            FabricClientNetwork.init();
        }
    }

    /** Handles a message that reached the client. */
    public static void receivedOnClient(DataMessage message) {
        if ("modjs:open_library".equals(message.channel())) {
            com.itmecasey.modjs.client.ClientBridge.openLibraryScreen();
            return;
        }
        if ("modjs:sync_machine_recipes".equals(message.channel())) {
            com.itmecasey.modjs.recipe.MachineRecipeViewer.applySyncJson(message.json());
            return;
        }
        if ("modjs:open_inspector".equals(message.channel())) {
            com.itmecasey.modjs.client.ClientBridge.openInspectorScreen(message.json());
            return;
        }
        if ("modjs:reload_client".equals(message.channel())) {
            com.itmecasey.modjs.client.ClientBridge.reloadClientScripts();
            return;
        }
        NetworkData.dispatch(message.channel(), new NetworkEventJS(message.channel(), message.json(), null));
    }

    private static String encode(Object data) {
        return JsonUtil.toJson(data).toString();
    }

    public static void sendToServer(String name, Object data) {
        FabricClientNetwork.send(new DataMessage(name, encode(data)));
    }

    public static void sendToPlayer(ServerPlayer player, String name, Object data) {
        if (player.connection != null && ServerPlayNetworking.canSend(player, ID)) {
            ServerPlayNetworking.send(player, ID, new DataMessage(name, encode(data)).encode());
        }
    }

    public static void sendToAll(String name, Object data) {
        MinecraftServer server = ServerState.get();
        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                sendToPlayer(player, name, data);
            }
        }
    }
}
