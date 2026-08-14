package net.commandblockcraft.mixin;

import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;
import net.minecraft.world.MoonPhase;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {

    private static final Identifier MOON_ID = Identifier.of("moon_dimension", "moon");
    private static final Identifier EARTH_ID = Identifier.of("commandblockcraft", "earth");

    @Shadow private SpriteAtlasTexture celestialAtlasTexture;
    @Unique private GpuBuffer earthVertexBuffer;
    @Unique private boolean earthBufferReady = false;

    @Invoker("createQuadVertexBuffer")
    private static GpuBuffer invokeCreateQuadVertexBuffer(String description, Sprite sprite) {
        throw new AssertionError("Mixin invoker not transformed");
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void onCreate(CallbackInfo ci) {
        try {
            Sprite sprite = this.celestialAtlasTexture.getSprite(EARTH_ID);
            this.earthVertexBuffer = invokeCreateQuadVertexBuffer("Earth", sprite);
            this.earthBufferReady = true;
        } catch (Exception e) {
            this.earthBufferReady = false;
        }
    }

    @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true)
    private void onRenderMoon(MoonPhase moonPhase, float alpha, MatrixStack matrices, CallbackInfo ci) {
        var world = MinecraftClient.getInstance().world;
        if (world != null && world.getRegistryKey().getValue().equals(MOON_ID)) {
            ci.cancel();
        }
    }

    @ModifyArg(method = "renderSun", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;setVertexBuffer(ILcom/mojang/blaze3d/buffers/GpuBuffer;)V"), index = 1)
    private GpuBuffer redirectSunBuffer(GpuBuffer buffer) {
        if (this.earthBufferReady) {
            var world = MinecraftClient.getInstance().world;
            if (world != null && world.getRegistryKey().getValue().equals(MOON_ID)) {
                return this.earthVertexBuffer;
            }
        }
        return buffer;
    }
}