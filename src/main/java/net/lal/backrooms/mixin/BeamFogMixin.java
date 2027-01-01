package net.lal.backrooms.mixin;

import java.nio.ByteBuffer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.lal.backrooms.lights.client.BeamLights;
import net.lal.backrooms.lights.client.BeamShaders;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The lights people carry, written after the fog, once a frame, from where the camera is in that same frame. */
@Mixin(FogRenderer.class)
public abstract class BeamFogMixin {
    @Unique private boolean backrooms$world;

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140SizeCalculator;get()I"))
    private static int backrooms$size(int size) {
        return Math.max(size, BeamShaders.SIZE);
    }

    @Inject(method = "updateBuffer(Lnet/minecraft/client/renderer/fog/FogData;)V", at = @At("HEAD"))
    private void backrooms$world(FogData fog, CallbackInfo ci) { backrooms$world = true; }

    @Inject(method = "updateBuffer(Lnet/minecraft/client/renderer/fog/FogData;)V", at = @At("RETURN"))
    private void backrooms$done(FogData fog, CallbackInfo ci) { backrooms$world = false; }

    @Inject(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("RETURN"))
    private void backrooms$lights(ByteBuffer to, int at, Vector4f color, float a, float b, float c, float d, float e, float f, CallbackInfo ci) {
        BeamLights.write(to, at + BeamShaders.OFFSET, backrooms$world);
        to.position(at + BeamShaders.SIZE);
    }
}
