package net.commandblockcraft.moon;

import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MoonFeatures {

    private static final Logger LOGGER = LoggerFactory.getLogger("commandblockcraft/moon");

    private MoonFeatures() {}

    public static void init() {
    }

    public static boolean hasUnpoweredLodestoneNearby(World world, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                    BlockPos pos = center.add(dx, dy, dz);
                    if (world.getBlockState(pos).isOf(Blocks.LODESTONE) && world.getReceivedRedstonePower(pos) == 0) {
                        LOGGER.info("[Magnet] Неактивный лодстоун найден в {} (гравитация нормальная)", pos);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean hasPoweredLodestoneNearby(World world, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                    BlockPos pos = center.add(dx, dy, dz);
                    if (world.getBlockState(pos).isOf(Blocks.LODESTONE) && world.getReceivedRedstonePower(pos) > 0) {
                        LOGGER.info("[Magnet] Активный лодстоун найден в {} (сила {}) — ГРАВИТАЦИЯ ОТКЛЮЧЕНА", pos, world.getReceivedRedstonePower(pos));
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
