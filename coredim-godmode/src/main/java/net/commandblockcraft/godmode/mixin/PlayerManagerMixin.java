package net.commandblockcraft.godmode.mixin;

import net.commandblockcraft.godmode.GodModeManager;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mixin(PlayerManager.class)
public class PlayerManagerMixin {

    private ServerPlayerEntity godModeJoining;

    @Inject(method = "onPlayerConnect", at = @At("HEAD"))
    private void captureJoining(ClientConnection connection, ServerPlayerEntity player,
                                ConnectedClientData clientData, CallbackInfo ci) {
        this.godModeJoining = player;
    }

    @Redirect(method = "onPlayerConnect",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/PlayerManager;broadcast(Lnet/minecraft/text/Text;Z)V"))
    private void suppressJoinBroadcast(PlayerManager instance, Text text, boolean overlay) {
        if (this.godModeJoining != null && GodModeManager.isGodmode(this.godModeJoining.getUuid())) {
            return;
        }
        instance.broadcast(text, overlay);
    }
}
