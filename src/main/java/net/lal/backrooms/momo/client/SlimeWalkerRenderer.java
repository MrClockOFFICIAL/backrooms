package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.SlimeWalkerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class SlimeWalkerRenderer extends MobRenderer<SlimeWalkerEntity, SlimeWalkerRenderState, SlimeWalkerModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/slime_walker.png");

    public SlimeWalkerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SlimeWalkerModel(ctx.bakeLayer(SlimeWalkerModel.LAYER)), 0.8f);
    }

    @Override
    public SlimeWalkerRenderState createRenderState() {
        return new SlimeWalkerRenderState();
    }

    @Override
    public void extractRenderState(SlimeWalkerEntity walker, SlimeWalkerRenderState state, float partialTick) {
        super.extractRenderState(walker, state, partialTick);
        state.attack = walker.getSwingAnimation(partialTick);
        state.crouch = net.minecraft.util.Mth.lerp(partialTick, walker.crouchAnimO, walker.crouchAnim);
    }

    @Override
    public Identifier getTextureLocation(SlimeWalkerRenderState state) {
        return TEXTURE;
    }
}
