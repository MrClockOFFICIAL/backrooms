package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.CollectiveBlocks;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.lal.backrooms.collective.CollectiveBuilder.Landmark;
import net.lal.backrooms.collective.CollectiveBuilder.Style;
import net.lal.backrooms.collective.CollectiveConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The Collective: the mix of sector styles (by weight, never the same as the neighbour west or north), every style built and
 * photographed, walking room across cells, the landmarks, the surveyors' camp, the way in from the Potholes, a misfire's
 * arrival, the endless stair, a survey note, sanity, and the way out to Level 0.
 */
public class CollectiveClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 900;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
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
            server.runCommand("effect give @p saturation 99999 5 true");
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            long seed = server.computeOnServer(s -> Collective.level(s).getSeed());

            // ---- 1. the styles over many sectors, and the neighbour rule
            Map<Style, Integer> count = new EnumMap<>(Style.class);
            Map<Style, int[]> where = new EnumMap<>(Style.class);
            Map<Landmark, int[]> marks = new EnumMap<>(Landmark.class);
            int same = 0, unsafe = 0, n = 0;
            for (int sx = -30; sx <= 30; sx++)
                for (int sz = -30; sz <= 30; sz++) {
                    Style st = CollectiveBuilder.style(seed, sx, sz);
                    count.merge(st, 1, Integer::sum);
                    n++;
                    if (CollectiveBuilder.unsafe(seed, sx, sz)) unsafe++;
                    if (st != Style.PILLAR_HALL && (st == CollectiveBuilder.style(seed, sx - 1, sz) || st == CollectiveBuilder.style(seed, sx, sz - 1))) same++;
                    int d = Math.abs(sx) + Math.abs(sz);
                    if (!where.containsKey(st) || d < Math.abs(where.get(st)[0]) + Math.abs(where.get(st)[1])) where.put(st, new int[]{sx, sz});
                    Landmark lm = CollectiveBuilder.landmark(seed, sx, sz);
                    if (lm != Landmark.NONE && (!marks.containsKey(lm) || d < Math.abs(marks.get(lm)[0]) + Math.abs(marks.get(lm)[1]))) marks.put(lm, new int[]{sx, sz});
                }
            StringBuilder sb = new StringBuilder();
            for (var e : count.entrySet()) sb.append(String.format(Locale.ROOT, "%s %.1f%%  ", e.getKey().name().toLowerCase(Locale.ROOT), 100.0 * e.getValue() / n));
            System.out.printf(Locale.ROOT, "[collective] %d sectors: %s%n[collective] same style as west/north neighbour (not halls): %d; unsafe %.0f%%; landmarks found: %s%n", n, sb, same, 100.0 * unsafe / n, marks.keySet());
            check(same == 0, "sectors repeat their neighbour's style");
            check(count.size() == Style.values().length, "not every style turns up");
            check(marks.size() == 3, "not every landmark turns up: " + marks.keySet());

            // ---- 2. every style, built and photographed, and walking room across cells
            for (Style st : Style.values()) {
                int[] s0 = where.get(st);
                int cx = s0[0] * CollectiveBuilder.SECTOR + 3, cz = s0[1] * CollectiveBuilder.SECTOR + 3;
                int reach = server.computeOnServer(s -> {
                    ServerLevel L = Collective.level(s);
                    for (int i = cx - 1; i <= cx + 1; i++) for (int j = cz - 1; j <= cz + 1; j++) Collective.ensure(L, i, j);
                    return walkable(L, Collective.spotNear(L, cx * 32 + 16, cz * 32 + 16), cx, cz);
                });
                System.out.printf(Locale.ROOT, "[collective] %s at sector %d,%d: %d standable blocks reachable across the 3x3 cells%n", st, s0[0], s0[1], reach);
                if (st != Style.VOID) check(reach > 300, st + ": hardly anywhere to walk from the arrival spot (" + reach + ")");
                view(ctx, sp, server, cx, cz, st, "style_" + st.name().toLowerCase(Locale.ROOT));
                // holes: open air beside where you can stand that drops away to nothing (a gap in a wall, into the void outside)
                if (st != Style.VOID) {
                    int holes = server.computeOnServer(s -> holes(Collective.level(s), Collective.spotNear(Collective.level(s), cx * 32 + 16, cz * 32 + 16), cx, cz));
                    System.out.printf(Locale.ROOT, "[collective] %s: %d openings into nothing%n", st, holes);
                    check(holes < 12, st + ": holes in the walls (" + holes + ")");
                }
            }
            // ---- the void's edge: its walls run from the bottom of the world to the top
            {
                int[] s0 = where.get(Style.VOID);
                int cx = s0[0] * CollectiveBuilder.SECTOR, cz = s0[1] * CollectiveBuilder.SECTOR + 3;
                boolean edgeIsVoid = server.computeOnServer(s -> CollectiveBuilder.style(Collective.level(s).getSeed(), s0[0] - 1, s0[1]) == Style.VOID);
                int[] span = server.computeOnServer(s -> {
                    ServerLevel L = Collective.level(s);
                    for (int i = cx - 1; i <= cx + 1; i++) for (int j = cz - 1; j <= cz + 1; j++) Collective.ensure(L, i, j);
                    int x = cx * 32, z = cz * 32 + 3, lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
                    for (int y = L.getMinY(); y < L.getMaxY(); y++) if (!L.getBlockState(new BlockPos(x, y, z)).isAir()) { lo = Math.min(lo, y); hi = Math.max(hi, y); }
                    return new int[]{lo, hi, L.getMinY(), L.getMaxY()};
                });
                System.out.printf(Locale.ROOT, "[collective] void edge wall: y %d..%d (world %d..%d)%n", span[0], span[1], span[2], span[3]);
                if (!edgeIsVoid) check(span[0] <= span[2] + 1 && span[1] >= span[3] - 2, "the void's wall doesn't run the world's full height");
                BlockPos at = server.computeOnServer(s -> Collective.spotNear(Collective.level(s), cx * 32 + 12, cz * 32 + 16));
                look(ctx, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new Vec3(cx * 32 - 2, at.getY() + 12, at.getZ() + 6));
                snap(ctx, sp, "void_edge_wall");
            }

            // ---- 3. the landmarks
            for (var e : marks.entrySet()) {
                int[] s0 = e.getValue();
                Landmark lm = e.getKey();
                int cx = s0[0] * 8 + (lm == Landmark.CYLINDER_PLAZA ? 4 : 3), cz = s0[1] * 8 + (lm == Landmark.HALL_OF_DOORS ? 3 : 4);
                server.runOnServer(s -> { ServerLevel L = Collective.level(s); for (int i = cx - 2; i <= cx + 1; i++) for (int j = cz - 2; j <= cz + 1; j++) Collective.ensure(L, i, j); });
                if (lm == Landmark.CYLINDER_PLAZA) {
                    int sxp = s0[0] * 256, szp = s0[1] * 256;
                    server.runOnServer(s -> { ServerLevel L = Collective.level(s); for (int i = 0; i < 8; i++) for (int j = 0; j < 8; j++) Collective.ensure(L, s0[0] * 8 + i, s0[1] * 8 + j); });
                    look(ctx, server, sxp + 128.5, CollectiveBuilder.UPPER + 1, szp + 100.5, new Vec3(sxp + 128, CollectiveBuilder.UPPER + 10, szp + 200));
                    snap(ctx, sp, "landmark_cylinder_plaza");
                    look(ctx, server, sxp + 100.5, CollectiveBuilder.UPPER + 1, szp + 110.5, new Vec3(sxp + 60, CollectiveBuilder.UPPER + 24, szp + 70));
                    snap(ctx, sp, "landmark_cylinder_plaza_towers");
                } else if (lm == Landmark.HALL_OF_DOORS) {
                    look(ctx, server, cx * 32 + 1.5, CollectiveBuilder.MAIN + 1, cz * 32 + 16.5, new Vec3(cx * 32 + 40, CollectiveBuilder.MAIN + 2.2, cz * 32 + 16.5));
                    snap(ctx, sp, "landmark_hall_of_doors");
                } else {
                    BlockPos at = server.computeOnServer(s -> Collective.spotNear(Collective.level(s), cx * 32 + 16, cz * 32 + 16));
                    look(ctx, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new Vec3(at.getX() + 60, at.getY() + 4, at.getZ() + 20));
                    snap(ctx, sp, "landmark_endless_hall");
                }
            }

            // ---- 4. the surveyors' camp, an exit, the endless stair (made certain in a few cells)
            CollectiveConfig cfg = new CollectiveConfig();
            cfg.campChance = 1;
            cfg.exitChance = 0;
            cfg.loopChance = 0;
            CollectiveConfig.set(cfg);
            int[] bulbs = where.get(Style.BULBS);
            int ccx = bulbs[0] * 8 + 1, ccz = bulbs[1] * 8 + 5;
            server.runOnServer(s -> Collective.ensure(Collective.level(s), ccx, ccz));
            look(ctx, server, ccx * 32 + 22.5, CollectiveBuilder.MAIN + 1, ccz * 32 + 19.5, new Vec3(ccx * 32 + 22, CollectiveBuilder.MAIN + 2, ccz * 32 + 27));
            snap(ctx, sp, "surveyors_camp");
            int notes = server.computeOnServer(s -> {
                var c = (net.minecraft.world.Container) Collective.level(s).getBlockEntity(new BlockPos(ccx * 32 + 25, CollectiveBuilder.MAIN + 1, ccz * 32 + 25));
                int k = 0;
                for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(net.lal.backrooms.rdd.Rdd.DOCUMENT_ITEM)) k++;
                return k;
            });
            check(notes >= 3, "the camp's stash has no survey notes (" + notes + ")");
            cfg.campChance = 0;
            cfg.exitChance = 1;
            int ecx = ccx + 3, ecz = ccz;
            server.runOnServer(s -> Collective.ensure(Collective.level(s), ecx, ecz));
            BlockPos door = server.computeOnServer(s -> find(Collective.level(s), ecx, ecz, CollectiveBlocks.EXIT_DOOR));
            check(door != null, "no exit door in a cell that must have one");
            look(ctx, server, door.getX() + 0.5, door.getY(), door.getZ() - 1.5, Vec3.atCenterOf(door));
            snap(ctx, sp, "exit_stairwell_door");
            cfg.exitChance = 0;
            cfg.loopChance = 1;
            int lcx = ccx + 6, lcz = ccz;
            server.runOnServer(s -> Collective.ensure(Collective.level(s), lcx, lcz));
            BlockPos loop = server.computeOnServer(s -> find(Collective.level(s), lcx, lcz, CollectiveBlocks.LOOP));
            check(loop != null, "no endless stair in a cell that must have one");
            server.runOnServer(s -> player(s).teleportTo(Collective.level(s), loop.getX() + 0.5, loop.getY(), loop.getZ() + 0.5, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(10);
            double yAfter = server.computeOnServer(s -> player(s).getY());
            System.out.printf(Locale.ROOT, "[collective] endless stair: top landing at y %d, now at y %.1f%n", loop.getY(), yAfter);
            check(yAfter < loop.getY() - 6, "the endless stair didn't put you back down");
            CollectiveConfig.set(new CollectiveConfig());

            // ---- 5. a survey note taken from a wall
            server.runOnServer(s -> {
                ServerLevel L = Collective.level(s);
                BlockPos at = new BlockPos(ccx * 32 + 16, CollectiveBuilder.MAIN + 2, ccz * 32 + 16);
                L.setBlock(at, CollectiveBlocks.SURVEY_NOTE.defaultBlockState().setValue(CollectiveBlocks.NOTE, 3), 3);
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                L.getBlockState(at).useWithoutItem(L, p, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
                check(p.getInventory().countItem(net.lal.backrooms.rdd.Rdd.DOCUMENT_ITEM) == 1 && L.getBlockState(at).isAir(), "taking a survey note didn't give it to you");
            });
            ctx.runOnClient(mc -> net.lal.backrooms.rdd.Rdd.client.openDocument(Collective.NOTE_BASE + 1, false));
            ctx.waitTicks(5);
            snap(ctx, sp, "survey_note");
            ctx.setScreen(() -> null);

            // ---- 6. sanity knows where you are; the way in from the Potholes; a misfire's arrival; the way out
            check(server.computeOnServer(s -> net.lal.backrooms.sanity.Sanity.place(player(s).level(), player(s))) == net.lal.backrooms.sanity.Sanity.Place.COLLECTIVE, "sanity doesn't know you're in The Collective");
            server.runOnServer(s -> player(s).teleportTo(s.overworld(), 0.5, 100, 0.5, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(10);
            server.runOnServer(s -> Collective.enterFromShaft(player(s), new BlockPos(5000, 100, -3000)));
            ctx.waitTicks(10);
            String dim = server.computeOnServer(s -> player(s).level().dimension().identifier().toString());
            BlockPos in = server.computeOnServer(s -> player(s).blockPosition());
            System.out.println("[collective] down the shaft to " + dim + " " + in);
            check(dim.equals("backrooms:collective") && Math.abs(in.getX() - 5000) < 64 && Math.abs(in.getZ() + 3000) < 64, "the shaft didn't lead into The Collective near its place");
            BlockPos mis = server.computeOnServer(s -> Collective.misfireArrival(Collective.level(s), net.minecraft.util.RandomSource.create(3)));
            check(server.computeOnServer(s -> Collective.level(s).getBlockState(mis).isAir() && Collective.level(s).getBlockState(mis.below()).isFaceSturdy(Collective.level(s), mis.below(), Direction.UP)),
                    "a misfire's arrival spot isn't safe: " + mis);
            check(server.computeOnServer(s -> net.lal.backrooms.rdd.RddConfig.get().destinations.get(0).getOrDefault("collective", 0.0)) == 5.0, "the rudimentary misfire rate isn't 5%");
            server.runOnServer(s -> {
                ServerLevel L = Collective.level(s);
                player(s).teleportTo(L, door.getX() + 0.5, door.getY(), door.getZ() - 0.5, java.util.Set.of(), 0, 0, false);
                L.getBlockState(door).useWithoutItem(L, player(s), new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(door), Direction.NORTH, door, false));
            });
            ctx.waitTicks(20);
            String out = server.computeOnServer(s -> player(s).level().dimension().identifier().toString());
            System.out.println("[collective] through the stairwell door to " + out);
            check(out.equals("backrooms:level0"), "the stairwell door didn't lead to Level 0");
        }
        Collective.pauseBuilding = false;
        net.lal.backrooms.Level0Dimension.paused = false;
    }

    /** Photos of a style: looking along the main level from a spot near the middle (or out over the bridges, in the void). */
    private void view(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, int cx, int cz, Style st, String name) {
        BlockPos at = server.computeOnServer(s -> Collective.spotNear(Collective.level(s), cx * 32 + 16, cz * 32 + 16));
        Vec3 target = switch (st) {
            case PILLAR_HALL, CISTERN -> new Vec3(at.getX() + 40, at.getY() + 5, at.getZ() + 14);
            case VOID -> new Vec3(at.getX() + 30, at.getY() - 6, at.getZ() + 24);
            default -> new Vec3(at.getX() + 20, at.getY() + 1.5, at.getZ() + 0.5);
        };
        // face down whichever way has the longest clear view
        int best = 0;
        Direction bd = Direction.EAST;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int k = server.computeOnServer(s -> {
                ServerLevel L = Collective.level(s);
                int q = 0;
                while (q < 60 && L.getBlockState(at.relative(d, q + 1).above()).isAir()) q++;
                return q;
            });
            if (k > best) { best = k; bd = d; }
        }
        if (st != Style.PILLAR_HALL && st != Style.CISTERN && st != Style.VOID)
            target = Vec3.atCenterOf(at.relative(bd, 20)).add(0, 0.6, 0);
        look(ctx, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, target);
        snap(ctx, sp, name);
    }

    /** Open air right beside somewhere you can stand that falls away to nothing for 8 blocks (a gap into the void outside). */
    private static int holes(ServerLevel L, BlockPos from, int cx, int cz) {
        int x0 = (cx - 1) * 32, z0 = (cz - 1) * 32, x1 = (cx + 2) * 32, z1 = (cz + 2) * 32;
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(from);
        seen.add(from.asLong());
        Set<Long> gaps = new HashSet<>();
        while (!q.isEmpty() && seen.size() < 20000) {
            BlockPos p = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                boolean inside = n.getX() >= x0 + 1 && n.getZ() >= z0 + 1 && n.getX() < x1 - 1 && n.getZ() < z1 - 1;    // (doorways out of the built cells don't count)
                if (inside && L.getBlockState(n).isAir() && L.getBlockState(n.above()).isAir()) {
                    boolean drop = true;
                    for (int k = 1; k <= 8 && drop; k++) if (!L.getBlockState(n.below(k)).isAir()) drop = false;
                    boolean sky = true;
                    for (int k = 2; k <= 10 && sky; k++) if (!L.getBlockState(n.above(k)).isAir()) sky = false;
                    if (drop && sky) { gaps.add(n.asLong()); if (gaps.size() <= 3) System.out.println("[collective] gap at " + n.toShortString()); }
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
        return gaps.size();
    }

    /** Standable blocks on the main level reachable on foot from a spot, within the 3 x 3 cells round (cx, cz). */
    private static int walkable(ServerLevel L, BlockPos from, int cx, int cz) {
        int x0 = (cx - 1) * 32, z0 = (cz - 1) * 32, x1 = (cx + 2) * 32, z1 = (cz + 2) * 32;
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(from);
        seen.add(from.asLong());
        while (!q.isEmpty() && seen.size() < 20000) {
            BlockPos p = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL)
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos n = p.relative(d).above(dy);
                    if (n.getX() < x0 || n.getZ() < z0 || n.getX() >= x1 || n.getZ() >= z1 || seen.contains(n.asLong())) continue;
                    if (!stand(L, n)) continue;
                    seen.add(n.asLong());
                    q.add(n);
                }
        }
        return seen.size();
    }

    private static boolean stand(ServerLevel L, BlockPos p) {
        return L.getBlockState(p).getCollisionShape(L, p).isEmpty() && L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty()
                && !L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty();
    }

    private static BlockPos find(ServerLevel L, int cx, int cz, net.minecraft.world.level.block.Block b) {
        for (BlockPos p : BlockPos.betweenClosed(cx * 32, CollectiveBuilder.MAIN - 2, cz * 32, cx * 32 + 31, CollectiveBuilder.MAIN + 40, cz * 32 + 31))
            if (L.getBlockState(p).is(b)) return p.immutable();
        return null;
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
