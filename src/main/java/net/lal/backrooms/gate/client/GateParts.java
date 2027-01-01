package net.lal.backrooms.gate.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.gate.GateBlocks;
import net.lal.backrooms.gate.GateBlocks.Kind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What moves on the generators, the pumps and the coil towers: flywheels, fans, rods, screws and coils, and the gauges' needles [ANSWER 31 Dec]. */
final class GateParts {
    private GateParts() {}

    static class State extends BlockEntityRenderState {
        GateMesh mesh;
        double turned;
        float yaw, needle, needle2;
        boolean on;
    }

    /** How far a gauge's needle leans, as you look at it: 135 degrees left of upright at nothing, as far right when full. */
    static float lean(float v) { return (float) Math.toRadians(-135 + 270 * Math.clamp(v, 0, 1)); }

    /** Wheels take a few seconds to get up to speed, and to run down. Returns {turned, rate}. */
    private static double[] run(double turned, double rate, double looked, double now, boolean on) {
        double dt = looked <= 0 ? 0 : Math.clamp(now - looked, 0, 10), to = on ? 1 : 0;
        double r = looked <= 0 ? to : rate + (to - rate) * (1 - Math.exp(-dt / 25));
        return new double[]{(turned + dt * r) % 100000, r < .002 ? 0 : r};
    }

    abstract static class Drawn<T extends BlockEntity> implements BlockEntityRenderer<T, State> {
        @Override
        public State createRenderState() { return new State(); }

        @Override
        public boolean shouldRenderOffScreen() { return true; }

        @Override
        public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
            if (s.mesh == null) return;
            pose.pushPose();
            pose.translate(.5f, 0, .5f);
            pose.mulPose(new Matrix4f().rotationY(s.yaw));
            pose.translate(-.5f, 0, -.5f);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.mesh.texture), (p, vc) -> {
                for (GateMesh.Group g : s.mesh.groups) {
                    Matrix4f m = g.name().startsWith("needle") ? g.turned(new Matrix4f(p.pose()), lean(g.name().equals("needle") ? s.needle : s.needle2)) : g.moved(p.pose(), s.turned);
                    g.draw(vc, m, s.lightCoords, s.on, GateMesh.WHITE, null);
                }
            });
            pose.popPose();
        }
    }

    static final class Tank extends Drawn<GateBlocks.TankEntity> {
        @Override
        public void extractRenderState(GateBlocks.TankEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
            BlockEntityRenderState.extractBase(e, s, crumble);
            BlockState b = e.getBlockState();
            s.mesh = null;
            if (!(b.getBlock() instanceof GateBlocks.Tank t) || e.getLevel() == null) return;
            s.mesh = GateMesh.of((t.kind == Kind.PUMP ? "pump_" : "generator_") + t.tier, false);
            s.on = b.getValue(GateBlocks.ON);
            double now = e.getLevel().getGameTime() + pt;
            double[] r = run(e.turned, e.rate, e.looked, now, s.on);
            e.turned = r[0];
            e.rate = r[1];
            e.looked = now;
            s.turned = r[0];
            s.yaw = (float) Math.toRadians(180 - b.getValue(GateBlocks.FACING).toYRot());
            float shake = s.on ? .012f * (float) Math.sin(now * 1.9) : 0;
            s.needle = e.left / (float) Math.max(1, e.capacity()) + shake;
            s.needle2 = e.load / 100f + shake;
        }
    }

    /** The one under the clock town's Base. */
    static final class Base extends Drawn<net.lal.backrooms.clock.TownGenerator.Power> {
        @Override
        public void extractRenderState(net.lal.backrooms.clock.TownGenerator.Power e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
            BlockEntityRenderState.extractBase(e, s, crumble);
            BlockState b = e.getBlockState();
            s.mesh = null;
            if (!(b.getBlock() instanceof net.lal.backrooms.clock.TownGenerator) || e.getLevel() == null) return;
            s.mesh = GateMesh.of("town_generator", false);
            s.on = b.getValue(net.lal.backrooms.rdd.RddBlocks.Generator.LIT);
            double now = e.getLevel().getGameTime() + pt;
            double[] r = run(e.turned, e.rate, e.looked, now, s.on);
            e.turned = r[0];
            e.rate = r[1];
            e.looked = now;
            s.turned = r[0];
            s.yaw = (float) Math.toRadians(180 - b.getValue(net.lal.backrooms.rdd.RddBlocks.Generator.FACING).toYRot());
            s.needle = e.buffer() / (float) Math.max(1, e.capacity()) + (s.on ? .012f * (float) Math.sin(now * 1.9) : 0);
        }
    }

    static final class Tower extends Drawn<GateBlocks.TowerEntity> {
        @Override
        public int getViewDistance() { return 96; }

        @Override
        public void extractRenderState(GateBlocks.TowerEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
            BlockEntityRenderState.extractBase(e, s, crumble);
            BlockState b = e.getBlockState();
            s.mesh = null;
            if (!(b.getBlock() instanceof GateBlocks.Tower t) || e.getLevel() == null) return;
            s.mesh = GateMesh.of("tower_" + t.tier, false);
            s.on = b.getValue(GateBlocks.ON);
            double now = e.getLevel().getGameTime() + pt;
            double[] r = run(e.turned, e.rate, e.looked, now, s.on);
            e.turned = r[0];
            e.rate = r[1];
            e.looked = now;
            s.turned = r[0];
        }
    }
}
