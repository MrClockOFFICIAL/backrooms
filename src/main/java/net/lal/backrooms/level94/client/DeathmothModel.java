package net.lal.backrooms.level94.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A Male Deathmoth: a thick furry body with a pale ruff, big dark eyes, feathery antennae and four wings with an eye on each, beating slowly. */
public class DeathmothModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "deathmoth"), "main");

    private final ModelPart body, head, tail, antR, antL, foreR, foreL, hindR, hindL;

    public DeathmothModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        tail = body.getChild("tail");
        antR = head.getChild("ant_r");
        antL = head.getChild("ant_l");
        foreR = body.getChild("fore_r");
        foreL = body.getChild("fore_l");
        hindR = body.getChild("hind_r");
        hindL = body.getChild("hind_l");
    }

    public static LayerDefinition createLayer() {
        return MotionShapes.deathmoth();
    }

    @Override
    public void setupAnim(LivingEntityRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks * 0.55f;                                         // slow and heavy
        beat(foreR, foreL, "fore", t, 0.75f);
        beat(hindR, hindL, "hind", t - 0.5f, 0.6f);                             // (the hind pair a little behind)
        body.y += Mth.cos(t) * 0.9f;
        tail.xRot += Mth.cos(t - 0.6f) * 0.08f;
        head.xRot = s.xRot * Mth.DEG_TO_RAD * 0.5f;
        antR.xRot += Mth.sin(s.ageInTicks * 0.13f) * 0.1f;
        antL.xRot += Mth.sin(s.ageInTicks * 0.13f + 1) * 0.1f;
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }

    private static void beat(ModelPart r, ModelPart l, String name, float t, float most) {
        float flap = Mth.sin(t) * most, bend = Mth.sin(t - 0.9f) * 0.45f;       // the tips trail
        r.zRot = flap;
        l.zRot = -flap;
        r.getChild(name + "_r_tip").zRot = bend;
        l.getChild(name + "_l_tip").zRot = -bend;
    }
}
