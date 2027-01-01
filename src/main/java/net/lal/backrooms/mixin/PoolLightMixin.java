package net.lal.backrooms.mixin;

import net.lal.backrooms.pools.client.PoolClient;
import net.lal.backrooms.studio.client.StudioClient;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Light that is everywhere in a place, taken away. The Studio's rooms, with their lights switched off; and the poolrooms' floors under the deck: the light that is everywhere in the dimension fades with depth, so only the lamps are left. */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class PoolLightMixin {
    @Inject(method = "extract", at = @At("RETURN"), require = 0)
    private void backrooms$deep(LightmapRenderState state, float partial, CallbackInfo ci) {
        float l = net.lal.backrooms.scare.client.Scares.lights();                                  // a jumpscare that puts the lights out
        if (l < 1 && state.needsUpdate) {
            state.blockFactor *= l;
            state.skyFactor *= l;
            state.nightVisionEffectIntensity *= l;
            state.brightness *= l;
            if (state.ambientColor != null) state.ambientColor = new Vector3f(state.ambientColor).mul(l);
            return;
        }
        float s = net.lal.backrooms.longstair.client.StairClient.ambient();                    // the endless staircase: by the number of the step
        if (s != 1 && state.ambientColor != null) state.ambientColor = new Vector3f(state.ambientColor).mul(s);
        float k = Math.max(Math.max(PoolClient.dark(), StudioClient.dark()), net.lal.backrooms.fisher_mill.client.TornDark.dark());
        if (k > 0.01f && state.ambientColor != null) state.ambientColor = new Vector3f(state.ambientColor).mul(1 - k);
        else if (PoolClient.floor() == 1 && state.ambientColor != null) state.ambientColor = new Vector3f(state.ambientColor).mul(1.45f, 1.36f, 1.16f);      // the Roof: brighter, and warm
    }
}
