package net.lal.backrooms.mixin;

import net.lal.backrooms.longstair.client.StairClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The endless staircase's glare, and the dark in its lifts: under everything on the screen, and there with the display hidden (F1) too. */
@Mixin(Hud.class)
public class HudUnderMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void backrooms$under(GuiGraphicsExtractor g, DeltaTracker t, CallbackInfo ci) {
        if (net.lal.backrooms.scare.client.Scares.over(g)) { ci.cancel(); return; }
        StairClient.under(g);
        net.lal.backrooms.pipes.client.HeldPicture.over(g);
    }
}
