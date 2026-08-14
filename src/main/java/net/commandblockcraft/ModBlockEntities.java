package net.commandblockcraft;

import net.commandblockcraft.block.ProgrammerBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModBlockEntities {

    public static final BlockEntityType<ProgrammerBlockEntity> PROGRAMMER =
        FabricBlockEntityTypeBuilder.create(ProgrammerBlockEntity::new, ModBlocks.PROGRAMMER).build();

    public static void register() {
        Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(CommandBlockCraftMod.MOD_ID, "programmer"),
            PROGRAMMER
        );
    }
}
