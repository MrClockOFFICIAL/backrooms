package net.lal.backrooms.fun.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fun.PartygoerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class PartygoerRenderer extends MobRenderer<PartygoerEntity, PartygoerModel.State, PartygoerModel> {
    private static final Identifier[][] SKINS = new Identifier[4][3];
    static { for (int a = 0; a < 4; a++) for (int b = 0; b < 3; b++) SKINS[a][b] = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/partygoer/" + a + "_" + b + ".png"); }

    public PartygoerRenderer(EntityRendererProvider.Context ctx) { super(ctx, new PartygoerModel(ctx.bakeLayer(PartygoerModel.LAYER)), .45f); }

    @Override
    public PartygoerModel.State createRenderState() { return new PartygoerModel.State(); }

    @Override
    public void extractRenderState(PartygoerEntity e, PartygoerModel.State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.kind = e.kind();
        s.act = e.act();
        s.actAge = e.actAge + pt;
        s.time = e.tickCount + pt;
        s.look = PartygoerEntity.look(e.kind(), e.seed());
        s.stoop = e.stooped() ? 1 : 0;
        if (e.act() == PartygoerEntity.STAND && e.kind() == PartygoerEntity.STALKER) s.time = 0;          // not so much as a breath
    }

    @Override
    protected void scale(PartygoerModel.State s, PoseStack p) { float h = s.look.height(); p.scale(h, h, h); }

    @Override
    public Identifier getTextureLocation(PartygoerModel.State s) { return SKINS[s.look.stain()][s.look.smile()]; }

    @Override
    protected AABB getBoundingBoxForCulling(PartygoerEntity e, float pt) { return super.getBoundingBoxForCulling(e, pt).inflate(1.4, 1.6, 1.4); }
}
