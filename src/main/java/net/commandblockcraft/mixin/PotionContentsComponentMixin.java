package net.commandblockcraft.mixin;

import net.commandblockcraft.particle.PlayerParticles;
import net.commandblockcraft.serum.CopperSerum;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.potion.Potion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

@Mixin(PotionContentsComponent.class)
public class PotionContentsComponentMixin {

    @Inject(method = "createStack(Lnet/minecraft/item/Item;Lnet/minecraft/registry/entry/RegistryEntry;)Lnet/minecraft/item/ItemStack;",
            at = @At("RETURN"), cancellable = true)
    private static void onSerumStack(net.minecraft.item.Item item,
                                     RegistryEntry<Potion> potion,
                                     CallbackInfoReturnable<ItemStack> cir) {
        if (!CopperSerum.isSerum(potion)) return;
        ItemStack stack = cir.getReturnValue();
        PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (contents == null) return;
        PotionContentsComponent styled = new PotionContentsComponent(
                Optional.of(potion),
                Optional.of(CopperSerum.COLOR),
                List.of(),
                Optional.empty());
        stack.set(DataComponentTypes.POTION_CONTENTS, styled);
        stack.set(DataComponentTypes.CUSTOM_NAME, net.minecraft.text.Text.literal(CopperSerum.NAME));
        cir.setReturnValue(stack);
    }

    @Inject(method = "apply(Lnet/minecraft/entity/LivingEntity;F)V",
            at = @At("HEAD"))
    private void onSerumApply(LivingEntity entity, float amplifier, CallbackInfo ci) {
        PotionContentsComponent self = (PotionContentsComponent) (Object) this;
        if (entity instanceof ServerPlayerEntity player && CopperSerum.matchesPotion(self)) {
            PlayerParticles.setEnabled(player.getUuid(), false);
        }
    }
}
