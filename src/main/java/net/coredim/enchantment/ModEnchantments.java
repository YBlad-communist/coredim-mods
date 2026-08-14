package net.coredim.enchantment;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModEnchantments {
    public static final RegistryKey<net.minecraft.enchantment.Enchantment> BULLDOZER_KEY =
            RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of("coredim", "bulldozer"));

    public static void init() {
    }
}
