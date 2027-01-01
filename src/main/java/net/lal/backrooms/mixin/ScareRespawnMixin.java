package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Coming back by itself (that game rule) waits for the jumpscare too. */
@Mixin(LocalPlayer.class)
public class ScareRespawnMixin {
    @Inject(method = "respawn", at = @At("HEAD"), cancellable = true)
    private void backrooms$wait(CallbackInfo ci) { if (Scares.holdsRespawn()) ci.cancel(); }
}
