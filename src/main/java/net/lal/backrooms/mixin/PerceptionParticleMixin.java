package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.momo.mind.client.PerceptionClient;
import net.minecraft.client.particle.ParticleEngine;

/** The frozen moment: particles hang where they are. */
@Mixin(ParticleEngine.class)
public class PerceptionParticleMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void backrooms$freeze(CallbackInfo ci) {
        if (PerceptionClient.frozen()) ci.cancel();
    }
}
