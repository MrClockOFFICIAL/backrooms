package net.lal.backrooms.lattice.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lattice.LatticeCoreEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class LatticeCoreRenderer extends MobRenderer<LatticeCoreEntity, LivingEntityRenderState, LatticeCoreModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/lattice_core.png");

    public LatticeCoreRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new LatticeCoreModel(ctx.bakeLayer(LatticeCoreModel.LAYER)), 0f);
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
