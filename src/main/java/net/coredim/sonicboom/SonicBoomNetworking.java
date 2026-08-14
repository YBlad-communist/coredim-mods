package net.coredim.sonicboom;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class SonicBoomNetworking {

    private static final Identifier CHANNEL = Identifier.of("coredim", "sonic_boom_key");

    public record KeyPayload(int action) implements CustomPayload {
        public static final Id<KeyPayload> ID = new Id<>(CHANNEL);
        public static final PacketCodec<PacketByteBuf, KeyPayload> CODEC = PacketCodec.of(
                (payload, buf) -> buf.writeVarInt(payload.action),
                buf -> new KeyPayload(buf.readVarInt())
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private SonicBoomNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(KeyPayload.ID, KeyPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(KeyPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                if (player != null) {
                    PowerManager.onKey(player, payload.action());
                }
            });
        });
    }

    public static void send(int action) {
        if (ClientPlayNetworking.canSend(KeyPayload.ID)) {
            ClientPlayNetworking.send(new KeyPayload(action));
        }
    }
}
