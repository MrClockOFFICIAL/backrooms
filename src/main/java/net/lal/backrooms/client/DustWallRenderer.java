package net.lal.backrooms.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.potholes.DustWallEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws the dust storm's wall: a slab of billowing brown dust, {@link #WIDTH} blocks across and the
 * full {@link #HEIGHT} of the Potholes, made of several layers one behind another (the front ones
 * thin and churning, the ones behind thick), each a grid of tiles whose corners heave and roll as it
 * comes, with a tumbling crest along the top.
 */
public class DustWallRenderer extends EntityRenderer<DustWallEntity, DustWallRenderer.State> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/dust_wall.png");
    static final float WIDTH = 520, HEIGHT = 54, TILE = 13;
    /** The layers: how far behind the front, and how solid. */
    private static final float[][] LAYERS = {{0, 0.55f}, {6, 0.75f}, {16, 0.9f}, {34, 1f}};

    public static class State extends EntityRenderState {
        float reach, time;
        int dir;
    }

    public DustWallRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DustWallEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.reach = e.reach();
        s.dir = e.dir();
        s.time = e.tickCount + pt;
    }

    @Override
    public boolean shouldRender(DustWallEntity e, Frustum frustum, double x, double y, double z, float pt) {
        return true;                                                              // it's hundreds of blocks across: never cull it by its little box
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        Direction travel = Direction.from2DDataValue(Math.floorMod(s.dir, 4));
        float t = s.time;
        pose.pushPose();
        // face the way it travels: local +z is the way it comes, x across it
        pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(-travel.toYRot())));
        pose.translate(0, -1, -s.reach);                                         // the real front, further off
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEX), (p, vc) -> {
            Matrix4f m = p.pose();
            for (float[] layer : LAYERS) {
                float back = layer[0];
                int alpha = (int) (layer[1] * 255);
                int nx = (int) (WIDTH / TILE), ny = (int) (HEIGHT / TILE);
                for (int i = 0; i < nx; i++)
                    for (int j = 0; j < ny; j++) {
                        float x0 = -WIDTH / 2 + i * TILE, x1 = x0 + TILE, y0 = j * TILE, y1 = y0 + TILE;
                        float z00 = -back + heave(x0, y0, t, back), z10 = -back + heave(x1, y0, t, back);
                        float z11 = -back + heave(x1, y1, t, back), z01 = -back + heave(x0, y1, t, back);
                        // the top row tumbles forward as a crest
                        if (j == ny - 1) { z11 += 3 + 2 * Mth.sin(t * 0.07f + x1 * 0.05f); z01 += 3 + 2 * Mth.sin(t * 0.07f + x0 * 0.05f); }
                        float u0 = ((i * 37 + (int) back) % 4) * 0.25f, v0 = ((j * 13 + i) % 2) * 0.5f;
                        quad(vc, m, x0, y0, z00, x1, y0, z10, x1, y1, z11, x0, y1, z01, u0, v0, alpha);
                    }
                // the top, so it doesn't look paper-thin from above
                for (int i = 0; i < nx; i++) {
                    float x0 = -WIDTH / 2 + i * TILE, x1 = x0 + TILE, y = HEIGHT;
                    quad(vc, m, x0, y, -back - 10, x1, y, -back - 10, x1, y, -back + 3, x0, y, -back + 3, 0.5f, 0.5f, alpha);
                }
            }
        });
        pose.popPose();
    }

    /** How far forward the wall bulges at this point, now: slow rolling heaves, faster churn near the front. */
    private static float heave(float x, float y, float t, float back) {
        float k = back == 0 ? 1.6f : 1f;
        return k * (2.2f * Mth.sin(x * 0.045f + t * 0.05f + y * 0.03f) + 1.4f * Mth.sin(x * 0.11f - t * 0.09f + y * 0.08f + back)
                + 0.8f * Mth.sin(y * 0.2f + t * 0.13f + x * 0.02f));
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                             float dx, float dy, float dz, float u0, float v0, int alpha) {
        int col = alpha << 24 | 0xFFFFFF;
        float u1 = u0 + 0.25f, v1 = v0 + 0.5f;
        vertex(vc, m, ax, ay, az, col, u0, v1);
        vertex(vc, m, bx, by, bz, col, u1, v1);
        vertex(vc, m, cx, cy, cz, col, u1, v0);
        vertex(vc, m, dx, dy, dz, col, u0, v0);
        // and from behind
        vertex(vc, m, dx, dy, dz, col, u0, v0);
        vertex(vc, m, cx, cy, cz, col, u1, v0);
        vertex(vc, m, bx, by, bz, col, u1, v1);
        vertex(vc, m, ax, ay, az, col, u0, v1);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, int col, float u, float v) {
        Vector3f p = m.transformPosition(x, y, z, new Vector3f());
        vc.addVertex(p.x, p.y, p.z, col, u, v, OverlayTexture.NO_OVERLAY, 0xB000B0, 0, 1, 0);
    }
}
