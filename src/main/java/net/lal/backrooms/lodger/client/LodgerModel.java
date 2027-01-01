package net.lal.backrooms.lodger.client;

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
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Lodger: a starved, pale, many-jointed figure, about 1.9 blocks tall when it stands. Around 120 small boxes (generated layout:
 * {@code tools/make_lodger.py} writes {@link LodgerLayout} and the skin together): a narrow pelvis and belly, a ribcage with raised ribs,
 * a spine of knobs, shoulder blades, a long neck of two joints, a tapering head with a hinged jaw, and four limbs of three tapering
 * segments with swollen dark joints, ending in four long fingers (or three hooked toes) of three (two) segments each.
 *
 * <p>The model's ground plane (y = 24) is, on the ceiling, the underside of the tile: the renderer draws it upside down, so a pose that
 * has hands and feet on the ground has them on the ceiling. Limbs are placed with two-segment inverse kinematics: the pose gives the
 * body and the point each hand or foot should touch, and the arm/leg angles follow, so contact is exact instead of tuned by eye.
 */
public class LodgerModel extends EntityModel<LodgerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lodger"), "main");

    static final float GROUND = 24f;
    static final float ARM_A = 9, ARM_B = 10, HAND = 3, FINGER = 2;     // upper arm, forearm, palm, finger segment
    static final float LEG_A = 8, LEG_B = 9, SOLE = 3, TOE = 2;
    /** Gait: which limb steps when (hand r, hand l, foot r, foot l): uneven, never two mirrored limbs together. */
    private static final float[] PHASE = {0f, 0.41f, 0.23f, 0.69f};
    private static final float[] SWING = {0.2f, 0.26f, 0.22f, 0.3f};

    private final ModelPart body, abdomen, chest, ribs, neck, neck2, head, jaw;
    private final ModelPart[] arm = new ModelPart[2], fore = new ModelPart[2], hand = new ModelPart[2];
    private final ModelPart[][][] finger = new ModelPart[2][4][3];
    private final ModelPart[] leg = new ModelPart[2], shin = new ModelPart[2], foot = new ModelPart[2];
    private final ModelPart[][][] toe = new ModelPart[2][3][2];
    /** For tests: the lowest fingertip or toe-tip y of each limb (hand r, hand l, foot r, foot l) in the last pose, model pixels; the ground is 24. */
    public final float[] tipY = new float[4];

    public LodgerModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        abdomen = body.getChild("abdomen");
        chest = abdomen.getChild("chest");
        ribs = chest.getChild("ribs");
        neck = chest.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            arm[i] = chest.getChild("arm_" + s);
            fore[i] = arm[i].getChild("fore");
            hand[i] = fore[i].getChild("hand");
            for (int k = 0; k < 4; k++) {
                ModelPart f = hand[i].getChild("f" + k + "_1");
                finger[i][k][0] = f;
                finger[i][k][1] = f.getChild("f" + k + "_2");
                finger[i][k][2] = finger[i][k][1].getChild("f" + k + "_3");
            }
            leg[i] = body.getChild("leg_" + s);
            shin[i] = leg[i].getChild("shin");
            foot[i] = shin[i].getChild("foot");
            for (int k = 0; k < 3; k++) {
                ModelPart t = foot[i].getChild("t" + k + "_1");
                toe[i][k][0] = t;
                toe[i][k][1] = t.getChild("t" + k + "_2");
            }
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", LodgerLayout.cubes("pelvis"), PartPose.offset(0, 12, 0));
        PartDefinition abd = body.addOrReplaceChild("abdomen", LodgerLayout.cubes("abdomen"), PartPose.offset(0, -3, 0));
        PartDefinition chest = abd.addOrReplaceChild("chest", LodgerLayout.cubes("chest"), PartPose.offset(0, -5, 0));
        chest.addOrReplaceChild("ribs", LodgerLayout.cubes("ribs"), PartPose.ZERO);
        chest.addOrReplaceChild("spine", LodgerLayout.cubes("spine"), PartPose.ZERO);
        chest.addOrReplaceChild("blades", LodgerLayout.cubes("blades"), PartPose.ZERO);
        PartDefinition neck = chest.addOrReplaceChild("neck", LodgerLayout.cubes("neck"), PartPose.offset(0, -8, 0));
        PartDefinition neck2 = neck.addOrReplaceChild("neck2", LodgerLayout.cubes("neck"), PartPose.offset(0, -3, 0));
        PartDefinition head = neck2.addOrReplaceChild("head", LodgerLayout.cubes("head"), PartPose.offset(0, -3, 0));
        head.addOrReplaceChild("jaw", LodgerLayout.cubes("jaw"), PartPose.offset(0, 0.5f, 1));
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            float sx = i == 0 ? -1 : 1;
            PartDefinition a = chest.addOrReplaceChild("arm_" + s, LodgerLayout.cubes("arm"), PartPose.offset(sx * 3.5f, -7, 0));
            PartDefinition f = a.addOrReplaceChild("fore", LodgerLayout.cubes("fore"), PartPose.offset(0, ARM_A, 0));
            PartDefinition h = f.addOrReplaceChild("hand", LodgerLayout.cubes("hand"), PartPose.offset(0, ARM_B, 0));
            for (int k = 0; k < 4; k++) {
                PartDefinition f1 = h.addOrReplaceChild("f" + k + "_1", LodgerLayout.cubes("finger_1"), PartPose.offset(-1.5f + k, HAND, 0));
                PartDefinition f2 = f1.addOrReplaceChild("f" + k + "_2", LodgerLayout.cubes("finger_2"), PartPose.offset(0, FINGER, 0));
                f2.addOrReplaceChild("f" + k + "_3", LodgerLayout.cubes("finger_3"), PartPose.offset(0, FINGER, 0));
            }
            PartDefinition l = body.addOrReplaceChild("leg_" + s, LodgerLayout.cubes("leg"), PartPose.offset(sx * 1.5f, 0, 0));
            PartDefinition sh = l.addOrReplaceChild("shin", LodgerLayout.cubes("shin"), PartPose.offset(0, LEG_A, 0));
            PartDefinition ft = sh.addOrReplaceChild("foot", LodgerLayout.cubes("foot"), PartPose.offset(0, LEG_B, 0));
            for (int k = 0; k < 3; k++) {
                PartDefinition t1 = ft.addOrReplaceChild("t" + k + "_1", LodgerLayout.cubes("toe_1"), PartPose.offset(-1 + k, SOLE + 1, 0));
                t1.addOrReplaceChild("t" + k + "_2", LodgerLayout.cubes("toe_2"), PartPose.offset(0, TOE, 0));
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    // ------------------------------------------------------------------------------------------------------------ kinematics

    private static Matrix3f rot(ModelPart p) {
        return new Matrix3f().rotateZ(p.zRot).rotateY(p.yRot).rotateX(p.xRot);
    }

    private static Matrix4f local(ModelPart p) {
        return new Matrix4f().translation(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot);
    }

    /** Points {@code part} (whose boxes hang along its local +y) along {@code dir} (model space); returns its world rotation. */
    private static Matrix3f aim(ModelPart part, Matrix3f parentRot, Vector3f dir) {
        Vector3f d = new Vector3f(dir).normalize();
        Vector3f l = new Matrix3f(parentRot).transpose().transform(d, new Vector3f());
        float a = (float) Math.asin(Math.clamp(l.z, -1f, 1f));
        float c = (float) Math.atan2(-l.x, l.y);
        part.xRot = a;
        part.zRot = c;
        part.yRot = 0;
        return new Matrix3f(parentRot).mul(rot(part));
    }

    /**
     * Two-segment IK: the shoulder (or hip) at {@code s}, lengths a and b, the wrist (or ankle) wants to be at {@code t}; {@code pole} says
     * which way the joint bends. Returns the world rotation of the lower segment through {@code lowerRot[0]} and the wrist position.
     */
    private static Vector3f solve(ModelPart upper, ModelPart lower, Matrix3f parentRot, Vector3f s, Vector3f t, Vector3f pole, float a, float b, Matrix3f[] out) {
        Vector3f st = new Vector3f(t).sub(s);
        float dist = st.length();
        float reach = a + b - 0.05f, min = Math.abs(a - b) + 0.05f;
        float d = Math.clamp(dist, min, reach);
        Vector3f u = dist < 1e-4f ? new Vector3f(0, 0, -1) : new Vector3f(st).div(dist);
        float cosA = Math.clamp((a * a + d * d - b * b) / (2 * a * d), -1f, 1f);
        float alpha = (float) Math.acos(cosA);
        Vector3f p = new Vector3f(pole).sub(new Vector3f(u).mul(pole.dot(u)));
        if (p.lengthSquared() < 1e-6f) p.set(0, -1, 0);
        p.normalize();
        Vector3f elbow = new Vector3f(s).add(new Vector3f(u).mul(a * cosA)).add(new Vector3f(p).mul(a * (float) Math.sin(alpha)));
        Vector3f wrist = new Vector3f(s).add(new Vector3f(u).mul(d));
        Matrix3f r1 = aim(upper, parentRot, new Vector3f(elbow).sub(s));
        out[0] = aim(lower, r1, new Vector3f(wrist).sub(elbow));
        return wrist;
    }

    private static float ease(float q) {
        return q * q * (3 - 2 * q);
    }

    // ------------------------------------------------------------------------------------------------------------ poses

    /** Where a limb reaches to in a state: {rx, ry, rz, dz, lift, tapCurl, free(1 or 0)}, model pixels, relative to the hips. */
    private static float[] limbTarget(int mode, float age, int i, boolean isHand, float sx, float pull, float gait, float moving, float t) {
        // the rest point to touch (model space, relative to the hips): hands well ahead and out, feet behind and out
        float spread = 1f - 0.45f * pull;
        float rx = sx * (isHand ? 8.5f : 7.0f) * spread;
        float rz = isHand ? -20f + 7f * pull : 4f - 2f * pull;
        float ry = isHand ? 21.0f : 21.6f;                                    // wrist height so that the fingertips end on the ground plane
        float lift = 0f, dz = 0f, tapCurl = 0f;
        if (mode == 3) {                                                      // airborne: arms flung up and out, legs trailing
            rx = sx * (isHand ? 15f : 9f);
            rz = isHand ? -10f : 6f;
            ry = isHand ? 6f : 18f;
        } else {
            float cyc = 1.0f + (mode == 5 || mode == 6 ? 0.55f : 0f);
            float u = ((gait * cyc + PHASE[i]) % 1f + 1f) % 1f;
            float sw = SWING[i];
            float stride = isHand ? 9f : 7f;
            if (moving > 0.02f) {
                if (u < sw) {                                                 // swing: lift, reach, and feel for the tile with the tips
                    float q = u / sw;
                    dz = Mth.lerp(ease(q), stride * 0.5f, -stride * 0.5f);
                    lift = 4.6f * Mth.sin(q * Mth.PI) * moving;
                    tapCurl = q > 0.7f ? 1f : 0f;
                } else {                                                      // stance: it slides back under the body as the body goes on
                    float q = (u - sw) / (1f - sw);
                    dz = Mth.lerp(q, -stride * 0.5f, stride * 0.5f);
                }
                dz *= moving;
            } else {                                                          // at rest: one limb now and then lifts a little and sets down again
                float slot = (t * 0.02f + PHASE[i] * 7f) % 5f;
                if (slot < 0.5f) lift = 1.6f * Mth.sin(slot * 2f * Mth.PI);
            }
        }
        if (mode == 4) { lift *= 0.5f; }
        float free = mode == 3 ? 1f : 0f;                                        // 1 for a limb that is not on the ceiling
        if (mode == 6 && i == 0 && age < 14f) {                                  // one arm thrown over its face, easing back to the ceiling as the recoil ends (never a snap)
            float w = recoil(age);
            rx = Mth.lerp(w, rx, -1.5f);
            rz = Mth.lerp(w, rz, -30f);
            ry = Mth.lerp(w, ry, 3f);
            dz *= 1f - w;
            lift *= 1f - w;
            tapCurl *= 1f - w;
            free = w;
        }
        return new float[] {rx, ry, rz, dz, lift, tapCurl, free};
    }

    private static final float BLEND = 10f;

    /** How much of the recoil from the light is still on (1 for the first 6 ticks of fleeing, easing to 0 by tick 14). */
    private static float recoil(float age) {
        return age < 6f ? 1f : 1f - ease(Math.clamp((age - 6f) / 8f, 0f, 1f));
    }

    /** The body pose of a state: {hipsY, pitch, pull, jaw, headLook, tilt}. {@code age} is the ticks spent in the state (30 = settled). */
    private static float[] bodyPose(int mode, float age, float t, float breath, float seed) {
        boolean onFloor = mode == 3 || mode == 4;
        float hipsY = onFloor ? 15.5f : 17f;
        float pitch = 1.50f;                                                    // torso nearly horizontal, head leading
        float pull = 0f;                                                        // 0 limbs out, 1 pulled in tight (the warning)
        float jawOpen = 0.06f + 0.03f * breath;
        float headLook = 0f;                                                    // 0 forward along the ceiling, 1 arched back to look into the room
        float tilt = Mth.sin(t * (0.035f + 0.02f * seed) + seed * 6.2832f) * (0.2f + 0.16f * seed);   // the slow tilt of the head, different for each
        if (mode == 2) {
            float k = Math.clamp(age / 12f, 0f, 1f);
            pull = ease(k);
            hipsY = 17f + 2.2f * pull;
            jawOpen = 0.06f + 1.05f * ease(Math.clamp((age - 3f) / 10f, 0f, 1f));
            headLook = ease(Math.clamp(age / 8f, 0f, 1f));
            tilt *= 1f - pull;
        } else if (mode == 3) {                                                  // falling: everything unfolds
            hipsY = 12f;
            pitch = 0.5f;
            jawOpen = 1.1f;
            headLook = 0.6f;
        } else if (mode == 4) {
            hipsY = 14f;
            pitch = 1.0f;
            jawOpen = 0.45f + 0.2f * breath;
            tilt = Mth.sin(t * 0.2f) * 0.2f;
        } else if (mode == 6 && age < 14) {                                     // recoil from the light, easing off
            float w = recoil(age);
            hipsY = Mth.lerp(w, hipsY, 19f);
            headLook = Mth.lerp(w, headLook, 0.4f);
            jawOpen = Mth.lerp(w, jawOpen, 0.8f);
        }
        return new float[] {hipsY, pitch, pull, jawOpen, headLook, tilt};
    }

    @Override
    public void setupAnim(LodgerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks;
        int mode = s.mode;
        boolean onFloor = mode == 3 || mode == 4;
        float age = s.stateAge + (s.ageInTicks - (int) s.ageInTicks);
        float moving = Math.clamp(s.speed * 18f, 0f, 1f);                       // 0 at rest, 1 at a brisk crawl
        float breath = Mth.sin(t * (0.09f + 0.04f * s.seed) + s.seed * 6.2832f); // each one breathes at its own rate

        // ---- the body: the pose of the state it is in, melted from the pose of the state it just left [ANSWER 16 Dec: smooth, its own animation]
        float[] cur = bodyPose(mode, age, t, breath, s.seed);
        boolean blending = s.prevMode >= 0 && s.prevMode != mode && age < BLEND;
        float blendK = 1f, oldPull = 0f;
        if (blending) {
            float[] old = bodyPose(s.prevMode, 30f, t, breath, s.seed);
            blendK = ease(age / BLEND);
            oldPull = old[2];
            for (int q = 0; q < cur.length; q++) cur[q] = Mth.lerp(blendK, old[q], cur[q]);
        }
        // hanging, the whole body is pressed 2 pixels up into the tile, so hands and feet meet the ceiling instead of hovering under it
        float hang = onFloor ? 0f : 1f;
        if (blending) hang = Mth.lerp(blendK, (s.prevMode == 3 || s.prevMode == 4) ? 0f : 1f, hang);
        root().y += 2f * hang;
        float hipsY = cur[0], pitch = cur[1], pull = cur[2], jawOpen = cur[3], headLook = cur[4], tilt = cur[5];
        if (s.flinch) { hipsY += 1.5f; pull = Math.max(pull, 0.7f); }
        body.y = hipsY + 0.5f * breath;
        body.xRot = pitch;
        body.zRot = 0.02f * Mth.sin(t * 0.07f);
        abdomen.xRot = -0.12f;
        chest.xRot = -0.1f + 0.02f * breath;
        float rib = 1f + 0.05f * breath;
        ribs.xScale = rib;
        ribs.zScale = rib;
        // neck: the head faces forward along the ceiling at 0 and is arched right back (to face the room) at 1; it follows you far too far round
        float total = -1.5708f - 1.5708f * headLook;
        neck.xRot = total * 0.34f;
        neck2.xRot = total * 0.36f;
        head.xRot = total * 0.30f + (mode == 3 ? 0.3f : 0f);
        head.zRot = tilt;
        float turn = Math.clamp(s.yRot * 2.6f, -165f, 165f) * Mth.DEG_TO_RAD * (1f - 0.7f * pull * (mode == 2 ? 0f : 1f));
        neck.yRot = turn * 0.3f;
        neck2.yRot = turn * 0.3f;
        head.yRot = turn * 0.4f;
        if (s.flinch) { head.xRot += 0.4f; head.zRot += (t % 2 < 1 ? 0.3f : -0.3f); }
        jaw.xRot = jawOpen;

        // ---- limbs
        Matrix4f cw = local(body).mul(local(abdomen)).mul(local(chest));
        Matrix3f chestRot = rot(body).mul(rot(abdomen)).mul(rot(chest));
        Matrix3f bodyRot = rot(body);
        Matrix4f bw = local(body);
        float gait = s.crawl * (0.88f + 0.28f * s.seed);                       // its own cadence
        float fidget = (1f - moving);
        for (int i = 0; i < 4; i++) {
            boolean isHand = i < 2;
            int side = i % 2;                                                     // 0 right (-x), 1 left
            float sx = side == 0 ? -1 : 1;
            // where the limb's root is, in model space
            ModelPart upper = isHand ? arm[side] : leg[side];
            Matrix4f parent = isHand ? cw : bw;
            Vector3f root = parent.transformPosition(new Vector3f(upper.x, upper.y, upper.z));
            // where it reaches to: the target of the state it is in, melted from the target of the state it left (the limbs glide, they never jump)
            float[] tg = limbTarget(mode, age, i, isHand, sx, pull, gait, moving, t);
            float wContact = 1f - tg[6];
            if (blending) {
                float[] og = limbTarget(s.prevMode, 30f, i, isHand, sx, oldPull, gait, moving, t);
                for (int q = 0; q < 5; q++) tg[q] = Mth.lerp(blendK, og[q], tg[q]);
                wContact = Mth.lerp(blendK, 1f - og[6], wContact);
            }
            float rx = tg[0], ry = tg[1], rz = tg[2], dz = tg[3], lift = tg[4], tapCurl = tg[5];
            Vector3f pole = new Vector3f(sx * (isHand ? 0.55f : 0.8f), -1f, isHand ? 0.15f : -0.25f);
            float low = placeLimb(i, side, sx, isHand, upper, root, new Vector3f(rx, ry, rz + dz), pole, parentRotOf(isHand, chestRot, bodyRot), mode, tapCurl, fidget, t);
            float off = (CONTACT - low) * wContact;                                  // find where the tips land and shift the wrist so that they touch (never gap, never go through)
            placeLimb(i, side, sx, isHand, upper, root, new Vector3f(rx, ry + off - lift, rz + dz), pole, parentRotOf(isHand, chestRot, bodyRot), mode, tapCurl, fidget, t);
        }
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }

    /** Where the lowest fingertip or toe-tip should end up: the ground plane (24) with a pixel of grip. */
    static final float CONTACT = 23.7f;

    private static Matrix3f parentRotOf(boolean isHand, Matrix3f chestRot, Matrix3f bodyRot) {
        return isHand ? chestRot : bodyRot;
    }

    /** Solves one limb to the wrist target and lays its palm and fingers (or sole and toes); returns the lowest tip's y. */
    private float placeLimb(int i, int side, float sx, boolean isHand, ModelPart upper, Vector3f root, Vector3f target, Vector3f pole, Matrix3f parentRot,
                            int mode, float tapCurl, float fidget, float t) {
        Matrix3f[] lowerRot = new Matrix3f[1];
        ModelPart lower = isHand ? fore[side] : shin[side];
        ModelPart end = isHand ? hand[side] : foot[side];
        Vector3f wrist = solve(upper, lower, parentRot, root, target, pole, isHand ? ARM_A : LEG_A, isHand ? ARM_B : LEG_B, lowerRot);
        float yaw = sx * (isHand ? 0.28f : 0.5f);
        Vector3f palm = new Vector3f(sx * (float) Math.sin(yaw), isHand ? 0.12f : 0.1f, -(float) Math.cos(yaw));
        if (mode == 3) palm.set(sx * 0.5f, -0.3f, -0.8f);
        Matrix3f endRot = aim(end, lowerRot[0], palm);
        int n = isHand ? 4 : 3;
        float lowest = -1e9f;
        float seg = isHand ? FINGER : TOE;
        for (int k = 0; k < n; k++) {
            float spreadK = isHand ? (k - 1.5f) * 0.3f : (k - 1f) * 0.32f;
            float c1 = (mode == 3 ? -0.2f : 0.22f) - 0.35f * tapCurl;               // while feeling for the tile the fingers reach, then press down
            float c2 = (mode == 3 ? 0.1f : 0.62f) - 0.5f * tapCurl;
            float c3 = (mode == 3 ? 0.5f : 1.0f) - 0.3f * tapCurl;
            float tap = fidget * 0.35f * Mth.sin(t * 0.5f + k * 1.9f + i * 0.7f) * (Mth.sin(t * 0.03f + i + k) > 0.6f ? 1f : 0f);   // fingers drumming on the tile
            ModelPart[] chain = isHand ? finger[side][k] : toe[side][k];
            float[] curl = {c1, c2, c3};
            int segs = isHand ? 3 : 2;
            Matrix3f r = endRot;
            // the chain starts at the palm's end, offset sideways across the palm
            Vector3f pos = new Vector3f(wrist).add(endRot.transform(new Vector3f(isHand ? -1.5f + k : -1 + k, isHand ? HAND : SOLE + 1, 0)));
            float total = 0;
            for (int j = 0; j < segs; j++) {
                float cj = curl[isHand ? j : j + 1];
                total += cj + (j == 1 ? tap : 0f);
                Vector3f dir = new Vector3f(sx * (float) Math.sin(yaw) + spreadK, (float) Math.sin(total) + 0.12f, -(float) Math.cos(yaw) * (float) Math.cos(total));
                if (mode == 3) dir.set(spreadK * 1.5f + sx * 0.3f, -0.2f + total * 0.5f, -1f);
                dir.normalize();
                r = aim(chain[j], r, dir);
                pos.add(new Vector3f(dir).mul(seg));
            }
            lowest = Math.max(lowest, pos.y);
        }
        return lowest;
    }

    /**
     * For tests: after {@link #setupAnim}, the y (model pixels; the ground plane is 24) of the lowest finger or toe tip of each limb: hand r,
     * hand l, foot r, foot l. Walks the part tree for each finger chain.
     */
    public float[] measureTips() {
        for (int i = 0; i < 2; i++) {
            Matrix4f top = new Matrix4f().translation(0, root().y, 0).mul(local(body));
            Matrix4f armM = new Matrix4f(new Matrix4f().translation(0, root().y, 0).mul(local(body))).mul(local(abdomen)).mul(local(chest)).mul(local(arm[i])).mul(local(fore[i])).mul(local(hand[i]));
            float low = -1e9f;
            for (int k = 0; k < 4; k++) {
                Matrix4f m = new Matrix4f(armM).mul(local(finger[i][k][0])).mul(local(finger[i][k][1])).mul(local(finger[i][k][2]));
                low = Math.max(low, m.transformPosition(new Vector3f(0, FINGER, 0)).y);
            }
            tipY[i] = low;
            Matrix4f legM = new Matrix4f(top).mul(local(leg[i])).mul(local(shin[i])).mul(local(foot[i]));
            low = -1e9f;
            for (int k = 0; k < 3; k++) {
                Matrix4f m = new Matrix4f(legM).mul(local(toe[i][k][0])).mul(local(toe[i][k][1]));
                low = Math.max(low, m.transformPosition(new Vector3f(0, TOE, 0)).y);
            }
            tipY[2 + i] = low;
        }
        return tipY;
    }

    /** For tests: the lowest point of the body itself (the belly and ribs), model pixels, to check that it clears the ceiling. */
    public float bellyY() {
        Matrix4f cm = new Matrix4f(new Matrix4f().translation(0, root().y, 0).mul(local(body))).mul(local(abdomen)).mul(local(chest));
        float low = -1e9f;
        for (float dz : new float[]{-2.6f, 2.6f}) for (float dy : new float[]{-8f, 0f}) low = Math.max(low, cm.transformPosition(new Vector3f(0, dy, dz)).y);
        return low;
    }
}
