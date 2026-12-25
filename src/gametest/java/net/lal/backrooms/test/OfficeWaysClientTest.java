package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Strata;
import net.lal.backrooms.offices.OfficeLift;
import net.lal.backrooms.offices.OfficeLinks;
import net.lal.backrooms.offices.OfficePlan;
import net.lal.backrooms.offices.OfficeProps;
import net.lal.backrooms.offices.Offices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The ways up to the Office Floors from Level 0 and between them: the long stairwell on foot, the hatch's ladder, the lifts ridden, a hole fallen through, and the door on the top floor. */
public class OfficeWaysClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    private static void tp(ServerPlayer p, ServerLevel L, double x, double y, double z, float yaw, float pitch) {
        p.fallDistance = 0;
        p.teleportTo(L, x, y, z, Set.of(), yaw, pitch, false);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            Offices.paused = true;
            server.runOnServer(s -> me(s).setGameMode(GameType.SPECTATOR));
            // three sections of Level 0, one for each way
            int F = Strata.OFFICE_FLOOR;
            BlockPos[] at = new BlockPos[3];
            for (int half = 0; half < 2; half++) {
                server.runOnServer(s -> {
                    ServerLevel L = Level0Dimension.level(s);
                    for (int tx = 40; tx < 48; tx++) {
                        if (BackroomsTiles.get(L).floorY(tx, 40) == null) BackroomsGenerator.generateFloor(L, tx, 40, 0, 64, null, net.minecraft.util.RandomSource.create(5 + tx));
                        net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.tile(tx, 40));
                    }
                });
                ctx.waitTicks(60);
            }
            for (int w = 0; w < 3; w++) {
                int what = w;
                at[w] = server.computeOnServer(s -> {
                    ServerLevel L = Level0Dimension.level(s);
                    int tx = 40 + what * 3, tz = 40;
                    BackroomsTiles t = BackroomsTiles.get(L);
                    check(t.floorY(tx, tz) != null, "no section");
                    OfficeLinks.force = what;
                    boolean ok = false;
                    for (int n = 0; n < 2 && !ok; n++) ok = OfficeLinks.ensure(L, tx + n, tz);
                    check(ok, "no room for way " + what + ": " + OfficeLinks.why);
                    String n = new String[]{"l0:stairwell_up", "l0:hatch_up", "l0:lift"}[what];
                    return Landmarks.get(s).all(n).get(0).pos();
                });
            }
            // of the sections that want one, how many have room
            String room = server.computeOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                int had = 0, of = 0;
                StringBuilder why = new StringBuilder();
                OfficeLinks.force = 0;
                for (int tx = 40; tx < 48; tx++) {
                    if (OfficeLinks.capped(L, tx, 40)) { had++; of++; continue; }
                    of++;
                    if (OfficeLinks.ensure(L, tx, 40)) had++; else why.append(OfficeLinks.why).append("; ");
                }
                return had + " of " + of + " sections had room. " + why;
            });
            System.out.println("[officeways] " + room);
            System.out.println("[officeways] built at " + java.util.Arrays.toString(at));
            String o = server.computeOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                Set<Long> up = walk(L, net.lal.backrooms.layers.Shaft.footDoor(at[0].getX(), at[0].getZ(), at[0].getY() - 1).relative(net.lal.backrooms.layers.Shaft.bottomOut()), 14);
                long high = up.stream().filter(q -> BlockPos.getY(q) == F + 1).count(), low = up.stream().filter(q -> BlockPos.getY(q) == at[0].getY()).count();
                check(high > 60 && low > 60, "the long stairwell: " + high + " above, " + low + " below");
                for (int y = at[1].getY(); y <= F; y++) check(L.getBlockState(new BlockPos(at[1].getX(), y, at[1].getZ())).getBlock() instanceof LadderBlock, "no ladder at " + y);
                Set<Long> closet = walk(L, new BlockPos(at[1].getX() - 1, F + 1, at[1].getZ()), 14);
                check(closet.size() > 60, "shut in the closet: " + closet.size());
                check(!OfficeLinks.ensure(L, Math.floorDiv(at[0].getX(), BackroomsGenerator.TILE), Math.floorDiv(at[0].getZ(), BackroomsGenerator.TILE)), "a second way in one section");
                return high + " above, " + low + " below; closet " + closet.size();
            });
            System.out.println("[officeways] " + o);
            shot(ctx, sp, at[0].getX() - 6, at[0].getY(), at[0].getZ() - 1, -90, 0, "way_stairwell_foot");
            shot(ctx, sp, at[0].getX() - .5, at[0].getY() + 38, at[0].getZ() - .5, 45, 30, "way_stairwell_inside");
            shot(ctx, sp, at[1].getX() + 3.5, at[1].getY(), at[1].getZ() + 1.5, 110, -25, "way_hatch");
            shot(ctx, sp, at[1].getX() - 6, F + 1, at[1].getZ() + .5, -90, 5, "way_hatch_closet");
            shot(ctx, sp, at[2].getX() + 1.5, at[2].getY(), at[2].getZ() + 3.5, 170, 0, "way_lift_level0");
            // up in the lift, standing in it
            int lx = at[2].getX(), lz = at[2].getZ() - 3, ly = at[2].getY();
            server.runOnServer(s -> { ServerPlayer p = me(s); p.setGameMode(GameType.SURVIVAL); p.setHealth(20); tp(p, Level0Dimension.level(s), lx + .5, ly + .3, lz + .5, -50, 25); });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("way_lift_inside");
            server.runOnServer(s -> car(me(s)).press(me(s)));
            ctx.waitTicks(200);
            String mid = server.computeOnServer(s -> String.format("%.1f in a car at %.1f", me(s).getY(), car(me(s)).getY()));
            ctx.takeScreenshot("way_lift_shaft");
            int left = (F - ly + 1) * 5 + 60;
            ctx.waitTicks(Math.max(20, left - 160));
            String end = server.computeOnServer(s -> {
                ServerPlayer p = me(s);
                check(Math.abs(p.getY() - F - 1) < .3, "the lift left " + p.getY() + " (from " + ly + ", mid way " + mid + "), wanted " + (F + 1));
                check(p.getHealth() == 20, "hurt in the lift: " + p.getHealth());
                BlockState d = p.level().getBlockState(new BlockPos(lx, F + 1, lz + 2));
                check(d.is(OfficeProps.LIFT_DOOR) && d.getValue(OfficeProps.LiftDoor.OPEN), "the doors are shut upstairs: " + d);
                check(!p.level().getBlockState(new BlockPos(lx, ly, lz + 2)).getValue(OfficeProps.LiftDoor.OPEN), "the doors are open downstairs on an empty shaft");
                return "mid way " + mid + ", up at " + p.getY();
            });
            System.out.println("[officeways] " + end);
            // called back down from the landing
            server.runOnServer(s -> { ServerPlayer p = me(s); tp(p, Level0Dimension.level(s), lx + 2.5, F + 1.1, lz + 4.5, 180, 0); });
            ctx.waitTicks(10);
            server.runOnServer(s -> check(OfficeLift.callTo((ServerLevel) me(s).level(), new BlockPos(lx + 2, ly + 1, lz + 3)), "nothing came when called"));
            ctx.waitTicks(40);
            server.runOnServer(s -> check(((ServerLevel) me(s).level()).getEntitiesOfClass(OfficeLift.class, new AABB(new BlockPos(lx, F, lz)).inflate(1, 400, 1)).get(0).moving(), "it isn't on its way"));

            // the cores: one with a moving lift and a jammed one
            int[] core = server.computeOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                OfficePlan.ROOF_DOOR_IN = 1;
                for (int a = 0; a < 40; a++) for (int b = 0; b < 40; b++) {
                    int[] c = OfficePlan.coreSection(L.getSeed(), 60 + a, 60 + b);
                    int mv = -1, jm = -1;
                    for (int n = 0; n < 3; n++) { int k = OfficePlan.shaft(L.getSeed(), c[0], c[1], n); if (k == OfficePlan.MOVES) mv = n; if (k == OfficePlan.JAMMED) jm = n; }
                    if (mv < 0 || jm < 0) continue;
                    for (int k = 0; k < Strata.OFFICE_COUNT; k++) Offices.ensure(L, k, c[0], c[1]);
                    int[] q = OfficePlan.coreAt(L.getSeed(), c[0], c[1]);
                    return new int[]{c[0] * 64 + q[0], c[1] * 64 + q[1], mv, jm};
                }
                return null;
            });
            check(core != null, "no core with both");
            Offices.paused = false;
            shot(ctx, sp, core[0] + 12.5, F + 1, core[1] + 9.5, 180, 0, "way_lobby");
            shot(ctx, sp, core[0] + 8 + 4 * core[3] + .5, F + 1, core[1] + 7.5, 180, 0, "way_jammed");
            server.runOnServer(s -> me(s).setGameMode(GameType.SPECTATOR));
            ctx.waitTicks(90);
            int cx = core[0] + 8 + 4 * core[2], cz = core[1] + 2;
            server.runOnServer(s -> {
                var cars = ((ServerLevel) me(s).level()).getEntitiesOfClass(OfficeLift.class, new AABB(cx - 1, F - 5, cz - 1, cx + 2, 383, cz + 2));
                check(cars.size() == 1, cars.size() + " cars in the shaft");
                OfficeLift e = cars.get(0);
                ServerPlayer p = me(s);
                p.setGameMode(GameType.SURVIVAL);
                tp(p, (ServerLevel) p.level(), cx + .5, e.getY() + .25, cz + .5, 0, 0);
            });
            ctx.waitTicks(20);
            int[] ride = server.computeOnServer(s -> { OfficeLift e = car(me(s)); int k = e.stop(); e.press(me(s)); e.press(me(s)); e.press(me(s)); return new int[]{k, (k + 3) % 6}; });
            ctx.waitTicks(60 + 7 * 5 * 5 + 200);
            server.runOnServer(s -> { ServerPlayer p = me(s); check(Offices.floorAt(p.getY()) == ride[1], "rode from " + ride[0] + " to " + Offices.floorAt(p.getY()) + ", not " + ride[1]); });
            ctx.takeScreenshot("way_lift_doors_open");
            // down through a hole: where there are lifts, where there are none, and where nobody wrote the hole down
            for (int how = 0; how < 3; how++) {
            final int n = how;
            int[] hole = server.computeOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                for (int i = 200; i < 230; i++) for (int j = 200; j < 230; j++) {
                    OfficePlan p = OfficePlan.of(L.getSeed(), 4, i, j);
                    if (p.holes.isEmpty() || (p.core != null) != (n == 0) || n == 2 && i < 215) continue;
                    Offices.ensure(L, 4, i, j);
                    Offices.ensure(L, 3, i, j);
                    if (n == 2) unwrite(L, i, j);
                    return new int[]{i * 64 + p.holes.get(0)[0], j * 64 + p.holes.get(0)[1]};
                }
                return null;
            });
            check(hole != null, "no hole in 900 sections, " + n);
            shot(ctx, sp, hole[0] - 2.5, Offices.y(4) + 1, hole[1] + .5, -80, 35, "way_hole" + n);
            server.runOnServer(s -> { ServerPlayer p = me(s); p.setGameMode(GameType.SURVIVAL); p.setHealth(20); tp(p, (ServerLevel) p.level(), hole[0] + 1, Offices.y(4) + 1, hole[1] + 1, 0, 0); });
            ctx.waitTicks(40);
            server.runOnServer(s -> { ServerPlayer p = me(s); check(Offices.floorAt(p.getY()) == 3 && p.onGround() && p.getHealth() == 20, n + " fell to " + p.getY() + " with " + p.getHealth() + " by " + p.getLastDamageSource()); });
            }
            // and out
            shot(ctx, sp, core[0] + 2.5, Offices.y(5) + 1, core[1] + 4.5, 180, 10, "way_roof_door");
            server.runOnServer(s -> { ServerPlayer p = me(s); p.setGameMode(GameType.SURVIVAL); tp(p, (ServerLevel) p.level(), core[0] + 2.5, Offices.y(5) + 1, core[1] + 1.5, 180, 10); });
            ctx.waitTicks(20);
            ctx.getInput().pressKey(o2 -> o2.keyUse);
            ctx.waitTicks(60);
            server.runOnServer(s -> check(me(s).level() == s.overworld(), "the door led to " + me(s).level().dimension()));
        } finally {
            Offices.paused = false;
            OfficeLinks.force = -1;
            OfficePlan.ROOF_DOOR_IN = 40;
        }
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, double x, double y, double z, float yaw, float pitch, String name) {
        sp.getServer().runOnServer(s -> { me(s).setGameMode(GameType.SPECTATOR); tp(me(s), Level0Dimension.level(s), x, y, z, yaw, pitch); });
        ctx.waitTicks(14);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(name);
    }

    private static OfficeLift car(ServerPlayer p) {
        var l = ((ServerLevel) p.level()).getEntitiesOfClass(OfficeLift.class, p.getBoundingBox().inflate(1.5, 4, 1.5));
        check(!l.isEmpty(), "no car round " + p.position());
        return l.get(0);
    }

    private static double top(ServerLevel L, BlockPos p) {
        BlockState s = L.getBlockState(p);
        if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && !(s.getBlock() instanceof net.lal.backrooms.studio.StudioProps.ShutDoor)) return 0;
        var c = s.getCollisionShape(L, p);
        return c.isEmpty() ? 0 : c.max(Direction.Axis.Y);
    }

    /** Everywhere a walking player can get to within r blocks, a step up of one at most, a drop of one (so what's walked down can be walked up). */
    private static Set<Long> walk(ServerLevel L, BlockPos from, int r) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(from);
        seen.add(from.asLong());
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL)
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos n = p.relative(d).above(dy);
                    if (Math.abs(n.getX() - from.getX()) > r || Math.abs(n.getZ() - from.getZ()) > r) break;
                    if (top(L, n) > 0 || top(L, n.above()) > 0) { if (dy <= 0) break; continue; }
                    if (dy == 1 && top(L, p.above(2)) > 0) continue;
                    if (top(L, n.below()) < .9) continue;
                    if (seen.add(n.asLong())) q.add(n);
                    break;
                }
        }
        return seen;
    }

    /** Forgets that the holes round here are safe, as they were in the first jar. */
    private static void unwrite(ServerLevel L, int i, int j) { net.lal.backrooms.Strata.Chutes.get(L).all().removeIf(c -> Math.abs(c[0] - i * 64 - 32) < 64 && Math.abs(c[1] - j * 64 - 32) < 64); }
}
