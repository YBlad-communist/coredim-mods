package net.commandblockcraft.mixin;

import net.commandblockcraft.util.GravityHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class MoonGravityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void beforeTick(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.isRemoved()) return;
        if (self instanceof PlayerEntity) return;
        self.setNoGravity(GravityHelper.needsNoGravity(self));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void afterTick(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.isRemoved()) return;
        if (self instanceof PlayerEntity) return;
        if (!GravityHelper.needsLowGravity(self)) return;
        if (GravityHelper.needsZeroGravity(self)) return;
        
        Vec3d vel = self.getVelocity();
        if (vel.y > -0.4) {
            self.setVelocity(vel.x, vel.y - 0.01, vel.z);
        }
        self.fallDistance = 0;
    }
}