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
 * Shade Bacteria: tall, starved and almost human in outline. A bent spine on two thin
 * legs, a long drooping mass for a head, arms that hang to the floor ending in long
 * fingers, and a ragged veil of strands hanging from its shoulders. It glides more than
 * walks, its head tilting slowly and now and then snapping to one side.
 */
public class ShadeModel extends EntityModel<BacteriaRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria_shade"), "main");

    private static final int VEIL = 7;
    private final ModelPart torso, head, armL, armR, foreL, foreR, legL, legR, shinL, shinR;
    private final ModelPart[] veil = new ModelPart[VEIL], fingers = new ModelPart[6];

    public ShadeModel(ModelPart root) {
        super(root);
        torso = root.getChild("torso");
        head = torso.getChild("head");
        armL = torso.getChild("arm_l");
        armR = torso.getChild("arm_r");
        foreL = armL.getChild("fore");
        foreR = armR.getChild("fore");
        for (int i = 0; i < 3; i++) {
            fingers[i] = foreL.getChild("hand").getChild("finger" + i);
            fingers[i + 3] = foreR.getChild("hand").getChild("finger" + i);
        }
        for (int i = 0; i < VEIL; i++) veil[i] = torso.getChild("veil" + i);
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
        shinL = legL.getChild("shin");
        shinR = legR.getChild("shin");
    }

    private static CubeListBuilder cube(float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // spine from the hips (y=2) up, bent forward
        PartDefinition torso = root.addOrReplaceChild("torso", cube(-1.5f, -16, -1, 3, 16, 2.5f), PartPose.offsetAndRotation(0, 2, 0, 0.22f, 0, 0));
        torso.addOrReplaceChild("ribs", cube(-2.5f, -14, -1.5f, 5, 6, 3), PartPose.ZERO);
        torso.addOrReplaceChild("shoulders", cube(-4.5f, -16.5f, -1.2f, 9, 1.5f, 2.4f), PartPose.ZERO);
        // the head: a long drooping lump hanging forward from the top of the spine
        PartDefinition head = torso.addOrReplaceChild("head", cube(-2, -3, -4, 4, 4, 5), PartPose.offsetAndRotation(0, -16.5f, 0, 0.5f, 0, 0));
        head.addOrReplaceChild("droop", cube(-1.5f, -1, -6, 3, 9, 3), PartPose.offsetAndRotation(0, 0, -1, -0.25f, 0, 0));
        head.addOrReplaceChild("crest", cube(-1, -6, -2, 2, 4, 3), PartPose.rotation(-0.35f, 0, 0.1f));
        // arms hang nearly to the floor
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition arm = torso.addOrReplaceChild(side < 0 ? "arm_l" : "arm_r", cube(-0.6f, 0, -0.6f, 1.2f, 15, 1.2f),
                    PartPose.offsetAndRotation(side * 4, -16, 0, -0.15f, 0, side * -0.06f));
            PartDefinition fore = arm.addOrReplaceChild("fore", cube(-0.5f, 0, -0.5f, 1, 14, 1), PartPose.offsetAndRotation(0, 15, 0, -0.1f, 0, 0));
            PartDefinition hand = fore.addOrReplaceChild("hand", cube(-0.8f, 0, -0.8f, 1.6f, 1.5f, 1.6f), PartPose.offset(0, 14, 0));
            for (int f = 0; f < 3; f++)
                hand.addOrReplaceChild("finger" + f, cube(-0.2f, 0, -0.2f, 0.4f, 5, 0.4f), PartPose.offsetAndRotation(-0.5f + f * 0.5f, 1.4f, 0, -0.1f, 0, (f - 1) * 0.18f));
        }
        // a ragged veil of strands around the shoulders
        for (int i = 0; i < VEIL; i++) {
            float a = (i / (float) (VEIL - 1) - 0.5f) * 2.6f;
            torso.addOrReplaceChild("veil" + i, cube(-0.3f, 0, -0.3f, 0.6f, 10 + (i * 7 % 5) * 2, 0.6f),
                    PartPose.offset(Mth.sin(a) * 4.5f, -15.5f, Mth.cos(a) * 1.6f));
        }
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition leg = root.addOrReplaceChild(side < 0 ? "leg_l" : "leg_r", cube(-0.8f, 0, -0.8f, 1.6f, 11, 1.6f), PartPose.offset(side * 1.8f, 2, 0));
            PartDefinition shin = leg.addOrReplaceChild("shin", cube(-0.6f, 0, -0.6f, 1.2f, 11, 1.2f), PartPose.offset(0, 11, 0));
            shin.addOrReplaceChild("foot", cube(-0.6f, 10, -3, 1.2f, 1, 3.6f), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BacteriaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        float rate = 0.3f;
        // a short, sliding stride: it glides
        float st = Mth.sin(walk * rate) * 0.25f * speed;
        legL.xRot = st;
        legR.xRot = -st;
        shinL.xRot = Math.max(0, -st) * 0.5f;
        shinR.xRot = Math.max(0, st) * 0.5f;
        torso.xRot += Mth.sin(t * 0.05f) * 0.03f;
        // the head tilts slowly... and sometimes snaps over
        float snap = Mth.sin(t * 0.021f) > 0.93f ? 0.6f : 0;
        head.zRot = Mth.sin(t * 0.04f) * 0.15f + snap;
        head.yRot = Mth.sin(t * 0.031f) * 0.2f;
        armL.xRot += Mth.sin(t * 0.045f) * 0.06f - st * 0.3f;
        armR.xRot += Mth.sin(t * 0.05f + 2) * 0.06f + st * 0.3f;
        for (int i = 0; i < fingers.length; i++) fingers[i].xRot += Mth.sin(t * 0.15f + i) * 0.12f;
        for (int i = 0; i < VEIL; i++) {
            veil[i].xRot = 0.08f + Mth.sin(t * 0.06f + i * 0.9f) * 0.08f + speed * 0.35f;   // trails behind as it moves
            veil[i].zRot = Mth.sin(t * 0.05f + i * 1.7f) * 0.07f;
        }
        if (s.hunting) {
            torso.xRot += 0.25f;                     // leans in
            armL.xRot -= 0.5f;
            armR.xRot -= 0.5f;
        }
        if (s.attack > 0) {
            float k = Mth.sin(s.attack * Mth.PI);
            armL.xRot -= 1.3f * k;
            armR.xRot -= 1.3f * k;
            foreL.xRot -= 0.5f * k;
            foreR.xRot -= 0.5f * k;
            head.xRot += 0.5f * k;
        }
    }
}
