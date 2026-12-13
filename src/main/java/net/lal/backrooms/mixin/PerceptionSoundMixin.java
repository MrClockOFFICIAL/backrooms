package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.momo.mind.client.PerceptionClient;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;

/** The silence: while it lasts, nothing but your own sounds is heard; and, when high, the far-off ones go missing now and then. */
@Mixin(SoundManager.class)
public class PerceptionSoundMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void backrooms$silence(SoundInstance s, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (PerceptionClient.muted(s) || net.lal.backrooms.client.WeedClient.dulls(s)) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
