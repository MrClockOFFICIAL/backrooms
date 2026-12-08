package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.AnimationEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class AnimationRenderer extends MobRenderer<AnimationEntity, AnimationRenderState, AnimationModel> {
    private static final Identifier[] TEX = new Identifier[AnimationEntity.TEXTURES];

    static {
        for (int i = 0; i < TEX.length; i++) TEX[i] = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/" + (i == 3 ? "animated_king" : "animation_" + i) + ".png");
    }

    public AnimationRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new AnimationModel(ctx.bakeLayer(AnimationModel.LAYER)), 0.4f);
    }

    @Override
    public AnimationRenderState createRenderState() {
        return new AnimationRenderState();
    }

    @Override
    public void extractRenderState(AnimationEntity e, AnimationRenderState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.variant = e.getVariant();
        s.chasing = e.isChasing();
        s.seed = e.getId();
        s.frozen = e.isFrozen();
        if (s.frozen) {                                                     // stuck on one frame
            s.ageInTicks = e.getId() * 7;
            s.walkAnimationSpeed = 0;
        }
    }

    @Override
    public Identifier getTextureLocation(AnimationRenderState s) {
        return TEX[Math.floorMod(s.variant, TEX.length)];
    }
}
