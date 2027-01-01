package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.KingEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class KingRenderer extends MobRenderer<KingEntity, LivingEntityRenderState, KingModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/animated_king.png");

    public KingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new KingModel(ctx.bakeLayer(KingModel.LAYER)), 0.6f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState s) {
        return TEX;
    }
}
