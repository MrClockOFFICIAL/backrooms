package net.lal.backrooms.collective.client;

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

/** The Wallflower: a tall, thin, flat-faced figure the colour of old wallpaper, with arms that hang to its knees. */
public class WallflowerModel extends EntityModel<WallflowerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "wallflower"), "main");

    private final ModelPart head, body, armR, armL, legR, legL;

    public WallflowerModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        body = root.getChild("body");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // 34 px tall in all (a block is 16): feet at y 24, head top at y -10
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -8, -3, 6, 9, 6), PartPose.offset(0, -3, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(24, 0).addBox(-3.5f, -2, -1.5f, 7, 16, 3), PartPose.offset(0, -2, 0));
        root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(0, 16).addBox(-2, -1, -1, 2, 20, 2), PartPose.offset(-3.5f, 0, 0));
        root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(8, 16).addBox(0, -1, -1, 2, 20, 2), PartPose.offset(3.5f, 0, 0));
        root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(16, 20).addBox(-1.5f, 0, -1.5f, 3, 14, 3), PartPose.offset(-2, 12, 0));
        root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(28, 20).addBox(-1.5f, 0, -1.5f, 3, 14, 3), PartPose.offset(2, 12, 0));
        return LayerDefinition.create(mesh, 64, 40);
    }

    /** Rigid, quantised poses: it never eases between them, it snaps (the "wrong" gait). */
    private static float snap(float v, float step) {
        return Math.round(v / step) * step;
    }

    @Override
    public void setupAnim(WallflowerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float k = Math.min(1f, s.walkAnimationSpeed * 2f);
        float phase = snap(s.walkAnimationPos * 0.45f, 0.5f);               // the stride advances in jumps
        float stride = Mth.sin(phase * 2f) >= 0 ? 1f : -1f;                  // two poses only, no in-between
        if (s.form == 1) {                                                   // crouched: only the legs show, short quick stiff steps
            head.visible = false;
            body.visible = false;
            armR.visible = false;
            armL.visible = false;
            legR.xRot = stride * 0.55f * k;
            legL.xRot = -stride * 0.55f * k;
            return;
        }
        head.visible = body.visible = armR.visible = armL.visible = true;
        head.yRot = s.yRot * Mth.DEG_TO_RAD;
        head.xRot = s.xRot * Mth.DEG_TO_RAD;
        legR.xRot = stride * 0.75f * k;                                      // straight-legged, locked knees
        legL.xRot = -stride * 0.75f * k;
        if (k > 0.05f) {
            float tick = snap(s.ageInTicks, 3f);                             // every three ticks it twitches
            head.zRot = ((int) (tick / 6) % 2 == 0 ? 0.3f : -0.3f) * k;       // the head ticks from side to side
            body.xRot = 0.12f * k;
            armR.xRot = -1.35f + (((int) (tick / 3) % 2 == 0) ? 0.18f : -0.1f);
            armL.xRot = -1.35f + (((int) (tick / 3) % 2 == 0) ? -0.1f : 0.18f);
            armR.zRot = 0.08f;
            armL.zRot = -0.08f;
        } else {
            armR.zRot = 0.04f;
            armL.zRot = -0.04f;
        }
    }
}
