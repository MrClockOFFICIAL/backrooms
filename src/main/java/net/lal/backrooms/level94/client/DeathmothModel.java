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
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A Male Deathmoth: a furry body, feathery antennae and two big wings with an eye on each, beating slowly. */
public class DeathmothModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "deathmoth"), "main");

    private final ModelPart wingR, wingL, head;

    public DeathmothModel(ModelPart root) {
        super(root);
        wingR = root.getChild("wing_r");
        wingL = root.getChild("wing_l");
        head = root.getChild("head");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -6, 6, 6, 14), PartPose.offset(0, 18, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 20).addBox(-2.5f, -2.5f, -4, 5, 5, 4), PartPose.offset(0, 18, -6));
        head.addOrReplaceChild("ant_r", CubeListBuilder.create().texOffs(18, 20).addBox(-0.5f, -6, -2, 1, 6, 1), PartPose.offsetAndRotation(-1.5f, -2, -3, -0.5f, 0, -0.4f));
        head.addOrReplaceChild("ant_l", CubeListBuilder.create().texOffs(18, 20).addBox(-0.5f, -6, -2, 1, 6, 1), PartPose.offsetAndRotation(1.5f, -2, -3, -0.5f, 0, 0.4f));
        root.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(0, 30).addBox(-18, -0.5f, -7, 18, 1, 16), PartPose.offset(-3, 15.5f, 0));
        root.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 30).mirror().addBox(0, -0.5f, -7, 18, 1, 16), PartPose.offset(3, 15.5f, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float flap = Mth.sin(s.ageInTicks * 0.55f) * 0.75f;                     // slow and heavy
        wingR.zRot = flap;
        wingL.zRot = -flap;
        head.xRot = s.xRot * Mth.DEG_TO_RAD * 0.5f;
    }
}
