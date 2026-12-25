package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunBlocks;
import net.lal.backrooms.fun.FunDirector;
import net.lal.backrooms.fun.FunPlan;
import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.lal.backrooms.fun.FunProps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Level Fun: it builds, quickly; everywhere can be walked to but where it shouldn't be; there are no bodies in it; and what its zones look like. */
public class LevelFunClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    private static boolean free(ServerLevel L, BlockPos.MutableBlockPos m, int x, int y, int z) {
        BlockState s = L.getBlockState(m.set(x, y, z));
        return s.getBlock() instanceof DoorBlock || s.getCollisionShape(L, m).isEmpty() || s.getCollisionShape(L, m).max(net.minecraft.core.Direction.Axis.Y) <= .5 && y == Fun.FLOOR + 1;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            int S = FunPlan.S;
            server.runOnServer(s -> { Fun.paused = FunDirector.paused = true; me(s).setGameMode(GameType.SPECTATOR); });
            for (String w : List.of("body", "corpse", "limb", "bone", "skull", "organ", "flesh", "finger", "blood")) check(FunProps.names().stream().noneMatch(n -> n.contains(w)), "something called " + w);
            System.out.println("[fun] " + server.computeOnServer(s -> {
                ServerLevel L = Fun.level(s);
                check(L != null, "no such dimension");
                double ms = 0, most = 0;
                int n = 0;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { Fun.ensure(L, a, b); if (n++ > 2) { ms += Fun.lastMs; most = Math.max(most, Fun.lastMs); } }
                boolean[][] got = new boolean[3 * S][3 * S];
                ArrayDeque<int[]> todo = new ArrayDeque<>();
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                todo.add(new int[]{32, 46});
                got[32 + S][46 + S] = true;
                while (!todo.isEmpty()) {
                    int[] q = todo.poll();
                    for (int f = 0; f < 4; f++) {
                        int x = q[0] + FunPlan.DX[f], z = q[1] + FunPlan.DZ[f];
                        if (x < -S || z < -S || x >= 2 * S || z >= 2 * S || got[x + S][z + S] || !free(L, m, x, Fun.FLOOR + 1, z)) continue;
                        if (!free(L, m, x, Fun.FLOOR + 2, z)) continue;
                        got[x + S][z + S] = true;
                        todo.add(new int[]{x, z});
                    }
                }
                StringBuilder o = new StringBuilder(), miss = new StringBuilder();
                int all = 0, in = 0;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                    FunPlan p = FunPlan.of(L.getSeed(), a, b);
                    for (Room r : p.rooms) {
                        BlockPos c = Fun.clear(p, r);
                        boolean ok = got[c.getX() + S][c.getZ() + S];
                        if (r.kind == Kind.SEALED) { check(!ok, "a room with no way in has one: " + c); continue; }
                        if (r.kind == Kind.CAMP) continue;
                        all++;
                        if (ok) in++; else miss.append(r.kind).append(' ').append(c.toShortString()).append("; ");
                    }
                    for (int u = 0; u < FunPlan.N; u++) for (int v = 0; v < FunPlan.N; v++) if (p.node[u][v] == -1) { all++; if (got[a * S + u * 4 + 2 + S][b * S + v * 4 + 2 + S]) in++; else miss.append("hall ").append(a * S + u * 4 + 2).append(',').append(b * S + v * 4 + 2).append("; "); }
                }
                check(in >= all * .97, "can't be walked to: " + in + "/" + all + " " + miss.substring(0, Math.min(1500, miss.length())));
                return String.format("%.0f ms an area (most %.0f); %d of %d reached; not: %s", ms / 6, most, in, all, miss.substring(0, Math.min(400, miss.length())));
            }));
            StringBuilder none = new StringBuilder();
            for (Kind k : Kind.values()) {
                if (k == Kind.HALL) continue;
                String name = k.name().toLowerCase();
                int[] at = server.computeOnServer(s -> {
                    ServerLevel L = Fun.level(s);
                    for (int q = 0; q < 40; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                        if (Math.max(Math.abs(a), Math.abs(b)) != q) continue;
                        FunPlan p = FunPlan.of(L.getSeed(), a, b);
                        for (Room r : p.rooms) if (r.kind == k) return new int[]{a, b, r.x0, r.z0, r.x1, r.z1, r.high};
                    }
                    return null;
                });
                if (at == null) { none.append(name).append(' '); continue; }
                boolean play = k == Kind.PLAY;
                double x0 = at[0] * S + at[2] + 1.6, z0 = at[1] * S + at[3] + 1.6, x1 = at[0] * S + at[4] - .6, z1 = at[1] * S + at[5] - .6, y = Fun.FLOOR + (play ? 5.5 : 1.35);
                shot(ctx, sp, "fun_" + name, x0, y, z0, x1, play ? Fun.FLOOR + 1 : y + .6, z1);
                shot(ctx, sp, "fun_" + name + "_2", x1, y, z1, x0, play ? Fun.FLOOR + 1 : y + .6, z0);
            }
            for (int step = 1; step <= 5; step++) {                                                 // the halls, further and further in
                int d = new int[]{40, 160, 320, 560, 900}[step - 1];
                int[] at = server.computeOnServer(s -> {
                    ServerLevel L = Fun.level(s);
                    FunPlan p = FunPlan.of(L.getSeed(), Math.floorDiv(32 + d, S), 0);
                    int best = 0;
                    int[] o = {0, 0, 0};
                    for (int a = 0; a < FunPlan.N; a++) for (int b = 0; b < FunPlan.N; b++) for (int f = 0; f < 4; f++) {
                        int n = 0, u = a, v = b;
                        while (u >= 0 && v >= 0 && u < FunPlan.N && v < FunPlan.N && p.node[u][v] == -1 && (p.open[u][v] >> f & 1) != 0) { n++; u += FunPlan.DX[f]; v += FunPlan.DZ[f]; }
                        if (n > best) { best = n; o = new int[]{p.i * S + a * 4 + 2, p.j * S + b * 4 + 2, f}; }
                    }
                    return o;
                });
                shot(ctx, sp, "fun_hall_" + step, at[0] + .5, Fun.FLOOR + 1.6, at[1] + .5, at[0] + .5 + 9 * FunPlan.DX[at[2]], Fun.FLOOR + 2.2, at[1] + .5 + 9 * FunPlan.DZ[at[2]]);
            }
            for (String t : List.of("exit", "fake_exit")) {
                int[] at = server.computeOnServer(s -> { ServerLevel L = Fun.level(s); var l = Fun.locate(L, t, new BlockPos(0, 65, 0)); if (l.isEmpty()) return null; BlockPos b = l.get(0); FunPlan p = Fun.plan(L, b);
                    for (var e : p.exits) if (p.i * S + e.x() - FunPlan.DX[e.f()] == b.getX() && p.j * S + e.z() - FunPlan.DZ[e.f()] == b.getZ()) return new int[]{b.getX(), b.getZ(), e.f()}; return new int[]{b.getX(), b.getZ(), 0}; });
                check(at != null, "no " + t);
                shot(ctx, sp, "fun_" + t, at[0] + .5 - 1.6 * FunPlan.DX[at[2]], Fun.FLOOR + 1.7, at[1] + .5 - 1.6 * FunPlan.DZ[at[2]], at[0] + .5 + FunPlan.DX[at[2]], Fun.FLOOR + 2, at[1] + .5 + FunPlan.DZ[at[2]]);
            }
            // the Music Room's stage, and the tunnel under black light: it goes in, back and forth, and out
            int[][] at = server.computeOnServer(s -> {
                ServerLevel L = Fun.level(s);
                int music = 0, stages = 0, dark = 0, tunnels = 0;
                int[][] o = new int[3][];
                for (int q = 0; q < 26; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != q || music >= 30 && dark >= 30) continue;
                    FunPlan p = FunPlan.of(L.getSeed(), a, b);
                    if (p.rooms.stream().noneMatch(r -> r.kind == Kind.MUSIC || r.kind == Kind.BLACKLIGHT)) continue;
                    net.lal.backrooms.fun.FunRooms in = new net.lal.backrooms.fun.FunRooms(p);
                    for (Room r : p.rooms) {
                        if (r.kind != Kind.MUSIC && r.kind != Kind.BLACKLIGHT) continue;
                        var bits = in.bits.stream().filter(t -> t.x() > r.x0 && t.x() < r.x1 && t.z() > r.z0 && t.z() < r.z1).toList();
                        if (r.kind == Kind.MUSIC) music++; else dark++;
                        if (bits.isEmpty()) continue;
                        int x0 = 99, z0 = 99, x1 = 0, z1 = 0;
                        for (var t : bits) { x0 = Math.min(x0, t.x()); z0 = Math.min(z0, t.z()); x1 = Math.max(x1, t.x()); z1 = Math.max(z1, t.z()); }
                        if (r.kind == Kind.MUSIC) {
                            stages++;
                            var mic = in.things.stream().filter(t -> t.name().equals("microphone") && t.y() == 2 && p.at(t.x(), t.z()) == r).findFirst();
                            if (o[0] == null && mic.isPresent()) o[0] = new int[]{a * S + mic.get().x(), b * S + mic.get().z(), mic.get().f()};
                        } else { tunnels++; if (o[1] == null) o[1] = new int[]{a * S + x0, b * S + z0, a * S + x1, b * S + z1}; }
                    }
                }
                System.out.println("[fun] stages in " + stages + " of " + music + " Music Rooms, tunnels in " + tunnels + " of " + dark + " Blacklight Rooms");
                check(stages >= music * .7 && tunnels >= dark * .25, "too few stages or tunnels: " + stages + "/" + music + ", " + tunnels + "/" + dark);
                return o;
            });
            int[] st = at[0], tu = at[1];
            shot(ctx, sp, "fun_stage", st[0] + .5 + 6.5 * FunPlan.DX[st[2]], Fun.FLOOR + 1.6, st[1] + .5 + 6.5 * FunPlan.DZ[st[2]], st[0] + .5, Fun.FLOOR + 3, st[1] + .5);
            shot(ctx, sp, "fun_tunnel_out", tu[0] - 1.4, Fun.FLOOR + 1.8, tu[1] - 1.4, tu[2], Fun.FLOOR + 2, tu[3]);
            int[] end = server.computeOnServer(s -> {
                ServerLevel L = Fun.level(s);
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                java.util.Map<Long, int[]> from = new java.util.HashMap<>();
                ArrayDeque<int[]> todo = new ArrayDeque<>();
                int air = 0;
                int[] first = null, last = null;
                for (int x = tu[0]; x <= tu[2]; x++) for (int z = tu[1]; z <= tu[3]; z++) if (free(L, m, x, Fun.FLOOR + 1, z) && free(L, m, x, Fun.FLOOR + 2, z)) {
                    air++;
                    if (first == null && (x == tu[0] || z == tu[1] || x == tu[2] || z == tu[3])) first = new int[]{x, z, 0};
                }
                check(first != null, "no way into the tunnel");
                todo.add(first);
                from.put(BlockPos.asLong(first[0], 0, first[1]), first);
                while (!todo.isEmpty()) { last = todo.poll(); for (int f = 0; f < 4; f++) { int x = last[0] + FunPlan.DX[f], z = last[1] + FunPlan.DZ[f];
                    if (x < tu[0] || z < tu[1] || x > tu[2] || z > tu[3] || from.containsKey(BlockPos.asLong(x, 0, z)) || !free(L, m, x, Fun.FLOOR + 1, z) || !free(L, m, x, Fun.FLOOR + 2, z)) continue;
                    int[] n = {x, z, last[2] + 1}; from.put(BlockPos.asLong(x, 0, z), n); todo.add(n); } }
                System.out.println("[fun] a tunnel " + last[2] + " long, " + from.size() + " of " + air);
                check(from.size() == air && last[2] >= 14, "the tunnel doesn't go through: " + from.size() + " of " + air + ", " + last[2] + " long");
                check(last[0] == tu[0] || last[1] == tu[1] || last[0] == tu[2] || last[1] == tu[3], "the tunnel stops inside");
                for (int[] c : from.values()) if (c[2] == 3) return new int[]{first[0], first[1], c[0], c[1]};
                return new int[]{first[0], first[1], last[0], last[1]};
            });
            shot(ctx, sp, "fun_tunnel", end[0] + .5, Fun.FLOOR + 1.55, end[1] + .5, end[2] + .5, Fun.FLOOR + 2.4, end[3] + .5);
            // a Play Room a long way in, where the air's gone out of things
            int[] deep = server.computeOnServer(s -> {
                for (int a = 5; a < 40; a++) for (int b = 0; b < 12; b++) { FunPlan p = FunPlan.of(Fun.level(s).getSeed(), a, b); for (Room r : p.rooms) if (r.kind == Kind.PLAY && r.step >= 3 && Math.floorMod(r.roll, 3) != 0) return new int[]{a * S + r.x0, b * S + r.z0, a * S + r.x1, b * S + r.z1}; }
                return null;
            });
            check(deep != null, "no Play Room deep in");
            shot(ctx, sp, "fun_play_deep", deep[0] + 1.6, Fun.FLOOR + 9, deep[1] + 1.6, deep[2], Fun.FLOOR + 2, deep[3]);
            shot(ctx, sp, "fun_play_deep_2", deep[2] - .6, Fun.FLOOR + 9, deep[3] - .6, deep[0], Fun.FLOOR + 2, deep[1]);
            System.out.println("[fun] none found of: " + none);
        } finally {
            Fun.paused = FunDirector.paused = false;
        }
    }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, double x, double y, double z, double tx, double ty, double tz) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z)), pitch = (float) -Math.toDegrees(Math.atan2(ty - y - 1, Math.hypot(tx - x, tz - z)));
        sp.getServer().runOnServer(s -> {
            ServerLevel L = Fun.level(s);
            int i = Math.floorDiv((int) Math.floor(x), FunPlan.S), j = Math.floorDiv((int) Math.floor(z), FunPlan.S);
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) Fun.ensure(L, i + a, j + b);
            me(s).teleportTo(L, x, y - .6, z, Set.of(), yaw, pitch, false);
        });
        ctx.waitTicks(14);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(name);
    }
}
