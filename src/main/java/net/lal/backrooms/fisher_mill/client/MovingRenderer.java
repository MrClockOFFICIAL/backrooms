package net.lal.backrooms.fisher_mill.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.fisher_mill.MillAreas;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

/** The man-lift's steps, going up its shaft as fast as they carry you, and standing still when there's no power. */
public class MovingRenderer implements BlockEntityRenderer<MillAreas.Moving, MovingRenderer.State> {
    /** Blocks from one step to the next, and how many. */
    private static final double APART = 4.25;
    private static final int STEPS = 8;

    public static class State extends BlockEntityRenderState {
        final MovingBlockRenderState[] step = new MovingBlockRenderState[STEPS];
        double gone;
        boolean there;

        State() { for (int i = 0; i < STEPS; i++) step[i] = new MovingBlockRenderState(); }
    }

    public MovingRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(MillAreas.Moving w, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(w, s, crumble);
        s.there = w.getLevel() instanceof ClientLevel;
        if (!s.there) return;
        ClientLevel l = (ClientLevel) w.getLevel();
        double now = l.getGameTime() + pt, dt = w.last < 0 || now < w.last ? 0 : Math.min(10, now - w.last);
        w.last = now;
        w.speed = Math.clamp(w.speed + (w.getBlockState().getValue(MillBlocks.ON) ? dt / 20 : -dt / 30), 0, 1);
        w.gone = (w.gone + dt * w.speed * MillAreas.RISE) % APART;
        s.gone = w.gone;
        for (int i = 0; i < STEPS; i++) {
            MovingBlockRenderState b = s.step[i];
            b.randomSeedPos = w.getBlockPos();
            b.blockPos = w.getBlockPos().above(1 + (int) (i * APART + s.gone));
            b.blockState = MillAreas.STEP.defaultBlockState();
            b.biome = l.getBiome(w.getBlockPos());
            b.cardinalLighting = l.cardinalLighting();
            b.lightEngine = l.getLightEngine();
        }
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.there) return;
        for (int i = 0; i < STEPS; i++) {
            ps.pushPose();
            ps.translate(0, .9 + i * APART + s.gone, 0);
            out.submitMovingBlock(ps, s.step[i], 0);
            ps.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public int getViewDistance() { return 64; }
}
