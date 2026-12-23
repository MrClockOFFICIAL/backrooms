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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/** the Level 0 update: the rare staircase down to the Studio, shelves in the crawlspace, and upper floors up a staircase. */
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
            int base = 64;

            // 1. the stairwell down: a real spiral from Level 0's floor to the Studio's, walkable on foot, nothing but steps (no teleport, no dark)
            BackroomsGenerator.forceStudioStair = true;
            Layout st = null;
            int stx = 0, stz = 12;
            for (int t = 0; t < 8 && st == null; t++) {
                final int tt = t;
                Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0), 200 + tt, 12, 0, base, null, RandomSource.create(70 + tt)));
                if (Lx != null && Lx.v3) { st = Lx; stx = 200 + t; }
            }
            check(st != null, "no new-style section in 8 tries");
            final int tx = stx, tz = stz;
            final Layout S = st;
            int[] walk = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int[] c = net.lal.backrooms.layers.Shaft.cellCenter(L.getSeed(), tx, tz, net.lal.backrooms.layers.Shaft.SALT_LS);
                Studio.ensure(L, Math.floorDiv(c[0], net.lal.backrooms.studio.StudioBuilder.CELL), Math.floorDiv(c[1], net.lal.backrooms.studio.StudioBuilder.CELL));
                int fTop = S.origin.getY(), fBot = net.lal.backrooms.Strata.STUDIO_FLOOR;
                BlockPos head = net.lal.backrooms.layers.Shaft.headDoor(c[0], c[1], fBot, fTop), foot = net.lal.backrooms.layers.Shaft.footDoor(c[0], c[1], fBot);
                int down = StrataWalk.walk(L, head, foot, c[0] - 40, c[1] - 40, c[0] + 40, c[1] + 40, fBot, fTop + 4);
                int up = StrataWalk.walk(L, foot, head, c[0] - 40, c[1] - 40, c[0] + 40, c[1] + 40, fBot, fTop + 4);
                return new int[]{down, up, fTop - fBot};
            });
            BackroomsGenerator.forceStudioStair = false;
            System.out.println("[stairs] stairwell down to the Studio: " + walk[0] + " steps down, " + walk[1] + " up, for a drop of " + walk[2]);
            check(walk[0] >= walk[2] - 2 && walk[1] >= walk[2] - 2, "no walk down the Studio stairwell: " + walk[0] + " / " + walk[1]);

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
                for (int k = 1; k <= BackroomsGenerator.STAIR_LEN; k++) {
                    var sb = lv.getBlockState(foot.relative(d, k).above(BackroomsGenerator.stairH(k)));
                    boolean ok = BackroomsGenerator.stairLanding(k) ? sb.is(net.lal.backrooms.BackroomsMod.LEVEL0_CARPET) : sb.is(net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_STAIRS);
                    if (!ok) return false;
                }
                return BackroomsGenerator.stairH(BackroomsGenerator.STAIR_LEN) == BackroomsGenerator.FLOOR_GAP;
            });
            System.out.println("[stairs] upper floor at y " + up.staircase[4] + ": 16 steps = " + stairs);
            check(stairs, "the staircase to the upper floor is broken");
            // 4. /backrooms locate <level> <thing>: Level 0 wrote down where it built these
            var marks = server.computeOnServer(sv -> {
                var lm = net.lal.backrooms.Landmarks.get(sv);
                int rooms = 0;
                for (String r : net.lal.backrooms.Locator.L0_ROOMS) rooms += lm.all("l0:" + r).size();
                return new int[]{lm.all("l0:studio_stair").size(), lm.all("l0:crawl_ladder").size(), lm.all("l0:upper_stair").size(), rooms};
            });
            System.out.println("[stairs] landmarks: studio_stair " + marks[0] + ", crawl_ladder " + marks[1] + ", upper_stair " + marks[2] + ", rooms " + marks[3]);
            check(marks[0] > 0 && marks[1] > 0 && marks[2] > 0 && marks[3] > 0, "Level 0 didn't write down its stairs and rooms");
            for (String cmd : new String[]{"backrooms locate level0 studio_stair", "backrooms locate level0 pit_grid", "backrooms locate level0", "backrooms locate studio hollow_suburb",
                    "backrooms locate dreamworld village_hills", "backrooms locate level0 nonsense", "backrooms locate levels", "backrooms locate level0 rooms", "backrooms locate level0 stairs"})
                server.runCommand("execute as @p at @p run " + cmd);
            check(net.lal.backrooms.Locator.things("level0", false).contains("pit_grid") && !net.lal.backrooms.Locator.things("level0", false).contains("exit")
                    && net.lal.backrooms.Locator.things("level0", true).contains("exit"), "the thing lists are wrong (the Exit must be typed only)");
            System.out.println(String.format(Locale.ROOT, "[stairs] ok"));
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
