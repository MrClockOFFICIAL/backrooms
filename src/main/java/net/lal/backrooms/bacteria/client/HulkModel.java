package net.lal.backrooms.bacteria.client;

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
 * Bacteria Hulk: a huge, hunched, swollen mass knuckle-walking on two massive clawed
 * forelimbs and two thick hind legs, with growths heaped on its back and a split,
 * sagging maw hung with tendrils. It lumbers, rolling its weight from side to side,
 * and slams both forelimbs down when it attacks.
 */
public class HulkModel extends EntityModel<BacteriaRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria_hulk"), "main");

    private final ModelPart body, maw, armL, armR, foreL, foreR, legL, legR, shinL, shinR;
    private final ModelPart[] tendrils = new ModelPart[3];

    public HulkModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        maw = body.getChild("maw");
        for (int i = 0; i < 3; i++) tendrils[i] = maw.getChild("tendril" + i);
        armL = root.getChild("arm_l");
        armR = root.getChild("arm_r");
        foreL = armL.getChild("fore");
        foreR = armR.getChild("fore");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
        shinL = legL.getChild("shin");
        shinR = legR.getChild("shin");
    }

    private static CubeListBuilder cube(float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // the mass, hunched forward; pivot at the hips
        PartDefinition body = root.addOrReplaceChild("body", cube(-8, -18, -9, 16, 18, 14), PartPose.offsetAndRotation(0, 0, 4, 0.35f, 0, 0));
        body.addOrReplaceChild("hump", cube(-5.5f, -3.5f, -5, 11, 7, 10), PartPose.offsetAndRotation(-0.5f, -20.5f, 0, 0.1f, 0.2f, 0.08f));
        // growths heaped on the hump, each turned about its own centre so it stays embedded
        body.addOrReplaceChild("growth_a", cube(-2.5f, -2.5f, -2.5f, 5, 5, 5), PartPose.offsetAndRotation(-4, -23.5f, 0, 0.3f, 0.5f, -0.2f));
        body.addOrReplaceChild("growth_b", cube(-2, -3, -2, 4, 6, 4), PartPose.offsetAndRotation(3, -23, 1.5f, -0.2f, 0.1f, 0.35f));
        body.addOrReplaceChild("growth_c", cube(-3, -2, -2, 6, 4, 4), PartPose.offsetAndRotation(0.5f, -20, 5, 0.5f, 0, 0));
        body.addOrReplaceChild("flank_l", cube(-1.5f, -5, -4.5f, 3, 10, 9), PartPose.offsetAndRotation(-8.5f, -9, -1.5f, 0, 0, 0.12f));
        body.addOrReplaceChild("flank_r", cube(-1.5f, -4.5f, -4, 3, 9, 8), PartPose.offsetAndRotation(8.5f, -8.5f, -1, 0, 0, -0.1f));
        // the maw at the front: a heavy, split lower lump with tendrils
        PartDefinition maw = body.addOrReplaceChild("maw", cube(-5, 0, -4, 10, 5, 5), PartPose.offsetAndRotation(0, -9, -9, 0.25f, 0, 0));
        maw.addOrReplaceChild("upper_lip", cube(-5.5f, -3, -4.5f, 11, 3, 5), PartPose.ZERO);
        for (int i = 0; i < 3; i++)
            maw.addOrReplaceChild("tendril" + i, cube(-0.4f, 0, -0.4f, 0.8f, 8 + i * 2, 0.8f), PartPose.offset(-3 + i * 3, 5, -2));
        // forelimbs: shoulder high and forward, knuckles on the floor
        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "arm_l" : "arm_r";
            PartDefinition arm = root.addOrReplaceChild(n, cube(-2.5f, -1, -2.5f, 5, 17, 5), PartPose.offsetAndRotation(side * 10, -12, -6, -0.15f, 0, side * -0.12f));
            PartDefinition fore = arm.addOrReplaceChild("fore", cube(-2, 0, -2, 4, 19, 4), PartPose.offsetAndRotation(0, 16, 0, 0.05f, 0, side * 0.12f));
            PartDefinition fist = fore.addOrReplaceChild("fist", cube(-3, 0, -3.5f, 6, 3, 6), PartPose.offset(0, 18, 0));
            for (int c = 0; c < 3; c++)
                fist.addOrReplaceChild("claw" + c, cube(-0.5f, 0, -3, 1, 1, 3), PartPose.offsetAndRotation(-2 + c * 2, 2, -3.5f, 0.3f, 0, 0));
        }
        // hind legs
        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "leg_l" : "leg_r";
            PartDefinition leg = root.addOrReplaceChild(n, cube(-3, 0, -3, 6, 13, 6), PartPose.offset(side * 6, -2, 6));
            PartDefinition shin = leg.addOrReplaceChild("shin", cube(-2.5f, 0, -2.5f, 5, 13, 5), PartPose.offset(0, 13, 0));
            shin.addOrReplaceChild("foot", cube(-3, 11, -5, 6, 2, 7), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BacteriaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        float rate = 0.35f;
        float a = Mth.sin(walk * rate) * 0.45f * speed, b = -a;
        // left arm with right leg, and the other way round
        armL.xRot += a;
        legR.xRot += a * 0.8f;
        armR.xRot += b;
        legL.xRot += b * 0.8f;
        shinL.xRot = Math.max(0, -b) * 0.6f;
        shinR.xRot = Math.max(0, -a) * 0.6f;
        foreL.xRot += Math.max(0, a) * 0.3f;
        foreR.xRot += Math.max(0, b) * 0.3f;
        body.zRot = Mth.sin(walk * rate) * 0.07f * speed;                    // rolling its weight
        body.y = Math.abs(Mth.sin(walk * rate)) * 1.2f * speed;
        float breathe = 1 + Mth.sin(t * (s.hunting ? 0.35f : 0.1f)) * (s.hunting ? 0.04f : 0.02f);
        body.xScale = breathe;
        body.zScale = breathe;
        maw.xRot += (s.hunting ? 0.25f : 0.08f) + Mth.sin(t * 0.12f) * 0.06f;   // hangs open when hunting
        for (int i = 0; i < 3; i++) {
            tendrils[i].xRot = Mth.sin(t * 0.09f + i * 1.3f) * 0.18f + Mth.sin(walk * rate) * 0.2f * speed;
            tendrils[i].zRot = Mth.sin(t * 0.07f + i) * 0.12f;
        }
        if (s.attack > 0) {
            float k = Mth.sin(s.attack * Mth.PI);
            // both forelimbs rise and slam
            armL.xRot -= 2.0f * k;
            armR.xRot -= 2.0f * k;
            foreL.xRot -= 0.6f * k;
            foreR.xRot -= 0.6f * k;
            body.xRot += -0.25f * k;
        }
    }
}
