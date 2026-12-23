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
 * The Bacteria, 48 model pixels (3 blocks) tall. A lumpy, wet black head-mass with hollow growths (and no
 * face) sits on a narrow knot, ringed with thin hoops. Four very long, wire-thin, braided limbs leave the knot
 * sideways, then drop in five segments (each a pair of twisted strands) to three- and four-clawed hands. A
 * shorter fifth limb hangs from underneath and is never still, and strands trail from the head.
 *
 * <p>Texture (128x128): the head skin at (0,0), braided limbs at (64,0), the dark insides of the hollow
 * growths at (0,64), claws and joints at (64,64); see tools/make_bacteria_texture.py.
 *
 * <p>Animation is driven by {@link BacteriaRenderState}: its walk speed and mood decide the gait; listening freezes
 * it with the head cocked; noticing snaps the head round; a howl opens the mouth-growth; crawling folds the legs
 * out like a spider's; the hanging limb and the tendrils always move.
 */
public class BacteriaModel extends EntityModel<BacteriaRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria"), "main");

    /** The knot is here; the feet are at 24 (the claws of a resting leg land on that line). */
    private static final float TOP = -4;
    private static final int LEGS = 4, SEGS = 8, FINGERS = 4;
    /** Segment lengths of a leg: thigh, three shins, ankle. */
    private static final float[] LEN = {6.5f, 5.5f, 5.5f, 5f, 5f, 4.5f, 3.5f, 2f};
    /** Where the four limbs leave the shoulder bar: two long outer ones at its ends, two thinner inner ones near the middle. */
    private static final float[] HX = {-11.5f, 11.5f, -1.8f, 1.8f}, HZ = {0, 0, -1f, 1f};
    private static final float[] SX = {-1, 1, -1, 1}, SZ = {0, 0, -1, 1};

    private final ModelPart head, headTilt, lid, knot, bar;
    private final ModelPart[] hoops = new ModelPart[2], tendrils = new ModelPart[18];
    private final ModelPart[] shoulder = new ModelPart[LEGS];
    private final ModelPart[][] seg = new ModelPart[LEGS][SEGS], finger = new ModelPart[LEGS][FINGERS * 2];
    private final ModelPart[] hang = new ModelPart[3], hangFinger = new ModelPart[6];
    private final ModelPart[] growths = new ModelPart[4];

    public BacteriaModel(ModelPart root) {
        super(root);
        knot = root.getChild("knot");
        bar = root.getChild("bar");
        head = knot.getChild("head");
        headTilt = head.getChild("mass");
        lid = head.getChild("mouth").getChild("lid");
        growths[0] = head.getChild("mouth");
        for (int g = 1; g < 4; g++) growths[g] = head.getChild("growth" + g);
        for (int h = 0; h < 2; h++) hoops[h] = knot.getChild("hoop" + h);
        for (int i = 0; i < tendrils.length / 3; i++) {
            ModelPart a = head.getChild("tendril" + i);
            ModelPart b = a.getChild("t1"), c = b.getChild("t2");
            tendrils[i * 3] = a;
            tendrils[i * 3 + 1] = b;
            tendrils[i * 3 + 2] = c;
        }
        for (int i = 0; i < LEGS; i++) {
            shoulder[i] = root.getChild("leg" + i);
            ModelPart p = shoulder[i];
            for (int k = 0; k < SEGS; k++) {
                p = p.getChild("s" + k);
                seg[i][k] = p;
            }
            for (int f = 0; f < FINGERS; f++) {
                finger[i][f * 2] = p.getChild("f" + f);
                finger[i][f * 2 + 1] = finger[i][f * 2].getChild("tip");
            }
        }
        hang[0] = root.getChild("hang");
        hang[1] = hang[0].getChild("h1");
        hang[2] = hang[1].getChild("h2");
        for (int f = 0; f < 3; f++) {
            hangFinger[f * 2] = hang[2].getChild("f" + f);
            hangFinger[f * 2 + 1] = hangFinger[f * 2].getChild("tip");
        }
    }

    // ------------------------------------------------------------------ building

    /** A box with its texture corner at the given region of the 128 sheet. */
    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    private static final int HEAD_U = 0, HEAD_V = 0, LIMB_U = 64, LIMB_V = 0, HOLLOW_U = 0, HOLLOW_V = 64, CLAW_U = 64, CLAW_V = 64;

    private static CubeListBuilder head(float x, float y, float z, float w, float h, float d) {
        return box(HEAD_U, HEAD_V, x, y, z, w, h, d);
    }

    /** A limb segment hanging down from its pivot: the main strand and a thinner one twisted alongside. */
    private static PartDefinition limb(PartDefinition parent, String name, float len, float thick, PartPose pose) {
        float t = thick;
        CubeListBuilder b = box(LIMB_U, LIMB_V, -t / 2, 0, -t / 2, t, len, t);
        PartDefinition p = parent.addOrReplaceChild(name, b, pose);
        p.addOrReplaceChild("braid", box(LIMB_U + 20, LIMB_V, -t * 0.3f, len * 0.05f, -t * 0.3f, t * 0.6f, len * 0.9f, t * 0.6f),
                PartPose.offsetAndRotation(t * 0.85f, 0, t * 0.3f, 0.07f, 0.2f, -0.06f));
        return p;
    }

    /** A hollow growth: four thin walls round an open top, and a dark bottom. */
    private static PartDefinition tube(PartDefinition head, String name, float x, float y, float z, float w, float h, float rx, float rz) {
        PartDefinition t = head.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offsetAndRotation(x, y, z, rx, 0, rz));
        float wall = 0.8f;
        t.addOrReplaceChild("n", box(HOLLOW_U, HOLLOW_V, -w / 2, -h, -w / 2, w, h, wall), PartPose.ZERO);
        t.addOrReplaceChild("s", box(HOLLOW_U, HOLLOW_V, -w / 2, -h, w / 2 - wall, w, h, wall), PartPose.ZERO);
        t.addOrReplaceChild("e", box(HOLLOW_U, HOLLOW_V + 20, w / 2 - wall, -h, -w / 2 + wall, wall, h, w - 2 * wall), PartPose.ZERO);
        t.addOrReplaceChild("w", box(HOLLOW_U, HOLLOW_V + 20, -w / 2, -h, -w / 2 + wall, wall, h, w - 2 * wall), PartPose.ZERO);
        t.addOrReplaceChild("floor", box(HOLLOW_U + 30, HOLLOW_V, -w / 2 + wall, -h * 0.5f, -w / 2 + wall, w - 2 * wall, 0.6f, w - 2 * wall), PartPose.ZERO);
        return t;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // the knot: a short neck; the head-mass sits right on the shoulder bar (as in the photos)
        PartDefinition knot = root.addOrReplaceChild("knot", box(LIMB_U, LIMB_V + 30, -1.8f, -2.5f, -1.8f, 3.6f, 2.5f, 3.6f), PartPose.offset(0, TOP, 0));
        for (int h = 0; h < 2; h++) {
            float s = 4.6f + h * 1.2f, y = -0.8f - h * 1.2f;
            PartDefinition ring = knot.addOrReplaceChild("hoop" + h, CubeListBuilder.create(), PartPose.offsetAndRotation(0, y, 0, 0.05f * h, h * 0.4f, 0.04f));
            ring.addOrReplaceChild("a", box(LIMB_U, LIMB_V + 40, -s, 0, -s, 2 * s, 0.6f, 0.6f), PartPose.ZERO);
            ring.addOrReplaceChild("b", box(LIMB_U, LIMB_V + 40, -s, 0, s - 0.6f, 2 * s, 0.6f, 0.6f), PartPose.ZERO);
            ring.addOrReplaceChild("c", box(LIMB_U, LIMB_V + 40, -s, 0, -s + 0.6f, 0.6f, 0.6f, 2 * s - 1.2f), PartPose.ZERO);
            ring.addOrReplaceChild("d", box(LIMB_U, LIMB_V + 40, s - 0.6f, 0, -s + 0.6f, 0.6f, 0.6f, 2 * s - 1.2f), PartPose.ZERO);
        }

        // the shoulder: a flat bundle of wires sweeping out to the leg tops, ends lifted a little, a small wire loop each side of the head
        PartDefinition bar = root.addOrReplaceChild("bar", box(LIMB_U, LIMB_V + 10, -4f, -0.8f, -1.6f, 8, 1.6f, 3.2f), PartPose.offset(0, TOP + 0.5f, 0));
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition w1 = bar.addOrReplaceChild("wire" + side, box(LIMB_U, LIMB_V + 10, side < 0 ? -7.5f : 0, -0.6f, -0.8f, 7.5f, 1.2f, 1.6f), PartPose.offsetAndRotation(side * 4f, 0, 0.6f, 0, 0, side * -0.05f));
            w1.addOrReplaceChild("w2", box(LIMB_U, LIMB_V + 10, side < 0 ? -2.6f : 0, -0.5f, -0.7f, 2.6f, 1f, 1.4f), PartPose.offsetAndRotation(side * 7.4f, -0.1f, -0.2f, 0, 0, side * -0.18f));
            PartDefinition lp = bar.addOrReplaceChild("loop" + side, CubeListBuilder.create(), PartPose.offsetAndRotation(side * 6.5f, -0.5f, 0, 0.5f, 0, side * 0.3f));
            lp.addOrReplaceChild("a", box(LIMB_U, LIMB_V + 40, -0.35f, -3.2f, -0.35f, 0.7f, 3.2f, 0.7f), PartPose.offset(-1.3f, 0, 0));
            lp.addOrReplaceChild("b", box(LIMB_U, LIMB_V + 40, -0.35f, -3.2f, -0.35f, 0.7f, 3.2f, 0.7f), PartPose.offset(1.3f, 0, 0));
            lp.addOrReplaceChild("c", box(LIMB_U, LIMB_V + 40, -1.65f, -3.8f, -0.35f, 3.3f, 0.7f, 0.7f), PartPose.ZERO);
        }

        // the head-mass: wide, low and lumpy, upturned petals at the corners, hollow growths, a few trailing strands
        PartDefinition head = knot.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, -1.5f, 0));
        PartDefinition mass = head.addOrReplaceChild("mass", head(-6.5f, -4.5f, -3.6f, 13, 4.5f, 7.2f), PartPose.ZERO);
        mass.addOrReplaceChild("l1", head(-7f, -6.5f, -2.4f, 5, 4, 5), PartPose.rotation(0.2f, 0.4f, 0.4f));
        mass.addOrReplaceChild("l2", head(2.5f, -7.5f, -3.4f, 5, 4, 5.5f), PartPose.rotation(-0.15f, -0.3f, -0.35f));
        mass.addOrReplaceChild("l3", head(-3.5f, -7f, 0.2f, 4.5f, 3.5f, 4.5f), PartPose.rotation(0.3f, 0.2f, 0.1f));
        mass.addOrReplaceChild("l4", head(3f, -5.5f, 0.6f, 4, 3.5f, 4), PartPose.rotation(0.1f, 0.5f, -0.4f));
        mass.addOrReplaceChild("l5", head(-2f, -5.5f, -5.2f, 4, 3, 3), PartPose.rotation(0.4f, 0.2f, 0.2f));
        mass.addOrReplaceChild("l6", head(-1f, -9f, -2f, 3, 3, 3.5f), PartPose.rotation(-0.3f, 0.1f, 0.5f));
        // upturned, curled plates at the corners, like leaves
        mass.addOrReplaceChild("petalL", head(-7.5f, -10.5f, -1.5f, 1f, 7f, 5f), PartPose.rotation(0.1f, 0, 0.55f));
        mass.addOrReplaceChild("petalR", head(6.5f, -10.5f, -2.5f, 1f, 7.5f, 5.5f), PartPose.rotation(-0.1f, 0, -0.5f));
        mass.addOrReplaceChild("petalB", head(-3.5f, -9.5f, 2.6f, 6f, 5.5f, 1f), PartPose.rotation(-0.35f, 0, 0.1f));
        // the one that opens when it howls, and three that don't
        PartDefinition mouth = tube(head, "mouth", 2.2f, -5.5f, -1.8f, 4.2f, 4.2f, -0.35f, 0.1f);
        mouth.addOrReplaceChild("lid", box(HOLLOW_U + 30, HOLLOW_V + 20, -2.2f, -0.6f, -2.2f, 4.4f, 0.6f, 4.4f), PartPose.offset(0, -4.2f, 0));
        tube(head, "growth1", -3.5f, -6.5f, 0.5f, 3.4f, 4f, 0.3f, -0.4f);
        tube(head, "growth2", 4.8f, -4.2f, 2f, 2.8f, 3.2f, 0.2f, 0.5f);
        tube(head, "growth3", -0.5f, -8.5f, 1.5f, 3f, 3.6f, 0.5f, 0.05f);
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6;
            PartDefinition t0 = limb(head, "tendril" + i, 3.5f, 0.6f, PartPose.offsetAndRotation(Mth.cos(a) * 4.5f, -0.5f, Mth.sin(a) * 3, 0.2f * Mth.sin(a), 0, -0.2f * Mth.cos(a)));
            PartDefinition t1 = limb(t0, "t1", 3.5f, 0.5f, PartPose.offset(0, 3.5f, 0));
            limb(t1, "t2", 3f, 0.4f, PartPose.offset(0, 3.5f, 0));
        }

        // four long limbs of wire: a chain of eight short segments (kinked as in the photos), every pivot exactly at the end of
        // the one above with a joint knob there, ending in a hand of splayed claws. Outer legs leave the ends of the shoulder;
        // the inner two leave the middle side by side and part company lower down.
        for (int i = 0; i < LEGS; i++) {
            boolean outer = i < 2;
            float scale = outer ? 0.9f : 0.8f;
            PartDefinition p = root.addOrReplaceChild("leg" + i, box(CLAW_U, CLAW_V, -0.9f, -0.9f, -0.9f, 1.8f, 1.8f, 1.8f), PartPose.offset(HX[i], TOP + 0.5f, HZ[i]));
            PartDefinition at = p;
            for (int k = 0; k < SEGS; k++) {
                float thick = (k < 2 ? 1.5f : k < 6 ? 1.3f : 1.1f) * scale;
                at = limb(at, "s" + k, LEN[k], thick, k == 0 ? PartPose.ZERO : PartPose.offset(0, LEN[k - 1], 0));
                if (k > 0) at.addOrReplaceChild("knob", box(CLAW_U, CLAW_V, -thick * 0.65f, -thick * 0.65f, -thick * 0.65f, thick * 1.3f, thick * 1.3f, thick * 1.3f), PartPose.ZERO);
                if (k == SEGS - 1) {
                    int claws = outer ? 3 : 4;
                    for (int f = 0; f < FINGERS; f++) {
                        if (f >= claws) { at.addOrReplaceChild("f" + f, CubeListBuilder.create(), PartPose.ZERO).addOrReplaceChild("tip", CubeListBuilder.create(), PartPose.ZERO); continue; }
                        float spread = (f - (claws - 1) / 2f) * 0.7f;
                        PartDefinition fa = at.addOrReplaceChild("f" + f, box(CLAW_U, CLAW_V, -0.4f, 0, -0.4f, 0.8f, 4.5f, 0.8f), PartPose.offsetAndRotation(0, LEN[SEGS - 1], 0, 0.4f, spread, spread * 0.8f));
                        fa.addOrReplaceChild("tip", box(CLAW_U + 20, CLAW_V, -0.3f, 0, -0.3f, 0.6f, 4f, 0.6f), PartPose.offsetAndRotation(0, 4.5f, 0, 0.6f, 0, 0));
                    }
                }
            }
        }

        // the shorter, tangled limb that hangs from the middle and is never still
        PartDefinition h0 = limb(root, "hang", 9f, 1.5f, PartPose.offset(0.5f, TOP + 1, 0.5f));
        PartDefinition h1 = limb(h0, "h1", 8f, 1.3f, PartPose.offset(0, 9f, 0));
        PartDefinition h2 = limb(h1, "h2", 6f, 1.1f, PartPose.offset(0, 8f, 0));
        for (int f = 0; f < 3; f++) {
            float spread = (f - 1) * 0.6f;
            PartDefinition fa = h2.addOrReplaceChild("f" + f, box(CLAW_U, CLAW_V, -0.35f, 0, -0.35f, 0.7f, 3.5f, 0.7f), PartPose.offsetAndRotation(0, 6f, 0, 0.2f, spread, spread * 0.5f));
            fa.addOrReplaceChild("tip", box(CLAW_U + 20, CLAW_V, -0.3f, 0, -0.3f, 0.6f, 3f, 0.6f), PartPose.offsetAndRotation(0, 3.3f, 0, 0.5f, 0, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void setupAnim(BacteriaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks;
        float walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed * 1.4f);
        boolean hunting = s.hunting;
        float rate = hunting ? 0.62f : 0.36f + speed * 0.1f;
        float freeze = Math.max(s.listen, Math.max(s.notice, s.pause));          // 0..1: it stops dead
        float move = speed * (1 - freeze);
        float crawl = s.crawl;

        // ---- the legs: shoulder out, then a zig-zag of five segments; stride waves down each one
        for (int i = 0; i < LEGS; i++) {
            float sx = SX[i], sz = SZ[i];
            float phase = (i == 0 || i == 3) ? 0 : Mth.PI;       // diagonal pairs (outer left with inner right)
            float c = Mth.sin(walk * rate + phase), c2 = Mth.cos(walk * rate + phase);
            float lift = Math.max(0, c2) * move;
            float stride = c * move * (hunting ? 0.55f : 0.38f);
            // resting zig-zag: out, in, out, in, a little out
            boolean outer = i < 2;
            float[] z = outer ? new float[]{-0.12f, 0.3f, -0.3f, 0.32f, -0.28f, 0.26f, -0.2f, 0.1f} : new float[]{0f, 0.35f, 0.05f, -0.3f, 0.2f, -0.35f, 0.2f, -0.15f};
            // crawling: the legs fold out and up like a spider's (knees high, shins drop)
            float[] zc = outer ? new float[]{-1.1f, 0.9f, -0.4f, 0.3f, -0.2f, 0.1f, 0f, 0f} : new float[]{-0.9f, 1.0f, -0.5f, 0.3f, -0.2f, 0.1f, 0f, 0f};
            for (int k = 0; k < SEGS; k++) {
                float zr = Mth.lerp(crawl, z[k], zc[k]);
                seg[i][k].zRot = -sx * zr;
                float sway = (k == 0 ? stride : stride * (k % 2 == 0 ? 0.55f : -0.6f)) - lift * (k == 1 ? 0.8f : k == 2 ? -0.3f : 0.2f) * 0.8f;
                seg[i][k].xRot = sz * (-0.12f) + (k % 2 == 0 ? 0.1f : -0.1f) + sway + (k >= 2 ? Mth.sin(t * 0.05f + i * 1.7f + k) * 0.02f : 0);
                seg[i][k].yRot = Mth.sin(t * 0.03f + i + k) * 0.03f;     // the braid slowly twists
            }
            for (int f = 0; f < FINGERS; f++) {
                float fl = Mth.sin(t * 0.09f + i * 2 + f * 1.3f) * 0.1f;
                finger[i][f * 2].xRot = 0.35f + fl + lift * 0.4f;
                finger[i][f * 2 + 1].xRot = 0.55f + fl * 1.4f;
            }
        }

        // ---- the head: leads every turn; cocks to listen; snaps to notice; hangs low to search
        float bob = Mth.sin(walk * rate * 2) * 0.7f * move + (crawl > 0 ? crawl * 15f : 0);
        knot.y = TOP + bob + Mth.sin(t * 0.06f) * 0.25f;
        for (ModelPart sh : shoulder) sh.y = knot.y + 0.5f;
        bar.y = knot.y + 0.5f;
        head.yRot = Math.max(-1.2f, Math.min(1.2f, s.yRot * Mth.DEG_TO_RAD));
        head.xRot = s.xRot * Mth.DEG_TO_RAD * 0.5f + s.investigate * 0.45f + s.search * 0.3f * Mth.sin(t * 0.04f) + crawl * 0.3f;
        head.zRot = s.listen * 0.5f + s.notice * 0.62f + s.pause * 0.42f + s.lean * 0.18f
                + Mth.sin(t * 0.05f) * 0.04f + Mth.sin(t * 0.33f) * 0.012f * s.pause;
        if (s.search > 0.05f) head.yRot += Mth.sin(t * 0.045f) * 0.55f * s.search;
        if (freeze > 0.5f) head.xRot += Mth.sin(t * 0.7f) * 0.02f;               // a tremor while it holds still
        headTilt.xRot = Mth.sin(t * 0.04f) * 0.03f;
        knot.xRot = s.investigate * 0.18f + move * 0.07f + (hunting ? 0.12f : 0);
        knot.zRot = s.lean * 0.1f;
        // a howl: head thrown back, the growth gapes, the others shiver
        if (s.howl > 0) {
            head.xRot -= 0.55f * s.howl;
            lid.xRot = -1.35f * s.howl;
            lid.y = -4.5f;
            for (ModelPart g : growths) g.xRot += Mth.sin(t * 2.1f) * 0.06f * s.howl;
            knot.y += -0.6f * s.howl;
        }
        // ---- the legs never go into the ground: the knot has moved (bob, crawl, howl) since they were posed, so a leg that now
        // reaches below the floor line is drawn shorter, just enough to stand on it
        for (int i = 0; i < LEGS; i++) {
            float y0 = shoulder[i].y, reach = clawY(i);
            if (reach > 24f && reach > y0) {
                float f = Math.max(0.3f, (24f - y0) / (reach - y0));
                shoulder[i].xScale = f; shoulder[i].yScale = f; shoulder[i].zScale = f;
            }
        }

        for (ModelPart h : hoops) h.yRot += Mth.sin(t * 0.04f) * 0.05f;

        // ---- strands trail from the head and twitch
        for (int i = 0; i < tendrils.length / 3; i++) {
            float tw = Mth.sin(t * (0.11f + 0.02f * i) + i * 1.9f);
            float jerk = Mth.sin(t * 0.9f + i * 3.1f) > 0.93f ? 0.35f : 0;           // an occasional twitch
            tendrils[i * 3].xRot += tw * 0.12f + jerk + speed * 0.25f;
            tendrils[i * 3 + 1].zRot += tw * 0.2f - jerk;
            tendrils[i * 3 + 2].xRot += Mth.sin(t * 0.17f + i) * 0.3f + s.howl * Mth.sin(t * 2.4f + i) * 0.5f;
        }

        // ---- the hanging limb: never still
        hang[0].y = knot.y + 1 - TOP;
        hang[0].xRot = Mth.sin(t * 0.045f) * 0.16f + Mth.sin(walk * rate) * 0.22f * move + 0.05f;
        hang[0].zRot = Mth.sin(t * 0.037f + 1) * 0.14f;
        hang[1].xRot = -0.25f + Mth.sin(t * 0.06f + 0.5f) * 0.22f;
        hang[1].zRot = Mth.sin(t * 0.05f + 2) * 0.12f;
        hang[2].xRot = Mth.sin(t * 0.075f + 1.3f) * 0.26f;
        for (int f = 0; f < 3; f++) {
            hangFinger[f * 2].xRot = 0.2f + Mth.sin(t * 0.13f + f * 2.1f) * 0.25f;
            hangFinger[f * 2 + 1].xRot = 0.5f + Mth.sin(t * 0.17f + f) * 0.3f;
        }
        if (s.attack > 0) {                                                       // it lashes with the hanging limb and the head
            float a = Mth.sin(s.attack * Mth.PI);
            hang[0].xRot = -1.55f * a;
            hang[1].xRot = -0.7f * a;
            head.xRot += 0.4f * a;
        }
    }

    private static org.joml.Matrix4f local(ModelPart p) {
        return new org.joml.Matrix4f().translation(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot).scale(p.xScale, p.yScale, p.zScale);
    }

    /** The lowest claw tip of one leg (model pixels, the ground is 24), with the leg at its current pose. */
    private float clawY(int i) {
        float low = -1e9f;
        org.joml.Matrix4f m = local(shoulder[i]);
        for (int k = 0; k < SEGS; k++) m = new org.joml.Matrix4f(m).mul(local(seg[i][k]));
        for (int f = 0; f < FINGERS; f++) {
            org.joml.Matrix4f fm = new org.joml.Matrix4f(m).mul(local(finger[i][f * 2])).mul(local(finger[i][f * 2 + 1]));
            low = Math.max(low, fm.transformPosition(new org.joml.Vector3f(0, 4f, 0)).y);
        }
        return low;
    }

    /** For tests: after {@link #setupAnim}, the lowest claw tip of any leg, in model pixels; the ground plane is 24. */
    public float lowestClawY() {
        float low = -1e9f;
        for (int i = 0; i < LEGS; i++) low = Math.max(low, clawY(i));
        return low;
    }
}
