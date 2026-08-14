package net.commandblockcraft.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;

import java.util.UUID;
import java.util.function.Consumer;

public class CommandModuleItem extends Item {

    private static final String COMMAND_KEY = "command";
    private static final String FLASHED_BY_KEY = "flashedBy";
    private static final String FLASHED_BY_UUID_KEY = "flashedByUuid";

    public CommandModuleItem(Settings settings) {
        super(settings);
    }

    public static String getCommand(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return null;
        NbtCompound nbt = data.copyNbt();
        return nbt.getString(COMMAND_KEY).orElse(null);
    }

    public static String getFlashedBy(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return null;
        NbtCompound nbt = data.copyNbt();
        return nbt.getString(FLASHED_BY_KEY).orElse(null);
    }

    public static UUID getFlashedByUuid(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return null;
        NbtCompound nbt = data.copyNbt();
        String uuidStr = nbt.getString(FLASHED_BY_UUID_KEY).orElse(null);
        return uuidStr != null ? UUID.fromString(uuidStr) : null;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
        String cmd = getCommand(stack);
        if (cmd != null) {
            tooltip.accept(Text.literal("§7Команда: §f" + cmd));
            String flashedBy = getFlashedBy(stack);
            if (flashedBy != null) {
                tooltip.accept(Text.literal("§7Прошит: §f" + flashedBy));
            }
        } else {
            tooltip.accept(Text.literal("§7Используйте Терминал программирования"));
        }
    }
}
