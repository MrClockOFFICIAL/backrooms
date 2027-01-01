package net.lal.backrooms.mixin;

import com.mojang.blaze3d.audio.Channel;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.fun.client.FunDull;

/** Muffles what you hear with your head in a ball pit or the smoke. */
@Mixin(Channel.class)
public class ChannelMixin {
    @Shadow @Final private int source;

    @Inject(method = {"play", "setVolume"}, at = @At("HEAD"))
    private void backrooms$dull(CallbackInfo ci) { FunDull.on(source); net.lal.backrooms.client.MillEcho.on(source); }
}
