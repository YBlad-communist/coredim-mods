package net.commandblockcraft.sculk;

import net.commandblockcraft.CommandBlockCraftMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SculkModuleTimer {

    private static long installTime = 0;
    private static Path filePath;

    private SculkModuleTimer() {}

    public static void load(MinecraftServer server) {
        filePath = server.getSavePath(WorldSavePath.ROOT).resolve("commandblockcraft_sculk_time.txt");
        installTime = 0;
        if (Files.exists(filePath)) {
            try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
                String line = reader.readLine();
                if (line != null) installTime = Long.parseLong(line.trim());
            } catch (IOException | NumberFormatException e) {
                CommandBlockCraftMod.LOGGER.warn("[sculk] Не удалось прочитать время установки", e);
            }
        }
        CommandBlockCraftMod.LOGGER.info("[sculk] Время установки модуля: {}", installTime);
    }

    public static void saveInstallTime() {
        installTime = System.currentTimeMillis();
        if (filePath == null) return;
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write(String.valueOf(installTime));
            writer.newLine();
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("[sculk] Не удалось сохранить время установки", e);
        }
    }

    public static boolean isInstalled() {
        return installTime > 0;
    }

    public static int getDaysSinceInstall() {
        if (installTime <= 0) return -1;
        long elapsed = System.currentTimeMillis() - installTime;
        return (int) (elapsed / 86_400_000L);
    }

    public static double getBlocksPerMinute() {
        int days = getDaysSinceInstall();
        if (days < 1) return 0;
        if (days >= 8) return 120;
        return Math.min(120, 3 * Math.pow(2, days - 1));
    }

    public static boolean isDamageActive() {
        return getDaysSinceInstall() >= 2;
    }
}
