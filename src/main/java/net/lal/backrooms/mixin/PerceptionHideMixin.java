package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.momo.mind.client.PerceptionClient;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;

/** A player gone, for one other player only: not drawn (they're still there, and still on the server). */
@Mixin(EntityRenderDispatcher.class)
public class PerceptionHideMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void backrooms$missing(E e, Frustum f, double x, double y, double z, float pt, CallbackInfoReturnable<Boolean> cir) {
        if (PerceptionClient.hidden(e) || net.lal.backrooms.scare.client.Scares.hides(e)) cir.setReturnValue(false);
    }
}
