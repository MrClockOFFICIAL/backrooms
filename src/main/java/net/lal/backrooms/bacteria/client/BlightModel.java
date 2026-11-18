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
 * Blighted Bacteria: a bloated, sagging sac studded with pustules, with crooked vent
 * tubes on top, carried on five uneven legs of different lengths. Tendrils drip from
 * its underside. The sac swells and shrinks like breathing, and it staggers rather
 * than walks, each leg on its own rhythm.
 */
public class BlightModel extends EntityModel<BacteriaRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria_blight"), "main");

    private static final float SAC_Y = 2;   // bottom of the sac
    /** angle around the body, outward lean of the upper leg, hip radius */
    private static final float[][] LEGS = {{0.3f, 0.65f, 5}, {1.6f, 0.5f, 5.5f}, {2.7f, 0.7f, 5}, {3.8f, 0.55f, 5.5f}, {5.1f, 0.6f, 5}};
    private final ModelPart sac, ventA, ventB;
    private final ModelPart[] upper = new ModelPart[5], lower = new ModelPart[5], drips = new ModelPart[4], hips = new ModelPart[5];

    public BlightModel(ModelPart root) {
        super(root);
        sac = root.getChild("sac");
        ventA = sac.getChild("vent_a");
        ventB = sac.getChild("vent_b");
        for (int i = 0; i < 4; i++) drips[i] = sac.getChild("drip" + i);
        for (int i = 0; i < 5; i++) {
            hips[i] = root.getChild("leg" + i);
            upper[i] = hips[i].getChild("upper");
            lower[i] = upper[i].getChild("lower");
        }
    }

    private static CubeListBuilder cube(float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition sac = root.addOrReplaceChild("sac", cube(-7, -13, -7, 14, 11, 14), PartPose.offset(0, SAC_Y, 0));
        sac.addOrReplaceChild("sag", cube(-6, -2, -5, 12, 3, 11), PartPose.rotation(0.05f, 0, 0.04f));
        sac.addOrReplaceChild("top", cube(-5, -17, -5, 10, 4, 9), PartPose.rotation(0, 0.2f, 0.05f));
        sac.addOrReplaceChild("bulge", cube(-9, -11, -3, 3, 7, 7), PartPose.rotation(0, 0, 0.1f));
        sac.addOrReplaceChild("bulge2", cube(5.5f, -9, -5, 3, 6, 6), PartPose.rotation(0, 0.2f, -0.15f));
        float[][] pus = {{-5, -14, -7.6f}, {3, -10, -7.8f}, {7.2f, -12, 2}, {-7.8f, -6, 3}, {0, -17.6f, 1}, {-3, -5, 7.2f}, {4, -15, 4.5f}};
        for (int i = 0; i < pus.length; i++)
            sac.addOrReplaceChild("pustule" + i, cube(pus[i][0] - 1.2f, pus[i][1] - 1.2f, pus[i][2] - 1.2f, 2.4f, 2.4f, 2.4f), PartPose.ZERO);
        PartDefinition va = sac.addOrReplaceChild("vent_a", cube(-1.2f, -9, -1.2f, 2.4f, 9, 2.4f), PartPose.offsetAndRotation(-2, -16, -1, 0.2f, 0, -0.3f));
        va.addOrReplaceChild("lip", cube(-1.8f, -1, -1.8f, 3.6f, 1.2f, 3.6f), PartPose.offset(0, -9, 0));
        PartDefinition vb = sac.addOrReplaceChild("vent_b", cube(-1, -6, -1, 2, 6, 2), PartPose.offsetAndRotation(3, -16, 2, -0.3f, 0, 0.4f));
        vb.addOrReplaceChild("bend", cube(-1, -1, -4, 2, 2, 4), PartPose.offset(0, -6, 0));
        for (int i = 0; i < 4; i++)
            sac.addOrReplaceChild("drip" + i, cube(-0.35f, 0, -0.35f, 0.7f, 6 + i * 2.5f, 0.7f), PartPose.offset(-3 + i * 2, 0.5f, -2 + (i % 2) * 3));
        for (int i = 0; i < 5; i++) {
            float a = LEGS[i][0], lean = LEGS[i][1], r = LEGS[i][2];
            float upLen = 11;
            float kneeY = SAC_Y - 4 + upLen * Mth.cos(lean);        // upper leg goes down and out
            float lowLean = -0.15f + (i % 2) * 0.12f;                 // lower leg comes back in a little
            float lowLen = (24 - kneeY) / Mth.cos(lowLean);
            PartDefinition hip = root.addOrReplaceChild("leg" + i, CubeListBuilder.create(),
                    PartPose.offsetAndRotation(Mth.cos(a) * r, SAC_Y - 4, -Mth.sin(a) * r, 0, a, 0));
            PartDefinition up = hip.addOrReplaceChild("upper", cube(-1, 0, -1, 2, upLen, 2), PartPose.rotation(0, 0, -lean));
            PartDefinition lo = up.addOrReplaceChild("lower", cube(-0.75f, 0, -0.75f, 1.5f, lowLen, 1.5f),
                    PartPose.offsetAndRotation(0, upLen, 0, 0, 0, lean + lowLean * -1));
            lo.addOrReplaceChild("knob", cube(-1.2f, -1.2f, -1.2f, 2.4f, 2.4f, 2.4f), PartPose.ZERO);
            lo.addOrReplaceChild("hoof", cube(-1.2f, lowLen - 1, -1.8f, 2.4f, 1.2f, 3), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BacteriaRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
        float rate = 0.45f;
        for (int i = 0; i < 5; i++) {
            float ph = i * 1.9f;                                      // every leg on its own beat: it staggers
            hips[i].yRot += Mth.sin(walk * rate + ph) * 0.3f * speed;
            float lift = Math.max(0, Mth.cos(walk * rate + ph)) * 0.3f * speed;
            upper[i].zRot += lift;
            lower[i].zRot -= lift * 1.2f;
        }
        float breathe = 1 + Mth.sin(t * (s.hunting ? 0.3f : 0.09f)) * 0.05f;
        sac.xScale = breathe;
        sac.zScale = breathe;
        sac.yScale = 2 - breathe;
        sac.y = SAC_Y + Mth.sin(walk * rate * 1.3f) * 0.9f * speed;
        sac.zRot = Mth.sin(walk * rate * 0.7f) * 0.08f * speed;          // lurching
        sac.xRot = Mth.sin(walk * rate * 0.5f + 1) * 0.05f * speed;
        ventA.xRot += Mth.sin(t * 0.07f) * 0.1f;
        ventB.zRot += Mth.sin(t * 0.09f + 1) * 0.12f;
        for (int i = 0; i < 4; i++) {
            drips[i].xRot = Mth.sin(t * 0.08f + i * 1.4f) * 0.15f + speed * 0.3f;
            drips[i].yScale = 1 + Mth.sin(t * 0.05f + i) * 0.12f;        // stretching, dripping
        }
        if (s.attack > 0) {
            float k = Mth.sin(s.attack * Mth.PI);
            // lurches forward and slaps down with its front legs
            sac.xRot += 0.4f * k;
            upper[0].zRot += 0.8f * k;
            upper[4].zRot += 0.8f * k;
        }
    }
}
