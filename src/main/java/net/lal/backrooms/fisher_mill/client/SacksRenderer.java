package net.lal.backrooms.fisher_mill.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillRooms;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Sacks riding the packing line: one every three blocks, and stopped where they were when the power went. */
public class SacksRenderer implements BlockEntityRenderer<MillRooms.Sacks, SacksRenderer.State> {
    private static final int APART = 3, MOST = 12;

    public static class State extends BlockEntityRenderState {
        final MovingBlockRenderState[] sack = new MovingBlockRenderState[MOST];
        Direction way = Direction.EAST;
        double gone;
        int n;

        State() { for (int i = 0; i < MOST; i++) sack[i] = new MovingBlockRenderState(); }
    }

    public SacksRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(MillRooms.Sacks w, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(w, s, crumble);
        s.n = 0;
        if (!(w.getLevel() instanceof ClientLevel l)) return;
        BlockState b = w.getBlockState();
        s.way = b.getValue(MillBlocks.FACING);
        double now = l.getGameTime() + pt, dt = w.last < 0 || now < w.last ? 0 : Math.min(10, now - w.last);
        w.last = now;
        if (w.length == 0 || l.getGameTime() % 100 == 0) { w.length = 1; while (w.length < 40 && l.getBlockState(w.getBlockPos().relative(s.way, w.length)).is(MillRooms.PACK_BELT)) w.length++; }
        w.speed = Math.clamp(w.speed + (b.getValue(MillBlocks.ON) ? dt / 30 : -dt / 30), 0, 1);
        w.gone = (w.gone + dt * w.speed * .05) % APART;
        s.gone = w.gone;
        s.n = Math.min(MOST, (w.length - 1) / APART);
        for (int i = 0; i < s.n; i++) {
            MovingBlockRenderState m = s.sack[i];
            BlockPos at = w.getBlockPos().relative(s.way, (int) (i * APART + s.gone)).above();
            m.randomSeedPos = w.getBlockPos();
            m.blockPos = at;
            m.blockState = MillRooms.SACK.defaultBlockState().setValue(MillBlocks.FACING, i % 2 == 0 ? s.way : s.way.getOpposite());
            m.biome = l.getBiome(at);
            m.cardinalLighting = l.cardinalLighting();
            m.lightEngine = l.getLightEngine();
        }
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        for (int i = 0; i < s.n; i++) {
            double d = i * APART + s.gone;
            ps.pushPose();
            ps.translate(s.way.getStepX() * d, 11 / 16.0, s.way.getStepZ() * d);
            out.submitMovingBlock(ps, s.sack[i], 0);
            ps.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public int getViewDistance() { return 80; }
}
