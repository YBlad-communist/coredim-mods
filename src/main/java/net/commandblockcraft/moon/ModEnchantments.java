package net.commandblockcraft.moon;

import net.commandblockcraft.CommandBlockCraftMod;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModEnchantments {

    public static final RegistryKey<Enchantment> MOON_WALKER_KEY = RegistryKey.of(
            RegistryKeys.ENCHANTMENT,
            Identifier.of(CommandBlockCraftMod.MOD_ID, "moon_walker")
    );

    public static void init() {
    }
}
