package net.commandblockcraft.serum;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.potion.Potion;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CopperSerum {

    public static final Logger LOGGER = LoggerFactory.getLogger("coredim");

    public static final Identifier POTION_ID = Identifier.of("coredim", "copper_serum");

    /** Цвет зелья прыгучести (jump boost). */
    public static final int COLOR = 0x22FF4C;

    public static final String NAME = "Медная сыворотка";

    private CopperSerum() {
    }

    public static void init() {
        Registry.register(Registries.POTION, POTION_ID, new Potion("copper_serum"));
        LOGGER.info("Copper serum potion registered as {}", POTION_ID);
    }

    public static boolean isSerum(RegistryEntry<Potion> entry) {
        return entry != null && entry.matchesId(POTION_ID);
    }

    public static boolean matchesPotion(PotionContentsComponent contents) {
        if (contents == null) return false;
        java.util.Optional<RegistryEntry<Potion>> potion = contents.potion();
        return potion.isPresent() && potion.get().matchesId(POTION_ID);
    }

    public static boolean matches(ItemStack stack) {
        if (stack == null) return false;
        PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
        return matchesPotion(contents);
    }
}
