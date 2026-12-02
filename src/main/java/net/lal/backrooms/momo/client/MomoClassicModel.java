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
 * Momo's original look (Alpha and Beta 1.0), kept as one of her two looks.
 *
 * <p>Momo's body, about 26 model pixels (just over 1.5 blocks) tall: a gaunt, sallow, bird-like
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
public class MomoClassicModel extends EntityModel<MomoRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_classic"), "main");

    private static final float HIP_Y = 14, BODY_H = 7, LEG_X = 1.8f;

    private final ModelPart body, head, thighR, thighL, shinR, shinL, footR, footL;

    public MomoClassicModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = root.getChild("head");
        thighR = root.getChild("thigh_r");
        thighL = root.getChild("thigh_l");
        shinR = thighR.getChild("shin");
        shinL = thighL.getChild("shin");
        footR = shinR.getChild("foot");
        footL = shinL.getChild("foot");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // torso rises from the hips and leans forward like a bird's body
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 34).addBox(-2.5f, -BODY_H, -2.5f, 5, 7, 5), PartPose.offset(0, HIP_Y, 0));
        body.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(28, 34).addBox(-1, -3, -1, 2, 4, 2), PartPose.offset(0, -BODY_H, -1));

        // the head: large, with eyes and nose that stand out of the face
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -8, -3.5f, 7, 8, 7), PartPose.offset(0, 6, -2));
        head.addOrReplaceChild("eye_l",
                CubeListBuilder.create().texOffs(48, 15).addBox(0.4f, -6.4f, -4.7f, 3, 3, 1), PartPose.ZERO);
        head.addOrReplaceChild("eye_r",
                CubeListBuilder.create().texOffs(56, 15).addBox(-3.4f, -6.4f, -4.7f, 3, 3, 1), PartPose.ZERO);
        head.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(48, 19).addBox(-0.5f, -3.2f, -4.2f, 1, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("hair_top",
                CubeListBuilder.create().texOffs(28, 0).addBox(-4, -8.7f, -4, 8, 2, 8), PartPose.ZERO);
        head.addOrReplaceChild("hair_back",
                CubeListBuilder.create().texOffs(0, 15).addBox(-4, -8, 3, 8, 14, 2), PartPose.ZERO);
        head.addOrReplaceChild("hair_left",
                CubeListBuilder.create().texOffs(20, 15).addBox(3.4f, -8, -3.9f, 1, 13, 6), PartPose.ZERO);
        head.addOrReplaceChild("hair_right",
                CubeListBuilder.create().texOffs(34, 15).addBox(-4.4f, -8, -3.9f, 1, 13, 6), PartPose.ZERO);
        // wet strands hanging across the face, over the outer edge of each eye
        head.addOrReplaceChild("strand_l",
                CubeListBuilder.create().texOffs(60, 0).addBox(2.6f, -8, -4.95f, 1, 7, 1), PartPose.rotation(0, 0, -0.06f));
        head.addOrReplaceChild("strand_r",
                CubeListBuilder.create().texOffs(60, 8).addBox(-3.4f, -8, -4.95f, 1, 6, 1), PartPose.rotation(0, 0, 0.08f));

        // bird legs: short thigh into the body, long scaly shin, taloned foot
        for (int side = 0; side < 2; side++) {
            float x = side == 0 ? -LEG_X : LEG_X;
            PartDefinition thigh = root.addOrReplaceChild(side == 0 ? "thigh_r" : "thigh_l",
                    CubeListBuilder.create().texOffs(40 + side * 8, 34).addBox(-1, -1, -1, 2, 4, 2), PartPose.offset(x, HIP_Y, 0.5f));
            PartDefinition shin = thigh.addOrReplaceChild("shin",
                    CubeListBuilder.create().texOffs(40 + side * 8, 41).addBox(-1, 0, -1, 2, 7, 2), PartPose.offset(0, 3, 0));
            PartDefinition foot = shin.addOrReplaceChild("foot", CubeListBuilder.create(), PartPose.offset(0, 6, 0));
            float[] spread = {-0.45f, 0, 0.45f};
            for (int t = 0; t < 3; t++) {
                PartDefinition toe = foot.addOrReplaceChild("toe" + t,
                        CubeListBuilder.create().texOffs(t * 10, 50).addBox(-0.5f, 0, -4, 1, 1, 4), PartPose.rotation(0, spread[t], 0));
                toe.addOrReplaceChild("talon",
                        CubeListBuilder.create().texOffs(36, 50).addBox(-0.5f, -0.1f, -6, 1, 1, 2), PartPose.rotation(0.3f, 0, 0));
            }
            foot.addOrReplaceChild("toe_back",
                    CubeListBuilder.create().texOffs(30, 50).addBox(-0.5f, 0, 0, 1, 1, 2), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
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
        float sin = Mth.sin(lean), cos = Mth.cos(lean);
        head.y = HIP_Y - (BODY_H + 1.5f) * cos + reach * 0.15f;
        head.z = -(BODY_H + 1.5f) * sin - 1.5f - reach;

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
        head.xRot = headPitch + tw * 0.15f + nod * 0.5f;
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
