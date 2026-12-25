package net.lal.backrooms.fun.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fun.PartypooperEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** A person, with a pack on their back and a filter on their mask. */
public class PartypooperRenderer extends HumanoidMobRenderer<PartypooperEntity, HumanoidRenderState, PartypooperRenderer.Model> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "partypooper"), "main");
    private static final Identifier SKIN = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/partypooper.png");

    public static class Model extends HumanoidModel<HumanoidRenderState> {
        public Model(ModelPart root) { super(root); hat.visible = false; }
    }

    public static LayerDefinition layer() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().getChild("body").addOrReplaceChild("pack", CubeListBuilder.create().texOffs(32, 0).addBox(-3.5f, 1, 2, 7, 9, 4).texOffs(40, 0).addBox(-2.5f, 6, 6, 5, 3, 1.5f), PartPose.ZERO);
        mesh.getRoot().getChild("head").addOrReplaceChild("filter", CubeListBuilder.create().texOffs(56, 14).addBox(-1.2f, -1.2f, -2, 2.4f, 2.4f, 1.6f), PartPose.offsetAndRotation(1.6f, -1.8f, -3.6f, .3f, -.5f, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public PartypooperRenderer(EntityRendererProvider.Context c) { super(c, new Model(c.bakeLayer(LAYER)), .5f); }

    @Override
    public HumanoidRenderState createRenderState() { return new HumanoidRenderState(); }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState s) { return SKIN; }
}
