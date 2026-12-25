package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Strata;
import net.lal.backrooms.offices.OfficePlan;
import net.lal.backrooms.offices.Offices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

/** The Office Floors: only ever over the old roof, whole on every floor, with the cores and their stairs in the same places all the way up; and what the areas look like. */
public class OfficesClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(s -> me(s).setGameMode(GameType.SPECTATOR));
            // every floor of the core's section and those round it
            String built = server.computeOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                check(L.getMaxY() == 383 && L.getMinY() == -704, "the world is " + L.getMinY() + " to " + L.getMaxY());
                Offices.paused = true;
                BlockPos at = Offices.arrival(L, 0);
                int i = Math.floorDiv(at.getX(), 64), j = Math.floorDiv(at.getZ(), 64);
                double ms = 0, most = 0;
                for (int k : new int[]{0, 2, 1, 5, 3, 4}) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { Offices.ensure(L, k, i + a, j + b); if (k > 0) { ms += Offices.lastMs; most = Math.max(most, Offices.lastMs); } }
                // nothing under the band, in any column
                int low = 0;
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                for (int x = 0; x < 64; x += 3) for (int z = 0; z < 64; z += 3) for (int y = 200; y <= Strata.OLD_ROOF; y++) if (!L.getBlockState(m.set(i * 64 + x, y, j * 64 + z)).isAir()) low++;
                check(low == 0, low + " blocks under y 320");
                // on foot from the first floor's corridor to every floor, and back down
                Set<Long> up = walk(L, at, i * 64, j * 64), down = null;
                StringBuilder o = new StringBuilder();
                for (int k = 0; k < Strata.OFFICE_COUNT; k++) {
                    int all = 0, got = 0;
                    OfficePlan p = OfficePlan.of(L.getSeed(), k, i, j);
                    for (int x = 1; x < 64; x++) for (int z = 1; z < 64; z++) if (p.cell[x][z] == OfficePlan.FREE) { all++; if (up.contains(BlockPos.asLong(i * 64 + x, Offices.y(k) + 1, j * 64 + z))) got++; }
                    o.append(got).append('/').append(all).append(' ');
                    check(got > all * .985, "floor " + (k + 1) + ": " + o);
                }
                down = walk(L, Offices.arrival(L, Strata.OFFICE_COUNT - 1), i * 64, j * 64);
                check(down.contains(at.asLong()), "no way back down");
                return String.format("%.0f ms a section (most %.0f); walked %s", ms / 45, most, o);
            });
            System.out.println("[offices] " + built);
            // what's there: every sort of area once, bright ones low down and dark ones high up, and each very rare place
            java.util.List<String> want = new java.util.ArrayList<>();
            for (OfficePlan.Kind k : OfficePlan.Kind.values()) if (k.ordinal() <= OfficePlan.Kind.SUNKEN.ordinal()) want.add("0 " + k.name() + (k == OfficePlan.Kind.PILLARS || k == OfficePlan.Kind.DARK || k == OfficePlan.Kind.INTERIOR ? " dark" : ""));
            for (String k : new String[]{"VACANT", "CUBES", "DOORS", "DECAY", "GLASS", "MEETING"}) want.add("4 " + k + " dark");
            for (String k : new String[]{"window", "no_carpet", "department", "left_on", "endless"}) want.add("1 " + k);
            StringBuilder missing = new StringBuilder();
            for (String t : want) {
                String[] w = t.split(" ");
                boolean seen = server.computeOnServer(s -> {
                    ServerLevel L = Level0Dimension.level(s);
                    BlockPos at = Offices.arrival(L, 0);
                    int f = Integer.parseInt(w[0]);
                    int[] g = Offices.find(L.getSeed(), f, Math.floorDiv(at.getX(), 64), Math.floorDiv(at.getZ(), 64), 26, (p, a) -> (w[1].equals(a.kind.name()) && a.rare == null || w[1].equals(a.rare) || w[1].equals("SUNKEN") && a.kind == OfficePlan.Kind.SUNKEN)
                            && a.dark == (w.length > 2) && (a.w() >= 8 && a.d() >= 8 || a.kind == OfficePlan.Kind.SERVICE));
                    if (g == null) return false;
                    Offices.ensure(L, f, g[0], g[1]);
                    OfficePlan p = OfficePlan.of(L.getSeed(), f, g[0], g[1]);
                    OfficePlan.Thing on = p.things.stream().filter(q -> q.name().equals("desk_left_on")).findFirst().orElse(null);
                    double best = 0;
                    int[] v = null;
                    float yaw = 0;
                    OfficePlan.Area A = p.areas.get(g[2]);
                    for (int x = Math.max(1, A.x0 + 1); x < Math.min(63, A.x1); x++) for (int z = Math.max(1, A.z0 + 1); z < Math.min(63, A.z1); z++) {
                        if (p.area[x][z] != g[2] || p.cell[x][z] != OfficePlan.FREE) continue;
                        if (on != null && w[1].equals("left_on") && Math.hypot(x - on.x(), z - on.z()) > 5) continue;
                        for (int d = 0; d < 8; d++) {                                          // the longest look there is, and what can be seen on the way
                            double dx = -Math.sin(Math.toRadians(d * 45 + 12)), dz = Math.cos(Math.toRadians(d * 45 + 12)), r = 0, side = 0;
                            while (r < 24) {
                                int u = (int) Math.floor(x + .5 + dx * r), q = (int) Math.floor(z + .5 + dz * r);
                                if (u < 0 || q < 0 || u > 63 || q > 63 || p.area[u][q] != g[2] || p.cell[u][q] == OfficePlan.WALL || p.cell[u][q] == OfficePlan.SOLID || r < 3 && p.cell[u][q] != OfficePlan.FREE) break;
                                r += .5;
                            }
                            for (OfficePlan.Thing q : p.things) { double ax = q.x() - x, az = q.z() - z, l = Math.hypot(ax, az); if (l > 2 && l < 14 && q.y() < 4 && (ax * dx + az * dz) / l > .8) side += q.name().equals("desk_left_on") ? 40 : .6; }
                            if (r > 4 && r + Math.min(20, side) > best) { best = r + Math.min(20, side); v = new int[]{x, z}; yaw = d * 45 + 12; }
                        }
                    }
                    if (v == null) return false;
                    me(s).teleportTo(L, p.i * 64 + v[0] + .5, Offices.y(f) + 1.1, p.j * 64 + v[1] + .5, Set.of(), yaw, 7, false);
                    return true;
                });
                if (!seen) { missing.append(t).append("; "); continue; }
                ctx.waitTicks(12);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot("offices_" + t.toLowerCase().replace(' ', '_'));
            }
            System.out.println("[offices] not found: " + missing);
            server.runOnServer(s -> { ServerLevel L = Level0Dimension.level(s); BlockPos c = Offices.arrival(L, 2); me(s).teleportTo(L, c.getX() - 9 + .5, c.getY(), c.getZ() - 4 + .5, Set.of(), 180, 10, false); });
            ctx.waitTicks(10);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("offices_stairs");
            // the command, and the ground going on under a player's feet
            server.runOnServer(s -> Offices.paused = false);
            server.runCommand("execute as @p run backrooms go offices 2");
            ctx.waitTicks(120);
            server.runOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                check(me(s).level() == L && Offices.floorAt(me(s).getY()) == 1, "the command went to " + me(s).position());
                check(Offices.Data.get(L).has(1, Math.floorDiv(me(s).getBlockX(), 64) + 2, Math.floorDiv(me(s).getBlockZ(), 64)), "nothing built two sections along");
            });
        } finally {
            Offices.paused = false;
        }
    }

    private static double top(ServerLevel L, BlockPos p) {
        BlockState s = L.getBlockState(p);
        if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && !(s.getBlock() instanceof net.lal.backrooms.studio.StudioProps.ShutDoor)) return 0;   // (they open)
        var c = s.getCollisionShape(L, p);
        return c.isEmpty() ? 0 : c.max(Direction.Axis.Y);
    }

    /** Everywhere a walking player can get to in one section: a step up of one at most, a drop of three. */
    static Set<Long> walk(ServerLevel L, BlockPos from, int x0, int z0) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(from);
        seen.add(from.asLong());
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL)
                for (int dy = 1; dy >= -3; dy--) {
                    BlockPos n = p.relative(d).above(dy);
                    if (n.getX() < x0 || n.getZ() < z0 || n.getX() > x0 + 63 || n.getZ() > z0 + 63) break;
                    if (top(L, n) > 0 || top(L, n.above()) > 0) { if (dy <= 0) break; continue; }
                    if (dy == 1 && top(L, p.above(2)) > 0) continue;
                    if (top(L, n.below()) < (L.getBlockState(n.below()).is(net.lal.backrooms.offices.OfficeProps.SUNK) ? .1 : .9)) continue;
                    if (seen.add(n.asLong())) q.add(n);
                    break;
                }
        }
        return seen;
    }
}
