package net.coredim;

import java.util.function.Function;

import net.coredim.block.CoreMagmaBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class CoreBlocks {
    public static final Block CORE_MAGMA = register("core_magma", CoreMagmaBlock::new,
        AbstractBlock.Settings.create()
            .requiresTool()
            .strength(-1.0f, 3600000.0f)
            .luminance(state -> 3));

    private static Block register(String id, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of("coredim", id));
        Block block = factory.apply(settings.registryKey(key));
        return Registry.register(Registries.BLOCK, key, block);
    }

    public static void register() {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of("coredim", "core_magma"));
        Registry.register(Registries.ITEM, key,
            new BlockItem(CORE_MAGMA, new Item.Settings().registryKey(key)));
    }
}
