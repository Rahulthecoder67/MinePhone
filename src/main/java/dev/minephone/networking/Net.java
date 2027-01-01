package dev.minephone.networking;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Minecraft 26.3 networking: one CustomPacketPayload per direction carrying an action + JSON string. */
public final class Net {
    public static final Identifier CHANNEL_ID = Identifier.fromNamespaceAndPath("minephone", "phone");

    public record C2S(String action, String json) implements CustomPacketPayload {
        public static final Type<C2S> TYPE = new Type<>(Identifier.fromNamespaceAndPath("minephone", "c2s"));
        public static final StreamCodec<RegistryFriendlyByteBuf, C2S> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, C2S::action,
                ByteBufCodecs.STRING_UTF8, C2S::json,
                C2S::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record S2C(String action, String json) implements CustomPacketPayload {
        public static final Type<S2C> TYPE = new Type<>(Identifier.fromNamespaceAndPath("minephone", "s2c"));
        public static final StreamCodec<RegistryFriendlyByteBuf, S2C> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, S2C::action,
                ByteBufCodecs.STRING_UTF8, S2C::json,
                S2C::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private Net() {
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.serverboundPlay().register(C2S.TYPE, C2S.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(S2C.TYPE, S2C.CODEC);
    }

    public static void sendToPlayer(ServerPlayer player, String action, JsonObject data) {
        if (player == null || !ServerPlayNetworking.canSend(player, S2C.TYPE)) return;
        ServerPlayNetworking.send(player, new S2C(action, data == null ? "{}" : data.toString()));
    }

    public static JsonObject parse(String json) {
        try {
            return JsonParser.parseString(json).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }
}
