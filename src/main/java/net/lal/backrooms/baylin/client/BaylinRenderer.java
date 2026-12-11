package net.lal.backrooms.baylin.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.baylin.BaylinEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Baylin: a plain humanoid in his jacket, jeans and boots (textures/entity/baylin.png, made by tools/make_baylin.py). */
public class BaylinRenderer extends HumanoidMobRenderer<BaylinEntity, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "baylin"), "main");
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/baylin.png");

    public BaylinRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(LAYER)), 0.5f);
    }

    /**
     * The vanilla humanoid at twice the size (drawn at half, see {@link #scale}) on a 128 x 128 texture, so every face has twice the pixels,
     * with outer layers: the hair (and two tufts), the jacket, the sleeves and the jeans. The feet sit on the model's y = 24 plane.
     */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-8, -16, -8, 16, 16, 16), PartPose.offset(0, -24, 0));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(64, 0).addBox(-8, -16, -8, 16, 16, 16, new CubeDeformation(1.2f)), PartPose.ZERO);
        hat.addOrReplaceChild("tuft_a", CubeListBuilder.create().texOffs(112, 32).addBox(-3, -19, -4, 4, 4, 4), PartPose.rotation(-0.25f, 0, 0.18f));
        hat.addOrReplaceChild("tuft_b", CubeListBuilder.create().texOffs(112, 44).addBox(1, -18.5f, -1, 4, 4, 4), PartPose.rotation(0.15f, 0, -0.3f));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(32, 32).addBox(-8, 0, -4, 16, 24, 8), PartPose.offset(0, -24, 0));
        body.addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(32, 64).addBox(-8, 0, -4, 16, 24, 8, new CubeDeformation(1.0f)), PartPose.ZERO);
        PartDefinition ra = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(80, 32).addBox(-6, -4, -4, 8, 24, 8), PartPose.offset(-10, -20, 0));
        ra.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(80, 64).addBox(-6, -4, -4, 8, 24, 8, new CubeDeformation(0.9f)), PartPose.ZERO);
        PartDefinition la = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(64, 96).addBox(-2, -4, -4, 8, 24, 8), PartPose.offset(10, -20, 0));
        la.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(96, 96).addBox(-2, -4, -4, 8, 24, 8, new CubeDeformation(0.9f)), PartPose.ZERO);
        PartDefinition rl = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 32).addBox(-4, 0, -4, 8, 24, 8), PartPose.offset(-3.8f, 0, 0));
        rl.addOrReplaceChild("jeans", CubeListBuilder.create().texOffs(0, 64).addBox(-4, 0, -4, 8, 24, 8, new CubeDeformation(1.0f, 0f, 1.0f)), PartPose.ZERO);
        PartDefinition ll = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(32, 96).addBox(-4, 0, -4, 8, 24, 8), PartPose.offset(3.8f, 0, 0));
        ll.addOrReplaceChild("jeans", CubeListBuilder.create().texOffs(0, 96).addBox(-4, 0, -4, 8, 24, 8, new CubeDeformation(1.0f, 0f, 1.0f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void scale(HumanoidRenderState state, com.mojang.blaze3d.vertex.PoseStack poseStack) {
        poseStack.scale(0.5f, 0.5f, 0.5f);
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
