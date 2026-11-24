package net.lal.backrooms.level1.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.WorkerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** A worker: a plain humanoid, smoky black, in dusty overalls and a hard hat, a pipe in one hand (and, while it works on one, the block it pulled out in the other). */
public class WorkerRenderer extends HumanoidMobRenderer<WorkerEntity, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "ouroboros_worker"), "main");
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/ouroboros_worker.png");

    public WorkerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(LAYER)), 0.4f);
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState s) {
        return TEX;
    }
}
