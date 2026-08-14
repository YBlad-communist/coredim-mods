package net.commandblockcraft.mixin;

import net.commandblockcraft.moon.ModDimensions;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(EnderPearlEntity.class)
public class EnderPearlMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void commandblockcraft$onTick(CallbackInfo ci) {
        EnderPearlEntity pearl = (EnderPearlEntity) (Object) this;
        if (!(pearl.getOwner() instanceof ServerPlayerEntity player)) return;

        var world = (ServerWorld) player.getEntityWorld();

        // Moon → Overworld return: pearl above Y=400 on the moon
        if (world.getRegistryKey().equals(ModDimensions.MOON_WORLD_KEY)) {
            if (pearl.getY() >= 400) {
                ServerWorld overworld = world.getServer().getWorld(World.OVERWORLD);
                if (overworld != null) {
                    player.teleport(overworld, player.getX(), 300, player.getZ(), Set.of(), player.getYaw(), player.getPitch(), false);
                    pearl.discard();
                    ci.cancel();
                }
            }
            return;
        }

        // Only works from Overworld
        if (!world.getRegistryKey().equals(World.OVERWORLD)) return;

        // Below Y=250 — normal pearl
        if (pearl.getY() < 250) return;

        // Y=250..500 — rocket mode (noclip, fly up)
        pearl.noClip = true;
        pearl.setNoGravity(true);

        if (pearl.getY() < 500) {
            pearl.setVelocity(0, 4.0, 0);
            pearl.velocityDirty = true;
            return;
        }

        // Y >= 500 — teleport to moon if night (16000-20000 ticks)
        ServerWorld overworld = world.getServer().getWorld(World.OVERWORLD);
        if (overworld == null) return;

        long timeOfDay = overworld.getTimeOfDay() % 24000;
        if (timeOfDay < 16000 || timeOfDay >= 20000) return;

        ServerWorld moonWorld = world.getServer().getWorld(ModDimensions.MOON_WORLD_KEY);
        if (moonWorld != null) {
            player.teleport(moonWorld, 0, 300, 0, Set.of(), player.getYaw(), player.getPitch(), false);
            pearl.discard();
            ci.cancel();
        }
    }
}
