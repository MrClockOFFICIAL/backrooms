package net.lal.backrooms.level1.client;

import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.SmilerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Its face at full brightness, always; the rest of it only as much as there's light on it: in the dark there's nothing there at all. */
public class SmilerRenderer extends MobRenderer<SmilerEntity, SmilerRenderState, SmilerModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/smiler.png");
    private static final RenderType FACE = RenderTypes.eyes(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/smiler_face.png"));

    public SmilerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SmilerModel(ctx.bakeLayer(SmilerModel.LAYER)), 0f);
        SmilerModel face = new SmilerModel(ctx.bakeLayer(SmilerModel.FACE));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void submit(PoseStack pose, SubmitNodeCollector to, int light, SmilerRenderState s, float yRot, float xRot) {
                to.order(1).submitModel(face, s, pose, FACE, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, s.outlineColor);
            }
        });
    }

    @Override
    public SmilerRenderState createRenderState() { return new SmilerRenderState(); }

    @Override
    public void extractRenderState(SmilerEntity e, SmilerRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.chasing = e.isChasing();
        s.seed = e.getId();
        s.open = s.chasing ? 1 + Mth.sin(s.ageInTicks * 1.1f) * .2f : 0;
    }

    /** How much of the shape behind the face there is. */
    @Override
    protected int getModelTint(SmilerRenderState s) {
        int lit = Math.max(LightCoordsUtil.block(s.lightCoords), LightCoordsUtil.sky(s.lightCoords) / 2);
        return (10 + Math.min(lit, 12) * 13) << 24 | 0xFFFFFF;
    }

    @Override
    public Identifier getTextureLocation(SmilerRenderState s) { return TEX; }
}
