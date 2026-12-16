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
        s.hunting = e.chasing();
        float[] a = e.anim, o = e.animOld;
        s.crawl = net.minecraft.util.Mth.lerp(partialTick, o[0], a[0]);
        s.listen = net.minecraft.util.Mth.lerp(partialTick, o[1], a[1]);
        s.notice = net.minecraft.util.Mth.lerp(partialTick, o[2], a[2]);
        s.pause = net.minecraft.util.Mth.lerp(partialTick, o[3], a[3]);
        s.search = net.minecraft.util.Mth.lerp(partialTick, o[4], a[4]);
        s.investigate = net.minecraft.util.Mth.lerp(partialTick, o[5], a[5]);
        s.howl = net.minecraft.util.Mth.lerp(partialTick, o[6], a[6]);
        s.lean = net.minecraft.util.Mth.lerp(partialTick, o[7], a[7]);
        // it eats light: never brighter than a dim room, however lit the corridor
        int block = Math.min(net.minecraft.util.LightCoordsUtil.block(s.lightCoords), 6), sky = Math.min(net.minecraft.util.LightCoordsUtil.sky(s.lightCoords), 6);
        s.lightCoords = net.minecraft.util.LightCoordsUtil.pack(block, sky);
        s.attack = e.attackAnimTicks > 0 ? (e.attackAnimTicks - partialTick) / 12f : 0;
    }

    @Override
    public Identifier getTextureLocation(BacteriaRenderState s) {
        return TEXTURE;
    }
}
