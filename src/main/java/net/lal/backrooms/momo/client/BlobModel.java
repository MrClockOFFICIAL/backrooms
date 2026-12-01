package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.SlimeBlobEntity;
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
 * The blob: a wide, low, lumpy spread of glistening white and grey slime, two and a half
 * blocks across and only half a block high, that
 * swells on every heartbeat: a big beat, then a smaller one just after (lub-dub), the lumps
 * on it throbbing a moment behind.
 */
public class BlobModel extends EntityModel<BlobRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "slime_blob"), "main");

    /** The main masses: x, y, z, turn, and the box (from x, y, z; size x, y, z). Off-centre and turned, so it's a spreading heap. */
    private static final float[][] MASSES = {
            {0, 0, 0, 0.12f, -16, -3, -15, 32, 3, 30},
            {-1.5f, 0, 1, -0.3f, -12, -5.5f, -11, 23, 4, 21},
            {2, 0, -1.5f, 0.55f, -7, -7.5f, -6, 13, 3, 12}};
    /** Lumps bulging out of it: x, y, z of the middle, and size. */
    private static final float[][] LUMPS = {
            {-16, -1.5f, -5, 1.1f}, {15, -1.5f, 4, 1.05f}, {-4, -1.5f, 15, 1.0f}, {6, -1.5f, -15, 1.0f}, {-12, -3.5f, 9, 0.9f}, {11, -3.5f, -9, 0.9f},
            {13, -1.5f, 12, 0.85f}, {-13, -1.5f, -12, 0.85f}, {2, -6.5f, 5, 0.75f}, {-6, -6, -5, 0.7f}, {0, -3.5f, -13, 0.8f}, {-2, -3.5f, 13, 0.8f}};

    private final ModelPart heart;
    private final ModelPart[] masses = new ModelPart[MASSES.length];
    private final ModelPart[] lumps = new ModelPart[LUMPS.length];

    public BlobModel(ModelPart root) {
        super(root);
        heart = root.getChild("heart");
        for (int i = 0; i < masses.length; i++) masses[i] = heart.getChild("mass" + i);
        for (int i = 0; i < lumps.length; i++) lumps[i] = heart.getChild("lump" + i);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition heart = mesh.getRoot().addOrReplaceChild("heart", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        int[][] uv = {{0, 0}, {0, 34}, {0, 60}};
        for (int i = 0; i < MASSES.length; i++) {
            float[] m = MASSES[i];
            heart.addOrReplaceChild("mass" + i, CubeListBuilder.create().texOffs(uv[i][0], uv[i][1]).addBox(m[4], m[5], m[6], m[7], m[8], m[9]),
                    PartPose.offsetAndRotation(m[0], m[1], m[2], 0, m[3], 0));
        }
        for (int i = 0; i < LUMPS.length; i++) {
            float[] l = LUMPS[i];
            heart.addOrReplaceChild("lump" + i, CubeListBuilder.create().texOffs(52, 60).addBox(-3.5f, -2, -3.5f, 7, 4, 7),
                    PartPose.offsetAndRotation(l[0], l[1], l[2], (i % 3 - 1) * 0.25f, i * 0.9f, (i % 2 == 0 ? 0.2f : -0.15f)));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** The beat, 0 to 1: a big swell, then a smaller one straight after. */
    public static float beat(float age) {
        float p = (age % SlimeBlobEntity.BEAT) / SlimeBlobEntity.BEAT;
        if (p < 0.14f) return Mth.sin(Mth.PI * p / 0.14f);
        if (p > 0.2f && p < 0.32f) return 0.65f * Mth.sin(Mth.PI * (p - 0.2f) / 0.12f);
        return 0;
    }

    @Override
    public void setupAnim(BlobRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float g = Math.max(0.04f, s.grown);
        float a = s.grown >= 1 ? beat(s.ageInTicks) : 0.15f * Mth.sin(s.ageInTicks * 0.3f);    // growing: a slow quiver instead
        heart.xScale = heart.zScale = g * (1 + 0.09f * a);
        heart.yScale = g * (1 + 0.14f * a) * (0.98f + 0.02f * Mth.sin(s.ageInTicks * 0.05f));
        for (int i = 0; i < masses.length; i++) {
            float b = s.grown >= 1 ? beat(s.ageInTicks - i * 0.6f) : 0;
            masses[i].xScale = masses[i].zScale = 1 + 0.04f * b;
            masses[i].yScale = 1 + 0.08f * b;
        }
        for (int i = 0; i < lumps.length; i++) {
            float b = s.grown >= 1 ? beat(s.ageInTicks - 1.5f - i * 0.3f) : 0;
            float k = LUMPS[i][3] * (1 + 0.22f * b);
            lumps[i].xScale = lumps[i].yScale = lumps[i].zScale = k;
        }
    }
}
