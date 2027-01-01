package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * A momoling: Momo's own model (see {@link MomoParts}: layered rounded head, long neck, plucked-bird body
 * with stub wings, bird legs and claws) made smaller, chubbier and softer: a bigger, rounder head, a plump
 * body, short thick legs, flat round eyes that do not pop out, and a softened texture.
 *
 * <p>Calm, it toddles about with a bouncy waddle, its head tilting curiously. Angry, it leans in, head down,
 * and its stubby legs go as fast as they can (which isn't very).
 */
public class MomolingModel extends EntityModel<MomoRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momoling"), "main");

    private static final float DROP = 4.5f;      // the legs are short, so the whole body sits lower

    private final ModelPart body, neck, head, eyeL, eyeR, wingL, wingR, thighR, thighL, shinR, shinL, footR, footL;

    public MomolingModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        eyeL = head.getChild("eye_l");
        eyeR = head.getChild("eye_r");
        wingL = body.getChild("wing_l");
        wingR = body.getChild("wing_r");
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

    @Override
    public void setupAnim(MomoRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        boolean angry = s.momoState == MomoState.HUNTING;
        float phase = s.seed * 1.7f;

        // chubby: a plump body, thick short legs (feet stay a little wider), a big round head
        body.xScale = 1.5f; body.zScale = 1.45f; body.yScale = 1.1f;
        head.xScale = 1.3f; head.yScale = 1.2f; head.zScale = 1.25f;
        for (ModelPart leg : new ModelPart[]{thighR, thighL}) { leg.xScale = 1.7f; leg.zScale = 1.7f; leg.yScale = 0.72f; }
        wingL.xScale = wingR.xScale = 1.5f;
        // flat, round eyes: the layers squashed back against the face so they don't pop out
        for (ModelPart e : new ModelPart[]{eyeL, eyeR}) { e.zScale = 0.35f; e.z = -2.5f; }
        body.y += DROP;
        thighR.y += DROP;
        thighL.y += DROP;

        float rate = angry ? 1.3f : 0.9f;
        float swing = Mth.sin(walk * rate) * 0.9f * speed;
        thighR.xRot = -0.25f + swing;
        thighL.xRot = -0.25f - swing;
        shinR.xRot = 0.25f - Math.max(0, Mth.sin(walk * rate)) * 0.6f * speed;
        shinL.xRot = 0.25f - Math.max(0, -Mth.sin(walk * rate)) * 0.6f * speed;
        footR.xRot = -thighR.xRot - shinR.xRot;
        footL.xRot = -thighL.xRot - shinL.xRot;
        float rock = Mth.sin(walk * rate) * 0.14f * speed;
        float bob = Math.abs(Mth.cos(walk * rate)) * 0.8f * speed;
        body.y -= bob;
        body.zRot = rock;
        float lean = angry ? 0.4f : 0.12f;
        body.xRot = lean;
        neck.xRot = -0.35f + (angry ? 0.25f : 0);
        float breathe = Mth.sin(t * 0.12f + phase) * 0.15f;
        neck.y += breathe;

        // looking about, with a curious tilt that comes and goes
        float carry = lean + neck.xRot;
        head.yRot = s.yRot * Mth.DEG_TO_RAD;
        head.xRot = s.xRot * Mth.DEG_TO_RAD - carry + (angry ? 0.25f : 0);
        float curious = Mth.sin(t * 0.045f + phase);
        head.zRot = (angry ? Mth.sin(t * 1.9f) * 0.12f : curious * curious * curious * 0.4f) + rock * 0.6f;
        wingL.zRot = -0.25f - (angry ? 0.2f + Mth.sin(t * 2.3f) * 0.1f : 0);
        wingR.zRot = 0.25f + (angry ? 0.2f + Mth.sin(t * 2.3f) * 0.1f : 0);
        if (s.attack > 0) head.xRot += Mth.sin(s.attack * Mth.PI) * 0.6f;
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }
}
