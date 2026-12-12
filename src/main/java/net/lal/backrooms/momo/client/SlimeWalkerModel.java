package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The thing from the blob: about 63 model pixels (four blocks) tall, hunched, its head
 * hanging, long thin arms down past its hips, on three legs, and no face: it's coated head to
 * toe in two shells of slime, sheets and clumps over a skin of it, with drips hanging everywhere. Three legs:
 * two in front, splayed, and one behind. It walks like a tripod, one leg at a time.
 */
public class SlimeWalkerModel extends EntityModel<SlimeWalkerRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "slime_walker"), "main");

    private static final float HIP = -8;
    private static final float[][] LEGS = {{-4.5f, -2.5f}, {4.5f, -2.5f}, {0, 4}};      // x, z of each hip

    private final ModelPart pelvis, torso, head, armL, armR;
    private final ModelPart[] thigh = new ModelPart[3], shin = new ModelPart[3], foot = new ModelPart[3];

    public SlimeWalkerModel(ModelPart root) {
        super(root);
        pelvis = root.getChild("pelvis");
        torso = pelvis.getChild("torso");
        head = torso.getChild("head");
        armL = torso.getChild("arm_l");
        armR = torso.getChild("arm_r");
        for (int i = 0; i < 3; i++) {
            thigh[i] = root.getChild("thigh" + i);
            shin[i] = thigh[i].getChild("shin");
            foot[i] = shin[i].getChild("foot");
        }
    }

    /** Two shells of slime over a part, a little bigger each time: the inner one (its texture 128 below the part's) mostly
     *  whole, the outer one (128 to the right) in clumps and sheets with gaps, so it's slime over slime. */
    private static void slime(PartDefinition part, int u, int v, float x, float y, float z, int w, int h, int d, float inner, float outer) {
        part.addOrReplaceChild("slime_in", CubeListBuilder.create().texOffs(u, v + 128).addBox(x, y, z, w, h, d, new CubeDeformation(inner)), PartPose.ZERO);
        if (outer > 0)
            part.addOrReplaceChild("slime_out", CubeListBuilder.create().texOffs(u + 128, v).addBox(x, y, z, w, h, d, new CubeDeformation(outer)), PartPose.ZERO);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition pelvis = root.addOrReplaceChild("pelvis",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5, -2, -4.5f, 10, 4, 9), PartPose.offset(0, HIP, 0.5f));
        slime(pelvis, 0, 0, -5, -2, -4.5f, 10, 4, 9, 0.4f, 0.9f);
        PartDefinition torso = pelvis.addOrReplaceChild("torso",
                CubeListBuilder.create().texOffs(40, 0).addBox(-4.5f, -22, -3, 9, 22, 6), PartPose.offset(0, -1.5f, 0));
        slime(torso, 40, 0, -4.5f, -22, -3, 9, 22, 6, 0.45f, 1.0f);
        // slime lumps clinging to its back and shoulders
        torso.addOrReplaceChild("lump_a", CubeListBuilder.create().texOffs(60, 64).addBox(-3, -2.5f, -2.5f, 6, 5, 5), PartPose.offsetAndRotation(2, -18, 3, 0.2f, 0.4f, 0));
        torso.addOrReplaceChild("lump_b", CubeListBuilder.create().texOffs(60, 64).addBox(-3, -2.5f, -2.5f, 6, 5, 5), PartPose.offsetAndRotation(-3, -9, 3, -0.3f, -0.2f, 0.1f));
        torso.addOrReplaceChild("lump_c", CubeListBuilder.create().texOffs(60, 64).addBox(-3, -2.5f, -2.5f, 6, 5, 5), PartPose.offsetAndRotation(-4.5f, -21, 0, 0, 0.5f, 0.3f));
        PartDefinition head = torso.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(72, 0).addBox(-3.5f, -9, -5, 7, 9, 7), PartPose.offset(0, -22, -0.5f));
        slime(head, 72, 0, -3.5f, -9, -5, 7, 9, 7, 0.5f, 1.1f);           // no face: just slime, layer on layer
        // drips: off the chin, off the arms, off the belly
        float[][] headDrips = {{-2.5f, -5.6f, 6}, {1.0f, -5.7f, 10}, {2.8f, -5.2f, 4}, {-0.5f, 2.6f, 5}, {-3.6f, -1, 7}, {3.6f, -2, 8}, {0.2f, -6, 3}};
        for (int i = 0; i < headDrips.length; i++)
            head.addOrReplaceChild("drip" + i, CubeListBuilder.create().texOffs(104, 0).addBox(-0.5f, 0, -0.5f, 1, headDrips[i][2], 1),
                    PartPose.offset(headDrips[i][0], 0, headDrips[i][1]));
        float[][] bodyDrips = {{-3, -4.4f, 7}, {2, -4.4f, 5}, {4.6f, -1, 8}, {-1, 4.4f, 6}, {-4.8f, 1, 9}, {0.5f, -4.4f, 11}, {3, 4.4f, 4}};
        for (int i = 0; i < bodyDrips.length; i++)
            torso.addOrReplaceChild("drip" + i, CubeListBuilder.create().texOffs(104, 0).addBox(-0.5f, 0, -0.5f, 1, bodyDrips[i][2], 1),
                    PartPose.offset(bodyDrips[i][0], -4, bodyDrips[i][1]));
        for (int side = 0; side < 2; side++) {
            float x = side == 0 ? 5.5f : -5.5f;
            PartDefinition arm = torso.addOrReplaceChild(side == 0 ? "arm_l" : "arm_r",
                    CubeListBuilder.create().texOffs(side * 10, 32).addBox(-1, 0, -1, 2, 26, 2), PartPose.offset(x, -20.5f, -0.5f));
            slime(arm, side * 10, 32, -1, 0, -1, 2, 26, 2, 0.35f, 0.75f);
            arm.addOrReplaceChild("drip", CubeListBuilder.create().texOffs(104, 0).addBox(-0.5f, 0, -0.5f, 1, 7, 1), PartPose.offset(0, 26, 0));
            arm.addOrReplaceChild("fingers", CubeListBuilder.create().texOffs(104, 12).addBox(-1.5f, 0, -1.5f, 3, 4, 3), PartPose.offset(0, 24.5f, 0));
        }
        for (int i = 0; i < 3; i++) {
            PartDefinition t = root.addOrReplaceChild("thigh" + i,
                    CubeListBuilder.create().texOffs(20 + i * 14, 32).addBox(-1.5f, 0, -1.5f, 3, 17, 3), PartPose.offset(LEGS[i][0], HIP, LEGS[i][1]));
            slime(t, 20 + i * 14, 32, -1.5f, 0, -1.5f, 3, 17, 3, 0.35f, 0.8f);
            PartDefinition sh = t.addOrReplaceChild("shin",
                    CubeListBuilder.create().texOffs(62 + i * 14, 32).addBox(-1.5f, 0, -1.5f, 3, 15, 3), PartPose.offset(0, 17, 0));
            slime(sh, 62 + i * 14, 32, -1.5f, 0, -1.5f, 3, 15, 3, 0.35f, 0.7f);
            sh.addOrReplaceChild("foot",
                    CubeListBuilder.create().texOffs(i * 20, 64).addBox(-2, 0, -3.5f, 4, 1, 5), PartPose.offset(0, 15, 0));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(SlimeWalkerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);

        // three legs, one after another, a third of a stride apart; the two in front splayed, the one behind trailing
        float bob = 0;
        for (int i = 0; i < 3; i++) {
            float ph = walk * 0.55f + i * Mth.TWO_PI / 3;
            float lift = Math.max(0, -Mth.cos(ph));
            thigh[i].xRot = (i == 2 ? -0.18f : 0.05f) + Mth.sin(ph) * 0.45f * speed;
            thigh[i].zRot = i == 0 ? 0.1f : i == 1 ? -0.1f : 0;
            shin[i].xRot = 0.12f + lift * 0.7f * speed;
            foot[i].xRot = -thigh[i].xRot - shin[i].xRot;
            bob += lift;
        }
        // crouching: knees right up, hips dropped, bent double, head pushed forward, arms reaching ahead
        float c = s.crouch;
        if (c > 0) {
            float drop = 15 * c;
            pelvis.y += drop;
            for (int i = 0; i < 3; i++) {
                thigh[i].y += drop;
                float up = i == 2 ? 1.0f : -1.1f;             // the front knees come up forward, the back one back
                thigh[i].xRot = thigh[i].xRot * (1 - 0.6f * c) + up * c;
                shin[i].xRot += (i == 2 ? -1.9f : 2.0f) * c;
                foot[i].xRot = -thigh[i].xRot - shin[i].xRot;
            }
        }
        float sway = Mth.sin(walk * 0.55f) * 0.07f * speed + Mth.sin(t * 0.04f) * 0.03f;
        pelvis.y += bob * 0.6f * speed;
        torso.xRot = 0.32f + 0.95f * c + Mth.sin(t * 0.06f) * 0.03f;          // hunched over, heaving slowly; bent double crouched
        torso.zRot = sway;
        // the head hangs, lolling; it turns, slowly, to look at you
        head.yRot = Math.clamp(s.yRot, -60, 60) * Mth.DEG_TO_RAD * 0.7f;
        head.xRot = 0.35f - 1.05f * c + s.xRot * Mth.DEG_TO_RAD * 0.4f;     // crouched, it lifts its head to see where it's going
        head.zRot = Mth.sin(t * 0.03f) * 0.22f;
        // arms hang loose and swing out of step
        armL.xRot = -0.32f + Mth.sin(walk * 0.55f + 1) * 0.35f * speed + Mth.sin(t * 0.05f) * 0.05f;
        armR.xRot = -0.32f + Mth.sin(walk * 0.55f + 3) * 0.35f * speed + Mth.sin(t * 0.05f + 2) * 0.05f;
        armL.zRot = -0.08f - Mth.sin(t * 0.07f) * 0.03f;
        armR.zRot = 0.08f + Mth.sin(t * 0.07f + 1) * 0.03f;
        armL.xRot -= 0.9f * c;                                    // crouched, its arms reach out ahead, pulling it along
        armR.xRot -= 0.9f * c;
        // a swipe
        if (s.attack > 0) {
            float a = Mth.sin(s.attack * Mth.PI);
            armL.xRot -= a * 1.6f;
            armR.xRot -= a * 1.2f;
        }
    }
}
