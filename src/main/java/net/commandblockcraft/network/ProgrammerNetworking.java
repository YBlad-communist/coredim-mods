package net.commandblockcraft.network;

import net.commandblockcraft.screen.ProgrammerScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ProgrammerNetworking {

    public static final Identifier FLASH_COMMAND_ID = Identifier.of("commandblockcraft", "flash_command");

    public record FlashPayload(String command) implements CustomPayload {
        public static final CustomPayload.Id<FlashPayload> ID = new CustomPayload.Id<>(FLASH_COMMAND_ID);
        public static final PacketCodec<PacketByteBuf, FlashPayload> CODEC = PacketCodec.of(
            (payload, buf) -> buf.writeString(payload.command),
            buf -> new FlashPayload(buf.readString(32500))
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(FlashPayload.ID, FlashPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FlashPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                if (player.currentScreenHandler instanceof ProgrammerScreenHandler handler) {
                    String error = handler.flash(payload.command, player);
                    if (error != null) {
                        player.sendMessage(Text.literal("§c" + error), false);
                    } else {
                        player.sendMessage(Text.literal("§aМодуль успешно прошит!"), true);
                        player.playSound(SoundEvents.BLOCK_ANVIL_USE, 1.0f, 1.0f);
                    }
                }
            });
        });
    }

    public static void sendFlashPacket(String command) {
        if (ClientPlayNetworking.canSend(FlashPayload.ID)) {
            ClientPlayNetworking.send(new FlashPayload(command));
        }
    }
}
