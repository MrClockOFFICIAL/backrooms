package net.lal.backrooms.mixin;

import net.lal.backrooms.client.DiseaseShake;
import net.lal.backrooms.scare.client.Scares;
import net.lal.backrooms.scare.client.Shot;
import net.minecraft.client.Camera;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fisher Mill's Disease shakes your vision: once the camera has lined up with you, it's nudged off a little. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    public abstract float yRot();

    @Shadow
    public abstract float xRot();

    @Shadow
    protected abstract void setPosition(net.minecraft.world.phys.Vec3 p);

    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;

    /** A jumpscare has the lens to itself. */
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void backrooms$scareFov(float partialTick, CallbackInfoReturnable<Float> cir) { if (Scares.active()) cir.setReturnValue(Scares.shot().fov); }

    /** And whatever kills you comes nearer to it than anything else may. */
    @ModifyArg(method = "setupPerspective", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"), index = 0)
    private float backrooms$near(float near) { return Scares.active() ? .01f : near; }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void backrooms$still(net.minecraft.client.renderer.state.level.CameraRenderState state, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        if (!Scares.active()) return;
        state.entityRenderState.isLiving = state.entityRenderState.isPlayer = state.entityRenderState.isDeadOrDying = false;     // no bobbing, no hurt tilt, no falling over
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void backrooms$diseaseShake(float partialTick, CallbackInfo ci) {
        if (Scares.active()) {
            Scares.frame();
            Shot s = Scares.shot();
            setRotation(s.yaw, s.pitch);
            rotation.rotateZ((float) Math.toRadians(s.roll));
            forwards.set(0, 0, -1).rotate(rotation);
            up.set(0, 1, 0).rotate(rotation);
            left.set(-1, 0, 0).rotate(rotation);
            setPosition(s.lens);
            return;
        }
        float[] o = DiseaseShake.offset(partialTick), v = net.lal.backrooms.momo.phone.client.PhoneFxClient.offset(partialTick), d = net.lal.backrooms.facility.client.FacilityClient.offset(partialTick);
        o[0] += v[0] + d[0];
        o[1] += v[1] + d[1];
        if (o[0] != 0 || o[1] != 0) setRotation(yRot() + o[0], xRot() + o[1]);
    }
}
