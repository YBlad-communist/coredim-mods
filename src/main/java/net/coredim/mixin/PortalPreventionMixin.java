package net.coredim.mixin;

import net.commandblockcraft.PortalUnlockManager;
import net.coredim.CoreDimensions;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FlintAndSteelItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.dimension.NetherPortal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(FlintAndSteelItem.class)
public class PortalPreventionMixin {
    @Inject(method = "useOnBlock", at = @At("HEAD"), cancellable = true)
    private void onUseOnBlock(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        World world = context.getWorld();
        if (world.isClient()) return;
        if (world.getRegistryKey() != World.OVERWORLD) return;

        if (PortalUnlockManager.isUnlocked()) return;

        BlockPos firePos = context.getBlockPos().offset(context.getSide());
        Direction facing = context.getHorizontalPlayerFacing();
        Direction.Axis axis = facing.getAxis().isHorizontal()
            ? facing.rotateYCounterclockwise().getAxis()
            : Direction.Type.HORIZONTAL.randomAxis(world.random);

        Optional<NetherPortal> portal = NetherPortal.getNewPortal(world, firePos, axis);
        if (portal.isPresent()) {
            PlayerEntity player = context.getPlayer();
            if (player != null) {
                player.sendMessage(Text.literal("§cЗдесь достаточно холодно, спуститесь ниже..."), true);
            }
            cir.setReturnValue(ActionResult.FAIL);
        }
    }
}
