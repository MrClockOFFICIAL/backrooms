package net.lal.backrooms.collective.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.collective.WallflowerEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The Wallflower. Crouched, it is the block it copies with two thin legs sprouting underneath. Awake, it is the tall faceless figure
 * with the block unfolded on its back: a back panel and two flaps swung open like a cabinet's doors.
 */
public class WallflowerRenderer extends MobRenderer<WallflowerEntity, WallflowerRenderState, WallflowerModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/wallflower.png");

    public WallflowerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WallflowerModel(ctx.bakeLayer(WallflowerModel.LAYER)), 0.3f);
        addLayer(new Body(this));
    }

    /** For the motion test. */
    public WallflowerModel model() {
        return model;
    }

    @Override
    public WallflowerRenderState createRenderState() {
        return new WallflowerRenderState();
    }

    @Override
    public void extractRenderState(WallflowerEntity e, WallflowerRenderState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.form = e.form();
        s.seed = (e.getUUID().hashCode() & 0xFFFF) / 65536f;
        s.unfold = e.unfolded(partialTick);
        var b = s.form == 1 ? e.block() : e.wall();
        s.hasBlock = !b.isAir() && e.level() instanceof ClientLevel;
        if (s.hasBlock) {
            ClientLevel level = (ClientLevel) e.level();
            BlockPos at = BlockPos.containing(e.getX(), e.getBoundingBox().maxY, e.getZ());
            s.block.randomSeedPos = e.blockPosition();
            s.block.blockPos = at;
            s.block.blockState = b;
            s.block.biome = level.getBiome(at);
            s.block.cardinalLighting = level.cardinalLighting();
            s.block.lightEngine = level.getLightEngine();
            int c = e.wall().getMapColor(level, e.blockPosition()).col;                 // the wall's own colour, lifted a little so the figure isn't darker than its surroundings
            float k = 0.45f;                                                     // only part of the way to the wall's colour, so the layered skin still reads
            int r = tint((c >> 16) & 255, k), g = tint((c >> 8) & 255, k), bl = tint(c & 255, k);
            s.tint = 0xFF000000 | r << 16 | g << 8 | bl;
        } else {
            s.tint = 0xFFFFFFFF;
        }
    }

    @Override
    public void submit(WallflowerRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        super.submit(s, ps, out, cam);
        if (!s.hasBlock || s.form != 1) return;
        ps.pushPose();
        ps.rotateDegrees(Axis.YP, 180f - s.bodyRot);
        ps.translate(-0.5, 0.7, -0.5);                                       // whatever it is, sitting on its legs' hips
        out.submitMovingBlock(ps, s.block, s.outlineColor);
        ps.popPose();
    }

    /** Its body, and the wall it unfolded on its back. */
    private static final class Body extends net.minecraft.client.renderer.entity.layers.RenderLayer<WallflowerRenderState, WallflowerModel> {
        Body(net.minecraft.client.renderer.entity.RenderLayerParent<WallflowerRenderState, WallflowerModel> parent) { super(parent); }

        @Override
        public void submit(PoseStack ps, SubmitNodeCollector out, int light, WallflowerRenderState s, float yRot, float xRot) {
            if (s.isInvisible) return;
            WallflowerModel m = getParentModel();
            m.setupAnim(s);
            float[] v = WallflowerModel.MESH.pose(m.now());
            int overlay = net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(s, 0), tint = s.tint;
            out.submitCustomGeometry(ps, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(TEX), (p, vc) -> WallflowerModel.MESH.draw(v, p, vc, light, overlay, tint, false, 0));
            if (!s.hasBlock || s.form != 2) return;
            ps.pushPose();
            ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            ps.mulPose(m.chest());
            ps.scale(-16, -16, 16);                                              // (y up, its back at +z)
            float open = WallflowerModel.open(s), high = Mth.lerp(WallflowerModel.ease(s.unfold), .62f, 1.5f);
            slab(ps, out, s, -0.45f, 0.3f, 0f, 0.9f, high);                      // the panel against its back
            slab(ps, out, s, 0.45f, 0.3f, -open, 0.45f, high);                   // and a flap on either side
            slab(ps, out, s, -0.45f, 0.3f, open, -0.45f, high);
            ps.popPose();
        }
    }

    /** One thin panel of the block: hinged at (x, y, z), turned by {@code yaw} degrees, {@code w} wide (negative reaches the other way). */
    private static void slab(PoseStack ps, SubmitNodeCollector out, WallflowerRenderState s, float x, float z, float yaw, float w, float high) {
        ps.pushPose();
        ps.translate(x, -0.3f, z);
        ps.rotateDegrees(Axis.YP, yaw);
        ps.scale(Math.abs(w), high, 0.035f);                                  // a thin sheet
        if (w < 0) ps.translate(-1.0, 0, 0);
        else if (yaw == 0f) ps.translate(0, 0, 0);
        out.submitMovingBlock(ps, s.block, s.outlineColor);
        ps.popPose();
    }

    private static int tint(int v, float k) {
        return Math.min(255, (int) ((255 * (1 - k) + v * k) * 1.1f));
    }

    @Override
    protected int getModelTint(WallflowerRenderState s) {
        return s.tint;
    }

    @Override
    public Identifier getTextureLocation(WallflowerRenderState s) {
        return TEX;
    }
}
