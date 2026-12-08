package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.DeathmothEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class DeathmothRenderer extends MobRenderer<DeathmothEntity, LivingEntityRenderState, DeathmothModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/deathmoth.png");

    public DeathmothRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DeathmothModel(ctx.bakeLayer(DeathmothModel.LAYER)), 0.6f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState s) {
        return TEX;
    }
}
