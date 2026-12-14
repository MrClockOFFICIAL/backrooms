package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.ai.MomoState;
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
 * A momoling: a chunky little Momo, 24 model pixels (1.5 blocks before scaling) tall. A big
 * square head with black hair over the top and hanging down the sides past the chin, round
 * bulging eyes, a little nose and a wide smile; a short neck; a boxy body with no arms; and
 * two chunky scaly bird legs with three toes forward and one back.
 *
 * <p>Calm, it toddles about with a bouncy waddle, its head tilting curiously this way and that.
 * Angry, it leans in, head down, and its stubby legs go as fast as they can (which isn't very).
 */
public class MomolingModel extends EntityModel<MomoRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momoling"), "main");

    private final ModelPart body, head, legR, legL;

    public MomolingModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = root.getChild("head");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // the body, pivoting at the hips (y 16), up to the shoulders (y 9)
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(30, 0).addBox(-3.5f, -7, -3, 7, 7, 6), PartPose.offset(0, 16, 0));
        body.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(56, 30).addBox(-1, -2.7f, -1, 2, 3.4f, 2), PartPose.offsetAndRotation(0, -7, -0.5f, 0.12f, 0, 0.06f));   // a long, thin neck
        // vestigial wings folded against the sides, not alike: one long and loose, one short and stuck out
        body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(22, 54).addBox(-0.5f, 0, -1.5f, 1, 6, 3),
                PartPose.offsetAndRotation(3.9f, -6.3f, 0.2f, 0.1f, 0, -0.25f));
        body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(22, 54).addBox(-0.5f, 0, -1.5f, 1, 3.6f, 3),
                PartPose.offsetAndRotation(-3.9f, -6.1f, 0.2f, -0.2f, 0.2f, 0.7f));
        body.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(30, 0).addBox(-3, -3, -3.4f, 6, 4, 1.4f, new CubeDeformation(0.25f)),
                PartPose.offsetAndRotation(0.3f, -1, 0, 0, 0, 0.08f));

        // the head, pivoting on the neck (y 9)
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -3.5f, 8, 8, 7), PartPose.offset(0, 7, -0.5f));
        head.addOrReplaceChild("eye_l",
                CubeListBuilder.create().texOffs(36, 30).addBox(0.4f, -7f, -4.5f, 3, 3, 1, new CubeDeformation(0.55f)), PartPose.ZERO);
        head.addOrReplaceChild("eye_r",
                CubeListBuilder.create().texOffs(44, 30).addBox(-3.7f, -6.2f, -4.5f, 3, 3, 1, new CubeDeformation(0.1f)), PartPose.ZERO);
        // the grin: a wide wet slab of lips, wider than the face, and a string of drool from one corner
        head.addOrReplaceChild("mouth", CubeListBuilder.create().texOffs(0, 54).addBox(-4.5f, -3.4f, -4.3f, 9, 2, 1),
                PartPose.rotation(0, 0, 0.04f));
        head.addOrReplaceChild("drool", CubeListBuilder.create().texOffs(40, 48).addBox(-0.3f, 0, -0.3f, 0.6f, 4, 0.6f), PartPose.offset(2.9f, -1.6f, -4f));
        head.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(52, 30).addBox(-0.5f, -4, -4.3f, 1, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("hair_top",
                CubeListBuilder.create().texOffs(0, 15).addBox(-4.5f, -9, -4, 9, 2, 9), PartPose.ZERO);
        // layered bangs and long uneven strands over the face, as on Momo
        head.addOrReplaceChild("bangs", CubeListBuilder.create().texOffs(36, 28).addBox(-4.2f, -8.8f, -4.15f, 8.4f, 2.2f, 0.4f), PartPose.ZERO);
        head.addOrReplaceChild("bangs2", CubeListBuilder.create().texOffs(36, 28).addBox(-3.6f, -8.2f, -4.45f, 3.2f, 2.6f, 0.3f), PartPose.rotation(0, 0, -0.06f));
        head.addOrReplaceChild("bangs3", CubeListBuilder.create().texOffs(36, 28).addBox(0.6f, -8.2f, -4.45f, 3f, 1.9f, 0.3f), PartPose.rotation(0, 0, 0.08f));
        head.addOrReplaceChild("strand_l", CubeListBuilder.create().texOffs(36, 28).addBox(-0.2f, 0, -0.2f, 0.4f, 9f, 0.4f), PartPose.offsetAndRotation(3.6f, -8f, -4.2f, 0, 0, -0.04f));
        head.addOrReplaceChild("strand_r", CubeListBuilder.create().texOffs(36, 28).addBox(-0.2f, 0, -0.2f, 0.4f, 6f, 0.4f), PartPose.offsetAndRotation(-3.6f, -8f, -4.2f, 0, 0, 0.05f));
        head.addOrReplaceChild("fringe",
                CubeListBuilder.create().texOffs(36, 28).addBox(-4, -7.6f, -3.9f, 8, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("hair_back",
                CubeListBuilder.create().texOffs(36, 15).addBox(-4.5f, -8, 3.4f, 9, 11, 2), PartPose.ZERO);
        head.addOrReplaceChild("hair_left",
                CubeListBuilder.create().texOffs(0, 28).addBox(3.9f, -8, -4, 1, 12, 8), PartPose.ZERO);
        head.addOrReplaceChild("hair_right",
                CubeListBuilder.create().texOffs(18, 28).addBox(-4.9f, -8, -4, 1, 12, 8), PartPose.ZERO);

        // chunky scaly legs from the hips (y 16) to the ankles (y 23), feet on the ground (y 24)
        for (int side = 0; side < 2; side++) {
            PartDefinition leg = root.addOrReplaceChild(side == 0 ? "leg_r" : "leg_l",
                    CubeListBuilder.create().texOffs(36 + side * 8, 34).addBox(-1, 0, -1, 2, 7, 2),
                    PartPose.offset(side == 0 ? -1.8f : 1.8f, 16, 0.3f));
            PartDefinition foot = leg.addOrReplaceChild("foot", CubeListBuilder.create(), PartPose.offset(0, 7, 0));
            float[] spread = {-0.4f, 0, 0.4f};
            for (int t = 0; t < 3; t++) {
                PartDefinition toe = foot.addOrReplaceChild("toe" + t,
                        CubeListBuilder.create().texOffs(t * 8, 48).addBox(-0.5f, 0, -3, 1, 1, 3), PartPose.rotation(0, spread[t], 0));
                PartDefinition tip = toe.addOrReplaceChild("tip",
                        CubeListBuilder.create().texOffs(t * 8, 48).addBox(-0.4f, 0, -2.4f, 0.8f, 0.8f, 2.4f), PartPose.offsetAndRotation(0, 0.1f, -3, 0.5f, 0, 0));
                tip.addOrReplaceChild("talon",
                        CubeListBuilder.create().texOffs(32, 48).addBox(-0.5f, 0.2f, -3f, 1, 1, 1), PartPose.offsetAndRotation(0, 0, -0.2f, 0.4f, 0, 0));
            }
            foot.addOrReplaceChild("toe_back",
                    CubeListBuilder.create().texOffs(24, 48).addBox(-0.5f, 0, 0.5f, 1, 1, 2), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(MomoRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        boolean angry = s.momoState == MomoState.HUNTING;
        float phase = s.seed * 1.7f;

        // the waddle: legs swing, the body rocks side to side and bobs a little on every step
        float rate = angry ? 1.3f : 0.9f;
        float swing = Mth.sin(walk * rate) * 0.9f * speed;
        legR.xRot = swing;
        legL.xRot = -swing;
        float rock = Mth.sin(walk * rate) * 0.14f * speed;
        float bob = Math.abs(Mth.cos(walk * rate)) * 0.8f * speed;
        float breathe = Mth.sin(t * 0.12f + phase) * 0.15f;

        float lean = angry ? 0.35f : 0.06f;
        body.xRot = lean;
        body.zRot = rock;
        body.y -= bob;
        // the head sits on the shoulders, which move forward and down as the body leans
        float shoulderDrop = 9 * (1 - Mth.cos(lean)), shoulderFwd = 9 * Mth.sin(lean);
        head.y += shoulderDrop - bob + breathe;
        head.z -= shoulderFwd;

        // looking about: follows where it's facing, with a curious tilt that comes and goes
        head.yRot = s.yRot * Mth.DEG_TO_RAD;
        head.xRot = s.xRot * Mth.DEG_TO_RAD + (angry ? 0.25f : 0);
        float curious = Mth.sin(t * 0.045f + phase);
        head.zRot = (angry ? Mth.sin(t * 1.9f) * 0.12f : curious * curious * curious * 0.4f) + rock * 0.6f;

        // a bite: a quick nod forward
        if (s.attack > 0) head.xRot += Mth.sin(s.attack * Mth.PI) * 0.6f;
    }
}
