package net.lal.backrooms.level1.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * A Smiler: eyes and teeth, and next to nothing behind them. The face is bent round its head in {@link #STRIPS} strips (drawn full bright by its eyes layer), the eyes and
 * upper teeth apart from the lower ones, so its mouth can open; what's behind it is a thin shape of black smoke that only shows where light falls on it ({@link SmilerRenderer}).
 * Watching you, it keeps perfectly still but for its head, which tips over, very slowly. Coming at you, its mouth opens.
 */
public class SmilerModel extends EntityModel<SmilerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "smiler"), "main"),
            FACE = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "smiler"), "face");
    /** The face's strips, each one unit wide, on a curve this round; how tall it is, and where its middle is. */
    private static final int STRIPS = 15, TALL = 14;
    private static final float ROUND = 7.6f;
    private final ModelPart head, jaw, body, armR, armL;

    public SmilerModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        body = root.getChild("body");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
    }

    /** What's behind the face. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot(), head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5f, -13, -3, 9, 13, 8), PartPose.offset(0, -2, 0));
        head.addOrReplaceChild("jaw", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 24).addBox(-5, 0, -2, 10, 9, 4).texOffs(30, 24).addBox(-3.5f, 9, -1.5f, 7, 11, 3).texOffs(0, 40).addBox(-2, 20, -1, 4, 5, 2), PartPose.offset(0, -1, 1));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(44, 0).addBox(-1, 0, -1, 2, 26, 2), PartPose.offset(-5.5f, 0, 1));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(44, 0).mirror().addBox(-1, 0, -1, 2, 26, 2), PartPose.offset(5.5f, 0, 1));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** The face, on the same bones. */
    public static LayerDefinition createFace() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot(), head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, -2, 0)), jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < STRIPS; i++) {
            float turn = (i - (STRIPS - 1) / 2f) / ROUND;
            PartPose at = PartPose.offsetAndRotation(ROUND * Mth.sin(turn), -13.5f, 1.6f - ROUND * Mth.cos(turn), 0, -turn, 0);
            head.addOrReplaceChild("up" + i, CubeListBuilder.create().texOffs(2 * i, 0).addBox(-.505f, 0, 0, 1.01f, TALL, 0), at);
            jaw.addOrReplaceChild("low" + i, CubeListBuilder.create().texOffs(2 * i, 16).addBox(-.505f, 0, .02f, 1.01f, TALL, 0), at);
        }
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, -1, 1));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("arm_l", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(SmilerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks;
        head.yRot = s.yRot * Mth.DEG_TO_RAD * .8f;
        head.xRot = s.xRot * Mth.DEG_TO_RAD * .8f;
        jaw.y += 2.6f * s.open;                                                  // its mouth
        jaw.xRot = .10f * s.open;
        body.zRot = Mth.sin(t * .05f + s.seed) * .03f;
        if (s.chasing) {
            head.z -= 5;
            head.y += 1.5f;
            head.zRot = Mth.sin(t * 1.7f) * .06f;
            body.xRot = .55f;
            armR.xRot = -1.8f + Mth.sin(t * .9f) * .35f;
            armL.xRot = -1.8f + Mth.sin(t * .9f + 2) * .35f;
        } else {
            head.zRot = .42f * Mth.sin(t * .013f + s.seed);                      // over to one side, too slow to see it move
            armR.zRot = .05f;
            armL.zRot = -.05f;
        }
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }
}
