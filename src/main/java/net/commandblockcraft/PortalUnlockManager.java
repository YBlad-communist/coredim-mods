package net.commandblockcraft;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PortalUnlockManager {

    private static boolean unlocked = false;
    private static Path filePath;
    private static final Map<UUID, RegistryKey<World>> playerDimensions = new HashMap<>();

    private PortalUnlockManager() {}

    public static void load(MinecraftServer server) {
        filePath = server.getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve("commandblockcraft_portal_unlock.txt");
        unlocked = Files.exists(filePath);
    }

    public static boolean isUnlocked() {
        return unlocked;
    }

    public static void unlock(MinecraftServer server) {
        if (unlocked) return;
        unlocked = true;

        try {
            Files.writeString(filePath, "true", StandardCharsets.UTF_8);
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("Не удалось сохранить разблокировку порталов", e);
        }

        ServerWorld overworld = server.getWorld(World.OVERWORLD);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f);
            player.playSound(SoundEvents.BLOCK_END_PORTAL_SPAWN, 0.6f, 0.8f);
        }

        if (overworld != null) {
            overworld.playSound(null, 0, 128, 0,
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 4.0f, 1.0f);
            overworld.playSound(null, 0, 128, 0,
                SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.BLOCKS, 2.0f, 0.8f);
        }
    }

    public static void onServerTick(MinecraftServer server) {
        if (unlocked) return;

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID id = player.getUuid();
            RegistryKey<World> currentDim = player.getEntityWorld().getRegistryKey();
            RegistryKey<World> lastDim = playerDimensions.get(id);

            if (lastDim == World.NETHER && currentDim == World.OVERWORLD) {
                unlock(server);
                return;
            }

            playerDimensions.put(id, currentDim);
        }
    }
}
