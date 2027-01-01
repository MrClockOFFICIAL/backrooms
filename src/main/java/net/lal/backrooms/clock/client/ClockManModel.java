package net.lal.backrooms.clock.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.ClockManEntity;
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
 * A clock guy as the author drew them (the pencil sketch, three of them from the front and the same three from behind): a round body with an L on the front and
 * its back shaded in, straight thin arms held out from its sides, straight thin legs with small feet turned outwards, and a wide bar on a short stem on top.
 * 0: a middling body and a bar. 1: a bigger body with only a stub, no bar. 2: a small body, a bar, and long limbs for its size.
 * 3 isn't in the sketch: the Hourless, with no L, legs too long and a bar that turns too fast.
 * The body is built twice as fine as the rest and drawn at half size. The textures (tools/make_clock_men.py) are cut to match.
 */
public class ClockManModel extends EntityModel<ClockManRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_man"), "main");
    /** Of each kind: the body's radius, thigh, shin, upper arm, forearm, the bar's half length (0: none), the stem's height, and a hat's size. */
    private static final float[][] BUILD = {
        {8.0f, 6.6f, 6.4f, 6.4f, 6.2f, 8.2f, 2.4f, 1.0f},
        {9.5f, 6.4f, 6.2f, 5.8f, 5.6f, 0.0f, 1.4f, 1.1f},
        {5.4f, 8.6f, 8.4f, 6.2f, 6.0f, 6.6f, 1.9f, 0.78f},
        {8.0f, 13.5f, 13.5f, 10.5f, 11.5f, 9.5f, 3.2f, 1.0f},
    };
    private static final int ROWS = 32;
    /** Hat styles 1..12: boxes {swatch, x, y, z, w, h, d} in the head's space, whose origin is the top of the body. Each swatch is a flat colour at x 160, y 14 * swatch. */
    private static final float[][][] HATS = {
        {},
        {{0, -4.5f, -6, -3, 9, 7, 6}, {1, -4, -0.5f, -6, 8, 1, 3}},                                // 1 police cap: navy, black peak
        {{1, -4.5f, -6, -3, 9, 7, 6}, {8, -4.6f, -1.5f, -3.1f, 9.2f, 1, 6.2f}, {1, -4, -0.5f, -6, 8, 1, 3}},   // 2 security cap: black, grey band
        {{2, -4.5f, -6, -3, 9, 7, 6}, {2, -5, 0, -3.5f, 10, 1, 7}},                                // 3 military helmet: olive, rim
        {{3, -4.5f, -6, -3, 9, 7, 6}, {3, -5, 0, -3.5f, 10, 1, 7}},                                // 4 firefighter's helmet: red
        {{4, -4.5f, -5, -3, 9, 6, 6}, {3, -1, -3.5f, -3.1f, 2, 2, 0.2f}},                          // 5 medical cap: white with a red mark
        {{5, -4.5f, -5, -3, 9, 6, 6}, {1, -4, -0.5f, -6, 8, 1, 3}},                                // 6 postal cap: blue, black peak
        {{6, -4.5f, -6, -3, 9, 7, 6}, {6, -5, 0, -4, 10, 1, 7}, {6, -1, -7, -3, 2, 1, 6}},         // 7 hard hat: yellow, brim, ridge
        {{4, -4, -6, -3, 8, 7, 6}, {4, -4.5f, -12, -3, 9, 6, 6}},                                  // 8 chef's hat: white, puffed
        {{7, -4.5f, -5, -3, 9, 6, 6}, {8, -4, -0.5f, -6, 8, 1, 3}},                                // 9 cashier's cap: tan, grey peak
        {{7, -4, -5, -3, 8, 6, 6}, {7, -6, 0, -4, 12, 1, 8}},                                      // 10 straw hat: tan, wide brim
        {{8, -4.5f, -4.5f, -3, 9, 5.5f, 6}},                                                       // 11 beret: grey
        {{8, -4.5f, -4, -3, 9, 5, 6}, {1, -4, 0, -6, 8, 1, 3}},                                    // 12 flat cap: grey, black peak
    };

    private final ModelPart body, head, stem, bar;
    private final ModelPart[] hats = new ModelPart[HATS.length], arm = new ModelPart[2], elbow = new ModelPart[2], leg = new ModelPart[2], knee = new ModelPart[2], foot = new ModelPart[2];
    private final ModelPart[] upper = new ModelPart[2], lower = new ModelPart[2], thigh = new ModelPart[2], shin = new ModelPart[2];

    public ClockManModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = root.getChild("head");
        stem = head.getChild("stem");
        bar = head.getChild("bar");
        for (int h = 1; h < HATS.length; h++) hats[h] = head.getChild("hat" + h);
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "l" : "r";
            arm[i] = root.getChild("arm_" + n);
            upper[i] = arm[i].getChild("bone");
            elbow[i] = arm[i].getChild("elbow");
            lower[i] = elbow[i].getChild("bone");
            leg[i] = root.getChild("leg_" + n);
            thigh[i] = leg[i].getChild("bone");
            knee[i] = leg[i].getChild("knee");
            shin[i] = knee[i].getChild("bone");
            foot[i] = knee[i].getChild("foot");
        }
    }

    /** Half the width of a row of a circle this big, in whole units. */
    private static int half(int row, double r) {
        double y = row + 0.5 - ROWS / 2.0;
        return (int) Math.round(Math.sqrt(Math.max(0, r * r - y * y)));
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder plate = CubeListBuilder.create(), rim = CubeListBuilder.create();
        for (int i = 0; i < ROWS; i++) {
            int in = half(i, 15.2), out = half(i, 16), hole = half(i, 14.2);
            float y = i - ROWS / 2f;
            if (in > 0) plate.texOffs(0, 7 * i).addBox(-in, y, -3, 2 * in, 1, 6);
            if (hole == 0) rim.texOffs(80, 0).addBox(-out, y, -4, 2 * out, 1, 8);
            else {
                rim.texOffs(80, 0).addBox(-out, y, -4, out - hole, 1, 8);
                rim.texOffs(80, 0).addBox(hole, y, -4, out - hole, 1, 8);
            }
        }
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        body.addOrReplaceChild("plate", plate, PartPose.ZERO);
        body.addOrReplaceChild("rim", rim, PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("stem", CubeListBuilder.create().texOffs(80, 60).addBox(-0.6f, -1, -0.6f, 1.2f, 1.6f, 1.2f), PartPose.ZERO);       // a unit tall, stretched
        head.addOrReplaceChild("bar", CubeListBuilder.create().texOffs(80, 60).addBox(-8, -0.6f, -0.75f, 16, 1.2f, 1.5f)
                .texOffs(80, 44).addBox(-1.1f, -0.9f, -1.1f, 2.2f, 1.6f, 2.2f), PartPose.ZERO);
        for (int h = 1; h < HATS.length; h++) {
            CubeListBuilder cb = CubeListBuilder.create();
            for (float[] b : HATS[h]) cb.texOffs(160, 14 * (int) b[0]).addBox(b[1], b[2], b[3], b[4], b[5], b[6]);
            head.addOrReplaceChild("hat" + h, cb, PartPose.ZERO);
        }
        CubeDeformation none = CubeDeformation.NONE;
        for (int s = 0; s < 2; s++) {
            String n = s == 0 ? "l" : "r";
            for (String limb : new String[]{"arm", "leg"}) {
                float w = limb.equals("arm") ? 0.7f : 0.8f, k = w + 0.25f;
                CubeListBuilder joint = CubeListBuilder.create().texOffs(80, 44).addBox(-k, -k, -k, 2 * k, 2 * k, 2 * k, none);
                CubeListBuilder bone = CubeListBuilder.create().texOffs(80, 20).addBox(-w, 0, -w, 2 * w, 8, 2 * w, none);                         // 8 long, stretched to fit
                PartDefinition a = root.addOrReplaceChild(limb + "_" + n, joint, PartPose.ZERO);
                a.addOrReplaceChild("bone", bone, PartPose.ZERO);
                PartDefinition b = a.addOrReplaceChild(limb.equals("arm") ? "elbow" : "knee", joint, PartPose.ZERO);
                b.addOrReplaceChild("bone", bone, PartPose.ZERO);
                if (limb.equals("leg"))
                    b.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(80, 20).addBox(s == 0 ? -0.9f : -3.6f, -1.1f, -1.1f, 4.5f, 1.1f, 2.2f, none), PartPose.ZERO);
            }
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(ClockManRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float[] b = BUILD[s.kind];
        float r = b[0], t = s.ageInTicks, seed = s.seed;
        int act = s.mode;
        boolean still = act == ClockManEntity.STILL, lying = act == ClockManEntity.SLEEP, sitting = act == ClockManEntity.SIT, dead = still || lying;
        float go = still ? 0 : Math.min(1f, s.walkAnimationSpeed * 1.6f), pos = s.walkAnimationPos * (s.kind == 3 ? 0.45f : s.kind == 2 ? 0.8f : 0.92f);
        float bounce = Math.abs(Mth.cos(pos)) * 1.0f * go;                      // up as the legs pass, down on each planted foot
        float reach = (b[1] + b[2]) * Mth.cos(LEG_OUT);
        float hip = 24 - (sitting ? 8.6f : s.kneel ? b[1] + 0.8f : reach) - bounce * 0.8f;
        float breath = dead ? 0 : Mth.sin(t * 0.07f + seed) * 0.12f;
        float cy = hip - r * 0.93f + breath;

        body.y = cy;
        body.xScale = body.yScale = r / 16f;
        body.zScale = 0.5f;
        body.zRot = s.lean + (dead ? 0 : 0.025f * Mth.sin(t * 0.045f + seed)) + 0.08f * Mth.sin(pos) * go;
        body.yRot = dead ? 0 : Mth.clamp(s.yRot, -50, 50) * Mth.DEG_TO_RAD * 0.75f + 0.1f * Mth.sin(pos + 0.5f) * go;
        body.xRot = dead ? 0 : Mth.clamp(s.xRot, -40, 40) * Mth.DEG_TO_RAD * 0.45f + 0.07f * go;
        if (s.kneel) body.xRot = 0.35f;
        if (act == ClockManEntity.LOOK_UP) body.xRot = -0.6f;

        head.y = cy - r * Mth.cos(body.xRot);                                   // the stem stands on the top of the body, wherever that leans to
        head.z = -r * Mth.sin(body.xRot);
        head.x = r * Mth.sin(body.zRot);
        head.xRot = body.xRot;
        head.yRot = body.yRot;
        head.zRot = body.zRot;
        boolean bare = s.hat == 0;
        for (int h = 1; h < HATS.length; h++) { hats[h].visible = s.hat == h; hats[h].xScale = hats[h].yScale = hats[h].zScale = b[7]; }
        stem.visible = bare;
        bar.visible = bare && b[5] > 0;
        stem.yScale = b[6];
        bar.y = -b[6] - 0.4f;
        bar.xScale = b[5] / 8f;
        bar.yRot = still && s.kind != 3 ? 0 : s.kind == 3 ? t * 0.9f : act == ClockManEntity.PANIC ? t * 0.7f + seed : s.walkAnimationPos * 0.35f;      // it turns gently as they walk, and rests square when they stand
        if (s.kind != 3 && act != ClockManEntity.PANIC && !still) bar.yRot = bar.yRot * go + 0.06f * Mth.sin(t * 0.03f + seed) * (1 - go);
        bar.zRot = dead ? 0 : 0.03f * Mth.sin(t * 0.11f + seed);

        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1, ph = i == 0 ? 0 : Mth.PI;
            leg[i].x = r * 0.36f * side;
            leg[i].y = hip;
            thigh[i].yScale = b[1] / 8f;
            knee[i].y = b[1];
            shin[i].yScale = b[2] / 8f;
            foot[i].y = b[2] + 0.2f;
            leg[i].zRot = -LEG_OUT * side;
            foot[i].zRot = LEG_OUT * side;
            leg[i].xRot = -Mth.sin(pos + ph) * 0.62f * go;
            knee[i].xRot = Math.max(0f, Mth.cos(pos + ph)) * 0.95f * go;        // it bends as it swings through, and lands straight
            foot[i].xRot = -(leg[i].xRot + knee[i].xRot) * 0.6f;

            arm[i].x = r * 0.93f * Mth.cos(body.yRot) * side;
            arm[i].z = -r * 0.93f * Mth.sin(body.yRot) * side;
            arm[i].y = cy + r * 0.12f + arm[i].x * Mth.sin(body.zRot);
            upper[i].yScale = b[3] / 8f;
            elbow[i].y = b[3];
            lower[i].yScale = b[4] / 8f;
            arm[i].zRot = -(0.62f - 0.16f * go) * side + (dead ? 0 : 0.03f * Mth.sin(t * 0.06f + seed + i));
            arm[i].xRot = Mth.sin(pos + ph) * 0.6f * go;
            elbow[i].xRot = -0.35f * go;
            if (s.kneel) { leg[i].xRot = 0; knee[i].xRot = 1.5f; arm[i].xRot = -0.5f; elbow[i].xRot = -1f; }
            if (sitting) {
                leg[i].xRot = -1.5f; leg[i].zRot = -0.12f * side; knee[i].xRot = 1.45f; foot[i].xRot = 0; foot[i].zRot = 0;
                arm[i].xRot = -0.75f; arm[i].zRot = -0.12f * side; elbow[i].xRot = -0.35f;       // hands on the knees
            }
        }
        switch (act) {
            case ClockManEntity.WORK -> {
                for (int i = 0; i < 2; i++) {
                    arm[i].xRot = -1.0f + 0.22f * Mth.sin(t * 0.42f + i * 1.7f + seed);
                    arm[i].zRot = (i == 0 ? 1 : -1) * 0.12f;
                    elbow[i].xRot = -0.7f + 0.3f * Mth.sin(t * 0.55f + i * 2.1f);
                }
                body.xRot += 0.16f;
            }
            case ClockManEntity.PANIC -> {
                for (int i = 0; i < 2; i++) {
                    float side = i == 0 ? 1 : -1;
                    arm[i].zRot = -2.6f * side + 0.35f * Mth.sin(t * 1.3f + i * 2f);
                    arm[i].xRot = 0.5f * Mth.sin(t * 1.1f + i);
                    elbow[i].xRot = -0.5f + 0.5f * Mth.sin(t * 1.7f + i * 3f);
                }
                body.zRot += 0.14f * Mth.sin(t * 1.5f);
            }
            case ClockManEntity.WAVE -> {
                arm[1].zRot = 2.5f + 0.32f * Mth.sin(t * 0.5f);
                arm[1].xRot = 0;
                elbow[1].zRot = 0.35f * Mth.sin(t * 0.5f - 0.7f);
            }
            case ClockManEntity.CARRY -> {
                for (int i = 0; i < 2; i++) { arm[i].xRot = -0.55f; arm[i].zRot = (i == 0 ? -1 : 1) * 0.1f; elbow[i].xRot = -1.05f; }
            }
            case ClockManEntity.SLEEP -> {                                      // flat on the back, on top of a bed
                root().xRot = -Mth.HALF_PI;
                root().y = 24 - 9 - 2;
                root().z = 4;
                for (int i = 0; i < 2; i++) { arm[i].zRot = (i == 0 ? -1 : 1) * 0.25f; leg[i].xRot = knee[i].xRot = 0; }
                body.y += 0.15f * Mth.sin(t * 0.06f + seed);
            }
            default -> { }
        }
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }

    private static final float LEG_OUT = 0.13f;
}
