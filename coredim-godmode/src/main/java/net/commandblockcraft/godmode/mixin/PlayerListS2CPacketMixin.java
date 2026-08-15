package net.commandblockcraft.godmode.mixin;

import net.commandblockcraft.godmode.GodModeManager;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;

@Mixin(PlayerListS2CPacket.class)
public class PlayerListS2CPacketMixin {

    private static final ThreadLocal<Boolean> GUARD = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "entryFromPlayer", at = @At("HEAD"), cancellable = true)
    private static void hideGods(Collection<ServerPlayerEntity> players,
                                 CallbackInfoReturnable<PlayerListS2CPacket> cir) {
        if (Boolean.TRUE.equals(GUARD.get())) return;
        boolean anyGod = players.stream().anyMatch(p -> GodModeManager.isGodmode(p.getUuid()));
        if (!anyGod) return;
        List<ServerPlayerEntity> filtered = players.stream()
                .filter(p -> !GodModeManager.isGodmode(p.getUuid()))
                .toList();
        GUARD.set(Boolean.TRUE);
        try {
            cir.setReturnValue(PlayerListS2CPacket.entryFromPlayer(filtered));
        } finally {
            GUARD.remove();
        }
    }
}