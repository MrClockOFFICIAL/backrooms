package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.AbstractMomo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Renders Momo and her apparitions identically (an apparition must be indistinguishable). */
public class MomoRenderer extends MobRenderer<AbstractMomo, MomoRenderState, MomoModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momo.png");

    public MomoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MomoModel(ctx.bakeLayer(MomoModel.LAYER)), 0.3f);
        addLayer(new MomoEyesLayer(this));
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
