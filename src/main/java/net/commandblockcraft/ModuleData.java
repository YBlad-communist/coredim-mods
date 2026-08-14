package net.commandblockcraft;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ModuleData {

    private static final Set<String> INSTALLED = new HashSet<>();
    private static final Set<String> SCULK_INSTALLED = new HashSet<>();
    private static final Map<String, String> FLASHED_COMMANDS = new HashMap<>();
    private static Path regularFilePath;
    private static Path sculkFilePath;
    private static Path commandsFilePath;
    private static boolean loaded = false;

    private ModuleData() {
    }

    private static String key(RegistryKey<World> dimension, BlockPos pos) {
        return dimension.getValue() + ";" + pos.getX() + ";" + pos.getY() + ";" + pos.getZ();
    }

    private static void loadSet(Set<String> target, Path file) {
        target.clear();
        if (!Files.exists(file)) return;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) target.add(line);
            }
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("Failed to read {}", file.getFileName(), e);
        }
    }

    private static void saveSet(Set<String> source, Path file) {
        if (file == null) return;
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            for (String entry : source) {
                writer.write(entry);
                writer.newLine();
            }
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("Failed to save {}", file.getFileName(), e);
        }
    }

    private static void loadCommands() {
        FLASHED_COMMANDS.clear();
        if (commandsFilePath == null || !Files.exists(commandsFilePath)) return;
        try (BufferedReader reader = Files.newBufferedReader(commandsFilePath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab > 0 && tab < line.length() - 1) {
                    FLASHED_COMMANDS.put(line.substring(0, tab), line.substring(tab + 1));
                }
            }
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("Failed to read flashed commands", e);
        }
    }

    private static void saveCommands() {
        if (commandsFilePath == null) return;
        try (BufferedWriter writer = Files.newBufferedWriter(commandsFilePath, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> entry : FLASHED_COMMANDS.entrySet()) {
                writer.write(entry.getKey() + "\t" + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            CommandBlockCraftMod.LOGGER.warn("Failed to save flashed commands", e);
        }
    }

    public static synchronized void load(MinecraftServer server) {
        Path root = server.getSavePath(net.minecraft.util.WorldSavePath.ROOT);
        regularFilePath = root.resolve("commandblockcraft_modules.txt");
        sculkFilePath = root.resolve("commandblockcraft_sculk_modules.txt");
        commandsFilePath = root.resolve("commandblockcraft_flashed.txt");
        loaded = true;
        loadSet(INSTALLED, regularFilePath);
        loadSet(SCULK_INSTALLED, sculkFilePath);
        loadCommands();
    }

    public static synchronized boolean isInstalled(RegistryKey<World> dimension, BlockPos pos) {
        return loaded && INSTALLED.contains(key(dimension, pos));
    }

    public static synchronized boolean isSculkInstalled(RegistryKey<World> dimension, BlockPos pos) {
        return loaded && SCULK_INSTALLED.contains(key(dimension, pos));
    }

    public static synchronized void install(RegistryKey<World> dimension, BlockPos pos) {
        String k = key(dimension, pos);
        INSTALLED.add(k);
        SCULK_INSTALLED.remove(k);
        FLASHED_COMMANDS.remove(k);
        saveAll();
    }

    public static synchronized void installFlashed(RegistryKey<World> dimension, BlockPos pos, String command) {
        String k = key(dimension, pos);
        INSTALLED.add(k);
        SCULK_INSTALLED.remove(k);
        FLASHED_COMMANDS.put(k, command);
        saveAll();
    }

    public static synchronized void installSculk(RegistryKey<World> dimension, BlockPos pos) {
        String k = key(dimension, pos);
        SCULK_INSTALLED.add(k);
        INSTALLED.remove(k);
        FLASHED_COMMANDS.remove(k);
        saveAll();
    }

    public static synchronized String getFlashedCommand(RegistryKey<World> dimension, BlockPos pos) {
        return FLASHED_COMMANDS.get(key(dimension, pos));
    }

    public static synchronized void uninstall(RegistryKey<World> dimension, BlockPos pos) {
        String k = key(dimension, pos);
        INSTALLED.remove(k);
        SCULK_INSTALLED.remove(k);
        FLASHED_COMMANDS.remove(k);
        saveAll();
    }

    public static synchronized Set<String> getAllSculkKeys() {
        return new HashSet<>(SCULK_INSTALLED);
    }

    public static synchronized boolean isAnySculkInstalled() {
        return !SCULK_INSTALLED.isEmpty();
    }

    private static synchronized void saveAll() {
        saveSet(INSTALLED, regularFilePath);
        saveSet(SCULK_INSTALLED, sculkFilePath);
        saveCommands();
    }

    public static BlockPos parsePos(String key) {
        String[] parts = key.split(";");
        if (parts.length < 4) return null;
        try {
            return new BlockPos(Integer.parseInt(parts[parts.length - 3]),
                               Integer.parseInt(parts[parts.length - 2]),
                               Integer.parseInt(parts[parts.length - 1]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
