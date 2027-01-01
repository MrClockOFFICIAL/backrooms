package net.lal.backrooms.level0;

import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.DoorFrameBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where {@link L0Plan}'s sections meet the world: what is over each edge, the wall that stands in an edge until something is, and taking it down again when
 * something is. Each section only ever owns its own 200 columns, so nothing is built twice.
 */
public final class L0Build {
    private L0Build() {}

    private static final int TILE = BackroomsGenerator.TILE;
    /** Test hook: new sections by the generator before this one. */
    public static volatile boolean before;
    private static final int[][] OVER = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final int OPEN = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;

    /** What is over each side of a floor of a section: {@link L0Plan#NONE}, SAME or OTHER. */
    static int[] over(ServerLevel level, BackroomsTiles tiles, L0Style style, int tx, int tz, int k, int y) {
        int[] o = new int[4];
        for (int s = 0; s < 4; s++) {
            int nx = tx + OVER[s][0], nz = tz + OVER[s][1];
            Integer f = tiles.floorY(nx, nz);
            L0Style p = tiles.planned(nx, nz, y);
            o[s] = f == null ? L0Plan.NONE : tiles.hasFloor(nx, nz, y) ? p == style ? L0Plan.SAME : L0Plan.OTHER
                    : tiles.isV3(nx, nz) && f == y - k * BackroomsGenerator.FLOOR_GAP && !before ? L0Plan.NONE : L0Plan.OTHER;
        }
        return o;
    }

    /** The column of a neighbour's own wall that faces this section, {@code in} further columns into it: {x, z} in this section. {@code old}: the neighbour is of the older kind, whose walls stand on the line. */
    private static int[] facing(int side, int p, int in, boolean old) {
        return switch (side) {
            case 0 -> new int[]{(old ? 0 : -1) - in, p};
            case 1 -> new int[]{TILE + in, p};
            case 2 -> new int[]{p, (old ? 0 : -1) - in};
            default -> new int[]{p, TILE + in};
        };
    }

    /** Keeps room on the bottom floor for its stairs up and down: whichever of them it's to have. */
    public static void stairs(Layout L, long seed, L0Style.Section sec, L0Style style, List<int[]> claims, int sx, int sz, boolean up, boolean down) {
        Random cr = new Random(L.origin.asLong() ^ seed * 31);
        if (up || net.lal.backrooms.UpperFloors.wantsDown(seed, sec.tx, sec.tz, sec.k + 1)) L.well = claimWell(seed, style, sec.tx, sec.tz, sec.k, claims, sx, sz);
        if (up) L.stairUp = L.well != null ? L.well : reserve(sec, -2, BackroomsGenerator.UP_TO, claims, sx, sz, cr);
        if (down) L.stairDown = reserve(sec, -2, 15, claims, sx, sz, cr);
    }

    /**
     * A floor of a section as it would be built, without building it or looking at the world: for the map. {@code note}: what's known of it if it has been built already
     * (null: nobody has been there). Two things can't be known beforehand: where on an upper floor an atrium's void comes through, and doorways in an edge shared with
     * ground from before 1.3.
     */
    public static Layout foresee(long seed, L0Style style, int tx, int tz, int k, int y, L0Notes.Note note) {
        Layout L = new Layout();
        L.v2 = L.v3 = L.v4 = true;
        L.tileX = tx;
        L.tileZ = tz;
        L.floorIndex = k;
        L.origin = new BlockPos(tx * TILE, y, tz * TILE);
        List<int[]> claims = new java.util.ArrayList<>();
        int[] over = {L0Plan.SAME, L0Plan.SAME, L0Plan.SAME, L0Plan.SAME};
        int sx = -1, sz = -1, old = 0;
        if (note != null) {
            sx = note.spawnX();
            sz = note.spawnZ();
            old = note.old();
            L.stairUp = note.up();
            L.stairDown = note.down();
            L.well = note.well();
            claims.addAll(note.claims());
            for (int s = 0; s < 4; s++) if (note.over()[s] == L0Plan.OTHER) over[s] = L0Plan.OTHER;
            L.noPits = k > 0 || L.stairDown != null || L0Dice.basement(seed, tx, tz) || L0Dice.lot(seed, tx, tz);
        } else {
            L0Style.Section sec = L0Style.section(seed, style, tx, tz, k);
            if (k == 0) {
                boolean down = L0Dice.basement(seed, tx, tz) || L0Dice.lot(seed, tx, tz);
                L.noPits = down;
                stairs(L, seed, sec, style, claims, -1, -1, L0Dice.up(seed, tx, tz, 0), down);
            } else {
                L.noPits = true;
                boolean by = true;
                for (int j = 0; j < k; j++) by &= L0Dice.up(seed, tx, tz, j);
                int[] from = by || net.lal.backrooms.UpperFloors.wantsDown(seed, tx, tz, k) ? well(seed, style, tx, tz, k - 1) : null;
                if (from != null) { claims.add(rect(from, -2, BackroomsGenerator.UP_TO)); L.stairs.add(new int[]{from[0], from[1], from[2], y - BackroomsGenerator.FLOOR_GAP, y}); }
                if (k < net.lal.backrooms.UpperFloors.TOP && (by || net.lal.backrooms.UpperFloors.wantsUp(seed, tx, tz, k) || net.lal.backrooms.UpperFloors.wantsDown(seed, tx, tz, k + 1)))
                    L.well = claimWell(seed, style, tx, tz, k, claims, -1, -1);
                if (by ? L0Dice.up(seed, tx, tz, k) : net.lal.backrooms.UpperFloors.wantsUp(seed, tx, tz, k)) L.stairUp = L.well;
            }
        }
        boolean[][] theirs = new boolean[4][TILE];
        for (boolean[] t : theirs) java.util.Arrays.fill(t, true);
        L0Plan.plan(L, seed, style, tx, tz, k, sx, sz, over, theirs, (old & 1) != 0, (old & 2) != 0, claims);
        if (k > 0) for (boolean[] row : L.pit) java.util.Arrays.fill(row, false);
        L.claimed.addAll(claims);
        if (sx > 0) L.spawn = L.origin.offset(sx, 1, sz);
        L.spots = L0Spots.of(L, seed);
        return L;
    }

    /** Plans a floor of a section ({@code L} has its origin). {@code claims}: rectangles to leave bare. */
    public static void plan(ServerLevel level, Layout L, int k, int spawnX, int spawnZ, List<int[]> claims) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        L0Style style = tiles.style();
        long seed = level.getSeed();
        int y = L.origin.getY(), tx = L.tileX, tz = L.tileZ;
        L.v4 = true;
        L.over = over(level, tiles, style, tx, tz, k, y);
        boolean[][] theirs = new boolean[4][TILE];
        boolean[] old = new boolean[4];
        for (int s = 0; s < 4; s++) {
            int nx = tx + OVER[s][0], nz = tz + OVER[s][1];
            old[s] = L.over[s] == L0Plan.OTHER && tiles.hasFloor(nx, nz, y) && tiles.planned(nx, nz, y) == null;
            if (L.over[s] != L0Plan.OTHER || !tiles.hasFloor(nx, nz, y)) continue;
            for (int p = 0; p < TILE; p++) {
                int[] w = facing(s, p, 0, old[s]), a = facing(s, p, 1, old[s]), b = facing(s, p, 2, old[s]);
                theirs[s][p] = walled(level, L.origin.offset(w[0], 0, w[1])) && clear(level, L.origin.offset(a[0], 0, a[1])) && clear(level, L.origin.offset(b[0], 0, b[1]));
            }
        }
        L0Plan.plan(L, seed, style, tx, tz, k, spawnX, spawnZ, L.over, theirs, old[0], old[2], claims);
        L.oldOver = old;
        L.claimed.addAll(claims);
        L0Notes.get(level).put(tx, tz, y, new L0Notes.Note(spawnX, spawnZ, L.over.clone(), (old[0] ? 1 : 0) | (old[2] ? 2 : 0), L.stairUp, L.stairDown, L.well, List.copyOf(claims)));
        for (int s = 0; s < 4; s++) if (L.over[s] == L0Plan.NONE) plug(L, s);
    }

    private static boolean walled(ServerLevel level, BlockPos f) {
        for (int dy = 1; dy <= 4; dy++) if (!BackroomsMod.isWallpaper(level.getBlockState(f.above(dy)))) return false;
        return true;
    }

    private static boolean clear(ServerLevel level, BlockPos f) {
        if (!level.getBlockState(f).isCollisionShapeFullBlock(level, f)) return false;
        for (int dy = 1; dy <= 3; dy++) if (!level.getBlockState(f.above(dy)).isAir()) return false;
        return true;
    }

    /** A plain wall in an edge with nothing over it yet. */
    private static void plug(Layout L, int side) {
        for (int p = 0; p < TILE; p++) {
            int x = side == 0 ? 0 : side == 1 ? TILE - 1 : p, z = side == 2 ? 0 : side == 3 ? TILE - 1 : p;
            if (L.airTop[x][z] == 0) continue;
            L.airTop[x][z] = 0;
            L.extras.removeIf(e -> e[0] == x && e[2] == z);
            L.doors.removeIf(d -> d.deep == 1 && d.x <= x && d.z <= z && d.x + (d.alongX ? d.wide - 1 : 0) >= x && d.z + (d.alongX ? 0 : d.wide - 1) >= z);
        }
    }

    /** Opens what stands in the edges of the sections round a floor that has just been built. */
    public static void join(ServerLevel level, Layout L) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        long seed = level.getSeed();
        int y = L.origin.getY(), k = L.floorIndex;
        for (int s = 0; s < 4; s++) {
            if (L.over[s] == L0Plan.NONE) continue;
            for (int[] g : L.gates) if (g[0] == s) {
                int[] a = facing(s, g[1], 0, L.oldOver[s]);
                door(level, L.origin.offset(a[0], 0, a[1]), s >= 2, g[2], g[3]);
                L.boundaryOpenings++;
            }
            L.connected.add(new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH}[s]);
            if (L.over[s] != L0Plan.SAME) continue;
            int nx = L.tileX + OVER[s][0], nz = L.tileZ + OVER[s][1];
            byte[] line = L0Open.line(seed, L.style, L0Style.section(seed, L.style, nx, nz, k), s ^ 1);
            boolean lo = here(tiles, L, nx + (s >= 2 ? -1 : 0), nz + (s >= 2 ? 0 : -1), y), hi = here(tiles, L, nx + (s >= 2 ? 1 : 0), nz + (s >= 2 ? 0 : 1), y);
            boolean any = false;
            for (int p = 0; p < TILE; p++) {
                if (line[p] < 0 || line[p] == L0Open.WALL || p == 0 && !lo || p == TILE - 1 && !hi) continue;
                int[] c = facing(s, p, 0, false);
                BlockPos f = L.origin.offset(c[0], 0, c[1]);
                any = true;
                for (int dy = 4; dy >= 1; dy--)
                    level.setBlock(f.above(dy), line[p] != L0Open.HALF || dy == 4 ? Blocks.AIR.defaultBlockState() : dy == 3 ? L0Blocks.PARTITION_CAP.defaultBlockState()
                            : (dy == 1 ? BackroomsMod.BASEBOARDS : BackroomsMod.WALLPAPERS).get(0).defaultBlockState(), OPEN);
            }
            if (any) L.boundaryOpenings++;
        }
    }

    private static boolean here(BackroomsTiles tiles, Layout L, int tx, int tz, int y) {
        return tx == L.tileX && tz == L.tileZ || tiles.planned(tx, tz, y) == L.style;
    }

    /** Cuts a doorway in a wall that's there, {@code f} the floor under its first column; with a frame if it's one or two wide. */
    static void door(ServerLevel level, BlockPos f, boolean alongX, int wide, int high) {
        Direction along = alongX ? Direction.EAST : Direction.SOUTH;
        int ceil = 0, paper = -1;
        while (ceil < 16 && BackroomsMod.isWallpaper(level.getBlockState(f.above(ceil + 1)))) ceil++;
        for (int dy = 1; dy <= Math.max(2, ceil) && paper < 0; dy++) paper = paper(level.getBlockState(f.above(dy)));
        if (ceil < high) return;
        for (int w = 0; w < wide; w++) for (int dy = high; dy >= 1; dy--) level.setBlock(f.relative(along, w).above(dy), Blocks.AIR.defaultBlockState(), OPEN);
        if (wide > 2 || ceil <= high || paper < 0) return;
        DoorFrameBlock frame = (DoorFrameBlock) BackroomsMod.DOOR_FRAMES.get(paper);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int w = 0; w < wide; w++) level.setBlock(f.relative(along, w).above(high + 1), frame.frame(DoorFrameBlock.Part.HEAD, along, high + 1, ceil), flags);
        for (int e = 0; e < 2; e++) {
            BlockPos j = f.relative(along, e == 0 ? -1 : wide);
            Direction toward = e == 0 ? along : along.getOpposite();
            for (int dy = 1; dy <= high; dy++) level.setBlock(j.above(dy), frame.frame(DoorFrameBlock.Part.JAMB, toward, dy, ceil), flags);
            level.setBlock(j.above(high + 1), frame.frame(DoorFrameBlock.Part.CORNER, toward, high + 1, ceil), flags);
        }
    }

    /** Which paper a wall block has, or -1. */
    public static int paper(BlockState s) {
        for (List<? extends Block> l : List.of(BackroomsMod.WALLPAPERS, BackroomsMod.BASEBOARDS, BackroomsMod.CROWNS, BackroomsMod.DOOR_FRAMES)) {
            int i = l.indexOf(s.getBlock());
            if (i >= 0) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ room for stairs

    /** Whether a rectangle lies well inside one of a section's cells (so that whatever that is can be planned round it). */
    public static boolean inCell(L0Style.Section s, int x0, int z0, int x1, int z1) {
        for (int i = 0; i < L0Style.CELLS; i++) for (int j = 0; j < L0Style.CELLS; j++)
            if (s.even(x0 - 3, z0 - 3, x1 + 3, z1 + 3) && x0 >= s.x[i] + 4 && x1 < s.x[i + 1] - 4 && z0 >= s.z[j] + 4 && z1 < s.z[j + 1] - 4) return true;
        return false;
    }

    /**
     * Where the stairs from floor k to the one over it go, if there are any: the same answer whichever of the two is built first, so the one underneath can keep
     * the place clear. In one piece of ground on both of them, and away from the stairs that come up to floor k. Null if there's no such place.
     */
    public static int[] well(long seed, L0Style style, int tx, int tz, int k) {
        List<int[]> claims = new java.util.ArrayList<>();
        int[] under = k > 0 ? well(seed, style, tx, tz, k - 1) : null;
        if (under != null) claims.add(rect(under, -2, net.lal.backrooms.BackroomsGenerator.UP_TO));
        L0Style.Section here = L0Style.section(seed, style, tx, tz, k), over = L0Style.section(seed, style, tx, tz, k + 1);
        Random r = new Random(L0Tower.hash(seed, tx, tz, 7200 + k));
        for (int t = 0; t < 40; t++) {
            int[] at = reserve(here, -2, net.lal.backrooms.BackroomsGenerator.UP_TO, new java.util.ArrayList<>(claims), -1, -1, r);
            if (at == null) return null;
            int[] m = rect(at, -2, net.lal.backrooms.BackroomsGenerator.UP_TO);
            if (inCell(over, m[0], m[1], m[2], m[3])) return at;
        }
        return null;
    }

    /** Keeps the place for the stairs up from floor k clear, if nothing's in the way of it: returns it, or null. */
    public static int[] claimWell(long seed, L0Style style, int tx, int tz, int k, List<int[]> claims, int spawnX, int spawnZ) {
        int[] at = well(seed, style, tx, tz, k);
        if (at == null || spawnX > 0 && Math.abs(at[0] - spawnX) + Math.abs(at[1] - spawnZ) < 34) return null;
        int[] m = rect(at, -2, net.lal.backrooms.BackroomsGenerator.UP_TO);
        for (int[] c : claims) if (m[0] <= c[2] + 6 && m[2] >= c[0] - 6 && m[1] <= c[3] + 6 && m[3] >= c[1] - 6) return null;
        claims.add(m);
        return at;
    }

    /** The rectangle of a staircase's stretch: {x, z, direction}, from {@code a0} to {@code a1} along it, four across. */
    public static int[] rect(int[] s, int a0, int a1) {
        Direction dir = Direction.values()[s[2]], side = dir.getClockWise();
        int xa = s[0] + dir.getStepX() * a0 - side.getStepX(), za = s[1] + dir.getStepZ() * a0 - side.getStepZ();
        int xb = s[0] + dir.getStepX() * a1 + 2 * side.getStepX(), zb = s[1] + dir.getStepZ() * a1 + 2 * side.getStepZ();
        return new int[]{Math.min(xa, xb), Math.min(za, zb), Math.max(xa, xb), Math.max(za, zb)};
    }

    /** Sets a stretch of floor aside for a staircase before the floor is planned; adds it to the claims and returns {x, z, direction}, or null. */
    public static int[] reserve(L0Style.Section s, int a0, int a1, List<int[]> claims, int spawnX, int spawnZ, Random r) {
        if (s.shop || s.photo) return null;
        next:
        for (int t = 0; t < 3000; t++) {
            int[] at = {28 + r.nextInt(TILE - 56), 28 + r.nextInt(TILE - 56), 2 + r.nextInt(4)}, m = rect(at, a0, a1);
            if (!inCell(s, m[0], m[1], m[2], m[3])) continue;
            if (spawnX > 0 && Math.abs(at[0] - spawnX) + Math.abs(at[1] - spawnZ) < 34) continue;
            if (s.shaft != null && m[0] <= s.shaft[0] + 12 && m[2] >= s.shaft[0] - 12 && m[1] <= s.shaft[1] + 12 && m[3] >= s.shaft[1] - 12) continue;
            for (int[] c : claims) if (m[0] <= c[2] + 6 && m[2] >= c[0] - 6 && m[1] <= c[3] + 6 && m[3] >= c[1] - 6) continue next;
            claims.add(m);
            return at;
        }
        return null;
    }
}
