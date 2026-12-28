package com.itmecasey.modjs.network;

import com.google.gson.JsonElement;
import com.itmecasey.modjs.fabric.client.FabricClientNetwork;
import com.itmecasey.modjs.game.ServerState;
import com.itmecasey.modjs.json.JsonUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * One payload type that carries script data in both directions: a script channel name plus a JSON string.
 * Messages are only sent to sides that know the channel, so players without ModJS can still join servers that use it.
 */
public final class ModJSNetwork {
    /** A message from a script. */
    public record DataMessage(String channel, String json) implements CustomPacketPayload {
        public static final Type<DataMessage> TYPE = new Type<>(Identifier.fromNamespaceAndPath("modjs", "data"));
        static final StreamCodec<FriendlyByteBuf, DataMessage> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DataMessage::channel,
            ByteBufCodecs.STRING_UTF8, DataMessage::json,
            DataMessage::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private ModJSNetwork() {
    }

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(DataMessage.TYPE, DataMessage.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DataMessage.TYPE, DataMessage.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DataMessage.TYPE, (message, context) ->
            NetworkData.dispatch(message.channel(), new NetworkEventJS(message.channel(), message.json(), context.player())));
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
        JsonElement json = JsonUtil.toJson(data);
        return json.toString();
    }

    public static void sendToServer(String name, Object data) {
        FabricClientNetwork.send(new DataMessage(name, encode(data)));
    }

    public static void sendToPlayer(ServerPlayer player, String name, Object data) {
        if (player.connection != null && ServerPlayNetworking.canSend(player, DataMessage.TYPE)) {
            ServerPlayNetworking.send(player, new DataMessage(name, encode(data)));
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
