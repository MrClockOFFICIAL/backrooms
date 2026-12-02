package net.lal.backrooms.momo.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Momo's geometry, written by tools/make_momo_v2.py together with her texture (edit the script, not this file). */
final class MomoParts {
    private MomoParts() {}

    static final int TEX_W = 128, TEX_H = 128;
    static final float HIP_Y = 14f, BODY_H = 6f, NECK_L = 3f;

    @SuppressWarnings("unused")
    static void build(PartDefinition root) {
        PartDefinition p0 = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(47, 0).addBox(-3f, -6f, -3.2f, 6f, 6f, 6.4f).texOffs(59, 30).addBox(-2.5f, -5.4f, -4.2f, 5f, 4.4f, 1f).texOffs(0, 20).addBox(-2.5f, -1.4f, -3.6f, 5f, 1.6f, 6.6f).texOffs(56, 38).addBox(-2.5f, -3.2f, 3.2f, 5f, 3f, 1.4f), PartPose.offsetAndRotation(0f, 14f, 0.5f, 0f, 0f, 0f));
        PartDefinition p1 = p0.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(25, 20).addBox(-0.5f, 0f, -1f, 1f, 3.6f, 4.4f), PartPose.offsetAndRotation(3.1f, -5.4f, -1f, 0.35f, 0f, -0.2f));
        PartDefinition p2 = p1.addOrReplaceChild("wing_tip_l", CubeListBuilder.create().texOffs(24, 38).addBox(-0.4f, 0f, -1f, 0.8f, 2.4f, 2.4f), PartPose.offsetAndRotation(0f, 3.3f, 2.6f, 0.55f, 0f, 0f));
        PartDefinition p3 = p0.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(37, 20).addBox(-0.5f, 0f, -1f, 1f, 3.6f, 4.4f), PartPose.offsetAndRotation(-3.1f, -5.4f, -1f, 0.35f, 0f, 0.2f));
        PartDefinition p4 = p3.addOrReplaceChild("wing_tip_r", CubeListBuilder.create().texOffs(32, 38).addBox(-0.4f, 0f, -1f, 0.8f, 2.4f, 2.4f), PartPose.offsetAndRotation(0f, 3.3f, 2.6f, 0.55f, 0f, 0f));
        PartDefinition p5 = p0.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(49, 30).addBox(-1.1f, -3.6f, -1.1f, 2.2f, 3.6f, 2.2f), PartPose.offsetAndRotation(0f, -5.6f, -2.2f, -0.35f, 0f, 0f));
        PartDefinition p6 = p5.addOrReplaceChild("head", CubeListBuilder.create().texOffs(78, 20).addBox(-3f, -8.7f, -3.2f, 6f, 2.7f, 5.2f).texOffs(79, 0).addBox(-3.3f, -6f, -3.6f, 6.6f, 3.4f, 5.6f).texOffs(0, 30).addBox(-2.8f, -2.6f, -3.4f, 5.6f, 1.7f, 5f).texOffs(40, 38).addBox(-1.8f, -0.9f, -3.2f, 3.6f, 0.9f, 3.8f).texOffs(0, 50).addBox(-1.3f, -1.2f, -3.75f, 2.6f, 1.1f, 0.55f), PartPose.offsetAndRotation(0f, -3f, -0.2f, 0f, 0f, 0f));
        PartDefinition p7 = p6.addOrReplaceChild("eye_l", CubeListBuilder.create().texOffs(118, 38).addBox(0.3f, -6.3f, -4.2f, 2.6f, 2.6f, 0.65f).texOffs(52, 45).addBox(0.6f, -6f, -4.55f, 2f, 2f, 0.45f).texOffs(113, 45).addBox(0.85f, -5.75f, -4.8f, 1.5f, 1.5f, 0.35f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p8 = p6.addOrReplaceChild("eye_r", CubeListBuilder.create().texOffs(0, 45).addBox(-2.9f, -6.3f, -4.2f, 2.6f, 2.6f, 0.65f).texOffs(58, 45).addBox(-2.6f, -6f, -4.55f, 2f, 2f, 0.45f).texOffs(118, 45).addBox(-2.35f, -5.75f, -4.8f, 1.5f, 1.5f, 0.35f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p9 = p6.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(109, 45).addBox(-0.35f, -4f, -4.05f, 0.7f, 1.4f, 0.5f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p10 = p6.addOrReplaceChild("hair_top", CubeListBuilder.create().texOffs(49, 20).addBox(-3.5f, -9.5f, -3.7f, 7f, 1.2f, 6.8f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p11 = p6.addOrReplaceChild("hair_back", CubeListBuilder.create().texOffs(28, 0).addBox(-3.7f, -9.1f, 1.7f, 7.4f, 14.5f, 1.3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0.1f, 0f, 0f));
        PartDefinition p12 = p6.addOrReplaceChild("hair_side_l", CubeListBuilder.create().texOffs(0, 0).addBox(3.25f, -9f, -3.8f, 0.8f, 12.5f, 5.6f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0.03f));
        PartDefinition p13 = p6.addOrReplaceChild("hair_side_r", CubeListBuilder.create().texOffs(14, 0).addBox(-4.05f, -9f, -3.8f, 0.8f, 12f, 5.6f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, -0.03f));
        PartDefinition p14 = p6.addOrReplaceChild("bangs", CubeListBuilder.create().texOffs(64, 45).addBox(-3.3f, -9.1f, -3.45f, 6.6f, 2.1f, 0.35f).texOffs(95, 45).addBox(-3f, -8.8f, -3.8f, 6f, 1.7f, 0.3f).texOffs(13, 45).addBox(-3.2f, -8.6f, -4.05f, 1.5f, 2.8f, 0.3f).texOffs(91, 45).addBox(-1.5f, -8.6f, -4.05f, 1.1f, 2.1f, 0.3f).texOffs(48, 45).addBox(0.4f, -8.6f, -4.05f, 1.1f, 2.3f, 0.3f).texOffs(8, 45).addBox(1.7f, -8.6f, -4.05f, 1.5f, 2.9f, 0.3f), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p15 = p6.addOrReplaceChild("strand0", CubeListBuilder.create().texOffs(73, 0).addBox(-0.25f, 0f, -0.2f, 0.5f, 9.5f, 0.4f), PartPose.offsetAndRotation(-3.05f, -8.6f, -3.82f, 0f, 0f, 0.05f));
        PartDefinition p16 = p6.addOrReplaceChild("strand1", CubeListBuilder.create().texOffs(23, 30).addBox(-0.25f, 0f, -0.2f, 0.5f, 6f, 0.4f), PartPose.offsetAndRotation(-2.55f, -8.6f, -3.82f, 0f, 0f, -0.03f));
        PartDefinition p17 = p6.addOrReplaceChild("strand2", CubeListBuilder.create().texOffs(26, 30).addBox(-0.25f, 0f, -0.2f, 0.5f, 6f, 0.4f), PartPose.offsetAndRotation(2.55f, -8.6f, -3.82f, 0f, 0f, 0.03f));
        PartDefinition p18 = p6.addOrReplaceChild("strand3", CubeListBuilder.create().texOffs(76, 0).addBox(-0.25f, 0f, -0.2f, 0.5f, 9.5f, 0.4f), PartPose.offsetAndRotation(3.05f, -8.6f, -3.82f, 0f, 0f, -0.05f));
        PartDefinition p19 = root.addOrReplaceChild("thigh_r", CubeListBuilder.create().texOffs(29, 30).addBox(-1.1f, -1f, -1.1f, 2.2f, 4.2f, 2.2f), PartPose.offsetAndRotation(-1.7f, 14f, 0.5f, 0f, 0f, 0f));
        PartDefinition p20 = p19.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(102, 20).addBox(-0.7f, 0f, -0.7f, 1.4f, 6.4f, 1.4f).texOffs(32, 45).addBox(-0.85f, 5.6f, -0.85f, 1.7f, 0.9f, 1.7f), PartPose.offsetAndRotation(0f, 3f, 0f, 0f, 0f, 0f));
        PartDefinition p21 = p20.addOrReplaceChild("foot", CubeListBuilder.create(), PartPose.offsetAndRotation(0f, 6.3f, 0f, 0f, 0f, 0f));
        PartDefinition p22 = p21.addOrReplaceChild("toe0", CubeListBuilder.create().texOffs(72, 30).addBox(-0.5f, -0.5f, -4.2f, 1f, 1f, 4.2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, -0.45f, 0f));
        PartDefinition p23 = p22.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(70, 38).addBox(-0.35f, -0.4f, -2.6f, 0.7f, 0.8f, 2.6f), PartPose.offsetAndRotation(0f, 0f, -4.2f, 0.6f, 0f, 0f));
        PartDefinition p24 = p21.addOrReplaceChild("toe1", CubeListBuilder.create().texOffs(84, 30).addBox(-0.5f, -0.5f, -4.2f, 1f, 1f, 4.2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, 0f, 0f));
        PartDefinition p25 = p24.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(78, 38).addBox(-0.35f, -0.4f, -2.6f, 0.7f, 0.8f, 2.6f), PartPose.offsetAndRotation(0f, 0f, -4.2f, 0.6f, 0f, 0f));
        PartDefinition p26 = p21.addOrReplaceChild("toe2", CubeListBuilder.create().texOffs(96, 30).addBox(-0.5f, -0.5f, -4.2f, 1f, 1f, 4.2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, 0.45f, 0f));
        PartDefinition p27 = p26.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(86, 38).addBox(-0.35f, -0.4f, -2.6f, 0.7f, 0.8f, 2.6f), PartPose.offsetAndRotation(0f, 0f, -4.2f, 0.6f, 0f, 0f));
        PartDefinition p28 = p21.addOrReplaceChild("toe_back", CubeListBuilder.create().texOffs(18, 45).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, 0f, 0f));
        PartDefinition p29 = p28.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(79, 45).addBox(-0.35f, -0.4f, 0f, 0.7f, 0.8f, 1.6f), PartPose.offsetAndRotation(0f, 0f, 2f, -0.55f, 0f, 0f));
        PartDefinition p30 = root.addOrReplaceChild("thigh_l", CubeListBuilder.create().texOffs(39, 30).addBox(-1.1f, -1f, -1.1f, 2.2f, 4.2f, 2.2f), PartPose.offsetAndRotation(1.7f, 14f, 0.5f, 0f, 0f, 0f));
        PartDefinition p31 = p30.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(109, 20).addBox(-0.7f, 0f, -0.7f, 1.4f, 6.4f, 1.4f).texOffs(40, 45).addBox(-0.85f, 5.6f, -0.85f, 1.7f, 0.9f, 1.7f), PartPose.offsetAndRotation(0f, 3f, 0f, 0f, 0f, 0f));
        PartDefinition p32 = p31.addOrReplaceChild("foot", CubeListBuilder.create(), PartPose.offsetAndRotation(0f, 6.3f, 0f, 0f, 0f, 0f));
        PartDefinition p33 = p32.addOrReplaceChild("toe0", CubeListBuilder.create().texOffs(108, 30).addBox(-0.5f, -0.5f, -4.2f, 1f, 1f, 4.2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, -0.45f, 0f));
        PartDefinition p34 = p33.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(94, 38).addBox(-0.35f, -0.4f, -2.6f, 0.7f, 0.8f, 2.6f), PartPose.offsetAndRotation(0f, 0f, -4.2f, 0.6f, 0f, 0f));
        PartDefinition p35 = p32.addOrReplaceChild("toe1", CubeListBuilder.create().texOffs(0, 38).addBox(-0.5f, -0.5f, -4.2f, 1f, 1f, 4.2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, 0f, 0f));
        PartDefinition p36 = p35.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(102, 38).addBox(-0.35f, -0.4f, -2.6f, 0.7f, 0.8f, 2.6f), PartPose.offsetAndRotation(0f, 0f, -4.2f, 0.6f, 0f, 0f));
        PartDefinition p37 = p32.addOrReplaceChild("toe2", CubeListBuilder.create().texOffs(12, 38).addBox(-0.5f, -0.5f, -4.2f, 1f, 1f, 4.2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, 0.45f, 0f));
        PartDefinition p38 = p37.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(110, 38).addBox(-0.35f, -0.4f, -2.6f, 0.7f, 0.8f, 2.6f), PartPose.offsetAndRotation(0f, 0f, -4.2f, 0.6f, 0f, 0f));
        PartDefinition p39 = p32.addOrReplaceChild("toe_back", CubeListBuilder.create().texOffs(25, 45).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 2f), PartPose.offsetAndRotation(0f, 0.55f, 0f, 0f, 0f, 0f));
        PartDefinition p40 = p39.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(85, 45).addBox(-0.35f, -0.4f, 0f, 0.7f, 0.8f, 1.6f), PartPose.offsetAndRotation(0f, 0f, 2f, -0.55f, 0f, 0f));
    }
}
