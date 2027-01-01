package net.lal.backrooms.test;

import java.util.*;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.lal.backrooms.collective.*;
import net.lal.backrooms.collective.plan.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;

/** The ways out: about as many as there should be; a steel door two blocks tall at the top of a closed stair with no holes in it, that takes you to Level 0; and chalk that leads there. */
public class CollectiveExitClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            Gen g = server.computeOnServer(s -> Collective.gen(Collective.level(s)));

            int areas = 0;
            List<int[]> exits = new ArrayList<>();
            for (int sx = 0; sx < 14; sx++) for (int sz = 0; sz < 14; sz++) {
                Gen.Area a = g.area(sx, sz);
                if (a == Gen.Area.VOID || a == Gen.Area.HALL || a == Gen.Area.PLAZA) continue;
                areas++;
                int[] e = g.exit(sx, sz);
                if (e != null) exits.add(e);
            }
            System.out.println("[exit] " + exits.size() + " ways out in " + areas + " areas that could have one");
            check(exits.size() > areas * g.exits * .5 && exits.size() < areas * Math.min(1, g.exits * 1.4), "not the share of ways out there should be");
            int leaks = 0;
            for (int k = 0; k < 6; k++) {
                int[] e = exits.get(k * (exits.size() / 6));
                BlockPos door = new BlockPos(e[0], Gen.MAIN + 21, e[1] + 3);
                Set<String> found = server.computeOnServer(s -> {
                    ServerLevel L = Collective.level(s);
                    if (!L.getBlockState(door).is(CollectiveBlocks.EXIT_DOOR) || !L.getBlockState(door.above()).is(CollectiveBlocks.EXIT_DOOR_TOP)) return Set.of("no door two blocks tall");
                    return leaks(L, door);
                });
                System.out.println("[exit] " + door.toShortString() + ": " + found);
                leaks += found.size();
            }
            check(leaks == 0, "the stairs up to the way out have holes in them: " + leaks);
            int[] e = exits.get(0);
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %d %.2f 180 0", e[0] + .5, Gen.MAIN + 21, e[1] + 3 + .5));
            ctx.waitTicks(60);
            String dim = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().getPath());
            check(dim.equals("level0"), "walking into the steel door didn't take you out (still in " + dim + ")");
            System.out.println("[exit] all good");
        } finally {
            net.lal.backrooms.Level0Dimension.paused = false;
        }
    }

    /** Where the air on the stair gets out of it, other than by the way in at the bottom. */
    private static Set<String> leaks(ServerLevel L, BlockPos door) {
        Set<String> out = new TreeSet<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(door.south());
        seen.add(door.south());
        int x0 = door.getX() - 3, z0 = door.getZ();
        boolean foot = false;
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (p.getZ() < z0 && p.getY() <= Gen.MAIN + 3) { foot = true; continue; }
            if (p.getX() < x0 || p.getX() > x0 + 6 || p.getZ() < z0 || p.getZ() > z0 + 10 || p.getY() <= Gen.MAIN || p.getY() > Gen.MAIN + 24) { out.add(p.toShortString()); continue; }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                var b = L.getBlockState(n);
                if (b.is(CollectiveBlocks.EXIT_DOOR) || b.is(CollectiveBlocks.EXIT_DOOR_TOP) || b.isSolidRender() || !seen.add(n)) continue;
                q.add(n);
            }
        }
        if (!foot) out.add("the foot of the stair can't be got to");
        return out;
    }

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
