package net.commandblockcraft;

import net.commandblockcraft.moon.ModDimensions;
import net.commandblockcraft.moon.MoonFeatures;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Set;

public final class AntiGravityManager {

    private static boolean enabled = false;

    private AntiGravityManager() {}

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean hasPoweredLodestoneNearby(ServerWorld world, BlockPos pos) {
        return MoonFeatures.hasPoweredLodestoneNearby(world, pos, 4);
    }

    public static void onWorldTick(ServerWorld world) {
        if (!enabled) return;

        boolean onMoon = world.getRegistryKey().equals(ModDimensions.MOON_WORLD_KEY);
        if (!onMoon) return;

        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isCreative() || player.isSpectator()) continue;
            if (player.getY() < -10) {
                ServerWorld overworld = world.getServer().getWorld(World.OVERWORLD);
                if (overworld != null) {
                    player.teleport(overworld, player.getX(), 300, player.getZ(), Set.of(),
                            player.getYaw(), player.getPitch(), false);
                }
            }
        }
    }
}
