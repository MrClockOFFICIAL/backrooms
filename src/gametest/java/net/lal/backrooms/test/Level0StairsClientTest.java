package net.lal.backrooms.test;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/** Beta 1.2: the rare staircase down to the Studio, shelves in the crawlspace, and upper floors up a staircase. */
public class Level0StairsClientTest implements FabricClientGameTest {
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
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode survival @p");
            Studio.paused = true;
            int base = server.computeOnServer(s -> s.overworld().getMinY() + 64);

            // 1. the stair down: built, walkable, ends in the dark; walking into it wakes you in the Studio
            BackroomsGenerator.forceStudioStair = true;
            Layout st = null;
            for (int t = 0; t < 8 && st == null; t++) {
                final int tt = t;
                Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 200 + tt, 12, 0, base, null, RandomSource.create(70 + tt)));
                if (Lx != null && Lx.studioStair != null) st = Lx;
            }
            BackroomsGenerator.forceStudioStair = false;
            check(st != null, "no staircase down in 8 forced sections");
            final Layout S = st;
            Direction dir = Direction.values()[S.studioStair[2]];
            int floor = S.origin.getY() + S.fy(S.studioStair[0], S.studioStair[1]);
            BlockPos top = S.origin.offset(S.studioStair[0], 0, S.studioStair[1]).atY(floor);
            boolean shape = server.computeOnServer(s -> {
                var lv = s.overworld();
                for (int k = 1; k <= 8; k++) {
                    BlockPos stepAt = top.relative(dir, k).below(k);
                    if (!lv.getBlockState(stepAt).is(net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_STAIRS)) return false;
                    for (int h = 1; h <= 3; h++) if (!lv.getBlockState(stepAt.above(h)).isAir()) return false;
                }
                return lv.getBlockState(top.relative(dir, 9).below(8)).is(StudioBlocks.VOID);
            });
            check(shape, "the stair's steps, headroom or dark end are wrong");
            BlockPos end = top.relative(dir, 8).below(8);
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.teleportTo(s.overworld(), end.getX() + dir.getStepX() + 0.5, end.getY() + 0.2, end.getZ() + dir.getStepZ() + 0.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(40);
            boolean inStudio = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension() == Studio.KEY);
            System.out.println("[stairs] player " + server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().get(0); return p.position() + " " + p.level().dimension() + " void@+1 " + s.overworld().getBlockState(end.relative(dir, 1)) + " end " + end; }));
            System.out.println("[stairs] stair at " + top + " facing " + dir + ": in studio after walking down = " + inStudio);
            check(inStudio, "walking down the stair didn't take you to the Studio");

            // 2. the crawlspace: shelves cut into the tunnel
            BackroomsGenerator.forceCrawl = true;
            Layout cr = null;
            for (int t = 0; t < 8 && cr == null; t++) {
                final int tt = t;
                Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 210 + tt, 12, 0, base, null, RandomSource.create(90 + tt)));
                if (Lx != null && Lx.crawl.size() >= 2) cr = Lx;
            }
            BackroomsGenerator.forceCrawl = false;
            check(cr != null, "no crawlspace in 8 forced sections");
            System.out.println("[stairs] crawlspace with " + cr.crawl.size() + " hatches and " + cr.ledges + " ledges");
            check(cr.ledges > 0, "the crawlspace has no ledges");

            // 3. an upper floor up a staircase
            BackroomsGenerator.forceStairs = true;
            Layout up = null;
            int tried = 0;
            for (int t = 0; t < 10 && up == null; t++) {
                final int tt = t;
                tried++;
                Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 220 + tt, 12, 0, base, null, RandomSource.create(110 + tt)));
                if (Lx != null && Lx.staircase != null && Lx.otherFloor != null) up = Lx;
            }
            BackroomsGenerator.forceStairs = false;
            check(up != null, "no upper floor with a staircase in " + tried + " forced sections");
            final Layout U = up;
            boolean stairs = server.computeOnServer(s -> {
                var lv = s.overworld();
                int[] sc = U.staircase;
                Direction d = Direction.values()[sc[2]];
                BlockPos foot = U.origin.offset(sc[0], 0, sc[1]).atY(sc[3]);
                for (int k = 1; k <= BackroomsGenerator.FLOOR_GAP; k++)
                    if (!lv.getBlockState(foot.relative(d, k).above(k)).is(net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_STAIRS)) return false;
                return true;
            });
            System.out.println("[stairs] upper floor at y " + up.staircase[4] + ": 16 steps = " + stairs);
            check(stairs, "the staircase to the upper floor is broken");
            System.out.println(String.format(Locale.ROOT, "[stairs] ok"));
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
