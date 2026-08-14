package net.commandblockcraft.moon;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

public final class MoonWalkerHandler {

    private static final Identifier MOON_WALKER_ID = Identifier.of("commandblockcraft", "moon_walker");

    private MoonWalkerHandler() {}

    private static int diagCounter = 0;

    public static boolean hasEnchantment(ServerPlayerEntity player, ServerWorld world) {
        ItemStack boots = player.getEquippedStack(EquipmentSlot.FEET);
        if (boots.isEmpty()) {
            if (diagCounter < 5) { System.out.println("[MoonWalker DIAG] boots empty"); diagCounter++; }
            return false;
        }

        if (diagCounter < 5) {
            System.out.println("[MoonWalker DIAG] Player=" + player.getName().getString()
                + " Boots=" + boots.getItem()
                + " HasComp=" + boots.contains(DataComponentTypes.ENCHANTMENTS));
            diagCounter++;
        }

        ItemEnchantmentsComponent ench = boots.get(DataComponentTypes.ENCHANTMENTS);
        if (ench == null) return false;

        for (var entry : ench.getEnchantments()) {
            var key = entry.getKey();
            if (!key.isPresent()) continue;
            var id = key.get().getValue().toString();
            if (diagCounter < 10) {
                System.out.println("[MoonWalker DIAG] Found enchant: " + id);
                diagCounter++;
            }
            if (id.equals("commandblockcraft:moon_walker")) {
                return true;
            }
        }
        return false;
    }
}
