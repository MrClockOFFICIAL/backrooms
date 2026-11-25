package net.lal.backrooms.mixin;

import java.util.concurrent.CompletableFuture;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.lal.backrooms.client.IntercomClient;
import net.lal.backrooms.client.SkippingStream;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the intercom's broadcast start partway through a track, so everyone hears the same moment of it. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @WrapOperation(method = "play", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundBufferLibrary;getStream(Lnet/minecraft/resources/Identifier;Z)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<AudioStream> backrooms$startPartway(SoundBufferLibrary lib, Identifier path, boolean looping, Operation<CompletableFuture<AudioStream>> original,
                                                                  @Local(argsOnly = true) SoundInstance instance) {
        CompletableFuture<AudioStream> f = original.call(lib, path, looping);
        if (instance instanceof IntercomClient.Broadcast b && b.startAt > 0.5) return f.thenApply(s -> new SkippingStream(s, b.startAt));
        return f;
    }
}
