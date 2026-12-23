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
        var b = e.block();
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
            int c = b.getMapColor(level, e.blockPosition()).col;                 // the wall's own colour, lifted a little so the figure isn't darker than its surroundings
            float k = 0.6f;                                                      // only part of the way to the wall's colour, so the layered skin still reads
            int r = tint((c >> 16) & 255, k), g = tint((c >> 8) & 255, k), bl = tint(c & 255, k);
            s.tint = 0xFF000000 | r << 16 | g << 8 | bl;
        } else {
            s.tint = 0xFFFFFFFF;
        }
    }

    @Override
    public void submit(WallflowerRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        super.submit(s, ps, out, cam);
        if (!s.hasBlock || s.form == 0) return;
        ps.pushPose();
        ps.rotateDegrees(Axis.YP, 180f - s.bodyRot);               // local +z is now behind it
        if (s.form == 1) {                                                   // the whole block, sitting on its legs' hips
            ps.translate(-0.5, 0.7, -0.5);
            out.submitMovingBlock(ps, s.block, s.outlineColor);
        } else {                                                             // unfolded on its back
            float sway = WallflowerModel.flapSway(s);
            float k = WallflowerModel.ease(Math.min(1f, s.walkAnimationSpeed * 2f));
            ps.translate(0, 1.125, 0);                                           // the hips, where the model's body turns
            ps.rotateDegrees(Axis.XP, -WallflowerModel.stoop(s, k) * Mth.RAD_TO_DEG);    // the stoop, as the model leans (top forward is -z here)
            ps.translate(0, 0.375, 0);                                           // up the spine to the chest
            ps.rotateDegrees(Axis.XP, -0.28f * Mth.RAD_TO_DEG);                  // the chest leans on further
            slab(ps, out, s, -0.45f, -0.3f, 0.3f, 0f, 0.9f);                    // the back panel, flat against the back and leaning with it
            slab(ps, out, s, 0.45f, -0.3f, 0.3f, -50f - sway, 0.45f);           // right flap, swung open
            slab(ps, out, s, -0.45f, -0.3f, 0.3f, 50f + sway, -0.45f);          // left flap
        }
        ps.popPose();
    }

    /** One thin panel of the block: hinged at (x, y, z), turned by {@code yaw} degrees, {@code w} wide (negative reaches the other way). */
    private static void slab(PoseStack ps, SubmitNodeCollector out, WallflowerRenderState s, float x, float y, float z, float yaw, float w) {
        ps.pushPose();
        ps.translate(x, y, z);
        ps.rotateDegrees(Axis.YP, yaw);
        ps.scale(Math.abs(w), 1.5f, 0.035f);                                  // a thin sheet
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
