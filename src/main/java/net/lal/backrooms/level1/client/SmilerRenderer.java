package net.lal.backrooms.level1.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.SmilerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class SmilerRenderer extends MobRenderer<SmilerEntity, SmilerRenderState, SmilerModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/smiler.png");
    private static final RenderType FACE = RenderTypes.eyes(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/smiler_face.png"));

    public SmilerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SmilerModel(ctx.bakeLayer(SmilerModel.LAYER)), 0f);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return FACE;
            }
        });
    }

    @Override
    public SmilerRenderState createRenderState() {
        return new SmilerRenderState();
    }

    @Override
    public void extractRenderState(SmilerEntity e, SmilerRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.chasing = e.isChasing();
        s.seed = e.getId();
    }

    @Override
    public Identifier getTextureLocation(SmilerRenderState s) {
        return TEX;
    }
}
