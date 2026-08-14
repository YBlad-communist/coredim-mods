package net.coredim.mixin;

import net.coredim.CoreDimensions;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFireBlock.class)
public class NetherPortalOpenMixin {
    @Inject(method = "isOverworldOrNether", at = @At("RETURN"), cancellable = true)
    private static void onIsOverworldOrNether(World world, CallbackInfoReturnable<Boolean> cir) {
        if (world.getRegistryKey() == CoreDimensions.CORE_KEY) {
            cir.setReturnValue(true);
        }
    }
}
