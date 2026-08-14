package net.commandblockcraft.moon;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionOptions;
import net.minecraft.world.dimension.DimensionType;

/**
 * Ключи измерения Луны. Идентификатор намеренно остался в пространстве имён
 * "moon_dimension" (а не "commandblockcraft"), чтобы миры, уже сгенерированные
 * вашим отдельным мод-jar'ом moon_dimension, остались совместимы после перехода
 * на этот объединённый мод.
 */
public final class ModDimensions {

    private ModDimensions() {
    }

    public static final Identifier MOON_ID = Identifier.of("moon_dimension", "moon");

    public static final RegistryKey<DimensionOptions> MOON_DIMENSION_KEY =
            RegistryKey.of(RegistryKeys.DIMENSION, MOON_ID);

    public static final RegistryKey<World> MOON_WORLD_KEY =
            RegistryKey.of(RegistryKeys.WORLD, MOON_ID);

    public static final RegistryKey<DimensionType> MOON_DIMENSION_TYPE_KEY =
            RegistryKey.of(RegistryKeys.DIMENSION_TYPE, MOON_ID);
}
