package net.commandblockcraft.godmode.mixin;

import net.commandblockcraft.godmode.GodModeManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin {

    private boolean isGodmodeSelf() {
        return GodModeManager.isGodmode(((ServerPlayerEntity) (Object) this).getUuid());
    }

    @Redirect(method = "onDeath",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/PlayerManager;broadcast(Lnet/minecraft/text/Text;Z)V"))
    private void suppressDeathBroadcast(PlayerManager instance, Text text, boolean overlay) {
        if (isGodmodeSelf()) return;
        instance.broadcast(text, overlay);
    }

    @Redirect(method = "onDeath",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/PlayerManager;sendToTeam(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/text/Text;)V"))
    private void suppressDeathToTeam(PlayerManager instance, PlayerEntity player, Text text) {
        if (isGodmodeSelf()) return;
        instance.sendToTeam(player, text);
    }

    @Redirect(method = "onDeath",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/PlayerManager;sendToOtherTeams(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/text/Text;)V"))
    private void suppressDeathToOtherTeams(PlayerManager instance, PlayerEntity player, Text text) {
        if (isGodmodeSelf()) return;
        instance.sendToOtherTeams(player, text);
    }
}
