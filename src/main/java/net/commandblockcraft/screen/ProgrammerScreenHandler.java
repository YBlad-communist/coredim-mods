package net.commandblockcraft.screen;

import net.commandblockcraft.ModBlocks;
import net.commandblockcraft.ModItems;
import net.commandblockcraft.ModScreenHandlers;
import net.commandblockcraft.block.ProgrammerBlockEntity;
import net.commandblockcraft.util.CommandWhitelist;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;

public class ProgrammerScreenHandler extends ScreenHandler {

    private final ProgrammerBlockEntity programmer;

    public ProgrammerScreenHandler(int syncId, PlayerInventory playerInventory, ProgrammerBlockEntity programmer) {
        super(ModScreenHandlers.PROGRAMMER, syncId);
        this.programmer = programmer;

        addSlot(new Slot(programmer, 0, 26, 35) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isOf(ModItems.COMMAND_MODULE);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public ProgrammerScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new ProgrammerBlockEntity(BlockPos.ORIGIN, ModBlocks.PROGRAMMER.getDefaultState()));
    }

    public String flash(String command, PlayerEntity player) {
        if (!command.startsWith("/")) command = "/" + command;

        if (!programmer.canPlayerUse(player)) {
            return "Вы слишком далеко от терминала.";
        }

        ItemStack module = programmer.getModule();
        if (module.isEmpty() || !module.isOf(ModItems.COMMAND_MODULE)) {
            return "Вставьте Командный модуль в слот.";
        }

        if (!CommandWhitelist.isAllowed(command)) {
            return "Доступны только: give, tp, dim, time, tick, weather, locate";
        }

        NbtCompound nbt = new NbtCompound();
        nbt.putString("command", command);
        nbt.putString("flashedBy", player.getName().getString());
        nbt.putString("flashedByUuid", player.getUuid().toString());
        module.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        programmer.markDirty();
        return null;
    }

    public String getCommand() {
        ItemStack module = programmer.getModule();
        if (module.isEmpty()) return "";
        NbtComponent data = module.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return "";
        NbtCompound nbt = data.copyNbt();
        return nbt.contains("command") ? nbt.getString("command").orElse("") : "";
    }

    public boolean hasModule() {
        ItemStack stack = getSlot(0).getStack();
        return !stack.isEmpty() && stack.isOf(ModItems.COMMAND_MODULE);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack stack = slot.getStack();
            result = stack.copy();
            if (slotIndex == 0) {
                if (!insertItem(stack, 1, 37, true)) return ItemStack.EMPTY;
            } else {
                if (stack.isOf(ModItems.COMMAND_MODULE)) {
                    if (!insertItem(stack, 0, 1, false)) return ItemStack.EMPTY;
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
        }
        return result;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return programmer.canPlayerUse(player);
    }
}
