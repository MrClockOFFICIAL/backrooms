package net.lal.backrooms;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Builds a Poolrooms level under a backrooms section: a 129x129 area of white-tiled halls,
 * pools and flooded passages twelve blocks below the backrooms floor, reached by a spiral
 * staircase that winds down around a tiled column from a round hole in the floor.
 *
 * <p>The layout is a 16x16 grid of 7x7 cells. A maze with many extra openings joins the
 * cells through full-width gaps and round-arched doorways (2 or 4 wide, built from arch pieces); a few groups of cells are merged into
 * big pool halls. On top of that come pools of different shapes and depths (wading to
 * five deep), lap pools with lane lines, cascades spilling from raised basins, moated
 * islands, pools round thick pillars, long canals through culverts, barrel-vaulted tunnels
 * with a canal down the middle, waterfalls pouring from spouts in the walls, round
 * pillars, hanging globe lamps and ceiling lights. Water is only ever in pools, moats and
 * canals, sunk into the floor (or held in a raised basin): never loose on a walkway.
 *
 * <p>Below it, fifteen blocks down, are the dark poolrooms: caverns in dark blue tile with
 * pillars and deep dark pools, lit by a few dim blue lamps, reached by stairwells from the
 * white level and fed by drains that pour down from the pools above. Every one is
 * different.
 *
 * <p>Like {@link BackroomsGenerator}, the plan is per column (floor top, top of the air,
 * water level, tile colour, light) and then placed.
 */
public final class PoolroomsGenerator {
    public static final int HALF = 64, SIZE = 2 * HALF + 1;
    private static final int CELL = 8, CELLS = 16;
    /** The poolrooms walkway is this many blocks below the backrooms floor. */
    public static final int DROP = 12;
    private static final int STAIR_CLEAR = 9;   // open hall around the staircase
    private static final double COLUMN_R = 1.6, HOLE_R = 5.7;      // HOLE_R: round the square hole's corners

    /** The unseen light carried down under the tall halls' ceiling lights sits this far above the floor (or the water). */
    public static final int GLOW_UP = 3;
    public static final int L_NONE = 0, L_PANEL = 1, L_LAMP = 2, L_DARK_LAMP = 3, L_STRIP = 4;
    /** The dark poolrooms are a lower level, this far below the white walkway, with this much headroom. */
    public static final int DARK_DROP = 15, DARK_HEAD = 6;
    public static final int F_WATERFALL = 0, F_CASCADE = 1, F_MOAT = 2, F_LAP_POOL = 3, F_CANAL = 4, F_DRAIN = 5, F_STAIRWELL = 6, F_PILLAR_POOL = 7, F_SPIRAL_FOOT = 8;
    /** Test hook: the last plan built. */
    public static volatile Plan lastPlan;

    public static final class Plan {
        public final int[][] floorTop = new int[SIZE][SIZE];
        public final int[][] airTop = new int[SIZE][SIZE];
        public final int[][] water = new int[SIZE][SIZE];     // top water block, or Integer.MIN_VALUE
        public final boolean[][] dark = new boolean[SIZE][SIZE];
        public final int[][] light = new int[SIZE][SIZE];
        public final List<int[]> stairs = new ArrayList<>();   // {x, y, z, facing ordinal}
        public final List<Integer> poolDepths = new ArrayList<>();
        /** Round-arch pieces: {x, y, z, ArchBlock.Shape ordinal, facing ordinal, the column's airTop when planned}. */
        public final List<int[]> arches = new ArrayList<>();
        /** The dark lower level, per column: its floor, the top of its air (none if not above the floor), its water. */
        /** columns of deep pool kept shallower because a cavern of the dark level lies under them */
        public int kept;
        public final int[][] dFloor = new int[SIZE][SIZE], dAir = new int[SIZE][SIZE], dWater = new int[SIZE][SIZE];
        /** A dark stripe in this column's floor block (lane lines). */
        public final boolean[][] lane = new boolean[SIZE][SIZE];
        /** Kept dry and open (the tops of the stairwells down). */
        public final boolean[][] reserved = new boolean[SIZE][SIZE];
        /** Extra air cut after everything else: {x, z, fromY, toY}. */
        public final List<int[]> carves = new ArrayList<>();
        /** Single water sources (waterfall spouts): {x, y, z}; and water to set flowing: {x, y, z}. */
        public final List<int[]> sources = new ArrayList<>(), flows = new ArrayList<>();
        /** Dim blue lamps hanging from the dark level's ceiling: {x, z}. */
        public final List<int[]> darkLamps = new ArrayList<>();
        /** Lights set into the walkway floor beside the water, and underwater in the pool sides: {x, z}. */
        public final List<int[]> floorLights = new ArrayList<>(), wallLights = new ArrayList<>();
        /** Where the features are, for a look: {kind, x, z}; kinds are the F_ constants. */
        public final List<int[]> features = new ArrayList<>();
        public boolean darkLevel;
        public int darkWalkway, stairwells, drains, waterfalls, canals, moats, cascades, lapPools;
        public int x0, z0, walkway, ceiling, backroomsFloor, darkZones, tunnels, halls;
        public BlockPos centre;
        /** The deep drain at the bottom of the deepest pool: down into the poolrooms dimension. */
        public BlockPos deepDrain;

        public BlockPos world(int x, int y, int z) {
            return new BlockPos(x0 + x, y, z0 + z);
        }
    }

    private PoolroomsGenerator() {}

    /** The floor Y of the backrooms section the position stands in, or null if it isn't standing in one. */
    public static Integer backroomsFloorUnder(ServerLevel level, BlockPos pos) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        int tx = Math.floorDiv(pos.getX(), BackroomsGenerator.TILE), tz = Math.floorDiv(pos.getZ(), BackroomsGenerator.TILE);
        Integer f = tiles.floorAt(tx, tz, pos.getY() - 1);
        if (f == null || pos.getY() < f + 1 || pos.getY() > f + 3) return null;
        return f;
    }

    /** The deepest poolrooms block must still be inside the world. */
    public static boolean roomBelow(ServerLevel level, int backroomsFloor) {
        return backroomsFloor - DROP - 10 > level.getMinY();
    }

    /** Another floor of the backrooms just below would be in the way. */
    public static boolean floorBelow(ServerLevel level, BlockPos pos, int backroomsFloor) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        int tx = Math.floorDiv(pos.getX(), BackroomsGenerator.TILE), tz = Math.floorDiv(pos.getZ(), BackroomsGenerator.TILE);
        for (int f : tiles.floors(tx, tz)) if (f < backroomsFloor && f > backroomsFloor - DROP - DARK_DROP - 12) return true;
        return false;
    }

    /** Plans and builds poolrooms under {@code pos} (on a backrooms floor). Null if it isn't on one, or there's no room. */
    public static Plan generate(ServerLevel level, BlockPos pos, RandomSource r) {
        Integer floor = backroomsFloorUnder(level, pos);
        if (floor == null || !roomBelow(level, floor) || floorBelow(level, pos, floor)) return null;
        Plan P = plan(r, floor, floor - DROP - DARK_DROP - 9 > level.getMinY());
        P.x0 = pos.getX() - HALF;
        P.z0 = pos.getZ() - HALF;
        P.centre = pos;
        place(level, P);
        lastPlan = P;
        return P;
    }

    // ------------------------------------------------------------------ planning

    public static Plan plan(RandomSource r, int backroomsFloor, boolean darkLevel) {
        Plan P = new Plan();
        P.darkLevel = darkLevel;
        P.darkWalkway = backroomsFloor - DROP - DARK_DROP;
        int pw = backroomsFloor - DROP, ct = backroomsFloor - 2;
        P.walkway = pw;
        P.ceiling = ct;
        P.backroomsFloor = backroomsFloor;
        int full = ct - 1 - pw;                                  // 9 blocks of headroom
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                P.floorTop[x][z] = pw;
                P.airTop[x][z] = pw;                             // solid until carved
                P.water[x][z] = Integer.MIN_VALUE;
                P.dFloor[x][z] = P.dAir[x][z] = P.dWater[x][z] = Integer.MIN_VALUE;
            }

        // ---- cells and their ceiling heights
        int[][] h = new int[CELLS][CELLS];
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++) {
                float f = r.nextFloat();
                h[i][j] = f < 0.6f ? full : f < 0.85f ? 6 : 5;
            }

        // ---- maze plus many extra openings
        boolean[][] east = new boolean[CELLS][CELLS], south = new boolean[CELLS][CELLS];
        boolean[][] seen = new boolean[CELLS][CELLS];
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{CELLS / 2, CELLS / 2});
        seen[CELLS / 2][CELLS / 2] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            List<int[]> next = new ArrayList<>();
            for (int[] d : dirs) {
                int ni = c[0] + d[0], nj = c[1] + d[1];
                if (ni >= 0 && nj >= 0 && ni < CELLS && nj < CELLS && !seen[ni][nj]) next.add(new int[]{ni, nj});
            }
            if (next.isEmpty()) { stack.pop(); continue; }
            int[] n = next.get(r.nextInt(next.size()));
            if (n[0] != c[0]) east[Math.min(n[0], c[0])][c[1]] = true;
            else south[c[0]][Math.min(n[1], c[1])] = true;
            seen[n[0]][n[1]] = true;
            stack.push(n);
        }
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++) {
                if (i + 1 < CELLS && r.nextFloat() < 0.5f) east[i][j] = true;
                if (j + 1 < CELLS && r.nextFloat() < 0.5f) south[i][j] = true;
            }

        // ---- big pool halls: groups of cells opened into one, full height
        List<int[]> halls = new ArrayList<>();
        for (int k = 0, tries = 0; k < 4 + r.nextInt(4) && tries < 200; tries++) {
            int wi = 2 + r.nextInt(3), wj = 2 + r.nextInt(2);
            if (r.nextBoolean()) { int t = wi; wi = wj; wj = t; }
            int i0 = r.nextInt(CELLS - wi + 1), j0 = r.nextInt(CELLS - wj + 1);
            boolean clash = false;
            for (int[] o : halls) if (i0 <= o[2] && i0 + wi - 1 >= o[0] && j0 <= o[3] && j0 + wj - 1 >= o[1]) clash = true;
            if (clash) continue;
            halls.add(new int[]{i0, j0, i0 + wi - 1, j0 + wj - 1});
            for (int i = i0; i < i0 + wi; i++)
                for (int j = j0; j < j0 + wj; j++) {
                    h[i][j] = full;
                    if (i < i0 + wi - 1) east[i][j] = true;
                    if (j < j0 + wj - 1) south[i][j] = true;
                }
            k++;
        }
        P.halls = halls.size();

        // ---- carve cells, openings and posts
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++)
                for (int a = 1; a < CELL; a++)
                    for (int b = 1; b < CELL; b++) P.airTop[i * CELL + a][j * CELL + b] = pw + h[i][j];
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++) {
                if (i + 1 < CELLS && east[i][j]) opening(P, r, true, (i + 1) * CELL, j * CELL, Math.min(h[i][j], h[i + 1][j]), inHall(halls, i, j, i + 1, j));
                if (j + 1 < CELLS && south[i][j]) opening(P, r, false, (j + 1) * CELL, i * CELL, Math.min(h[i][j], h[i][j + 1]), inHall(halls, i, j, i, j + 1));
            }
        for (int i = 1; i < CELLS; i++)
            for (int j = 1; j < CELLS; j++) {
                int x = i * CELL, z = j * CELL;
                boolean open = P.airTop[x - 1][z] > pw && P.airTop[x + 1][z] > pw && P.airTop[x][z - 1] > pw && P.airTop[x][z + 1] > pw;
                boolean hallPost = inHall(halls, i - 1, j - 1, i, j) && inHall(halls, i, j - 1, i - 1, j);
                if (open && (hallPost ? r.nextFloat() < 0.3f : r.nextFloat() < 0.4f))
                    P.airTop[x][z] = Math.min(Math.min(P.airTop[x - 1][z], P.airTop[x + 1][z]), Math.min(P.airTop[x][z - 1], P.airTop[x][z + 1]));
            }

        // ---- round pillars: in tall cells, and in rows through the halls
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++)
                if (h[i][j] == full && r.nextFloat() < (inHallCell(halls, i, j) ? 0.45f : 0.2f))
                    pillar(P, i * CELL + 4, j * CELL + 4, 1.1 + 0.6 * r.nextFloat());

        // ---- vaulted tunnels: a canal down the middle, dry walkways either side, arched openings
        int tunnels = 1 + r.nextInt(3);
        for (int k = 0; k < tunnels; k++) tunnel(P, r);
        P.tunnels = tunnels;
        int c = HALF;

        // ---- the dark poolrooms: a lower level, reached by stairwells (planned first: they keep their approach dry)
        if (P.darkLevel) darkLevel(P, r);

        // ---- the halls: each gets one of the big water features
        // (the first few halls get one of each kind, the biggest ones first; the rest at random)
        List<int[]> usable = new ArrayList<>();
        for (int[] hall : halls) {
            int x0 = hall[0] * CELL + 2, z0 = hall[1] * CELL + 2, x1 = (hall[2] + 1) * CELL - 2, z1 = (hall[3] + 1) * CELL - 2;
            if (Math.hypot((x0 + x1) / 2.0 - c, (z0 + z1) / 2.0 - c) < STAIR_CLEAR + 8 || reservedIn(P, x0, z0, x1, z1)) continue;
            usable.add(new int[]{x0, z0, x1, z1});
        }
        usable.sort((a, b) -> Integer.compare((b[2] - b[0]) * (b[3] - b[1]), (a[2] - a[0]) * (a[3] - a[1])));
        int[] order = {1, 0, 2, 3};                                  // cascade, lap pool, moat, pillar pool
        for (int k = 0; k < usable.size(); k++) {
            int[] h4 = usable.get(k);
            int kind = k < order.length ? order[k] : r.nextInt(6);
            switch (kind) {
                case 0 -> lapPool(P, r, h4[0], h4[1], h4[2], h4[3]);
                case 1 -> cascade(P, r, h4[0], h4[1], h4[2], h4[3]);
                case 2 -> moat(P, r, h4[0], h4[1], h4[2], h4[3]);
                case 3 -> pillarPool(P, r, h4[0], h4[1], h4[2], h4[3]);
                case 4 -> pool(P, r, (h4[0] + h4[2]) / 2.0, (h4[1] + h4[3]) / 2.0, (h4[2] - h4[0]) / 2.0, (h4[3] - h4[1]) / 2.0, r.nextInt(4), poolDepth(r));
                default -> { }
            }
        }
        // ---- smaller pools of all shapes
        for (int k = 0; k < 6 + r.nextInt(6); k++)
            pool(P, r, 8 + r.nextInt(SIZE - 16), 8 + r.nextInt(SIZE - 16), 3 + r.nextInt(10), 3 + r.nextInt(7), r.nextInt(4), poolDepth(r));
        // ---- canals running long distances, under the walls through culverts, with bridges over them
        int canals = 1 + r.nextInt(3);
        for (int k = 0; k < canals; k++) P.canals += canal(P, r) ? 1 : 0;

        // ---- the staircase hall: open, full height, a round pool around the column's foot
        for (int x = c - STAIR_CLEAR; x <= c + STAIR_CLEAR; x++)
            for (int z = c - STAIR_CLEAR; z <= c + STAIR_CLEAR; z++) {
                double d = Math.hypot(x - c, z - c);
                if (d > STAIR_CLEAR) continue;
                P.airTop[x][z] = ct - 1;
                P.lane[x][z] = false;
                if (d <= 7.5) {
                    P.floorTop[x][z] = Math.min(P.floorTop[x][z], pw - 2);
                    P.water[x][z] = pw;
                } else {
                    P.floorTop[x][z] = pw;
                    P.water[x][z] = Integer.MIN_VALUE;
                }
            }
        for (int x = c - 2; x <= c + 2; x++)
            for (int z = c - 2; z <= c + 2; z++)
                if (Math.hypot(x - c, z - c) <= COLUMN_R) P.airTop[x][z] = P.floorTop[x][z];
        spiral(P, r, c);

        // ---- waterfalls pouring out of the walls into pools, and drains pouring down into the dark level
        P.waterfalls = waterfalls(P, r, 2 + r.nextInt(5));
        if (P.darkLevel) keepPoolFloors(P);
        if (P.darkLevel) drains(P, r);
        P.darkZones = P.darkLevel ? P.darkZones : 0;

        // ---- lights: each cell has its own style of ceiling light: flush panels in a grid,
        // rows of long strip lights, or hanging globes (in the tall cells)
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++) {
                float f = r.nextFloat();
                int style = h[i][j] == full ? (f < 0.45f ? 2 : f < 0.75f ? 1 : 0) : (f < 0.5f ? 1 : 0);
                for (int a = 1; a < CELL; a++)
                    for (int b = 1; b < CELL; b++) {
                        int x = i * CELL + a, z = j * CELL + b;
                        if (P.airTop[x][z] <= P.floorTop[x][z] + 2 || P.light[x][z] != L_NONE) continue;
                        if (style == 0 && x % 4 == 2 && z % 4 == 2 && r.nextFloat() < 0.85f) P.light[x][z] = L_PANEL;
                        else if (style == 1 && (b == 2 || b == 5) && (a == 2 || a == 4 || a == 6)) P.light[x][z] = L_STRIP;
                    }
                if (style == 2) {
                    int x = i * CELL + 4, z = j * CELL + 4;
                    if (P.airTop[x][z] <= P.floorTop[x][z] + 2) x += 2;   // a pillar there: shift to the side
                    if (P.airTop[x][z] > P.floorTop[x][z] + 2) P.light[x][z] = L_LAMP;
                    for (int[] d : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}})
                        if (P.airTop[i * CELL + 4 + d[0]][j * CELL + 4 + d[1]] > P.floorTop[i * CELL + 4 + d[0]][j * CELL + 4 + d[1]] + 2 && r.nextFloat() < 0.5f)
                            P.light[i * CELL + 4 + d[0]][j * CELL + 4 + d[1]] = L_LAMP;
                }
            }
        // lights in the floor along the water's edge, and underwater in the sides of the deeper pools
        for (int x = 2; x < SIZE - 2; x++)
            for (int z = 2; z < SIZE - 2; z++) {
                if (P.reserved[x][z] || P.floorTop[x][z] != pw || P.water[x][z] >= pw || P.airTop[x][z] < pw + 2) continue;
                if (Math.hypot(x - c, z - c) <= HOLE_R + 2) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (P.water[nx][nz] != pw || P.floorTop[nx][nz] >= pw) continue;
                    if (Math.floorMod(x + z, 4) == 0 && r.nextFloat() < 0.6f) P.floorLights.add(new int[]{x, z});
                    else if (P.floorTop[nx][nz] <= pw - 2 && Math.floorMod(3 * x + z, 5) == 0) P.wallLights.add(new int[]{x, z});
                    break;
                }
            }
        for (int k = 0; k < 4; k++) {
            int x = c + (int) Math.round(Math.cos(k * Math.PI / 2 + 0.6) * 7), z = c + (int) Math.round(Math.sin(k * Math.PI / 2 + 0.6) * 7);
            P.light[x][z] = L_LAMP;
        }
        // never leave the outer boundary open
        for (int k = 0; k < SIZE; k++) {
            seal(P, k, 0);
            seal(P, k, SIZE - 1);
            seal(P, 0, k);
            seal(P, SIZE - 1, k);
        }
        return P;
    }

    private static void seal(Plan P, int x, int z) {
        P.airTop[x][z] = P.floorTop[x][z];
        P.dAir[x][z] = P.dFloor[x][z] = P.dWater[x][z] = Integer.MIN_VALUE;
        P.water[x][z] = Integer.MIN_VALUE;
        P.light[x][z] = L_NONE;
    }

    /** Cheap deterministic wobble in [-1, 1] for organic edges. */
    private static double noise(int x, int z) {
        return Math.sin(x * 0.37 + z * 0.11) * 0.6 + Math.sin(z * 0.29 - x * 0.17) * 0.4;
    }

    private static boolean inHall(List<int[]> halls, int ai, int aj, int bi, int bj) {
        for (int[] h : halls)
            if (ai >= h[0] && ai <= h[2] && aj >= h[1] && aj <= h[3] && bi >= h[0] && bi <= h[2] && bj >= h[1] && bj <= h[3]) return true;
        return false;
    }

    private static boolean inHallCell(List<int[]> halls, int i, int j) {
        return inHall(halls, i, j, i, j);
    }

    /** An opening in a 7-block wall segment: a full-width gap or an arched doorway. */
    private static void opening(Plan P, RandomSource r, boolean vertical, int line, int start, int height, boolean hall) {
        int pw = P.walkway;
        if (hall || r.nextFloat() < 0.45f) {
            for (int k = 1; k < CELL; k++) {
                int x = vertical ? line : start + k, z = vertical ? start + k : line;
                P.airTop[x][z] = pw + height;
            }
            return;
        }
        // a round arch: 2 wide (two corner pieces) or 4 wide (base, haunch and top each side)
        int w = height >= 4 && r.nextBoolean() ? 4 : 2;
        int from = 1 + r.nextInt(CELL - w);
        Direction along = vertical ? Direction.SOUTH : Direction.EAST;
        int base = w == 4 ? Math.min(height - 2, 3) : Math.min(height - 1, 2);
        for (int k = from; k < from + w; k++) {
            int x = vertical ? line : start + k, z = vertical ? start + k : line;
            Direction f = k - from < w / 2 ? along : along.getOpposite();
            boolean outer = k == from || k == from + w - 1;
            if (w == 2) {
                P.airTop[x][z] = pw + base;
                P.arches.add(new int[]{x, pw + base + 1, z, ArchBlock.Shape.CORNER.ordinal(), f.ordinal(), pw + base});
            } else if (outer) {
                P.airTop[x][z] = pw + base;
                P.arches.add(new int[]{x, pw + base + 1, z, ArchBlock.Shape.BASE.ordinal(), f.ordinal(), pw + base});
                P.arches.add(new int[]{x, pw + base + 2, z, ArchBlock.Shape.HAUNCH.ordinal(), f.ordinal(), pw + base});
            } else {
                P.airTop[x][z] = pw + base + 1;
                P.arches.add(new int[]{x, pw + base + 2, z, ArchBlock.Shape.TOP.ordinal(), f.ordinal(), pw + base + 1});
            }
        }
    }

    private static void pillar(Plan P, double cx, double cz, double rad) {
        for (int x = (int) (cx - rad - 1); x <= cx + rad + 1; x++)
            for (int z = (int) (cz - rad - 1); z <= cz + rad + 1; z++)
                if (x > 0 && z > 0 && x < SIZE - 1 && z < SIZE - 1 && Math.hypot(x + 0.5 - cx, z + 0.5 - cz) <= rad)
                    P.airTop[x][z] = P.floorTop[x][z];
    }

    /**
     * The poolrooms' own fittings: stainless jet buttons on the walls beside pools (they do
     * nothing), now and then a water thermostat, and drain grates at the bottom of the
     * deeper pools.
     */
    private static void poolFixtures(ServerLevel level, Plan P, int flags) {
        java.util.Random r = new java.util.Random(((long) P.x0 << 32) ^ P.z0 ^ System.nanoTime());
        int pw = P.walkway, c = HALF;
        List<BlockPos> buttons = new ArrayList<>(), thermostats = new ArrayList<>(), drains = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 2; x < SIZE - 2; x++)
            for (int z = 2; z < SIZE - 2; z++) {
                if (Math.hypot(x - c, z - c) < HOLE_R + 4) continue;
                // drains: on the floor of pools at least two deep
                if (P.water[x][z] >= pw && P.floorTop[x][z] <= pw - 2 && r.nextInt(60) == 0) {
                    BlockPos at = new BlockPos(P.x0 + x, P.floorTop[x][z], P.z0 + z);
                    if (drains.stream().noneMatch(q -> q.distManhattan(at) < 10)) {
                        set(level, p.set(at), BackroomsMod.POOL_DRAIN.defaultBlockState(), flags);
                        drains.add(at);
                    }
                }
                // wall fixtures: from a dry bit of walkway, on a solid wall beside it
                boolean walk = P.floorTop[x][z] == pw && P.airTop[x][z] >= pw + 3 && P.water[x][z] < pw + 1 && !P.reserved[x][z];
                if (!walk) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (P.airTop[nx][nz] > P.floorTop[nx][nz]) continue;            // not a solid wall
                    BlockPos at = new BlockPos(P.x0 + x, pw + 2, P.z0 + z);
                    if (nearPool(P, x, z, 4) && r.nextInt(28) == 0 && buttons.stream().noneMatch(q -> q.distManhattan(at) < 8)) {
                        set(level, p.set(at), BackroomsMod.POOL_BUTTON.defaultBlockState().setValue(WallFixtureBlock.FACING, d.getOpposite()), flags);
                        buttons.add(at);
                    } else if (r.nextInt(700) == 0 && thermostats.stream().noneMatch(q -> q.distManhattan(at) < 40)) {
                        set(level, p.set(at), BackroomsMod.POOL_THERMOSTAT.defaultBlockState().setValue(WallFixtureBlock.FACING, d.getOpposite()), flags);
                        thermostats.add(at);
                    }
                    break;
                }
            }
    }

    private static boolean nearPool(Plan P, int x, int z, int r) {
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                int nx = x + dx, nz = z + dz;
                if (nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE) continue;
                if (P.water[nx][nz] >= P.walkway && P.floorTop[nx][nz] < P.walkway) return true;
            }
        return false;
    }

    private static int poolDepth(RandomSource r) {
        float f = r.nextFloat();
        return f < 0.15f ? 1 : f < 0.45f ? 2 : f < 0.7f ? 3 : f < 0.88f ? 4 : 5;
    }

    /** Shapes: 0 rounded rectangle, 1 oval, 2 capsule, 3 bean (two overlapping circles). */
    private static void pool(Plan P, RandomSource r, double cx, double cz, double rx, double rz, int shape, int depth) {
        int pw = P.walkway;
        double ox = (r.nextFloat() - 0.5) * rx, oz = (r.nextFloat() - 0.5) * rz;
        boolean any = false;
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++) {
                double u = (x - cx) / rx, v = (z - cz) / rz;
                boolean in = switch (shape) {
                    case 0 -> Math.pow(Math.abs(u), 4) + Math.pow(Math.abs(v), 4) < 1;
                    case 1 -> u * u + v * v < 1;
                    case 2 -> {
                        double cu = Math.max(-0.5, Math.min(0.5, u));
                        yield (u - cu) * (u - cu) * 4 + v * v < 1;
                    }
                    default -> Math.hypot(x - cx + ox * 0.5, z - cz + oz * 0.5) < Math.min(rx, rz)
                            || Math.hypot(x - cx - ox * 0.5, z - cz - oz * 0.5) < Math.min(rx, rz) * 0.8;
                };
                if (!in || P.reserved[x][z] || Math.hypot(x - HALF, z - HALF) <= STAIR_CLEAR + 1) continue;
                any = true;
                boolean solid = P.airTop[x][z] <= P.floorTop[x][z];   // a wall or pillar standing in the pool
                P.floorTop[x][z] = Math.min(P.floorTop[x][z], pw - depth);
                if (solid) P.airTop[x][z] = P.floorTop[x][z];          // stays solid right down to the pool floor
                else P.water[x][z] = Math.max(P.water[x][z], pw);
            }
        if (any) P.poolDepths.add(depth);
    }

    /** A straight barrel-vaulted tunnel: a canal down the middle, a dry walkway each side, arched openings out. */
    private static void tunnel(Plan P, RandomSource r) {
        int pw = P.walkway, c = HALF;
        boolean alongX = r.nextBoolean();
        int len = 24 + r.nextInt(33);
        int a0 = 4 + r.nextInt(SIZE - len - 8), axis = 6 + r.nextInt(SIZE - 12);
        for (int t = a0; t < a0 + len; t++)
            for (int d = -3; d <= 3; d++) {
                int x = alongX ? t : axis + d, z = alongX ? axis + d : t;
                if (x <= 0 || z <= 0 || x >= SIZE - 1 || z >= SIZE - 1) continue;
                if (Math.hypot(x - c, z - c) < STAIR_CLEAR + 2) continue;
                int ad = Math.abs(d);
                if (ad == 3) {
                    // round-topped openings out of the side, 2 wide
                    int m = (t - a0) % 8;
                    boolean arch = m == 3 || m == 4;
                    P.floorTop[x][z] = pw;
                    P.water[x][z] = Integer.MIN_VALUE;
                    P.airTop[x][z] = arch ? pw + 4 : pw;
                    if (arch) {
                        Direction along = alongX ? Direction.EAST : Direction.SOUTH;
                        Direction f = m == 3 ? along : along.getOpposite();
                        P.arches.add(new int[]{x, pw + 5, z, ArchBlock.Shape.CORNER.ordinal(), f.ordinal(), pw + 4});
                    }
                    continue;
                }
                boolean canal = ad <= 1;
                P.floorTop[x][z] = canal ? pw - 2 : pw;
                P.airTop[x][z] = pw + (ad <= 1 ? 6 : 5);
                P.water[x][z] = canal ? pw : Integer.MIN_VALUE;
                if (ad == 0 && (t - a0) % 8 == 0) P.light[x][z] = L_LAMP;
            }
    }

    private static boolean reservedIn(Plan P, int x0, int z0, int x1, int z1) {
        for (int x = Math.max(0, x0 - 1); x <= Math.min(SIZE - 1, x1 + 1); x++)
            for (int z = Math.max(0, z0 - 1); z <= Math.min(SIZE - 1, z1 + 1); z++)
                if (P.reserved[x][z]) return true;
        return false;
    }

    private static boolean open(Plan P, int x, int z) {
        return P.airTop[x][z] >= P.walkway + 3 && P.floorTop[x][z] == P.walkway && P.water[x][z] < P.walkway;
    }

    /** A sunken column of water: its floor `depth` down, surface flush with the walkway. */
    private static void sink(Plan P, int x, int z, int depth) {
        if (P.reserved[x][z] || P.airTop[x][z] <= P.floorTop[x][z]) return;   // stairwell approach, or solid
        P.floorTop[x][z] = Math.min(P.floorTop[x][z] == P.walkway ? P.walkway : P.floorTop[x][z], P.walkway - depth);
        P.water[x][z] = P.walkway;
    }

    // ------------------------------------------------------------------ big water features

    /** A lap pool filling a hall: shallow at one end, five deep at the other, dark lane lines on the floor. */
    private static void lapPool(Plan P, RandomSource r, int x0, int z0, int x1, int z1) {
        boolean alongX = x1 - x0 >= z1 - z0;
        int len = alongX ? x1 - x0 : z1 - z0, wid = alongX ? z1 - z0 : x1 - x0;
        if (len < 6 || wid < 4) return;
        boolean flip = r.nextBoolean();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                int t = alongX ? x - x0 : z - z0, w = alongX ? z - z0 : x - x0;
                if (flip) t = len - t;
                int depth = 1 + Math.round(4f * t / len);
                sink(P, x, z, depth);
                if (P.water[x][z] == P.walkway && w % 3 == 1 && w < wid && t > 1 && t < len - 1) P.lane[x][z] = true;
            }
        P.lapPools++;
        P.features.add(new int[]{F_LAP_POOL, (x0 + x1) / 2, (z0 + z1) / 2});
        P.poolDepths.add(5);
    }

    /**
     * A cascade: a raised basin held up by a tiled rim, spilling over a notch in its lip as a
     * little waterfall into a sunken pool beside it.
     */
    private static void cascade(Plan P, RandomSource r, int x0, int z0, int x1, int z1) {
        boolean alongX = x1 - x0 >= z1 - z0;
        int len = alongX ? x1 - x0 : z1 - z0, wid = alongX ? z1 - z0 : x1 - x0;
        if (len < 11 || wid < 5) { pool(P, r, (x0 + x1) / 2.0, (z0 + z1) / 2.0, (x1 - x0) / 2.0, (z1 - z0) / 2.0, 1, 3); return; }
        int pw = P.walkway, bw = 4 + r.nextInt(2);
        int a0 = alongX ? x0 : z0, b0 = (alongX ? z0 : x0) + 1, b1 = (alongX ? z1 : x1) - 1;
        java.util.function.BiFunction<Integer, Integer, int[]> at = (a, b) -> alongX ? new int[]{a, b} : new int[]{b, a};
        // the basin and its rim
        for (int a = a0; a <= a0 + bw + 1; a++)
            for (int b = b0 - 1; b <= b1 + 1; b++) {
                int[] q = at.apply(a, b);
                if (P.reserved[q[0]][q[1]]) return;
            }
        // clear any pillars out of the way (the hall is full height)
        for (int a = a0; a <= a0 + len; a++)
            for (int b = b0 - 1; b <= b1 + 1; b++) {
                int[] q = at.apply(a, b);
                if (P.airTop[q[0]][q[1]] < pw + 4) P.airTop[q[0]][q[1]] = P.ceiling - 1;
            }
        int mid = (b0 + b1) / 2;
        for (int a = a0; a <= a0 + bw + 1; a++)
            for (int b = b0 - 1; b <= b1 + 1; b++) {
                int[] q = at.apply(a, b);
                boolean rim = a == a0 || a == a0 + bw + 1 || b == b0 - 1 || b == b1 + 1;
                if (rim) {
                    boolean notch = a == a0 + bw + 1 && (b == mid || b == mid + 1);
                    P.floorTop[q[0]][q[1]] = notch ? pw + 1 : pw + 2;
                    P.water[q[0]][q[1]] = Integer.MIN_VALUE;
                } else {
                    P.floorTop[q[0]][q[1]] = pw - 1;
                    P.water[q[0]][q[1]] = pw + 2;
                    if (a == a0 + bw && (b == mid || b == mid + 1)) P.flows.add(new int[]{q[0], pw + 2, q[1]});
                }
            }
        // the pool it spills into
        for (int a = a0 + bw + 2; a <= a0 + len; a++)
            for (int b = b0 - 1; b <= b1 + 1; b++) {
                int[] q = at.apply(a, b);
                if (a == a0 + len || b == b0 - 1 || b == b1 + 1) continue;   // a walkway round it
                sink(P, q[0], q[1], 3);
            }
        // and keep it: nothing built later may fill in the pool the water falls into
        for (int a = a0; a <= a0 + len; a++)
            for (int b = b0 - 1; b <= b1 + 1; b++) {
                int[] q = at.apply(a, b);
                P.reserved[q[0]][q[1]] = true;
            }
        P.cascades++;
        int[] spill = at.apply(a0 + bw + 2, mid);
        P.features.add(new int[]{F_CASCADE, spill[0], spill[1]});
        P.poolDepths.add(3);
    }

    /** A round island in the middle of a hall, ringed by a moat, with a bridge out to it and a lamp over it. */
    private static void moat(Plan P, RandomSource r, int x0, int z0, int x1, int z1) {
        double cx = (x0 + x1) / 2.0, cz = (z0 + z1) / 2.0;
        double ri = 2.5 + r.nextInt(3), ro = Math.min(ri + 2 + r.nextInt(2), Math.min(x1 - x0, z1 - z0) / 2.0 - 1);
        if (ro - ri < 1.5) return;
        Direction bridge = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                if (Math.hypot(x + 0.5 - cx, z + 0.5 - cz) <= ro + 1 && P.airTop[x][z] < P.walkway + 4 && !P.reserved[x][z])
                    P.airTop[x][z] = P.ceiling - 1;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
                if (d < ri || d > ro) continue;
                double bx = (x + 0.5 - cx) * bridge.getStepX() + (z + 0.5 - cz) * bridge.getStepZ();
                double side = Math.abs((x + 0.5 - cx) * bridge.getStepZ() - (z + 0.5 - cz) * bridge.getStepX());
                if (bx > 0 && side < 1.0) continue;                       // the bridge stays floor
                sink(P, x, z, 2);
            }
        P.light[(int) cx][(int) cz] = L_LAMP;
        P.moats++;
        P.features.add(new int[]{F_MOAT, (int) cx, (int) cz});
        P.poolDepths.add(2);
    }

    /** A round pool with a thick round pillar standing in the middle of it. */
    private static void pillarPool(Plan P, RandomSource r, int x0, int z0, int x1, int z1) {
        double cx = (x0 + x1) / 2.0, cz = (z0 + z1) / 2.0, rad = Math.min(x1 - x0, z1 - z0) / 2.0;
        if (rad < 4) return;
        int depth = 2 + r.nextInt(3);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                if (Math.hypot(x + 0.5 - cx, z + 0.5 - cz) < rad) sink(P, x, z, depth);
        pillar(P, cx, cz, 1.4 + r.nextDouble() * 0.6);
        P.poolDepths.add(depth);
        P.features.add(new int[]{F_PILLAR_POOL, (int) cx, (int) cz});
    }

    /** A long straight canal, 2 deep, through culverts under the walls, with bridges now and then. */
    private static boolean canal(Plan P, RandomSource r) {
        int pw = P.walkway, c = HALF;
        boolean alongX = r.nextBoolean();
        int len = 40 + r.nextInt(70), w = r.nextBoolean() ? 2 : 3;
        int a0 = 3 + r.nextInt(SIZE - len - 6), b0 = 4 + r.nextInt(SIZE - 8 - w);
        int nextBridge = a0 + 8 + r.nextInt(10), dug = 0;
        for (int a = a0; a < a0 + len; a++) {
            boolean bridge = a == nextBridge;
            if (bridge) nextBridge += 12 + r.nextInt(8);
            for (int k = 0; k < w; k++) {
                int x = alongX ? a : b0 + k, z = alongX ? b0 + k : a;
                if (P.reserved[x][z] || Math.hypot(x - c, z - c) < STAIR_CLEAR + 3) continue;
                if (P.airTop[x][z] < pw + 3) P.airTop[x][z] = pw + 3;             // a culvert through a wall
                if (bridge) { P.floorTop[x][z] = pw; P.water[x][z] = Integer.MIN_VALUE; continue; }
                sink(P, x, z, 2);
                dug++;
            }
        }
        if (dug > 20) P.features.add(new int[]{F_CANAL, alongX ? a0 + len / 2 : b0, alongX ? b0 : a0 + len / 2});
        return dug > 20;
    }

    /**
     * Waterfalls: a spout in a wall high above a pool, pouring straight down into it. Only
     * where the wall is solid all round the spout, so the water can only go one way.
     */
    private static int waterfalls(Plan P, RandomSource r, int want) {
        int pw = P.walkway, made = 0;
        List<int[]> done = new ArrayList<>();
        for (int tries = 0; tries < 4000 && made < want; tries++) {
            int x = 2 + r.nextInt(SIZE - 4), z = 2 + r.nextInt(SIZE - 4);
            if (P.water[x][z] != pw || P.floorTop[x][z] >= pw || P.airTop[x][z] < pw + 5) continue;
            if (Math.hypot(x - HALF, z - HALF) < STAIR_CLEAR + 2) continue;
            final int fx = x, fz = z;
            if (done.stream().anyMatch(q -> Math.abs(q[0] - fx) + Math.abs(q[1] - fz) < 10)) continue;
            int y = Math.min(P.airTop[x][z] - 1, pw + 6);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ();
                if (nx <= 0 || nz <= 0 || nx >= SIZE - 1 || nz >= SIZE - 1) continue;
                if (solidAt(P, nx, nz, y) && solidAt(P, nx, nz, y + 1) && solidAt(P, nx, nz, y - 1)
                        && solidAt(P, nx + d.getStepX(), nz + d.getStepZ(), y)
                        && solidAt(P, nx + d.getClockWise().getStepX(), nz + d.getClockWise().getStepZ(), y)
                        && solidAt(P, nx + d.getCounterClockWise().getStepX(), nz + d.getCounterClockWise().getStepZ(), y)) {
                    P.sources.add(new int[]{nx, y, nz});
                    P.features.add(new int[]{F_WATERFALL, x, z});
                    done.add(new int[]{x, z});
                    made++;
                    break;
                }
            }
        }
        return made;
    }

    private static boolean solidAt(Plan P, int x, int z, int y) {
        if (x < 0 || z < 0 || x >= SIZE || z >= SIZE) return true;
        return y <= P.floorTop[x][z] || y > P.airTop[x][z];
    }

    // ------------------------------------------------------------------ the dark poolrooms (the lower level)

    /**
     * The dark poolrooms: one to three caverns in dark blue tile, fifteen blocks under the
     * white poolrooms, with round pillars and deep dark pools, lit only by a few dim blue
     * lamps. Each has a stairwell down from the white level (the tile turns dark blue on
     * the way down).
     */
    private static void darkLevel(Plan P, RandomSource r) {
        int dw = P.darkWalkway, c = HALF;
        int zones = 1 + r.nextInt(3), placed = 0;
        for (int tries = 0; placed < zones && tries < 60; tries++) {
            double cx = 24 + r.nextInt(SIZE - 48), cz = 24 + r.nextInt(SIZE - 48), rad = 13 + r.nextInt(9);
            if (Math.hypot(cx - c, cz - c) < rad + 14) continue;
            boolean clash = false;
            for (int x = (int) (cx - rad - 4); x <= cx + rad + 4 && !clash; x++)
                for (int z = (int) (cz - rad - 4); z <= cz + rad + 4 && !clash; z++)
                    if (x >= 0 && z >= 0 && x < SIZE && z < SIZE && P.dAir[x][z] > P.dFloor[x][z]) clash = true;
            if (clash) continue;
            for (int x = 1; x < SIZE - 1; x++)
                for (int z = 1; z < SIZE - 1; z++)
                    if (Math.hypot(x - cx, z - cz) < rad + noise(x, z) * 3) { P.dFloor[x][z] = dw; P.dAir[x][z] = dw + DARK_HEAD; }
            // round pillars
            for (int k = 0; k < (int) (rad * rad / 45); k++) {
                double px = cx + (r.nextDouble() * 2 - 1) * rad * 0.8, pz = cz + (r.nextDouble() * 2 - 1) * rad * 0.8;
                for (int x = (int) px - 2; x <= px + 2; x++)
                    for (int z = (int) pz - 2; z <= pz + 2; z++)
                        if (Math.hypot(x + 0.5 - px, z + 0.5 - pz) < 1.3 && P.dAir[x][z] > P.dFloor[x][z]) P.dAir[x][z] = P.dFloor[x][z];
            }
            // deep dark pools
            for (int k = 0; k < 1 + r.nextInt(3); k++) {
                double px = cx + (r.nextDouble() * 2 - 1) * rad * 0.5, pz = cz + (r.nextDouble() * 2 - 1) * rad * 0.5;
                double rx = 3 + r.nextInt(5), rz = 3 + r.nextInt(5);
                int depth = 2 + r.nextInt(4);
                for (int x = (int) (px - rx - 1); x <= px + rx + 1; x++)
                    for (int z = (int) (pz - rz - 1); z <= pz + rz + 1; z++) {
                        if (x <= 0 || z <= 0 || x >= SIZE - 1 || z >= SIZE - 1) continue;
                        double u = (x + 0.5 - px) / rx, v = (z + 0.5 - pz) / rz;
                        if (u * u + v * v >= 1 || P.dAir[x][z] <= P.dFloor[x][z]) continue;
                        P.dFloor[x][z] = Math.min(P.dFloor[x][z], dw - depth);
                        P.dWater[x][z] = dw;
                    }
            }
            // a few dim blue lamps
            for (int x = (int) (cx - rad); x <= cx + rad; x += 6)
                for (int z = (int) (cz - rad); z <= cz + rad; z += 6)
                    if (x > 0 && z > 0 && x < SIZE - 1 && z < SIZE - 1 && P.dAir[x][z] > P.dFloor[x][z] + 2 && r.nextFloat() < 0.6f)
                        P.darkLamps.add(new int[]{x, z});
            if (stairwell(P, r, cx, cz, rad)) placed++;
            else   // no way down to it: fill it back in
                for (int x = 1; x < SIZE - 1; x++)
                    for (int z = 1; z < SIZE - 1; z++)
                        if (Math.hypot(x - cx, z - cz) < rad + 4) P.dAir[x][z] = P.dFloor[x][z] = P.dWater[x][z] = Integer.MIN_VALUE;
            P.darkLamps.removeIf(l -> P.dAir[l[0]][l[1]] <= P.dFloor[l[0]][l[1]]);
        }
        P.darkZones = placed;
    }

    /**
     * A straight stairwell, two wide, from the white walkway down fifteen steps into a dark
     * cavern. Its top is an open stair pit in the white floor, kept dry and clear.
     */
    private static boolean stairwell(Plan P, RandomSource r, double cx, double cz, double rad) {
        int pw = P.walkway, steps = DARK_DROP;
        for (int attempt = 0; attempt < 40; attempt++) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            Direction side = dir.getClockWise();
            double ang = r.nextDouble() * Math.PI * 2;
            int ex = (int) (cx + Math.cos(ang) * rad * 0.45), ez = (int) (cz + Math.sin(ang) * rad * 0.45);
            int sx = ex - dir.getStepX() * (steps + 1), sz = ez - dir.getStepZ() * (steps + 1);
            boolean ok = true;
            for (int k = -2; k <= steps + 2 && ok; k++)
                for (int q = -1; q <= 2 && ok; q++) {
                    int x = sx + dir.getStepX() * k + side.getStepX() * q, z = sz + dir.getStepZ() * k + side.getStepZ() * q;
                    ok = x > 2 && z > 2 && x < SIZE - 3 && z < SIZE - 3 && Math.hypot(x - HALF, z - HALF) > STAIR_CLEAR + 3
                            && P.water[x][z] == Integer.MIN_VALUE;                // not across a pool, or where a spill lands
                    if (ok && k >= steps && q >= 0 && q <= 1) ok = P.dAir[x][z] >= P.dFloor[x][z] + 3 && P.dWater[x][z] == Integer.MIN_VALUE;
                }
            // past the dry top, the tunnel runs under the white level: no pool over it or beside it, or it drains down the stairs
            for (int k = 5; k <= steps + 1 && ok; k++)
                for (int q = -2; q <= 3 && ok; q++) {
                    int x = sx + dir.getStepX() * k + side.getStepX() * q, z = sz + dir.getStepZ() * k + side.getStepZ() * q;
                    ok = x >= 0 && z >= 0 && x < SIZE && z < SIZE && P.water[x][z] == Integer.MIN_VALUE;
                }
            if (!ok) continue;
            // the approach and the open top of the stairwell: dry floor with headroom, kept that way
            for (int k = -2; k <= 9; k++)
                for (int q = -1; q <= 2; q++) {
                    int x = sx + dir.getStepX() * k + side.getStepX() * q, z = sz + dir.getStepZ() * k + side.getStepZ() * q;
                    P.reserved[x][z] = true;
                    if (k <= 4) {
                        P.floorTop[x][z] = pw;
                        P.water[x][z] = Integer.MIN_VALUE;
                        P.airTop[x][z] = Math.max(P.airTop[x][z], pw + 4);
                    }
                }
            for (int k = 1; k <= steps; k++)
                for (int q = 0; q <= 1; q++) {
                    int x = sx + dir.getStepX() * k + side.getStepX() * q, z = sz + dir.getStepZ() * k + side.getStepZ() * q;
                    int y = pw - k + 1;                                         // the top step level with the walkway, so it climbs out
                    P.carves.add(new int[]{x, z, y + 1, y + 4});
                    P.stairs.add(new int[]{x, y, z, dir.getOpposite().ordinal(), 1});
                }
            P.stairwells++;
            P.features.add(new int[]{F_STAIRWELL, sx, sz});
            return true;
        }
        return false;
    }

    /**
     * The deepest white pools reach down as far as the dark level's ceiling: over a cavern, or
     * right beside one, their floor is kept above it, or the pool runs out into the dark rooms.
     */
    private static void keepPoolFloors(Plan P) {
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++)
                if (P.water[x][z] != Integer.MIN_VALUE && P.floorTop[x][z] <= cavernTop(P, x, z)) {
                    P.floorTop[x][z] = cavernTop(P, x, z) + 1;
                    P.kept++;
                }
    }

    /** The highest block of open cavern under this column or the eight round it. */
    private static int cavernTop(Plan P, int x, int z) {
        int top = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (P.dAir[x + dx][z + dz] > P.dFloor[x + dx][z + dz]) top = Math.max(top, P.dAir[x + dx][z + dz]);
        return top;
    }

    /** Water columns of the white level whose floor or side is open to a cavern (should be none). */
    public static int leaks(Plan P) {
        int n = 0;
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++)
                if (P.water[x][z] > P.floorTop[x][z] && P.floorTop[x][z] <= cavernTop(P, x, z)) n++;
        return n;
    }

    /** Drains: where a white pool lies over a dark one, a shaft in its floor pours a waterfall down into it. */
    private static void drains(Plan P, RandomSource r) {
        for (int x = 3; x < SIZE - 3; x++)
            for (int z = 3; z < SIZE - 3; z++) {
                if (P.dWater[x][z] == Integer.MIN_VALUE || P.water[x][z] != P.walkway || P.floorTop[x][z] >= P.walkway) continue;
                if (P.reserved[x][z] || r.nextInt(6) != 0) continue;
                boolean pool = true;                            // only over the middle of a dark pool, so the water lands in it
                for (int dx = -2; dx <= 2 && pool; dx++)
                    for (int dz = -2; dz <= 2 && pool; dz++) pool = P.dWater[x + dx][z + dz] != Integer.MIN_VALUE;
                if (!pool) continue;
                final int fx = x, fz = z;
                if (P.carves.stream().anyMatch(cv -> cv.length == 5 && Math.abs(cv[0] - fx) + Math.abs(cv[1] - fz) < 12)) continue;
                P.carves.add(new int[]{x, z, P.dAir[x][z] + 1, P.floorTop[x][z], 1});
                P.flows.add(new int[]{x, P.floorTop[x][z] + 1, z});
                P.features.add(new int[]{F_DRAIN, x, z});
                P.drains++;
            }
        // where no white pool lies over a dark one, make a small one there to drain
        if (P.drains == 0)
            for (int x = 3; x < SIZE - 3 && P.drains == 0; x++)
                for (int z = 3; z < SIZE - 3 && P.drains == 0; z++) {
                    if (P.dWater[x][z] == Integer.MIN_VALUE || !open(P, x, z) || P.reserved[x][z]) continue;
                    boolean room = true;
                    for (int dx = -2; dx <= 2 && room; dx++)
                        for (int dz = -2; dz <= 2 && room; dz++) room = open(P, x + dx, z + dz) && !P.reserved[x + dx][z + dz];
                    if (!room) continue;
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) sink(P, x + dx, z + dz, 2);
                    P.carves.add(new int[]{x, z, P.dAir[x][z] + 1, P.floorTop[x][z], 1});
                    P.flows.add(new int[]{x, P.floorTop[x][z] + 1, z});
                    P.features.add(new int[]{F_DRAIN, x, z});
                    P.drains++;
                }
    }

    /** The hole and the stairs go round the column in a square, 9 x 9 (the column's 3 x 3 in the middle). */
    public static final int HOLE_HALF = 4;

    /** In the hole: within the 9 x 9 square round the column, but not the column itself. */
    static boolean inHole(int x, int z, int c) {
        int m = Math.max(Math.abs(x - c), Math.abs(z - c));
        return m <= HOLE_HALF && m > 1;
    }

    /**
     * The staircase down from the hole: a square spiral round the column, three blocks wide, a
     * full turn. The top landing (a corner) is flush with the backrooms floor; from each landing
     * a straight flight of three steps goes down one side to a landing at the next corner (the
     * flight's top step level with the landing above, so it walks both ways), and so on round
     * all four sides to a bottom landing level with the walkway, under the top one, with a
     * tiled path from it across the pool round the column's foot to dry floor. Every stair in a
     * flight faces up it. Landings and the path are tile ({@link Plan#stairs} entries with facing -1).
     */
    private static void spiral(Plan P, RandomSource r, int c) {
        int top = P.backroomsFloor, pw = P.walkway;
        int[][] corners = {{1, -1}, {1, 1}, {-1, 1}, {-1, -1}};   // (sign x, sign z): NE, SE, SW, NW
        int start = r.nextInt(4), turn = r.nextBoolean() ? 1 : 3;
        int y = top, q = 0;
        int[] cn = corners[start];
        while (true) {
            cn = corners[(start + q * turn) % 4];
            for (int i = 2; i <= 4; i++)                            // the landing, 3 x 3
                for (int j = 2; j <= 4; j++) P.stairs.add(new int[]{c + cn[0] * i, y, c + cn[1] * j, -1});
            if (y <= pw) break;
            int[] nx = corners[(start + (q + 1) * turn) % 4];
            boolean alongZ = cn[0] == nx[0];                        // the flight runs along z (an east or west side), or along x
            Direction down = alongZ ? (nx[1] > cn[1] ? Direction.SOUTH : Direction.NORTH) : (nx[0] > cn[0] ? Direction.EAST : Direction.WEST);
            Direction up = down.getOpposite();
            int steps = Math.min(3, y - pw);
            for (int k = 0; k < steps; k++) {
                int a = (down == Direction.SOUTH || down == Direction.EAST) ? -1 + k : 1 - k;   // across the side's middle, going down
                for (int w = 2; w <= 4; w++) {
                    int x = alongZ ? c + cn[0] * w : c + a, z = alongZ ? c + a : c + cn[1] * w;
                    P.stairs.add(new int[]{x, y - k, z, up.ordinal()});
                }
            }
            y -= steps;
            q++;
        }
        // the bottom landing is level with the walkway: a path from it across the pool to dry floor
        int ox = cn[0], oz = cn[1];
        for (int d = 5; d <= STAIR_CLEAR; d++) {
            boolean dry = false;
            for (int w = 2; w <= 3; w++) {
                int x = c + ox * d, z = c + oz * w;
                if (P.floorTop[x][z] >= pw && P.water[x][z] == Integer.MIN_VALUE) { dry = true; continue; }
                P.stairs.add(new int[]{x, pw, z, -1});
            }
            if (dry) break;
        }
        P.features.add(new int[]{F_SPIRAL_FOOT, c + ox * 3, c + oz * 3});
    }

    // ------------------------------------------------------------------ placing

    private static void place(ServerLevel level, Plan P) {
        int flags = Block.UPDATE_CLIENTS;
        BlockState tile = BackroomsMod.POOL_TILE.defaultBlockState(), dark = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockState panel = BackroomsMod.POOL_LIGHT.defaultBlockState(), lamp = BackroomsMod.POOL_LAMP.defaultBlockState();
        BlockState darkLamp = BackroomsMod.DARK_POOL_LAMP.defaultBlockState();
        int bottom = P.darkLevel ? P.darkWalkway - 8 : P.walkway - 10, sealTop = P.backroomsFloor - 1;
        int blueBelow = P.walkway - 7;                       // the lower level, and the rock round it, is dark blue
        int c = HALF;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        // running water (waterfalls, spills, drains) must have a clear way down: no glow near it
        boolean[][] running = new boolean[SIZE][SIZE];
        for (List<int[]> list : List.of(P.sources, P.flows))
            for (int[] w : list)
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++) {
                        int x = w[0] + dx, z = w[2] + dz;
                        if (x >= 0 && z >= 0 && x < SIZE && z < SIZE) running[x][z] = true;
                    }
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                int ft = P.floorTop[x][z], at = P.airTop[x][z], wt = P.water[x][z];
                int dft = P.dFloor[x][z], dat = P.dAir[x][z], dwt = P.dWater[x][z];
                boolean darkRoom = dat > dft;
                double dc = Math.hypot(x - c, z - c);
                boolean hole = inHole(x, z, c);
                for (int y = bottom; y <= sealTop; y++) {
                    BlockState t = y <= blueBelow ? dark : tile;
                    BlockState s;
                    if (darkRoom && y > dft && y <= dat) s = y <= dwt ? water : air;
                    else if (y <= ft) s = y == ft && P.lane[x][z] ? dark : t;
                    else if (y <= at) s = y <= wt ? water : air;
                    else s = hole ? air : t;
                    set(level, p.set(P.x0 + x, y, P.z0 + z), s, flags);
                }
                if (hole) set(level, p.set(P.x0 + x, P.backroomsFloor, P.z0 + z), air, flags);
                // the dark level was nearly black: light it from below, glowing tiles in its pool floors and here and there in its walkways
                if (darkRoom && (dwt > dft && Math.floorMod(x * 3 + z, 4) == 0 || dwt <= dft && Math.floorMod(x, 9) == 4 && Math.floorMod(z, 9) == 4))
                    set(level, p.set(P.x0 + x, dft, P.z0 + z), net.lal.backrooms.pools.PoolBlocks.BLUE_GLOW.defaultBlockState(), flags);
                int l = P.light[x][z];
                if (l == L_PANEL && !hole && at < P.ceiling) set(level, p.set(P.x0 + x, at + 1, P.z0 + z), panel, flags);
                if ((l == L_LAMP || l == L_DARK_LAMP) && at > wt && at > ft + 2)
                    set(level, p.set(P.x0 + x, at, P.z0 + z), l == L_LAMP ? lamp : darkLamp, flags);
                if (l == L_STRIP && at > wt && at > ft + 2 && !hole)
                    set(level, p.set(P.x0 + x, at, P.z0 + z), BackroomsMod.POOL_STRIP_LIGHT.defaultBlockState(), flags);
                // the tall halls' ceiling lights are too far up to light the floor: carry their glow
                // down with an unseen light a few blocks above the floor (or the water) under each
                int surface = Math.max(ft, wt), gy = surface + GLOW_UP;
                boolean ceilingLit = l == L_PANEL ? !hole && at < P.ceiling : l != L_NONE && at > wt && at > ft + 2 && !(l == L_STRIP && hole);
                if (ceilingLit && l != L_DARK_LAMP && at - surface > GLOW_UP + 1 && !hole && !running[x][z])
                    set(level, p.set(P.x0 + x, gy, P.z0 + z), BackroomsMod.POOL_GLOW.defaultBlockState(), flags);
            }

        // round arches, where the opening under them survived the rest of the plan
        for (int[] a : P.arches) {
            if (P.airTop[a[0]][a[2]] != a[5] || P.water[a[0]][a[2]] >= a[1] || Math.hypot(a[0] - c, a[2] - c) <= HOLE_R + 1) continue;
            Block mat = BackroomsMod.POOL_TILE;
            set(level, p.set(P.x0 + a[0], a[1], P.z0 + a[2]), BackroomsMod.arch(mat, ArchBlock.Shape.values()[a[3]]).defaultBlockState()
                    .setValue(ArchBlock.FACING, Direction.values()[a[4]]), flags);
        }

        // the stairwells and drain shafts, the dark level's lamps, and the waterfall spouts
        for (int[] cv : P.carves)
            for (int y = cv[2]; y <= cv[3]; y++) set(level, p.set(P.x0 + cv[0], y, P.z0 + cv[1]), air, flags);
        for (int[] l : P.darkLamps)
            set(level, p.set(P.x0 + l[0], P.dAir[l[0]][l[1]], P.z0 + l[1]), darkLamp, flags);
        for (int[] w : P.sources) set(level, p.set(P.x0 + w[0], w[1], P.z0 + w[2]), water, flags);
        for (int[] f : P.floorLights)
            set(level, p.set(P.x0 + f[0], P.walkway, P.z0 + f[1]), BackroomsMod.POOL_FLOOR_LIGHT.defaultBlockState(), flags);
        for (int[] f : P.wallLights)
            set(level, p.set(P.x0 + f[0], P.walkway - 1, P.z0 + f[1]), BackroomsMod.POOL_WALL_LIGHT.defaultBlockState(), flags);

        poolFixtures(level, P, flags);

        // the opening up into the backrooms: clear the walls around it, and run the column up to its ceiling
        for (int x = c - 6; x <= c + 6; x++)
            for (int z = c - 6; z <= c + 6; z++) {
                double dc = Math.hypot(x - c, z - c);
                for (int y = P.backroomsFloor + 1; y <= P.backroomsFloor + BackroomsGenerator.TALL; y++) {
                    p.set(P.x0 + x, y, P.z0 + z);
                    BlockState s = level.getBlockState(p);
                    if (dc <= COLUMN_R) {
                        if (s.isAir() || BackroomsMod.isWallpaper(s) || s.is(BackroomsMod.POOLROOMS_GENERATOR)) set(level, p, tile, flags);
                        else break;                                            // reached the ceiling
                    } else if (dc <= HOLE_R + 1.5 && y <= P.backroomsFloor + 4 && (BackroomsMod.isWallpaper(s) || BackroomsMod.isArch(s))) {
                        set(level, p, air, flags);
                    }
                }
            }
        // outlets, switches and thermostats whose wall was just cleared away
        for (int x = c - 8; x <= c + 8; x++)
            for (int z = c - 8; z <= c + 8; z++)
                for (int dy = 1; dy <= 2; dy++) {
                    p.set(P.x0 + x, P.backroomsFloor + dy, P.z0 + z);
                    BlockState s = level.getBlockState(p);
                    if (WallFixtureBlock.isFixture(s) && (Math.hypot(x - c, z - c) <= HOLE_R + 1.5 || !s.canSurvive(level, p))) set(level, p, air, flags);
                }
        for (int[] s : P.stairs) {
            p.set(P.x0 + s[0], s[1], P.z0 + s[2]);
            if (s[3] < 0) {                                                       // a landing, or the path off the bottom one
                set(level, p, tile, flags);
                continue;
            }
            boolean wet = s.length == 4 && s[1] <= P.water[s[0]][s[2]];   // only the spiral's steps stand in water
            set(level, p, BackroomsMod.POOL_TILE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.values()[s[3]])
                    .setValue(BlockStateProperties.WATERLOGGED, wet), flags);
        }
        // set the waterfalls, spills and drains running (everything else is still water, held in)
        for (List<int[]> list : List.of(P.sources, P.flows))
            for (int[] w : list) level.scheduleTick(new BlockPos(P.x0 + w[0], w[1], P.z0 + w[2]), net.minecraft.world.level.material.Fluids.WATER, 2);
        // the deep drain: at the bottom of the deepest pool, the way down to the real poolrooms
        int bx = -1, bz = -1, bd = 2;
        for (int x = 2; x < SIZE - 2; x++)
            for (int z = 2; z < SIZE - 2; z++) {
                if (P.water[x][z] == Integer.MIN_VALUE || P.reserved[x][z] || P.dark[x][z]) continue;
                int d = P.water[x][z] - P.floorTop[x][z];
                if (d > bd || d == bd && bx >= 0 && Math.abs(x - c) + Math.abs(z - c) < Math.abs(bx - c) + Math.abs(bz - c)) { bd = d; bx = x; bz = z; }
            }
        if (bx >= 0) {
            // a doorway of soft light in a tiled frame, standing on the pool floor (two blocks high, one wide), facing along the pool
            int fy = P.floorTop[bx][bz];
            P.deepDrain = new BlockPos(P.x0 + bx, fy, P.z0 + bz);
            for (int dx = -1; dx <= 1; dx += 2) {                                          // the two posts: down to the floor under them, up past the top of the door
                int px = bx + dx, low = Math.max(fy - 8, Math.min(fy, P.floorTop[px][bz]));
                for (int y = low; y <= fy + 3; y++) level.setBlock(new BlockPos(P.x0 + px, y, P.z0 + bz), BackroomsMod.POOL_TILE.defaultBlockState(), flags);
            }
            level.setBlock(P.deepDrain.above(3), BackroomsMod.POOL_TILE.defaultBlockState(), flags);
            for (int y = 1; y <= 2; y++)
                level.setBlock(P.deepDrain.above(y), net.lal.backrooms.pools.PoolBlocks.DEEP_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH), flags);
        }
        resendLight(level, P);
    }

    /**
     * The poolrooms are dug out under chunks players already have, and the light worked out on the
     * server for the new rooms never reached them: everything stayed black on screen. Once the
     * light engine has caught up with each chunk, send the chunk again, light and all.
     */
    private static void resendLight(ServerLevel level, Plan P) {
        var chunks = level.getChunkSource();
        var light = chunks.getLightEngine();
        for (int cx = (P.x0 - 1) >> 4; cx <= (P.x0 + SIZE) >> 4; cx++)
            for (int cz = (P.z0 - 1) >> 4; cz <= (P.z0 + SIZE) >> 4; cz++) {
                final int fx = cx, fz = cz;
                light.waitForPendingTasks(cx, cz).thenRunAsync(() -> {
                    var pos = new net.minecraft.world.level.ChunkPos(fx, fz);
                    var players = chunks.chunkMap.getPlayers(pos, false);
                    var chunk = chunks.getChunkNow(fx, fz);
                    if (players.isEmpty() || chunk == null) return;
                    var packet = new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(chunk, chunks.getLightEngine(), null, null);
                    for (var pl : players) pl.connection.send(packet);
                }, level.getServer());
            }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, flags);
    }
}
