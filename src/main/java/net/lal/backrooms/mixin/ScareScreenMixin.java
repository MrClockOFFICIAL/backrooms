package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The death screen waits for the jumpscare to end, and nothing else opens meanwhile. */
@Mixin(Gui.class)
public class ScareScreenMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void backrooms$wait(Screen s, CallbackInfo ci) { if (Scares.holds(s)) ci.cancel(); }
}
