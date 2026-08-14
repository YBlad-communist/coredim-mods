package net.commandblockcraft;

import net.commandblockcraft.block.ProgrammerBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModBlocks {

    public static final RegistryKey<Block> PROGRAMMER_KEY = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(CommandBlockCraftMod.MOD_ID, "programmer"));
    public static final RegistryKey<Item> PROGRAMMER_ITEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(CommandBlockCraftMod.MOD_ID, "programmer"));

    public static final Block PROGRAMMER = new ProgrammerBlock(
        AbstractBlock.Settings.copy(Blocks.COMMAND_BLOCK).registryKey(PROGRAMMER_KEY)
    );

    public static void register() {
        Registry.register(Registries.BLOCK, Identifier.of(CommandBlockCraftMod.MOD_ID, "programmer"), PROGRAMMER);
        Registry.register(Registries.ITEM, Identifier.of(CommandBlockCraftMod.MOD_ID, "programmer"),
            new BlockItem(PROGRAMMER, new Item.Settings().registryKey(PROGRAMMER_ITEM_KEY).useBlockPrefixedTranslationKey())
        );
    }
}
