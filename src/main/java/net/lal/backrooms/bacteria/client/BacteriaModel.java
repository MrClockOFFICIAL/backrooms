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
 * The Bacteria, 48 model pixels (3 blocks) tall: a lumpy black mass with a tube and thin
 * flaps sticking up from it, sitting on a flat brim, carried on four very long, jointed,
 * tangled stilt-legs with splayed claws, and a fifth limb dangling from the middle.
 *
 * <p>Animation: diagonal leg pairs stride with a heavy bob; strands sway; flaps flutter;
 * hunting makes the body tremble; attacking whips the dangling limb forward.
 */
public class BacteriaModel extends EntityModel<BacteriaRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria"), "main");

    private static final float TOP = -14;                   // the brim sits here (feet are at 24)
    private static final float[][] HIPS = {{-5.5f, -4.5f}, {5.5f, -4.5f}, {-5.5f, 4.5f}, {5.5f, 4.5f}};

    private final ModelPart body, flapA, flapB, flapC, dangle, dangleLow;
    private final ModelPart[] upper = new ModelPart[4], mid = new ModelPart[4], low = new ModelPart[4], strands = new ModelPart[8];

    public BacteriaModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        flapA = body.getChild("flap_a");
        flapB = body.getChild("flap_b");
        flapC = body.getChild("flap_c");
        dangle = root.getChild("dangle");
        dangleLow = dangle.getChild("lower");
        for (int i = 0; i < 4; i++) {
            upper[i] = root.getChild("leg" + i);
            mid[i] = upper[i].getChild("mid");
            low[i] = mid[i].getChild("low");
            strands[i * 2] = upper[i].getChild("strand");
            strands[i * 2 + 1] = mid[i].getChild("strand");
        }
    }

    private static CubeListBuilder cube(float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // the mass on top
        PartDefinition body = root.addOrReplaceChild("body", cube(-7, -1, -6, 14, 1, 12), PartPose.offset(0, TOP, 0));   // brim
        body.addOrReplaceChild("core", cube(-4, -8, -4, 8, 7, 8), PartPose.ZERO);
        body.addOrReplaceChild("lump", cube(-3, -11, -1.5f, 5, 4, 5), PartPose.rotation(0.1f, 0.3f, 0.15f));
        body.addOrReplaceChild("tube", cube(1, -15, -3, 3, 8, 3), PartPose.rotation(-0.2f, 0, 0.12f));
        body.addOrReplaceChild("tube_lip", cube(0.5f, -16, -3.5f, 4, 1, 4), PartPose.rotation(-0.2f, 0, 0.12f));
        body.addOrReplaceChild("flap_a", cube(0, -9, -3, 1, 9, 6), PartPose.offsetAndRotation(4, -5, 0, 0, 0, 0.5f));
        body.addOrReplaceChild("flap_b", cube(-1, -8, -2.5f, 1, 8, 5), PartPose.offsetAndRotation(-4, -5, 0, 0, 0, -0.55f));
        body.addOrReplaceChild("flap_c", cube(-3, -7, 0, 6, 7, 1), PartPose.offsetAndRotation(0, -6, 3.5f, -0.45f, 0, 0));
        body.addOrReplaceChild("loop_r", cube(7, -4, -0.5f, 1, 3, 1), PartPose.ZERO);
        body.addOrReplaceChild("loop_r2", cube(5.5f, -4.5f, -0.5f, 2.5f, 1, 1), PartPose.ZERO);
        body.addOrReplaceChild("loop_l", cube(-8, -4, -0.5f, 1, 3, 1), PartPose.ZERO);
        body.addOrReplaceChild("loop_l2", cube(-8, -4.5f, -0.5f, 2.5f, 1, 1), PartPose.ZERO);
        body.addOrReplaceChild("rim_flap", cube(5, -1.5f, -7, 4, 1, 3), PartPose.rotation(0, 0, -0.25f));

        // four stilt-legs: upper, middle and lower segment, a strand twisting alongside, a splayed foot
        for (int i = 0; i < 4; i++) {
            float hx = HIPS[i][0], hz = HIPS[i][1];
            PartDefinition up = root.addOrReplaceChild("leg" + i, cube(-0.75f, 0, -0.75f, 1.5f, 14, 1.5f), PartPose.offset(hx, TOP, hz));
            up.addOrReplaceChild("strand", cube(-0.4f, 1, -0.4f, 0.8f, 12, 0.8f), PartPose.offsetAndRotation(0.9f, 0, 0.3f, 0.12f, 0, -0.1f));
            PartDefinition md = up.addOrReplaceChild("mid", cube(-0.75f, 0, -0.75f, 1.5f, 14, 1.5f), PartPose.offset(0, 14, 0));
            md.addOrReplaceChild("strand", cube(-0.4f, 0, -0.4f, 0.8f, 13, 0.8f), PartPose.offsetAndRotation(-0.8f, 1, -0.4f, -0.15f, 0, 0.14f));
            PartDefinition lo = md.addOrReplaceChild("low", cube(-0.65f, 0, -0.65f, 1.3f, 11, 1.3f), PartPose.offset(0, 14, 0));
            PartDefinition foot = lo.addOrReplaceChild("foot", CubeListBuilder.create(), PartPose.offset(0, 10.5f, 0));
            for (int t = 0; t < 3; t++)
                foot.addOrReplaceChild("toe" + t, cube(-0.4f, 0, -4, 0.8f, 0.8f, 4), PartPose.rotation(0.1f, (t - 1) * 0.55f, 0));
            foot.addOrReplaceChild("heel", cube(-0.4f, 0, 0, 0.8f, 0.8f, 2.5f), PartPose.ZERO);
        }

        // the limb that hangs from the middle and never reaches the floor
        PartDefinition dangle = root.addOrReplaceChild("dangle", cube(-0.5f, 0, -0.5f, 1, 13, 1), PartPose.offset(0.5f, TOP, 1));
        PartDefinition lower = dangle.addOrReplaceChild("lower", cube(-0.5f, 0, -0.5f, 1, 11, 1), PartPose.offset(0, 13, 0));
        PartDefinition claw = lower.addOrReplaceChild("claw", CubeListBuilder.create(), PartPose.offset(0, 11, 0));
        for (int t = 0; t < 3; t++)
            claw.addOrReplaceChild("toe" + t, cube(-0.35f, 0, -0.35f, 0.7f, 3.5f, 0.7f), PartPose.rotation((t - 1) * 0.5f, 0, 0.35f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BacteriaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks;
        float walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        float rate = s.hunting ? 0.55f : 0.4f;

        // legs splay out from the brim, then knee back in, then reach down to the floor
        for (int i = 0; i < 4; i++) {
            float sx = Math.signum(HIPS[i][0]), sz = Math.signum(HIPS[i][1]);
            float phase = (i == 0 || i == 3) ? 0 : Mth.PI;            // diagonal pairs move together
            float stride = Mth.sin(walk * rate + phase) * 0.38f * speed;
            float lift = Math.max(0, Mth.cos(walk * rate + phase)) * 0.45f * speed;
            upper[i].zRot = sx * 0.2f;
            upper[i].xRot = -sz * 0.12f + stride;
            mid[i].zRot = -sx * 0.32f;
            mid[i].xRot = sz * 0.18f - lift;
            low[i].zRot = sx * 0.13f;
            low[i].xRot = -sz * 0.06f + lift * 0.9f;
            strands[i * 2].zRot += Mth.sin(t * 0.07f + i) * 0.05f;
            strands[i * 2 + 1].xRot += Mth.sin(t * 0.06f + i * 2) * 0.06f;
        }

        // the mass bobs as it walks, flaps flutter, and it trembles while hunting
        body.y = TOP + Mth.sin(walk * rate * 2) * 0.8f * speed;
        body.zRot = Mth.sin(walk * rate) * 0.04f * speed;
        float flutter = Mth.sin(t * (s.hunting ? 0.9f : 0.12f)) * (s.hunting ? 0.22f : 0.06f);
        flapA.zRot += flutter;
        flapB.zRot -= flutter;
        flapC.xRot += flutter * 0.7f;
        if (s.hunting) {
            body.yRot = Mth.sin(t * 1.7f) * 0.06f;
            body.x = Mth.sin(t * 2.9f) * 0.25f;
        }

        // the dangling limb sways, and lashes forward when it attacks
        dangle.y = body.y;
        dangle.xRot = Mth.sin(t * 0.05f) * 0.12f + Mth.sin(walk * rate) * 0.2f * speed;
        dangle.zRot = Mth.sin(t * 0.043f + 1) * 0.1f;
        dangleLow.xRot = -0.35f + Mth.sin(t * 0.07f) * 0.15f;
        if (s.attack > 0) {
            float a = Mth.sin(s.attack * Mth.PI);
            dangle.xRot = -1.7f * a;
            dangleLow.xRot = -0.9f * a;
            body.xRot = 0.25f * a;
        }
    }
}
