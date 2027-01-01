package net.lal.backrooms.momo.client;

import net.lal.backrooms.fisher_mill.SlimeBlobEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/** The beating blob ({@link BlobShape}), with its veins glimmering faintly in the dark. */
public class BlobRenderer extends MobRenderer<SlimeBlobEntity, BlobRenderState, SlimeLayer.Nothing<BlobRenderState>> {
    private static final Identifier TEXTURE = SlimeLayer.texture("slime_blob");

    public BlobRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SlimeLayer.Nothing<>(), 0.9f);
        addLayer(new SlimeLayer<>(this, BlobShape.MESH, "slime_blob", true, s -> BlobShape.pose(s.ageInTicks, s.grown, s.split)));
    }

    @Override
    public BlobRenderState createRenderState() {
        return new BlobRenderState();
    }

    @Override
    public void extractRenderState(SlimeBlobEntity blob, BlobRenderState state, float partialTick) {
        super.extractRenderState(blob, state, partialTick);
        state.grown = blob.grownFraction();
        state.split = blob.split(partialTick);
    }

    @Override
    protected float getShadowRadius(BlobRenderState state) {
        return 0;                                                     // it lies on the floor
    }

    @Override
    protected AABB getBoundingBoxForCulling(SlimeBlobEntity blob, float partialTick) {
        return super.getBoundingBoxForCulling(blob, partialTick).inflate(1.3, .4, 1.3);       // its roots
    }

    @Override
    public Identifier getTextureLocation(BlobRenderState state) {
        return TEXTURE;
    }
}
