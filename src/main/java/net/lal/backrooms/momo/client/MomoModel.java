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
 * Momo's body: 24 model pixels (1.5 blocks) tall, gaunt, with arms that hang to her
 * knees and long black hair falling over her face. All animation is procedural and
 * driven by her synced state:
 * <ul>
 *   <li>always: head tracks the player with an unnatural tilt, plus rare sudden twitches</li>
 *   <li>observing / frozen: perfectly rigid</li>
 *   <li>stalking: hunched, slow creeping walk, arms dangling</li>
 *   <li>hunting: lurching forward lean, long fast strides, arms reaching out</li>
 *   <li>vanishing: the head snaps back</li>
 *   <li>attacking: both arms swipe down</li>
 * </ul>
 */
public class MomoModel extends EntityModel<MomoRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo"), "main");

    private static final float HIP_Y = 15, NECK = 8, SHOULDER = 7;

    private final ModelPart body, head, armR, armL, legR, legL;

    public MomoModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = root.getChild("head");
        armR = root.getChild("arm_r");
        armL = root.getChild("arm_l");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // torso rises from the hips so leaning pivots naturally
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 31).addBox(-3, -8, -1.5f, 6, 8, 3), PartPose.offset(0, HIP_Y, 0));
        body.addOrReplaceChild("skirt",
                CubeListBuilder.create().texOffs(18, 31).addBox(-3.5f, -1, -2, 7, 5, 4), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3, -7, -3, 6, 7, 6), PartPose.offset(0, HIP_Y - NECK, 0));
        head.addOrReplaceChild("hair_top",
                CubeListBuilder.create().texOffs(24, 0).addBox(-3.5f, -7.5f, -3.5f, 7, 2, 7), PartPose.ZERO);
        head.addOrReplaceChild("hair_back",
                CubeListBuilder.create().texOffs(0, 14).addBox(-3.5f, -6, 3, 7, 13, 2), PartPose.ZERO);
        head.addOrReplaceChild("hair_left",
                CubeListBuilder.create().texOffs(18, 14).addBox(3, -6, -3, 1, 10, 6), PartPose.ZERO);
        head.addOrReplaceChild("hair_right",
                CubeListBuilder.create().texOffs(32, 14).addBox(-4, -6, -3, 1, 10, 6), PartPose.ZERO);
        head.addOrReplaceChild("fringe_left",
                CubeListBuilder.create().texOffs(46, 14).addBox(0.6f, -6, -3.6f, 1, 8, 1), PartPose.ZERO);
        head.addOrReplaceChild("fringe_right",
                CubeListBuilder.create().texOffs(50, 14).addBox(-2.2f, -6, -3.6f, 1, 7, 1), PartPose.ZERO);
        root.addOrReplaceChild("arm_r",
                CubeListBuilder.create().texOffs(40, 31).addBox(-1, -1, -1, 2, 15, 2), PartPose.offset(-4, HIP_Y - SHOULDER, 0));
        root.addOrReplaceChild("arm_l",
                CubeListBuilder.create().texOffs(48, 31).addBox(-1, -1, -1, 2, 15, 2), PartPose.offset(4, HIP_Y - SHOULDER, 0));
        root.addOrReplaceChild("leg_r",
                CubeListBuilder.create().texOffs(0, 48).addBox(-1, 0, -1, 2, 9, 2), PartPose.offset(-1.3f, HIP_Y, 0));
        root.addOrReplaceChild("leg_l",
                CubeListBuilder.create().texOffs(8, 48).addBox(-1, 0, -1, 2, 9, 2), PartPose.offset(1.3f, HIP_Y, 0));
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

        float lean;
        float headPitch = s.xRot * Mth.DEG_TO_RAD, headYaw = s.yRot * Mth.DEG_TO_RAD;
        float tilt = 0.22f, armX = 0.04f, armSpread = 0.05f, legAmp = 0.6f, legRate = 0.6f;
        switch (s.momoState) {
            case STALKING -> { lean = 0.32f; armX = 0.18f; }
            case HUNTING -> {
                lean = 0.55f;
                armX = -1.3f + Mth.sin(t * 0.9f) * 0.12f;
                armSpread = 0.28f;
                legAmp = 1.3f;
                legRate = 0.9f;
                headYaw += Mth.sin(t * 2.3f) * 0.08f;
                tilt = 0.1f;
            }
            case VANISHING -> { lean = 0.05f; headPitch = -0.95f; armSpread = 0.4f; }
            default -> lean = 0.04f;
        }

        // torso leans from the hips; head and shoulders ride on top of it
        body.xRot = lean;
        float sin = Mth.sin(lean), cos = Mth.cos(lean);
        head.y = HIP_Y - NECK * cos;
        head.z = -NECK * sin;
        armR.y = armL.y = HIP_Y - SHOULDER * cos;
        armR.z = armL.z = -SHOULDER * sin;

        float tw = twitch(t, s.seed, 113);
        head.xRot = headPitch - lean * 0.9f;    // keep looking at you while hunched over
        head.yRot = headYaw + tw * 0.35f;
        head.zRot = tilt + tw * 0.7f;

        // arms: dangle, sway a little with the walk, or reach
        float swing = Mth.cos(walk * legRate + Mth.PI) * 0.35f * speed;
        armR.xRot = armX + swing - lean * 0.6f;
        armL.xRot = armX - swing - lean * 0.6f;
        armR.zRot = armSpread;
        armL.zRot = -armSpread;
        if (s.momoState == MomoState.STALKING && !rigid) {
            armR.zRot += Mth.sin(t * 0.05f) * 0.04f;
            armL.zRot -= Mth.sin(t * 0.05f + 1) * 0.04f;
        }
        if (s.attack > 0) {
            float a = Mth.sin(s.attack * Mth.PI);
            armR.xRot = -2.3f + a * 1.6f;
            armL.xRot = -2.1f + a * 1.6f;
        }

        // legs
        legR.xRot = Mth.cos(walk * legRate) * legAmp * speed;
        legL.xRot = Mth.cos(walk * legRate + Mth.PI) * legAmp * speed;
    }
}
