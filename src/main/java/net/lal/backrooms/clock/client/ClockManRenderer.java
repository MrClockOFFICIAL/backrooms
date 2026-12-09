package net.lal.backrooms.clock.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.ClockManEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class ClockManRenderer extends MobRenderer<ClockManEntity, ClockManRenderState, ClockManModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/clock_man.png");

    public ClockManRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ClockManModel(ctx.bakeLayer(ClockManModel.LAYER)), 0.4f);
    }

    @Override
    public ClockManRenderState createRenderState() {
        return new ClockManRenderState();
    }

    @Override
    public void extractRenderState(ClockManEntity e, ClockManRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.kind = e.kind();
        s.seed = e.getId() * 17;
        s.hat = e.job().hat;
        s.kneel = e.kneeling();
        s.mode = e.mode();
    }

    @Override
    public Identifier getTextureLocation(ClockManRenderState s) {
        return TEX;
    }
}
