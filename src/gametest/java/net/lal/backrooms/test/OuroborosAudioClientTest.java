package net.lal.backrooms.test;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.level1.SiteAudioConfig;
import net.lal.backrooms.level1.SiteKinds;
import net.lal.backrooms.level1.SiteStation;
import net.lal.backrooms.level1.SiteStations;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.level1.WorkerEntity;
import net.lal.backrooms.level1.client.SiteAudio;
import net.lal.backrooms.level1.client.SiteDirector;
import net.lal.backrooms.level1.client.SiteSpace;
import net.lal.backrooms.level1.client.SiteTakes;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Ouroboros Sector's sound: the library (every take, at every distance variant, in the jar and in sounds.json, none the same as another;
 * the old loop and worker sounds gone); what the stations do (the same every time for every player, never a steady beat, never two of the
 * same take running, some generators running on, others cut off, a different level of activity for each kind of post); how it's heard
 * (variant and volume by distance, walls, floors and room; nothing ever pitch-shifted; never more voices than allowed); that it carries
 * on while nobody's near; and the real thing in the world: the server's stations, a worker's hammering and a machine's run, heard.
 */
public class OuroborosAudioClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        Thirst.paused = true;
        Level1.noEvents = true;
        Level1.noWorkers = true;
        Level1.noSmilers = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        SiteAudioConfig cfg = SiteAudioConfig.get();

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p saturation 99999 5 true");

            // 1. the library, and what it replaced
            String[] lib = new String[1];
            ctx.runOnClient(mc -> lib[0] = library(mc));
            System.out.println("[site-test] " + lib[0]);

            // 2. what a station does: the same for everyone, never a metronome, never the same take twice running
            String[] sch = new String[1];
            ctx.runOnClient(mc -> sch[0] = schedule());
            System.out.println("[site-test] " + sch[0]);

            // 3. how far, how loud, which variant
            ctx.runOnClient(mc -> distances());

            // 4. the sector, built; the stations the server sends
            int[] oc = server.computeOnServer(s -> {
                Level1Builder bb = Level1.builder(L1(s));
                for (int r = 1; r < 30; r++)
                    for (int i = -r; i <= r; i++)
                        for (int j = -r; j <= r; j++)
                            if ((Math.abs(i) == r || Math.abs(j) == r) && bb.ouroboros(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)) return new int[]{i, j};
                return null;
            });
            check(oc != null, "no Ouroboros Sector anywhere near");
            int ox = oc[0] * Level1Builder.CELL, oz = oc[1] * Level1Builder.CELL, oy = Level1Builder.floorY(1);
            Level1.pauseBuilding = true;
            server.runOnServer(s -> Level1.buildAround(L1(s), ox + 24, oz + 24, 1));
            BlockPos stand = server.computeOnServer(s -> freeSpot(L1(s), ox, oz, oy));
            check(stand != null, "no free spot on the floor of the Ouroboros cell");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level1 run tp @p %.1f %d %.1f", stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5));
            // (the list can arrive in pieces while the cell's chunks are still coming in: wait until the client has what the server has)
            List<SiteStation> latest = null;
            for (int k = 0; k < 40; k++) {
                ctx.waitTicks(20);
                latest = server.computeOnServer(s -> SiteStations.around(L1(s), stand.getX(), stand.getZ()));
                if (!latest.isEmpty() && new HashSet<>(SiteDirector.stationList()).equals(new HashSet<>(latest))) break;
            }
            final List<SiteStation> theirs = latest;
            List<SiteStation> mine = SiteDirector.stationList();
            System.out.printf(Locale.ROOT, "[site-test] stations: %d on the client, %d on the server%n", mine.size(), theirs.size());
            check(mine.size() >= 12, "only " + mine.size() + " stations reached the client");
            check(new HashSet<>(mine).equals(new HashSet<>(theirs)), "the client's stations aren't the server's");
            Set<Integer> types = new HashSet<>(), ids = new HashSet<>();
            for (SiteStation st : mine) {
                types.add(st.type());
                check(ids.add(st.id()), "two stations share id " + st.id());
                check(st.x() >= ox && st.x() < ox + 48 && st.z() >= oz && st.z() < oz + 48, "a station outside the sector's cell: " + st);
            }
            check(types.size() == SiteKinds.ST_COUNT, "only " + types.size() + " kinds of station");
            check(server.computeOnServer(s -> {
                for (SiteStation st : theirs) {
                    BlockPos q = new BlockPos(st.x(), st.y(), st.z());
                    if (!L1(s).getBlockState(q).isAir() || !L1(s).getBlockState(q.above()).isAir() || L1(s).getBlockState(q.below()).isAir()) return false;
                }
                return true;
            }), "a station that isn't standing room");
            check(server.computeOnServer(s -> SiteStations.around(L1(s), stand.getX(), stand.getZ()).equals(theirs)), "the stations aren't the same twice running");

            // 5. walls, floors and rooms
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> {
                Vec3 ear = new Vec3(stand.getX() + 0.5, stand.getY() + 1.62, stand.getZ() + 0.5);
                int open = 0, hall = 0, tried = 0;
                for (int dx = -14; dx <= 14; dx += 2)
                    for (int dz = -14; dz <= 14; dz += 2) {
                        Vec3 at = new Vec3(ear.x + dx, ear.y, ear.z + dz);
                        tried++;
                        if (SiteSpace.hall(mc.level, at)) hall++;
                        if (Math.hypot(dx, dz) >= 5 && Math.hypot(dx, dz) <= 12 && SiteSpace.occlusion(mc.level, ear, at) == 0) open++;
                    }
                System.out.printf(Locale.ROOT, "[site-test] %d spots round the listener: %d count as hall, %d in a clear line%n", tried, hall, open);
                check(open >= 4, "never a clear line to anything round the listener");
                check(hall >= 1, "nowhere counts as a big open space");
            });
            // a thick wall between: muffled; taken away again: clear
            BlockPos wallAt = stand.east(3);
            server.runOnServer(s -> fill(L1(s), wallAt, wallAt.offset(2, 4, 0), -3, 3, Blocks.STONE));
            ctx.waitTicks(8);
            double[] occ = new double[3];
            ctx.runOnClient(mc -> {
                Vec3 ear = new Vec3(stand.getX() + 0.5, stand.getY() + 1.62, stand.getZ() + 0.5);
                occ[0] = SiteSpace.occlusion(mc.level, ear, new Vec3(stand.getX() + 9.5, stand.getY() + 1, stand.getZ() + 0.5));
                occ[1] = SiteSpace.occlusion(mc.level, ear, new Vec3(stand.getX() + 0.5, stand.getY() + 1 + 6, stand.getZ() + 0.5));
            });
            server.runOnServer(s -> fill(L1(s), wallAt, wallAt.offset(2, 4, 0), -3, 3, Blocks.AIR));
            ctx.waitTicks(8);
            ctx.runOnClient(mc -> occ[2] = SiteSpace.occlusion(mc.level, new Vec3(stand.getX() + 0.5, stand.getY() + 1.62, stand.getZ() + 0.5),
                    new Vec3(stand.getX() + 9.5, stand.getY() + 1, stand.getZ() + 0.5)));
            System.out.printf(Locale.ROOT, "[site-test] muffling: behind 3 blocks of stone %.2f, a floor above %.2f, the wall gone %.2f%n", occ[0], occ[1], occ[2]);
            check(occ[0] >= 0.9, "a wall three blocks thick only muffles " + occ[0]);
            check(occ[1] >= 0.8, "a whole floor above only muffles " + occ[1]);
            check(occ[2] <= 0.3, "still muffled with the wall gone: " + occ[2]);
            ctx.runOnClient(mc -> {                                                        // and what it plays: behind the wall the muffled take, in the open the close one
                SiteAudio.dryRun = true;
                SiteAudio.logging = true;
                SiteAudio.resetStats();
                SiteAudio.earAt = new Vec3(stand.getX() + 0.5, stand.getY() + 1.62, stand.getZ() + 0.5);
                Vec3 src = new Vec3(stand.getX() + 6.5, stand.getY() + 1, stand.getZ() + 0.5);
                check(SiteAudio.shot(mc, "hit_plate", -1, src, 1f, true), "a hit six blocks off wasn't played");
                check(SiteAudio.LOG.getLast().variant().startsWith("n") || SiteAudio.LOG.getLast().variant().startsWith("m"), "a close hit in the open played " + SiteAudio.LOG.getLast());
                check(!SiteAudio.LOG.getLast().variant().equals("m"), "a hit in the open played the muffled take");
                SiteAudio.clear();
                SiteAudio.dryRun = false;
                SiteAudio.earAt = null;
            });

            // a boxed-in room (a stone box, seven across): it counts as tight, and a hit inside it is the tight room's take; out on the open floor it's the big one's
            BlockPos bc = stand.offset(0, 0, 14);
            server.runOnServer(s -> {
                for (int x = -3; x <= 3; x++)
                    for (int y = 0; y <= 4; y++)
                        for (int z = -3; z <= 3; z++) {
                            boolean shell = Math.abs(x) == 3 || Math.abs(z) == 3 || y == 4;
                            L1(s).setBlock(bc.offset(x, y, z), (shell ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
                        }
            });
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> {
                SiteAudio.dryRun = true;
                SiteAudio.logging = true;
                SiteAudio.resetStats();
                Vec3 inside = new Vec3(bc.getX() + 0.5, bc.getY() + 1, bc.getZ() + 0.5);
                check(!SiteSpace.hall(mc.level, inside), "a stone box seven across counts as a big open space");
                SiteAudio.earAt = inside.add(2, 0.62, 0);
                check(SiteAudio.shot(mc, "hit_wood", -1, inside, 1f, null), "a hit inside the box wasn't played");
                String v = SiteAudio.LOG.getLast().variant();
                System.out.println("[site-test] a hit two blocks off, inside a small room: " + v + "; out on the open floor: " + (SiteSpace.hall(mc.level, new Vec3(stand.getX() + 0.5, stand.getY() + 1, stand.getZ() + 0.5)) ? "big floor" : "small room"));
                check(v.equals("nt"), "a close hit inside a small room played " + v);
                SiteAudio.clear();
                SiteAudio.earAt = null;
                SiteAudio.dryRun = false;
            });

            // 6. the site at work, a game-day in a few seconds (nothing started; just the books): from the middle of the floor, from a corner, and from out in the garage
            long[] ns = new long[1];
            ctx.runOnClient(mc -> {
                SiteAudio.dryRun = true;
                SiteAudio.frozen = true;
                SiteAudio.logging = true;
                Vec3[] spots = {new Vec3(stand.getX() + 0.5, stand.getY() + 1.62, stand.getZ() + 0.5), new Vec3(ox + 3.5, stand.getY() + 1.62, oz + 3.5), new Vec3(ox + 48 + 55, stand.getY() + 1.62, oz + 24)};
                Map<String, Integer> byKind = new HashMap<>();
                Map<String, Set<Integer>> takes = new HashMap<>();
                Set<String> variants = new HashSet<>();
                int shots = 0, machines = 0, beds = 0, dropped = 0, peak = 0;
                long t0 = 5_000_000L, t1 = t0 + 24_000;                                  // twenty minutes from each
                for (Vec3 spot : spots) {
                    SiteAudio.resetStats();
                    SiteAudio.clear();
                    SiteAudio.earAt = spot;
                    long w0 = System.nanoTime();
                    Map<String, Integer> held = new java.util.TreeMap<>();
                    long full = 0, sum = 0;
                    for (long t = t0; t < t1; t++) {
                        SiteAudio.step(mc, t);
                        int n = SiteAudio.activeVoices();
                        sum += n;
                        if (n >= cfg.maxVoices - 1) {
                            full++;
                            SiteAudio.voicesByKind(held);
                        }
                    }
                    System.out.printf(Locale.ROOT, "[site-test]   voices in use: %.1f on average, (nearly) full %.1f%% of the time; what holds them then: %s%n", sum / 24000.0, full / 240.0, held);
                    ns[0] = Math.max(ns[0], (System.nanoTime() - w0) / 24_000);
                    for (SiteAudio.Played p : SiteAudio.LOG) {
                        byKind.merge(p.kind(), 1, Integer::sum);
                        takes.computeIfAbsent(p.kind(), k -> new HashSet<>()).add(p.take());
                        variants.add(p.variant());
                        check(p.gain() >= 0 && p.gain() <= 1, "a volume of " + p.gain());
                    }
                    System.out.printf(Locale.ROOT, "[site-test] 20 minutes from (%.0f, %.0f): %d sounds, %d machines, %d loops (%d new ones turned away and %d quiet ones cut short for want of voices), at most %d voices at once%n",
                            spot.x, spot.z, SiteAudio.shots, SiteAudio.machines, SiteAudio.beds, SiteAudio.dropped, SiteAudio.stolen, SiteAudio.peakVoices);
                    shots += SiteAudio.shots;
                    machines += SiteAudio.machines;
                    beds += SiteAudio.beds;
                    dropped += SiteAudio.dropped;
                    peak = Math.max(peak, SiteAudio.peakVoices);
                }
                System.out.printf(Locale.ROOT, "[site-test] the director takes at most %.0f us a tick%n", ns[0] / 1000.0);
                System.out.println("[site-test] by kind: " + new java.util.TreeMap<>(byKind));
                System.out.println("[site-test] variants heard: " + new java.util.TreeSet<>(variants));
                check(byKind.size() >= 16, "only " + byKind.size() + " kinds of sound in an hour of listening");
                check(shots >= 300, "only " + shots + " single sounds in an hour of listening");
                check(machines >= 30, "only " + machines + " machine runs in an hour of listening");
                check(beds >= 6, "only " + beds + " loops");
                check(dropped < (shots + machines) / 4, "so much going on that " + dropped + " sounds were dropped for want of voices (" + shots + " played)");
                check(peak <= cfg.maxVoices, "more voices at once than allowed: " + peak);
                check(variants.contains("nh") && variants.contains("mh") && variants.contains("f") && variants.contains("m"), "not every distance was heard: " + variants);
                for (var e : takes.entrySet()) {
                    int n = SiteTakes.kind(e.getKey()).takes();
                    if (n >= 5 && byKind.get(e.getKey()) >= 20) check(e.getValue().size() >= Math.min(n, 4), e.getKey() + " used only " + e.getValue() + " of its " + n + " takes");
                }
                check(SiteAudio.allPitchOne(), "something's been pitch-shifted");
                check(ns[0] < 1_500_000, "the director takes " + ns[0] / 1000 + " us a tick");

                SiteAudio.clear();
                SiteAudio.earAt = spots[0];
                // away, it goes on: nobody near for ten minutes, nothing heard; back, and a station's next sound comes exactly when its schedule says
                SiteAudio.resetStats();
                SiteAudio.earAt = new Vec3(stand.getX() + 400, stand.getY() + 1.62, stand.getZ());
                for (long t = t1; t < t1 + 12_000; t++) SiteAudio.step(mc, t);
                check(SiteAudio.LOG.isEmpty() && SiteAudio.activePlays() == 0, "something played with nobody near: " + SiteAudio.LOG.size());
                SiteStation st = SiteDirector.stationList().stream().filter(x -> x.type() == SiteKinds.ST_CONCRETE).findFirst().orElseThrow();
                long now = t1 + 12_000;
                SiteDirector.Ev next = null;
                for (long ep = Math.floorDiv(now, (long) SiteDirector.EPOCH); ep < Math.floorDiv(now, (long) SiteDirector.EPOCH) + 40 && next == null; ep++)
                    for (SiteDirector.Ev e : SiteDirector.plan(st.id(), st.type(), ep, cfg.activity))
                        if (e.tick() > now + 40) {
                            next = e;
                            break;
                        }
                check(next != null, "the concrete post never does anything");
                SiteAudio.earAt = new Vec3(st.x() + 0.5 + 3, st.y() + 1.62, st.z() + 0.5);
                SiteAudio.resetStats();
                for (long t = next.tick() - 30; t <= next.tick() + 2; t++) SiteAudio.step(mc, t);
                final SiteDirector.Ev want = next;
                boolean heard = SiteAudio.LOG.stream().anyMatch(p -> p.kind().equals(SiteKinds.NAMES[want.kind()]) && p.take() == want.take() && p.tick() >= want.tick() && p.tick() <= want.tick() + 1);
                System.out.printf(Locale.ROOT, "[site-test] back after ten minutes: %s take %d was due at tick %d: %s%n", SiteKinds.NAMES[next.kind()], next.take(), next.tick(), heard ? "heard on time" : "MISSED");
                check(heard, "back in earshot, the next scheduled sound wasn't heard on time");
                SiteAudio.clear();
                SiteAudio.dryRun = false;
                SiteAudio.frozen = false;
                SiteAudio.earAt = null;
                SiteAudio.logging = false;
            });

            // 7. voices: never more than allowed, and off means off
            ctx.runOnClient(mc -> {
                SiteAudio.dryRun = true;
                SiteAudio.resetStats();
                Vec3 at = new Vec3(stand.getX() + 5.5, stand.getY() + 1, stand.getZ() + 0.5);
                for (int k = 0; k < 120; k++) SiteAudio.shot(mc, "hit_pipe", -1, at, 1f, true);
                System.out.printf(Locale.ROOT, "[site-test] 120 hits at once: %d voices, %d dropped (the limit is %d)%n", SiteAudio.activeVoices(), SiteAudio.dropped, cfg.maxVoices);
                check(SiteAudio.activeVoices() <= cfg.maxVoices, "more voices than allowed: " + SiteAudio.activeVoices());
                check(SiteAudio.dropped > 0, "nothing was dropped at 120 hits at once");
                SiteAudio.clear();
                cfg.enabled = false;
                check(!SiteAudio.shot(mc, "hit_pipe", -1, at, 1f, true), "it played with the site's sound turned off");
                cfg.enabled = true;
                SiteAudio.dryRun = false;
                SiteAudio.resetStats();
            });

            // 8. the real thing: a worker hammering the pillar beside you, then running the saw
            Level1.noWorkers = false;
            BlockPos pil = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(ox + 2, oy + 1, oz + 2, ox + 45, oy + 1, oz + 45))
                    if (L1(s).getBlockState(q).is(net.lal.backrooms.level1.halls.HallBlocks.SITE_WALL))
                        if (L1(s).getBlockState(q.south().below(2)).isSolidRender() && L1(s).getBlockState(q.south().below()).isAir() && L1(s).getBlockState(q.south()).isAir() && L1(s).getBlockState(q.south(2)).isAir()) return q.immutable();
                return null;
            });
            check(pil != null, "no patched pillar to work on");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level1 run tp @p %.1f %d %.1f", pil.getX() + 0.5, oy, pil.getZ() + 6.5));
            ctx.runOnClient(mc -> {
                SiteAudio.resetStats();
                SiteAudio.logging = true;
            });
            server.runOnServer(s -> {
                WorkerEntity w = net.lal.backrooms.level1.Level1Entities.WORKER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                w.snapTo(pil.getX() + 0.5, oy, pil.getZ() + 1.5, 0, 0);
                L1(s).addFreshEntity(w);
                w.forceWork(L1(s), pil, false);
            });
            ctx.waitTicks(160);
            long[] heard = new long[2];
            ctx.runOnClient(mc -> {
                for (SiteAudio.Played p : SiteAudio.LOG) if (p.kind().equals("hit_sledge") || p.kind().equals("hit_chisel")) heard[0]++;
            });
            System.out.println("[site-test] by then: " + server.computeOnServer(s -> L1(s).getEntitiesOfClass(WorkerEntity.class, new net.minecraft.world.phys.AABB(pil).inflate(30)).stream().map(w -> w.position() + " after " + w.tickCount + " ticks, " + (int) Math.sqrt(w.distanceToSqr(Vec3.atCenterOf(pil))) + " off").toList() + ", the wall " + L1(s).getBlockState(pil) + " at " + pil.toShortString() + ", you at " + s.getPlayerList().getPlayers().getFirst().position())
                    + "; " + ctx.computeOnClient(mc -> SiteAudio.dropped + " dropped, " + SiteAudio.activeVoices() + " voices, heard " + SiteAudio.LOG.stream().map(p -> p.kind()).toList()));
            System.out.println("[site-test] the worker's hammering, heard: " + heard[0] + " hits on the concrete");
            check(heard[0] >= 3, "the worker's hammering on the pillar wasn't heard: " + heard[0]);
            BlockPos machine = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(ox, oy, oz, ox + 47, oy, oz + 47))
                    if (L1(s).getBlockState(q).getBlock() instanceof Level1Blocks.Contraption) return q.immutable();
                return null;
            });
            check(machine != null, "no machine in the Ouroboros cell");
            server.runOnServer(s -> {
                for (WorkerEntity w : WorkerEntity.near(L1(s), (ServerPlayer) s.getPlayerList().getPlayers().getFirst(), 300)) w.discard();
                WorkerEntity w = net.lal.backrooms.level1.Level1Entities.WORKER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                w.snapTo(machine.getX() + 0.5, oy, machine.getZ() + 0.5, 0, 0);
                L1(s).addFreshEntity(w);
                w.forceWork(L1(s), machine, true);
            });
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level1 run tp @p %.1f %d %.1f", machine.getX() + 0.5, oy, machine.getZ() + 7.5));
            ctx.runOnClient(mc -> SiteAudio.resetStats());
            ctx.waitTicks(80);
            long[] run = new long[2];
            ctx.runOnClient(mc -> {
                for (SiteAudio.Played p : SiteAudio.LOG) if (p.kind().equals("circ_saw") || p.kind().equals("welding")) run[0]++;
                run[1] = SiteAudio.machines;
            });
            System.out.println("[site-test] the worker's machine, heard: " + run[0] + " runs logged, " + run[1] + " machines started");
            check(run[1] >= 1 && run[0] >= 1, "the machine the worker ran wasn't heard");
            ctx.waitTicks(420);
            int[] left = new int[1];
            ctx.runOnClient(mc -> left[0] = SiteAudio.activePlays());
            System.out.println("[site-test] voices still going once it's done: " + left[0]);
            Level1.noWorkers = true;
            server.runOnServer(s -> { for (WorkerEntity w : WorkerEntity.near(L1(s), (ServerPlayer) s.getPlayerList().getPlayers().getFirst(), 300)) w.discard(); });
            ctx.runOnClient(mc -> {
                SiteAudio.logging = false;
                SiteAudio.clear();
            });
        }
        System.out.println("[site-test] done");
    }

    // ------------------------------------------------------------------ the pieces

    private static String library(net.minecraft.client.Minecraft mc) {
        check(SiteTakes.loaded(), "the library's manifest wouldn't load");
        JsonObject sounds;
        try (InputStream in = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("backrooms", "sounds.json")).orElseThrow().open()) {
            sounds = JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject();
        } catch (Exception e) {
            throw new AssertionError("couldn't read sounds.json: " + e);
        }
        for (String old : new String[]{"ambient.backrooms.level1.ouroboros", "entity.backrooms.worker.hammer", "entity.backrooms.worker.saw", "entity.backrooms.worker.weld", "entity.backrooms.worker.drop"})
            check(!sounds.has(old), "the old " + old + " is still there");
        int files = 0, takes = 0;
        long bytes = 0;
        Map<String, String> byHash = new HashMap<>();
        for (String name : SiteKinds.NAMES) {
            SiteTakes.Kind k = SiteTakes.kind(name);
            check(k != null && k.takes() > 0, "no takes of " + name);
            String[] vs = k.isLong() ? new String[]{"nh", "mh", "f", "m"} : SiteTakes.VARIANTS;
            for (int t = 0; t < k.takes(); t++) {
                takes++;
                check(k.seconds()[t] > 0.05, name + " take " + t + " is only " + k.seconds()[t] + " s");
                for (String v : vs) {
                    String id = String.format(Locale.ROOT, "site.%s.%02d.%s", name, t, v);
                    check(sounds.has(id), "no sound event " + id);
                    var res = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("backrooms", String.format(Locale.ROOT, "sounds/site/%s_%02d_%s.ogg", name, t, v)));
                    check(res.isPresent(), "no file for " + id);
                    try (InputStream in = res.get().open()) {
                        byte[] b = in.readAllBytes();
                        check(b.length > 400 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g' && b[3] == 'S', id + " isn't an Ogg file");
                        files++;
                        bytes += b.length;
                        String h = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
                        String prev = byHash.put(h, id);
                        check(prev == null, id + " is the same recording as " + prev);
                    } catch (Exception e) {
                        throw new AssertionError(id + ": " + e);
                    }
                }
            }
        }
        check(takes >= 100, "only " + takes + " takes");
        return String.format(Locale.ROOT, "library: %d kinds, %d takes, %d files, %.1f MB; none the same as another; the old loop and worker sounds are gone", SiteKinds.NAMES.length, takes, files, bytes / 1e6);
    }

    private static String schedule() {
        // the same, every time
        for (int type = 0; type < SiteKinds.ST_COUNT; type++)
            for (long ep = 100; ep < 110; ep++)
                check(SiteDirector.plan(12345 + type, type, ep, 1).equals(SiteDirector.plan(12345 + type, type, ep, 1)), "the plan for type " + type + " isn't the same twice");
        check(!SiteDirector.plan(1, SiteKinds.ST_DRILL, 7, 1).equals(SiteDirector.plan(2, SiteKinds.ST_DRILL, 7, 1)) || !SiteDirector.plan(1, SiteKinds.ST_DRILL, 8, 1).equals(SiteDirector.plan(2, SiteKinds.ST_DRILL, 8, 1)),
                "two drills do exactly the same");
        StringBuilder sb = new StringBuilder("schedule: ");
        double[] want = {0.50, 0.45, 0.50, 0.50, 0.40, 0.40, 0.60, 0.85, 0};
        for (int type = 0; type < SiteKinds.ST_COUNT; type++) {
            int active = 0, n = 0, events = 0, repeats = 0;
            List<Double> gaps = new ArrayList<>();
            for (int id = 1; id <= 20; id++)
                for (long ep = 0; ep < 60; ep++) {
                    List<SiteDirector.Ev> plan = SiteDirector.plan(id * 7919, type, ep, 1);
                    n++;
                    if (!plan.isEmpty()) active++;
                    events += plan.size();
                    long prev = -1;
                    int pk = -1, pt = -1;
                    for (SiteDirector.Ev e : plan) {
                        check(e.tick() >= ep * SiteDirector.EPOCH && e.tick() < (ep + 1) * SiteDirector.EPOCH, "an event outside its stretch");
                        check(prev <= e.tick(), "events out of order");
                        check(e.intensity() > 0.3f && e.intensity() < 1.6f, "an intensity of " + e.intensity());
                        if (e.kind() == pk && e.take() == pt && SiteTakes.kind(SiteKinds.NAMES[e.kind()]).takes() > 1) repeats++;
                        if (prev >= 0 && e.tick() - prev < 60 && e.kind() == pk && e.ticks() == 0) gaps.add((e.tick() - prev) / 20.0);
                        prev = e.tick();
                        pk = e.kind();
                        pt = e.take();
                    }
                }
            double frac = active / (double) n;
            check(Math.abs(frac - want[type]) < 0.1, "type " + type + " is at work " + frac + " of the time; it should be about " + want[type]);
            check(repeats == 0, "type " + type + " played the same take twice running " + repeats + " times");
            if (type == SiteKinds.ST_WOOD || type == SiteKinds.ST_CONCRETE) {
                double mean = gaps.stream().mapToDouble(x -> x).average().orElse(0), var = gaps.stream().mapToDouble(x -> (x - mean) * (x - mean)).average().orElse(0);
                check(gaps.size() > 100 && Math.sqrt(var) / mean > 0.12, "type " + type + " hammers like a metronome: " + Math.sqrt(var) / mean);
                sb.append(String.format(Locale.ROOT, "[post %d: gaps %.2f s +/- %.2f] ", type, mean, Math.sqrt(var)));
            }
            sb.append(String.format(Locale.ROOT, "%d:%.0f%% %.0f ev/h ", type, frac * 100, events / (double) (20 * 60) * 30));
        }
        // quieter or busier, as the config says
        int quiet = 0, busy = 0;
        for (int id = 1; id <= 30; id++)
            for (long ep = 0; ep < 30; ep++) {
                quiet += SiteDirector.plan(id, SiteKinds.ST_METAL, ep, 0.25).size();
                busy += SiteDirector.plan(id, SiteKinds.ST_METAL, ep, 2).size();
            }
        check(busy > quiet * 2, "activity 2 isn't busier than 0.25: " + busy + " vs " + quiet);
        // the generators and fans: on for different stretches, each with its own start and its own cut-off
        double on = 0, n = 0;
        int cutOff = 0, startsLate = 0, runsThrough = 0;
        Set<Long> flips = new HashSet<>();
        for (int id = 1; id <= 60; id++) {
            boolean prev = SiteDirector.bedOn(id, SiteKinds.ST_PLANT, 0, 1);
            for (long t = 0; t < 40 * 9600; t += 20) {
                boolean b = SiteDirector.bedOn(id, SiteKinds.ST_PLANT, t, 1);
                check(b == SiteDirector.bedOn(id, SiteKinds.ST_PLANT, t, 1), "a generator's state isn't fixed by the clock");
                on += b ? 1 : 0;
                n++;
                if (prev && !b) {
                    cutOff++;
                    if (id < 12) flips.add(t / 20);
                }
                if (!prev && b && t % 9600 != 0) startsLate++;
                if (prev && b && t % 9600 == 0) runsThrough++;
                prev = b;
            }
        }
        check(on / n > 0.45 && on / n < 0.9, "generators are on " + on / n + " of the time");
        check(cutOff > 100 && startsLate > 100 && runsThrough > 100, "generators: " + cutOff + " cut-offs, " + startsLate + " late starts, " + runsThrough + " running right through");
        check(flips.size() >= 20, "the generators all stop at the same moments: " + flips.size());
        for (long t = 0; t < 100_000; t += 977) check(SiteDirector.bedOn(3, SiteKinds.ST_HUM, t, 1), "the hum that's always there stopped");
        sb.append(String.format(Locale.ROOT, "| generators on %.0f%% of the time, %d cut-offs, %d late starts, %d running through", 100 * on / n, cutOff, startsLate, runsThrough));
        return sb.toString();
    }

    private static void distances() {
        SiteAudioConfig cfg = SiteAudioConfig.get();
        for (String name : new String[]{"hit_wood", "drill_concrete", "generator"}) {
            SiteTakes.Kind k = SiteTakes.kind(name);
            double[] ds = {2, 4, 6, 8, 12, 16, 24, 32, 48, 64, 80, 95};
            double prev = 2;
            for (double d : ds) {                                                // (the far takes are baked quieter, and turned up to match: what's heard only ever falls)
                String v = SiteAudio.openVariant(k, d, true);
                float g = SiteAudio.gain(k, v, d, 0, 1f);
                double heard = g * Math.pow(10, SiteTakes.bakedDb(v) / 20);
                check(g >= 0 && g <= 1, "a volume of " + g);
                check(heard <= prev + 1e-6, name + " gets louder with distance at " + d + ": " + heard + " after " + prev);
                prev = heard;
            }
            check(SiteAudio.gain(k, "f", cfg.range + 1, 0, 1f) == 0, "a sound beyond its range is still heard");
            check(SiteAudio.gain(k, SiteAudio.openVariant(k, 4, true), 4, 0, 1f) > SiteAudio.gain(k, SiteAudio.openVariant(k, 60, true), 60, 0, 1f) * 2, name + " isn't much quieter far off");
        }
        SiteTakes.Kind hit = SiteTakes.kind("hit_wood"), drill = SiteTakes.kind("drill_wood");
        check(SiteAudio.openVariant(hit, 3, true).equals("nh") && SiteAudio.openVariant(hit, 3, false).equals("nt"), "close, the hit isn't the close take of its room");
        check(SiteAudio.openVariant(hit, 15, true).equals("mh") && SiteAudio.openVariant(hit, 15, false).equals("mt"), "across the hall isn't the mid take of its room");
        check(SiteAudio.openVariant(hit, 40, true).equals("f") && SiteAudio.openVariant(drill, 40, false).equals("f"), "far off isn't the far take");
        check(SiteAudio.openVariant(drill, 3, false).equals("nh") && SiteAudio.openVariant(drill, 15, false).equals("mh"), "a machine's variants are wrong");
        double wall = SiteAudio.gain(hit, "m", 6, 1, 1f) * Math.pow(10, SiteTakes.bakedDb("m") / 20), open = SiteAudio.gain(hit, "nh", 6, 0, 1f) * Math.pow(10, SiteTakes.bakedDb("nh") / 20);
        check(wall > 0.05, "behind a wall at six blocks a hit isn't heard");
        check(wall < open * 0.8, "behind a wall isn't quieter than in the open (" + wall + " against " + open + ")");
        double last = 1;
        for (double d = 1; d < 120; d += 3) {
            double r = SiteSpace.range(d, 96);
            check(r <= last + 1e-9 && r >= 0 && r <= 1, "range falls oddly at " + d);
            last = r;
        }
    }

    // ------------------------------------------------------------------ the world

    private static BlockPos freeSpot(ServerLevel L, int ox, int oz, int oy) {
        for (int r = 0; r < 20; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos q = new BlockPos(ox + 24 + dx, oy, oz + 24 + dz);
                    boolean ok = true;
                    for (int k = -4; k <= 4 && ok; k++)
                        for (int m = 0; m <= 3 && ok; m++) ok = L.getBlockState(q.offset(k, m, 0)).isAir() || m == 0 && L.getBlockState(q.offset(k, 0, 0)).isAir();
                    if (ok && !L.getBlockState(q.below()).isAir()) return q;
                }
        return null;
    }

    private static void fill(ServerLevel L, BlockPos from, BlockPos to, int z0, int z1, net.minecraft.world.level.block.Block b) {
        for (int x = from.getX(); x <= to.getX(); x++)
            for (int y = from.getY(); y <= to.getY(); y++)
                for (int z = from.getZ() + z0; z <= from.getZ() + z1; z++) L.setBlock(new BlockPos(x, y, z), b.defaultBlockState(), 3);
    }

    private static ServerLevel L1(MinecraftServer s) {
        return s.getLevel(Level1.KEY);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
