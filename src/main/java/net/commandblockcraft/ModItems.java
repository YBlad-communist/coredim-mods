package net.commandblockcraft;

import net.commandblockcraft.item.CommandModuleItem;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModItems {

    public static final RegistryKey<Item> COMMAND_MODULE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(CommandBlockCraftMod.MOD_ID, "command_module"));
    public static final RegistryKey<Item> SCULK_MODULE_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(CommandBlockCraftMod.MOD_ID, "sculk_module"));
    public static final RegistryKey<Item> SPACE_SUIT_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(CommandBlockCraftMod.MOD_ID, "space_suit"));
    public static final Item COMMAND_MODULE;
    public static final Item SCULK_MODULE;
    public static final Item SPACE_SUIT;

    static {
        COMMAND_MODULE = Registry.register(
                Registries.ITEM,
                Identifier.of(CommandBlockCraftMod.MOD_ID, "command_module"),
                new CommandModuleItem(new Item.Settings().registryKey(COMMAND_MODULE_KEY).maxCount(1))
        );
        SCULK_MODULE = Registry.register(
                Registries.ITEM,
                Identifier.of(CommandBlockCraftMod.MOD_ID, "sculk_module"),
                new Item(new Item.Settings().registryKey(SCULK_MODULE_KEY).maxCount(1))
        );
        SPACE_SUIT = Registry.register(
                Registries.ITEM,
                Identifier.of(CommandBlockCraftMod.MOD_ID, "space_suit"),
                new Item(
                        new Item.Settings().registryKey(SPACE_SUIT_KEY).maxCount(1)
                                .equippable(EquipmentSlot.HEAD)
                )
        );
    }

    public static void init() {}
}