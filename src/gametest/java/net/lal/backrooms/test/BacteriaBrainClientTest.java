package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaBrain;
import net.lal.backrooms.bacteria.BacteriaBrain.Mood;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.bacteria.BacteriaEntities;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.bacteria.BacteriaNoise;
import net.lal.backrooms.bacteria.BacteriaSpawner;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Bacteria's mind: how it hears (a sprint is heard where a footstep isn't, walls cut it, a single step never starts a hunt),
 * how long it takes to notice you (slower far off and in the dark), what a hunt becomes once you are lost (search, then wander),
 * that it never spawns in view, never stays stuck, passes a 2-high gap in a crawl and can't pass a 1-high one, and what five
 * hunting at once cost the server's tick.
 */
public class BacteriaBrainClientTest implements FabricClientGameTest {
    /** The arena: a serpentine tunnel (3 wide, 4 high) cut into a block of stone. */
    static final BlockPos B = new BlockPos(2000, -60, 2300);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        BacteriaConfig cfg = BacteriaConfig.get();
        cfg.spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set 6000");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> serpentine(s.overworld()));
            tp(ctx, server, B.getX() + 2.5, B.getY(), B.getZ() + 3.5);
            ctx.waitTicks(30);

            // ---- hearing: a sprint is heard, a step isn't (at the same distance); walls cut it; one step never starts a hunt
            BacteriaEntity b = server.computeOnServer(s -> put(s, B.getX() + 2.5, B.getY(), B.getZ() + 20.5, 180));
            server.runOnServer(s -> b.brain.hold(100000));
            tp(ctx, server, B.getX() + 55.5, B.getY(), B.getZ() + 3.5);                   // the player is shut away: only the noises are tested here
            ctx.waitTicks(5);
            emit(server, B.getX() + 2.5, B.getY(), B.getZ() + 14.5, 8, BacteriaNoise.Kind.WALK);          // 6 blocks, a walking step
            ctx.waitTicks(6);
            check(server.computeOnServer(s -> b.brain.mood()) == Mood.WANDER, "a walking step 6 blocks away made it stop: " + server.computeOnServer(s -> b.brain.describe()));
            emit(server, B.getX() + 2.5, B.getY(), B.getZ() + 14.5, 1, BacteriaNoise.Kind.WALK);          // a sneak
            ctx.waitTicks(6);
            check(server.computeOnServer(s -> b.brain.suspicion()) < cfg.suspicionListen, "a sneak was heard");
            emit(server, B.getX() + 2.5, B.getY(), B.getZ() + 14.5, 16, BacteriaNoise.Kind.SPRINT);       // a sprint
            ctx.waitTicks(6);
            check(server.computeOnServer(s -> b.brain.mood()) == Mood.LISTEN, "a sprint 6 blocks away wasn't heard: " + server.computeOnServer(s -> b.brain.describe()));
            check(server.computeOnServer(s -> b.brain.mood()) != Mood.HUNT, "one sprint started a hunt");
            System.out.println("[bacteria-test] hearing: walk 6 blocks: ignored; sneak: ignored; sprint: listens (" + server.computeOnServer(s -> b.brain.describe()) + ")");
            // even a sprint right next to it only makes it listen and look: a single footstep never starts a chase
            server.runOnServer(s -> { b.brain.forceMood(Mood.WANDER); b.brain.forceGuess(null, 0); b.brain.hold(100000); });
            emit(server, B.getX() + 2.5, B.getY(), B.getZ() + 18.5, 16, BacteriaNoise.Kind.SPRINT);
            ctx.waitTicks(6);
            check(server.computeOnServer(s -> b.brain.mood()) != Mood.HUNT, "a single footstep right beside it started a hunt");
            // through a wall the reach is halved: a sprint 10 blocks away behind a wall is not heard
            server.runOnServer(s -> {
                b.brain.forceMood(Mood.WANDER); b.brain.forceGuess(null, 0); b.brain.hold(100000);
                for (BlockPos q : BlockPos.betweenClosed(B.offset(0, 0, 25), B.offset(6, 3, 25))) if (!s.overworld().getBlockState(q).isAir()) {}
            });
            double behind = server.computeOnServer(s -> {
                BacteriaNoise.Heard open = BacteriaNoise.hear(s.overworld(), new BacteriaNoise.Event(0, 1, new Vec3(B.getX() + 2.5, B.getY(), B.getZ() + 8.5), 16, BacteriaNoise.Kind.SPRINT, null),
                        new Vec3(B.getX() + 2.5, B.getY() + 1, B.getZ() + 20.5), s.overworld().getRandom());
                // the same distance, but through the stone beside the tunnel
                BacteriaNoise.Heard walled = BacteriaNoise.hear(s.overworld(), new BacteriaNoise.Event(0, 1, new Vec3(B.getX() + 12.5, B.getY(), B.getZ() + 20.5), 16, BacteriaNoise.Kind.SPRINT, null),
                        new Vec3(B.getX() + 2.5, B.getY() + 1, B.getZ() + 20.5), s.overworld().getRandom());
                System.out.println("[bacteria-test] sprint 12 blocks away: open " + (open == null ? "not heard" : "heard, walls " + open.walls())
                        + "; through the rock beside it: " + (walled == null ? "not heard" : "heard, walls " + walled.walls() + ", reach " + walled.reach()));
                return (open != null ? 1 : 0) + (walled == null ? 10 : 0);
            });
            check(behind == 11, "wall muffling: open should be heard and walled not (" + behind + ")");

            // ---- noticing: slower far off, standing still, crouching and in the dark; faster close, running, with a flashlight
            double[] t = server.computeOnServer(s -> {
                ServerPlayer p = player(s);
                double sight = cfg.sightRange;
                p.teleportTo(B.getX() + 2.5, B.getY(), B.getZ() + 3.5);
                double near = BacteriaBrain.noticeSeconds(p, 6, sight, cfg), far = BacteriaBrain.noticeSeconds(p, 40, sight, cfg);
                p.setShiftKeyDown(true);
                double crouch = BacteriaBrain.noticeSeconds(p, 20, sight, cfg);
                p.setShiftKeyDown(false);
                double stand = BacteriaBrain.noticeSeconds(p, 20, sight, cfg);
                p.teleportTo(B.getX() + 55.5, B.getY(), B.getZ() + 3.5);            // the sealed dark chamber
                double dark = BacteriaBrain.noticeSeconds(p, 20, sight, cfg);
                p.teleportTo(B.getX() + 2.5, B.getY(), B.getZ() + 3.5);
                return new double[]{near, far, crouch, stand, dark};
            });
            System.out.printf(Locale.ROOT, "[bacteria-test] noticing: close %.2fs, far %.2fs, crouching %.2fs, standing %.2fs, dark %.2fs (all at 20 blocks bar close/far)%n", t[0], t[1], t[2], t[3], t[4]);
            check(t[1] > t[0] + 0.5, "noticing isn't slower far away");
            check(t[2] > t[3], "noticing isn't slower when crouching");
            check(t[4] > t[3] * 1.2, "noticing isn't slower in the dark (dark " + t[4] + " lit " + t[3] + ")");
            check(t[0] >= cfg.noticeMinSeconds && t[1] <= cfg.noticeMaxSeconds * 1.5 + 0.01, "noticing times out of range");

            // a real one: in view down the corridor, it stops, takes you in, and hunts, after the notice time and not before
            // (from more than 14 blocks it may turn and leave instead, one time in five: off here, and certain in the check after)
            double retreat = cfg.falseRetreatChance;
            cfg.falseRetreatChance = 0;
            tp(ctx, server, B.getX() + 2.5, B.getY(), B.getZ() + 3.5);
            ctx.waitTicks(10);
            server.runOnServer(s -> { b.brain.forceMood(Mood.WANDER); b.brain.forceGuess(null, 0); b.brain.hold(100000); b.teleportTo(B.getX() + 2.5, B.getY(), B.getZ() + 18.5); });
            server.runOnServer(s -> b.setYRot(180));
            int firstSeen = -1, hunted = -1, noticing = -1;
            List<String> trace = new ArrayList<>();
            for (int i = 0; i < 160 && hunted < 0; i++) {
                ctx.waitTick();
                Mood m = server.computeOnServer(s -> b.brain.mood());
                if (trace.isEmpty() || !trace.get(trace.size() - 1).startsWith(m.name())) trace.add(m + "@" + i);
                if (m == Mood.NOTICE && noticing < 0) noticing = i;
                if (m == Mood.HUNT) hunted = i;
            }
            System.out.println("[bacteria-test] in view 15 blocks away " + trace + ": stopped to notice after " + noticing + " ticks, hunting after " + hunted + " ticks");
            check(noticing >= 0, "it never stopped to look");
            check(hunted > noticing, "it hunted without noticing first: " + trace);
            check(hunted >= 10 && hunted <= 4.6 * 20, "noticing took " + hunted + " ticks");
            // the false retreat: it takes you in the same way, then turns and leaves instead of hunting
            cfg.falseRetreatChance = 1;
            server.runOnServer(s -> { b.brain.forceMood(Mood.WANDER); b.brain.forceGuess(null, 0); b.brain.hold(100000); b.teleportTo(B.getX() + 2.5, B.getY(), B.getZ() + 18.5); });
            server.runOnServer(s -> b.setYRot(180));
            List<String> left = new ArrayList<>();
            for (int i = 0; i < 160 && !(left.size() > 1 && left.get(left.size() - 2).startsWith("NOTICE")); i++) {
                ctx.waitTick();
                Mood m = server.computeOnServer(s -> b.brain.mood());
                if (left.isEmpty() || !left.get(left.size() - 1).startsWith(m.name())) left.add(m + "@" + i);
            }
            BacteriaBrain.Act after = server.computeOnServer(s -> b.brain.act());
            System.out.println("[bacteria-test] false retreat " + left + " " + after);
            check(left.size() > 1 && left.get(left.size() - 1).startsWith("WANDER") && after == BacteriaBrain.Act.FALSE_RETREAT, "it should have turned and left: " + left + " " + after);
            cfg.falseRetreatChance = retreat;
            server.runOnServer(s -> b.discard());

            // ---- losing the player: the hunt ends in a search, and the search in wandering again
            cfg.searchMinSeconds = 3; cfg.searchMaxSeconds = 4;
            BacteriaEntity h = server.computeOnServer(s -> put(s, B.getX() + 2.5, B.getY(), B.getZ() + 14.5, 180));
            server.runOnServer(s -> h.hunt(player(s)));
            ctx.waitTicks(30);
            check(server.computeOnServer(s -> h.brain.mood()) == Mood.HUNT, "didn't hunt");
            tp(ctx, server, B.getX() + 55.5, B.getY(), B.getZ() + 3.5);                         // far off, behind rock
            List<Mood> seq = new ArrayList<>();
            for (int i = 0; i < 20 * 40; i++) {
                ctx.waitTick();
                Mood m = server.computeOnServer(s -> h.brain.mood());
                if (seq.isEmpty() || seq.get(seq.size() - 1) != m) seq.add(m);
                if (m == Mood.WANDER) break;
            }
            System.out.println("[bacteria-test] lost the player: " + seq);
            check(seq.contains(Mood.SEARCH) && seq.get(seq.size() - 1) == Mood.WANDER, "hunt -> search -> wander didn't happen: " + seq);
            check(seq.indexOf(Mood.SEARCH) > seq.indexOf(Mood.HUNT), "search came before the hunt ended");
            server.runOnServer(s -> h.discard());
            cfg.searchMinSeconds = 30; cfg.searchMaxSeconds = 90;

            // ---- never spawns in view, never nearer than the minimum
            tp(ctx, server, B.getX() + 2.5, B.getY(), B.getZ() + 3.5);
            int spawned = 0;
            for (int i = 0; i < 6; i++) {
                int fi = i;
                Vec3[] res = server.computeOnServer(s -> {
                    BacteriaEntity n = BacteriaSpawner.spawnFor(s.overworld(), player(s), false);
                    if (n == null) return null;
                    Vec3[] r = {n.position(), player(s).position()};
                    boolean seen = PlayerObservation.couldSee(player(s), n.getEyePosition(), 80);
                    n.discard();
                    return seen ? new Vec3[]{n.position(), null} : r;
                });
                if (res == null) continue;
                spawned++;
                check(res[1] != null, "spawned in the player's view");
                check(res[0].distanceTo(res[1]) >= cfg.minSpawnDistance - 1, "spawned too near: " + res[0].distanceTo(res[1]));
            }
            System.out.println("[bacteria-test] spawning: " + spawned + " of 6 tries placed one, all out of sight and at least " + cfg.minSpawnDistance + " blocks away");
            check(spawned > 0, "it never found a place to spawn in the serpentine");

            // ---- the chase: it walks the whole serpentine and is never stuck for more than a few seconds
            {
                BacteriaEntity c = server.computeOnServer(s -> put(s, B.getX() + 50.5, B.getY(), B.getZ() + 50.5, 0));
                server.runOnServer(s -> c.hunt(player(s)));
                int reached = -1;
                for (int i = 0; i < 20 * 120 && reached < 0; i++) {
                    ctx.waitTick();
                    if (server.computeOnServer(s -> c.distanceTo(player(s)) < 2.5f)) reached = i;
                }
                int stuck = server.computeOnServer(s -> c.brain.stuckMax);
                System.out.println("[bacteria-test] chase through the serpentine: reached the player after " + reached + " ticks, longest stuck " + stuck + " ticks");
                check(reached >= 0, "it never got to the player");
                check(stuck <= 100, "stuck for " + stuck + " ticks");
                server.runOnServer(s -> c.discard());
            }

            // ---- crawling: through a 2-high gap, not under a 1-high one
            {
                server.runOnServer(s -> gaps(s.overworld()));
                tp(ctx, server, B.getX() + 102.5, B.getY(), B.getZ() + 34.5);
                BacteriaEntity c = server.computeOnServer(s -> put(s, B.getX() + 102.5, B.getY(), B.getZ() + 4.5, 0));
                server.runOnServer(s -> c.hunt(player(s)));
                boolean crawled = false;
                double crawlSpeed = 0, walkSpeed = 0;
                int walkN = 0, crawlN = 0;
                Vec3 prev = server.computeOnServer(s -> c.position());
                int reached = -1;
                for (int i = 0; i < 20 * 60 && reached < 0; i++) {
                    ctx.waitTick();
                    Vec3 now = server.computeOnServer(s -> c.position());
                    boolean cr = server.computeOnServer(s -> c.crawling());
                    double v = now.subtract(prev).horizontalDistance();
                    if (cr && v > 0.02) { crawled = true; crawlSpeed += v; crawlN++; }
                    else if (!cr && v > 0.15) { walkSpeed += v; walkN++; }
                    prev = now;
                    if (server.computeOnServer(s -> c.distanceTo(player(s)) < 2.5f)) reached = i;
                }
                System.out.printf(Locale.ROOT, "[bacteria-test] 2-high gap: crawled %b, reached the player after %d ticks; speed standing %.3f, crawling %.3f (%.0f%%)%n",
                        crawled, reached, walkN == 0 ? 0 : walkSpeed / walkN, crawlN == 0 ? 0 : crawlSpeed / crawlN, walkN == 0 || crawlN == 0 ? 0 : 100 * (crawlSpeed / crawlN) / (walkSpeed / walkN));
                check(crawled, "it never crawled");
                check(crawlN > 20 && walkN > 20 && crawlSpeed / crawlN < 0.7 * walkSpeed / walkN && crawlSpeed / crawlN > 0.2 * walkSpeed / walkN, "crawl speed isn't about 40% of walking");
                check(reached >= 0, "it didn't get through a 2-high gap");
                check(server.computeOnServer(s -> c.getBbHeight()) > 2.5f || server.computeOnServer(s -> c.crawling()), "wrong size after the gap");
                server.runOnServer(s -> c.discard());
                // a 1-high gap: no way through
                tp(ctx, server, B.getX() + 112.5, B.getY(), B.getZ() + 34.5);
                BacteriaEntity d = server.computeOnServer(s -> put(s, B.getX() + 112.5, B.getY(), B.getZ() + 4.5, 0));
                server.runOnServer(s -> d.hunt(player(s)));
                double closest = 99;
                for (int i = 0; i < 20 * 25; i++) {
                    ctx.waitTick();
                    closest = Math.min(closest, server.computeOnServer(s -> (double) d.distanceTo(player(s))));
                }
                System.out.printf(Locale.ROOT, "[bacteria-test] 1-high gap: closest it got %.1f blocks%n", closest);
                check(closest > 4, "it got through (or under) a 1-high gap: " + closest);
                server.runOnServer(s -> d.discard());
            }

            // ---- /bacteria debug labels each one; five hunting at once and the server tick
            {
                server.runOnServer(s -> net.lal.backrooms.bacteria.BacteriaDebug.set(player(s), true));        // what /bacteria debug on does for an op
                tp(ctx, server, B.getX() + 2.5, B.getY(), B.getZ() + 3.5);
                List<BacteriaEntity> five = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    int k = i;
                    five.add(server.computeOnServer(s -> put(s, B.getX() + 2.5 + (k % 2) * 6, B.getY(), B.getZ() + 40.5 + k, 0)));
                }
                server.runOnServer(s -> five.forEach(f -> f.hunt(player(s))));
                ctx.waitTicks(20);
                System.out.println("[bacteria-test] debug on for the player: " + server.computeOnServer(s -> net.lal.backrooms.bacteria.BacteriaDebug.on(player(s))));
                String label = server.computeOnServer(s -> five.get(0).getCustomName() == null ? "" : five.get(0).getCustomName().getString());
                System.out.println("[bacteria-test] debug label: '" + label + "'");
                check(label.contains("HUNT"), "no debug label above it: '" + label + "'");
                long[] ns = new long[1];
                double worst = 0, sum = 0;
                for (int i = 0; i < 100; i++) {
                    ctx.waitTick();
                    double ms = server.computeOnServer(s -> s.getAverageTickTimeNanos() / 1e6);
                    sum += ms;
                    worst = Math.max(worst, ms);
                }
                System.out.printf(Locale.ROOT, "[bacteria-test] five hunting: average server tick %.2f ms (worst running average %.2f ms)%n", sum / 100, worst);
                check(sum / 100 < 30, "server tick too slow with five Bacteria: " + sum / 100);
                server.runOnServer(s -> net.lal.backrooms.bacteria.BacteriaDebug.set(player(s), false));
                server.runOnServer(s -> five.forEach(BacteriaEntity::discard));
            }
        }
    }

    // ------------------------------------------------------------------ the arena

    static void serpentine(ServerLevel O) {
        fill(O, B.offset(-6, -2, -6), B.offset(130, 8, 70), Blocks.SMOOTH_STONE);
        int[][] legs = {{2, 2, 2, 26}, {2, 26, 26, 26}, {26, 26, 26, 50}, {26, 50, 50, 50}};
        for (int[] l : legs) carve(O, Math.min(l[0], l[2]) - 1, Math.min(l[1], l[3]) - 1, Math.max(l[0], l[2]) + 1, Math.max(l[1], l[3]) + 1);
        for (int z = 4; z < 26; z += 6) O.setBlock(B.offset(2, 4, z), BackroomsMod.LEVEL0_LIGHT.defaultBlockState(), 2);
        for (int z = 28; z < 50; z += 6) O.setBlock(B.offset(26, 4, z), BackroomsMod.LEVEL0_LIGHT.defaultBlockState(), 2);
        carve(O, 54, 2, 56, 4);                                                             // a sealed, dark chamber
    }

    static void gaps(ServerLevel O) {
        // two straight corridors side by side, x 100-104 and 110-114: the first with a 2-high gap, the second with a 1-high one
        for (int c = 0; c < 2; c++) {
            int x0 = 100 + c * 10;
            carve(O, x0 + 1, 0, x0 + 3, 40);
            int h = c == 0 ? 2 : 1;
            for (int z = 20; z <= 23; z++)
                for (int x = x0 + 1; x <= x0 + 3; x++)
                    for (int y = h; y <= 3; y++) O.setBlock(B.offset(x, y, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
            for (int z = 4; z < 40; z += 6) if (z < 18 || z > 25) O.setBlock(B.offset(x0 + 2, 4, z), BackroomsMod.LEVEL0_LIGHT.defaultBlockState(), 2);
        }
    }

    static void fill(ServerLevel O, BlockPos a, BlockPos b, net.minecraft.world.level.block.Block block) {
        for (BlockPos q : BlockPos.betweenClosed(a, b)) O.setBlock(q, block.defaultBlockState(), 2);
    }

    static void carve(ServerLevel O, int x0, int z0, int x1, int z1) {
        for (BlockPos q : BlockPos.betweenClosed(B.offset(x0, 0, z0), B.offset(x1, 3, z1))) O.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
    }

    static BacteriaEntity put(MinecraftServer s, double x, double y, double z, float yaw) {
        BacteriaEntity b = BacteriaEntities.BACTERIA.create(s.overworld(), EntitySpawnReason.COMMAND);
        b.snapTo(x, y, z, yaw, 0);
        b.setYHeadRot(yaw);
        s.overworld().addFreshEntity(b);
        return b;
    }

    static void emit(TestServerContext server, double x, double y, double z, double loud, BacteriaNoise.Kind kind) {
        server.runOnServer(s -> BacteriaNoise.emit(s.overworld(), new Vec3(x, y, z), loud, kind, player(s).getUUID()));
    }

    static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 0 0", x, y, z));
        ctx.waitTicks(3);
    }

    static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
