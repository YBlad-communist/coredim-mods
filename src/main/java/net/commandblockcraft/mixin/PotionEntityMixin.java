package net.commandblockcraft.mixin;

import net.commandblockcraft.particle.PlayerParticles;
import net.commandblockcraft.serum.CopperSerum;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.entity.projectile.thrown.PotionEntity")
public class PotionEntityMixin {

    @Inject(method = "onCollision(Lnet/minecraft/util/hit/HitResult;)V",
            at = @At("HEAD"))
    private void cureOnSplash(HitResult hitResult, CallbackInfo ci) {
        net.minecraft.entity.projectile.thrown.PotionEntity self =
                (net.minecraft.entity.projectile.thrown.PotionEntity) (Object) this;
        if (self.getEntityWorld() instanceof ServerWorld world) {
            ItemStack stack = self.getStack();
            PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
            if (contents == null || !CopperSerum.matchesPotion(contents)) return;

            Box box = self.getBoundingBox().expand(4.0, 2.0, 4.0);
            for (LivingEntity e : world.getNonSpectatingEntities(LivingEntity.class, box)) {
                if (e instanceof ServerPlayerEntity player) {
                    PlayerParticles.setEnabled(player.getUuid(), false);
                }
            }
        }
    }
}
