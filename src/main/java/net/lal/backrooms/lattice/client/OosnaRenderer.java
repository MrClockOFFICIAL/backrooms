package net.lal.backrooms.lattice.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lattice.OosnaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class OosnaRenderer extends MobRenderer<OosnaEntity, OosnaRenderState, OosnaModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/oosna.png");

    public OosnaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new OosnaModel(ctx.bakeLayer(OosnaModel.LAYER)), 0.35f);
    }

    @Override
    public OosnaRenderState createRenderState() {
        return new OosnaRenderState();
    }

    @Override
    public void extractRenderState(OosnaEntity e, OosnaRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.glow = e.glow();
        s.reach = Mth.lerp(pt, e.reachO, e.reach);
        s.twitch = e.twitchTicks() / 14f;
        s.flinch = e.flinchTicks() / 10f;
        s.seed = e.getId() * 31;
        s.gait = e.gait();
        s.stridePos = s.walkAnimationPos;
        s.strideSpeed = Math.clamp(s.walkAnimationSpeed, 0, 1);
        if (s.gait > 0 && s.strideSpeed < 0.3f) {
            s.strideSpeed = 1f;
            s.stridePos = s.ageInTicks * (s.gait == 2 ? 0.9f : 0.5f);
        }
        s.retract = Mth.lerp(pt, e.retractSO, e.retractS);
        Entity w = e.grabId() >= 0 ? e.level().getEntity(e.grabId()) : e.watching() >= 0 ? e.level().getEntity(e.watching()) : null;
        s.watching = w != null;
        if (w != null) {
            double dx = w.getX() - e.getX(), dz = w.getZ() - e.getZ(), dy = w.getEyeY() - (e.getY() + 2.2);
            double yaw = Math.toDegrees(Math.atan2(-dx, dz));                      // the world yaw of the player from him
            s.relYaw = (float) Math.toRadians(Mth.wrapDegrees(yaw - s.bodyRot));
            s.relPitch = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
            s.grabSide = e.grabId() >= 0 ? (s.relYaw > 0 ? 1 : 0) : -1;
        }
        s.lash = false;
        Entity lt = e.lashId() >= 0 ? e.level().getEntity(e.lashId()) : null;
        if (lt != null && e.tipS > 0.02f) {
            s.lash = true;
            s.lashSide = e.lashSideSynced();
            Vec3 sh = OosnaEntity.shoulderOffset(s.bodyRot, s.lashSide);
            Vec3 pos = e.getPosition(pt);
            Vec3 c = lt.getPosition(pt).add(0, lt.getBbHeight() * 0.55, 0).subtract(pos);       // the target's middle, from his feet
            Vec3 dir = c.subtract(sh);
            Vec3 tip = e.grabId() >= 0 ? c : sh.add(dir.normalize().scale(Mth.lerp(pt, e.tipSO, e.tipS)));
            s.shX = sh.x; s.shY = sh.y; s.shZ = sh.z;
            s.tipX = tip.x; s.tipY = tip.y; s.tipZ = tip.z;
        }
    }

    @Override
    public Identifier getTextureLocation(OosnaRenderState s) {
        return TEX;
    }
}
