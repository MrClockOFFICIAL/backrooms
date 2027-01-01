package net.lal.backrooms.fisher_mill.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillPlant;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** What moves on a giant generator: flywheel, field, crank, connecting rod, and the crosshead on its piston rod. It takes a while to get going, and longer to stop. */
public class WorksRenderer implements BlockEntityRenderer<MillPlant.Works, WorksRenderer.State> {
    /** Sixteenths, from the generator's lowest corner: the shaft's height and place, the crank's throw, the connecting rod's length; how much bigger each part is than its model. */
    private static final double Y = 52, Z = 168, THROW = 22, ROD = 70;
    private static final float[] BIG = {128 / 48f, 2, 1.5f, 2, 2.4f};

    public static class State extends BlockEntityRenderState {
        final MovingBlockRenderState[] part = new MovingBlockRenderState[5];
        double dx, dy, dz, angle;
        boolean there;

        State() { for (int i = 0; i < 5; i++) part[i] = new MovingBlockRenderState(); }
    }

    public WorksRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(MillPlant.Works w, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(w, s, crumble);
        BlockPos at = w.engine();
        s.there = at != null && w.getLevel() instanceof ClientLevel;
        if (!s.there) return;
        ClientLevel l = (ClientLevel) w.getLevel();
        double now = l.getGameTime() + pt, dt = w.last < 0 || now < w.last ? 0 : Math.min(10, now - w.last);
        boolean on = w.getBlockState().getValue(MillBlocks.ON);
        if (w.last < 0 && on) w.speed = 1;                                      // it was going before you came
        w.last = now;
        w.speed = Math.clamp(w.speed + (on ? dt / 120 : -dt / 200), 0, 1);
        w.turned = (w.turned + dt * w.speed * 360 / MillPlant.TURN) % 360;
        s.angle = w.turned + 35;
        s.dx = at.getX() - w.getBlockPos().getX();
        s.dy = at.getY() - w.getBlockPos().getY();
        s.dz = at.getZ() - w.getBlockPos().getZ();
        for (int i = 0; i < 5; i++) {
            MovingBlockRenderState b = s.part[i];
            b.randomSeedPos = w.getBlockPos();
            b.blockPos = i < 2 ? at.offset(3, 6, 5) : at.offset(0, 4, 13);     // (lit from the open air beside it, not from inside its own iron)
            b.blockState = MillPlant.TURNING.defaultBlockState().setValue(MillPlant.PART, i);
            b.biome = l.getBiome(at);
            b.cardinalLighting = l.cardinalLighting();
            b.lightEngine = l.getLightEngine();
        }
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.there) return;
        double a = Math.toRadians(s.angle), py = -THROW * Math.sin(a), pz = THROW * Math.cos(a), cross = Z + pz - Math.sqrt(ROD * ROD - py * py);
        draw(s, ps, out, 0, 51, Y, Z, s.angle, 8);
        draw(s, ps, out, 1, 80, Y, Z, s.angle, 8);
        draw(s, ps, out, 2, 28, Y, Z, s.angle, 8);
        draw(s, ps, out, 3, 19, Y, cross, Math.toDegrees(Math.asin(-py / ROD)), -8);
        draw(s, ps, out, 4, 24, Y, cross, 0, 8);
    }

    private static void draw(State s, PoseStack ps, SubmitNodeCollector out, int i, double x, double y, double z, double angle, double pivot) {
        ps.pushPose();
        ps.translate(s.dx + x / 16, s.dy + y / 16, s.dz + z / 16);
        ps.rotateDegrees(Axis.XP, (float) angle);
        ps.scale(BIG[i], BIG[i], BIG[i]);
        ps.translate(-.5, -.5, -pivot / 16);
        out.submitMovingBlock(ps, s.part[i], 0);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public int getViewDistance() { return 96; }
}
