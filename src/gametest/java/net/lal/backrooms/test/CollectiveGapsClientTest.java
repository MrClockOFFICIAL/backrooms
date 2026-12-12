package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.lal.backrooms.collective.CollectiveBuilder.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Gaps in the Collective's walls: anywhere you can walk to that opens sideways onto nothing (no floor below, no ceiling above: the
 * void and the sky outside the building). Looks at several sectors of every style, the mines above all (their timber posts stand
 * right at the walls), and photographs the first gap found.
 */
public class CollectiveGapsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Collective.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            long seed = server.computeOnServer(s -> Collective.level(s).getSeed());

            // the timber post is thinner than a block, so it mustn't hide the faces of what's round it (the sky showed through beside every post)
            boolean hides = server.computeOnServer(s -> {
                net.minecraft.world.level.block.state.BlockState post = net.lal.backrooms.collective.CollectiveBlocks.TIMBER_POST.defaultBlockState();
                return post.canOcclude();
            });
            if (hides) throw new AssertionError("the timber post is still an occluding block: it hides the floor and walls round it");
            int total = 0, shot = 0;
            for (Style st : Style.values()) {
                if (st == Style.VOID) continue;
                // up to four sectors of this style, nearest the origin
                List<int[]> secs = new ArrayList<>();
                for (int d = 0; d < 40 && secs.size() < (st == Style.MINE ? 6 : 3); d++)
                    for (int sx = -d; sx <= d; sx++)
                        for (int sz = -d; sz <= d; sz++)
                            if (Math.max(Math.abs(sx), Math.abs(sz)) == d && CollectiveBuilder.style(seed, sx, sz) == st && secs.size() < (st == Style.MINE ? 6 : 3)) secs.add(new int[]{sx, sz});
                for (int[] s0 : secs) {
                    int cx = s0[0] * CollectiveBuilder.SECTOR + 3, cz = s0[1] * CollectiveBuilder.SECTOR + 3;
                    List<BlockPos> gaps = server.computeOnServer(s -> {
                        ServerLevel L = Collective.level(s);
                        for (int i = cx - 2; i <= cx + 2; i++) for (int j = cz - 2; j <= cz + 2; j++) Collective.ensure(L, i, j);   // (a ring beyond the ones looked at, so nothing looked at faces a cell that isn't built)
                        return holes(L, Collective.spotNear(L, cx * 32 + 16, cz * 32 + 16), cx, cz);
                    });
                    System.out.printf(Locale.ROOT, "[gaps] %s sector %d,%d: %d gaps %s%n", st, s0[0], s0[1], gaps.size(), gaps.stream().limit(4).map(BlockPos::toShortString).toList());
                    total += gaps.size();
                    if (!gaps.isEmpty()) {
                        BlockPos g0 = gaps.get(0);
                        String m = server.computeOnServer(sv -> {
                            ServerLevel L = Collective.level(sv);
                            StringBuilder sb = new StringBuilder();
                            for (int dy : new int[]{-10, -6, -5, -4, -3, -2, 4, 6, 9}) {
                                sb.append("  dy=").append(dy).append('\n');
                                for (int dz = -5; dz <= 5; dz++) {
                                    for (int dx = -8; dx <= 8; dx++) {
                                        var b = L.getBlockState(g0.offset(dx, dy, dz));
                                        sb.append(dx == 0 && dz == 0 ? '@' : b.isAir() ? '.' : b.is(net.lal.backrooms.collective.CollectiveBlocks.TIMBER_POST) ? 'P' : b.is(net.lal.backrooms.collective.CollectiveBlocks.ROCK) ? 'R' : 'o');
                                    }
                                    sb.append('\n');
                                }
                            }
                            return sb.toString();
                        });
                        String who = server.computeOnServer(sv -> {
                            ServerLevel L = Collective.level(sv);
                            StringBuilder sb = new StringBuilder();
                            for (Direction d : Direction.Plane.HORIZONTAL)
                                for (int dy = -1; dy <= 1; dy++) {
                                    BlockPos mm = g0.relative(d).above(dy);
                                    if (stand(L, mm)) sb.append("stand ").append(mm.toShortString()).append(" on ").append(L.getBlockState(mm.below()).getBlock().getDescriptionId()).append("; ");
                                }
                            sb.append("g0 below ").append(L.getBlockState(g0.below()).getBlock().getDescriptionId());
                            return sb.toString();
                        });
                        System.out.println("[gaps] who stands next to the gap: " + who);
                        System.out.println("[gaps] around the first gap " + g0.toShortString() + ":\n" + m);
                    }
                    if (st != Style.PILLAR_HALL && st != Style.CISTERN && st != Style.PLAZA) {      // (the halls and the plaza are open to the sky on purpose)
                        List<BlockPos> sky = server.computeOnServer(s -> {
                            ServerLevel L = Collective.level(s);
                            return skyHoles(L, Collective.spotNear(L, cx * 32 + 16, cz * 32 + 16), cx, cz);
                        });
                        System.out.printf(Locale.ROOT, "[gaps] %s sector %d,%d: %d walkable cells with open sky above %s%n", st, s0[0], s0[1], sky.size(), sky.stream().limit(4).map(BlockPos::toShortString).toList());
                        total += sky.size();
                        if (!sky.isEmpty()) {
                            BlockPos g = sky.get(0);
                            String dump = server.computeOnServer(s -> {
                                ServerLevel L = Collective.level(s);
                                StringBuilder sb = new StringBuilder();
                                for (int dz = -4; dz <= 4; dz++) {
                                    for (int dx = -5; dx <= 5; dx++) {
                                        BlockPos c = g.offset(dx, 0, dz);
                                        int top = -1;
                                        for (int y = CollectiveBuilder.MAIN + 24; y >= CollectiveBuilder.MAIN - 2; y--) if (!L.getBlockState(c.atY(y)).isAir()) { top = y - CollectiveBuilder.MAIN; break; }
                                        sb.append(String.format(Locale.ROOT, "%3d", top));
                                    }
                                    sb.append("   |  ");
                                    for (int dx = -5; dx <= 5; dx++) {
                                        BlockPos c = g.offset(dx, 0, dz);
                                        sb.append(L.getBlockState(c).isAir() ? "." : L.getBlockState(c).is(net.lal.backrooms.collective.CollectiveBlocks.TIMBER_POST) ? "P" : "#");
                                    }
                                    sb.append('\n');
                                }
                                return sb.toString();
                            });
                            String names = server.computeOnServer(s -> {
                                ServerLevel L = Collective.level(s);
                                StringBuilder sb = new StringBuilder();
                                for (int dz : new int[]{-3, -2, -1, 0})
                                    for (int dx = -5; dx <= 0; dx++) {
                                        sb.append("   col dx=" + dx + " dz=" + dz + ":");
                                        for (int y = CollectiveBuilder.MAIN - 1; y <= CollectiveBuilder.MAIN + 6; y++) {
                                            String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(L.getBlockState(g.offset(dx, 0, dz).atY(y)).getBlock()).getPath();
                                            sb.append(' ').append(n.replace("col_", ""));
                                        }
                                        sb.append('\n');
                                    }
                                return sb.toString();
                            });
                            String maps = server.computeOnServer(s -> {
                                ServerLevel L = Collective.level(s);
                                StringBuilder sb = new StringBuilder();
                                for (int dy : new int[]{-1, 0, 1, 3, 4, 5, 6}) {
                                    sb.append("  y=F+").append(dy + 1).append("     ");
                                }
                                sb.append('\n');
                                for (int dz = -6; dz <= 4; dz++) {
                                    for (int dy : new int[]{-1, 0, 1, 3, 4, 5, 6}) {
                                        for (int dx = -6; dx <= 3; dx++) {
                                            net.minecraft.world.level.block.state.BlockState b = L.getBlockState(g.offset(dx, dy, dz));
                                            sb.append(b.isAir() ? '.' : b.is(net.lal.backrooms.collective.CollectiveBlocks.TIMBER_POST) ? 'P' : b.is(net.lal.backrooms.collective.CollectiveBlocks.ROCK) ? 'R' : 'o');
                                        }
                                        sb.append("  ");
                                    }
                                    sb.append("  z=").append(g.getZ() + dz).append('\n');
                                }
                                return sb.toString();
                            });
                            System.out.println("[gaps] maps (x from " + (g.getX() - 6) + "; one map per height, y=" + (g.getY() - 1) + ", " + g.getY() + ", +1, +3, +4, +5, +6):\n" + maps);
                            int gcx = Math.floorDiv(g.getX(), 32), gcz = Math.floorDiv(g.getZ(), 32);
                            String edge = server.computeOnServer(s -> CollectiveBuilder.debugEdge(Collective.level(s), gcx, gcz, 2) + CollectiveBuilder.debugEdge(Collective.level(s), gcx, gcz - 1, 3)
                                    + CollectiveBuilder.debugEdge(Collective.level(s), gcx, gcz, 3) + CollectiveBuilder.debugEdge(Collective.level(s), gcx, gcz + 1, 2));
                            System.out.println("[gaps] plans (x offset 0..31 in the cell; hole at x offset " + Math.floorMod(g.getX(), 32) + "):\n" + edge);
                            System.out.println("[gaps] names:\n" + names);
                            System.out.println("[gaps] around " + g.toShortString() + " (left: highest block above the floor; right: what's at the player's height; rows are z, columns x):\n" + dump);
                        }
                        if (!sky.isEmpty() && shot < 6) {
                            BlockPos g = sky.get(0);
                            look(ctx, server, g.getX() + 0.5, g.getY(), g.getZ() + 0.5, new Vec3(g.getX() + 0.5, g.getY() + 12, g.getZ() + 0.5));
                            ctx.waitTicks(25);
                            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                            ctx.takeScreenshot(TestScreenshotOptions.of(String.format("sky_%d_mine", shot++)).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/gaps")));
                        }
                        // the timber posts: a few, photographed from three blocks off
                        List<BlockPos> posts = server.computeOnServer(s -> {
                            ServerLevel L = Collective.level(s);
                            List<BlockPos> out = new ArrayList<>();
                            for (BlockPos q : BlockPos.betweenClosed((cx - 1) * 32, CollectiveBuilder.MAIN + 1, (cz - 1) * 32, (cx + 2) * 32 - 1, CollectiveBuilder.MAIN + 1, (cz + 2) * 32 - 1))
                                if (L.getBlockState(q).is(net.lal.backrooms.collective.CollectiveBlocks.TIMBER_POST) && out.size() < 400) out.add(q.immutable());
                            return out;
                        });
                        System.out.printf(Locale.ROOT, "[gaps] MINE sector %d,%d: %d timber posts%n", s0[0], s0[1], posts.size());
                        for (int k = 0; k < posts.size() && k < 30 && shot < 6; k += 11) {
                            BlockPos g = posts.get(k);
                            BlockPos from = server.computeOnServer(s -> standBack(Collective.level(s), g));
                            if (from.equals(g)) continue;
                            look(ctx, server, from.getX() + 0.5, from.getY(), from.getZ() + 0.5, new Vec3(g.getX() + 0.5, g.getY() + 1.2, g.getZ() + 0.5));
                            ctx.waitTicks(25);
                            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                            ctx.takeScreenshot(TestScreenshotOptions.of(String.format("post_%d_mine", shot++)).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/gaps")));
                        }
                    }
                    if (!gaps.isEmpty() && shot < 6) {
                        // stand 4 blocks back from the first gap, looking at it
                        BlockPos g = gaps.get(0);
                        BlockPos from = server.computeOnServer(s -> standBack(Collective.level(s), g));
                        look(ctx, server, from.getX() + 0.5, from.getY(), from.getZ() + 0.5, new Vec3(g.getX() + 0.5, g.getY() + 1.2, g.getZ() + 0.5));
                        ctx.waitTicks(25);
                        try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("gap_%d_%s", shot, st.name().toLowerCase(Locale.ROOT))).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/gaps")));
                        shot++;
                    }
                }
            }
            System.out.println("[gaps] total " + total);
            if (total > 0) throw new AssertionError(total + " gaps into the void in the Collective's walls");
            System.out.println("[gaps] all good");
        }
    }

    /** A spot a few blocks back from a gap, on the floor, with a clear line to it. */
    static BlockPos standBack(ServerLevel L, BlockPos g) {
        for (int r = 4; r >= 1; r--)
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos p = g.relative(d, r);
                boolean clear = true;
                for (int k = 1; k <= r && clear; k++) clear = L.getBlockState(g.relative(d, k)).isAir() && L.getBlockState(g.relative(d, k).above()).isAir();
                if (clear && !L.getBlockState(p.below()).isAir()) return p;
            }
        return g;
    }

    /** Open air right beside somewhere you can stand that falls away to nothing for 8 blocks and has nothing above (a gap into the void). */
    static List<BlockPos> holes(ServerLevel L, BlockPos from, int cx, int cz) {
        return scan(L, from, cx, cz, false);
    }

    /** Places you can walk to with nothing at all overhead (a missing ceiling: the sky shows). */
    static List<BlockPos> skyHoles(ServerLevel L, BlockPos from, int cx, int cz) {
        return scan(L, from, cx, cz, true);
    }

    static List<BlockPos> scan(ServerLevel L, BlockPos from, int cx, int cz, boolean overhead) {
        int x0 = (cx - 1) * 32, z0 = (cz - 1) * 32, x1 = (cx + 2) * 32, z1 = (cz + 2) * 32;
        Set<Long> seen = new HashSet<>(), gaps = new HashSet<>();
        List<BlockPos> out = new ArrayList<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(from);
        seen.add(from.asLong());
        while (!q.isEmpty() && seen.size() < 20000) {
            BlockPos p = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (overhead) {
                    boolean open = true;
                    for (int k = 2; k <= 14 && open; k++) if (!L.getBlockState(p.above(k)).isAir()) open = false;
                    if (open && gaps.add(p.asLong())) out.add(p);
                }
                boolean inside = !overhead && n.getX() >= x0 + 1 && n.getZ() >= z0 + 1 && n.getX() < x1 - 1 && n.getZ() < z1 - 1;
                if (inside && L.getBlockState(n).isAir() && L.getBlockState(n.above()).isAir()) {
                    boolean drop = true;
                    for (int k = 1; k <= 8 && drop; k++) if (!L.getBlockState(n.below(k)).isAir()) drop = false;
                    boolean sky = true;
                    for (int k = 2; k <= 10 && sky; k++) if (!L.getBlockState(n.above(k)).isAir()) sky = false;
                    if (drop && sky && gaps.add(n.asLong())) out.add(n);
                }
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos m = p.relative(d).above(dy);
                    if (m.getX() < x0 || m.getZ() < z0 || m.getX() >= x1 || m.getZ() >= z1 || seen.contains(m.asLong())) continue;
                    if (!stand(L, m)) continue;
                    seen.add(m.asLong());
                    q.add(m);
                }
            }
        }
        return out;
    }

    static boolean stand(ServerLevel L, BlockPos p) {
        // (an exit door is a way out, not a gap: walking into it takes you to Level 0, so the walk stops there)
        if (L.getBlockState(p).is(net.lal.backrooms.collective.CollectiveBlocks.EXIT_DOOR) || L.getBlockState(p).is(net.lal.backrooms.collective.CollectiveBlocks.EXIT_DOOR_TOP)
                || L.getBlockState(p.above()).is(net.lal.backrooms.collective.CollectiveBlocks.EXIT_DOOR_TOP)) return false;
        return L.getBlockState(p).getCollisionShape(L, p).isEmpty() && L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty()
                && !L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty();
    }

    static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }
}
