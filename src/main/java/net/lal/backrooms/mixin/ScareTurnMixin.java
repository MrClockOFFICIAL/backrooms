package net.lal.backrooms.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In a jumpscare something can hang upside down, or be bigger than it is. */
@Mixin(EntityRenderDispatcher.class)
public class ScareTurnMixin {
    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private <S extends EntityRenderState> void backrooms$turned(S s, CameraRenderState c, double x, double y, double z, PoseStack pose, SubmitNodeCollector out, CallbackInfo ci) { Scares.turn(s, pose); }
}
