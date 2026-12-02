package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.ai.MomoState;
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
 * Momo's body, about 26 model pixels (just over 1.5 blocks) tall: a gaunt, sallow, bird-like
 * body hunched forward on two long scaly bird legs with taloned feet, and no arms. On top sits a
 * large head with bulging eyes that stick out of the face, a small nose, a very wide
 * thin smile, and long black hair parted in the middle and hanging past the chin.
 *
 * <p>All animation is procedural and driven by her synced state:
 * <ul>
 *   <li>always: head tracks the player at a crooked tilt, with frequent violent twitches (only small ones while she chases)
 *       and, every so often, a sudden owl-like turn of the head</li>
 *   <li>observing / frozen: perfectly rigid</li>
 *   <li>stalking: a bird's stride in jerky stop-motion, with a forward head-jab</li>
 *   <li>hunting: body nearly horizontal, head thrust low and shaking violently, fast strides</li>
 *   <li>vanishing: the head snaps back</li>
 *   <li>attacking: a forward lunge and bite</li>
 * </ul>
 */
public class MomoModel extends EntityModel<MomoRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo"), "main");

    private static final float HIP_Y = MomoParts.HIP_Y, BODY_H = MomoParts.BODY_H, NECK_L = MomoParts.NECK_L;

    private final ModelPart body, neck, wingL, wingR, head, thighR, thighL, shinR, shinL, footR, footL;

    public MomoModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        neck = body.getChild("neck");
        wingL = body.getChild("wing_l");
        wingR = body.getChild("wing_r");
        head = neck.getChild("head");
        thighR = root.getChild("thigh_r");
        thighL = root.getChild("thigh_l");
        shinR = thighR.getChild("shin");
        shinL = thighL.getChild("shin");
        footR = shinR.getChild("foot");
        footL = shinL.getChild("foot");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        MomoParts.build(mesh.getRoot());
        return LayerDefinition.create(mesh, MomoParts.TEX_W, MomoParts.TEX_H);
    }

    /** 0 most of the time; a quick 0..1..0 spike every few seconds, offset per entity. */
    private static float twitch(float t, int seed, float period) {
        float phase = (t + (seed * 37 % 1000)) % period;
        return phase < 3 ? Mth.sin(phase / 3f * Mth.PI) : 0;
    }

    @Override
    public void setupAnim(MomoRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks;
        float walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        boolean rigid = s.frozen || s.momoState == MomoState.OBSERVING;
        if (rigid) speed = 0;
        // stop-motion: her limbs jump between poses instead of moving smoothly
        if (s.momoState == MomoState.STALKING) walk = Mth.floor(walk * 1.5f) / 1.5f;

        float lean, reach = 0;             // reach: how far the head is pushed forward
        float headPitch = s.xRot * Mth.DEG_TO_RAD, headYaw = s.yRot * Mth.DEG_TO_RAD;
        float tilt = 0.32f, stride = 0.55f, rate = 0.6f;
        switch (s.momoState) {
            case STALKING -> { lean = 0.55f; reach = 1.5f; tilt = 0.45f; }
            case HUNTING -> {
                lean = 0.95f;
                reach = 3f;
                stride = 1.1f;
                rate = 1.0f;
                // a slight, uneasy wobble of the head as she comes at you
                headYaw += Mth.sin(t * 1.3f) * 0.05f;
                headPitch += Mth.sin(t * 1.9f + 1) * 0.03f;
                tilt = 0.3f + Mth.sin(t * 0.8f) * 0.08f;
            }
            case VANISHING -> { lean = 0.3f; headPitch = -1.2f; tilt = 0.9f; }
            default -> lean = 0.45f;        // standing: hunched forward like the sculpture
        }
        // pigeon-like head jab while walking
        reach += Mth.sin(walk * rate * 2) * 0.9f * speed;
        if (s.attack > 0) {
            float a = Mth.sin(s.attack * Mth.PI);
            lean += a * 0.45f;
            reach += a * 4.5f;
            headPitch += a * 0.5f;
        }

        body.xRot = lean;
        // the long neck bends forward as she reaches; the head rides on its end, held level whatever the body does
        neck.xRot = -0.35f + reach * 0.12f;
        head.z = -0.2f - reach * 0.35f;
        float carry = lean + neck.xRot;                                     // how far her head is tipped by what it hangs on
        // her stub wings: folded close, twitching now and then; held out and shaking when she hunts
        float flick = s.momoState == MomoState.HUNTING ? 0.25f + Mth.sin(t * 2.3f) * 0.12f : twitch(t, s.seed * 3 + 5, 90) * 0.35f;
        if (rigid) flick = 0;
        wingL.zRot = -0.25f - flick;
        wingR.zRot = 0.25f + flick;

        // frequent violent twitches, and now and then a sudden owl-like turn of the head
        float tw = twitch(t, s.seed, 47) + twitch(t, s.seed * 7 + 13, 71) * 0.7f;
        if (s.momoState == MomoState.HUNTING) tw *= 0.25f;                  // only the odd small twitch while she chases
        float snapPhase = (t + s.seed * 53 % 400) % 260;
        float snap = snapPhase < 14 ? (snapPhase < 2 ? snapPhase / 2 : snapPhase > 12 ? (14 - snapPhase) / 2 : 1) : 0;
        if (s.momoState == MomoState.HUNTING) snap = 0;
        // listening to her song: no twitching, a slow sway and a deep nod on every beat
        float nod = 0;
        if (s.dance >= 0) {
            tw = 0;
            snap = 0;
            nod = net.lal.backrooms.momo.MomoDance.nod(s.dance);
            float sway = net.lal.backrooms.momo.MomoDance.sway(s.dance);
            body.zRot = sway * 0.07f;
            tilt = 0.12f + sway * 0.18f;
        }
        head.xRot = headPitch + tw * 0.15f - carry + nod * 0.5f;
        head.yRot = headYaw + tw * 0.5f + snap * ((s.seed & 1) == 0 ? 1.3f : -1.3f);
        head.zRot = tilt + tw * 0.9f + snap * 0.6f;

        // legs: thighs swing, shins fold back as the foot lifts, toes stay flat
        float swing = Mth.cos(walk * rate) * stride * speed;
        thighR.xRot = -0.25f + swing;
        thighL.xRot = -0.25f - swing;
        shinR.xRot = 0.25f - Math.max(0, Mth.sin(walk * rate)) * 0.9f * speed;
        shinL.xRot = 0.25f - Math.max(0, -Mth.sin(walk * rate)) * 0.9f * speed;
        footR.xRot = -thighR.xRot - shinR.xRot;
        footL.xRot = -thighL.xRot - shinL.xRot;
    }
}
