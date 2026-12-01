package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.SlimeBlobEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** The pulsing blob, with its veins glowing faintly in the dark. */
public class BlobRenderer extends MobRenderer<SlimeBlobEntity, BlobRenderState, BlobModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/slime_blob.png");
    private static final RenderType GLOW = RenderTypes.eyes(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/slime_blob_glow.png"));

    public BlobRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BlobModel(ctx.bakeLayer(BlobModel.LAYER)), 0.9f);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public BlobRenderState createRenderState() {
        return new BlobRenderState();
    }

    @Override
    public void extractRenderState(SlimeBlobEntity blob, BlobRenderState state, float partialTick) {
        super.extractRenderState(blob, state, partialTick);
        state.grown = blob.grownFraction();
    }

    @Override
    public Identifier getTextureLocation(BlobRenderState state) {
        return TEXTURE;
    }
}
