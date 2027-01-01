package net.lal.backrooms.level1.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.SurvivorEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

/** Somebody who lives in the Parking Lot: built like a player, in their group's clothes. */
public class SurvivorRenderer extends HumanoidMobRenderer<SurvivorEntity, SurvivorRenderer.State, HumanoidModel<SurvivorRenderer.State>> {
    public static class State extends HumanoidRenderState { int group, look; boolean light; }

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "survivor"), "main");
    private static final String[] GROUPS = {"wayfinders", "even_trade", "ward"};
    private static final Identifier[][] TEX = new Identifier[3][SurvivorEntity.LOOKS];
    static { for (int g = 0; g < 3; g++) for (int l = 0; l < SurvivorEntity.LOOKS; l++) TEX[g][l] = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/survivor/" + GROUPS[g] + "_" + l + ".png"); }

    public SurvivorRenderer(EntityRendererProvider.Context ctx) { super(ctx, new HumanoidModel<>(ctx.bakeLayer(LAYER)), .5f); }

    public static LayerDefinition createLayer() { return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64); }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(SurvivorEntity e, State s, float pt) { super.extractRenderState(e, s, pt); s.group = e.group(); s.look = e.look(); s.scale *= .9375f; }

    @Override
    protected HumanoidModel.ArmPose getArmPose(SurvivorEntity e, HumanoidArm arm) {
        return arm == e.getMainArm() && e.shining() ? HumanoidModel.ArmPose.CROSSBOW_HOLD : super.getArmPose(e, arm);
    }

    @Override
    public Identifier getTextureLocation(State s) { return TEX[Math.clamp(s.group, 0, 2)][Math.clamp(s.look, 0, SurvivorEntity.LOOKS - 1)]; }
}
