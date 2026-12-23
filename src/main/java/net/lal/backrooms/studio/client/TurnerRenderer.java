package net.lal.backrooms.studio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.lal.backrooms.studio.StudioProps;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

/** What turns in the Studio: the fans' blades and the hanging placards. */
public class TurnerRenderer implements BlockEntityRenderer<StudioProps.Turner, TurnerRenderer.State> {
    public static class State extends BlockEntityRenderState {
        final MovingBlockRenderState block = new MovingBlockRenderState();
        float angle, drop, size;
        boolean there;
    }

    public TurnerRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StudioProps.Turner t, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(t, s, crumble);
        s.there = t.getLevel() instanceof ClientLevel;
        if (!s.there) return;
        ClientLevel L = (ClientLevel) t.getLevel();
        long seed = t.getBlockPos().asLong() * 0x9E3779B97F4A7C15L >>> 40;
        double time = (L.getGameTime() % 72000) + pt;
        boolean placard = t.getBlockState().is(StudioProps.get("placard")), big = t.getBlockState().is(StudioProps.get("fan_big"));
        // a big fan goes round about once in four seconds, a small one in two and a half; a placard drifts one way and then the other
        s.angle = placard ? (float) (seed % 360 + 70 * Math.sin((time + seed % 4000) / 170.0)) : (float) ((time * (big ? 4.5 : 7.2) + seed % 360) % 360);
        s.drop = placard ? -0.62f : big ? -0.42f : 0f;
        s.size = big ? 1.55f : 1f;                                             // (a model can only reach a block and a half from its middle; the big one is over four across)
        s.block.randomSeedPos = t.getBlockPos();
        s.block.blockPos = t.getBlockPos().below();
        s.block.blockState = StudioProps.get(placard ? "placard_board" : big ? "fan_big_rotor" : "fan_rotor").defaultBlockState();
        s.block.biome = L.getBiome(t.getBlockPos());
        s.block.cardinalLighting = L.cardinalLighting();
        s.block.lightEngine = L.getLightEngine();
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.there) return;
        ps.pushPose();
        ps.translate(0.5, s.drop, 0.5);
        ps.rotateDegrees(Axis.YP, s.angle);
        ps.scale(s.size, 1, s.size);
        ps.translate(-0.5, 0, -0.5);
        out.submitMovingBlock(ps, s.block, 0);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;                                                          // the blades reach out of their block
    }
}
