package net.lal.backrooms.lattice.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.lattice.OosnaEntity;
import net.lal.backrooms.momo.client.SlimeLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.WeakHashMap;

/** Oosna: many small boxes, posed by {@link OosnaRig}. */
public class OosnaRenderer extends MobRenderer<OosnaEntity, OosnaRenderState, EntityModel<OosnaRenderState>> {
    private static final Identifier SKIN = SlimeLayer.texture("oosna_real");
    private static final Map<OosnaEntity, OosnaStride> STRIDES = new WeakHashMap<>();

    public OosnaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SlimeLayer.Nothing<>(), .35f);
        addLayer(new Body(this));
    }

    /** Once a tick for each of him there is (OosnaClient). */
    public static void tick(OosnaEntity e) {
        STRIDES.computeIfAbsent(e, k -> new OosnaStride()).tick(e);
    }

    @Override
    public OosnaRenderState createRenderState() {
        return new OosnaRenderState();
    }

    /** His tentacles go a good way past the rest of him. */
    @Override
    protected AABB getBoundingBoxForCulling(OosnaEntity e, float pt) {
        return super.getBoundingBoxForCulling(e, pt).inflate(6);
    }

    @Override
    public void extractRenderState(OosnaEntity e, OosnaRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.reach = Mth.lerp(pt, e.reachO, e.reach);
        s.twitch = e.twitchTicks() / 14f;
        s.flinch = e.flinchTicks() / 10f;
        s.seed = e.getId() * 31;
        s.retract = Mth.lerp(pt, e.retractSO, e.retractS);
        Entity w = e.grabId() >= 0 ? e.level().getEntity(e.grabId()) : e.watching() >= 0 ? e.level().getEntity(e.watching()) : null;
        s.watching = w != null;
        if (w != null) {
            double dx = w.getX() - e.getX(), dz = w.getZ() - e.getZ(), dy = w.getEyeY() - (e.getY() + 2.2);
            double yaw = Math.toDegrees(Math.atan2(-dx, dz));                      // the world yaw of the player from him
            s.relYaw = (float) Math.toRadians(Mth.wrapDegrees(yaw - s.bodyRot));
            s.relPitch = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
        } else {
            s.relYaw = 0;
            s.relPitch = 0;
        }
        OosnaStride st = STRIDES.computeIfAbsent(e, k -> new OosnaStride());
        Entity after = e.lashId() >= 0 ? e.level().getEntity(e.lashId()) : null;
        if (after != null) st.follow(e, after, s.bodyRot, pt);
        st.into(s, pt);
    }

    @Override
    public Identifier getTextureLocation(OosnaRenderState s) {
        return SKIN;
    }

    private static final class Body extends RenderLayer<OosnaRenderState, EntityModel<OosnaRenderState>> {
        Body(RenderLayerParent<OosnaRenderState, EntityModel<OosnaRenderState>> parent) { super(parent); }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, OosnaRenderState s, float yRot, float xRot) {
            if (s.isInvisible) return;
            float[] v = OosnaRig.corners(s);
            int overlay = LivingEntityRenderer.getOverlayCoords(s, 0);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(SKIN), (p, vc) -> OosnaRig.MESH.draw(v, p, vc, light, overlay, 0xFFFFFFFF, false, 0));
        }
    }
}
