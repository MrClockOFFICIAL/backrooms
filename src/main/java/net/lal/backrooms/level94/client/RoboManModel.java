package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A Robo-Man: stiff and boxy. Walks with straight swings, and raises its right hand to warn. */
public class RoboManModel extends EntityModel<RoboManRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "robo_man"), "main");

    private final ModelPart head, armR, armL, legR, legL;

    public RoboManModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, 0, 0));
        head.addOrReplaceChild("antenna", CubeListBuilder.create().texOffs(32, 0).addBox(-0.5f, -12, -0.5f, 1, 4, 1), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4), PartPose.ZERO);
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(40, 16).addBox(-4, -2, -2, 4, 12, 4), PartPose.offset(-4, 2, 0));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(0, -2, -2, 4, 12, 4), PartPose.offset(4, 2, 0));
        root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(-2, 12, 0));
        root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(2, 12, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(RoboManRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = s.yRot * Mth.DEG_TO_RAD;
        head.xRot = s.xRot * Mth.DEG_TO_RAD;
        float w = s.walkAnimationPos * 0.6662f, k = Math.min(1f, s.walkAnimationSpeed * 1.5f);
        legR.xRot = Mth.cos(w) * 1.0f * k;
        legL.xRot = -Mth.cos(w) * 1.0f * k;
        armL.xRot = Mth.cos(w) * 0.8f * k;
        if (s.warning) {                                                        // the right hand up, flat, palm out
            armR.xRot = -1.55f;
            armR.zRot = 0.1f + Mth.sin(s.ageInTicks * 0.4f) * 0.05f;
        } else {
            armR.xRot = -Mth.cos(w) * 0.8f * k;
        }
    }
}
