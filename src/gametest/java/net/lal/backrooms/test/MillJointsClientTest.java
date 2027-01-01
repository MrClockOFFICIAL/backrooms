package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.GuardRailBlock;
import net.lal.backrooms.fisher_mill.JointedPipe;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillFixture;
import net.lal.backrooms.fisher_mill.MillPipes;
import net.lal.backrooms.fisher_mill.SlidingDoorBlock;
import net.lal.backrooms.fisher_mill.StairRailBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** In the Fisher Mill no pipe, duct or spout just stops, every handrail's ends meet another's, and the sliding doors look right; with pictures. */
public class MillJointsClientTest implements FabricClientGameTest {
    private static final int EACH = 3;
    private static FisherMillGenerator.Mill mill;
    private static int shot;

    @Override
    public void runTest(ClientGameTestContext c) {
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            List<String> wrong = new ArrayList<>();
            Map<String, List<BlockPos>> kinds = new TreeMap<>();
            for (int k = 0; k < 3; k++) {
                int kk = k;
                w.getServer().runOnServer(s -> {
                    ServerLevel L = FisherMillPortal.millLevel(s);
                    mill = FisherMillGenerator.generate(L, new BlockPos(kk * 512, 40, 3000), Direction.EAST, RandomSource.create(77 + kk));
                    if (mill == null) throw new AssertionError("no room for a mill");
                    kinds.clear();
                    look(L, kinds, wrong);
                });
                c.waitTicks(5);
            }
            w.getServer().runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(GameType.SPECTATOR);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, -1));
            });
            c.getInput().resizeWindow(1280, 800);
            c.runOnClient(m -> { if (!m.gui.hud.isHidden()) m.gui.hud.toggle(); });
            double[][] stairs = {{141.4, 41, 61.2, 146, 40, 63.5}, {146.8, 44, 63.8, 143, 45.5, 61.5}, {26.5, 6, 40.3, 30, 7.5, 37}, {32.3, 11, 40.2, 28, 11.5, 37.5}, {119.4, 31, 49.4, 124, 29.5, 51}, {146.8, -2, 60.4, 143, -1, 62.5}, {141.4, 71, 61, 144, 70, 63}, {142.5, 1, 64.3, 143.6, 1.5, 61.5}};
            for (double[] v : stairs) picture(c, w, "stair", v);
            for (Map.Entry<String, List<BlockPos>> e : kinds.entrySet()) {
                double[][] v = new double[EACH][];
                w.getServer().runOnServer(s -> {
                    RandomSource r = RandomSource.create(5);
                    ServerLevel L = FisherMillPortal.millLevel(s);
                    int n = 0;
                    for (int t = 0; t < 60 && n < EACH; t++) { v[n] = view(L, e.getValue().get(r.nextInt(e.getValue().size())), r); if (v[n] != null) n++; }
                });
                for (double[] q : v) if (q != null) picture(c, w, e.getKey(), q);
            }
            if (!wrong.isEmpty()) throw new AssertionError(wrong.size() + " loose ends: " + wrong.subList(0, Math.min(12, wrong.size())));
        }
    }

    private static void look(ServerLevel L, Map<String, List<BlockPos>> kinds, List<String> wrong) {
        BlockPos m = mill.min();
        Map<String, Integer> rails = new TreeMap<>();
        int bent = 0, stubs = 0;
        for (BlockPos p : BlockPos.betweenClosed(m.below(8), m.offset(150, 78, 125))) {
            BlockState s = L.getBlockState(p);
            if (s.isAir()) continue;
            BlockPos at = p.subtract(m);
            if (MillPipes.open(L, p)) wrong.add(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + " at " + at.toShortString());
            if (s.getBlock() instanceof JointedPipe) {
                int n = 0;
                for (Direction d : Direction.values()) if (s.getValue(JointedPipe.TO.get(d))) n++;
                if (n > 0) { bent++; kinds.computeIfAbsent("pipe_" + (n == 2 ? "bend" : n == 1 ? "stub" : "branch"), k -> new ArrayList<>()).add(p.immutable()); }
                if (n == 1) stubs++;
            } else if ((s.is(MillBlocks.SPOUT) || s.is(MillBlocks.CREAM_SPOUT) || s.is(MillBlocks.SLOPING_DUCT)) && s.getValue(MillBlocks.FOOT) + s.getValue(MillBlocks.HEAD) > 0)
                kinds.computeIfAbsent(s.is(MillBlocks.SLOPING_DUCT) ? "sloping_duct" : "spout", k -> new ArrayList<>()).add(p.immutable());
            else if (s.is(MillBlocks.FIXTURE) && s.getValue(MillFixture.KIND) >= MillFixture.CONDUIT_END) kinds.computeIfAbsent(s.getValue(MillFixture.KIND) >= MillFixture.RED_MAIN_END ? "red_main_end" : "conduit_end", k -> new ArrayList<>()).add(p.immutable());
            else if (s.is(BackroomsMod.SLIDING_DOOR) && s.getValue(SlidingDoorBlock.PART) == 2) kinds.computeIfAbsent("door_" + s.getValue(SlidingDoorBlock.VARIANT), k -> new ArrayList<>()).add(p.immutable());
            else if (s.is(BackroomsMod.STAIR_RAIL)) {
                rails.merge("low" + s.getValue(StairRailBlock.LOW), 1, Integer::sum);
                rails.merge("high" + s.getValue(StairRailBlock.HIGH), 1, Integer::sum);
                if (s.getValue(StairRailBlock.HIGH) == 3) wrong.add("a stair rail's top at " + at.toShortString());
                if (s.getValue(StairRailBlock.LOW) == 3 && !bottom(L, p, s)) wrong.add("a stair rail's foot at " + at.toShortString());      // (only at the very bottom of a stair may one begin on its own)
            } else if (s.is(BackroomsMod.GUARD_RAIL)) {
                rails.merge("guard" + s.getValue(GuardRailBlock.LEFT) + s.getValue(GuardRailBlock.RIGHT) + (s.getValue(GuardRailBlock.CORNER) ? "c" : ""), 1, Integer::sum);
                Direction d = s.getValue(GuardRailBlock.FACING);
                if (s.getValue(GuardRailBlock.LEFT) == 2 && !L.getBlockState(p.relative(d.getCounterClockWise()).relative(d)).isSolidRender() || s.getValue(GuardRailBlock.RIGHT) == 2 && !L.getBlockState(p.relative(d.getClockWise()).relative(d)).isSolidRender()) wrong.add("a guard rail's end (not beside a doorway) at " + at.toShortString());
            }
        }
        BackroomsMod.LOGGER.info("[joints] {} joined pipes, {} in a closed fitting; rails {}", bent, stubs, rails);
        if (stubs > 25) wrong.add(stubs + " pipes with nowhere to go");
        if (bent < 100) wrong.add("only " + bent + " joined pipes");
    }

    /** Whether the open side of this step has the floor just under it: the very bottom of a stair, or the end of a wall beside it, with nothing below to join. */
    private static boolean bottom(ServerLevel L, BlockPos p, BlockState s) {
        Direction side = s.getValue(StairRailBlock.RIGHT) ? s.getValue(StairRailBlock.FACING).getClockWise() : s.getValue(StairRailBlock.FACING).getCounterClockWise();
        for (int k = 2; k <= 3; k++) if (L.getBlockState(p.relative(side).below(k)).isSolidRender()) return true;
        return L.getBlockState(p.relative(s.getValue(StairRailBlock.FACING).getOpposite()).relative(side).below()).isSolidRender();     // or it starts where a wall beside the steps stops
    }

    /** Somewhere to stand about three blocks off that can see p. */
    private static double[] view(ServerLevel L, BlockPos p, RandomSource r) {
        BlockPos m = mill.min();
        for (int t = 0; t < 40; t++) {
            double a = r.nextDouble() * Math.PI * 2, far = 3.6 - t * .04, x = p.getX() + .5 + Math.cos(a) * far, z = p.getZ() + .5 + Math.sin(a) * far;
            int fy = m.getY() + (p.getY() < m.getY() ? -7 : Math.floorDiv(p.getY() - m.getY(), 5) * 5) + 1;
            Vec3 eye = new Vec3(x, fy + 1.62, z), to = Vec3.atCenterOf(p);
            BlockPos feet = BlockPos.containing(x, fy, z);
            if (!L.getBlockState(feet).isAir() || !L.getBlockState(feet.above()).isAir()) continue;
            BlockHitResult hit = L.clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
            if (!hit.getBlockPos().equals(p) && hit.getType() != HitResult.Type.MISS) continue;
            return new double[]{x - m.getX(), fy - m.getY(), z - m.getZ(), to.x - m.getX(), to.y - m.getY(), to.z - m.getZ()};
        }
        return null;
    }

    private static void picture(ClientGameTestContext c, TestSingleplayerContext w, String name, double[] v) {
        w.getServer().runOnServer(s -> {
            BlockPos m = mill.min();
            double dx = v[3] - v[0], dy = v[4] - v[1] - 1.62, dz = v[5] - v[2];
            s.getPlayerList().getPlayers().getFirst().teleportTo(FisherMillPortal.millLevel(s), m.getX() + v[0], m.getY() + v[1], m.getZ() + v[2], Set.of(),
                    (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), false);
        });
        c.waitTicks(shot == 0 ? 80 : 16);
        w.getConnection().waitForChunksRender();
        c.takeScreenshot(String.format("joints_%02d_%s", shot++, name));
    }
}
