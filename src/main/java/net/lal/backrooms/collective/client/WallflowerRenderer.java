package net.lal.backrooms.collective.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.collective.WallflowerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class WallflowerRenderer extends MobRenderer<WallflowerEntity, WallflowerRenderState, WallflowerModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/wallflower.png");

    public WallflowerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WallflowerModel(ctx.bakeLayer(WallflowerModel.LAYER)), 0.3f);
    }

    @Override
    public WallflowerRenderState createRenderState() {
        return new WallflowerRenderState();
    }

    @Override
    public Identifier getTextureLocation(WallflowerRenderState s) {
        return TEX;
    }
}
