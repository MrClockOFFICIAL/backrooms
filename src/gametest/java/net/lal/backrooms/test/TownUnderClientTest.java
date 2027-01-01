package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.clock.ClockBlocks;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.ClockRdd;
import net.lal.backrooms.clock.TownGate;
import net.lal.backrooms.clock.TownCheck;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownWorks;
import net.lal.backrooms.clock.TownWorks.Wheel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Under the town: every room, hall and gallery can be walked to and back; every wheel in the way leaves time to pass, even in the thirteenth hour; what it hits it hurts; and the soldiers' machine under the Base. */
public class TownUnderClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        int wrong = 0;
        String seeds = System.getenv("CLOCK_SEEDS");
        for (String q : (seeds == null || seeds.isEmpty() ? "1234,7,-99" : seeds).split(",")) {
            long seed = Long.parseLong(q);
            var l = TownCheck.under(seed);
            System.out.println("[under] seed " + seed + ": " + l.get(0) + ", wrong " + (l.size() - 1));
            var by = new java.util.TreeMap<String, Integer>();
            l.stream().skip(1).forEach(s -> by.merge(s.replaceAll("[-0-9]+/.*", ""), 1, Integer::sum));
            System.out.println("[under]   by kind " + by);
            l.stream().skip(1).limit(25).forEach(s -> System.out.println("[under]   " + s));
            wrong += l.size() - 1;
        }
        if ("1".equals(System.getenv("CLOCK_CHECK"))) return;
        // the ones across the walks: how long the gap is, in real ticks, when the machines run and when they race
        double least = 1e9, most = 0;
        int idle = 0;
        for (int k = 0; k < 12; k++) for (int i = 0; i < 3; i++) for (Wheel w : TownWorks.hall(k, i)) if (w.hurts() && !w.flat()) {
            Vec3 at = new Vec3(w.x(), TownWorks.WALK, w.z());
            int run = 0, best = 0, worst = 0, bad = 0;
            for (int t = 0; t < 4000; t++) {
                if (TownWorks.hits(w, t / 3.0 + 1000, at, 1.8)) { bad++; worst = Math.max(worst, bad); run = 0; } else { run++; bad = 0; best = Math.max(best, run); }
            }
            if (worst == 0) { System.out.println("[under] never in the way: hall " + k + "/" + i + " " + w); idle++; }
            least = Math.min(least, best);
            most = Math.max(most, worst);
        }
        System.out.println("[under] the shortest gap is " + least + " ticks, the longest wait " + most);
        System.out.println("[under] wheels that never reach the walk they stand by: " + idle);
        check(least >= 22 && least / 2.5 >= 8, "a wheel leaves no time to get by: " + least);
        check(most <= 120, "a wheel stands in the way too long: " + most);
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamemode survival @p");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(6); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            // stand in a wheel's way
            Wheel w = null;
            for (int k = 0; k < 12 && w == null; k++) for (Wheel q : TownWorks.hall(k, 0)) {
                if (w != null || !q.hurts() || q.flat()) continue;
                for (int t = 0; t < 200 && w == null; t++) if (TownWorks.hits(q, t, new Vec3(q.x(), TownWorks.WALK, q.z()), 1.8)) w = q;
            }
            check(w != null, "no wheel crosses a walk");
            Wheel wheel = w;
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.2f %d %.2f", w.x(), TownWorks.WALK, w.z()));
            server.runCommand("gamerule advance_time true");
            float low = 20;
            int since = server.computeOnServer(s -> s.getTickCount());
            for (int t = 0; t < 400 && low == 20 && server.computeOnServer(s -> s.getTickCount()) - since < 400; t++) { ctx.waitTicks(5); low = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getHealth()); }
            System.out.println("[under] in the way of a wheel: health " + low + server.computeOnServer(s -> { var q = s.getPlayerList().getPlayers().get(0); var L = ClockDimension.level(s);
                double t = TownWorks.time(L.getDefaultClockTime(), -1, 1); int n = 0; for (int i = 0; i < 200; i++) if (TownWorks.hits(wheel, t + i, q.position(), q.getBbHeight())) n++;
                return " at " + q.position() + " " + q.gameMode() + " in " + q.level().dimension().identifier() + ", clock " + L.getDefaultClockTime() + ", " + (s.getTickCount() - since) + " ticks, in reach " + n + " of the next 200, " + s.getWorldData().getDifficulty(); }));
            check(low < 20 && low > 0, "the wheel should hurt and not kill at once: " + low);
            server.runCommand("gamemode creative @p");
            // the soldiers' machine: nothing without power, nothing without its breakers, thirty seconds with both, and then it's all to do again
            TownPlan plan = server.computeOnServer(s -> TownPlan.of(ClockDimension.level(s)));
            BlockPos r = TownGate.ring(plan), lever = TownGate.lever(plan), gen = TownGate.generator(plan);
            System.out.println("[under] the machine is at " + r.toShortString());
            // the generator and the ladders: what's there, and that a world from before them gets them, without touching a ladder somebody put up
            BlockPos foot = lever.offset(-40, 3, -5), mine = gen.offset(-3, 0, -3);
            go(ctx, server, gen.getX() + .4, gen.getY() + .1, gen.getZ() - 2, gen.getX() - .1, gen.getY() + .8, gen.getZ() + .5);
            ctx.waitTicks(40);
            shot(ctx, "under_generator_off");
            server.runOnServer(s -> {
                var L = ClockDimension.level(s);
                check(L.getBlockState(gen).is(TownGate.GEN) && L.getBlockState(gen.west()).is(TownGate.GEN), "no new generator: " + L.getBlockState(gen) + " " + L.getBlockState(gen.west()));
                var ladder = net.minecraft.world.level.block.Blocks.LADDER.defaultBlockState();
                L.setBlock(gen, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                check(L.getBlockState(gen.west()).isAir(), "half a generator stood by itself");
                L.setBlock(gen, net.lal.backrooms.rdd.Rdd.GENERATOR_BLOCK[0].defaultBlockState(), 3);
                fill((net.lal.backrooms.rdd.RddGenerator) L.getBlockEntity(gen));
                check(L.getBlockState(foot).is(net.lal.backrooms.level0.HomeBlocks.METAL_LADDER), "the Base's ladder is " + L.getBlockState(foot));
                L.setBlock(foot, ladder, 18);
                L.setBlock(mine, ladder, 18);
                for (BlockPos q : new BlockPos[]{gen, foot, mine}) TownGate.look(net.minecraft.world.level.ChunkPos.containing(q));
            });
            ctx.waitTicks(20);
            server.runOnServer(s -> {
                var L = ClockDimension.level(s);
                check(L.getBlockState(gen).is(TownGate.GEN) && L.getBlockState(gen.west()).is(TownGate.GEN), "an old town keeps its old generator: " + L.getBlockState(gen));
                var g = (net.lal.backrooms.rdd.RddGenerator) L.getBlockEntity(gen);
                check(g.buffer() == 400, "its power went with it: " + g.buffer());
                check(L.getBlockState(foot).is(net.lal.backrooms.level0.HomeBlocks.METAL_LADDER), "an old town keeps its wooden ladder");
                check(L.getBlockState(mine).is(net.minecraft.world.level.block.Blocks.LADDER), "somebody's own ladder was taken for the town's");
                L.setBlock(mine, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                g.draw(400);
                g.store(new int[]{4000, 0});                                          // coal in it: it goes
            });
            ctx.waitTicks(60);
            shot(ctx, "under_generator_on");
            check(server.computeOnServer(s -> ClockDimension.level(s).getBlockState(gen).getValue(net.lal.backrooms.rdd.RddBlocks.Generator.LIT)), "coal in it, and it doesn't go");
            for (int i = 0; i < 30; i++) { ctx.waitTicks(2); server.runOnServer(s -> ((net.lal.backrooms.rdd.RddGenerator) ClockDimension.level(s).getBlockEntity(gen)).draw(400)); ctx.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of(String.format(Locale.ROOT, "gen_%02d", i)).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("screenshots/gate"))); }
            server.runOnServer(s -> ((net.lal.backrooms.rdd.RddGenerator) ClockDimension.level(s).getBlockEntity(gen)).store(new int[]{0, 0}));
            int way = server.computeOnServer(s -> ClockDimension.level(s).getBlockState(foot).getValue(net.minecraft.world.level.block.LadderBlock.FACING).getStepZ());
            go(ctx, server, foot.getX() + 1.6, foot.getY(), foot.getZ() + .5 + way * .8, foot.getX() + .5, foot.getY() + 1.8, foot.getZ() + .5 - way * .3);
            ctx.waitTicks(40);
            shot(ctx, "under_base_ladder");
            BlockPos up = new BlockPos(4, 0, -7);
            int top = server.computeOnServer(s -> { var L = ClockDimension.level(s); L.getChunk(up); int n = 0; for (int y = L.getMaxY(); y > 0 && n == 0; y--) if (L.getBlockState(up.atY(y)).is(net.lal.backrooms.clock.TownBlocks.get("brass_ladder"))) n = y; return n; });
            check(top > 0, "no brass ladder in the tower");
            go(ctx, server, 1.5, top - 5, -5.5, 4.5, top - 3.5, -6.5);
            ctx.waitTicks(60);
            shot(ctx, "under_brass_ladder");
            go(ctx, server, lever.getX() - 1.5, lever.getY(), lever.getZ() + .5, r.getX() + .5, r.getY() + 2, r.getZ());
            String said = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                StringBuilder o = new StringBuilder();
                use(L, p, lever);
                o.append(TownGate.warming(L));                                                   // nothing in the generator
                if (L.getBlockEntity(gen) instanceof net.lal.backrooms.rdd.RddGenerator g) { fill(g); o.append(" generator"); }
                for (int i = 0; i < 3; i++) {
                    use(L, p, lever);
                    o.append(" ").append(TownGate.warming(L)).append("/").append(TownGate.thrown(L, plan));
                    use(L, p, TownGate.breaker(plan, i));
                }
                use(L, p, lever);
                return o.append(" ").append(TownGate.warming(L) > 0).append(" ").append(TownGate.left(L)).toString();
            });
            System.out.println("[under] the machine: " + said);
            check(said.equals("0 generator 0/0 0/1 0/2 true 0"), "the machine's steps: " + said);
            int left = 0;
            for (int t = 0; t < 120 && left == 0; t++) { ctx.waitTicks(5); left = server.computeOnServer(s -> TownGate.left(ClockDimension.level(s))); }
            check(left > 0, "it never opened");
            ctx.waitTicks(30);
            shot(ctx, "under_portal");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.1f %d %.1f", r.getX() + .5, r.getY(), r.getZ() + 1.5));
            ctx.waitTicks(30);
            String home = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().toString());
            check(home.equals("minecraft:overworld"), "the portal should lead to the overworld, not " + home);
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.1f %d %.1f", lever.getX() - .5, lever.getY(), lever.getZ() + .5));
            int open = 1, from = server.computeOnServer(q -> q.getTickCount());
            for (int t = 0; t < 900 && open > 0 && server.computeOnServer(q -> q.getTickCount()) - from < 700; t++) { ctx.waitTicks(10); open = server.computeOnServer(s -> TownGate.left(ClockDimension.level(s))); }
            check(open == 0 && !server.computeOnServer(s -> ClockDimension.level(s).getBlockState(r).is(ClockBlocks.CLOCK_CRACK)), "the portal should shut after thirty seconds");
            check(server.computeOnServer(s -> TownGate.thrown(ClockDimension.level(s), plan)) == 0, "the breakers should trip when it shuts");
        }
        check(wrong == 0, wrong + " places under the town can't be got to");
    }

    private static void fill(net.lal.backrooms.rdd.RddGenerator g) {
        try {
            var f = net.lal.backrooms.rdd.RddGenerator.class.getDeclaredField("buffer");
            f.setAccessible(true);
            f.setInt(g, 400);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static net.minecraft.world.phys.BlockHitResult hit(BlockPos q) { return new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(q), net.minecraft.core.Direction.SOUTH, q, false); }

    private static void use(net.minecraft.server.level.ServerLevel L, ServerPlayer p, BlockPos q) { L.getBlockState(q).useWithoutItem(L, p, hit(q)); }

    static void go(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y - 1.62, dz = tz - z;
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
        ctx.waitTicks(60);
        for (int i = 0; i < 60; i++) { boolean[] ok = {false}; ctx.runOnClient(mc -> ok[0] = mc.levelRenderer.hasRenderedAllSections()); if (ok[0]) break; ctx.waitTicks(5); }
    }

    static void shot(ClientGameTestContext ctx, String n) { ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots"))); }
}
