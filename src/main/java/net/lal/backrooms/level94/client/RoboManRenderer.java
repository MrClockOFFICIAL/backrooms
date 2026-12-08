package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.RoboManEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class RoboManRenderer extends MobRenderer<RoboManEntity, RoboManRenderState, RoboManModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/robo_man.png");

    public RoboManRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new RoboManModel(ctx.bakeLayer(RoboManModel.LAYER)), 0.5f);
    }

    @Override
    public RoboManRenderState createRenderState() {
        return new RoboManRenderState();
    }

    @Override
    public void extractRenderState(RoboManEntity e, RoboManRenderState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.warning = e.isWarning();
    }

    @Override
    public Identifier getTextureLocation(RoboManRenderState s) {
        return TEX;
    }
}
