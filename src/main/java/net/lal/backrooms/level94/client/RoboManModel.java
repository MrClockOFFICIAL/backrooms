package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A Robo-Man: a tin wind-up guard, riveted and rusting. Walks in stiff ticks, the key in its back turning, and raises its right claw to warn. */
public class RoboManModel extends EntityModel<RoboManRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "robo_man"), "main");

    private final ModelPart head, body, key, armR, armL, legR, legL;

    public RoboManModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        body = root.getChild("body");
        key = body.getChild("key");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
    }

    public static LayerDefinition createLayer() {
        return MotionShapes.robo_man();
    }

    /** Moves in little jerks, as clockwork does. */
    private static float ticked(float a) {
        float step = 0.16f, k = Mth.floor(a / step), f = a / step - k;
        return (k + Math.min(1, f * 2.5f)) * step;
    }

    @Override
    public void setupAnim(RoboManRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        head.yRot = ticked(s.yRot * Mth.DEG_TO_RAD);
        head.xRot = s.xRot * Mth.DEG_TO_RAD * 0.6f;
        float w = s.walkAnimationPos * 0.6662f, k = Math.min(1f, s.walkAnimationSpeed * 1.5f);
        legR.xRot = ticked(Mth.cos(w) * 0.8f * k);
        legL.xRot = -legR.xRot;
        armL.xRot = ticked(Mth.cos(w) * 0.6f * k);
        body.zRot = Mth.cos(w) * 0.04f * k;
        key.zRot = ticked(s.ageInTicks * 0.05f + s.walkAnimationPos * 0.4f);
        if (s.warning) {                                                        // the right claw up, held out at you
            armR.xRot = -1.55f + Mth.sin(s.ageInTicks * 1.7f) * 0.02f;
            armR.zRot = 0.1f;
        } else {
            armR.xRot = -armL.xRot;
        }
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }
}
