package net.lal.backrooms.mixin;

import net.lal.backrooms.client.DiseaseShake;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fisher Mill's Disease shakes your vision: once the camera has lined up with you, it's nudged off a little. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    public abstract float yRot();

    @Shadow
    public abstract float xRot();

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void backrooms$diseaseShake(float partialTick, CallbackInfo ci) {
        float[] o = DiseaseShake.offset(partialTick), v = net.lal.backrooms.momo.phone.client.PhoneFxClient.offset(partialTick);
        o[0] += v[0];
        o[1] += v[1];
        if (o[0] != 0 || o[1] != 0) setRotation(yRot() + o[0], xRot() + o[1]);
    }
}
