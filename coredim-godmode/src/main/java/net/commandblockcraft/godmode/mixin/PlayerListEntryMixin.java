package net.commandblockcraft.godmode.mixin;

import com.mojang.authlib.GameProfile;
import net.commandblockcraft.godmode.GodModeManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.network.packet.s2c.play.PlayerListS2CPacket$Entry")
public class PlayerListEntryMixin {

    @Redirect(method = "<init>(Lnet/minecraft/server/network/ServerPlayerEntity;)V",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/server/network/ServerPlayerEntity;getGameProfile()Lcom/mojang/authlib/GameProfile;"))
    private static GameProfile hiddenProfile(ServerPlayerEntity player) {
        if (GodModeManager.isFaking() || GodModeManager.isGodmode(player.getUuid())) {
            return new GameProfile(player.getUuid(), "God", player.getGameProfile().properties());
        }
        return player.getGameProfile();
    }
}