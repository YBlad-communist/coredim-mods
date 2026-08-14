package net.commandblockcraft.mixin;

import net.commandblockcraft.CommandBlockCraftMod;
import net.commandblockcraft.ModItems;
import net.commandblockcraft.moon.ModDimensions;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityAirMixin {

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void onBaseTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayerEntity player)) return;
        if (player.getEntityWorld().isClient()) return;
        if (player.isCreative() || player.isSpectator()) return;

        var world = player.getEntityWorld();
        boolean onMoon = world.getRegistryKey().equals(ModDimensions.MOON_WORLD_KEY);
        boolean isOverworld = world.getRegistryKey() == World.OVERWORLD;
        if (!onMoon && !isOverworld) return;

        boolean highAltitude = isOverworld && player.getBlockY() > 300;
        if (!onMoon && !highAltitude) return;

        boolean hasSuit = player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.SPACE_SUIT);
        if (onMoon && hasSuit) return;

        int air = player.getAir();
        if (air <= 0) {
            if (player.age % 20 == 0) {
                player.damage(player.getEntityWorld(), player.getDamageSources().drown(), 4.0f);
            }
        } else {
            player.setAir(air - 10);
        }
        
        if (player.age % 100 == 0) {
            CommandBlockCraftMod.LOGGER.info("[Air] Player={} Air={} OnMoon={} HighAlt={} Suit={}", 
                player.getName().getString(), air, onMoon, highAltitude, hasSuit);
        }
    }
}
