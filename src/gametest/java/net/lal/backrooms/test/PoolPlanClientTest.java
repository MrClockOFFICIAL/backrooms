package net.lal.backrooms.test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.pools.Floors;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.PoolSounds;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.pools.Stack;
import net.lal.backrooms.pools.Ways;
import net.lal.backrooms.pools.client.PoolClient;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The six floors as they are planned, over hundreds of regions and with nothing built: every two floors one over the other are joined both ways in every region; nothing overlaps; each
 * kind of area is only on its floors; and everything turns up about as often as it is meant to. Then what the areas do: their names, their sounds, and the Ice Bath's cold.
 */
public class PoolPlanClientTest implements FabricClientGameTest {
    private static final int SIDE = 22;

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        PoolConfig.get().layout = "v4";
        Poolrooms.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(c -> c.setSeed("77")).create()) {
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            System.out.println("[plan] " + server.computeOnServer(s -> plans(Poolrooms.stack(s.getLevel(Poolrooms.KEY)))));
            areas(ctx, server);
        } finally {
            Poolrooms.pauseBuilding = false;
        }
    }

    private static String plans(Stack stack) {
        Map<Ways, Integer> n = new EnumMap<>(Ways.class);
        int regions = 0, atriums = 0;
        for (int rx = 40; rx < 40 + SIDE; rx++)
            for (int rz = -SIDE; rz < 0; rz++) {
                List<Stack.Feature> l = stack.of(rx, rz);
                regions++;
                boolean[] joined = new boolean[stack.count];
                int big = 0;
                for (Stack.Feature f : l) {
                    n.merge(f.type, 1, Integer::sum);
                    if (f.type.ordinal() <= Ways.MOSAIC.ordinal()) big++;
                    check(f.top >= 0 && f.bottom < stack.count && f.a >= 0 && f.b >= 0 && f.a + f.w < Stack.nodes() + 1 && f.b + f.d < Stack.nodes() + 1, f.type + " does not fit region " + rx + "," + rz);
                    if (f.type.area()) check(f.type.likes(stack.kinds[f.top]), f.type + " on " + stack.kinds[f.top]);
                    if (f.type.bothWays()) for (int k = f.top; k < f.bottom; k++) joined[k] = true;
                    for (Stack.Feature g : l)
                        if (g != f && f.top <= g.bottom && g.top <= f.bottom)
                            check(f.a + f.w <= g.a || g.a + g.w <= f.a || f.b + f.d <= g.b || g.b + g.d <= f.b, f.type + " and " + g.type + " overlap in region " + rx + "," + rz);
                }
                check(big <= 1, big + " atriums in region " + rx + "," + rz);
                atriums += big;
                for (int k = 0; k + 1 < stack.count; k++) check(joined[k], "nothing goes both ways between floors " + k + " and " + (k + 1) + " in region " + rx + "," + rz + ": " + l.stream().map(f -> f.type + "@" + f.top + "-" + f.bottom).toList());
            }
        double rate = atriums / (double) regions, want = PoolConfig.get().floors.atriums;
        check(Math.abs(rate - want) < 4 * Math.sqrt(want * (1 - want) / regions), "atriums in " + rate + " of regions, not " + want);
        StringBuilder missing = new StringBuilder();
        for (Ways w : Ways.values()) if (w.ordinal() > Ways.MOSAIC.ordinal() && !n.containsKey(w)) missing.append(' ').append(w);
        check(missing.isEmpty(), "never planned in " + regions + " regions:" + missing);
        return regions + " regions, atriums in 1 of " + Math.round(regions / (double) Math.max(1, atriums)) + "; " + n;
    }

    /** A sample of a few areas, with the player in them. */
    private static void areas(ClientGameTestContext ctx, TestServerContext server) {
        Ways[] kinds = {Ways.ICE_BATH, Ways.HAMMAM, Ways.ORGAN, Ways.MOSAIC, Ways.SPA};
        String[] loops = {"ice", "steam", "organ", "atrium", "whirlpools"};
        int[] tints = {0, 7, 0, 6, 0};
        for (int k = 0; k < kinds.length; k++) {
            Ways w = kinds[k];
            int rx = 90 + k * 2;
            int[] at = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                Stack stack = Poolrooms.stack(L);
                int span = w.sampleSpan();
                Stack.Feature f = stack.sample(w, rx, 90, w.sampleTop(stack.count, span), span);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                for (int r = 0; r < 40; r++)                                                  // the wettest place near the middle for the ice bath, else any dry one
                    for (int x = f.x0; x < f.x0 + f.wide; x++) for (int z = f.z0; z < f.z0 + f.deep; z++) {
                        if (Math.max(Math.abs(x - f.x0 - f.wide / 2), Math.abs(z - f.z0 - f.deep / 2)) != r) continue;
                        net.minecraft.core.BlockPos q = new net.minecraft.core.BlockPos(x, f.lo - (w == Ways.ICE_BATH ? 1 : 0), z);
                        boolean wet = !L.getFluidState(q).isEmpty();
                        if (w == Ways.ICE_BATH ? !wet : !L.getBlockState(q).isAir() || !L.getBlockState(q.above()).isAir() || !L.getBlockState(q.below()).isCollisionShapeFullBlock(L, q.below())) continue;
                        p.teleportTo(L, x + 0.5, q.getY(), z + 0.5, java.util.Set.of(), 0, 0, true);
                        return new int[]{x, q.getY(), z};
                    }
                return null;
            });
            check(at != null, "nowhere to stand in " + w);
            ctx.waitTicks(60);
            String name = server.computeOnServer(s -> Poolrooms.areaOf(s.getLevel(Poolrooms.KEY), s.getPlayerList().getPlayers().get(0)));
            check(name.startsWith(w.title), w + " is called " + name);
            int area = ctx.computeOnClient(mc -> PoolClient.area()), tint = ctx.computeOnClient(mc -> PoolClient.tint());
            check(area >= 0 && PoolSounds.AREA[area].location().getPath().endsWith("." + loops[k]), w + " sounds like " + (area < 0 ? "nothing" : PoolSounds.AREA[area].location()));
            check(tint == tints[k], w + " has fog " + tint);
            if (w != Ways.ICE_BATH) continue;
            // the cold: nothing in the first half minute, then slowly
            server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).setHealth(20));
            server.runCommand("effect give @p water_breathing 999 0 true");
            ctx.waitTicks(500);
            float early = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getHealth());
            int frost = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getTicksFrozen());
            check(early == 20 && frost > 20, "after half a minute in the ice bath: health " + early + ", frost " + frost);
            ctx.waitTicks(700);
            float late = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getHealth());
            check(late < 20 && late > 8, "after a minute in the ice bath: health " + late);
            System.out.println("[plan] the ice bath: frost " + frost + " after 28 s, health " + late + " after 63 s");
        }
        System.out.println("[plan] names, sounds and fog are right for " + List.of(kinds));
    }
}
