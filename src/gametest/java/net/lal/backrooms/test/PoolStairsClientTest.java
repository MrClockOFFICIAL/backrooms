package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.PoolroomsGenerator;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The poolrooms' stairs: the spiral down from the hole, and the stairwells down to the dark level. */
public class PoolStairsClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 200;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Basement.never = true;                 // poolrooms go where a basement would
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamemode creative @p");
            BlockPos gen = new BlockPos(3300, 0, 3100);
            tp(ctx, server, gen.getX() + 0.5, 1, gen.getZ() + 0.5, 0, 0);
            BackroomsGenerator.Layout L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(5), false));
            PoolroomsGenerator.Plan P = server.computeOnServer(s -> PoolroomsGenerator.generate(s.overworld(), L.spawn, RandomSource.create(9)));
            if (P == null) throw new AssertionError("no poolrooms");
            ctx.waitTicks(20);
            BlockPos c = P.centre;
            int top = P.backroomsFloor, pw = P.walkway;
            System.out.printf(Locale.ROOT, "[stairs] centre %s, backrooms floor %d, walkway %d, stairwells %d%n", c, top, pw, P.stairwells);
            // the spiral, layer by layer
            server.runOnServer(s -> {
                for (int y = top + 1; y >= pw - 3; y--) {
                    StringBuilder sb = new StringBuilder();
                    sb.append(String.format(Locale.ROOT, "[stairs] y=%d%n", y));
                    for (int z = -6; z <= 6; z++) {
                        sb.append("[stairs]   ");
                        for (int x = -6; x <= 6; x++) sb.append(code(s.overworld().getBlockState(new BlockPos(c.getX() + x, y, c.getZ() + z))));
                        sb.append('\n');
                    }
                    System.out.print(sb);
                }
            });
            // walk it: up the spiral from the walkway to the backrooms floor, and back down; and up every stairwell from the dark level
            boolean[] spiral = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                BlockPos below = null, above = null;
                for (int d = 8; d <= 9 && below == null; d++)
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        BlockPos q = c.relative(dir, d).atY(pw + 1);
                        if (standable(lv, q) && !lv.getBlockState(q).is(net.minecraft.world.level.block.Blocks.WATER)) { below = q; break; }
                    }
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos q = c.relative(dir, 7).atY(top + 1);
                    if (standable(lv, q)) { above = q; break; }
                }
                System.out.println("[stairs] walk from " + below + " up to the backrooms floor near " + above);
                boolean up = below != null && walk(lv, below, c, 14, q -> q.getY() == top + 1 && Math.max(Math.abs(q.getX() - c.getX()), Math.abs(q.getZ() - c.getZ())) >= 5);
                boolean down = above != null && walk(lv, above, c, 14, q -> q.getY() == pw + 1 && Math.hypot(q.getX() - c.getX(), q.getZ() - c.getZ()) >= 8);
                return new boolean[]{up, down};
            });
            System.out.printf(Locale.ROOT, "[stairs] the spiral: up from the walkway to the backrooms floor %s, down %s%n", spiral[0], spiral[1]);
            int[] wells = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                int n = 0, ok = 0;
                // group the stairwells' steps by which touch (a step and the next are a block apart), and take each one's lowest
                java.util.List<java.util.List<BlockPos>> groups = new java.util.ArrayList<>();
                for (int[] st : P.stairs) {
                    if (st.length != 5) continue;
                    BlockPos q = P.world(st[0], st[1], st[2]);
                    java.util.List<BlockPos> into = null;
                    for (var g : groups)
                        if (g.stream().anyMatch(o -> Math.abs(o.getX() - q.getX()) + Math.abs(o.getZ() - q.getZ()) <= 2 && Math.abs(o.getY() - q.getY()) <= 1)) { into = g; break; }
                    if (into == null) groups.add(into = new java.util.ArrayList<>());
                    into.add(q);
                }
                java.util.List<BlockPos> feet = groups.stream().map(g -> g.stream().min(java.util.Comparator.comparingInt(BlockPos::getY)).get()).toList();
                for (BlockPos foot : feet) {
                    n++;
                    boolean climbs = walk(lv, foot.above(), foot, 24, q -> q.getY() == pw + 1);
                    System.out.println("[stairs] stairwell foot " + foot + ": climbs back up to the walkway " + climbs);
                    if (climbs) ok++;
                }
                return new int[]{n, ok};
            });
            check(spiral[0] && spiral[1], "you can't walk the spiral stairs between the backrooms and the poolrooms");
            check(wells[0] == P.stairwells && wells[1] == wells[0], "a stairwell down to the dark level can't be climbed");
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            // photos of the spiral, from where you'd stand: the edge of the hole, looking down it; the walkway round the
            // pool, looking up at it from each side; the foot of it, and the path off it; and a stairwell going down
            server.runCommand("gamemode spectator @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            look(ctx, server, c.getX() + 6.5, top + 1, c.getZ() + 0.5, Vec3.atCenterOf(c.atY(top - 5)).add(-1, 0, 0));
            snap(ctx, sp, "pool_spiral_from_hole");
            look(ctx, server, c.getX() + 3.5, top + 3, c.getZ() + 3.5, Vec3.atCenterOf(c.atY(pw + 1)));
            snap(ctx, sp, "pool_spiral_down_the_hole");
            // from the walkway round the pool: dry spots with a clear view of the column, a few angles apart
            java.util.List<BlockPos> cams = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                java.util.List<BlockPos> out = new java.util.ArrayList<>();
                for (int k = 0; k < 16 && out.size() < 3; k++) {
                    double a = k * Math.PI / 8;
                    for (int d = 9; d <= 13; d++) {
                        BlockPos q = BlockPos.containing(c.getX() + 0.5 + Math.cos(a) * d, pw + 1, c.getZ() + 0.5 + Math.sin(a) * d);
                        if (!lv.getBlockState(q).isAir() || !lv.getBlockState(q.above()).isAir() || passable(lv, q.below()) || wet(lv, q.below())) continue;
                        var hit = lv.clip(new net.minecraft.world.level.ClipContext(Vec3.atCenterOf(q).add(0, 1.1, 0), Vec3.atCenterOf(c.atY(pw + 4)),
                                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                        if (Math.hypot(hit.getLocation().x - c.getX() - 0.5, hit.getLocation().z - c.getZ() - 0.5) > 5) continue;   // something in the way
                        if (out.stream().allMatch(o -> o.distSqr(q) > 49)) out.add(q);
                        break;
                    }
                }
                return out;
            });
            for (int i = 0; i < cams.size(); i++) {
                BlockPos cam = cams.get(i);
                look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, Vec3.atCenterOf(c.atY(pw + 6)));
                snap(ctx, sp, "pool_spiral_side_" + (i + 1));
            }
            for (int[] f : P.features) {
                if (f[0] != PoolroomsGenerator.F_SPIRAL_FOOT) continue;
                BlockPos foot = P.world(f[1], pw + 1, f[2]);
                Vec3 out = Vec3.atCenterOf(foot).subtract(Vec3.atCenterOf(c.atY(pw + 1))).normalize();
                look(ctx, server, foot.getX() + 0.5 + out.x * 4.6, pw + 1, foot.getZ() + 0.5 + out.z * 4.6, Vec3.atCenterOf(c.atY(pw + 3)));
                snap(ctx, sp, "pool_spiral_foot");
            }
            for (int[] f : P.features) {
                if (f[0] != PoolroomsGenerator.F_STAIRWELL) continue;
                BlockPos o = P.world(f[1], pw + 1, f[2]);
                look(ctx, server, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, Vec3.atCenterOf(o.below(8)));
                for (Direction dir : Direction.Plane.HORIZONTAL) {                  // stand at the top, looking down the flight
                    BlockPos step = o.relative(dir, 3).below(3);
                    if (server.computeOnServer(s -> s.overworld().getBlockState(step).getBlock() instanceof StairBlock)) {
                        BlockPos cam = o.relative(dir.getOpposite(), 1);
                        look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, Vec3.atCenterOf(o.relative(dir, 9).below(8)));
                        break;
                    }
                }
                snap(ctx, sp, "pool_stairwell_down");
                break;
            }
            System.out.println("[stairs] done");
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static boolean passable(ServerLevel lv, BlockPos p) {
        BlockState s = lv.getBlockState(p);
        return s.getCollisionShape(lv, p).isEmpty();
    }

    private static boolean wet(ServerLevel lv, BlockPos p) {
        return lv.getBlockState(p).getFluidState().is(net.minecraft.tags.FluidTags.WATER);
    }

    /** Somewhere a player can be: room for them, and something under them (or water to swim in). */
    private static boolean standable(ServerLevel lv, BlockPos p) {
        return passable(lv, p) && passable(lv, p.above()) && (!passable(lv, p.below()) || wet(lv, p) || wet(lv, p.below()));
    }

    /**
     * Walks like a player from {@code start} (feet) within {@code r} blocks of {@code around}: along, down drops of up
     * to three, up one block only by stairs (or out of water), with headroom; true if it gets somewhere {@code goal} likes.
     */
    private static boolean walk(ServerLevel lv, BlockPos start, BlockPos around, int r, java.util.function.Predicate<BlockPos> goal) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
        seen.add(start);
        q.add(start);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (goal.test(p)) return true;
            if (wet(lv, p) && standable(lv, p.above()) && seen.add(p.above())) q.add(p.above());          // swim up
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (Math.abs(n.getX() - around.getX()) > r || Math.abs(n.getZ() - around.getZ()) > r) continue;
                BlockPos to = null;
                if (standable(lv, n)) to = n;
                else if (standable(lv, n.above()) && passable(lv, p.above(2))
                        && (lv.getBlockState(n).getBlock() instanceof StairBlock || wet(lv, p))) to = n.above();      // up a step
                else if (passable(lv, n) && passable(lv, n.above())) {
                    for (int k = 1; k <= 3 && to == null; k++) {
                        if (!passable(lv, n.below(k - 1))) break;
                        if (standable(lv, n.below(k))) to = n.below(k);
                    }
                }
                if (to != null && seen.add(to)) q.add(to);
            }
        }
        return false;
    }

    private static char code(BlockState s) {
        if (s.isAir()) return '.';
        if (s.getBlock() instanceof StairBlock) return switch (s.getValue(StairBlock.FACING)) { case NORTH -> '^'; case SOUTH -> 'v'; case EAST -> '>'; default -> '<'; };
        if (s.is(net.minecraft.world.level.block.Blocks.WATER)) return '~';
        if (s.is(BackroomsMod.POOL_TILE)) return 'T';
        if (BackroomsMod.isWallpaper(s)) return 'W';
        return '#';
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(15);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
