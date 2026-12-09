package net.lal.backrooms.clock.client;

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
 * A clock guy as the author drew them (the sketch, front and back, three of them; 9 Dec brief: base it off the sketch): a round body (an outline
 * circle with an L on the front and dark grey sides, shaded in on the back) on two long thin legs that end in a foot pointing outwards, two thin arms from the sides of the circle,
 * and above it a short bar on a stem. The disc is 16 strips thick-4, widths {@link #STRIP_W}, so it is round; the texture is cut to
 * match by tools/make_clock.py. Three kinds: 0 a middling circle and a bar; 1 a big circle on short wide legs, no bar, with a thin frayed
 * line trailing from the right hand; 2 a small circle on long legs and a high bar.
 */
public class ClockManModel extends EntityModel<ClockManRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_man"), "main");
    public static final int[] STRIP_W = {6, 10, 12, 14, 14, 16, 16, 16, 16, 16, 16, 14, 14, 12, 10, 6};
    private static final int CORD = 3;
    /** Hat styles 1..12: boxes {swatch, x, y, z, w, h, d} in the head's space (the stem and bar sit at y -5..0, the blades at y -4). Each swatch is a flat colour in the texture at x 96, y 14 * swatch. */
    private static final float[][][] HATS = {
        {},
        {{0, -4.5f, -8, -3, 9, 8, 6}, {1, -4, -3, -6, 8, 1, 3}},                                   // 1 police cap: navy, black peak
        {{1, -4.5f, -8, -3, 9, 7, 6}, {8, -4.6f, -3.5f, -3.1f, 9.2f, 1, 6.2f}, {1, -4, -1.5f, -6, 8, 1, 3}},   // 2 security cap: black, grey band
        {{2, -4.5f, -9, -3, 9, 8, 6}, {2, -5, -1.5f, -3, 10, 1, 6}},                               // 3 military helmet: olive, rim
        {{3, -4.5f, -8, -3, 9, 7, 6}, {3, -5, -1.5f, -3, 10, 1, 6}},                               // 4 firefighter helmet: red
        {{4, -4.5f, -7, -3, 9, 7, 6}, {3, -1, -4.5f, -3.1f, 2, 2, 0.2f}},                          // 5 medical cap: white with a red cross-ish mark
        {{5, -4.5f, -7, -3, 9, 7, 6}, {1, -4, -1.5f, -6, 8, 1, 3}},                                // 6 postal cap: blue, black peak
        {{6, -4.5f, -8, -3, 9, 7, 6}, {6, -5, -1.5f, -4, 10, 1, 6}, {6, -1, -9, -3, 2, 1, 6}},     // 7 hard hat: yellow, brim, ridge
        {{4, -4, -8, -3, 8, 7, 6}, {4, -4.5f, -14, -3, 9, 6, 6}},                                  // 8 chef's hat: white, puffed
        {{7, -4.5f, -7, -3, 9, 7, 6}, {8, -4, -1.5f, -6, 8, 1, 3}},                                // 9 cashier's visor-cap: tan, grey peak
        {{7, -4, -7, -3, 8, 6, 6}, {7, -5, -1.5f, -3, 10, 1, 6}},                                  // 10 straw hat: tan, wide brim
        {{8, -4.5f, -6.5f, -3, 9, 6.5f, 6}},                                                       // 11 beret: grey
        {{8, -4.5f, -6, -3, 9, 6, 6}, {1, -4, -1, -6, 8, 1, 3}},                                   // 12 flat cap: grey, black peak
    };
    private final ModelPart[] hats = new ModelPart[HATS.length];

    private final ModelPart disc, head, stem, bar, bladeL, bladeR, legL, legR, kneeL, kneeR, armL, armR, elbowL, elbowR;
    private final ModelPart[] cord = new ModelPart[CORD];

    public ClockManModel(ModelPart root) {
        super(root);
        disc = root.getChild("disc");
        head = root.getChild("head");
        stem = head.getChild("stem");
        bar = head.getChild("bar");
        bladeL = head.getChild("blade_l");
        bladeR = head.getChild("blade_r");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
        kneeL = legL.getChild("knee");
        kneeR = legR.getChild("knee");
        armL = root.getChild("arm_l");
        armR = root.getChild("arm_r");
        elbowL = armL.getChild("elbow");
        elbowR = armR.getChild("elbow");
        for (int h = 1; h < HATS.length; h++) hats[h] = head.getChild("hat" + h);
        ModelPart p = elbowR.getChild("hand");
        for (int i = 0; i < CORD; i++) cord[i] = p = p.getChild("c" + i);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation knob = new CubeDeformation(0.25f);
        // ground is y 24; hips at y 11 (13 px legs: 7 thigh + 6 shin); the disc is 16 across and sits on them
        PartDefinition disc = root.addOrReplaceChild("disc", CubeListBuilder.create(), PartPose.offset(0, 4, 0));
        for (int i = 0; i < STRIP_W.length; i++) {
            int w = STRIP_W[i];
            disc.addOrReplaceChild("s" + i, CubeListBuilder.create().texOffs(0, 5 * i).addBox(-w / 2f, -8 + i, -2, w, 1, 4), PartPose.ZERO);
        }
        // the T on top: a short stem and crossbar, and a black blade (three tapering steps, tilted up) at each end
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, -4, 0));
        head.addOrReplaceChild("stem", CubeListBuilder.create().texOffs(48, 8).addBox(-0.5f, -3, -0.5f, 1, 3, 1), PartPose.ZERO);
        head.addOrReplaceChild("bar", CubeListBuilder.create().texOffs(48, 0).addBox(-3, -5, -1, 6, 2, 2), PartPose.ZERO);
        for (int h = 1; h < HATS.length; h++) {
            CubeListBuilder cb = CubeListBuilder.create();
            for (float[] b : HATS[h]) cb.texOffs(96, 14 * (int) b[0]).addBox(b[1], b[2], b[3], b[4], b[5], b[6]);
            head.addOrReplaceChild("hat" + h, cb, PartPose.ZERO);
        }
        for (int s = 0; s < 2; s++) {
            float sx = s == 0 ? 1 : -1;
            float x0 = s == 0 ? 0 : -5, x1 = s == 0 ? 0 : -4, x2 = s == 0 ? 0 : -3;
            PartDefinition b = head.addOrReplaceChild("blade_" + (s == 0 ? "l" : "r"), CubeListBuilder.create().texOffs(0, 90).addBox(x0, -1.5f, -0.5f, 5, 3, 1),
                    PartPose.offset(3 * sx, -4, 0));
            PartDefinition b2 = b.addOrReplaceChild("b", CubeListBuilder.create().texOffs(12, 90).addBox(x1, -1, -0.5f, 4, 2, 1), PartPose.offset(5 * sx, 0, 0));
            b2.addOrReplaceChild("c", CubeListBuilder.create().texOffs(22, 90).addBox(x2, -0.5f, -0.5f, 3, 1, 1), PartPose.offset(4 * sx, 0, 0));
        }
        for (int s = 0; s < 2; s++) {
            String n = s == 0 ? "l" : "r";
            float sx = s == 0 ? 1 : -1;
            // arms: shoulder, upper arm, elbow, forearm (6 + 6)
            PartDefinition arm = root.addOrReplaceChild("arm_" + n, CubeListBuilder.create().texOffs(88, 50).addBox(-1, -1, -1, 2, 2, 2, knob)
                    .texOffs(48, 50).addBox(-1, 0, -1, 2, 6, 2), PartPose.offset(8 * sx, 3, 0));
            PartDefinition elbow = arm.addOrReplaceChild("elbow", CubeListBuilder.create().texOffs(88, 50).addBox(-1, -1, -1, 2, 2, 2, knob)
                    .texOffs(58, 50).addBox(-1, 0, -1, 2, 6, 2), PartPose.offset(0, 6, 0));
            if (s == 1) {                                                   // a thin line trailing from the right hand: the frayed one of the middle figure
                PartDefinition p = elbow.addOrReplaceChild("hand", CubeListBuilder.create(), PartPose.offset(0, 6, 0));
                for (int i = 0; i < CORD; i++) p = p.addOrReplaceChild("c" + i, CubeListBuilder.create().texOffs(48, 40).addBox(-0.5f, 0, -0.5f, 1, 6, 1), PartPose.offset(0, i == 0 ? 0 : 6, 0));
            }
            // legs: hip, thigh (7), knee, shin (6), the foot pointing outwards
            PartDefinition leg = root.addOrReplaceChild("leg_" + n, CubeListBuilder.create().texOffs(88, 50).addBox(-1, -1, -1, 2, 2, 2, knob)
                    .texOffs(68, 50).addBox(-1, 0, -1, 2, 7, 2), PartPose.offset(3 * sx, 11, 0));
            PartDefinition knee = leg.addOrReplaceChild("knee", CubeListBuilder.create().texOffs(88, 50).addBox(-1, -1, -1, 2, 2, 2, knob)
                    .texOffs(78, 50).addBox(-1, 0, -1, 2, 6, 2), PartPose.offset(0, 7, 0));
            knee.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(48, 34).addBox(s == 0 ? -1 : -4, 0, -1, 5, 1, 2), PartPose.offset(0, 6, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A stiff, snapping wave: it lingers at the ends and moves quickly between them. */
    private static float stiff(float x) {
        float v = Mth.sin(x);
        return Math.signum(v) * (float) Math.pow(Math.abs(v), 0.55);
    }

    @Override
    public void setupAnim(ClockManRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        // the three figures: [disc scale, leg length scale, arm spread, cord shown]
        float ds, ls, spread;
        boolean showCord;
        switch (s.kind) {
            case 1 -> { ds = 1.22f; ls = 0.8f; spread = 0.85f; showCord = true; }
            case 2 -> { ds = 0.78f; ls = 1.25f; spread = 0.5f; showCord = false; }
            default -> { ds = 1.0f; ls = 1.0f; spread = 0.62f; showCord = false; }
        }
        float swing = Math.min(1f, s.walkAnimationSpeed * 1.6f), pos = s.walkAnimationPos * 0.9f;
        float bob = -Math.abs(Mth.sin(pos)) * 1.1f * swing;                 // the body drops onto each planted foot
        float legLen = 13 * ls, hip = 24 - legLen;
        if (s.kneel) { swing = 0; bob = 0; hip += 6 * ls; }                   // kneeling: the hips drop to the thigh's length
        float cy = hip - 8 * ds + 1 + bob;                                  // the disc rests on the hips, overlapping them a little
        disc.y = cy;
        disc.xScale = disc.yScale = ds;
        disc.zRot = 0.03f * Mth.sin(s.ageInTicks * 0.05f + s.seed) + 0.09f * Mth.sin(pos) * swing;     // it rocks with the stride
        disc.yRot = 0.12f * Mth.sin(pos + 0.5f) * swing;
        head.y = cy - 8 * ds;
        head.zRot = disc.zRot * 0.5f;
        stem.yScale = 1f;
        for (int h = 1; h < HATS.length; h++) hats[h].visible = s.hat == h;
        stem.visible = bar.visible = bladeL.visible = bladeR.visible = s.hat == 0;   // [ANSWER 9 Dec] with a hat the propeller is removed and the hat sits straight on the head
        for (int i = 0; i < 2; i++) {
            ModelPart leg = i == 0 ? legL : legR, knee = i == 0 ? kneeL : kneeR, arm = i == 0 ? armL : armR, elbow = i == 0 ? elbowL : elbowR;
            float sx = i == 0 ? 1 : -1, ph = i == 0 ? 0 : Mth.PI;
            leg.y = hip + bob * 0f;
            leg.yScale = ls;
            leg.zRot = 0.1f * sx;
            if (s.kneel) { leg.xRot = 0f; knee.xRot = 1.5f; arm.xRot = -0.5f; elbow.xRot = -1.0f; }
            float st = stiff(pos + ph);
            leg.xRot = -st * 0.75f * swing;                                  // the thigh swings, stiffly
            knee.xRot = Math.max(0f, Mth.cos(pos + ph) * 1.25f + 0.1f) * swing + 0.05f;   // the knee bends as the leg passes, then locks straight
            arm.y = cy + 1 * ds;
            arm.x = 8 * ds * sx;
            arm.zRot = -spread * sx;                                        // down and out from the sides of the circle
            arm.xRot = stiff(pos + ph + Mth.PI) * 0.55f * swing;             // opposite the legs
            elbow.xRot = -(0.25f + 0.55f * Math.max(0f, Mth.cos(pos + ph + Mth.PI * 0.5f))) * (0.3f + 0.7f * swing);   // the elbow stays bent, and bends more at the back of the swing
            elbow.zRot = 0.12f * sx * (1 - swing);
            if (s.kneel) { leg.xRot = 0f; knee.xRot = 1.5f; arm.xRot = -0.5f; elbow.xRot = -1.0f; }
        }
        if (s.kneel) { disc.xRot = 0.35f; head.xRot = 0.35f; }                  // bowed
        if (s.mode == 1 && !s.kneel && swing < 0.2f) {                          // at work: both hands busy, the head dipping to the task
            for (int i = 0; i < 2; i++) {
                ModelPart arm = i == 0 ? armL : armR, elbow = i == 0 ? elbowL : elbowR;
                arm.xRot = -0.9f + 0.25f * Mth.sin(s.ageInTicks * 0.45f + i * 1.7f + s.seed);
                elbow.xRot = -1.2f + 0.3f * Mth.sin(s.ageInTicks * 0.6f + i * 2.1f);
            }
            head.xRot = 0.15f + 0.05f * Mth.sin(s.ageInTicks * 0.3f + s.seed);
        } else if (s.mode == 2) {                                               // panic: arms thrown up and flailing, the body jerking
            for (int i = 0; i < 2; i++) {
                ModelPart arm = i == 0 ? armL : armR, elbow = i == 0 ? elbowL : elbowR;
                float sx = i == 0 ? 1 : -1;
                arm.zRot = -2.5f * sx + 0.4f * Mth.sin(s.ageInTicks * 1.3f + i * 2f);
                arm.xRot = 0.5f * Mth.sin(s.ageInTicks * 1.1f + i);
                elbow.xRot = -0.6f + 0.5f * Mth.sin(s.ageInTicks * 1.7f + i * 3f);
            }
            disc.zRot += 0.18f * Mth.sin(s.ageInTicks * 1.5f);
        }
        for (int k = 0; k < CORD; k++) {
            cord[k].visible = showCord;
            cord[k].zRot = 0.25f * Mth.sin(s.ageInTicks * 0.08f + k * 0.9f + s.seed) - 0.2f;
            cord[k].xRot = 0.15f * Mth.cos(s.ageInTicks * 0.06f + k);
        }
    }
}
