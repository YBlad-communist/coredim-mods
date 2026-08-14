package net.commandblockcraft.sculk;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

public final class SculkDamageManager {

    private static final Set<Block> SCULK_BLOCKS = Set.of(
            Blocks.SCULK, Blocks.SCULK_VEIN, Blocks.SCULK_CATALYST,
            Blocks.SCULK_SENSOR, Blocks.SCULK_SHRIEKER, Blocks.CALIBRATED_SCULK_SENSOR
    );

    private static final int DAMAGE_INTERVAL = 20;

    private SculkDamageManager() {}

    public static void onServerTick(MinecraftServer server) {
        if (!SculkModuleTimer.isInstalled()) return;
        if (!SculkModuleTimer.isDamageActive()) return;

        for (ServerWorld world : server.getWorlds()) {
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.age % DAMAGE_INTERVAL != 0) continue;

                if (isNearSculk(world, player)) {
                    player.damage(world, world.getDamageSources().magic(), 2.0f);
                    player.addExperience(-2);
                }
            }
        }
    }

    private static boolean isNearSculk(ServerWorld world, ServerPlayerEntity player) {
        int x = player.getBlockX(), y = player.getBlockY(), z = player.getBlockZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (SCULK_BLOCKS.contains(world.getBlockState(new BlockPos(x + dx, y + dy, z + dz)).getBlock())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
