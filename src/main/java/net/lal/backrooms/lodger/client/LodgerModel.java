package net.lal.backrooms.lodger.client;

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
 * The Lodger: very thin and pale, about 1.9 blocks tall standing, with limbs of three segments (so, too many joints) and a tall narrow
 * head with a thin mouth. On the ceiling it is drawn upside down (the renderer's flip) and crawls with its arms reaching.
 * Texture layout mirrored by {@code tools/make_lodger.py}.
 */
public class LodgerModel extends EntityModel<LodgerRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lodger"), "main");

    private final ModelPart body, head;
    private final ModelPart[] arm = new ModelPart[2], fore = new ModelPart[2], hand = new ModelPart[2];
    private final ModelPart[] leg = new ModelPart[2], shin = new ModelPart[2], foot = new ModelPart[2];

    public LodgerModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            arm[i] = body.getChild("arm_" + s);
            fore[i] = arm[i].getChild("fore");
            hand[i] = fore[i].getChild("hand");
            leg[i] = root.getChild("leg_" + s);
            shin[i] = leg[i].getChild("shin");
            foot[i] = shin[i].getChild("foot");
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // ground is y 24; hips at y 12; the whole figure is about 31 px
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2, -10, -1, 4, 10, 2), PartPose.offset(0, 12, 0));
        body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(16, 0).addBox(-2, -7, -2, 4, 7, 4), PartPose.offset(0, -10, 0));
        for (int i = 0; i < 2; i++) {
            String s = i == 0 ? "r" : "l";
            float sx = i == 0 ? -1 : 1;
            PartDefinition a = body.addOrReplaceChild("arm_" + s, CubeListBuilder.create().texOffs(0, 16).addBox(-0.5f, 0, -0.5f, 1, 9, 1), PartPose.offset(sx * 2.5f, -9, 0));
            PartDefinition f = a.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(8, 16).addBox(-0.5f, 0, -0.5f, 1, 10, 1), PartPose.offset(0, 9, 0));
            f.addOrReplaceChild("hand", CubeListBuilder.create().texOffs(16, 16).addBox(-1, 0, -0.5f, 2, 5, 1), PartPose.offset(0, 10, 0));
            PartDefinition l = root.addOrReplaceChild("leg_" + s, CubeListBuilder.create().texOffs(0, 32).addBox(-0.5f, 0, -0.5f, 1, 7, 1), PartPose.offset(sx * 1, 12, 0));
            PartDefinition sh = l.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(8, 32).addBox(-0.5f, 0, -0.5f, 1, 7, 1), PartPose.offset(0, 7, 0));
            sh.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(16, 32).addBox(-0.5f, 0, -3, 1, 1, 3), PartPose.offset(0, 6.5f, 0.5f));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LodgerRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks;
        boolean up = s.mode != 2;                                          // on the ceiling: reaching and crawling
        float k = Math.min(1f, s.walkAnimationSpeed * 4f);
        for (int i = 0; i < 2; i++) {
            float sgn = i == 0 ? 1f : -1f;
            if (up) {
                float ph = t * 0.12f + (i == 0 ? 0 : Mth.PI);
                arm[i].xRot = -1.6f + Mth.sin(ph) * 0.5f * (0.4f + k);       // reaching ahead along the ceiling
                arm[i].zRot = sgn * 0.5f;
                fore[i].xRot = -0.9f + Mth.cos(ph) * 0.3f;
                hand[i].xRot = 0.5f;
                leg[i].xRot = 1.0f + Mth.sin(ph + 1.5f) * 0.4f * (0.4f + k);
                leg[i].zRot = -sgn * 0.3f;
                shin[i].xRot = -1.2f;
                foot[i].xRot = 0.4f;
                head.xRot = -0.4f + Mth.sin(t * 0.05f) * 0.1f;
                head.zRot = Mth.sin(t * 0.07f) * 0.25f;                       // it tilts its head, slowly
            } else {                                                          // dropped on its feet and grabbing
                arm[i].xRot = -1.4f;
                arm[i].zRot = sgn * 0.15f;
                fore[i].xRot = -0.3f;
                hand[i].xRot = -0.2f;
                leg[i].xRot = 0.1f;
                head.xRot = 0.2f;
            }
        }
        body.xRot = up ? 0.3f : 0.15f;
    }
}
