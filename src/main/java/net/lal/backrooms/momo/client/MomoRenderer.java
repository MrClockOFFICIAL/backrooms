package net.lal.backrooms.momo.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.AbstractMomo;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renders Momo and her apparitions identically (an apparition must be indistinguishable), in one of her three looks:
 * nearly always the real one ({@link MomoRig}), now and then the bird-human hybrid of Beta 1.0.01 or her original one from Alpha and Beta 1.0.
 * Which is hers is decided by who she is (her UUID), unless her config says otherwise.
 */
public class MomoRenderer extends MobRenderer<AbstractMomo, MomoRenderState, EntityModel<MomoRenderState>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momo.png");
    private static final Identifier CLASSIC = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momo_classic.png");
    private static final Identifier REAL = SlimeLayer.texture("momo_real");
    private final EntityModel<MomoRenderState> modern, classic, nothing = new SlimeLayer.Nothing<>();

    public MomoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MomoModel(ctx.bakeLayer(MomoModel.LAYER)), 0.3f);
        modern = model;
        classic = new MomoClassicModel(ctx.bakeLayer(MomoClassicModel.LAYER));
        addLayer(new MomoEyesLayer(this));
        addLayer(new Real(this));
    }

    /** Whether this Momo wears her original look. */
    public static boolean classic(AbstractMomo momo) {
        return MomoConfig.classicLook(momo.getUUID());
    }

    @Override
    public MomoRenderState createRenderState() {
        return new MomoRenderState();
    }

    @Override
    public void extractRenderState(AbstractMomo momo, MomoRenderState state, float partialTick) {
        super.extractRenderState(momo, state, partialTick);
        state.scare = null;
        state.momoState = momo.getMomoState();
        state.frozen = momo.isFrozen();
        state.seed = momo.getId();
        state.attack = momo.attackAnimTicks > 0 ? (momo.attackAnimTicks - partialTick) / 10f : 0;
        state.look = MomoConfig.look(momo.getUUID());
        state.dance = momo instanceof net.lal.backrooms.momo.MomoApparition a && a.dancing() ? Math.max(0, a.danceBeat(partialTick)) : -1;
    }

    @Override
    public void submit(MomoRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        model = switch (state.look) { case REAL -> nothing; case BIRD -> modern; case CLASSIC -> classic; };
        super.submit(state, pose, out, camera);
    }

    @Override
    public Identifier getTextureLocation(MomoRenderState state) {
        return switch (state.look) { case REAL -> REAL; case BIRD -> TEXTURE; case CLASSIC -> CLASSIC; };
    }

    /** Her real look: one smooth mesh, posed by {@link MomoRig}. */
    private static final class Real extends RenderLayer<MomoRenderState, EntityModel<MomoRenderState>> {
        Real(RenderLayerParent<MomoRenderState, EntityModel<MomoRenderState>> parent) { super(parent); }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, MomoRenderState s, float yRot, float xRot) {
            if (s.look != MomoConfig.Look.REAL || s.isInvisible) return;
            float[] v = MomoRig.corners(MomoRig.pose(s));
            int overlay = LivingEntityRenderer.getOverlayCoords(s, 0);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(REAL), (p, vc) -> MomoRig.MESH.draw(v, p, vc, light, overlay, 0xFFFFFFFF));
        }
    }
}
