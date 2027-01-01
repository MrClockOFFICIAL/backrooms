package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.halls.Drift;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.HallsConfig;
import net.lal.backrooms.level1.halls.Lies;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The distance trick as it's played: somebody walking the Halls is moved, by a step of the pattern and no other way; and never with something of their own in view, nor when it's turned off. */
public class LiesClientTest implements FabricClientGameTest {
    private static ServerPlayer p(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = true;
        net.lal.backrooms.level1.halls.Crates.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.getInput().resizeWindow(640, 360);
            c.runOnClient(mc -> mc.options.renderDistance().set(8));
            w.getServer().runOnServer(s -> { HallsConfig g = new HallsConfig(); g.trickLeast = .02; g.trickMost = .03; HallsConfig.set(g); p(s).setGameMode(GameType.SURVIVAL); });
            w.getServer().runOnServer(s -> Level1.enter(p(s)));
            c.waitTicks(200);
            Lies.why = new java.util.concurrent.ConcurrentHashMap<>();
            var r = new java.util.Random(11);
            int moved = 0, walks = 0;
            Vec3 at = null;
            int[] can = new int[4], tried = {0};
            java.util.List<double[]> good = new java.util.ArrayList<>();
            java.util.Map<String, Integer> lit = new java.util.TreeMap<>();
            for (int place = 0; place < 8; place++) {
                int cx = 6 + r.nextInt(30) * 3, cz = 6 + r.nextInt(30) * 3, g0 = 3 - place % 4;
                int f = w.getServer().computeOnServer(s -> {
                    ServerLevel L = Level1.level(s);
                    HallsConfig.get().trick = false;
                    Level1.buildAround(L, cx * 48 + 24, cz * 48 + 24, 3);
                    return stand(L, p(s), cx * 48 + 24, cz * 48 + 24, g0, 0) ? g0 : stand(L, p(s), cx * 48 + 24, cz * 48 + 24, g0 - 1, 0) ? g0 - 1 : 99;      // (Gild is two storeys high)
                });
                if (f == 99) continue;
                c.waitTicks(160);
                good.clear();
                w.getServer().runOnServer(s -> {                                       // how many places there it could happen at, by how much the light may differ
                    ServerLevel L = Level1.level(s);
                    ServerPlayer q = p(s);
                    for (int t = 0; t < 400; t++) {
                        int x = cx * 48 + r.nextInt(72) - 12, z = cz * 48 + r.nextInt(72) - 12, y = Halls.floorY(f);
                        BlockPos b = new BlockPos(x, y, z);
                        if (!L.getBlockState(b).isAir() || !L.getBlockState(b.above()).isAir() || !L.getBlockState(b.below()).isSolidRender()) continue;
                        float yaw = r.nextInt(4) * 90 + (float) r.nextGaussian() * 8;
                        Vec3 eye = new Vec3(x + .5, y + 1.62, z + .5);
                        tried[0]++;
                        var halls = Level1.builder(L).halls;
                        Drift.There plan = new Drift.There() {
                            @Override public net.minecraft.world.level.block.state.BlockState at(int X, int Y, int Z) { return halls.region(Math.floorDiv(X, Halls.SIZE) * 3, Math.floorDiv(Z, Halls.SIZE) * 3).get(X, Y, Z); }
                            @Override public int light(int X, int Y, int Z) { return 0; }
                        }, world = Drift.of(L), unlit = new Drift.There() {
                            @Override public net.minecraft.world.level.block.state.BlockState at(int X, int Y, int Z) { return world.at(X, Y, Z); }
                            @Override public int light(int X, int Y, int Z) { return 0; }
                        };
                        for (int[] d : Drift.WAYS) if (Drift.alike(plan, plan, eye, yaw, d[0], d[1])) {       // the plan says it can: does the world?
                            String said = Drift.alike(unlit, unlit, eye, yaw, d[0], d[1]) ? Drift.same(L, q, eye, yaw, d[0], d[1]) ? "yes" : "seen: " + Drift.why : "blocks: " + Drift.why;
                            lit.merge("PLAN " + said.replaceAll("-?[0-9]+", "#"), 1, Integer::sum);
                        }
                        for (int k = 0; k < 4; k++) {
                            Drift.dim = k == 3 ? 15 : k;
                            boolean ok = false;
                            for (int[] d : Drift.WAYS) if (Drift.same(L, q, eye, yaw, d[0], d[1])) { ok = true; break; }
                            if (ok) { can[k]++; if (k == 0) good.add(new double[]{x + .5, y, z + .5, yaw}); }
                        }
                    }
                    Drift.dim = DIM;
                });
                System.out.printf("[lies] place %d, floor %d: of %d spots it can happen at %s (light the same, 1 off, 2 off, any)%n", place, f, tried[0], java.util.Arrays.toString(can));
                for (double[] g : good.subList(0, Math.min(4, good.size()))) {
                    if (moved >= 3) break;
                    w.getServer().runOnServer(s -> { p(s).teleportTo(Level1.level(s), g[0], g[1], g[2], java.util.Set.of(), (float) g[3], 0, true); HallsConfig.get().trick = true; });
                    c.waitTicks(20);
                    walks++;
                    int was = Lies.moves;
                    c.getInput().holdKey(o -> o.keyUp);
                    for (int k = 0; k < 16 && Lies.moves == was; k++) {
                        Vec3 before = w.getServer().computeOnServer(s -> p(s).position());
                        c.waitTicks(10);
                        at = w.getServer().computeOnServer(s -> p(s).position());
                        if (Lies.moves > was) {
                            double dx = Math.abs(at.x - before.x), dz = Math.abs(at.z - before.z);
                            System.out.printf("[lies] moved by %.1f, %.1f in half a second%n", dx, dz);
                            if (!(near(dx, 48) || near(dx, 0)) || !(near(dz, 40) || near(dz, 0)) || near(dx, 0) && near(dz, 0)) throw new AssertionError("not a step of the pattern: " + dx + ", " + dz);
                            moved++;
                        }
                    }
                    c.getInput().releaseKey(o -> o.keyUp);
                    w.getServer().runOnServer(s -> HallsConfig.get().trick = false);
                    System.out.println("[lies] walk " + walks + ": " + Lies.moves + " so far; " + new java.util.TreeMap<>(Lies.why)); Lies.why.clear();
                }
            }
            lit.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25).forEach(e -> System.out.println("[lies] " + e.getValue() + " " + e.getKey()));
            System.out.println("[lies] moved " + moved + " times in " + walks + " walks");
            if (moved == 0) throw new AssertionError("never moved");
            // something of your own in front of you: it can't happen
            String why = w.getServer().computeOnServer(s -> {
                ServerPlayer q = p(s);
                HallsConfig.get().trick = false;
                BlockPos b = BlockPos.containing(q.getEyePosition().add(q.getLookAngle().multiply(1, 0, 1).normalize().scale(1.6)));
                q.level().setBlockAndUpdate(b, Blocks.GOLD_BLOCK.defaultBlockState());
                for (int[] d : Drift.WAYS) if (Drift.shift(q, d[0], d[1])) return "moved with a block of gold in front of them";
                return "";
            });
            if (!why.isEmpty()) throw new AssertionError(why);
            // turned off
            int was = Lies.moves;
            c.getInput().holdKeyFor(o -> o.keyDown, 100);
            if (Lies.moves != was) throw new AssertionError("moved with the trick turned off");
        } finally { HallsConfig.set(new HallsConfig()); Level1.noEvents = false; net.lal.backrooms.level1.halls.Crates.paused = false; }
    }

    private static final int DIM = 0;

    /** On the nearest bit of open floor to a place. */
    private static boolean stand(ServerLevel L, ServerPlayer p, int x, int z, int f, float yaw) {
        int y = Halls.floorY(f);
        for (int q = 0; q < 12; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
            BlockPos at = new BlockPos(x + a, y, z + b);
            if (Math.max(Math.abs(a), Math.abs(b)) == q && L.getBlockState(at).isAir() && L.getBlockState(at.above()).isAir() && L.getBlockState(at.below()).isSolidRender()) { p.teleportTo(L, at.getX() + .5, y, at.getZ() + .5, java.util.Set.of(), yaw, 0, true); return true; }
        }
        return false;
    }

    /** (They're walking too.) */
    private static boolean near(double d, double step) { return Math.abs(d - step) < 4; }
}
