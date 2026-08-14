package net.commandblockcraft;

import net.commandblockcraft.client.screen.ProgrammerScreen;
import net.commandblockcraft.screen.ProgrammerScreenHandler;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class CommandBlockCraftClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        HandledScreens.register(ModScreenHandlers.PROGRAMMER, ProgrammerScreen::new);
    }
}
