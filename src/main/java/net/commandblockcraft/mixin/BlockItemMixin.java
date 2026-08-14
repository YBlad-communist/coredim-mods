package net.commandblockcraft.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public class BlockItemMixin {

    @Inject(method = "canPlace", at = @At("HEAD"), cancellable = true)
    private void commandblockcraft$canPlace(net.minecraft.item.ItemPlacementContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        var item = context.getStack().getItem();
        if (item == Items.COMMAND_BLOCK || item == Items.REPEATING_COMMAND_BLOCK || item == Items.CHAIN_COMMAND_BLOCK) {
            cir.setReturnValue(true);
        }
    }
}