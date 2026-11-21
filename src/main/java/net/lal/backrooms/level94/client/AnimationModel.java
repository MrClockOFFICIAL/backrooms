package net.lal.backrooms.level94.client;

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
 * An Animation: a 1930s rubber-hose cartoon figure, two blocks tall. A big round head with a painted
 * face and a little bowler hat, a small body, long bendy noodle arms ending in big white gloves,
 * noodle legs in big round shoes.
 *
 * <p>It moves like a stop-motion puppet, "on twos": its pose only changes every other tick, so it
 * jerks from pose to pose. Wandering, it bounces along with a springy cartoon strut, arms swinging
 * in big loops, head tipping side to side. Chasing, it leans right in and flails both arms out at
 * you, legs a blur.
 */
public class AnimationModel extends EntityModel<AnimationRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "animation"), "main");

    private final ModelPart body, head, armR, armL, foreR, foreL, legR, legL, shinR, shinL;

    public AnimationModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = root.getChild("head");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
        foreR = armR.getChild("fore");
        foreL = armL.getChild("fore");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
        shinR = legR.getChild("shin");
        shinL = legL.getChild("shin");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32).addBox(-3, -8, -2, 6, 8, 4), PartPose.offset(0, 13, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -10, -5, 10, 10, 10), PartPose.offset(0, 5, 0));
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(40, 0).addBox(-1, -4.5f, -6.5f, 2, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(40, 4).addBox(-3, -13, -3, 6, 3, 6)
                .texOffs(0, 20).addBox(-5, -10.5f, -5, 10, 1, 10), PartPose.rotation(0, 0, -0.15f));
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? -4 : 4;
            PartDefinition arm = root.addOrReplaceChild(s == 0 ? "arm_r" : "arm_l",
                    CubeListBuilder.create().texOffs(20, 32).addBox(-1, 0, -1, 2, 6, 2), PartPose.offset(x, 6, 0));
            PartDefinition fore = arm.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(28, 32).addBox(-1, 0, -1, 2, 6, 2), PartPose.offset(0, 6, 0));
            fore.addOrReplaceChild("glove", CubeListBuilder.create().texOffs(36, 32).addBox(-2, 0, -2, 4, 4, 4)
                    .texOffs(40, 46).addBox(-2.5f, -0.5f, -2.5f, 5, 1, 5), PartPose.offset(0, 6, 0));
            float lx = s == 0 ? -1.6f : 1.6f;
            PartDefinition leg = root.addOrReplaceChild(s == 0 ? "leg_r" : "leg_l",
                    CubeListBuilder.create().texOffs(0, 46).addBox(-1, 0, -1, 2, 5, 2), PartPose.offset(lx, 13, 0));
            PartDefinition shin = leg.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(8, 46).addBox(-1, 0, -1, 2, 4, 2), PartPose.offset(0, 5, 0));
            shin.addOrReplaceChild("shoe", CubeListBuilder.create().texOffs(16, 46).addBox(-2, 0, -4.5f, 4, 2, 6), PartPose.offset(0, 4, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(AnimationRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        // on twos: the pose only moves on every other tick
        float t = Mth.floor(s.ageInTicks / 2f) * 2f;
        float walk = Mth.floor(s.walkAnimationPos * 2f) / 2f, speed = Math.min(1f, s.walkAnimationSpeed * 1.4f);
        float yaw = s.yRot * Mth.DEG_TO_RAD, pitch = s.xRot * Mth.DEG_TO_RAD;
        float bounce = Math.abs(Mth.sin(t * 0.35f + s.seed)) * 1.2f;           // the springy cartoon bob, even standing
        if (s.chasing) {
            float f = t * 1.3f;
            body.xRot = 0.45f;
            body.y += 1;
            head.y += 1.5f;
            head.z -= 2.5f;
            head.xRot = pitch * 0.5f + 0.2f;
            head.yRot = yaw * 0.6f + Mth.sin(f) * 0.12f;
            head.zRot = Mth.sin(f * 0.7f) * 0.2f;
            // both arms out at you, flailing
            armR.xRot = -2.0f + Mth.sin(f) * 0.6f;
            armL.xRot = -2.0f + Mth.sin(f + 2.2f) * 0.6f;
            armR.zRot = 0.3f + Mth.cos(f) * 0.3f;
            armL.zRot = -0.3f - Mth.cos(f + 1) * 0.3f;
            foreR.xRot = -0.5f + Mth.sin(f * 1.7f) * 0.5f;
            foreL.xRot = -0.5f + Mth.sin(f * 1.7f + 1) * 0.5f;
            float run = walk * 1.4f;
            legR.xRot = Mth.cos(run) * 1.3f * speed;
            legL.xRot = -Mth.cos(run) * 1.3f * speed;
            shinR.xRot = Math.max(0, Mth.sin(run)) * 1.4f * speed;
            shinL.xRot = Math.max(0, -Mth.sin(run)) * 1.4f * speed;
        } else {
            float y = -bounce;
            body.y += y;
            head.y += y;
            armR.y += y;
            armL.y += y;
            head.xRot = pitch * 0.6f;
            head.yRot = yaw * 0.6f;
            head.zRot = Mth.sin(t * 0.12f + s.seed) * 0.25f;                     // tipping its head side to side
            // the strut: arms swing in big loops, elbows bending like rubber hose
            float sw = walk * 0.8f;
            armR.xRot = Mth.cos(sw) * 1.1f * speed - 0.15f;
            armL.xRot = -Mth.cos(sw) * 1.1f * speed - 0.15f;
            armR.zRot = 0.35f + Mth.sin(t * 0.2f) * 0.08f;
            armL.zRot = -0.35f - Mth.sin(t * 0.2f) * 0.08f;
            foreR.xRot = -0.6f - Math.max(0, Mth.sin(sw)) * 0.8f * speed;
            foreL.xRot = -0.6f - Math.max(0, -Mth.sin(sw)) * 0.8f * speed;
            legR.xRot = Mth.cos(sw) * 0.9f * speed;
            legL.xRot = -Mth.cos(sw) * 0.9f * speed;
            shinR.xRot = Math.max(0, Mth.sin(sw)) * 1.0f * speed;
            shinL.xRot = Math.max(0, -Mth.sin(sw)) * 1.0f * speed;
        }
    }
}
