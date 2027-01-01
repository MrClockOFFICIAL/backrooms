package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The Animated King: a robe down to the floor, an ermine collar, a crown a little too big for him, and a smile that never moves. */
public class KingModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "animated_king"), "main");

    private final ModelPart head, cape, armR, armL;

    public KingModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        cape = root.getChild("cape");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
    }

    public static LayerDefinition createLayer() {
        return MotionShapes.animated_king();
    }

    @Override
    public void setupAnim(LivingEntityRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks * 0.16f;                                         // he bobs, as if to a tune
        head.yRot = s.yRot * Mth.DEG_TO_RAD;
        head.xRot = s.xRot * Mth.DEG_TO_RAD;
        head.zRot = Mth.sin(t) * 0.09f;
        head.y += Math.abs(Mth.sin(t)) * -0.6f;
        cape.xRot += Mth.sin(t * 0.5f) * 0.03f;
        armR.xRot = -0.35f + Mth.sin(t * 2) * 0.04f;                            // the sceptre, upright
        armR.zRot = 0.18f;
        armL.xRot = -0.2f;
        armL.zRot = -0.55f + Mth.sin(t) * 0.12f;
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }
}
