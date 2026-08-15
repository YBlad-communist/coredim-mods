package net.commandblockcraft.godmode;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GodModeMod implements ModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("coredim-godmode");

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            GodModeManager.load();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> GodModeManager.save());

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                GodModeCommands.register(dispatcher));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            if (player == null) return;
            GodModeManager.syncSelfToOthers(server, player);
            GodModeManager.syncToJoiner(server, player);
        });

        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (!GodModeManager.isGodmode(sender.getUuid())) return true;
            String text = message.getContent().getString();
            GodModeManager.sendDivineChat(sender,
                    sender.getGameProfile().name(), Text.literal(text));
            return false;
        });

        ServerMessageEvents.ALLOW_COMMAND_MESSAGE.register((message, source, params) -> {
            var player = source.getPlayer();
            if (player == null) return true;
            if (GodModeManager.isGodmode(player.getUuid())) return false;
            return true;
        });

        LOGGER.info("CoreDim GodMode mod initialized, config at {}", GodModeManager.getDataFilePath());
    }
}
