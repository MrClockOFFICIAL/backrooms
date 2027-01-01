package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nor look round: when it lets go you're looking where you looked. */
@Mixin(MouseHandler.class)
public class ScareMouseMixin {
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void backrooms$held(double seconds, CallbackInfo ci) { if (Scares.unreal()) ci.cancel(); }
}
