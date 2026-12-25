package net.lal.backrooms.home.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.lal.backrooms.home.HomeProps;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** A ceiling fan's blades going round; and in Your Room, the poster of whoever's looking at it, and their name over the door. Each player only ever sees their own. */
public class DrawnRenderer implements BlockEntityRenderer<HomeProps.Drawn, DrawnRenderer.State> {
    public static class State extends BlockEntityRenderState {
        final MovingBlockRenderState block = new MovingBlockRenderState();
        float angle, turn;
        boolean fan, big, plate, there, slim;
        Identifier skin;
        String name;
    }

    private final Font font;

    public DrawnRenderer(BlockEntityRendererProvider.Context ctx) { font = Minecraft.getInstance().font; }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(HomeProps.Drawn t, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(t, s, crumble);
        String n = HomeProps.name(t.getBlockState());
        s.there = n != null && t.getLevel() instanceof ClientLevel;
        if (!s.there) return;
        ClientLevel L = (ClientLevel) t.getLevel();
        s.fan = n.startsWith("fan_hub");
        s.plate = n.equals("name_plate");
        s.turn = -t.getBlockState().getValue(StudioProps.Prop.FACING).toYRot() + 180;
        if (s.fan) {
            long seed = t.getBlockPos().asLong() * 0x9E3779B97F4A7C15L >>> 40;
            s.big = n.endsWith("_big");
            s.angle = n.endsWith("_off") ? seed % 72 : (float) ((((L.getGameTime() % 72000) + pt) * (s.big ? 4 : 11) * net.lal.backrooms.home.HomeConfig.get().fanSpeed + seed % 360) % 360);
            s.block.randomSeedPos = t.getBlockPos();
            s.block.blockPos = t.getBlockPos().below();
            s.block.blockState = HomeProps.get("fan_blades").defaultBlockState();
            s.block.biome = L.getBiome(t.getBlockPos());
            s.block.cardinalLighting = L.cardinalLighting();
            s.block.lightEngine = L.getLightEngine();
            return;
        }
        var me = Minecraft.getInstance().player;
        s.skin = me == null ? null : me.getSkin().body().texturePath();
        s.slim = me != null && me.getSkin().model() == net.minecraft.world.entity.player.PlayerModelType.SLIM;
        s.name = me == null ? "" : me.getGameProfile().name();
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.there) return;
        ps.pushPose();
        if (s.fan) {
            ps.translate(.5, 0, .5);
            ps.rotateDegrees(Axis.YP, s.angle);
            ps.scale(s.big ? 6.4f : 1.5f, 1, s.big ? 6.4f : 1.5f);
            ps.translate(-.5, 0, -.5);
            out.submitMovingBlock(ps, s.block, 0);
        } else {
            ps.translate(.5, 0, .5);
            ps.rotateDegrees(Axis.YP, s.turn);
            ps.translate(-.5, 0, -.5);
            if (s.plate) {
                float w = Math.max(20, font.width(s.name)), k = Math.min(.55f / w, .012f);
                ps.translate(.5, 7.5 / 16, 15.3 / 16);
                ps.rotateDegrees(Axis.YP, 180);
                ps.scale(-k, -k, k);
                ps.scale(-1, 1, 1);
                out.submitText(ps, -font.width(s.name) / 2f, -4, Component.literal(s.name).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, s.lightCoords, 0xFF3A3A44, 0, 0);
            } else if (s.skin != null) {
                int light = s.lightCoords, arm = s.slim ? 3 : 4;
                out.submitCustomGeometry(ps, RenderTypes.entityCutout(s.skin), (p, vc) -> {
                    // their own skin from the front, both layers, as a picture on the paper (pixels of a 16 x 32 figure, scaled to fit)
                    for (int over = 0; over < 2; over++) {
                        part(vc, p, 4, 24, 8, 8, over == 0 ? 8 : 40, 8, over, light);
                        part(vc, p, 4, 12, 8, 12, 20, over == 0 ? 20 : 36, over, light);
                        part(vc, p, 4 - arm, 12, arm, 12, 44, over == 0 ? 20 : 36, over, light);
                        part(vc, p, 12, 12, arm, 12, over == 0 ? 36 : 52, 52, over, light);
                        part(vc, p, 4, 0, 4, 12, 4, over == 0 ? 20 : 36, over, light);
                        part(vc, p, 8, 0, 4, 12, over == 0 ? 20 : 4, 52, over, light);
                    }
                });
            }
        }
        ps.popPose();
    }

    /** A rectangle of the figure (x from its right, as it's seen from in front; y from its feet) with its piece of the skin. */
    private static void part(VertexConsumer vc, PoseStack.Pose p, int x, int y, int w, int h, int u, int v, int over, int light) {
        float k = .72f / 16, x0 = .14f + (16 - x) * k, x1 = .14f + (16 - x - w) * k, y0 = .12f + y * k, y1 = y0 + h * k, z = 15.55f / 16 - .004f * over;
        float u0 = u / 64f, u1 = (u + w) / 64f, v0 = v / 64f, v1 = (v + h) / 64f;
        vertex(vc, p, x0, y1, z, u0, v0, light);
        vertex(vc, p, x1, y1, z, u1, v0, light);
        vertex(vc, p, x1, y0, z, u1, v1, light);
        vertex(vc, p, x0, y0, z, u0, v1, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v, int light) {
        org.joml.Vector3f q = p.pose().transformPosition(x, y, z, new org.joml.Vector3f()), n = p.pose().transformDirection(0, 0, -1, new org.joml.Vector3f()).normalize();
        vc.addVertex(q.x, q.y, q.z, -1, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }                          // (the blades reach out of their block)
}
