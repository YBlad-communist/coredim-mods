package net.coredim.mixin;

import net.coredim.CoreDimensions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class CoreDamageMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity)(Object)this;
        World world = entity.getEntityWorld();
        if (world.isClient()) return;
        if (world.getRegistryKey() != CoreDimensions.CORE_KEY) return;
        if (entity.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)) return;
        if (entity.age % 30 == 0) {
            entity.setFireTicks(60);
        }
    }
}