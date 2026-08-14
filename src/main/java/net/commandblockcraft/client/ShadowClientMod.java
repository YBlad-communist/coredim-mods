package net.commandblockcraft.client;

import net.commandblockcraft.shadow.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class ShadowClientMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.SHADOW, ctx -> new ShadowEntityRenderer(ctx));
    }
}
