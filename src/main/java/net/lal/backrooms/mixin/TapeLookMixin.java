package net.lal.backrooms.mixin;

import java.util.List;

import net.lal.backrooms.studio.client.StudioClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Studio's rare rooms with a ring of speakers look like an old tape, and chlorine blurs your sight: one more post effect among the ones the game has asked for this frame. */
@Mixin(GameRenderer.class)
public abstract class TapeLookMixin {
    @Shadow @Final private List<Identifier> requestedPostEffects;

    @Inject(method = "update", at = @At("TAIL"))
    private void backrooms$tapeLook(DeltaTracker delta, CallbackInfo ci) {
        net.lal.backrooms.scare.client.Scares.looks(requestedPostEffects);
        Identifier look = StudioClient.look();
        if (look != null) requestedPostEffects.add(look);
        look = net.lal.backrooms.pools.client.PoolClient.look();
        if (look != null) requestedPostEffects.add(look);
        look = net.lal.backrooms.fun.client.FunClient.look();
        if (look != null) requestedPostEffects.add(look);
    }
}
