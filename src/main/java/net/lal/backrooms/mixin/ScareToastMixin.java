package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No pop-ups over a jumpscare. */
@Mixin(ToastManager.class)
public class ScareToastMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void backrooms$noToast(CallbackInfo ci) { if (Scares.active()) ci.cancel(); }
}
