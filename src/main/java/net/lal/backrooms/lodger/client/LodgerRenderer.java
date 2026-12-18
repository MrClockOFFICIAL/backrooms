package net.lal.backrooms.lodger.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lodger.LodgerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class LodgerRenderer extends MobRenderer<LodgerEntity, LodgerRenderState, LodgerModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/lodger.png");

    public LodgerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new LodgerModel(ctx.bakeLayer(LodgerModel.LAYER)), 0f);
    }

    /** For tests. */
    public LodgerModel model() {
        return model;
    }

    @Override
    public LodgerRenderState createRenderState() {
        return new LodgerRenderState();
    }

    @Override
    public void extractRenderState(LodgerEntity e, LodgerRenderState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.mode = e.state();
        s.prevMode = e.prevState;
        s.seed = (e.getUUID().hashCode() & 0xFFFF) / 65536f;
        s.stateAge = e.stateAge;
        s.crawl = Mth.lerp(partialTick, e.crawlO, e.crawl);
        s.speed = Mth.lerp(partialTick, e.speedO, e.speedNow);
        s.flinch = e.hurtTime > 0;
        s.isUpsideDown = e.hanging();                       // on the ceiling it is drawn the other way up: the ground of the model is the ceiling
    }

    @Override
    public Identifier getTextureLocation(LodgerRenderState s) {
        return TEX;
    }
}
