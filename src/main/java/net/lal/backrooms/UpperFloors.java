package net.lal.backrooms;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.layers.Shaft;
import net.lal.backrooms.level0.L0Config;
import net.lal.backrooms.level0.L0Planner;
import net.lal.backrooms.level0.L0Tower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The floors above Level 0's main one [ANSWER 22 Dec: they go on for ever too, and staircases down can turn up on them]. Floor {@code k} is {@code k} times
 * {@link BackroomsGenerator#FLOOR_GAP} blocks above the main floor. Each is built a section at a time as somebody walks towards its edge, as the main
 * floor is, and its doorways line up with the next section's. The section's main floor is always there first. What a lower floor's crawlspace
 * already has at this height is left standing, with a wall round it.
 */
public final class UpperFloors {
    private static final int SIZE = BackroomsGenerator.SIZE, TILE = BackroomsGenerator.TILE, GAP = BackroomsGenerator.FLOOR_GAP;
    /** The highest floor there is over the main one (six floors in all) [ANSWER 19 Dec]. */
    public static final int TOP = 5;
    /** Test hook: every new stretch of an upper floor has a staircase down (true) or none at all (false); null: by chance. */
    public static volatile Boolean forceDown;
    /** How long the last one took to build, in milliseconds. */
    public static volatile long lastMs;

    private UpperFloors() {}

    /** Which built floor of a section a height is on: 0 the main one (or none of the others), 1 the one above it, and so on. */
    public static int indexAt(BackroomsTiles tiles, int tx, int tz, int f, double y) {
        int k = Math.floorDiv((int) Math.floor(y) - f + 2, GAP);
        return k >= 1 && k <= TOP && tiles.hasFloor(tx, tz, f + k * GAP) ? k : 0;
    }

    /** Whether a new stretch of floor k has a staircase down to the floor under it. The same answer every time, so the floor under it can be built first. */
    public static boolean wantsDown(long seed, int tx, int tz, int k) {
        if (forceDown != null) return forceDown;
        return new Random(L0Tower.hash(seed, tx, tz, 7000 + k)).nextDouble() < L0Config.get().upperStairsDown;
    }

    public static boolean wantsUp(long seed, int tx, int tz, int k) {
        return !BackroomsGenerator.noStairs && k < TOP && new Random(L0Tower.hash(seed, tx, tz, 7100 + k)).nextDouble() < L0Config.get().upperStairsUp;
    }

    /**
     * The next thing to build so that floor k goes on into section (tx, tz), whose main floor is to be at f: the main floor, then (if there will be stairs
     * down to it) the floor under k, then floor k. One of them a call. False if there is nothing to do, or it can't be done there.
     */
    public static boolean step(ServerLevel level, int tx, int tz, int f, int k, RandomSource r) {
        if (net.lal.backrooms.offices.OfficeLinks.capped(level, tx, tz)) return false;      // the way up to the Office Floors goes through there
        BackroomsTiles tiles = BackroomsTiles.get(level);
        Integer nb = tiles.floorY(tx, tz);
        if (nb != null && (!tiles.isV3(tx, tz) || nb != f)) return false;          // an older section, or one at another height: the floor ends there
        if (tiles.hasFloor(tx, tz, f + k * GAP) && nb != null) return false;
        if (nb == null || !tiles.hasFloor(tx, tz, f)) return BackroomsGenerator.generateFloor(level, tx, tz, 0, f, null, r) != null;
        while (k > 1 && !tiles.hasFloor(tx, tz, f + (k - 1) * GAP) && wantsDown(level.getSeed(), tx, tz, k)) k--;
        return build(level, tx, tz, k, r, null) != null;
    }

    /** Whether {@link #step} would have something to build. */
    static boolean missing(BackroomsTiles tiles, int tx, int tz, int f, int k) {
        Integer nb = tiles.floorY(tx, tz);
        return nb == null || tiles.isV3(tx, tz) && nb == f && !tiles.hasFloor(tx, tz, f + k * GAP);
    }

    /**
     * Builds floor k of a section whose main floor is there. With {@code from} (the floor under it, only just built) there is always a staircase
     * between them, and null comes back if there's no room for one; without, by chance.
     */
    static Layout build(ServerLevel level, int tx, int tz, int k, RandomSource r, Layout from) {
        if (net.lal.backrooms.offices.OfficeLinks.capped(level, tx, tz)) return null;
        BackroomsTiles tiles = BackroomsTiles.get(level);
        Integer f = tiles.floorY(tx, tz);
        if (f == null || !tiles.isV3(tx, tz) || k < 1 || k > TOP) return null;
        int y = f + k * GAP;
        if (tiles.hasFloor(tx, tz, y) || y + BackroomsGenerator.TALL + 3 >= Strata.roof(level)) return null;
        long t0 = System.nanoTime(), seed = level.getSeed();
        boolean v4 = !net.lal.backrooms.level0.L0Build.before;
        net.lal.backrooms.level0.L0Style.Section sec = v4 ? net.lal.backrooms.level0.L0Style.section(seed, tiles.style(), tx, tz, k) : null;
        boolean cleanBelow = v4 && tiles.planned(tx, tz, y - GAP) != null, cleanAbove = v4 && tiles.planned(tx, tz, y + GAP) != null;
        boolean below = from != null || tiles.hasFloor(tx, tz, y - GAP), above = tiles.hasFloor(tx, tz, y + GAP);
        BlockPos origin = new BlockPos(tx * TILE, y, tz * TILE);

        boolean[][] keep = new boolean[SIZE][SIZE], solid = new boolean[SIZE][SIZE];
        boolean crawl = below && crawlspace(level, origin, keep, solid);
        boolean[][] taken = new boolean[SIZE][SIZE];
        int[] down = below && (from != null || wantsDown(seed, tx, tz, k)) ? spot(level, origin.below(GAP), true, solid, taken, k == 1 ? shaft(level, tx, tz) : null, from, r, sec, cleanBelow) : null;
        if (from != null && down == null) return null;
        if (down != null) stretch(down, -2, BackroomsGenerator.UP_TO, (x, z, a, q) -> taken[x][z] = true);
        // about one upper floor in ten has an atrium; here the floor under it was there first, so the place is picked down there, on empty floor
        int[] atrium = (from == null || v4) && below && net.lal.backrooms.level0.L0Dice.atrium(seed, tx, tz, k) ? patch(level, origin.below(GAP), solid, taken, r, sec) : null;
        if (atrium != null) for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) taken[atrium[0] + x][atrium[1] + z] = true;
        int[] up = above && wantsUp(seed, tx, tz, k) ? spot(level, origin.above(GAP), false, solid, taken, null, null, r, sec, cleanAbove) : null;

        Layout O = new Layout();
        O.v2 = O.v3 = true;
        O.tileX = tx;
        O.tileZ = tz;
        O.theme = from != null ? from.theme : BackroomsGenerator.themeAt(seed, tx * TILE + SIZE / 2, tz * TILE + SIZE / 2);
        O.noPits = true;                                                      // (what's under it is another floor's ceiling: no holes)
        O.noCrawl = above;                                                    // its tunnel would run through the floor above
        O.origin = origin;
        O.floorIndex = k;
        if (v4) {
            List<int[]> claims = new ArrayList<>();
            if (down != null) claims.add(net.lal.backrooms.level0.L0Build.rect(down, -2, BackroomsGenerator.UP_TO));
            if (up != null) claims.add(net.lal.backrooms.level0.L0Build.rect(up, -2, BackroomsGenerator.UP_TO));
            if (atrium != null) claims.add(new int[]{atrium[0], atrium[1], atrium[0] + 11, atrium[1] + 11});
            if (k < TOP && (from != null || wantsUp(seed, tx, tz, k) || wantsDown(seed, tx, tz, k + 1))) O.well = net.lal.backrooms.level0.L0Build.claimWell(seed, tiles.style(), tx, tz, k, claims, -1, -1);
            if (k < TOP && (from != null || wantsUp(seed, tx, tz, k)))
                O.stairUp = O.well != null ? O.well : net.lal.backrooms.level0.L0Build.reserve(sec, -2, BackroomsGenerator.UP_TO, claims, -1, -1, new java.util.Random(origin.asLong() ^ seed * 31));
            net.lal.backrooms.level0.L0Build.plan(level, O, k, -1, -1, claims);
        } else L0Planner.plan(O, seed, tx, tz, k, -1, -1);
        for (boolean[] row : O.pit) java.util.Arrays.fill(row, false);
        if (above) lower(level, O);
        if (crawl)
            for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) if (solid[x][z]) clear(O, x, z, 0);
        if (down != null) stretch(down, BackroomsGenerator.UP_FROM, BackroomsGenerator.UP_TO, (x, z, a, q) ->
                clear(O, x, z, a == BackroomsGenerator.UP_FROM || a <= BackroomsGenerator.STAIR_LEN && (q == -1 || q == 2) ? 0 : BackroomsGenerator.NORMAL));
        if (up != null) stretch(up, -2, BackroomsGenerator.STAIR_LEN, (x, z, a, q) -> clear(O, x, z, a >= 1 ? 0 : BackroomsGenerator.NORMAL));
        if (atrium != null) for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) clear(O, atrium[0] + x, atrium[1] + z, BackroomsGenerator.NORMAL);
        if (crawl || !v4 && (down != null || up != null || atrium != null)) {
            stretchFixed(solid, down);
            stretchFixed(solid, up);
            join(O, solid);
        }
        if (!v4) for (Direction d : Direction.Plane.HORIZONTAL)
            if (tiles.hasFloor(tx + d.getStepX(), tz + d.getStepZ(), y)) {
                O.boundaryOpenings += BackroomsGenerator.stitch(level, O, d, r);
                O.connected.add(d);
            }

        List<BlockState> saved = new ArrayList<>();
        if (crawl) crawlBlocks(level, origin, keep, (p, dy) -> saved.add(level.getBlockState(p)));
        BackroomsGenerator.place(level, O);
        if (crawl) {
            int[] i = {0};
            crawlBlocks(level, origin, keep, (p, dy) -> {
                BlockState s = saved.get(i[0]++);
                if (dy > 0 || !s.isAir()) level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            });
        }
        tiles.addLayer(tx, tz, y);
        if (v4) tiles.markPlanned(tx, tz, y, O.style);
        if (down != null) stairs(level, from != null ? from : plain(O, origin.below(GAP)), down, O);
        if (up != null) stairs(level, O, up, O);
        if (atrium != null) BackroomsGenerator.buildAtrium(level, from != null ? from : plain(O, origin.below(GAP)), O, atrium);   // (the floor under it knows about it too, when its plan is at hand)
        net.lal.backrooms.level0.L0Check.watch(level, O);
        lastMs = (System.nanoTime() - t0) / 1_000_000;
        BackroomsMod.LOGGER.debug("[l0-timing] upper floor {} of {},{}: {} ms", k, tx, tz, lastMs);
        if (BackroomsGenerator.recordFloors) BackroomsGenerator.builtFloors.put(tx + "," + tz + "@" + y, O);
        // (built up from the floor under it, whether there's another over it is that floor's business: BackroomsGenerator.addFloor)
        if (from == null && !above && wantsUp(seed, tx, tz, k)) build(level, tx, tz, k + 1, r, O);
        return O;
    }

    private static void stairs(ServerLevel level, Layout lower, int[] s, Layout made) {
        BackroomsGenerator.buildStairs(level, lower, s[0], s[1], Direction.values()[s[2]]);
        lower.staircase = new int[]{s[0], s[1], s[2], lower.origin.getY(), lower.origin.getY() + GAP};
        made.stairs.add(lower.staircase);
        Landmarks.add(level, "l0:upper_stair", lower.origin.offset(s[0], 1, s[1]));
    }

    /** A stand-in for a floor built some time ago, whose plan is gone: where it is, and the wallpaper for its stairwell. */
    private static Layout plain(Layout like, BlockPos origin) {
        Layout L = new Layout();
        L.v2 = L.v3 = true;
        L.tileX = like.tileX;
        L.tileZ = like.tileZ;
        L.origin = origin;
        for (int x = 0; x < SIZE; x++) L.paper[x] = like.paper[x].clone();
        return L;
    }

    private static void clear(Layout O, int x, int z, int air) {
        O.airTop[x][z] = air;
        O.ceil[x][z] = BackroomsGenerator.NORMAL;
        O.rise[x][z] = 0;
        O.noFloor[x][z] = O.hang[x][z] = false;
        O.light[x][z] = 0;
        O.extras.removeIf(e -> e[0] == x && e[2] == z);
        O.arches.removeIf(e -> e[0] == x && e[2] == z);
    }

    /** Under a floor that's there already: no ceiling may reach up into it. */
    private static void lower(ServerLevel level, Layout O) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                int b = O.fy(x, z), room = GAP;
                for (int dy = GAP - 4; dy < GAP; dy++)
                    if (!level.getBlockState(p.set(O.origin.getX() + x, O.origin.getY() + dy, O.origin.getZ() + z)).isAir()) { room = dy; break; }
                int most = room - 2 - b;
                if (O.ceil[x][z] <= most) continue;
                O.ceil[x][z] = most;
                O.airTop[x][z] = Math.min(O.airTop[x][z], most);
                final int fx = x, fz = z;
                O.extras.removeIf(e -> e[0] == fx && e[2] == fz && e[1] > most);
                O.arches.removeIf(e -> e[0] == fx && e[2] == fz && e[1] > most);
            }
    }

    // ------------------------------------------------------------------ the crawlspace of the floor under it

    /** Finds the columns the crawlspace under this floor stands in ({@code keep}), and those and the ones round them ({@code solid}). */
    private static boolean crawlspace(ServerLevel level, BlockPos origin, boolean[][] keep, boolean[][] solid) {
        boolean any = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++)
                for (int dy = 1; dy <= 4 && !keep[x][z]; dy++) {
                    BlockState s = level.getBlockState(p.set(origin.getX() + x, origin.getY() + dy, origin.getZ() + z));
                    if (s.is(Blocks.DARK_OAK_PLANKS) || s.is(Blocks.OAK_PLANKS) || s.is(Blocks.DARK_OAK_SLAB) || s.is(net.lal.backrooms.level0.HomeBlocks.METAL_LADDER)) keep[x][z] = any = true;
                }
        if (any)
            for (int x = 1; x < SIZE - 1; x++)
                for (int z = 1; z < SIZE - 1; z++)
                    if (keep[x][z]) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) solid[x + a][z + b] = true;
        return any;
    }

    private interface At { void at(BlockPos p, int dy); }

    private static void crawlBlocks(ServerLevel level, BlockPos origin, boolean[][] keep, At each) {
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) if (keep[x][z]) for (int dy = 0; dy <= 4; dy++) each.at(origin.offset(x, dy, z), dy);
    }

    // ------------------------------------------------------------------ staircases

    private interface Cell { void at(int x, int z, int along, int across); }

    /** Every column of a staircase's stretch, from a0 to a1 along it and four across. */
    private static void stretch(int[] s, int a0, int a1, Cell each) {
        Direction dir = Direction.values()[s[2]], side = dir.getClockWise();
        for (int a = a0; a <= a1; a++)
            for (int q = -1; q <= 2; q++) each.at(s[0] + dir.getStepX() * a + side.getStepX() * q, s[1] + dir.getStepZ() * a + side.getStepZ() * q, a, q);
    }

    /** The stairwell's own walls: nothing may be cut through them. */
    private static void stretchFixed(boolean[][] solid, int[] s) {
        if (s != null) stretch(s, 1, BackroomsGenerator.STAIR_LEN, (x, z, a, q) -> solid[x][z] = true);
    }

    /** The stairwell down to the Studio, if this section has one: {x, z} in the section. */
    private static int[] shaft(ServerLevel level, int tx, int tz) {
        if (!net.lal.backrooms.studio.StudioLinks.hasLevel0Stair(level.getSeed(), tx, tz)) return null;
        int[] c = Shaft.cellCenter(level.getSeed(), tx, tz, Shaft.SALT_LS);
        return new int[]{c[0] - tx * TILE, c[1] - tz * TILE};
    }

    /**
     * Where a staircase can go, by what is really in the world on the floor that's there already ({@code o} its origin): the foot of it on that floor
     * ({@code foot}), or the head. Only empty floor with an ordinary ceiling is used, so nothing anybody built is touched, and never near a player.
     */
    private static int[] spot(ServerLevel level, BlockPos o, boolean foot, boolean[][] solid, boolean[][] taken, int[] shaft, Layout from, RandomSource r, net.lal.backrooms.level0.L0Style.Section sec, boolean clean) {
        int a0 = foot ? -2 : BackroomsGenerator.UP_FROM, a1 = foot ? BackroomsGenerator.STAIR_LEN : BackroomsGenerator.UP_TO;
        int[] kept = sec == null || !foot ? null : net.lal.backrooms.level0.L0Build.well(level.getSeed(), BackroomsTiles.get(level).style(), sec.tx, sec.tz, sec.k - 1);     // kept clear for it when the floor under it was planned
        for (int t = 0; t < 12000; t++) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int[] s = t == 0 && from != null && from.stairUp != null ? from.stairUp : t == 1 && kept != null ? kept : new int[]{28 + r.nextInt(SIZE - 56), 28 + r.nextInt(SIZE - 56), dir.ordinal()};
            if (sec != null) {                                                 // the floor being planned must have it in one piece of ground
                int[] m = net.lal.backrooms.level0.L0Build.rect(s, -2, BackroomsGenerator.UP_TO);
                if (!net.lal.backrooms.level0.L0Build.inCell(sec, m[0], m[1], m[2], m[3])) continue;
            }
            if (from != null && from.spawn != null && from.spawn.distManhattan(o.offset(s[0], 1, s[1])) < 30) continue;
            boolean[] ok = {true};
            stretch(s, a0, a1, (x, z, a, q) -> ok[0] = ok[0] && open(level, o, x, z));
            if (!ok[0]) continue;
            stretch(s, -2, BackroomsGenerator.UP_TO, (x, z, a, q) -> ok[0] = ok[0] && !solid[x][z] && !taken[x][z]
                    && (shaft == null || Math.abs(x - shaft[0]) > 5 || Math.abs(z - shaft[1]) > 5));
            if (!ok[0]) continue;
            if (clean) {                                                       // and there's a way round it, and no crawlspace over it
                int[] m = net.lal.backrooms.level0.L0Build.rect(s, a0, a1);
                for (int x = m[0] - 1; x <= m[2] + 1 && ok[0]; x++) for (int z = m[1] - 1; z <= m[3] + 1 && ok[0]; z++)
                    ok[0] = open(level, o, x, z) && (!foot || level.getBlockState(o.offset(x, BackroomsGenerator.CRAWL_UNDER, z)).isAir());
                if (!ok[0]) continue;
            }
            for (ServerPlayer p : level.players()) if (p.blockPosition().distManhattan(o.offset(s[0], 1, s[1])) < 40) ok[0] = false;
            if (ok[0]) return s;
        }
        return null;
    }

    static boolean open(ServerLevel level, BlockPos o, int x, int z) {
        BlockPos b = o.offset(x, 0, z);
        if (!level.getBlockState(b).isCollisionShapeFullBlock(level, b)) return false;
        for (int dy = 1; dy <= BackroomsGenerator.NORMAL; dy++) if (!level.getBlockState(b.above(dy)).isAir()) return false;
        return !level.getBlockState(b.above(BackroomsGenerator.NORMAL + 1)).isAir();
    }

    /** Whether a column of a floor is nothing but air from the floor to the ceiling, however high that is. */
    static boolean empty(ServerLevel level, BlockPos o, int x, int z) {
        BlockPos b = o.offset(x, 0, z);
        if (!level.getBlockState(b).isCollisionShapeFullBlock(level, b)) return false;
        int h = 1;
        while (h < GAP && level.getBlockState(b.above(h)).isAir()) h++;
        return h > 3 && h < GAP && level.getBlockState(b.above(h)).isCollisionShapeFullBlock(level, b.above(h));
    }

    /** A 12 x 12 patch of a standing floor that is empty, for an atrium's void to come down into: {x, z} of its corner. */
    private static int[] patch(ServerLevel level, BlockPos o, boolean[][] solid, boolean[][] taken, RandomSource r, net.lal.backrooms.level0.L0Style.Section sec) {
        for (int t = 0; t < 12000; t++) {
            int x0 = 8 + r.nextInt(SIZE - 28), z0 = 8 + r.nextInt(SIZE - 28);
            boolean ok = sec == null || net.lal.backrooms.level0.L0Build.inCell(sec, x0, z0, x0 + 11, z0 + 11) && level.getBlockState(o.offset(x0 + 6, BackroomsGenerator.CRAWL_UNDER, z0 + 6)).isAir();
            for (int x = x0; x < x0 + 12 && ok; x++) for (int z = z0; z < z0 + 12 && ok; z++) ok = (sec == null || level.getBlockState(o.offset(x, BackroomsGenerator.CRAWL_UNDER, z)).isAir()) && !solid[x][z] && !taken[x][z] && empty(level, o, x, z);
            if (!ok) continue;
            for (ServerPlayer p : level.players()) if (p.blockPosition().distManhattan(o.offset(x0 + 6, 1, z0 + 6)) < 40) ok = false;
            if (ok) return new int[]{x0, z0};
        }
        return null;
    }

    // ------------------------------------------------------------------ nobody shut in

    /** Cuts doorways and short passages until everything open can be walked to again, never through {@code solid}. */
    private static void join(Layout L, boolean[][] solid) {
        boolean[][] seen = new boolean[SIZE][SIZE];
        int best = 0;
        int[] start = null;
        for (int x = 1; x < SIZE - 1; x++)                                     // from the biggest part of it
            for (int z = 1; z < SIZE - 1; z++) {
                if (seen[x][z] || L.airTop[x][z] < 2) continue;
                int n = flood(L, seen, x, z);
                if (n > best) { best = n; start = new int[]{x, z}; }
            }
        if (start == null) return;
        boolean[][] in = new boolean[SIZE][SIZE];
        flood(L, in, start[0], start[1]);
        for (int guard = 0; guard < 400; guard++) {
            int[][] back = new int[SIZE][SIZE];
            ArrayDeque<int[]> q = new ArrayDeque<>();
            for (int x = 1; x < SIZE - 1; x++) for (int z = 1; z < SIZE - 1; z++) if (in[x][z]) { back[x][z] = -1; q.add(new int[]{x, z}); }
            int[] hit = null;
            while (!q.isEmpty() && hit == null) {
                int[] c = q.poll();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                    if (x < 2 || z < 2 || x >= SIZE - 2 || z >= SIZE - 2 || back[x][z] != 0) continue;
                    if (L.airTop[x][z] >= 2) {
                        if (in[c[0]][c[1]] || solid[x][z]) continue;           // (side by side and yet apart can't happen)
                        back[x][z] = 1 + c[0] * SIZE + c[1];
                        hit = new int[]{x, z};
                        break;
                    }
                    if (solid[x][z]) continue;
                    back[x][z] = 1 + c[0] * SIZE + c[1];
                    q.add(new int[]{x, z});
                }
            }
            if (hit == null) return;
            int rise = L.rise[hit[0]][hit[1]] & ~1;
            for (int at = back[hit[0]][hit[1]] - 1; !in[at / SIZE][at % SIZE]; at = back[at / SIZE][at % SIZE] - 1) {
                int x = at / SIZE, z = at % SIZE;
                L.airTop[x][z] = 3;
                L.ceil[x][z] = Math.max(L.ceil[x][z], 3);
                L.rise[x][z] = rise;
                L.extras.removeIf(e -> e[0] == x && e[2] == z);
            }
            flood(L, in, hit[0], hit[1]);
        }
    }

    private static int flood(Layout L, boolean[][] seen, int sx, int sz) {
        ArrayDeque<int[]> q = new ArrayDeque<>();
        seen[sx][sz] = true;
        q.add(new int[]{sx, sz});
        int n = 0;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            n++;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                if (x < 1 || z < 1 || x >= SIZE - 1 || z >= SIZE - 1 || seen[x][z] || L.airTop[x][z] < 2) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        return n;
    }
}
