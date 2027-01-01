package net.lal.backrooms.clock.client;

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

/** A saloon car: lower body, glass cabin, four wheels, and two roof lights (police). Faces +z (south) at yaw 0. Texture layout in tools/make_car.py. */
public class CarModel extends EntityModel<CarRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "suburb_car"), "main");
    private final ModelPart lightR, lightB;

    public CarModel(ModelPart root) {
        super(root);
        lightR = root.getChild("light_r");
        lightB = root.getChild("light_b");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16, -14, -36, 32, 10, 72), PartPose.offset(0, 24, 0));
        root.addOrReplaceChild("cabin", CubeListBuilder.create().texOffs(0, 84).addBox(-13, -23, -18, 26, 9, 38), PartPose.offset(0, 24, 0));
        root.addOrReplaceChild("light_r", CubeListBuilder.create().texOffs(0, 140).addBox(-10, -26, -4, 9, 3, 6), PartPose.offset(0, 24, 0));
        root.addOrReplaceChild("light_b", CubeListBuilder.create().texOffs(40, 140).addBox(1, -26, -4, 9, 3, 6), PartPose.offset(0, 24, 0));
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? -17 : 14, z = i < 2 ? -28 : 20;
            root.addOrReplaceChild("wheel" + i, CubeListBuilder.create().texOffs(140, 84).addBox(0, -8, -4, 3, 8, 8), PartPose.offset(x, 24, z + 4));
        }
        return LayerDefinition.create(mesh, 256, 160);
    }

    public static final ModelLayerLocation BUS = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "suburb_bus"), "main");

    /** The bus: a tall body whose windows are holes, a floor, three rows of seats, six wheels; its lights are painted on. */
    public static LayerDefinition createBus() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartPose at = PartPose.offset(0, 24, 0);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-22, -52, -62, 44, 46, 124), at);
        root.addOrReplaceChild("cabin", CubeListBuilder.create().texOffs(0, 180).addBox(-21, -12, -61, 42, 1, 122), at);
        root.addOrReplaceChild("roof", CubeListBuilder.create().texOffs(0, 310).addBox(-18, -55, -50, 36, 3, 90), at);
        for (int i = 0; i < 6; i++) root.addOrReplaceChild("seat" + i, CubeListBuilder.create().texOffs(340, 0).addBox(i % 2 == 0 ? -19 : 7, -18, 20 - i / 2 * 30, 12, 6, 12).texOffs(340, 24).addBox(i % 2 == 0 ? -19 : 7, -32, 17 - i / 2 * 30, 12, 20, 3), at);
        for (int i = 0; i < 6; i++) root.addOrReplaceChild("wheel" + i, CubeListBuilder.create().texOffs(340, 60).addBox(0, -12, -6, 4, 12, 12), PartPose.offset(i % 2 == 0 ? -23 : 19, 24, new int[]{40, -28, -44}[i / 2]));
        root.addOrReplaceChild("light_r", CubeListBuilder.create(), at);
        root.addOrReplaceChild("light_b", CubeListBuilder.create(), at);
        return LayerDefinition.create(mesh, 512, 512);
    }

    @Override
    public void setupAnim(CarRenderState s) {
        super.setupAnim(s);
        lightR.visible = s.variant == 4 && (!s.flash || (s.ageInTicks % 8) < 4);
        lightB.visible = s.variant == 4 && (!s.flash || (s.ageInTicks % 8) >= 4);
    }
}
