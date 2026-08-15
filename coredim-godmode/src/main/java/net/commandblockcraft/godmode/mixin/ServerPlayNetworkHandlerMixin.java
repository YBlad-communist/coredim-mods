package net.commandblockcraft.godmode.mixin;

import net.commandblockcraft.godmode.GodModeManager;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerPlayNetworkHandler.class)
public class ServerPlayNetworkHandlerMixin {

    @Shadow
    @Final
    private ServerPlayerEntity player;

    @Redirect(method = "cleanUp",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/PlayerManager;broadcast(Lnet/minecraft/text/Text;Z)V"))
    private void suppressLeaveBroadcast(PlayerManager instance, Text text, boolean overlay) {
        if (GodModeManager.isGodmode(this.player.getUuid())) {
            return;
        }
        instance.broadcast(text, overlay);
    }
}
