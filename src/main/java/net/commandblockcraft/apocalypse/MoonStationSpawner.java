package net.commandblockcraft.apocalypse;

import net.commandblockcraft.CommandBlockCraftMod;
import net.commandblockcraft.moon.ModDimensions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.Heightmap;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class MoonStationSpawner {

    private static final Identifier STATION_ID = Identifier.of("commandblockcraft", "moon_station");
    private static final Identifier[] EXTRA_IDS = {
        Identifier.of("commandblockcraft", "medniiruins"),
        Identifier.of("commandblockcraft", "moonruins1"),
        Identifier.of("commandblockcraft", "moonruins2")
    };

    private static final int SEARCH_RADIUS = 64;
    private static final int MAX_ATTEMPTS = 500;
    private static final int MIN_DISTANCE = 120;
    private static final int STATION_OFFSET_MAX = 20;

    private static final Map<Identifier, Boolean> structurePlaced = new HashMap<>();
    private static final Map<Identifier, Path> structureStateFiles = new HashMap<>();

    private MoonStationSpawner() {}

    public static synchronized void load(MinecraftServer server) {
        structureStateFiles.put(STATION_ID, server.getSavePath(WorldSavePath.ROOT).resolve("commandblockcraft_moonstation.txt"));
        for (Identifier id : EXTRA_IDS) {
            structureStateFiles.put(id, server.getSavePath(WorldSavePath.ROOT).resolve("commandblockcraft_" + id.getPath() + ".txt"));
        }
        
        structurePlaced.put(STATION_ID, Files.exists(structureStateFiles.get(STATION_ID)));
        for (Identifier id : EXTRA_IDS) {
            structurePlaced.put(id, Files.exists(structureStateFiles.get(id)));
        }
        
        CommandBlockCraftMod.LOGGER.info("[MoonStationSpawner] Loaded: station={}, extras={}", 
            structurePlaced.get(STATION_ID), 
            EXTRA_IDS.length - (int)structurePlaced.values().stream().filter(v -> !v).count() + (structurePlaced.get(STATION_ID) ? 1 : 0));
    }

    private static void saveFlag(Identifier id) {
        Path file = structureStateFiles.get(id);
        if (file == null) return;
        try { Files.writeString(file, "placed", StandardCharsets.UTF_8); }
        catch (IOException e) { CommandBlockCraftMod.LOGGER.warn("[commandblockcraft] Не удалось сохранить {}", file, e); }
    }

    public static synchronized void onServerTick(MinecraftServer server) {
        boolean allDone = structurePlaced.values().stream().allMatch(v -> v);
        if (allDone) return;

        ServerWorld moonWorld = server.getWorld(ModDimensions.MOON_WORLD_KEY);
        if (moonWorld == null) return;
        if (moonWorld.getPlayers().isEmpty()) return;

        try {
            tick(server, moonWorld);
        } catch (Exception e) {
            CommandBlockCraftMod.LOGGER.error("[commandblockcraft] Ошибка размещения структур", e);
        }
    }

    private static void tick(MinecraftServer server, ServerWorld moonWorld) {
        StructureTemplateManager mgr = moonWorld.getStructureTemplateManager();
        
        List<Box> placedBoxes = new ArrayList<>();
        BlockPos stationPos = null;

        // 1. Place main station first
        if (!structurePlaced.getOrDefault(STATION_ID, false)) {
            if (!moonWorld.isChunkLoaded(0, 0)) return;
            try {
                var random = moonWorld.getRandom();
                int ox = random.nextInt(STATION_OFFSET_MAX * 2 + 1) - STATION_OFFSET_MAX;
                int oz = random.nextInt(STATION_OFFSET_MAX * 2 + 1) - STATION_OFFSET_MAX;
                
                BlockPos pos = place(moonWorld, mgr, STATION_ID, ox, oz, placedBoxes);
                if (pos != null) {
                    structurePlaced.put(STATION_ID, true);
                    saveFlag(STATION_ID);
                    stationPos = pos;
                    Optional<StructureTemplate> opt = mgr.getTemplate(STATION_ID);
                    opt.ifPresent(tpl -> placedBoxes.add(new Box(new Vec3d(pos.getX(), pos.getY(), pos.getZ()), new Vec3d(pos.getX() + tpl.getSize().getX(), pos.getY() + tpl.getSize().getY(), pos.getZ() + tpl.getSize().getZ()))));
                    CommandBlockCraftMod.LOGGER.info("[commandblockcraft] Станция размещена в {}", pos);
                }
            } catch (Exception e) {
                CommandBlockCraftMod.LOGGER.error("[commandblockcraft] Ошибка размещения станции", e);
            }
        } else {
            // Station already placed, find its position by loading the template
            // We don't store exact position, so we can't easily retrieve it
            // But since structurePlaced is true, we won't place it again
            // For extra structures, we need the station position
            // Since we can't easily get it, we'll place extras randomly within 4 chunks of (0,0)
        }

        // 2. Place extra structures within 4 chunks (64 blocks) of station or origin
        if (stationPos == null) {
            stationPos = new BlockPos(0, 64, 0); // fallback to origin
        }

        for (Identifier id : EXTRA_IDS) {
            if (structurePlaced.getOrDefault(id, false)) continue;
            
            var random = moonWorld.getRandom();
            boolean placed = false;
            
            for (int attempt = 0; attempt < MAX_ATTEMPTS && !placed; attempt++) {
                // Generate position within 4 chunks (64 blocks) of station
                int x = stationPos.getX() + random.nextInt(SEARCH_RADIUS * 2 + 1) - SEARCH_RADIUS;
                int z = stationPos.getZ() + random.nextInt(SEARCH_RADIUS * 2 + 1) - SEARCH_RADIUS;

                if (!moonWorld.isChunkLoaded(x >> 4, z >> 4)) continue;

                // Check distance from all placed structures
                boolean tooClose = false;
                for (Box placedBox : placedBoxes) {
                    double dx = x - placedBox.getCenter().x;
                    double dz = z - placedBox.getCenter().z;
                    if (Math.sqrt(dx * dx + dz * dz) < MIN_DISTANCE) {
                        tooClose = true;
                        break;
                    }
                }
                if (tooClose) continue;

                BlockPos result = place(moonWorld, mgr, id, x, z, placedBoxes);
                if (result != null) {
                    Optional<StructureTemplate> opt = mgr.getTemplate(id);
                    opt.ifPresent(tpl -> placedBoxes.add(new Box(new Vec3d(result.getX(), result.getY(), result.getZ()), new Vec3d(result.getX() + tpl.getSize().getX(), result.getY() + tpl.getSize().getY(), result.getZ() + tpl.getSize().getZ()))));
                    structurePlaced.put(id, true);
                    saveFlag(id);
                    placed = true;
                    CommandBlockCraftMod.LOGGER.info("[commandblockcraft] {} размещена в {}", id.getPath(), result);
                }
            }
            
            if (!placed) {
                CommandBlockCraftMod.LOGGER.warn("[commandblockcraft] Не удалось разместить {} после {} попыток", id.getPath(), MAX_ATTEMPTS);
            }
        }
    }

    private static BlockPos place(ServerWorld world, StructureTemplateManager mgr,
                                   Identifier id, int bx, int bz, List<Box> placedBoxes) {
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) return null;

        Optional<StructureTemplate> opt = mgr.getTemplate(id);
        if (opt.isEmpty()) {
            CommandBlockCraftMod.LOGGER.warn("[commandblockcraft] Шаблон {} не найден в JAR", id);
            return null;
        }

        StructureTemplate tpl = opt.get();
        Vec3i size = tpl.getSize();
        
        int y = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, bx, bz);
        if (y == Integer.MIN_VALUE) {
            CommandBlockCraftMod.LOGGER.warn("[commandblockcraft] Не удалось получить высоту поверхности на {},{}", bx, bz);
            return null;
        }

        BlockPos origin = new BlockPos(bx, y, bz);
        Box newBox = new Box(new Vec3d(origin.getX(), origin.getY(), origin.getZ()), new Vec3d(origin.getX() + size.getX(), origin.getY() + size.getY(), origin.getZ() + size.getZ()));

        // Check overlap with already placed structures
        for (Box placedBox : placedBoxes) {
            if (newBox.intersects(placedBox)) {
                return null; // Overlaps with existing structure
            }
        }

        StructurePlacementData data = new StructurePlacementData();
        tpl.place(world, origin, origin, data, world.getRandom(), 2);

        CommandBlockCraftMod.LOGGER.info("[commandblockcraft] {} размещён в {}", id, origin.toShortString());
        return origin;
    }
}