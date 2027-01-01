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

/**
 * The Wallflower: a gaunt, stooped, faceless figure about 2.7 blocks tall, all ribs and joints, with a long neck, arms that hang past
 * its knees in three segments (upper arm, forearm, hand with three clawed fingers) and legs with locked knees and long flat feet.
 * Built from the author's three reference pictures (8 Dec). These are only its joints: its body is meshes/wallflower.bin ({@code tools/make_wallflower.py}), and
 * {@link #now} says where each of its bones is.
 */
public class WallflowerModel extends EntityModel<WallflowerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "wallflower"), "main");

    private final ModelPart body, chest, neck, head;
    private final ModelPart[] arm = new ModelPart[2], fore = new ModelPart[2], hand = new ModelPart[2];
    private final ModelPart[][] finger = new ModelPart[2][3];
    private final ModelPart backRibs;
    private final ModelPart[] flap = new ModelPart[2];
    private final ModelPart[] leg = new ModelPart[2], shin = new ModelPart[2], foot = new ModelPart[2];

    public WallflowerModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        chest = body.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        backRibs = chest.getChild("back_ribs");
        flap[0] = chest.getChild("flap_r");
        flap[1] = chest.getChild("flap_l");
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            arm[i] = chest.getChild("arm_" + s);
            fore[i] = arm[i].getChild("fore");
            hand[i] = fore[i].getChild("hand");
            for (int k = 0; k < 3; k++) finger[i][k] = hand[i].getChild("finger" + k);
            leg[i] = root.getChild("leg_" + s);
            shin[i] = leg[i].getChild("shin");
            foot[i] = shin[i].getChild("foot");
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // ground is y 24; hips at y 6 (18 px up); the whole figure is about 43 px (2.7 blocks)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, 6, 0));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create(), PartPose.offset(0, -6, 0));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create(), PartPose.offset(0, -8, 0));
        neck.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, -3, 0));
        // the inside of the unfolded block: a spine and rows of ribs on the panel, more ribs on the two flaps (hinged where the renderer hinges them)
        chest.addOrReplaceChild("back_ribs", CubeListBuilder.create(), PartPose.offset(0, 0, 4.8f));
        for (int i = 0; i < 2; i++) {
            float dir = i == 0 ? 1 : -1;
            chest.addOrReplaceChild("flap_" + (i == 0 ? "r" : "l"), CubeListBuilder.create(), PartPose.offset(dir * 7.2f, 0, 4.8f));
        }
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            float sx = i == 0 ? -1 : 1;
            PartDefinition a = chest.addOrReplaceChild("arm_" + s, CubeListBuilder.create(), PartPose.offset(sx * 4.5f, -6.5f, 0));
            PartDefinition f = a.addOrReplaceChild("fore", CubeListBuilder.create(), PartPose.offset(0, 9, 0));
            PartDefinition h = f.addOrReplaceChild("hand", CubeListBuilder.create(), PartPose.offset(0, 10, 0));
            for (int k = 0; k < 3; k++) h.addOrReplaceChild("finger" + k, CubeListBuilder.create(), PartPose.offset(-1 + k, 3, 0));
            PartDefinition l = root.addOrReplaceChild("leg_" + s, CubeListBuilder.create(), PartPose.offset(sx * 2, 6, 0));
            PartDefinition sh = l.addOrReplaceChild("shin", CubeListBuilder.create(), PartPose.offset(0, 8, 0));
            sh.addOrReplaceChild("foot", CubeListBuilder.create(), PartPose.offset(0, 8, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static final net.lal.backrooms.momo.client.BoxMesh MESH = net.lal.backrooms.momo.client.BoxMesh.load("wallflower");
    private static final org.joml.Matrix4f UP = new org.joml.Matrix4f().scaling(1, -1, 1);

    /** Where a joint is now, in the model's own sixteenths (y down). */
    private org.joml.Matrix4f at(org.joml.Matrix4f in, ModelPart p) {
        return new org.joml.Matrix4f(in).translate(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot).scale(p.xScale, p.yScale, p.zScale);
    }

    org.joml.Matrix4f chest() { return at(at(at(new org.joml.Matrix4f(), root()), body), chest); }

    /** Every bone of its body, as it's posed (y up from the ground, as the mesh was made). */
    public org.joml.Matrix4f[] now() {
        org.joml.Matrix4f[] w = new org.joml.Matrix4f[MESH.names.length];
        java.util.Map<String, org.joml.Matrix4f> m = new java.util.HashMap<>();
        org.joml.Matrix4f r = at(new org.joml.Matrix4f(), root()), b = at(r, body), c = at(b, chest), n = at(c, neck);
        m.put("body", b); m.put("chest", c); m.put("neck", n); m.put("head", at(n, head)); m.put("back_ribs", at(c, backRibs));
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "_r" : "_l";
            m.put("flap" + s, at(c, flap[i]));
            org.joml.Matrix4f a = at(c, arm[i]), f = at(a, fore[i]), h = at(f, hand[i]), l = at(r, leg[i]), k = at(l, shin[i]);
            m.put("arm" + s, a); m.put("fore" + s, f); m.put("hand" + s, h); m.put("leg" + s, l); m.put("shin" + s, k); m.put("foot" + s, at(k, foot[i]));
            for (int q = 0; q < 3; q++) m.put("finger" + q + s, at(h, finger[i][q]));
        }
        for (int i = 0; i < w.length; i++) {
            String s = MESH.names[i];
            boolean leg = s.startsWith("leg") || s.startsWith("shin") || s.startsWith("foot"), back = s.startsWith("back") || s.startsWith("flap");
            w[i] = new org.joml.Matrix4f().translate(0, 24, 0).mul(UP).mul(m.get(s)).mul(UP);
            if (!leg && !body.visible || back && !backRibs.visible) w[i].scale(1e-4f);
        }
        return w;
    }

    /** How far the flaps are open (degrees): shut while it's folded, and never still. */
    public static float open(WallflowerRenderState s) { return 50 * ease(s.unfold * 1.6f - .6f) + flapSway(s); }

    /** Smooth easing 0..1 (no snapping anywhere in the gait). */
    static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    /** How far it leans over (radians): stooped, more so when it moves, with a slow breathing drift of its own. The renderer leans the unfolded block the same amount. */
    public static float stoop(WallflowerRenderState s, float k) {
        return 0.32f + 0.12f * k + 0.015f * Mth.sin(s.ageInTicks * 0.045f + s.seed * 6.2832f);
    }

    /** The flaps' swing (degrees), slow and different for each creature. */
    public static float flapSway(WallflowerRenderState s) {
        return Mth.sin(s.ageInTicks * 0.13f + s.seed * 6.2832f) * 4f;
    }

    private float[] last = new float[6];

    /** The last pose set, for the motion test: leg, shin, arm, head roll, body roll, body height. */
    public float[] pose() {
        return last.clone();
    }

    /**
     * Continuous motion [ANSWER 16 Dec: smooth easing and weight, its own animation set]: the stride is a sine of the walked distance, the weight shifts
     * hip to hip with a counter-twist of the chest, the knee lifts on the swing and the foot rolls, the arms and head drift on slow sums of sines,
     * and every creature has its own cadence, lean and drift (seeded from its id).
     */
    @Override
    public void setupAnim(WallflowerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float k = ease(Math.min(1f, s.walkAnimationSpeed * 2f));
        float cadence = 0.45f * (0.88f + 0.28f * s.seed);
        float ph = s.walkAnimationPos * cadence;
        float stride = Mth.sin(ph * 2f);
        float age = s.ageInTicks;
        float sd = s.seed * 6.2832f;
        if (s.form == 1) {                                                   // crouched: only the legs show, short quick steps
            body.visible = false;
            backRibs.visible = flap[0].visible = flap[1].visible = false;
            for (int i = 0; i < 2; i++) {
                float sg = i == 0 ? 1f : -1f;
                leg[i].yScale = shin[i].yScale = 1f;
                leg[i].y = 13.5f;                                            // hips lowered so the legs are short and the block sits on them
                leg[i].xScale = leg[i].zScale = 0.9f;
                leg[i].yScale = 0.62f;
                leg[i].xRot = sg * stride * 0.55f * k;
            }
            last = new float[] {leg[0].xRot, 0, 0, 0, 0, 0};
            return;
        }
        body.visible = true;
        boolean open = s.form == 2;
        backRibs.visible = flap[0].visible = flap[1].visible = open;
        flap[0].yRot = -open(s) * Mth.DEG_TO_RAD;
        flap[1].yRot = open(s) * Mth.DEG_TO_RAD;
        body.xRot = stoop(s, k);
        body.zRot = stride * 0.05f * k;                                      // the weight rolls from hip to hip
        body.y += -Math.abs(Mth.sin(ph * 2f)) * 0.5f * k;                    // and rises a little over each planted foot
        chest.xRot = 0.28f;
        chest.yRot = -stride * 0.10f * k + 0.03f * Mth.sin(age * 0.05f + sd); // the chest twists against the hips
        neck.xRot = 0.35f + 0.04f * Mth.sin(age * 0.06f + sd);               // the head hangs forward on a long neck
        head.xRot = -0.25f + s.xRot * Mth.DEG_TO_RAD * 0.3f + 0.03f * Mth.sin(age * 0.09f + sd * 2f);
        head.zRot = (Mth.sin(age * 0.07f + sd) + 0.5f * Mth.sin(age * 0.113f + 1.7f * sd)) * (0.05f + 0.08f * k);
        head.yRot = 0.10f * Mth.sin(age * 0.045f + sd * 3f);
        for (int i = 0; i < 2; i++) {
            float sgn = i == 0 ? 1f : -1f;
            float legPh = Mth.sin(ph * 2f + (i == 0 ? 0f : Mth.PI));        // each leg half a stride behind the other
            float lift = Math.max(0f, Mth.cos(ph * 2f + (i == 0 ? 0f : Mth.PI)));
            leg[i].xRot = legPh * 0.7f * k - 0.12f;                           // long strides, nearly straight legs
            shin[i].xRot = 0.12f + lift * 0.55f * k;                          // the knee gives as the foot is lifted
            foot[i].xRot = -legPh * 0.3f * k - lift * 0.15f * k;              // the foot rolls over
            arm[i].zRot = sgn * (0.12f + 0.05f * Mth.sin(age * 0.05f + sd + i));
            float drift = Mth.sin(age * 0.063f + sd + i * 1.9f) * 0.05f + Mth.sin(age * 0.11f + sd * 2f + i) * 0.03f;
            arm[i].xRot = Mth.lerp(k, 0.05f, -0.9f) + legPh * -0.18f * k * sgn + drift;   // reaching ahead as it moves, the arms swinging against the legs
            fore[i].xRot = Mth.lerp(k, -0.25f, -0.55f) + drift * 0.8f;
            hand[i].xRot = Mth.lerp(k, -0.3f, -0.4f) + drift * 0.5f;
        }
        for (int i = 0; i < 2; i++) for (int q = 0; q < 3; q++)                  // its fingers never stop trying the air
            finger[i][q].xRot = -.12f - .3f * k + .22f * Mth.sin(age * .083f + sd + q * 1.3f + i * 2.1f) * Mth.sin(age * .031f + q);
        // getting up: folded to half its height, face down, arms round its knees; the legs first, then the back, the head last
        float d = 1 - ease(s.unfold * 1.35f), e = 1 - ease(s.unfold * 1.5f - .3f), g = 1 - ease(s.unfold * 1.8f - .8f);
        if (g > 0) {
            float drop = 16 - 16 * Mth.cos(1.1f * d);
            body.y += drop;
            body.xRot += .75f * e;
            chest.xRot += .55f * e;
            neck.xRot += .7f * g;
            head.xRot += .6f * g;
            head.zRot += .5f * g * (s.seed < .5f ? 1 : -1);
            for (int i = 0; i < 2; i++) {
                float o = i == 0 ? 1 : -1;
                leg[i].y += drop;
                leg[i].xRot -= 1.1f * d;
                shin[i].xRot += 2.2f * d;
                foot[i].xRot -= 1.1f * d;
                arm[i].xRot -= 1.0f * e;
                fore[i].xRot -= .9f * e;
                fore[i].zRot += o * .7f * e;
            }
        }
        last = new float[] {leg[0].xRot, shin[0].xRot, arm[0].xRot, head.zRot, body.zRot, body.y};
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }
}
