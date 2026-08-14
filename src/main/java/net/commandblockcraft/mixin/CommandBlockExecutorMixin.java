package net.commandblockcraft.mixin;

import net.commandblockcraft.ModuleData;
import net.commandblockcraft.util.CommandWhitelist;
import net.minecraft.block.CommandBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.CommandBlockExecutor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandBlock.class)
public class CommandBlockExecutorMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private void commandblockcraft$onExecute(BlockState state, ServerWorld world, BlockPos pos, CommandBlockExecutor executor, boolean hasCommand, CallbackInfo ci) {
        if (ModuleData.isSculkInstalled(world.getRegistryKey(), pos)) {
            ci.cancel();
            for (ServerPlayerEntity player : world.getPlayers()) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 200, 0));
            }
            world.playSound(null, pos, SoundEvents.ENTITY_WARDEN_DIG, SoundCategory.HOSTILE, 1.0f, 1.0f);
            return;
        }

        if (ModuleData.isInstalled(world.getRegistryKey(), pos)) {
            ci.cancel();

            String flashedCommand = ModuleData.getFlashedCommand(world.getRegistryKey(), pos);
            if (flashedCommand != null && !flashedCommand.isEmpty() && CommandWhitelist.isAllowed(flashedCommand)) {
                ServerCommandSource source = world.getServer().getCommandSource().withPosition(pos.toCenterPos());
                world.getServer().getCommandManager().parseAndExecute(source, flashedCommand);
            }
        }
    }
}
