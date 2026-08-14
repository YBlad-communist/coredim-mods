package net.commandblockcraft.apocalypse;

import net.commandblockcraft.CommandBlockCraftMod;
import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Properties;
import java.util.Queue;
import java.util.Random;

/**
 * Управляет сюжетным событием "конец сезона", которое запускается активацией
 * командного блока с установленным "Командным модулем".
 * <p>
 * Эффекты:
 * 1) Граница мира начинает сужаться до {@link #TARGET_BORDER_SIZE} блоков
 *    в течение {@link #DURATION_MILLIS} (по умолчанию 7 реальных дней).
 * 2) Раз в определённый интервал случайные чанки Overworld "стираются"
 *    (все блоки в колонке заменяются на воздух).
 * <p>
 * Состояние переживает перезапуск сервера — хранится в текстовом файле
 * в папке мира.
 */
public final class ApocalypseManager {

    private static final double TARGET_BORDER_SIZE = 10.0;
    private static final long DURATION_MILLIS = 7L * 24 * 60 * 60 * 1000L; // 7 реальных дней

    // Раз в 30 секунд стираем несколько случайных чанков.
    private static final int CHUNK_DELETE_INTERVAL_TICKS = 20 * 30;
    private static final int CHUNKS_PER_INTERVAL = 2;

    private static final Random RANDOM = new Random();
    private static final Queue<ChunkClearTask> clearQueue = new ArrayDeque<>();

    private static boolean started = false;
    private static long startTimeMillis = 0L;
    private static Path stateFile;

    private static int tickCounter = 0;

    private static class ChunkClearTask {
        final int baseX, baseZ;
        int index = 0;
        ChunkClearTask(int baseX, int baseZ) { this.baseX = baseX; this.baseZ = baseZ; }
    }

    private ApocalypseManager() {
    }

    // ---------------------------------------------------------------
    // Персистентность
    // ---------------------------------------------------------------

    public static synchronized void load(MinecraftServer server) {
        stateFile = server.getSavePath(WorldSavePath.ROOT).resolve("commandblockcraft_apocalypse.properties");
        started = false;
        startTimeMillis = 0L;

        if (!Files.exists(stateFile)) {
            return;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(stateFile, StandardCharsets.UTF_8)) {
            props.load(reader);
            started = Boolean.parseBoolean(props.getProperty("started", "false"));
            startTimeMillis = Long.parseLong(props.getProperty("startTimeMillis", "0"));
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("Не удалось прочитать commandblockcraft_apocalypse.properties", e);
        }

        if (started) {
            // Сервер перезапустился во время отсчёта - восстанавливаем состояние границы.
            CommandBlockCraftMod.LOGGER.info("[commandblockcraft] Обнаружен активный отсчёт конца сезона, возобновляю.");
            applyBorderInterpolation(server);
        }
    }

    private static synchronized void save() {
        if (stateFile == null) {
            return;
        }
        Properties props = new Properties();
        props.setProperty("started", Boolean.toString(started));
        props.setProperty("startTimeMillis", Long.toString(startTimeMillis));
        try (Writer writer = Files.newBufferedWriter(stateFile, StandardCharsets.UTF_8)) {
            props.store(writer, "commandblockcraft apocalypse state");
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("Не удалось сохранить commandblockcraft_apocalypse.properties", e);
        }
    }

    public static boolean isStarted() {
        return started;
    }

    // ---------------------------------------------------------------
    // Запуск / сброс
    // ---------------------------------------------------------------

    public static synchronized void trigger(MinecraftServer server) {
        if (started) {
            return;
        }
        started = true;
        startTimeMillis = System.currentTimeMillis();
        save();

        CommandBlockCraftMod.LOGGER.info("[commandblockcraft] Активирован командный модуль - начат отсчёт конца сезона.");

        applyBorderInterpolation(server);

        for (net.minecraft.server.network.ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            p.sendMessage(Text.literal("§4§lКомандный модуль активирован."), false);
            p.sendMessage(Text.literal("§cГраница мира начинает необратимо сужаться. У вас есть 7 дней."), false);
            p.getEntityWorld().playSound(null, p.getBlockPos(),
                    SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.MASTER, 1.0f, 0.6f);
        }
    }

    /**
     * Полностью отменяет отсчёт и возвращает границу мира к обычному размеру.
     * Стёртые чанки при этом не восстанавливаются - только для тестирования на тестовом мире.
     */
    public static synchronized void reset(MinecraftServer server, double restoredBorderSize) {
        started = false;
        startTimeMillis = 0L;
        save();
        for (ServerWorld world : server.getWorlds()) {
            world.getWorldBorder().setSize(restoredBorderSize);
        }
        CommandBlockCraftMod.LOGGER.info("[commandblockcraft] Отсчёт конца сезона сброшен администратором.");
    }

    public static synchronized String statusText() {
        if (!started) {
            return "Отсчёт конца сезона не запущен.";
        }
        long elapsed = System.currentTimeMillis() - startTimeMillis;
        long remaining = Math.max(0, DURATION_MILLIS - elapsed);
        long days = remaining / (24 * 60 * 60 * 1000);
        long hours = (remaining / (60 * 60 * 1000)) % 24;
        long minutes = (remaining / (60 * 1000)) % 60;
        return String.format("Отсчёт запущен. Осталось примерно %dд %dч %dм.", days, hours, minutes);
    }

    private static void applyBorderInterpolation(MinecraftServer server) {
        long elapsed = System.currentTimeMillis() - startTimeMillis;
        long remaining = Math.max(1000L, DURATION_MILLIS - elapsed);
        long timeStart = System.currentTimeMillis();
        long timeEnd = timeStart + remaining;
        for (ServerWorld world : server.getWorlds()) {
            WorldBorder border = world.getWorldBorder();
            border.interpolateSize(border.getSize(), TARGET_BORDER_SIZE, timeStart, timeEnd);
        }
    }

    // ---------------------------------------------------------------
    // Тик сервера
    // ---------------------------------------------------------------

    public static synchronized void onServerTick(MinecraftServer server) {
        if (!started) return;
        long elapsed = System.currentTimeMillis() - startTimeMillis;
        if (elapsed >= DURATION_MILLIS) return;

        ServerWorld overworld = server.getOverworld();
        if (overworld == null) return;

        processClearQueue(overworld);

        tickCounter++;
        if (tickCounter < CHUNK_DELETE_INTERVAL_TICKS) return;
        tickCounter = 0;

        deleteRandomChunks(overworld, CHUNKS_PER_INTERVAL);
    }

    private static void deleteRandomChunks(ServerWorld world, int count) {
        WorldBorder border = world.getWorldBorder();
        int minChunkX = (int) Math.floor(border.getBoundWest() / 16.0);
        int maxChunkX = (int) Math.floor(border.getBoundEast() / 16.0);
        int minChunkZ = (int) Math.floor(border.getBoundNorth() / 16.0);
        int maxChunkZ = (int) Math.floor(border.getBoundSouth() / 16.0);

        if (maxChunkX <= minChunkX || maxChunkZ <= minChunkZ) return;

        for (int i = 0; i < count; i++) {
            int cx = minChunkX + RANDOM.nextInt(Math.max(1, maxChunkX - minChunkX));
            int cz = minChunkZ + RANDOM.nextInt(Math.max(1, maxChunkZ - minChunkZ));
            world.getChunk(cx, cz);
            clearQueue.add(new ChunkClearTask(cx * 16, cz * 16));
            CommandBlockCraftMod.LOGGER.info("[commandblockcraft] В очередь на очистку: чанк ({},{})", cx, cz);
        }
    }

    private static void processClearQueue(ServerWorld world) {
        if (clearQueue.isEmpty()) return;
        int bottom = world.getBottomY();
        int top = world.getTopYInclusive();
        ChunkClearTask task = clearQueue.peek();
        int x = task.baseX + (task.index & 15);
        int z = task.baseZ + (task.index >> 4 & 15);
        for (int y = bottom; y <= top; y++) {
            world.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), 2);
        }
        task.index++;
        if (task.index >= 256) {
            clearQueue.poll();
            CommandBlockCraftMod.LOGGER.info("[commandblockcraft] Чанк ({},{}) полностью очищен", task.baseX >> 4, task.baseZ >> 4);
        }
    }
}
