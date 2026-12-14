package net.lal.backrooms.bacteria.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Draws The Bacteria. */
public class BacteriaRenderer extends MobRenderer<BacteriaEntity, BacteriaRenderState, EntityModel<BacteriaRenderState>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/bacteria.png");

    public BacteriaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BacteriaModel(ctx.bakeLayer(BacteriaModel.LAYER)), 0.9f);
    }

    @Override
    public BacteriaRenderState createRenderState() {
        return new BacteriaRenderState();
    }

    @Override
    public void extractRenderState(BacteriaEntity e, BacteriaRenderState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.hunting = e.isAggressive() || e.chasing();
        s.attack = e.attackAnimTicks > 0 ? (e.attackAnimTicks - partialTick) / 12f : 0;
    }

    @Override
    public Identifier getTextureLocation(BacteriaRenderState s) {
        return TEXTURE;
    }
}
