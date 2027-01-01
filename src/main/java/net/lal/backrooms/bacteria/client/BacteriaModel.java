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
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Bacteria, traced from the author's picture of 24 Dec: a head like a lump of rock, wide at the top, with a wire loop either side of its
 * base; a rusty knot of a neck; shoulders of two wires; a spine that splits and closes twice; two arms down to the ground with three long claws
 * each; two legs of tangled, looping wire. No face.
 *
 * <p>Every wire is a list of points in the picture's own pixels ({x, y, width}, and how far back, where the picture can't say), a short box
 * from each to the next. {@link #K} turns them into model pixels: 46 1/2 tall. The arms bend at the elbow and wrist, the legs at the knee and ankle.
 *
 * <p>Texture (tools/make_bacteria_texture.py, 128 x 128 units): the head at (0,0), bare wire at (64,0), rust at (0,64), black wire at (64,64).
 */
public class BacteriaModel extends EntityModel<BacteriaRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria"), "main");

    private static final float K = 0.102f, MID = 148, GROUND = 491.5f, THICK = 1.15f;
    /** The joints, in the picture. */
    private static final float[] HIP = {146, 314}, NECK = {152, 122};
    private static final float[][] SHOULDER = {{89, 134}, {201, 131}}, ELBOW = {{79, 222}, {228, 200}}, WRIST = {{31, 409}, {279, 372}};
    private static final float[][] THIGH = {{124, 326}, {197, 327}}, KNEE = {{101, 374}, {203, 357}}, ANKLE = {{118, 438}, {213, 456}};
    /** The left foot is a little higher in the picture (it stands farther back); that leg is this much longer here, to reach the ground too. */
    private static final float LEFT_LEG = 1.115f;

    private static final int WIRE_U = 64, WIRE_V = 0, RUST_U = 0, RUST_V = 64, BLACK_U = 64, BLACK_V = 64;

    private final ModelPart body, torso, head;
    private final ModelPart[] arm = new ModelPart[2], fore = new ModelPart[2], hand = new ModelPart[2];
    private final ModelPart[][] finger = new ModelPart[2][3], tip = new ModelPart[2][3];
    private final ModelPart[] thigh = new ModelPart[2], shin = new ModelPart[2], foot = new ModelPart[2];

    public BacteriaModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        torso = body.getChild("torso");
        head = torso.getChild("head");
        for (int i = 0; i < 2; i++) {
            arm[i] = torso.getChild("arm" + i);
            fore[i] = arm[i].getChild("fore");
            hand[i] = fore[i].getChild("hand");
            for (int f = 0; f < 3; f++) {
                finger[i][f] = hand[i].getChild("f" + f);
                tip[i][f] = finger[i][f].getChild("tip");
            }
            thigh[i] = body.getChild("leg" + i);
            shin[i] = thigh[i].getChild("shin");
            foot[i] = shin[i].getChild("foot");
        }
    }

    // ------------------------------------------------------------------ the picture

    /** Fingers, from the palm to the claw: {x, y, width, back}; the second array of each pair is past the knuckle. */
    private static final float[][][][] FINGERS = {
            {{{31, 411, 7}, {29, 426, 6, -3}, {24, 438, 5, -7}, {20, 453, 5, -10}}, {{20, 453, 5, -10}, {20, 470, 5, -10}, {23, 489, 5, -7}},
             {{32, 411, 7}, {34, 426, 6, -5}, {35, 440, 5, -14}, {38, 454, 5, -20}}, {{38, 454, 5, -20}, {43, 470, 5, -22}, {48, 482, 5, -20}},
             {{32, 411, 6}, {41, 413, 5.5f}, {50, 422, 5, 3}, {58, 434, 5, 6}}, {{58, 434, 5, 6}, {68, 444, 5, 8}, {77, 450, 5, 8}, {82, 449, 4, 8}}},
            {{{280, 373, 7}, {288, 383, 5.5f, -2}, {299, 392, 5, -6}, {307, 401, 5, -9}}, {{307, 401, 5, -9}, {309, 415, 5, -10}, {312, 430, 5, -8}},
             {{282, 373, 7}, {297, 373, 6, -6}, {310, 376, 5, -14}, {321, 383, 5, -20}}, {{321, 383, 5, -20}, {330, 395, 5, -23}, {338, 408, 5, -23}, {342, 415, 5, -22}},
             {{284, 373, 6}, {296, 367, 4.2f, 3}, {307, 362, 4, 6}, {320, 362, 4, 8}, {332, 366, 4, 9}}, {{332, 366, 4, 9}, {343, 373, 4, 9}, {354, 386, 4.4f, 8}, {366, 402, 5, 6}}}};
    private static final float[][][] FEET = {
            {{118, 438, 5}, {119, 446, 5}, {118, 453, 5}, {115, 462, 5, -4}, {108, 466, 5, -8}, {101, 472, 5, -11}},
            {{213, 456, 6}, {217, 465, 5}, {218, 477, 5}, {222, 484, 5, -2}, {231, 488, 5, -5}, {245, 489, 5, -8}, {258, 489, 5, -11}, {264, 487, 5, -12}}};

    // ------------------------------------------------------------------ building

    private static PartDefinition joint(PartDefinition parent, String name, float[] at, float[] from) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset((at[0] - from[0]) * K, (at[1] - from[1]) * K, 0));
    }

    private static int count;

    /** A wire through these points of the picture, in a part whose joint is at {@code o}: a box from each to the next, and a thinner strand wound round it. */
    private static void wire(PartDefinition part, float[] o, int u, int v, float[]... pts) {
        for (int i = 0; i + 1 < pts.length; i++) {
            float[] a = pts[i], b = pts[i + 1];
            float az = a.length > 3 ? a[3] : 0, bz = b.length > 3 ? b[3] : 0;
            float dx = (b[0] - a[0]) * K, dy = (b[1] - a[1]) * K, dz = (bz - az) * K, len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            float w = (a[2] + b[2]) / 2 * K * THICK, over = w * 0.35f;
            int n = count++;
            PartDefinition s = part.addOrReplaceChild("w" + n, CubeListBuilder.create().texOffs(u + n * 7 % 48, v + n * 13 % 48).addBox(-w / 2, -over, -w / 2, w, len + 2 * over, w),
                    PartPose.offsetAndRotation((a[0] - o[0]) * K, (a[1] - o[1]) * K, az * K, (float) Math.asin(Mth.clamp(dz / len, -1, 1)), 0, (float) Math.atan2(-dx, dy)));
            float t = w * 0.6f, r = w * 0.36f, at = n * 1.9f;                          // the second strand
            s.addOrReplaceChild("t", CubeListBuilder.create().texOffs(u + n * 11 % 48, v + n * 5 % 48).addBox(-t / 2, 0, -t / 2, t, len, t),
                    PartPose.offsetAndRotation(Mth.cos(at) * r, 0, Mth.sin(at) * r, -Mth.sin(at) * r / len, 0, Mth.cos(at) * r / len));
        }
    }

    /** Left-leg points, reaching the ground. */
    private static float[][] longer(float[][] p) {
        float[][] q = new float[p.length][];
        for (int i = 0; i < p.length; i++) {
            q[i] = p[i].clone();
            q[i][1] = THIGH[0][1] + (p[i][1] - THIGH[0][1]) * LEFT_LEG;
        }
        return q;
    }

    private static float[] longer(float[] p) { return longer(new float[][]{p})[0]; }

    private static float[][] w(float... v) {
        float[][] p = new float[v.length / 4][];
        for (int i = 0; i < p.length; i++) p[i] = new float[]{v[i * 4], v[i * 4 + 1], v[i * 4 + 2], v[i * 4 + 3]};
        return p;
    }

    public static LayerDefinition createLayer() {
        count = 0;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset((HIP[0] - MID) * K, 24 - (GROUND - HIP[1]) * K, 0));

        // the hips
        wire(body, HIP, WIRE_U, WIRE_V, w(146, 312, 9, 0, 136, 318, 6, 0, 127, 322, 7, 0, 122, 329, 8, 0));
        wire(body, HIP, WIRE_U, WIRE_V, w(146, 312, 9, 0, 158, 313, 8, 0, 168, 319, 11, 0, 180, 321, 11, 0, 190, 325, 8, 0, 198, 327, 6, 0));

        // the spine
        PartDefinition torso = joint(body, "torso", HIP, HIP);
        wire(torso, HIP, RUST_U, RUST_V, w(153, 116, 34, 0, 152, 128, 31, 0, 148, 140, 25, 0, 148, 153, 17, 0));
        wire(torso, HIP, RUST_U, RUST_V, w(150, 152, 10, -2, 156, 156, 9, -3, 156, 161, 7, -2));
        wire(torso, HIP, WIRE_U, WIRE_V, w(143, 152, 7, 0, 142, 165, 6, 0, 142, 180, 6, 0, 143, 196, 6, 0, 147, 207, 7, 0, 148, 217, 8, 0));
        wire(torso, HIP, WIRE_U, WIRE_V, w(157, 160, 6, 0, 160, 170, 5, 3, 160, 187, 5, 3, 159, 205, 5, 2, 153, 211, 5, 0, 149, 217, 6, 0));
        wire(torso, HIP, WIRE_U, WIRE_V, w(148, 216, 5, 0, 138, 223, 4.5f, -3, 132, 232, 4.5f, -4, 135, 241, 4.5f, -3, 142, 250, 5, -1, 146, 258, 6, 0));
        wire(torso, HIP, WIRE_U, WIRE_V, w(149, 216, 5, 0, 154, 225, 5, 3, 157, 234, 5, 4, 153, 245, 4.5f, 2, 148, 258, 5, 0));
        wire(torso, HIP, WIRE_U, WIRE_V, w(147, 257, 6, 0, 147, 265, 7, 0, 146, 278, 8, 0, 145, 289, 7, 0, 142, 295, 8, 0, 146, 303, 7, 0, 145, 314, 10, 0));
        wire(torso, HIP, WIRE_U, WIRE_V, w(144, 296, 6, 0, 138, 294, 5, -2));
        // the shoulders: two wires each side
        wire(torso, HIP, BLACK_U, BLACK_V, w(134, 127, 6, 6, 114, 127, 4.5f, 8, 103, 124, 5, 6, 94, 127, 6, 2, 89, 134, 8, 0));
        wire(torso, HIP, BLACK_U, BLACK_V, w(142, 147, 7, -5, 126, 146, 5, -9, 112, 143, 4.5f, -9, 100, 141, 4.5f, -7, 89, 138, 5, 0));
        wire(torso, HIP, WIRE_U, WIRE_V, w(164, 126, 6, 5, 186, 125, 5, 7, 196, 129, 6, 3, 203, 130, 6, 0, 214, 127, 6, -2, 221, 126, 5, -3, 225, 121, 5, -3));
        wire(torso, HIP, WIRE_U, WIRE_V, w(156, 146, 5, -5, 168, 140, 4, -8, 180, 135, 4, -8, 198, 131, 5, 0));

        head(joint(torso, "head", NECK, HIP));

        for (int i = 0; i < 2; i++) {
            PartDefinition arm = joint(torso, "arm" + i, SHOULDER[i], HIP), fore = joint(arm, "fore", ELBOW[i], SHOULDER[i]), hand = joint(fore, "hand", WRIST[i], ELBOW[i]);
            if (i == 0) {
                wire(arm, SHOULDER[0], WIRE_U, WIRE_V, w(89, 134, 8, 0, 85, 145, 6, 0, 84, 160, 6, 0, 85, 175, 5.5f, 0, 85, 190, 6, 0, 82, 206, 6, 0, 79, 222, 5.5f, 0));
                wire(fore, ELBOW[0], BLACK_U, BLACK_V, w(79, 222, 5.5f, 0, 77, 236, 5.5f, 0, 73, 251, 6, 0, 68, 270, 6, 0, 65, 285, 5.5f, 0, 62, 300, 5.5f, 0, 58, 315, 5.5f, 0, 56, 330, 6, 0,
                        54, 338, 6, 0, 47, 344, 5, 0, 43, 355, 6, 0, 39, 367, 6, 0, 35, 380, 5, 0, 32, 392, 5, 0, 31, 411, 5.5f, 0));
            } else {
                wire(arm, SHOULDER[1], WIRE_U, WIRE_V, w(201, 131, 6, 0, 205, 145, 5, 0, 208, 160, 5, 0, 209, 175, 5, 0, 211, 188, 5, 0, 215, 197, 5, 0, 221, 201, 4, 0, 228, 199, 5, 0));
                wire(arm, SHOULDER[1], BLACK_U, BLACK_V, w(226, 201, 5, 0, 230, 196, 4, 0));
                wire(fore, ELBOW[1], BLACK_U, BLACK_V, w(228, 200, 5, 0, 232, 214, 5, 0, 238, 226, 5, 0, 244, 235, 5, 0, 246, 250, 4.5f, 0, 247, 265, 4.5f, 0, 250, 278, 5, 0, 253, 290, 5, 0,
                        259, 302, 5, 0, 265, 312, 5, 0, 270, 325, 5, 0, 273, 338, 5, 0, 277, 352, 5, 0, 278, 366, 5, 0, 281, 374, 6, 0));
            }
            for (int f = 0; f < 3; f++) {
                float[][] near = FINGERS[i][f * 2], far = FINGERS[i][f * 2 + 1];
                PartDefinition a = joint(hand, "f" + f, near[0], WRIST[i]);
                wire(a, near[0], BLACK_U, BLACK_V, near);
                PartDefinition b = a.addOrReplaceChild("tip", CubeListBuilder.create(), PartPose.offset((far[0][0] - near[0][0]) * K, (far[0][1] - near[0][1]) * K, far[0][3] * K));
                float[][] rel = new float[far.length][];
                for (int n = 0; n < far.length; n++) rel[n] = new float[]{far[n][0], far[n][1], far[n][2], far[n][3] - far[0][3]};
                wire(b, far[0], BLACK_U, BLACK_V, rel);
            }
        }

        // the left leg: a long narrow triangle of wire, a bare stretch, a small eye, a knot, a bent foot
        float[] knee = longer(KNEE[0]), ankle = longer(ANKLE[0]);
        PartDefinition leg = joint(body, "leg0", THIGH[0], HIP), shin = joint(leg, "shin", knee, THIGH[0]), foot = joint(shin, "foot", ankle, knee);
        wire(leg, THIGH[0], WIRE_U, WIRE_V, longer(w(122, 328, 8, 0, 116, 340, 5, 0, 110, 350, 5, 0, 105, 361, 6, 0, 101, 375, 7, 0)));
        wire(leg, THIGH[0], BLACK_U, BLACK_V, longer(w(125, 330, 4.5f, 0, 125, 345, 4.5f, -4, 125, 357, 4.5f, -5, 118, 362, 5, -3, 108, 367, 5, -1, 101, 374, 5, 0)));
        wire(shin, knee, BLACK_U, BLACK_V, longer(w(101, 374, 6.5f, 0, 98, 383, 6.5f, 0, 99, 393, 6.5f, 0, 103, 402, 6, 0, 106, 412, 5, 2, 111, 419, 5, 0)));
        wire(shin, knee, BLACK_U, BLACK_V, longer(w(102, 400, 5, 0, 112, 406, 4.5f, -4, 118, 411, 4.5f, -4, 113, 419, 5, 0)));
        wire(shin, knee, BLACK_U, BLACK_V, longer(w(111, 418, 7, 0, 112, 424, 9, 0, 118, 428, 6, -2, 111, 431, 9, 0, 118, 438, 6, 0)));
        wire(foot, ankle, BLACK_U, BLACK_V, longer(FEET[0]));

        // the right leg: a narrow loop, a round one each side, a small one, a knot, a long flat foot
        leg = joint(body, "leg1", THIGH[1], HIP);
        shin = joint(leg, "shin", KNEE[1], THIGH[1]);
        foot = joint(shin, "foot", ANKLE[1], KNEE[1]);
        wire(leg, THIGH[1], BLACK_U, BLACK_V, w(196, 327, 5.5f, 0, 196, 340, 5, -2, 199, 352, 5.5f, 0, 202, 358, 7, 0));
        wire(leg, THIGH[1], BLACK_U, BLACK_V, w(198, 326, 5, 0, 205, 333, 6, 2, 206, 343, 6, 3, 204, 353, 7, 0, 203, 358, 7, 0));
        wire(shin, KNEE[1], BLACK_U, BLACK_V, w(201, 356, 6, 0, 200, 365, 4.5f, 0, 200, 375, 5, 0, 206, 379, 5, 2, 209, 388, 5, 1, 212, 394, 6, 0, 212, 406, 8, 0, 208, 418, 4.5f, 2, 210, 429, 5, 0));
        wire(shin, KNEE[1], BLACK_U, BLACK_V, w(204, 359, 5, 0, 212, 363, 4.5f, 4, 218, 371, 4.5f, 7, 221, 380, 5, 6, 217, 387, 5, 3, 211, 391, 6, 0));
        wire(shin, KNEE[1], BLACK_U, BLACK_V, w(200, 375, 5, 0, 191, 379, 5, -5, 186, 388, 5, -8, 187, 397, 5, -7, 195, 405, 5, -4, 203, 411, 5, 0, 200, 421, 5, -2, 204, 427, 6, 0, 210, 431, 6, 0));
        wire(shin, KNEE[1], BLACK_U, BLACK_V, w(212, 394, 5, 0, 206, 402, 5, 0, 203, 411, 5, 0));
        wire(shin, KNEE[1], BLACK_U, BLACK_V, w(209, 430, 7, 0, 214, 436, 7, 0, 210, 441, 8, 0, 218, 444, 5, -2, 210, 447, 8, 0, 213, 457, 6, 0));
        wire(foot, ANKLE[1], BLACK_U, BLACK_V, FEET[1]);
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Its outline in the picture: left and right edge every ten pixels down from the top. */
    private static final float[][] HEAD = {{107, 184}, {101.5f, 189.5f}, {102.5f, 189}, {105, 188}, {106.5f, 187}, {111, 180}, {117, 177}, {122, 174}, {136, 170}};

    /** The lump: a layer of two crossed boxes for each ten pixels, each turned and shifted a little so that it is rough all round, and the loops under it. */
    private static void head(PartDefinition head) {
        for (int i = 0; i < HEAD.length; i++) {
            float w = (HEAD[i][1] - HEAD[i][0]) * K, cx = ((HEAD[i][0] + HEAD[i][1]) / 2 - NECK[0]) * K, y = (41 + 9.6f * i - NECK[1]) * K, h = 9.6f * K + 0.1f;
            float deep = w * 0.86f, turn = ((i * 37) % 11 - 5) * 0.012f, cz = ((i * 29) % 7 - 3) * 0.06f;
            layer(head, "h" + i, i, w, h, deep * 0.72f, cx, y, cz, turn);
            layer(head, "g" + i, i, w * 0.76f, h, deep, cx + ((i * 17) % 5 - 2) * 0.05f, y, cz, turn);
        }
        java.util.Random q = new java.util.Random(41);                                                       // rough lumps all over it, so that no layer shows as a layer
        for (int i = 0; i < HEAD.length - 1; i++)
            for (int n = 0; n < 9; n++) {
                float in = (i + q.nextFloat()) / HEAD.length * (HEAD.length - 1);
                int a = Math.min(HEAD.length - 2, (int) in);
                float half = Mth.lerp(in - a, HEAD[a][1] - HEAD[a][0], HEAD[a + 1][1] - HEAD[a + 1][0]) / 2 * K, cx = Mth.lerp(in - a, HEAD[a][0] + HEAD[a][1], HEAD[a + 1][0] + HEAD[a + 1][1]) / 2;
                float at = (n + q.nextFloat() * 0.7f) * Mth.TWO_PI / 9, big = 2.6f + q.nextFloat() * 1.2f, tall = 1.9f + q.nextFloat() * 1.3f, deep = big / 2 - 0.12f - q.nextFloat() * 0.22f;
                float x = (cx - NECK[0]) * K + Mth.cos(at) * (half - deep), z = -Mth.sin(at) * (half * 0.86f - deep), y = (44 + 9.6f * in - NECK[1]) * K;
                head.addOrReplaceChild("r" + i + "_" + n, CubeListBuilder.create().texOffs(Mth.clamp(Math.round(20 + Mth.cos(at) * half - big * 1.5f), 0, 40), Mth.clamp(Math.round(14 + in - big), 0, 40))
                        .addBox(-big / 2, -tall / 2, -big / 2, big, tall, big), PartPose.offsetAndRotation(x, y, z, q.nextFloat() * 0.24f - 0.12f, Mth.HALF_PI - at + q.nextFloat() * 0.3f - 0.15f, q.nextFloat() * 0.24f - 0.12f));
            }
        for (float[] b : new float[][]{{133, 38, 9, 7, 5}, {170, 41, 26, 4, -8}, {112, 44, 12, 4, 6}, {150, 41, 30, 3, 9}})                 // the bumps on its top
            head.addOrReplaceChild("b" + count++, CubeListBuilder.create().texOffs(count * 9 % 30, 34 + count * 5 % 14).addBox(-b[2] / 2 * K, 0, -b[2] / 2 * K, b[2] * K, b[3] * K, b[2] * K),
                    PartPose.offsetAndRotation((b[0] - NECK[0]) * K, (b[1] - 1 - NECK[1]) * K, b[4] * K, 0.05f, b[0], 0.08f));
        wire(head, NECK, BLACK_U, BLACK_V, w(120, 101, 6, 4, 102, 101, 5, 8, 90, 105, 4.5f, 6, 83, 111, 6, 0, 92, 112, 4.5f, -6, 103, 108, 5, -7, 120, 101, 5, -3));
        wire(head, NECK, BLACK_U, BLACK_V, w(168, 106, 6, 5, 190, 106, 4.5f, 10, 205, 106, 4.5f, 8, 213, 111, 5, 0, 205, 117, 4.5f, -8, 192, 121, 4.5f, -10, 178, 119, 4.5f, -6, 168, 112, 5, 0));
    }

    /** The front's middle is always at (20, 14 + layer) of the sheet, so that what is painted there runs on from layer to layer. */
    private static void layer(PartDefinition head, String name, int i, float w, float h, float d, float cx, float y, float cz, float turn) {
        head.addOrReplaceChild(name, CubeListBuilder.create().texOffs(Math.max(0, Math.round(20 - d - w / 2)), Math.max(0, Math.round(14 + i - d))).addBox(-w / 2, 0, -d / 2, w, h, d),
                PartPose.offsetAndRotation(cx, y, cz, 0, turn, 0));
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void setupAnim(BacteriaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed * 1.4f), crawl = s.crawl;
        float rate = s.hunting ? 0.62f : 0.42f;
        float freeze = Math.max(s.listen, Math.max(s.notice, s.pause)), move = speed * (1 - freeze);        // 0..1: it stops dead
        float hunt = s.hunting ? move : 0, up = 1 - crawl, hit = s.attack > 0 ? Mth.sin(s.attack * Mth.PI) : 0;

        // ---- the torso: folds forward to hunt and to crawl; sways as if it hung from its head
        torso.xRot = 0.05f * move + 0.22f * hunt + s.investigate * 0.3f + s.search * 0.12f + crawl * 1.3f - s.howl * 0.22f * up + 0.35f * hit * up;
        torso.zRot = s.lean * 0.16f + Mth.sin(walk * rate) * 0.07f * move + Mth.sin(t * 0.045f) * 0.012f;
        torso.yRot = Mth.sin(walk * rate) * 0.12f * move + (s.search > 0.05f ? Mth.sin(t * 0.045f) * 0.2f * s.search : 0);

        // ---- the head: leads every turn; cocks to listen; snaps to notice; hangs to search
        head.yRot = Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -1.2f, 1.2f) * up;
        head.zRot = s.listen * 0.5f + s.notice * 0.62f + s.pause * 0.42f + s.lean * 0.12f + Mth.sin(t * 0.05f) * 0.03f + Mth.sin(t * 0.33f) * 0.012f * s.pause
                - (crawl > 0.5f ? Mth.clamp(s.yRot * Mth.DEG_TO_RAD, -0.8f, 0.8f) * crawl : 0);
        head.xRot = s.xRot * Mth.DEG_TO_RAD * 0.5f + s.investigate * 0.2f + s.search * 0.25f * Mth.sin(t * 0.04f) - torso.xRot * 0.55f - s.howl * 0.5f;
        if (s.search > 0.05f) head.yRot += Mth.sin(t * 0.045f) * 0.5f * s.search;
        if (freeze > 0.5f) head.xRot += Mth.sin(t * 0.7f) * 0.02f;                                           // a tremor while it holds still
        if (s.howl > 0) head.zRot += Mth.sin(t * 2.1f) * 0.05f * s.howl;

        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1, c = Mth.sin(walk * rate + (i == 0 ? 0 : Mth.PI)), lift = Math.max(0, Mth.cos(walk * rate + (i == 0 ? 0 : Mth.PI)));
            // ---- the legs: long stiff strides, the knee giving only as the foot comes through; folded under it when it crawls
            thigh[i].xRot = -c * move * (s.hunting ? 0.62f : 0.42f) * (1 - crawl * 0.4f) - lift * move * 0.25f - crawl * 1.3f;
            shin[i].xRot = lift * move * (s.hunting ? 0.95f : 0.65f) + 0.04f * move + crawl * 2.05f;
            thigh[i].zRot = -side * crawl * 0.35f;
            foot[i].xRot = -lift * move * 0.25f + crawl * 0.3f;

            // ---- the arms: hang to the ground; swing against the legs, drawn in a little; reach ahead to hunt; walk ahead of it when it crawls
            float idle = Mth.sin(t * 0.04f + i * 1.7f) * 0.02f;
            arm[i].xRot = c * move * 0.34f - hunt * (0.95f + 0.3f * c) - crawl * (0.35f - c * move * 0.35f) + idle - torso.xRot * 0.6f * up - s.howl * 0.25f * up - hit * 1.5f;
            fore[i].xRot = -move * 0.12f - lift * move * 0.12f - hunt * 0.35f - crawl * (1.75f + lift * move * 0.25f) - s.howl * 0.35f * up - hit * 0.5f + idle * 1.5f;
            arm[i].zRot = side * (move * (i == 0 ? 0.06f : 0.2f) + crawl * -0.25f - s.howl * 0.35f * up);
            fore[i].zRot = side * (move * (i == 0 ? 0.03f : 0.12f) + crawl * 0.1f);
            hand[i].xRot = hunt * 0.35f + crawl * 0.75f + hit * 0.6f + Mth.sin(t * 0.05f + i) * 0.03f;
            for (int f = 0; f < 3; f++) {
                float fl = Mth.sin(t * 0.09f + i * 2 + f * 1.3f), jerk = Mth.sin(t * 0.61f + i * 2.3f + f * 4.1f) > 0.97f ? 0.16f : 0;             // now and then one twitches
                finger[i][f].xRot = fl * 0.05f - jerk - s.howl * 0.35f - hunt * 0.25f;
                tip[i][f].xRot = fl * 0.07f + jerk + hunt * 0.45f + s.howl * 0.3f;
            }
        }

        // ---- on the ground: it stands on whichever foot is lower, and an arm that would reach into the floor is drawn up
        body.y += 24 - Math.max(low(0), low(1));
        for (int i = 0; i < 2; i++) {
            float y0 = world(body, torso, arm[i]).transformPosition(new Vector3f()).y, y1 = clawY(i);
            if (y1 > 24 && y1 > y0) {
                float f = Math.max(0.4f, (24 - y0) / (y1 - y0));
                arm[i].xScale = arm[i].yScale = arm[i].zScale = f;
            }
        }
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }

    private static Matrix4f world(ModelPart... chain) {
        Matrix4f m = new Matrix4f();
        for (ModelPart p : chain) m.translate(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot).scale(p.xScale, p.yScale, p.zScale);
        return m;
    }

    /** The lowest point of a foot's wire (model pixels, down; the ground is 24). */
    private float low(int i) {
        Matrix4f m = world(body, thigh[i], shin[i], foot[i]);
        float low = -1e9f;
        for (float[] p : i == 0 ? longer(FEET[0]) : FEET[1]) {
            float[] o = i == 0 ? longer(ANKLE[0]) : ANKLE[1];
            low = Math.max(low, m.transformPosition(new Vector3f((p[0] - o[0]) * K, (p[1] - o[1]) * K, (p.length > 3 ? p[3] : 0) * K)).y + p[2] * K * 0.5f);
        }
        return low;
    }

    /** The lowest claw of a hand. */
    private float clawY(int i) {
        float low = -1e9f;
        for (int f = 0; f < 3; f++) {
            Matrix4f m = world(body, torso, arm[i], fore[i], hand[i], finger[i][f], tip[i][f]);
            float[][] far = FINGERS[i][f * 2 + 1];
            for (float[] p : far) low = Math.max(low, m.transformPosition(new Vector3f((p[0] - far[0][0]) * K, (p[1] - far[0][1]) * K, (p[3] - far[0][3]) * K)).y + p[2] * K * 0.5f);
        }
        return low;
    }

    /** For tests: how high the top of its head is (model pixels over the ground). */
    public float top() {
        Matrix4f m = world(body, torso, head);
        float high = 1e9f;
        for (float x : new float[]{-4.5f, 4.5f}) for (float z : new float[]{-3.9f, 3.9f}) high = Math.min(high, m.transformPosition(new Vector3f(x, (38 - NECK[1]) * K, z)).y);
        return 24 - high;
    }

    /** For tests: after {@link #setupAnim}, the lowest point of its hands and feet, in model pixels; the ground plane is 24. */
    public float lowestClawY() {
        return Math.max(Math.max(low(0), low(1)), Math.max(clawY(0), clawY(1)));
    }
}
