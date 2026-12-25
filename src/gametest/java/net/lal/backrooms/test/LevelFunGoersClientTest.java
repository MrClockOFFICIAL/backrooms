package net.lal.backrooms.test;

import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunBody;
import net.lal.backrooms.fun.FunDirector;
import net.lal.backrooms.fun.FunPlan;
import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.lal.backrooms.fun.PartygoerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The Partygoers: what they look like, and that each does its own trick. */
public class LevelFunGoersClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    /** One end of the longest straight hall in the areas round the first door: x, z, direction, blocks. */
    static int[] hall(ServerLevel L, int i, int j) {
        int[] o = null;
        for (int a0 = i - 1; a0 <= i + 1; a0++) for (int b0 = j - 1; b0 <= j + 1; b0++) {
            Fun.ensure(L, a0, b0);
            FunPlan p = FunPlan.of(L.getSeed(), a0, b0);
            for (int a = 0; a < FunPlan.N; a++) for (int b = 0; b < FunPlan.N; b++) for (int f = 1; f < 3; f++) {
                int n = 0, u = a, v = b;
                while (u < FunPlan.N && v < FunPlan.N && p.node[u][v] == -1 && (p.open[u][v] >> f & 1) != 0 && FunDirector.stands(L, new BlockPos(p.i * FunPlan.S + u * 4 + 2, Fun.FLOOR + 1, p.j * FunPlan.S + v * 4 + 2))) { n++; u += FunPlan.DX[f]; v += FunPlan.DZ[f]; }
                if (o == null || 4 * n > o[3]) o = new int[]{p.i * FunPlan.S + a * 4 + 2, p.j * FunPlan.S + b * 4 + 2, f, 4 * n};
            }
        }
        return o;
    }

    private static BlockPos along(int[] h, int n) { return new BlockPos(h[0] + n * FunPlan.DX[h[2]], Fun.FLOOR + 1, h[1] + n * FunPlan.DZ[h[2]]); }

    private static void clear(ServerLevel L) { for (PartygoerEntity g : FunDirector.all(L)) g.discard(); }

    /** In the hall, so far along, looking down it (or back up it). */
    private static void stand(MinecraftServer s, int[] h, int n, boolean back) {
        BlockPos b = along(h, n);
        float yaw = (float) Math.toDegrees(Math.atan2(-FunPlan.DX[h[2]], FunPlan.DZ[h[2]])) + (back ? 180 : 0);
        me(s).teleportTo(Fun.level(s), b.getX() + .5, b.getY(), b.getZ() + .5, Set.of(), yaw, 0, false);
        me(s).setHealth(20);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            FunDirector.paused = true;
            int[] h = server.computeOnServer(s -> hall(Fun.level(s), 0, 0));
            check(h[3] >= 24, "no hall long enough to try them in: " + h[3]);
            server.runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); stand(s, h, 0, false); });
            ctx.waitTicks(20);
            // what they look like: the four kinds in a row, and one close to
            for (int look = 0; look < 3; look++) {
                int v = look;
                server.runOnServer(s -> {
                    ServerLevel L = Fun.level(s);
                    clear(L);
                    stand(s, h, 0, false);
                    for (int k = 0; k < 4; k++) {
                        PartygoerEntity g = FunDirector.spawn(L, k, along(h, v == 2 ? 3 + k * 3 : 5 + k), 4000 + v * 31 + k * 7);
                        g.show = true;
                        double side = v == 2 ? 0 : (k - 1.5) * .72;
                        Vec3 at = g.position().add(side * FunPlan.DZ[h[2]], 0, side * FunPlan.DX[h[2]]);
                        float yaw = (float) Math.toDegrees(Math.atan2(FunPlan.DX[h[2]], -FunPlan.DZ[h[2]]));
                        if (v < 2) at = Vec3.atBottomCenterOf(along(h, 5)).add(side * FunPlan.DZ[h[2]], 0, side * FunPlan.DX[h[2]]);
                        g.snapTo(at.x, at.y, at.z, yaw, 0);
                        g.setYBodyRot(yaw);
                        g.setYHeadRot(yaw);
                        g.act(new int[][]{{PartygoerEntity.WAVE, PartygoerEntity.STAND, PartygoerEntity.TILT, PartygoerEntity.STAND}, {PartygoerEntity.BECKON, PartygoerEntity.PEEK_LEFT, PartygoerEntity.RUN, PartygoerEntity.GRAB}, {PartygoerEntity.SING, PartygoerEntity.SING, PartygoerEntity.SING, PartygoerEntity.SING}}[v][k]);
                    }
                });
                ctx.waitTicks(16);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot("goers_" + v);
            }
            // they can't be taken out of Level Fun
            server.runOnServer(s -> {
                ServerLevel L = Fun.level(s);
                clear(L);
                PartygoerEntity g = FunDirector.spawn(L, 2, along(h, 8), 3);
                check(g.teleport(new net.minecraft.world.level.portal.TeleportTransition(s.overworld(), new Vec3(0, 90, 0), Vec3.ZERO, 0, 0, net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING)) == null && g.level() == L, "one got out");
                for (int k = 0; k < 4; k++) { PartygoerEntity q = FunDirector.spawn(L, k, along(h, 8), 9); check(q.getMaxHealth() == PartygoerEntity.HEALTH[k], "hearts of " + k + ": " + q.getMaxHealth()); }
                clear(L);
            });
            // the Greeter: waves, doesn't come at you, doesn't hurt
            server.runOnServer(s -> { stand(s, h, 0, false); FunDirector.spawn(Fun.level(s), 0, along(h, 12), 5); });
            ctx.waitTicks(100);
            String greet = server.computeOnServer(s -> { PartygoerEntity g = FunDirector.all(Fun.level(s)).get(0); String o = String.format("waves %d at %.1f, act %d", g.waves, g.distanceTo(me(s)), g.act()); check(g.waves > 0 && me(s).getHealth() == 20 && g.distanceTo(me(s)) > 6, "the Greeter: " + o); return o; });
            // hit it, and everything near comes
            server.runOnServer(s -> {
                ServerLevel L = Fun.level(s);
                PartygoerEntity far = FunDirector.spawn(L, 2, along(h, Math.min(20, h[3] - 2)), 6), g = FunDirector.all(L).stream().filter(q -> q.kind() == 0).findFirst().get();
                far.mood = PartygoerEntity.Mood.PATROL;
                g.hurtServer(L, L.damageSources().playerAttack(me(s)), 1);
                check(far.mood == PartygoerEntity.Mood.HUNT, "nobody came when it was hit");
                clear(L);
            });
            // follow it in, and the door shuts and two more come
            boolean room = server.computeOnServer(s -> {
                ServerLevel L = Fun.level(s);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                    FunPlan p = FunPlan.of(L.getSeed(), i, j);
                    for (Room m : p.rooms) if (m.kind == Kind.PARTY || m.kind == Kind.MURAL) {
                        BlockPos c = Fun.clear(p, m), g = FunDirector.within(L, c, m, L.getRandom());
                        if (c.closerThan(g, 2) || !FunDirector.stands(L, g) || !FunDirector.stands(L, c)) continue;
                        me(s).teleportTo(L, c.getX() + .5, c.getY(), c.getZ() + .5, Set.of(), 0, 0, false);
                        PartygoerEntity e = FunDirector.spawn(L, 0, g, 8);
                        e.leadTo = c;
                        return true;
                    }
                }
                return false;
            });
            check(room, "no party room to be led into");
            ctx.waitTicks(130);
            String trap = server.computeOnServer(s -> { long n = FunDirector.all(Fun.level(s)).stream().filter(g -> g.kind() == 2).count(); var g = FunDirector.all(Fun.level(s)).stream().filter(q -> q.kind() == 0).findFirst(); String o = n + " Hunters, trap " + g.map(q -> q.trap).orElse(-9); check(n >= 1, "nobody came: " + o); clear(Fun.level(s)); return o; });
            // the Stalker: not while you look
            server.runOnServer(s -> { stand(s, h, 0, false); FunDirector.spawn(Fun.level(s), 1, along(h, 14), 5); });
            ctx.waitTicks(10);
            double[] seen = server.computeOnServer(s -> { PartygoerEntity g = FunDirector.all(Fun.level(s)).get(0); return new double[]{g.getX(), g.getZ()}; });
            ctx.waitTicks(60);
            double moved = server.computeOnServer(s -> { PartygoerEntity g = FunDirector.all(Fun.level(s)).get(0); return Math.hypot(g.getX() - seen[0], g.getZ() - seen[1]); });
            check(moved < .1, "the Stalker moved while it was looked at: " + moved);
            server.runOnServer(s -> stand(s, h, 0, true));
            ctx.waitTicks(40);
            double near = server.computeOnServer(s -> { var l = FunDirector.all(Fun.level(s)); return l.isEmpty() ? -1. : (double) l.get(0).distanceTo(me(s)); });
            check(near >= 0 && near < 11, "the Stalker didn't come while nobody looked: " + near);
            ctx.waitTicks(60);
            float after = server.computeOnServer(s -> { float a = me(s).getHealth(); clear(Fun.level(s)); return a; });
            check(after < 20, "the Stalker never touched anybody");
            // the Hunter: sees, runs, hits; and holds on now and then
            server.runOnServer(s -> { stand(s, h, 0, false); PartygoerEntity g = FunDirector.spawn(Fun.level(s), 2, along(h, Math.min(20, h[3] - 2)), 5); g.alert(me(s)); });
            ctx.waitTicks(20);
            double[] from = server.computeOnServer(s -> { PartygoerEntity g = FunDirector.all(Fun.level(s)).get(0); return new double[]{g.getX(), g.getZ()}; });
            ctx.waitTicks(20);
            double pace = server.computeOnServer(s -> { PartygoerEntity g = FunDirector.all(Fun.level(s)).get(0); return Math.hypot(g.getX() - from[0], g.getZ() - from[1]); });
            ctx.waitTicks(60);
            int hits = server.computeOnServer(s -> { PartygoerEntity g = FunDirector.all(Fun.level(s)).get(0); int n = g.hits; clear(Fun.level(s)); return n; });
            check(pace > 3.6 && pace < 6.6, "the Hunter's pace: " + pace + " blocks a second");
            check(hits > 0, "the Hunter never hit");
            // with the red cake on you, it waves
            server.runOnServer(s -> { stand(s, h, 0, false); FunBody.stained(me(s)); FunDirector.spawn(Fun.level(s), 2, along(h, 8), 5).alert(me(s)); });
            ctx.waitTicks(60);
            server.runOnServer(s -> { check(FunBody.disguised(me(s)), "the red cake didn't take"); check(me(s).getHealth() == 20, "it hurt one of its own"); check(FunDirector.all(Fun.level(s)).get(0).act() == PartygoerEntity.WAVE, "it didn't wave: " + FunDirector.all(Fun.level(s)).get(0).act()); clear(Fun.level(s)); });
            System.out.println(String.format("[goers] %s; %s; Stalker came to %.1f, left %.0f health; Hunter %.1f blocks a second, %d hits", greet, trap, near, after, pace, hits));
        } finally {
            FunDirector.paused = false;
        }
    }
}
