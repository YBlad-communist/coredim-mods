package net.commandblockcraft.block;

import net.commandblockcraft.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;

public class ProgrammerBlockEntity extends BlockEntity implements Inventory {

    private static final String COMMAND_KEY = "command";
    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(1, ItemStack.EMPTY);

    public ProgrammerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PROGRAMMER, pos, state);
    }

    public String getCommand() {
        ItemStack module = getModule();
        if (module.isEmpty()) return "";
        NbtComponent data = module.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return "";
        NbtCompound nbt = data.copyNbt();
        return nbt.contains(COMMAND_KEY) ? nbt.getString(COMMAND_KEY).orElse("") : "";
    }

    public void setCommand(String command) {
        ItemStack module = getModule();
        if (module.isEmpty()) return;
        NbtCompound nbt = new NbtCompound();
        nbt.putString(COMMAND_KEY, command);
        module.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
        }
    }

    public ItemStack getModule() {
        return inventory.get(0);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        Inventories.readData(view, inventory);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, inventory);
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup) {
        return createNbt(lookup);
    }

    @Override
    public int size() { return 1; }

    @Override
    public boolean isEmpty() { return inventory.get(0).isEmpty(); }

    @Override
    public ItemStack getStack(int slot) { return inventory.get(slot); }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack result = Inventories.splitStack(inventory, slot, amount);
        if (!result.isEmpty()) markDirty();
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(inventory, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        inventory.set(slot, stack);
        if (stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
        markDirty();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return world == null || pos.isWithinDistance(player.getBlockPos(), 4.5);
    }

    @Override
    public void clear() { inventory.clear(); }
}
