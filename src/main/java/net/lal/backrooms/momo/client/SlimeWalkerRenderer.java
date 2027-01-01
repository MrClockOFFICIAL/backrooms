package net.lal.backrooms.momo.client;

import net.lal.backrooms.fisher_mill.SlimeWalkerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** The Fisher Mill Lifeform ({@link LifeformRig}). */
public class SlimeWalkerRenderer extends MobRenderer<SlimeWalkerEntity, SlimeWalkerRenderState, SlimeLayer.Nothing<SlimeWalkerRenderState>> {
    private static final Identifier TEXTURE = SlimeLayer.texture("slime_walker");

    public SlimeWalkerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SlimeLayer.Nothing<>(), 0.7f);
        addLayer(new SlimeLayer<>(this, LifeformRig.MESH, "slime_walker", false, s -> LifeformRig.MESH.pose(LifeformRig.pose(s))));
    }

    @Override
    public SlimeWalkerRenderState createRenderState() {
        return new SlimeWalkerRenderState();
    }

    @Override
    public void extractRenderState(SlimeWalkerEntity walker, SlimeWalkerRenderState state, float partialTick) {
        super.extractRenderState(walker, state, partialTick);
        state.attack = walker.getSwingAnimation(partialTick);
        state.crouch = Mth.lerp(partialTick, walker.crouchAnimO, walker.crouchAnim);
        state.emerge = walker.emerged(partialTick);
    }

    @Override
    protected AABB getBoundingBoxForCulling(SlimeWalkerEntity walker, float partialTick) {
        return super.getBoundingBoxForCulling(walker, partialTick).inflate(1.2);              // its arms, and its head up over it
    }

    @Override
    public Identifier getTextureLocation(SlimeWalkerRenderState state) {
        return TEXTURE;
    }
}
