package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.pools.FloorBlocks;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.pools.Stack;
import net.lal.backrooms.pools.Ways;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Everything that is planned for the whole stack of floors, each by itself: on every floor it touches you can walk all the way round inside its walls; what says it goes both ways does,
 * and what goes one way goes down; no water is anywhere it could leak from; and the lift takes you to the floors it says.
 */
public class PoolWaysClientTest implements FabricClientGameTest {
    /** Only these, by name, and pictures of them (none: everything). */
    private static final String ONLY = System.getenv().getOrDefault("LAL_WAYS", "");

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        PoolConfig.get().layout = "v4";
        Poolrooms.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(c -> c.setSeed("77")).create()) {
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            List<String> bad = new ArrayList<>();
            List<Object[]> shots = new ArrayList<>();
            for (Ways w : Ways.values()) {
                if (!ONLY.isEmpty() && !List.of(ONLY.split(",")).contains(w.name())) continue;
                String r = server.computeOnServer(s -> one(s.getLevel(Poolrooms.KEY), w, shots));
                System.out.println("[ways] " + w + ": " + r);
                if (r.startsWith("BAD")) bad.add(w + ": " + r);
            }
            if (ONLY.isEmpty() || List.of(ONLY.split(",")).contains("LIFT")) {
                System.out.println("[ways] " + lift(ctx, server));
            }
            for (Object[] o : shots) PoolStackClientTest.shoot(ctx, sp, server, (String) o[0], (PoolStackClientTest.View) o[1]);
            if (!bad.isEmpty()) throw new AssertionError(String.join("; ", bad));
        } finally {
            Poolrooms.pauseBuilding = false;
        }
    }

    /** From somewhere to stand in the middle half of its lowest floor, looking the way you can see furthest. */
    private static PoolStackClientTest.View inside(ServerLevel L, Stack.Feature f) {
        PoolStackClientTest.View best = null;
        double far = 0;
        for (int x = f.x0 + f.wide / 5; x <= f.x0 + f.wide * 4 / 5; x += 2)
            for (int z = f.z0 + f.deep / 5; z <= f.z0 + f.deep * 4 / 5; z += 2)
                for (int y = f.lo - 2; y <= f.lo + 2; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!L.getBlockState(p).isAir() || !L.getBlockState(p.above()).isAir() || !L.getBlockState(p.below()).isCollisionShapeFullBlock(L, p.below())) continue;
                    for (int a = 0; a < 16; a++) {
                        double sx = Math.cos(a * Math.PI / 8 + 0.2), sz = Math.sin(a * Math.PI / 8 + 0.2), d = 1;
                        while (d < 40 && L.getBlockState(BlockPos.containing(x + 0.5 + sx * d, y + 1.6, z + 0.5 + sz * d)).isAir()) d++;
                        if (d > far) {
                            far = d;
                            best = PoolStackClientTest.look(x + 0.5, y, z + 0.5, x + 0.5 + sx * d, y + 1.3 - d * 0.06, z + 0.5 + sz * d);
                        }
                    }
                }
        return best;
    }

    private static String one(ServerLevel L, Ways w, List<Object[]> shots) {
        Stack s = Poolrooms.stack(L);
        int span = w.sampleSpan(), top = w.sampleTop(s.count, span), rx = 40 + w.ordinal() % 8, rz = 40 + w.ordinal() / 8;
        long t = System.nanoTime();
        Stack.Feature f = s.sample(w, rx, rz, top, span);
        double ms = (System.nanoTime() - t) / 1e6;
        String n = "way_" + w.name().toLowerCase(Locale.ROOT);
        double cx = f.x0 + f.wide / 2.0, cz = f.z0 + f.deep / 2.0;
        if (w.small()) {
            shots.add(new Object[]{n + "_top", PoolStackClientTest.look(f.x0 + 0.7, f.hi + 0.3, f.z0 + 0.7, cx, f.hi - (w.bothWays() ? 3 : 5), cz)});
            shots.add(new Object[]{n + "_foot", PoolStackClientTest.look(f.x0 + f.wide - 0.7, f.lo + 0.3, f.z0 + f.deep - 0.7, cx, f.lo + 3, cz)});
        } else if (span > 1) {
            if (w == Ways.MOSAIC || w == Ways.WATER_TOWER) shots.add(new Object[]{n + "_top", PoolStackClientTest.look(cx, f.hi + 3, f.z0 + f.deep * 0.32, cx, f.lo, cz)});       // (from over the hole: a wall is in the way)
            else shots.add(new Object[]{n + "_top", PoolStackClientTest.look(f.x0 + 4.5, f.hi + 2.5, f.z0 + 4.5, cx + f.wide * 0.15, f.hi - 18, cz + f.deep * 0.15)});
            shots.add(new Object[]{n + "_foot", PoolStackClientTest.look(f.x0 + f.wide - 5.5, f.lo + 1.5, f.z0 + f.deep - 5.5, cx - f.wide * 0.1, f.lo + 14, cz - f.deep * 0.1)});
        } else shots.add(new Object[]{n, PoolStackClientTest.look(f.x0 + 1.5, f.lo + 1.6, f.z0 + 1.5, cx, f.lo + 0.2, cz)});
        if (w.area() || span > 1 && !w.small()) {
            PoolStackClientTest.View in = inside(L, f);
            if (in != null) shots.add(new Object[]{n + "_in", in});
        }
        StringBuilder bad = new StringBuilder();
        Leaks k = new Leaks().scan(L, f.x0 - 1, f.z0 - 1, f.x0 + f.wide + 1, f.z0 + f.deep + 1, Math.max(-63, f.lo - 44), Math.min(318, f.hi + 46));
        if (!k.found.isEmpty()) bad.append(" leaks: ").append(k);
        StackWalk walk = new StackWalk(L, rx, rz);
        int x = f.x0 - rx * 128, z = f.z0 - rz * 128, up = walk.stand(x, z, f.hi), down = walk.stand(x, z, f.lo);
        if (up < 0 || down < 0) return "BAD nowhere to stand in its corners" + bad;
        for (int q = f.top; q <= f.bottom; q++) {
            int here = walk.stand(x, z, s.walk(q));
            BitSet out = walk.flood(here, false), back = walk.flood(here, true);
            int miss = 0;
            for (int u = 0; u < f.wide; u++) for (int v = 0; v < f.deep; v++) if (f.edge(u, v) == 0 && w.door(f, u, v)) {
                int p = walk.stand(x + u, z + v, s.walk(q));
                if (p < 0 || !out.get(p) || !back.get(p)) {
                    if (miss++ == 0) bad.append(" on floor ").append(q).append(" you cannot get round: ").append(u).append(",").append(v);
                }
            }
            if (miss > 0) bad.append(" and ").append(miss - 1).append(" more");
        }
        boolean goes = walk.flood(up, false).get(down), comes = walk.flood(up, true).get(down);
        if (w != Ways.LIFT && w.joins() && !goes) bad.append(" you cannot get down it");
        if (w != Ways.LIFT && w.bothWays() && !comes) bad.append(" you cannot get up it");
        if (!w.bothWays() && w.small() && w.joins() && comes) bad.append(" (it goes up as well)");
        return (bad.isEmpty() ? "good" : "BAD" + bad) + String.format(Locale.ROOT, "; %d floors, %d x %d, %.0f ms, %s", span, f.wide, f.deep, ms, k);
    }

    /** You press a mark in the car, and are on that floor; a mark it does not go to does nothing. */
    private static String lift(ClientGameTestContext ctx, TestServerContext server) {
        int[] y = server.computeOnServer(sv -> {
            ServerLevel L = sv.getLevel(Poolrooms.KEY);
            Stack s = Poolrooms.stack(L);
            Stack.Feature f = s.of(40 + Ways.LIFT.ordinal() % 8, 40 + Ways.LIFT.ordinal() / 8).getFirst();
            Poolrooms.ensure(L, Math.floorDiv(f.x0, 64), Math.floorDiv(f.z0, 64), Poolrooms.FLOOR + f.top);
            for (BlockPos p : BlockPos.betweenClosed(new BlockPos(f.x0, f.hi, f.z0), new BlockPos(f.x0 + f.wide, f.hi + 3, f.z0 + f.deep))) {
                BlockState b = L.getBlockState(p);
                if (!b.is(FloorBlocks.LIFT_PANEL)) continue;
                var pl = sv.getPlayerList().getPlayers().getFirst();
                pl.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                BlockPos in = p.relative(b.getValue(FloorBlocks.Plate.FACING)).below();
                pl.teleportTo(L, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                boolean no = FloorBlocks.LiftPanel.press(L, p, b, 7), go = FloorBlocks.LiftPanel.press(L, p, L.getBlockState(p), f.bottom);
                if (no || !go) throw new AssertionError("the lift's buttons: " + no + " " + go);
                return new int[]{f.hi, f.lo};
            }
            throw new AssertionError("no panel in the lift");
        });
        ctx.waitTicks(150);
        double at = server.computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getY());
        if (Math.abs(at - y[1]) > 1.5) throw new AssertionError("the lift went from " + y[0] + " to " + at + ", not " + y[1]);
        return "the lift goes from " + y[0] + " to " + at;
    }
}
