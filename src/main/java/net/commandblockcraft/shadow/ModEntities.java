package net.commandblockcraft.shadow;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModEntities {
    private static final Identifier ID = Identifier.of("coredim", "shadow");

    public static final EntityType<ShadowEntity> SHADOW = Registry.register(
            Registries.ENTITY_TYPE,
            ID,
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, ShadowEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
                    .trackRangeBlocks(128)
                    .trackedUpdateRate(1)
                    .build(RegistryKey.of(RegistryKeys.ENTITY_TYPE, ID))
    );

    public static void init() {}
}
