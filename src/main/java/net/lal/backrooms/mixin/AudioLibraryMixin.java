package net.lal.backrooms.mixin;

import com.mojang.blaze3d.audio.Library;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.fun.client.FunDull;

@Mixin(Library.class)
public class AudioLibraryMixin {
    @Inject(method = "init", at = @At("HEAD"))
    private void backrooms$new(CallbackInfo ci) { FunDull.forget(); net.lal.backrooms.client.MillEcho.forget(); }
}
