package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.AbstractMomo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Momo's babies: their own chunky little model (scaled by their size like any mob). */
public class MomolingRenderer extends MobRenderer<AbstractMomo, MomoRenderState, MomolingModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momoling.png");

    public MomolingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MomolingModel(ctx.bakeLayer(MomolingModel.LAYER)), 0.25f);
    }

    @Override
    public MomoRenderState createRenderState() {
        return new MomoRenderState();
    }

    @Override
    public void extractRenderState(AbstractMomo momo, MomoRenderState state, float partialTick) {
        super.extractRenderState(momo, state, partialTick);
        state.momoState = momo.getMomoState();
        state.frozen = momo.isFrozen();
        state.seed = momo.getId();
        state.attack = momo.attackAnimTicks > 0 ? (momo.attackAnimTicks - partialTick) / 10f : 0;
    }

    @Override
    public Identifier getTextureLocation(MomoRenderState state) {
        return TEXTURE;
    }
}
