package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nor hit or use anything. */
@Mixin(Minecraft.class)
public class ScareKeysMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void backrooms$held(CallbackInfo ci) { if (Scares.unreal()) ci.cancel(); }
}
