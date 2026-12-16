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
    private static final float[][] LEGS = {{-4.5f, -2.5f}, {4.5f, -2.5f}, {-6.5f, 2.5f}};      // the third hip is low on the right flank
    private static final float[] HIP_DY = {0, 0, 11};      // x, z of each hip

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
    private static void slime(PartDefinition part, int u, int v, float x, float y, float z, float w, float h, float d, float inner, float outer) {
        part.addOrReplaceChild("slime_in", CubeListBuilder.create().texOffs(u, v + 128).addBox(x, y, z, w, h, d, new CubeDeformation(inner)), PartPose.ZERO);
        if (outer > 0)
            part.addOrReplaceChild("slime_out", CubeListBuilder.create().texOffs(u + 128, v).addBox(x, y, z, w, h, d, new CubeDeformation(outer)), PartPose.ZERO);
    }

    /** A box of the given texture swatch; (u, v) is a region of the body layer (the dark, wetter skin is at 0, 80). */
    private static CubeListBuilder cube(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    private static final int WET_U = 0, WET_V = 84;       // the dark, wetter skin: knuckles, knees, elbows, the neck, folds

    /** A swollen lump on a part, in the wet skin. */
    private static void lump(PartDefinition part, String name, float x, float y, float z, float w, float h, float d, float rx, float ry, float rz) {
        part.addOrReplaceChild(name, cube(WET_U, WET_V, -w / 2, -h / 2, -d / 2, w, h, d), PartPose.offsetAndRotation(x, y, z, rx, ry, rz));
    }

    /** A hand: a palm and five long fingers of different lengths, each bending at a second joint; the two hands are not alike. */
    private static void hand(PartDefinition arm, float y, boolean left) {
        PartDefinition palm = arm.addOrReplaceChild("fingers", cube(104, 12, -1.6f, 0, -1.2f, 3.2f, 3, 2.4f), PartPose.offset(0, y, 0));
        float[] len = left ? new float[]{5, 8.5f, 10, 7.5f, 4} : new float[]{4, 7, 9.5f, 8, 6.5f, 3.5f};
        for (int i = 0; i < len.length; i++) {
            float k = len.length == 5 ? i - 2f : i - 2.5f;
            PartDefinition f = palm.addOrReplaceChild("fa" + i, cube(104, 12, -0.45f, 0, -0.45f, 0.9f, len[i] * 0.55f, 0.9f),
                    PartPose.offsetAndRotation(k * 0.62f, 2.8f, 0.3f - Math.abs(k) * 0.15f, 0.12f + (i % 2) * 0.1f, 0, k * 0.2f));
            f.addOrReplaceChild("fb", cube(104, 12, -0.4f, 0, -0.4f, 0.8f, len[i] * 0.5f, 0.8f),
                    PartPose.offsetAndRotation(0, len[i] * 0.55f, 0, 0.35f + (i % 3) * 0.12f, 0, k * 0.08f));
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // pelvis: a heavy, slumped base with a belly that sags forward and to one side
        PartDefinition pelvis = root.addOrReplaceChild("pelvis",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5, -2, -4.5f, 10, 4, 9), PartPose.offset(0, HIP, 0.5f));
        slime(pelvis, 0, 0, -5, -2, -4.5f, 10, 4, 9, 0.4f, 0.7f);
        lump(pelvis, "belly", 1.2f, 2.2f, -4.2f, 7, 4.5f, 3.5f, 0.25f, 0.1f, -0.15f);
        lump(pelvis, "hip_l", 5.2f, 0, 1, 3, 3.6f, 5, 0, 0, 0.2f);
        lump(pelvis, "hip_r", -5, 0.4f, 0.5f, 2.4f, 3, 4.2f, 0, 0, -0.1f);

        // torso: tapering up to uneven shoulders, a swollen ridge down the back, folds across the chest
        PartDefinition torso = pelvis.addOrReplaceChild("torso",
                CubeListBuilder.create().texOffs(40, 0).addBox(-4.5f, -22, -3, 9, 22, 6), PartPose.offset(0, -1.5f, 0));
        slime(torso, 40, 0, -4.5f, -22, -3, 9, 22, 6, 0.35f, 0.7f);
        lump(torso, "waist", 0, -3, 0, 8.2f, 6, 5.4f, 0, 0.08f, 0);                                   // narrower at the waist, bulging over it
        lump(torso, "chest", -0.4f, -15, -0.4f, 10.6f, 9, 7f, 0.05f, -0.05f, 0.04f);
        lump(torso, "shoulder_r", -5.6f, -21.5f, 0, 5.4f, 5.4f, 6.4f, 0, 0.1f, -0.35f);               // the right shoulder: high and heavy
        lump(torso, "shoulder_l", 5.4f, -19.8f, 0.3f, 4f, 4.2f, 5f, 0, -0.1f, 0.3f);                  // the left: low and narrow
        lump(torso, "ridge", 0.8f, -12, 3.3f, 2.6f, 16, 2.2f, 0.05f, 0, 0.08f);                       // the back
        lump(torso, "lump_a", 2, -18, 3.4f, 5, 4.5f, 4, 0.2f, 0.4f, 0);
        lump(torso, "lump_b", -3, -8, 3.2f, 4.6f, 4, 3.6f, -0.3f, -0.2f, 0.1f);
        lump(torso, "lump_c", -4.8f, -20.5f, 0.5f, 3.4f, 3.4f, 3.4f, 0, 0.5f, 0.3f);
        for (int i = 0; i < 3; i++)                                                                    // creases across the chest and belly, dark and wet
            torso.addOrReplaceChild("fold" + i, cube(WET_U, WET_V, -4.9f, 0, -3.3f, 9.8f, 0.8f, 6.6f), PartPose.offsetAndRotation(0.2f * i, -6 - i * 4.6f, 0, 0.03f * (i - 1), 0.04f * (1 - i), 0.05f * i - 0.04f));

        // neck: thick, swollen at the base, leaning out forward from the shoulders; the head sits on it, not on a box edge
        PartDefinition neck = torso.addOrReplaceChild("neck", cube(WET_U, WET_V, -2.2f, -7, -2.2f, 4.4f, 8, 4.4f), PartPose.offsetAndRotation(0.4f, -20.5f, -0.8f, 0.32f, 0.1f, 0.12f));
        lump(neck, "neck_swell", -0.8f, -2, -0.4f, 5.6f, 3.2f, 5, 0, 0, 0.2f);

        PartDefinition head = torso.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(72, 0).addBox(-3.5f, -11, -5, 7, 11, 7), PartPose.offset(0, -22, -0.5f));
        slime(head, 72, 0, -3.5f, -11, -5, 7, 11, 7, 0.4f, 0.8f);                      // no face: just a long, swollen, wet skull
        lump(head, "cranium", -1.4f, -10.6f, -1.2f, 6.2f, 4.6f, 6.4f, 0.2f, 0.2f, 0.25f);   // the skull bulges to one side
        lump(head, "brow", 0.4f, -6f, -5.2f, 6f, 1.6f, 1.2f, 0.05f, 0, -0.12f);             // a faint ridge where a face would be
        lump(head, "jaw", 0.3f, -0.8f, -3f, 4.6f, 3.2f, 4.2f, 0.4f, 0.1f, 0.05f);          // the underside hangs, heavy
        float[][] headDrips = {{-2.5f, -5.6f, 6}, {1.0f, -5.7f, 10}, {2.8f, -5.2f, 4}, {-0.5f, 2.6f, 5}, {-3.6f, -1, 7}, {3.6f, -2, 8}, {0.2f, -6, 3}};
        for (int i = 0; i < headDrips.length; i++)
            head.addOrReplaceChild("drip" + i, CubeListBuilder.create().texOffs(104, 0).addBox(-0.5f, 0, -0.5f, 1, headDrips[i][2], 1),
                    PartPose.offset(headDrips[i][0], 0, headDrips[i][1]));
        float[][] bodyDrips = {{-3, -4.4f, 7}, {2, -4.4f, 5}, {4.6f, -1, 8}, {-1, 4.4f, 6}, {-4.8f, 1, 9}, {0.5f, -4.4f, 11}, {3, 4.4f, 4}};
        for (int i = 0; i < bodyDrips.length; i++)
            torso.addOrReplaceChild("drip" + i, CubeListBuilder.create().texOffs(104, 0).addBox(-0.5f, 0, -0.5f, 1, bodyDrips[i][2], 1),
                    PartPose.offset(bodyDrips[i][0], -4, bodyDrips[i][1]));

        // arms: thick and swollen above the elbow, thin and long below; the left is longer than the right
        for (int side = 0; side < 2; side++) {
            boolean left = side == 0;
            float x = left ? 5.5f : -5.5f, extra = left ? 4 : 0;
            PartDefinition arm = torso.addOrReplaceChild(left ? "arm_l" : "arm_r",
                    CubeListBuilder.create().texOffs(side * 10, 32).addBox(-1.1f, 0, -1.1f, 2.2f, 26 + extra, 2.2f), PartPose.offset(x, left ? -19.5f : -20.8f, -0.5f));
            slime(arm, side * 10, 32, -1.1f, 0, -1.1f, 2.2f, 26 + extra, 2.2f, 0.3f, 0.55f);
            lump(arm, "bicep", 0, 4.5f, 0, left ? 3.4f : 4.2f, 9, left ? 3.4f : 4.2f, 0, 0, 0);
            lump(arm, "elbow", 0, 11.5f, 0.2f, 3.3f, 3.3f, 3.3f, 0.2f, 0, 0.2f);
            lump(arm, "wrist", 0, 23.5f + extra, 0, 2.6f, 2.4f, 2.6f, 0, 0, 0);
            arm.addOrReplaceChild("drip", CubeListBuilder.create().texOffs(104, 0).addBox(-0.5f, 0, -0.5f, 1, 7, 1), PartPose.offset(0, 26 + extra, 0));
            hand(arm, 24.5f + extra, left);
        }

        // three legs: thick thighs, a knee that swells, thin shins with a calf lump, a splayed foot of four long toes
        for (int i = 0; i < 3; i++) {
            float lean = i == 1 ? 0.25f : 0;
            boolean gimp = i == 2;                         // the third leg: shorter, crooked, out to the side
            float lt = gimp ? 11 : 17, ls = gimp ? 10 : 15;
            PartDefinition t = root.addOrReplaceChild("thigh" + i,
                    CubeListBuilder.create().texOffs(20 + i * 14, 32).addBox(-1.5f, 0, -1.5f, 3, lt, 3), PartPose.offset(LEGS[i][0], HIP + HIP_DY[i], LEGS[i][1]));
            slime(t, 20 + i * 14, 32, -1.5f, 0, -1.5f, 3, lt, 3, 0.3f, 0.6f);
            lump(t, "thigh_swell", 0.2f, 4.5f, 0, 4.4f, 8, 4.2f, 0, 0, 0.06f * (i - 1));
            PartDefinition sh = t.addOrReplaceChild("shin",
                    CubeListBuilder.create().texOffs(62 + i * 14, 32).addBox(-1.2f, 0, -1.2f, 2.4f, ls, 2.4f), PartPose.offset(0, lt, 0));
            slime(sh, 62 + i * 14, 32, -1.2f, 0, -1.2f, 2.4f, ls, 2.4f, 0.3f, 0.5f);
            lump(sh, "knee", 0, 0, -0.2f, 3.4f, 3f, 3.4f, 0, 0, 0);
            lump(sh, "calf", 0, 3.4f, 0.5f, 3.2f, 5f, 3f, -0.1f, 0, 0);
            PartDefinition foot = sh.addOrReplaceChild("foot",
                    CubeListBuilder.create().texOffs(i * 20, 64).addBox(-3, 0, -3.5f, 6, 1.2f, 6), PartPose.offset(0, ls, 0));
            lump(foot, "heel", 0, -1, 2f, 3, 2.4f, 2.6f, 0, 0, 0);
            for (int k = 0; k < 4; k++) {
                float spread = (k - 1.5f) * 0.42f + lean * 0.5f;
                PartDefinition toe = foot.addOrReplaceChild("toe" + k, cube(104, 12, -0.6f, 0, -3.8f - (k == 1 || k == 2 ? 1.2f : 0), 1.2f, 1, 4.6f),
                        PartPose.offsetAndRotation((k - 1.5f) * 1.5f, 0.1f, -2.8f, 0, spread, 0));
                toe.addOrReplaceChild("tip", cube(104, 12, -0.5f, 0, -3f, 1f, 0.8f, 3f), PartPose.offsetAndRotation(0, 0.1f, -3.8f - (k == 1 || k == 2 ? 1.2f : 0), 0, 0.2f * (k - 1.5f), 0));
            }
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
            if (i == 2) {                                   // the withered one: hangs crooked, twitching, barely taking weight
                thigh[i].xRot = -0.1f + Mth.sin(ph) * 0.18f * speed;
                thigh[i].zRot = 0.55f;
                thigh[i].yRot = -0.3f;
                shin[i].xRot = 0.35f + lift * 0.3f * speed;
                shin[i].zRot = -0.8f;
                shin[i].yRot = 0.5f;
                foot[i].xRot = -thigh[i].xRot - shin[i].xRot;
                foot[i].zRot = 0.25f;
                foot[i].yRot = -0.5f;
                bob += lift * 0.4f;
                continue;
            }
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
