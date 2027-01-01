package net.lal.backrooms.level94.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.AnimationEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

public class AnimationRenderer extends MobRenderer<AnimationEntity, AnimationRenderState, AnimationModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/animation.png");
    /** The shades: as painted, bluer, greener, paler, darker. */
    private static final int[] SHADES = {0xFFFFFFFF, 0xFFCFE6FF, 0xFFE4FFD2, 0xFFFFF6EC, 0xFFB4C8C4};
    /** The least light it's ever drawn with: a faint glow of its own, so you can make one out on a far hill at night. */
    private static final int GLOW = 5;

    public AnimationRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new AnimationModel(), 0.4f);
        addLayer(new Figure(this));
    }

    /** The figure itself (its model's parts are empty: see AnimationModel.draw). */
    private static final class Figure extends RenderLayer<AnimationRenderState, AnimationModel> {
        Figure(AnimationRenderer r) {
            super(r);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector out, int light, AnimationRenderState s, float yRot, float xRot) {
            if (s.isInvisible) return;
            AnimationModel model = getParentModel();
            int overlay = LivingEntityRenderer.getOverlayCoords(s, 0), color = SHADES[Math.floorMod(s.variant, SHADES.length)];
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> {
                model.setupAnim(s);
                model.draw(p, vc, light, overlay, color);
            });
        }
    }

    @Override
    public AnimationRenderState createRenderState() {
        return new AnimationRenderState();
    }

    @Override
    public void extractRenderState(AnimationEntity e, AnimationRenderState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.variant = e.getVariant();
        s.seed = e.getId();
        s.frozen = e.isFrozen();
        s.duck = Mth.lerp(partialTick, e.duckO, e.duck);
        s.rush = Mth.lerp(partialTick, e.rushO, e.rush);
        s.stare = Mth.lerp(partialTick, e.stareAnimO, e.stareAnim);
        s.lightCoords = LightCoordsUtil.withBlock(s.lightCoords, Math.max(GLOW, LightCoordsUtil.block(s.lightCoords)));
        if (s.frozen) {                                                     // held where it was
            s.ageInTicks = e.getId() * 7;
            s.walkAnimationSpeed = 0;
        }
    }

    @Override
    protected void scale(AnimationRenderState s, PoseStack pose) {
        float k = AnimationModel.tall(s.variant);
        pose.scale(k, k, k);
    }

    @Override
    public Identifier getTextureLocation(AnimationRenderState s) {
        return TEX;
    }
}
