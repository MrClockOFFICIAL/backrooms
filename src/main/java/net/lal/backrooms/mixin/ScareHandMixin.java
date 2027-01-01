package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What you held isn't in the picture any more. */
@Mixin(GameRenderer.class)
public class ScareHandMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void backrooms$noHand(CallbackInfo ci) { if (Scares.active()) ci.cancel(); }
}
