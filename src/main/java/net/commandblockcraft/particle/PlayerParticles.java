package net.commandblockcraft.particle;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.particle.ParticleTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class PlayerParticles {

    public static final Logger LOGGER = LoggerFactory.getLogger("coredim");

    private static final Set<UUID> ENABLED = new HashSet<>();
    private static final Path dataFile = FabricLoader.getInstance().getConfigDir().resolve("coredim/particles.txt");

    private PlayerParticles() {
    }

    public static String getDataFilePath() {
        return dataFile.toString();
    }

    public static void load() {
        ENABLED.clear();
        if (!Files.exists(dataFile)) {
            try {
                Files.createDirectories(dataFile.getParent());
            } catch (IOException e) {
                LOGGER.warn("Failed to create config dir", e);
            }
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(dataFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                try {
                    ENABLED.add(UUID.fromString(line));
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to load particles list", e);
        }
        LOGGER.info("Particles loaded: {} players", ENABLED.size());
    }

    public static void save() {
        if (dataFile == null) return;
        try {
            Files.createDirectories(dataFile.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(dataFile, StandardCharsets.UTF_8)) {
                for (UUID uuid : ENABLED) {
                    writer.write(uuid.toString());
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to save particles list", e);
        }
    }

    public static boolean setEnabled(UUID uuid, boolean enabled) {
        boolean changed = enabled ? ENABLED.add(uuid) : ENABLED.remove(uuid);
        if (changed) save();
        return changed;
    }

    public static boolean isEnabled(UUID uuid) {
        return ENABLED.contains(uuid);
    }

    public static Set<UUID> snapshot() {
        return Collections.unmodifiableSet(new HashSet<>(ENABLED));
    }

    public static void tick(ServerWorld world) {
        for (UUID uuid : snapshot()) {
            ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(uuid);
            if (player == null || player.getEntityWorld() != world) {
                continue;
            }
            double x = player.getX();
            double y = player.getBodyY(0.5);
            double z = player.getZ();
            world.spawnParticles(ParticleTypes.SCULK_SOUL, x, y + 0.2, z, 1, 0.4, 0.5, 0.4, 0.01);
            world.spawnParticles(ParticleTypes.SOUL, x, y + 0.2, z, 1, 0.4, 0.5, 0.4, 0.01);
        }
    }
}
