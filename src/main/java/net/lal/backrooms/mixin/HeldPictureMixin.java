package net.lal.backrooms.mixin;

import net.lal.backrooms.pipes.client.HeldPicture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On the way into Pipe Dreams and out of it, the loading screen is the last thing you saw. */
@Mixin(LevelLoadingScreen.class)
public class HeldPictureMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void backrooms$held(GuiGraphicsExtractor g, int mx, int my, float t, CallbackInfo ci) { if (HeldPicture.instead(g)) ci.cancel(); }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void backrooms$quiet(GuiGraphicsExtractor g, int mx, int my, float t, CallbackInfo ci) { if (HeldPicture.instead(g)) ci.cancel(); }
}
