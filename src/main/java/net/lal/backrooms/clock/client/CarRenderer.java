package net.lal.backrooms.clock.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.CarEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class CarRenderer extends MobRenderer<CarEntity, CarRenderState, CarModel> {
    private static final Identifier[] TEX = new Identifier[6];
    static {
        for (int i = 0; i < 6; i++) TEX[i] = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/suburb_car_" + i + ".png");
    }

    public CarRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CarModel(ctx.bakeLayer(CarModel.LAYER)), 1.2f);
        car = model;
        bus = new CarModel(ctx.bakeLayer(CarModel.BUS));
    }

    private final CarModel car, bus;

    /** The headlamps after dark: two soft patches on the road ahead, and the lamps themselves. */
    @Override
    public void submit(CarRenderState s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        model = s.variant == CarEntity.BUS ? bus : car;
        super.submit(s, pose, out, cam);
        if (!s.lit) return;
        boolean big = s.variant == CarEntity.BUS;
        float front = big ? 3.9f : 2.27f, up = big ? .75f : .68f, side = big ? 1 : .69f;
        pose.pushPose();
        pose.mulPose(new Matrix4f().rotationY((float) -Math.toRadians(s.bodyRot)));
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(LIGHT), (p, vc) -> {
            Matrix4f m = p.pose();
            for (int k = -1; k <= 1; k += 2) {
                float x = side * k;
                corner(vc, m, x - .22f, up - .14f, front, .4f, .4f, 0xFFFFF2CC); corner(vc, m, x + .22f, up - .14f, front, .6f, .4f, 0xFFFFF2CC); corner(vc, m, x + .22f, up + .14f, front, .6f, .6f, 0xFFFFF2CC); corner(vc, m, x - .22f, up + .14f, front, .4f, .6f, 0xFFFFF2CC);
                float y = .06f + k * .004f, far = front + 9;
                corner(vc, m, x - .5f, y, front + .2f, 0, .5f, 0x66FFEFC4); corner(vc, m, x - 2.2f, y, far, 0, 1, 0x00FFEFC4); corner(vc, m, x + 2.2f, y, far, 1, 1, 0x00FFEFC4); corner(vc, m, x + .5f, y, front + .2f, 1, .5f, 0x66FFEFC4);
            }
        });
        pose.popPose();
    }

    private static final Identifier LIGHT = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/clock/light.png");

    private static void corner(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int c) {
        Vector3f p = m.transformPosition(x, y, z, new Vector3f());
        vc.addVertex(p.x, p.y, p.z, c, u, v, OverlayTexture.NO_OVERLAY, 0xF000F0, 0, 1, 0);
    }

    @Override
    public CarRenderState createRenderState() {
        return new CarRenderState();
    }

    @Override
    public void extractRenderState(CarEntity e, CarRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.variant = e.variant();
        s.flash = e.flashing();
        s.lit = e.lit();
    }

    @Override
    public Identifier getTextureLocation(CarRenderState s) {
        return TEX[Math.floorMod(s.variant, 6)];
    }
}
