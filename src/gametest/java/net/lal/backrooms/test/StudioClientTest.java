package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBlocks;
import net.lal.backrooms.studio.StudioBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The Abandoned Studio: a bottomless pit lands you there unhurt; rooms are built and joined; a stage door leads out; the Hollow Suburb and the Red Street build and loop. */
public class StudioClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1500;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        Level0Basement.never = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            Studio.paused = true;

            // 1. the bottomless pit: a pit grid with one, forced; step in; wake in the studio, unhurt
            net.lal.backrooms.level0.L0Modules.forceUnusual = 6;
            net.lal.backrooms.level0.L0Modules.deepPitForce = true;
            Layout pit = null;
            for (int t = 0; t < 14 && pit == null; t++) {
                final int tt = t;
                Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 10 + tt, 12, 0, s.overworld().getMinY() + 64, null, RandomSource.create(40 + tt)));
                if (Lx != null && Lx.deepPit != null) pit = Lx;
            }
            net.lal.backrooms.level0.L0Modules.forceUnusual = -1;
            net.lal.backrooms.level0.L0Modules.deepPitForce = false;
            check(pit != null, "no pit grid with a bottomless hole in 14 forced sections");
            final Layout P = pit;
            BlockPos hole = new BlockPos(P.origin.getX() + P.deepPit[0], P.origin.getY(), P.origin.getZ() + P.deepPit[1]);
            boolean voidThere = server.computeOnServer(s -> s.overworld().getBlockState(hole.atY(P.origin.getY() - 3)).is(StudioBlocks.VOID));
            check(voidThere, "no bottomless dark under the deep hole " + hole);
            float[] hp = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.teleportTo(s.overworld(), hole.getX() + 0.5, hole.getY() + 1, hole.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                return new float[]{p.getHealth()};
            });
            ctx.waitTicks(40);
            float[] after = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                return new float[]{p.level().dimension() == Studio.KEY ? 1 : 0, p.getHealth(), (float) p.fallDistance, (float) p.getY()};
            });
            System.out.printf(Locale.ROOT, "[studio] after the pit: in studio %b, health %.1f -> %.1f, fall %.1f, y %.1f%n", after[0] == 1, hp[0], after[1], after[2], after[3]);
            check(after[0] == 1, "the bottomless hole didn't take you to the studio");
            check(after[1] >= hp[0], "you were hurt");

            // 2. the rooms: build a 7 x 7 block of cells, look around
            int[] stats = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                Studio.ensureAround(L, 16, 16, 3);
                StudioBuilder b = Studio.builder(L);
                return new int[]{b.cells, b.speakers, b.cabinets, b.mirrors, b.desks, b.fans, b.towers, b.stageDoors, b.suburbDoors, b.streetDoors, b.niches, b.wrecked};
            });
            System.out.printf(Locale.ROOT, "[studio] cells %d speakers %d cabinets %d mirrors %d desks %d fans %d towers %d stage %d suburb %d street %d niches %d wrecked %d%n",
                    stats[0], stats[1], stats[2], stats[3], stats[4], stats[5], stats[6], stats[7], stats[8], stats[9], stats[10], stats[11]);
            check(stats[0] >= 49, "cells weren't built");
            BlockPos start = server.computeOnServer(s -> Studio.builder(Studio.level(s)).arrival(0, 0));
            for (int k = 0; k < 4; k++) {
                double a = Math.toRadians(k * 90 + 30);
                look(ctx, server, start.getX() + 0.5, start.getY(), start.getZ() + 0.5, new Vec3(start.getX() + 0.5 + Math.sin(a) * -8, start.getY() + 1.7, start.getZ() + 0.5 + Math.cos(a) * 8));
                snap(ctx, sp, "studio_room_" + k);
            }
            // a few more rooms, from their middles (one with a desk if there is one)
            for (int[] c : new int[][]{{1, 0}, {-1, 1}, {2, 2}}) {
                BlockPos a = server.computeOnServer(s -> Studio.builder(Studio.level(s)).arrival(c[0], c[1]));
                look(ctx, server, a.getX() + 0.5, a.getY(), a.getZ() + 0.5, new Vec3(a.getX() + 6.5, a.getY() + 1.5, a.getZ() + 3.5));
                snap(ctx, sp, "studio_room_" + c[0] + "_" + c[1]);
            }
            // split levels: some rooms have a raised stage, a sunken well or a mezzanine
            var sl = server.computeOnServer(sv -> { var b = Studio.builder(Studio.level(sv)); return new java.util.List[]{b.platformSpots, b.pitSpots, b.mezzSpots}; });
            System.out.println("[studio] split levels: stages " + sl[0].size() + ", wells " + sl[1].size() + ", mezzanines " + sl[2].size());
            check(sl[0].size() + sl[1].size() + sl[2].size() > 0, "no split-level rooms in 49 cells");
            String[] nm = {"stage", "well", "mezzanine"};
            for (int k = 0; k < 3; k++) {
                if (sl[k].isEmpty()) continue;
                BlockPos at = (BlockPos) sl[k].get(0);
                double ex = k == 2 ? 6 : 0, ez = k == 2 ? 0 : -8;   // stand back: south of a stage's stair; further along for the others
                double fx = at.getX() + 0.5 + (k == 2 ? 6 : 0), fz = at.getZ() + 0.5 + (k == 0 ? 9 : k == 1 ? -9 : 0);
                if (k == 1) fz = at.getZ() - 6.5;
                look(ctx, server, fx, k == 2 ? at.getY() : at.getY(), fz, new Vec3(at.getX() + 0.5 - (k == 2 ? 3 : 0), at.getY() + (k == 2 ? 1.5 : 0.5), at.getZ() + 0.5 + (k == 0 ? -3 : k == 1 ? 3 : 0)));
                snap(ctx, sp, "studio_split_" + nm[k]);
            }
            // connectivity: every cell within 3 of the start reaches the start through corridors (the pattern, not the blocks)
            check(server.computeOnServer(sv -> connected(Studio.builder(Studio.level(sv)), 3)), "the cell grid isn't connected");

            // 3. a stage door: forced dead ends in a fresh stretch; open one by walking in: out to Level 0 (here, the overworld, since the test world has no level0)
            StudioBuilder.forceStub = 0;
            BlockPos door = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                Studio.ensureAround(L, 3000, 3000, 2);
                var spots = Studio.builder(L).stageDoorSpots;
                return spots.isEmpty() ? null : spots.get(spots.size() - 1);
            });
            StudioBuilder.forceStub = -1;
            check(door != null, "no stage door was built");
            look(ctx, server, door.getX() + 0.5, door.getY(), door.getZ() + 6.5, new Vec3(door.getX() + 0.5, door.getY() + 1.4, door.getZ() + 0.5));
            snap(ctx, sp, "studio_stage_door");
            boolean out = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                net.lal.backrooms.level0.ExitDoors.swing(Studio.level(s), door);
                p.teleportTo(Studio.level(s), door.getX() + 0.5, door.getY(), door.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                return true;
            });
            ctx.waitTicks(30);
            // the stage door puts you at the foot of a long concrete stair; the hatch at its top is the way out
            boolean onStair = server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().get(0); return p.level().dimension() == Studio.KEY && p.getX() >= Studio.STAIR_X && p.getX() < Studio.STAIR_X + 5; });
            check(out && onStair, "the stage door should put you at the foot of the stair");
            ctx.runOnClient(mc -> mc.player.setYRot(-90));
            ctx.waitTicks(20);
            snap(ctx, sp, "studio_stair_foot");
            server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                p.teleportTo(Studio.level(s), Studio.STAIR_X + Studio.STAIR_LEN - 6 + 0.5, StudioBuilder.FY + Studio.STAIR_LEN - 6 + 1, 0.5, java.util.Set.of(), -90, -20, false);
                return true;
            });
            ctx.waitTicks(20);
            snap(ctx, sp, "studio_stair_top");
            server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                p.teleportTo(Studio.level(s), Studio.STAIR_X + Studio.STAIR_LEN + 3.5, StudioBuilder.FY + Studio.STAIR_LEN + 1, 0.5, java.util.Set.of(), -90, -60, false);
                return true;
            });
            ctx.waitTicks(10);
            snap(ctx, sp, "studio_stair_hatch");
            ctx.waitTicks(40);
            boolean left = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension() != Studio.KEY);
            check(left, "the hatch at the top of the stair didn't take you out of the studio");

            // 4. the Hollow Suburb
            BlockPos sub = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                BlockPos at = Studio.builder(L).suburb();
                s.getPlayerList().getPlayers().get(0).teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), 180, 0, false);
                return at;
            });
            ctx.waitTicks(60);
            look(ctx, server, sub.getX() + 0.5, sub.getY(), sub.getZ() + 0.5, new Vec3(sub.getX() + 0.5, sub.getY() - 6, sub.getZ() + 30.5));
            snap(ctx, sp, "suburb_from_mezzanine");
            look(ctx, server, sub.getX() - 14.5, 21, sub.getZ() + 36.5, new Vec3(sub.getX() - 30, 24, sub.getZ() + 30));
            snap(ctx, sp, "suburb_street");

            // 5. the Red Street: the start, the way to the tunnel, then through it, twice; an open house each loop
            BlockPos st = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                BlockPos at = Studio.builder(L).street(0);
                s.getPlayerList().getPlayers().get(0).teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), -90, 0, false);
                return at;
            });
            ctx.waitTicks(60);
            look(ctx, server, st.getX() + 0.5, st.getY(), st.getZ() + 0.5, new Vec3(st.getX() + 60, st.getY() + 4, st.getZ()));
            snap(ctx, sp, "street_start");
            look(ctx, server, st.getX() + 40.5, st.getY(), st.getZ() + 0.5, new Vec3(st.getX() + 70, st.getY() + 3, st.getZ()));
            snap(ctx, sp, "street_tunnel");
            look(ctx, server, st.getX() + 30.5, st.getY(), st.getZ() + 0.5, new Vec3(st.getX() + 40, st.getY() + 3, st.getZ() - 14));
            snap(ctx, sp, "street_houses");
            int[] opens = new int[3];
            for (int loop = 0; loop < 3; loop++) {
                final int lp = loop;
                opens[loop] = server.computeOnServer(s -> {
                    ServerLevel L = Studio.level(s);
                    Studio.builder(L).street(lp);
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    int count = 0;
                    for (int dz : new int[]{-23 + 8, 14}) for (int hx : new int[]{14, 40, 66}) {
                        BlockPos dp = new BlockPos(Studio.STREET_X + hx + 5, StudioBuilder.FY + 1, dz == 14 ? dz : -15);
                        if (L.getBlockState(dp).getBlock() instanceof net.minecraft.world.level.block.DoorBlock && L.getBlockState(dp).getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) count++;
                    }
                    return count;
                });
            }
            System.out.printf(Locale.ROOT, "[studio] open houses per loop %s%n", java.util.Arrays.toString(opens));
            for (int o : opens) check(o == 1, "a Red Street loop didn't have exactly one open house: " + java.util.Arrays.toString(opens));
            // through the tunnel
            int loops = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                Studio.tunnel(L, p);
                return p.getAttachedOrElse(Studio.LOOPS, 0);
            });
            check(loops >= 1, "the tunnel didn't count a loop");
            ctx.waitTicks(40);
            look(ctx, server, st.getX() + 0.5, st.getY(), st.getZ() + 0.5, new Vec3(st.getX() + 60, st.getY() + 4, st.getZ()));
            snap(ctx, sp, "street_second_time");
            Studio.paused = false;
        }
    }

    /** The cell pattern joins every cell within r of the origin to it, using only links (east/west always, north/south by the same rule as the builder). */
    private static boolean connected(StudioBuilder acc, int r) {
        java.util.Set<Long> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{0, 0});
        seen.add(0L);
        int limit = r + 6;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            int[][] nb = {{c[0] + 1, c[1]}, {c[0] - 1, c[1]}, {c[0], c[1] + 1}, {c[0], c[1] - 1}};
            for (int[] n : nb) {
                boolean link = n[1] == c[1] || (n[1] > c[1] ? acc.southPattern(c[0], c[1]) : acc.southPattern(c[0], c[1] - 1));
                if (!link || Math.abs(n[0]) > limit || Math.abs(n[1]) > limit) continue;
                if (seen.add((long) n[0] * 100000 + n[1])) q.add(n);
            }
        }
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) if (!seen.contains((long) i * 100000 + j)) return false;
        return true;
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runOnServer(s -> {                                   // in whatever dimension they are in (the tp command would pull them to the overworld)
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            p.setHealth(20);
            p.teleportTo((ServerLevel) p.level(), x, y, z, java.util.Set.of(), yaw, pitch, false);
        });
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(200);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
