package net.lal.backrooms.bacteria.client;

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

/**
 * Skittering Bacteria: a small, knotted body slung low between six enormously long,
 * hair-thin legs whose knees arch high above it, like a harvestman, with two feelers
 * whipping in front and a curled stalk behind. It scuttles in a fast tripod gait,
 * jittering constantly.
 */
public class SkittererModel extends EntityModel<BacteriaRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria_skitterer"), "main");

    private static final float BODY_Y = -2;
    private static final int LEGS = 6;
    private static final float UPPER = 16, UP_ANGLE = 0.45f, LOW_ANGLE = 0.3f;
    /** Lower leg length so the tip lands on the floor (y = 24). */
    private static final float LOWER = (24 - (BODY_Y - UPPER * Mth.cos(UP_ANGLE))) / Mth.cos(LOW_ANGLE);

    private final ModelPart body, feelerL, feelerR, stalk;
    private final ModelPart[] leg = new ModelPart[LEGS], upper = new ModelPart[LEGS], lower = new ModelPart[LEGS];

    public SkittererModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        feelerL = body.getChild("feeler_l");
        feelerR = body.getChild("feeler_r");
        stalk = body.getChild("stalk");
        for (int i = 0; i < LEGS; i++) {
            leg[i] = root.getChild("leg" + i);
            upper[i] = leg[i].getChild("upper");
            lower[i] = upper[i].getChild("lower");
        }
    }

    private static CubeListBuilder cube(float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d);
    }

    private static float legAngle(int i) {
        // three legs a side, front ones reaching forward, back ones back
        float side = i < 3 ? 0 : Mth.PI;
        float spread = (i % 3 - 1) * 0.75f;
        return side + (i < 3 ? spread : -spread);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", cube(-3.5f, -3, -4, 7, 4, 8), PartPose.offset(0, BODY_Y, 0));
        body.addOrReplaceChild("knot", cube(-2.5f, -5.5f, -2, 4, 3, 4), PartPose.rotation(0.2f, 0.4f, 0.1f));
        body.addOrReplaceChild("knot2", cube(0.5f, -5, 0.5f, 3, 3, 3), PartPose.rotation(-0.3f, 0, 0.3f));
        body.addOrReplaceChild("belly", cube(-2.5f, 1, -3, 5, 2, 6), PartPose.ZERO);
        body.addOrReplaceChild("feeler_l", cube(-0.3f, -0.3f, -12, 0.6f, 0.6f, 12), PartPose.offsetAndRotation(-1.5f, -1, -4, -0.35f, 0.25f, 0));
        body.addOrReplaceChild("feeler_r", cube(-0.3f, -0.3f, -12, 0.6f, 0.6f, 12), PartPose.offsetAndRotation(1.5f, -1, -4, -0.35f, -0.25f, 0));
        PartDefinition stalk = body.addOrReplaceChild("stalk", cube(-0.5f, -7, -0.5f, 1, 7, 1), PartPose.offsetAndRotation(0, -2, 3.5f, -0.6f, 0, 0));
        stalk.addOrReplaceChild("curl", cube(-0.5f, -0.5f, -4, 1, 1, 4), PartPose.offsetAndRotation(0, -7, 0, 0.5f, 0, 0));
        for (int i = 0; i < LEGS; i++) {
            float a = legAngle(i);
            // leg-local +X points outward from the body
            PartDefinition l = root.addOrReplaceChild("leg" + i, CubeListBuilder.create(),
                    PartPose.offsetAndRotation(Mth.cos(a) * 3.5f, BODY_Y, -Mth.sin(a) * 3.5f, 0, a, 0));
            PartDefinition up = l.addOrReplaceChild("upper", cube(-0.5f, -UPPER, -0.5f, 1, UPPER, 1), PartPose.rotation(0, 0, UP_ANGLE));
            up.addOrReplaceChild("knee", cube(-0.8f, -1.2f, -0.8f, 1.6f, 1.6f, 1.6f), PartPose.offset(0, -UPPER, 0));
            PartDefinition lo = up.addOrReplaceChild("lower", cube(-0.35f, 0, -0.35f, 0.7f, LOWER, 0.7f),
                    PartPose.offsetAndRotation(0, -UPPER, 0, 0, 0, -LOW_ANGLE - UP_ANGLE));
            lo.addOrReplaceChild("tip", cube(-0.25f, 0, -1.5f, 0.5f, 0.5f, 2.5f), PartPose.offset(0, LOWER - 0.5f, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BacteriaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        float rate = 0.9f;
        for (int i = 0; i < LEGS; i++) {
            float phase = (i % 2 == 0) ? 0 : Mth.PI;                  // tripod gait
            float swing = Mth.sin(walk * rate + phase) * 0.35f * speed;
            float lift = Math.max(0, Mth.cos(walk * rate + phase)) * 0.25f * speed;
            leg[i].yRot += swing;
            upper[i].zRot -= lift;
            lower[i].zRot += lift * 1.4f;
            upper[i].zRot += Mth.sin(t * 0.8f + i * 1.7f) * 0.015f;       // constant jitter
        }
        body.y = BODY_Y + Mth.sin(walk * rate * 2) * 0.6f * speed + Mth.sin(t * 1.3f) * 0.15f;
        body.yRot = Mth.sin(t * (s.hunting ? 1.9f : 0.4f)) * (s.hunting ? 0.12f : 0.04f);
        feelerL.yRot += Mth.sin(t * 0.7f) * 0.3f;
        feelerR.yRot -= Mth.sin(t * 0.63f + 1) * 0.3f;
        feelerL.xRot += Mth.sin(t * 0.9f) * 0.15f;
        feelerR.xRot += Mth.sin(t * 0.85f + 2) * 0.15f;
        stalk.xRot += Mth.sin(t * 0.2f) * 0.15f;
        if (s.attack > 0) {
            float a = Mth.sin(s.attack * Mth.PI);
            // rears up and stabs with the front legs and feelers
            body.xRot = -0.35f * a;
            for (int i : new int[]{0, 3}) { upper[i].zRot += 0.6f * a; lower[i].zRot -= 0.9f * a; }
            feelerL.xRot -= 0.7f * a;
            feelerR.xRot -= 0.7f * a;
        }
    }
}
