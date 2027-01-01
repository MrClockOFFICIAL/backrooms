package net.lal.backrooms.test;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.level0.L0Build;
import net.lal.backrooms.level0.L0Check;
import net.lal.backrooms.level0.L0Style;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** A world from before the styles goes on with new sections: what's there already stays, but for a doorway or two; the seam is whole; and there's a way over it. And the commands. */
public class L0SeamClientTest implements FabricClientGameTest {
    static final int T = BackroomsGenerator.TILE;

    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        L0Check.SEEN.clear();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runCommand("gamemode spectator @a");
            for (L0Style st : L0Style.values()) {
                int at = 300 + 10 * st.ordinal();
                L0Style.force = st;
                server.runOnServer(s -> {
                    ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                    L0Build.before = true;                                           // an old section, with new ones on all four sides
                    Layout old = BackroomsGenerator.generateFloor(L, at, 60, 0, 64, null, RandomSource.create(at));
                    L0Build.before = false;
                    check(old != null && !old.v4, "no old section");
                    Map<BlockPos, BlockState> was = new HashMap<>();
                    for (int x = 1; x < T - 1; x++) for (int z = 1; z < T - 1; z++) for (int y = 64; y < 72; y++) {
                        BlockPos p = new BlockPos(at * T + x, y, 60 * T + z);
                        was.put(p, L.getBlockState(p));
                    }
                    int[][] round = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                    for (int[] d : round) {
                        Layout l = BackroomsGenerator.generateFloor(L, at + d[0], 60 + d[1], 0, 64, null, RandomSource.create(at + 7));
                        check(l != null && l.v4, "no new section beside it");
                        int ways = 0, run = 0;
                        for (int p = 2; p < T - 1; p++) {                            // two high, right through the seam
                            boolean open = true;
                            for (int n = -3; n <= 3; n++) for (int dy = 1; dy <= 2; dy++) {
                                int x = d[0] < 0 ? n : d[0] > 0 ? T + n : p, z = d[1] < 0 ? n : d[1] > 0 ? T + n : p;
                                open &= L.getBlockState(new BlockPos(at * T + x, 64 + dy, 60 * T + z)).getCollisionShape(L, BlockPos.ZERO).isEmpty();
                            }
                            if (open) run++; else { if (run > 0) ways++; run = 0; }
                        }
                        System.out.println("[seam] " + st + " " + d[0] + "," + d[1] + ": " + ways + " ways over, " + l.boundaryOpenings + " planned");
                        check(ways >= 1 && ways <= 4, st + ": " + ways + " ways between an old section and a new one");
                    }
                    int changed = 0;
                    for (var e : was.entrySet()) if (L.getBlockState(e.getKey()) != e.getValue()) changed++;
                    System.out.println("[seam] " + st + ": " + changed + " blocks inside the old section changed");
                    check(changed < 120, "the old section was built over: " + changed);
                });
            }
            check(L0Check.SEEN.isEmpty(), "holes: " + L0Check.SEEN);
            L0Style.force = null;
            // the commands
            for (L0Style st : L0Style.values()) {
                server.runCommand("backrooms level0 style " + st.name().toLowerCase());
                check(server.computeOnServer(s -> BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).style()) == st, "/backrooms level0 style " + st);
            }
            server.runCommand("backrooms level0 style open");
            int bx = 330, bz = 70;
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                Layout l = BackroomsGenerator.generateFloor(L, bx, bz, 0, 64, null, RandomSource.create(9));
                check(l.style == L0Style.OPEN, "it was built in " + l.style);
                var faults = L0Check.standing(L, bx, bz, 64);
                System.out.println("[seam] a whole section looked at as it stands: " + faults.size() + " to look at " + faults.subList(0, Math.min(5, faults.size())));
                check(faults.isEmpty(), "the command finds fault with a good section: " + faults);
                BlockPos wall = null;                                               // now knock a hole in it, and see that it's found
                for (int x = 60; x < 140 && wall == null; x++) for (int z = 60; z < 140 && wall == null; z++) if (l.airTop[x][z] == 0 && l.airTop[x][z - 1] == 0 && l.airTop[x][z + 1] == 0 && l.airTop[x - 1][z] >= 3 && l.airTop[x + 1][z] >= 3) wall = l.origin.offset(x, 2, z);
                check(wall != null, "no wall to knock a hole in");
                L.setBlock(wall, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                BlockPos w = wall;
                check(L0Check.standing(L, bx, bz, 64).stream().anyMatch(f -> f.at().equals(w)), "a hole in a wall wasn't found");
                s.getPlayerList().getPlayers().getFirst().teleportTo(L, l.origin.getX() + 100, 66, l.origin.getZ() + 100, java.util.Set.of(), 0, 0, true);
            });
            server.runCommand("execute as @p at @s run backrooms level0 validate 0");
        } finally {
            L0Style.force = null;
            L0Build.before = false;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }
}
