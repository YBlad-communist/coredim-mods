package net.commandblockcraft.util;

import net.commandblockcraft.CommandBlockCraftMod;
import net.commandblockcraft.moon.ModDimensions;
import net.commandblockcraft.moon.MoonFeatures;
import net.coredim.CoreDimensions;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class GravityHelper {

    private static final Identifier MOON_WALKER = Identifier.of("commandblockcraft", "moon_walker");

    private GravityHelper() {}

    // Returns true if entity should have LOW gravity (slow fall on moon)
    public static boolean needsLowGravity(Entity entity) {
        World world = entity.getEntityWorld();
        RegistryKey<World> dim = world.getRegistryKey();
        if (dim.equals(CoreDimensions.CORE_KEY)) return false;

        if (entity instanceof PlayerEntity player) {
            if (player.isCreative() || player.isSpectator()) return false;

            boolean onMoon = dim.equals(ModDimensions.MOON_WORLD_KEY);
            if (!onMoon) return false;

            // On moon: check for unpowered lodestone (normal gravity)
            if (hasUnpoweredLodestoneNearby(player)) return false;

            // Check for Moon Walker (normal gravity)
            if (hasMoonWalker(player)) return false;

            // Moon without lodestone/moonwalker -> low gravity
            return true;
        }

        // Non-player entities on moon -> low gravity
        return dim.equals(ModDimensions.MOON_WORLD_KEY);
    }

    // Returns true if entity should have ZERO gravity (powered lodestone)
    public static boolean needsZeroGravity(Entity entity) {
        World world = entity.getEntityWorld();
        RegistryKey<World> dim = world.getRegistryKey();
        if (dim.equals(CoreDimensions.CORE_KEY)) return false;

        if (entity instanceof PlayerEntity player) {
            if (player.isCreative() || player.isSpectator()) return false;
            return hasPoweredLodestoneNearby(player);
        }

        // Non-player entities: check for powered lodestone
        return hasPoweredLodestoneNearby(entity);
    }

    // Combined: true if either low gravity or zero gravity (for setNoGravity)
    public static boolean needsNoGravity(Entity entity) {
        return needsLowGravity(entity) || needsZeroGravity(entity);
    }

    public static boolean hasMoonWalker(PlayerEntity player) {
        ItemStack boots = player.getEquippedStack(EquipmentSlot.FEET);
        if (boots.isEmpty()) return false;
        var ench = boots.get(DataComponentTypes.ENCHANTMENTS);
        if (ench == null) return false;
        for (var entry : ench.getEnchantments()) {
            var key = entry.getKey();
            if (key.isPresent() && key.get().getValue().equals(MOON_WALKER)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasUnpoweredLodestoneNearby(PlayerEntity player) {
        World world = player.getEntityWorld();
        if (world.getRegistryKey().equals(CoreDimensions.CORE_KEY)) return false;
        return MoonFeatures.hasUnpoweredLodestoneNearby(world, player.getBlockPos(), 4);
    }

    public static boolean hasPoweredLodestoneNearby(Entity entity) {
        World world = entity.getEntityWorld();
        if (world.getRegistryKey().equals(CoreDimensions.CORE_KEY)) return false;
        return MoonFeatures.hasPoweredLodestoneNearby(world, entity.getBlockPos(), 4);
    }

    public static boolean hasPoweredLodestoneNearby(PlayerEntity player) {
        World world = player.getEntityWorld();
        if (world.getRegistryKey().equals(CoreDimensions.CORE_KEY)) return false;
        return MoonFeatures.hasPoweredLodestoneNearby(world, player.getBlockPos(), 4);
    }
}