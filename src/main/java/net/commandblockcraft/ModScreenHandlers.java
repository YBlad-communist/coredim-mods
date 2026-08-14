package net.commandblockcraft;

import net.commandblockcraft.screen.ProgrammerScreenHandler;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public class ModScreenHandlers {

    public static final ScreenHandlerType<ProgrammerScreenHandler> PROGRAMMER =
        new ScreenHandlerType<>(ProgrammerScreenHandler::new, FeatureFlags.VANILLA_FEATURES);

    public static void register() {
        Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(CommandBlockCraftMod.MOD_ID, "programmer"),
            PROGRAMMER
        );
    }
}
