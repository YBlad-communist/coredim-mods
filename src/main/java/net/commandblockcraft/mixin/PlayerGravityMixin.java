package net.commandblockcraft.mixin;

import net.commandblockcraft.util.GravityHelper;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public class PlayerGravityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void beforeTick(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self.isRemoved()) return;
        self.setNoGravity(GravityHelper.needsNoGravity(self));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void afterTick(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self.isRemoved()) return;
        if (!GravityHelper.needsLowGravity(self)) return;
        if (GravityHelper.needsZeroGravity(self)) return;
        
        var vel = self.getVelocity();
        if (vel.y > -0.4) {
            self.setVelocity(vel.x, vel.y - 0.01, vel.z);
        }
        self.fallDistance = 0;
    }
}