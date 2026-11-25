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
 * A Smiler: a hunched mass of shadow, a head that's mostly face, and long thin arms; drawn half
 * see-through, so in the dark there's nothing to see but the grin (the face is drawn again, full bright,
 * by its eyes layer). It sways and drifts; chasing, it leans right in, arms reaching.
 */
public class SmilerModel extends EntityModel<SmilerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "smiler"), "main");
    private final ModelPart head, body, tail, armR, armL;

    public SmilerModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        head = root.getChild("head");
        body = root.getChild("body");
        tail = root.getChild("tail");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -12, -5, 12, 12, 10, new net.minecraft.client.model.geom.builders.CubeDeformation(1.5f)), PartPose.offset(0, -2, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 22).addBox(-5, 0, -3, 10, 16, 6), PartPose.offset(0, -2, 0));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(32, 22).addBox(-3, 0, -2, 6, 10, 4), PartPose.offset(0, 14, 0));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(44, 0).addBox(-1.5f, 0, -1.5f, 3, 20, 3), PartPose.offset(-6.5f, 0, 0));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(44, 0).mirror().addBox(-1.5f, 0, -1.5f, 3, 20, 3), PartPose.offset(6.5f, 0, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SmilerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, sway = Mth.sin(t * 0.08f + s.seed) * 0.08f;
        head.yRot = s.yRot * Mth.DEG_TO_RAD * 0.7f;
        head.xRot = s.xRot * Mth.DEG_TO_RAD * 0.5f;
        head.zRot = Mth.sin(t * 0.05f + s.seed) * 0.18f;                          // the head tips, slowly, side to side
        body.zRot = sway;
        tail.zRot = -sway * 2;
        tail.xRot = 0.2f + Mth.sin(t * 0.1f) * 0.1f;
        if (s.chasing) {
            body.xRot = 0.5f;
            head.z -= 4;
            head.y += 2;
            armR.xRot = -1.9f + Mth.sin(t * 0.9f) * 0.4f;
            armL.xRot = -1.9f + Mth.sin(t * 0.9f + 2) * 0.4f;
            armR.zRot = 0.2f;
            armL.zRot = -0.2f;
        } else {
            armR.xRot = Mth.sin(t * 0.06f) * 0.15f;
            armL.xRot = -Mth.sin(t * 0.06f) * 0.15f;
            armR.zRot = 0.12f;
            armL.zRot = -0.12f;
        }
    }
}
