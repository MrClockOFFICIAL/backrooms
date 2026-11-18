package net.lal.backrooms.bacteria.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.bacteria.BacteriaVariant;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/** Draws each kind of Bacteria with its own model and texture. */
public class BacteriaRenderer extends MobRenderer<BacteriaEntity, BacteriaRenderState, EntityModel<BacteriaRenderState>> {
    private final EntityModel<BacteriaRenderState>[] models;

    @SuppressWarnings("unchecked")
    public BacteriaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BacteriaModel(ctx.bakeLayer(BacteriaModel.LAYER)), 0.9f);
        models = new EntityModel[BacteriaVariant.values().length];
        models[BacteriaVariant.COMMON.ordinal()] = model;
        models[BacteriaVariant.SKITTERER.ordinal()] = new SkittererModel(ctx.bakeLayer(SkittererModel.LAYER));
        models[BacteriaVariant.HULK.ordinal()] = new HulkModel(ctx.bakeLayer(HulkModel.LAYER));
        models[BacteriaVariant.SHADE.ordinal()] = new ShadeModel(ctx.bakeLayer(ShadeModel.LAYER));
        models[BacteriaVariant.BLIGHT.ordinal()] = new BlightModel(ctx.bakeLayer(BlightModel.LAYER));
    }

    @Override
    public BacteriaRenderState createRenderState() {
        return new BacteriaRenderState();
    }

    @Override
    public void extractRenderState(BacteriaEntity e, BacteriaRenderState s, float partialTick) {
        s.variant = e.variant();                    // first: the shadow size depends on it
        super.extractRenderState(e, s, partialTick);
        s.hunting = e.isAggressive();
        s.attack = e.attackAnimTicks > 0 ? (e.attackAnimTicks - partialTick) / 12f : 0;
    }

    @Override
    public void submit(BacteriaRenderState s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        model = models[s.variant.ordinal()];
        super.submit(s, pose, collector, camera);
    }

    @Override
    protected float getShadowRadius(BacteriaRenderState s) {
        float base = s.variant == BacteriaVariant.HULK ? 1.2f : s.variant == BacteriaVariant.SKITTERER ? 1.1f : 0.9f;
        return base * super.getShadowRadius(s) / 0.9f;
    }

    @Override
    public Identifier getTextureLocation(BacteriaRenderState s) {
        return s.variant.texture();
    }
}
