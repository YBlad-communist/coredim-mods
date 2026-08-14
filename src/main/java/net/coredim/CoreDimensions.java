package net.coredim;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionType;

public class CoreDimensions {
    public static final Identifier CORE_ID = Identifier.of("coredim", "core");
    public static final RegistryKey<DimensionType> CORE_DIM_TYPE_KEY = RegistryKey.of(RegistryKeys.DIMENSION_TYPE, CORE_ID);
    public static final RegistryKey<World> CORE_KEY = RegistryKey.of(RegistryKeys.WORLD, CORE_ID);

    public static void register() {
    }
}
