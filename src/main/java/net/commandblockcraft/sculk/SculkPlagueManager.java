package net.commandblockcraft.sculk;

import net.commandblockcraft.CommandBlockCraftMod;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.SculkCatalystBlockEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

public final class SculkPlagueManager {

    private static final int CATALYST_SCAN_INTERVAL = 10;

    private static final Set<Block> SCULK_BLOCKS = Set.of(
            Blocks.SCULK, Blocks.SCULK_VEIN, Blocks.SCULK_SENSOR, Blocks.SCULK_SHRIEKER,
            Blocks.SCULK_CATALYST, Blocks.CALIBRATED_SCULK_SENSOR
    );

    private static final Direction[] DIRECTIONS = Direction.values();

    private static final Random RANDOM = new Random();
    private static double spreadBudget = 0;

    private SculkPlagueManager() {}

    public static void onServerTick(MinecraftServer server) {
        if (!SculkModuleTimer.isInstalled()) return;

        if (SculkModuleTimer.getDaysSinceInstall() < 1) return;

        double blocksPerMin = SculkModuleTimer.getBlocksPerMinute();
        double blocksPerTick = blocksPerMin / 60.0 / 20.0;
        spreadBudget += blocksPerTick;

        int toConvert = (int) spreadBudget;
        if (toConvert <= 0) return;
        spreadBudget -= toConvert;

        for (ServerWorld world : server.getWorlds()) {
            if (world.getPlayers().isEmpty()) continue;

            scanCatalystsAroundPlayers(world);

            int converted = 0;
            int attempts = 0;

            while (converted < toConvert && attempts < toConvert * 100) {
                attempts++;

                net.minecraft.server.network.ServerPlayerEntity randomPlayer = world.getPlayers()
                        .get(RANDOM.nextInt(world.getPlayers().size()));
                BlockPos playerPos = randomPlayer.getBlockPos();

                int px = playerPos.getX() + RANDOM.nextInt(201) - 100;
                int pz = playerPos.getZ() + RANDOM.nextInt(201) - 100;
                int py = RANDOM.nextInt(world.getBottomY(), world.getTopYInclusive());
                BlockPos target = new BlockPos(px, py, pz);

                if (!world.isInBuildLimit(target)) continue;

                BlockState currentState = world.getBlockState(target);
                if (SCULK_BLOCKS.contains(currentState.getBlock())) continue;
                if (currentState.isAir()) continue;
                if (currentState.isLiquid()) continue;
                if (currentState.getBlock().getHardness() < 0) continue;

                Block sculkBlock = pickSculkVariant(RANDOM, target);
                world.setBlockState(target, sculkBlock.getDefaultState(), Block.NOTIFY_ALL);
                spawnSpreadParticles(world, target, RANDOM);
                converted++;

                for (Direction dir : DIRECTIONS) {
                    if (RANDOM.nextFloat() > 0.35f) continue;
                    if (converted >= toConvert) break;

                    BlockPos neighbor = target.offset(dir);
                    if (!world.isInBuildLimit(neighbor)) continue;

                    BlockState neighborState = world.getBlockState(neighbor);
                    if (SCULK_BLOCKS.contains(neighborState.getBlock())) continue;
                    if (neighborState.isAir()) continue;
                    if (neighborState.isLiquid()) continue;
                    if (neighborState.getBlock().getHardness() < 0) continue;

                    world.setBlockState(neighbor, Blocks.SCULK.getDefaultState(), Block.NOTIFY_ALL);
                    spawnSpreadParticles(world, neighbor, RANDOM);
                    converted++;
                }
            }
        }
    }

    private static void scanCatalystsAroundPlayers(ServerWorld world) {
        if (world.getServer().getTicks() % CATALYST_SCAN_INTERVAL != 0) return;

        int viewDist = world.getServer().getPlayerManager().getViewDistance();
        Set<String> scannedChunks = new HashSet<>();

        for (net.minecraft.server.network.ServerPlayerEntity player : world.getPlayers()) {
            int cx = player.getBlockPos().getX() >> 4;
            int cz = player.getBlockPos().getZ() >> 4;

            for (int dx = -viewDist; dx <= viewDist; dx++) {
                for (int dz = -viewDist; dz <= viewDist; dz++) {
                    String chunkKey = (cx + dx) + ";" + (cz + dz);
                    if (!scannedChunks.add(chunkKey)) continue;

                    WorldChunk chunk = world.getChunkManager().getWorldChunk(cx + dx, cz + dz);
                    if (chunk == null) continue;

                    chunk.getBlockEntities().forEach((pos, entity) -> {
                        if (entity instanceof SculkCatalystBlockEntity) {
                            if (!SCULK_BLOCKS.contains(world.getBlockState(pos).getBlock())) return;

                            for (Direction dir : DIRECTIONS) {
                                BlockPos np = pos.offset(dir);
                                BlockState ns = world.getBlockState(np);
                                if (SCULK_BLOCKS.contains(ns.getBlock())) continue;
                                if (ns.isAir()) continue;
                                if (ns.isLiquid()) continue;
                                if (ns.getBlock().getHardness() < 0) continue;
                                world.setBlockState(np, Blocks.SCULK.getDefaultState(), Block.NOTIFY_ALL);
                                spawnSpreadParticles(world, np, new Random());
                            }
                        }
                    });
                }
            }
        }
    }

    private static void spawnSpreadParticles(ServerWorld world, BlockPos pos, Random random) {
        world.spawnParticles(ParticleTypes.SCULK_SOUL,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                4, 0.4, 0.4, 0.4, 0.02);
    }

    private static Block pickSculkVariant(Random random, BlockPos pos) {
        double r = random.nextDouble();
        if (r < 0.65) return Blocks.SCULK;
        if (r < 0.80) return Blocks.SCULK_VEIN;
        if (r < 0.88) return Blocks.SCULK_SENSOR;
        if (r < 0.94) return Blocks.SCULK_SHRIEKER;
        return Blocks.SCULK_CATALYST;
    }
}
