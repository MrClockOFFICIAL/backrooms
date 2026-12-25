package net.lal.backrooms.offices.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.offices.OfficeLift;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** A lift's car: its floor, three walls, a lit ceiling and the plate of buttons, all from one picture (tools/make_offices2.py). Its own light is on. */
public class OfficeLiftRenderer extends EntityRenderer<OfficeLift, EntityRenderState> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/office_lift.png");
    private static final float R = 1.47f, H = 2.75f, D = .2f;

    public OfficeLiftRenderer(EntityRendererProvider.Context c) { super(c); }

    @Override
    public EntityRenderState createRenderState() { return new EntityRenderState(); }

    @Override
    public boolean shouldRender(OfficeLift e, Frustum f, double x, double y, double z, float pt) { return super.shouldRender(e, f, x, y, z, pt) || e.distanceToSqr(x, y, z) < 64; }

    @Override
    public void submit(EntityRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        out.submitCustomGeometry(ps, RenderTypes.entityCutout(TEX), (p, v) -> {
            Matrix4f m = p.pose();
            for (int k = 0; k < 2; k++) {                                                   // both sides of everything: whoever is in the shaft sees it too
                boolean in = k == 0;
                quad(v, m, in, -R, D, -R, -R, D, R, R, D, R, R, D, -R, 0, 0, .5f, .5f, 0, 1, 0);              // the floor
                quad(v, m, in, -R, H, R, -R, H, -R, R, H, -R, R, H, R, .5f, 0, 1, .5f, 0, -1, 0);              // the ceiling
                quad(v, m, in, -R, H, -R, -R, D, -R, R, D, -R, R, H, -R, 0, .5f, .5f, 1, 0, 0, 1);             // the back
                quad(v, m, in, -R, H, R, -R, D, R, -R, D, -R, -R, H, -R, 0, .5f, .5f, 1, 1, 0, 0);             // the west
                quad(v, m, in, R, H, -R, R, D, -R, R, D, R, R, H, R, 0, .5f, .5f, 1, -1, 0, 0);                // the east
            }
            float x = R - .03f;
            quad(v, m, true, x, 1.9f, .45f, x, 1.1f, .45f, x, 1.1f, .95f, x, 1.9f, .95f, .5f, .5f, .75f, 1, -1, 0, 0);      // the buttons
        });
    }

    /** Four corners: top left, bottom left, bottom right, top right, seen from inside. */
    private static void quad(VertexConsumer v, Matrix4f m, boolean front, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float u0, float v0, float u1, float v1, float nx, float ny, float nz) {
        float[][] c = {{x0, y0, z0, u0, v0}, {x1, y1, z1, u0, v1}, {x2, y2, z2, u1, v1}, {x3, y3, z3, u1, v0}};
        for (int k = 0; k < 4; k++) {
            float[] q = c[front ? k : 3 - k];
            v.addVertex(m, q[0], q[1], q[2]).setColor(255, 255, 255, 255).setUv(q[3], q[4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xD000D0).setNormal(nx, ny, nz);
        }
    }
}
