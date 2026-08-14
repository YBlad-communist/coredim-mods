package net.commandblockcraft.mixin;

import net.commandblockcraft.serum.CopperSerum;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.recipe.BrewingRecipeRegistry;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrewingRecipeRegistry.class)
public class BrewingRecipeRegistryMixin {

    @Inject(method = "registerDefaults(Lnet/minecraft/recipe/BrewingRecipeRegistry$Builder;)V",
            at = @At("TAIL"))
    private static void addCopperSerumRecipe(BrewingRecipeRegistry.Builder builder, CallbackInfo ci) {
        Registries.POTION.getEntry(CopperSerum.POTION_ID)
                .ifPresent(serumEntry -> builder.registerPotionRecipe(
                        Potions.FIRE_RESISTANCE,
                        Items.COPPER_INGOT,
                        serumEntry));
    }
}
