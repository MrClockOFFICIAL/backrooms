package net.lal.backrooms.lattice.client;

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
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Oosna, from the author's sketch (9 Dec): exactly 3 blocks tall (48 px), thin and slouched, a lopsided grin, a ribbed bare chest, a long
 * human right arm and a stub where the left arm was, and two long tentacles growing out of his back (ten tapering segments each,
 * about 5.5 blocks): at rest one stretched out to the side and one hanging and trailing along the floor. A closed vertical slit on his
 * belly slit is pale like the rest of him. The texture layout is mirrored in {@code tools/make_oosna.py}.
 */
public class OosnaModel extends EntityModel<OosnaRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "oosna"), "main");
    public static final int SEGS = 10;
    private static final float SEG_LEN = 11f, TAPER = 0.95f;
    /** How far each segment bends sideways (round the front of his body) when reaching. */
    static final float CURL = -0.13f;

    private final ModelPart body, abdomen, chest, neck, head, armR, foreR, handR, stub;
    private final ModelPart[][] tent = new ModelPart[2][SEGS];
    private final ModelPart[] leg = new ModelPart[2], shin = new ModelPart[2], foot = new ModelPart[2];

    public OosnaModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        abdomen = body.getChild("abdomen");
        chest = abdomen.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        armR = chest.getChild("arm_r");
        foreR = armR.getChild("fore");
        handR = foreR.getChild("hand");
        stub = chest.getChild("stub");
        for (int i = 0; i < 2; i++) {
            ModelPart p = chest.getChild("tent" + i);
            tent[i][0] = p;
            for (int k = 1; k < SEGS; k++) tent[i][k] = p = p.getChild("s" + k);
            String s = i == 0 ? "r" : "l";
            leg[i] = root.getChild("leg_" + s);
            shin[i] = leg[i].getChild("shin");
            foot[i] = shin[i].getChild("foot");
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // ground is y 24; the hips are 22 px up; the whole figure is 48 px (3 blocks)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(50, 22).addBox(-3.5f, -4, -2, 7, 4, 4), PartPose.offset(0, 2, 0));
        PartDefinition abd = body.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(28, 22).addBox(-3, -5, -2, 6, 5, 4), PartPose.offset(0, -4, 0));
        PartDefinition chest = abd.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 22).addBox(-4.5f, -8, -2, 9, 8, 4), PartPose.offset(0, -5, 0));
        // sloped shoulders: a wedge of muscle each side of the neck, tilted down and out
        chest.addOrReplaceChild("trap_r", CubeListBuilder.create().texOffs(0, 36).addBox(-4, -1, -2, 4, 2, 4), PartPose.offsetAndRotation(-2f, -8, 0, 0, 0, -0.35f));
        chest.addOrReplaceChild("trap_l", CubeListBuilder.create().texOffs(0, 36).addBox(0, -1, -2, 4, 2, 4), PartPose.offsetAndRotation(2f, -8, 0, 0, 0, 0.35f));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(24, 0).addBox(-1, -2, -1, 2, 2, 2), PartPose.offset(0, -8, 0));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -7, -2.5f, 6, 7, 5), PartPose.offset(0, -2, 0));
        head.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(0, 12).addBox(-3, -7, -2.5f, 6, 2, 5, new CubeDeformation(0.4f)), PartPose.ZERO);
        // messy tufts of hair: a few thin spikes on top and over the brow
        float[][] tufts = {{-2.2f, -7.4f, -0.5f, 0.3f, 0.1f, -0.5f}, {1.6f, -7.5f, 0.6f, -0.2f, 0.2f, 0.45f}, {-0.4f, -7.5f, -2.2f, -0.45f, 0f, 0.1f}, {2.4f, -6.4f, -2.3f, -0.3f, 0f, 0.5f}, {-2.6f, -6.3f, -2.3f, -0.35f, 0f, -0.55f}};
        for (int i = 0; i < tufts.length; i++) {
            float[] t = tufts[i];
            head.addOrReplaceChild("tuft" + i, CubeListBuilder.create().texOffs(30, 76).addBox(-0.5f, -3, -0.5f, 1, 3, 1), PartPose.offsetAndRotation(t[0], t[1], t[2], t[3], t[4], t[5]));
        }
        // the long human arm (his right), hanging: upper arm, forearm, a hand with three long fingers
        PartDefinition arm = chest.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(0, 44).addBox(-1, 0, -1, 2, 10, 2), PartPose.offset(-5.5f, -7, 0));
        PartDefinition fore = arm.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(10, 44).addBox(-1, 0, -1, 2, 10, 2), PartPose.offset(0, 10, 0));
        PartDefinition hand = fore.addOrReplaceChild("hand", CubeListBuilder.create().texOffs(20, 44).addBox(-1, 0, -1.5f, 2, 3, 3), PartPose.offset(0, 10, 0));
        for (int k = 0; k < 3; k++) hand.addOrReplaceChild("finger" + k, CubeListBuilder.create().texOffs(32, 44).addBox(-0.5f, 0, -0.5f, 1, 3, 1), PartPose.offsetAndRotation(0, 3, -1 + k, 0.05f * k, 0, 0));
        // the stub where his left arm was: a short ragged end of an arm, with a bone showing
        PartDefinition stub = chest.addOrReplaceChild("stub", CubeListBuilder.create().texOffs(40, 44).addBox(-1.5f, 0, -1.5f, 3, 4, 3), PartPose.offsetAndRotation(5.5f, -7, 0, 0, 0, -0.12f));
        stub.addOrReplaceChild("splinter", CubeListBuilder.create().texOffs(30, 76).addBox(-0.5f, 0, -0.5f, 1, 3, 1), PartPose.offsetAndRotation(0.4f, 4, 0.2f, 0.2f, 0, 0.35f));
        // two tentacles from his back, each ten tapering segments, the last frayed
        for (int i = 0; i < 2; i++) {
            float sx = i == 0 ? -1 : 1;
            PartDefinition seg = chest.addOrReplaceChild("tent" + i, CubeListBuilder.create().texOffs(0, 76).addBox(-2, 0, -2, 4, 11, 4), PartPose.offset(sx * 2.4f, -5.5f, 2.6f));
            for (int k = 1; k < SEGS; k++) {
                seg = seg.addOrReplaceChild("s" + k, CubeListBuilder.create().texOffs(0, 76).addBox(-2, 0, -2, 4, 11, 4), PartPose.offset(0, SEG_LEN, 0).scaled(TAPER, TAPER, TAPER));
            }
            for (int f = 0; f < 4; f++) {                                       // the frayed tip: thin strands splayed from the last segment
                float a = f * 1.57f + i;
                seg.addOrReplaceChild("strand" + f, CubeListBuilder.create().texOffs(30, 76).addBox(-0.5f, 0, -0.5f, 1, 5, 1),
                        PartPose.offsetAndRotation(Mth.cos(a) * 1.0f, 10, Mth.sin(a) * 1.0f, Mth.sin(a) * 0.5f, 0, -Mth.cos(a) * 0.5f));
            }
        }
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            float sx = i == 0 ? -1 : 1;
            PartDefinition l = root.addOrReplaceChild("leg_" + s, CubeListBuilder.create().texOffs(0, 58).addBox(-1.5f, 0, -1.5f, 3, 11, 3), PartPose.offset(sx * 2, 2, 0));
            PartDefinition sh = l.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(14, 58).addBox(-1.5f, 0, -1.5f, 3, 9, 3), PartPose.offset(0, 11, 0));
            sh.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(28, 58).addBox(-1.5f, 0, -3.5f, 3, 2, 6), PartPose.offset(0, 9, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(OosnaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks;
        float sway = Mth.sin(t * 0.03f + s.seed) * 0.02f;
        // the stance: slouched, shoulders forward, the head hanging a little
        body.xRot = 0.08f - 0.2f * s.flinch;
        abdomen.xRot = 0.12f;
        chest.xRot = 0.12f + 0.1f * s.flinch;
        chest.zRot = sway;
        neck.xRot = 0.32f;
        head.xRot = -0.18f;
        // the head follows whoever he is watching, and tilts now and then (the tilt comes in slow pulses)
        float tilt = 0.1f * Mth.sin(t * 0.021f + s.seed) + 0.24f * (float) Math.pow(Math.max(0, Mth.sin(t * 0.045f + s.seed * 1.7f)), 8);
        head.zRot = tilt * (s.watching ? 1.6f : 1f);
        head.yRot = Math.clamp(s.yRot * Mth.DEG_TO_RAD, -1.0f, 1.0f);
        head.xRot += Math.clamp(s.xRot * Mth.DEG_TO_RAD, -0.6f, 0.6f);
        // legs: straight, loose, the weight a little on one
        for (int i = 0; i < 2; i++) {
            float sgn = i == 0 ? 1 : -1;
            leg[i].xRot = -0.04f * sgn;
            leg[i].zRot = 0.04f * sgn;
            shin[i].xRot = 0.05f;
            foot[i].xRot = -0.02f;
        }
        // walking and running: legs and arm swing, a forward lean and a bob; running is long, fast and bent
        float mv = s.gait == 0 ? 0 : s.strideSpeed;
        float run = s.gait == 2 ? mv : 0;
        float ph = s.stridePos * (0.6662f + 0.35f * run);
        if (mv > 0) {
            for (int i = 0; i < 2; i++) {
                float c = Mth.cos(ph + i * Mth.PI), sn = Mth.sin(ph + i * Mth.PI);
                leg[i].xRot += c * (0.55f + 0.5f * run) * mv;
                shin[i].xRot += Math.max(0, -sn) * (0.35f + 0.9f * run) * mv;
                foot[i].xRot -= 0.1f * mv * c;
            }
            body.xRot += (0.06f + 0.38f * run) * mv;
            abdomen.xRot += 0.1f * run;
            neck.xRot -= 0.3f * run;
            body.y += -Math.abs(Mth.sin(ph)) * (0.6f + 1.4f * run) * mv;
            chest.yRot = Mth.cos(ph) * (0.12f + 0.2f * run) * mv;
        }
        // crawling: flat on his front, hauling himself along on his arm and legs; climbing: hanging by his tentacles, legs scrabbling
        float crawl = s.gait == 3 ? 1 : 0, climb = s.gait == 4 ? 1 : 0;
        float cph = s.gait >= 3 ? s.ageInTicks * 0.22f : 0;
        if (crawl > 0) {
            body.xRot = 1.25f;
            body.y += 8;
            abdomen.xRot = 0.15f;
            neck.xRot = -0.55f;
            head.xRot = -0.3f;
            for (int i = 0; i < 2; i++) {
                leg[i].xRot = 0.25f + 0.35f * Mth.sin(cph + i * Mth.PI);
                shin[i].xRot = 0.5f + 0.3f * Mth.cos(cph + i * Mth.PI);
            }
        }
        if (climb > 0) {
            body.xRot = -0.05f;
            neck.xRot = 0.1f;
            head.xRot = -0.45f;
            for (int i = 0; i < 2; i++) {
                leg[i].xRot = -0.3f + 0.45f * Mth.sin(cph + i * Mth.PI);
                shin[i].xRot = 0.6f + 0.4f * Mth.cos(cph + i * Mth.PI);
            }
        }
        // the arm that is left: hanging, a little bent, the hand curled; the stub just twitches
        armR.xRot = 0.1f + 0.04f * Mth.sin(t * 0.04f);
        armR.zRot = 0.06f;
        foreR.xRot = -0.18f;
        handR.xRot = -0.25f;
        stub.xRot = 0.03f * Mth.sin(t * 0.07f + 1f);
        if (crawl > 0) {
            armR.xRot = -1.5f + 0.5f * Mth.sin(cph);
            foreR.xRot = -0.3f;
            stub.xRot = -1.3f + 0.5f * Mth.sin(cph + Mth.PI);
        }
        if (climb > 0) {
            armR.xRot = -2.5f + 0.2f * Mth.sin(cph);
            foreR.xRot = -0.3f;
            stub.xRot = -2.5f;
        }
        if (mv > 0) {
            armR.xRot += -Mth.cos(ph) * (0.5f + 0.5f * run) * mv - 0.5f * run;
            foreR.xRot -= (0.2f + 1.1f * run) * mv;
            stub.xRot += Mth.cos(ph) * 0.5f * mv;
        }
        // the tentacles
        float r = s.reach;
        for (int i = 0; i < 2; i++) {
            for (int k = 0; k < SEGS; k++) {
                ModelPart p = tent[i][k];
                float kf = k / (float) (SEGS - 1);
                float restX, restZ;
                if (i == 0) {                                                   // stretched out to the side, a little drooped, tip lifting and drifting
                    restZ = k == 0 ? 1.38f : -0.02f - 0.012f * k;
                    restX = k == 0 ? 0.05f : 0f;
                } else {                                                        // hanging, then lying along the floor behind and trailing
                    restZ = k == 0 ? -0.2f : 0.015f;
                    restX = k == 0 ? 0.18f : k == 3 ? 1.3f : (k < 3 ? 0.03f : -0.02f);
                }
                float amp = 0.02f + 0.014f * k + 0.05f * s.flinch;
                float wx = Mth.sin(t * 0.06f + k * 0.55f + i * 2.1f + s.seed) * amp;
                float wz = Mth.sin(t * 0.045f + k * 0.42f + i * 1.3f + s.seed) * amp;
                if (run > 0) {                                                  // streaming out behind him as he runs
                    if (i == 0 && k == 0) restZ = Mth.lerp(run, restZ, 0.5f);
                    restX += run * (k == 0 ? 0.75f : 0.1f);
                }
                float xr = restX + wx, zr = restZ + wz;
                if (s.twitch > 0 && i == 0) xr += Mth.sin(s.twitch * 12f - k * 0.8f) * 0.35f * s.twitch * (0.3f + kf);
                if (climb > 0) {                                                // planted on the roof's edge above him, hauling: each pulls in turn
                    float pull = 0.5f + 0.5f * Mth.sin(cph + i * Mth.PI);
                    float side = i == 0 ? 1 : -1;
                    if (k == 0) { xr = -0.3f; zr = side * (2.55f + 0.1f * pull); }
                    else { xr = 0.02f; zr = -side * (0.05f + 0.04f * pull) + wz; }
                }
                // reaching: out to the side first, clear of his body, then curling round in front of him, kept above the floor
                if (r > 0 && climb == 0) {
                    float side = i == 0 ? 1 : -1;                               // (the right tentacle's outward is +zRot; the left's, -zRot)
                    if (k == 0) {
                        xr = Mth.lerp(r, xr, -0.05f);
                        zr = Mth.lerp(r, zr, side * 1.42f);
                    } else {
                        xr = Mth.lerp(r, xr, (i == s.grabSide ? CURL * 1.9f : CURL) + 0.02f * s.relYaw * side + wx * 0.5f);
                        zr = Mth.lerp(r, zr, -side * 0.035f + wz);
                    }
                }
                p.xRot = xr;
                p.zRot = zr;
                if (k == 0 && s.retract > 0) {                                  // drawn into his back
                    float sc = Mth.lerp(s.retract, 1f, 0.05f);
                    p.xScale = p.yScale = p.zScale = sc;
                    p.visible = s.retract < 0.97f;
                }
            }
        }
        if (s.lash) lashChain(s);
    }

    /** Link length: the distance between one segment's pivot and the next (the model's SEG_LEN, scaled by the taper). */
    private static final float LINK = SEG_LEN * TAPER;

    /** A point given as an offset from his feet in world axes (blocks), as a point in the model's own space (pixels, y down, forward is -z). */
    private static Vector3f toModel(float bodyYawDeg, double x, double y, double z) {
        double b = Math.toRadians(bodyYawDeg);
        double left = x * Math.cos(b) + z * Math.sin(b), fwd = -x * Math.sin(b) + z * Math.cos(b);
        return new Vector3f((float) (left * 16), (float) (24 - y * 16), (float) (-fwd * 16));
    }

    /**
     * A tentacle in flight or holding: a chain laid along a real path, from its root on his back up and over his shoulder and out to the tip,
     * link by link; links beyond the tip are hidden and the last is shortened, so the tentacle is exactly as long as the distance it has
     * travelled and it ends exactly at the target. The same path is what the server checks against blocks.
     */
    private void lashChain(OosnaRenderState s) {
        int i = s.lashSide;
        Matrix4f m = new Matrix4f();
        for (ModelPart p : new ModelPart[]{body, abdomen, chest}) m.translate(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot);
        ModelPart root = tent[i][0];
        Vector3f a0 = m.transformPosition(new Vector3f(root.x, root.y, root.z));
        Quaternionf qp = m.getNormalizedRotation(new Quaternionf());
        Vector3f sh = toModel(s.bodyRot, s.shX, s.shY, s.shZ), tip = toModel(s.bodyRot, s.tipX, s.tipY, s.tipZ);
        float l1 = a0.distance(sh), l2 = sh.distance(tip);
        float max = (SEGS - 1) * LINK + 8f;
        if (l1 + l2 > max) l2 = Math.max(0.01f, max - l1);
        float total = l1 + l2;
        for (int k = 0; k < SEGS; k++) {
            ModelPart p = tent[i][k];
            float a = k * LINK, b = Math.min(total, (k + 1) * LINK);
            if (a >= total - 0.5f) {
                p.visible = false;
                continue;
            }
            Vector3f pa = along(a0, sh, tip, l1, l2, a), pb = along(a0, sh, tip, l1, l2, b);
            Vector3f d = pb.sub(pa, new Vector3f()).normalize();
            Vector3f dl = qp.conjugate(new Quaternionf()).transform(d);
            p.xRot = (float) Math.asin(Math.clamp(dl.z, -1f, 1f));
            p.zRot = (float) Math.atan2(-dl.x, dl.y);
            p.yRot = 0;
            p.xScale = p.zScale = 1f;
            p.yScale = Math.max(0.15f, (b - a) / LINK);
            p.visible = true;
            qp = new Quaternionf(qp).mul(new Quaternionf().rotationZYX(p.zRot, 0, p.xRot));
        }
    }

    private static Vector3f along(Vector3f a, Vector3f sh, Vector3f tip, float l1, float l2, float d) {
        if (d <= l1) return a.lerp(sh, l1 < 1e-4f ? 1 : d / l1, new Vector3f());
        return sh.lerp(tip, Math.min(1f, (d - l1) / Math.max(l2, 1e-4f)), new Vector3f());
    }
}
