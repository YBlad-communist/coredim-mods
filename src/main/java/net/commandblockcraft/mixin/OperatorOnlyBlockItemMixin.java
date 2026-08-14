package net.commandblockcraft.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.Items;
import net.minecraft.item.OperatorOnlyBlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OperatorOnlyBlockItem.class)
public class OperatorOnlyBlockItemMixin {

    @Inject(method = "getPlacementState", at = @At("HEAD"), cancellable = true)
    private void commandblockcraft$getPlacementState(ItemPlacementContext context, CallbackInfoReturnable<BlockState> cir) {
        var item = context.getStack().getItem();
        if (item == Items.COMMAND_BLOCK || item == Items.REPEATING_COMMAND_BLOCK || item == Items.CHAIN_COMMAND_BLOCK) {
            var block = ((OperatorOnlyBlockItem)(Object)this).getBlock();
            cir.setReturnValue(block.getPlacementState(context));
        }
    }
}