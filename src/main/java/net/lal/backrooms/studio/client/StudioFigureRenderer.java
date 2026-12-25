package net.lal.backrooms.studio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.studio.StudioFigure;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** The three people seen in the Studio: one body, three ways of holding it. The texture is made by tools/make_studio_figures.py, which has the same layout. */
public class StudioFigureRenderer extends EntityRenderer<StudioFigure, StudioFigureRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_figure"), "main");
    private static final Identifier[] TEX = {Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/studio_figure_paper.png"),
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/studio_figure_black.png"),
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/studio_figure_thin.png")};

    public static class State extends EntityRenderState {
        int kind;
        float yaw, pitch;
    }

    private final Body model;

    public StudioFigureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        model = new Body(ctx.bakeLayer(LAYER));
        shadowRadius = 0.25f;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StudioFigure e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.kind = e.kind();
        s.yaw = Mth.rotLerp(pt, e.yRotO, e.getYRot());
        s.pitch = e.getXRot();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        super.submit(s, pose, out, cam);
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - s.yaw);
        if (s.kind == StudioFigure.LOOKING) pose.scale(0.62f, 1.28f, 0.62f);
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501f, 0);
        // the one with the paper is lit a little too well for the room, as if stuck on afterwards
        int light = s.kind == StudioFigure.STILL ? LightCoordsUtil.withBlock(s.lightCoords, 15) : s.lightCoords;
        out.submitModel(model, s, pose, RenderTypes.entityCutout(TEX[Math.floorMod(s.kind, TEX.length)]), light, OverlayTexture.NO_OVERLAY, s.outlineColor);
        pose.popPose();
    }

    /** Ground is y 24, forward -z. */
    public static final class Body extends EntityModel<State> {
        private final ModelPart torso, head, paper;
        private final ModelPart[] arm = new ModelPart[2], fore = new ModelPart[2], leg = new ModelPart[2], shin = new ModelPart[2];

        Body(ModelPart root) {
            super(root);
            torso = root.getChild("torso");
            head = torso.getChild("head");
            for (int i = 0; i < 2; i++) {
                String n = i == 0 ? "_r" : "_l";
                arm[i] = torso.getChild("arm" + n);
                fore[i] = arm[i].getChild("fore");
                leg[i] = torso.getChild("leg" + n);
                shin[i] = leg[i].getChild("shin");
            }
            paper = fore[0].getChild("paper");
        }

        public static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            // hips at y 11, thirteen pixels up; the torso hangs from them
            PartDefinition t = mesh.getRoot().addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 14).addBox(-3.5f, -10.5f, -2, 7, 11, 4), PartPose.offset(0, 11, 0));
            PartDefinition h = t.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -7.4f, -3, 5, 7, 6)
                    .texOffs(22, 0).addBox(-1.5f, -1, -1.2f, 3, 2, 3), PartPose.offset(0, -11, 0));
            h.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(34, 0).addBox(-2.8f, -7.8f, -2.2f, 5.6f, 5, 5.6f), PartPose.ZERO);
            for (int i = 0; i < 2; i++) {
                String n = i == 0 ? "_r" : "_l";
                int s = i == 0 ? -1 : 1;
                PartDefinition a = t.addOrReplaceChild("arm" + n, CubeListBuilder.create().texOffs(22, 14).addBox(-1.3f, -1, -1.4f, 2.6f, 7, 2.8f), PartPose.offset(s * 4.6f, -9.4f, 0));
                PartDefinition f = a.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(34, 14).addBox(-1.1f, 0, -1.2f, 2.2f, 5, 2.4f)
                        .texOffs(44, 14).addBox(-1, 5, -1, 2, 2, 2), PartPose.offset(0, 6, 0));
                if (i == 0) f.addOrReplaceChild("paper", CubeListBuilder.create().texOffs(0, 48).addBox(-1, -6.5f, 0, 8.2f, 11, 0.1f), PartPose.offset(0, 6.4f, -0.9f));
                PartDefinition l = t.addOrReplaceChild("leg" + n, CubeListBuilder.create().texOffs(0, 30).addBox(-1.6f, 0, -1.8f, 3.2f, 7, 3.6f), PartPose.offset(s * 1.8f, 0, 0));
                l.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(16, 30).addBox(-1.4f, 0, -1.6f, 2.8f, 5, 3.2f)
                        .texOffs(30, 30).addBox(-1.5f, 4.6f, -3.2f, 3, 1.4f, 5), PartPose.offset(0, 7, 0));
            }
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            root().getAllParts().forEach(ModelPart::resetPose);
            paper.visible = s.kind == StudioFigure.STILL;
            if (s.kind == StudioFigure.STILL) {                                                       // both hands up to the sheet, head bent to it; nothing moves
                head.xRot = 0.42f;
                torso.xRot = 0.03f;
                for (int i = 0; i < 2; i++) {
                    int g = i == 0 ? 1 : -1;
                    arm[i].xRot = -0.5f;
                    arm[i].zRot = -g * 0.05f;
                    fore[i].xRot = -1.25f;
                    fore[i].yRot = g * 0.1f;
                    fore[i].zRot = -g * (i == 0 ? 0.22f : 0.3f);
                    leg[i].xRot = -0.03f;
                }
                leg[1].xRot = 0.07f;
                paper.xRot = 0.95f;
                return;
            }
            if (s.kind == StudioFigure.LOOKING) {                                                     // straight up and down, arms hanging, and only the head put back
                head.xRot = (float) Math.toRadians(Math.clamp(s.pitch, -80, 20));
                for (int i = 0; i < 2; i++) {
                    int g = i == 0 ? 1 : -1;
                    arm[i].zRot = g * 0.05f;
                    arm[i].yScale = 1.25f;
                    leg[i].zRot = g * 0.02f;
                }
                return;
            }
            // on hands and knees: a limb at a time, each held too long before it comes down
            float t = s.ageInTicks * 0.07f;
            float go = Math.max(0, Mth.sin(t));
            torso.y = 13.6f + 0.4f * go;
            torso.z = 5;
            torso.xRot = 1.42f + 0.05f * Mth.sin(t * 0.5f);
            torso.zRot = 0.1f * Mth.sin(t * 0.5f);
            head.xRot = -0.35f + 0.1f * Mth.sin(t * 0.37f);
            head.zRot = 0.45f + 0.25f * Mth.sin(t * 0.23f);                                           // hung to one side
            for (int i = 0; i < 2; i++) {
                float p = Mth.sin(t * 0.5f + (i == 0 ? 0 : Mth.PI)), lift = Math.max(0, p) * go;
                arm[i].xRot = -1.45f - 0.4f * p - 0.35f * lift;
                arm[i].zRot = (i == 0 ? 1 : -1) * 0.22f;
                fore[i].xRot = -0.12f - 0.7f * lift;
                leg[i].xRot = -1.55f + 0.32f * p;
                shin[i].xRot = 1.62f - 0.25f * lift;
            }
        }
    }
}
