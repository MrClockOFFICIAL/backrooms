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
 * six deep), shallowly flooded areas, round pillars, barrel-vaulted tunnels with arched
 * side openings, hanging globe lamps and ceiling lights, and a few small "dark poolrooms"
 * in dark blue tile with deeper water and only a couple of dim blue lamps. Every one is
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
    private static final double COLUMN_R = 1.6, RING_IN = 2.0, RING_OUT = 3.7, HOLE_R = 4.6;

    public static final int L_NONE = 0, L_PANEL = 1, L_LAMP = 2, L_DARK_LAMP = 3;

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
        public int x0, z0, walkway, ceiling, backroomsFloor, darkZones, tunnels, halls;
        public BlockPos centre;

        public BlockPos world(int x, int y, int z) {
            return new BlockPos(x0 + x, y, z0 + z);
        }
    }

    private PoolroomsGenerator() {}

    /** The floor Y of the backrooms section the position stands in, or null if it isn't standing in one. */
    public static Integer backroomsFloorUnder(ServerLevel level, BlockPos pos) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        Integer f = tiles.floorY(Math.floorDiv(pos.getX(), BackroomsGenerator.TILE), Math.floorDiv(pos.getZ(), BackroomsGenerator.TILE));
        if (f == null || pos.getY() < f + 1 || pos.getY() > f + 3) return null;
        return f;
    }

    /** The deepest poolrooms block must still be inside the world. */
    public static boolean roomBelow(ServerLevel level, int backroomsFloor) {
        return backroomsFloor - DROP - 10 > level.getMinY();
    }

    /** Plans and builds poolrooms under {@code pos} (on a backrooms floor). Null if it isn't on one, or there's no room. */
    public static Plan generate(ServerLevel level, BlockPos pos, RandomSource r) {
        Integer floor = backroomsFloorUnder(level, pos);
        if (floor == null || !roomBelow(level, floor)) return null;
        Plan P = plan(r, floor);
        P.x0 = pos.getX() - HALF;
        P.z0 = pos.getZ() - HALF;
        P.centre = pos;
        place(level, P);
        return P;
    }

    // ------------------------------------------------------------------ planning

    public static Plan plan(RandomSource r, int backroomsFloor) {
        Plan P = new Plan();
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

        // ---- vaulted tunnels with arched side openings
        int tunnels = 1 + r.nextInt(3);
        for (int k = 0; k < tunnels; k++) tunnel(P, r);
        P.tunnels = tunnels;

        // ---- pools: different shapes and depths; most halls get one
        for (int[] hall : halls)
            if (r.nextFloat() < 0.75f) {
                int x0 = hall[0] * CELL + 2, z0 = hall[1] * CELL + 2, x1 = (hall[2] + 1) * CELL - 2, z1 = (hall[3] + 1) * CELL - 2;
                pool(P, r, (x0 + x1) / 2.0, (z0 + z1) / 2.0, (x1 - x0) / 2.0, (z1 - z0) / 2.0, r.nextInt(4), poolDepth(r));
            }
        for (int k = 0; k < 5 + r.nextInt(6); k++)
            pool(P, r, 8 + r.nextInt(SIZE - 16), 8 + r.nextInt(SIZE - 16), 3 + r.nextInt(12), 3 + r.nextInt(8), r.nextInt(4), poolDepth(r));

        // ---- shallow flooding
        for (int k = 0; k < 2 + r.nextInt(3); k++) {
            double cx = 10 + r.nextInt(SIZE - 20), cz = 10 + r.nextInt(SIZE - 20), rad = 6 + r.nextInt(9);
            for (int x = 0; x < SIZE; x++)
                for (int z = 0; z < SIZE; z++)
                    if (Math.hypot(x - cx, z - cz) < rad + noise(x, z) * 2 && P.airTop[x][z] > P.floorTop[x][z])
                        P.water[x][z] = Math.max(P.water[x][z], pw + 1);
        }

        // ---- the staircase hall: open, full height, a round pool around the column's foot
        int c = HALF;
        for (int x = c - STAIR_CLEAR; x <= c + STAIR_CLEAR; x++)
            for (int z = c - STAIR_CLEAR; z <= c + STAIR_CLEAR; z++) {
                double d = Math.hypot(x - c, z - c);
                if (d > STAIR_CLEAR) continue;
                P.airTop[x][z] = ct - 1;
                if (d <= 7.5) {
                    P.floorTop[x][z] = Math.min(P.floorTop[x][z], pw - 2);
                    P.water[x][z] = Math.max(P.water[x][z], pw);
                }
            }
        for (int x = c - 2; x <= c + 2; x++)
            for (int z = c - 2; z <= c + 2; z++)
                if (Math.hypot(x - c, z - c) <= COLUMN_R) P.airTop[x][z] = P.floorTop[x][z];
        spiral(P, r, c);

        // ---- dark poolrooms: small dark-blue patches with deeper water and dim blue light
        int darkZones = 1 + r.nextInt(3), placed = 0;
        for (int tries = 0; placed < darkZones && tries < 50; tries++) {
            double cx = 12 + r.nextInt(SIZE - 24), cz = 12 + r.nextInt(SIZE - 24), rad = 9 + r.nextInt(8);
            if (Math.hypot(cx - c, cz - c) < rad + STAIR_CLEAR + 3) continue;
            placed++;
            for (int x = 0; x < SIZE; x++)
                for (int z = 0; z < SIZE; z++) {
                    if (Math.hypot(x - cx, z - cz) > rad + noise(x, z) * 3) continue;
                    P.dark[x][z] = true;
                    if (P.water[x][z] != Integer.MIN_VALUE && P.water[x][z] <= pw) P.floorTop[x][z] -= 2;   // deeper
                    else if (P.airTop[x][z] > P.floorTop[x][z] && r.nextFloat() < 0.5f) P.water[x][z] = Math.max(P.water[x][z], pw + 1);
                }
        }
        P.darkZones = placed;

        // ---- lights
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++) {
                int x = i * CELL + 4, z = j * CELL + 4;
                if (P.airTop[x][z] <= P.floorTop[x][z] + 2) {         // a pillar or wall: shift to the side
                    x += 2;
                    if (P.airTop[x][z] <= P.floorTop[x][z] + 2) continue;
                }
                if (P.dark[x][z]) {
                    if (r.nextFloat() < 0.22f) P.light[x][z] = L_DARK_LAMP;
                } else if (P.airTop[x][z] - pw >= 6 && r.nextFloat() < 0.85f) P.light[x][z] = L_LAMP;
                else P.light[x][z] = L_PANEL;
            }
        // a grid of flush ceiling panels everywhere outside the dark poolrooms: bright, even, white light
        for (int x = 2; x < SIZE - 2; x += 4)
            for (int z = 2; z < SIZE - 2; z += 4)
                if (!P.dark[x][z] && P.light[x][z] == L_NONE && P.airTop[x][z] > P.floorTop[x][z] + 2 && r.nextFloat() < 0.8f)
                    P.light[x][z] = L_PANEL;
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
                boolean walk = P.floorTop[x][z] == pw && P.airTop[x][z] >= pw + 3 && P.water[x][z] < pw + 1;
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
        return f < 0.15f ? 1 : f < 0.45f ? 2 : f < 0.7f ? 3 : f < 0.85f ? 4 : f < 0.95f ? 5 : 6;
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
                if (!in) continue;
                any = true;
                boolean solid = P.airTop[x][z] <= P.floorTop[x][z];   // a wall or pillar standing in the pool
                P.floorTop[x][z] = Math.min(P.floorTop[x][z], pw - depth);
                if (solid) P.airTop[x][z] = P.floorTop[x][z];          // stays solid right down to the pool floor
                else P.water[x][z] = Math.max(P.water[x][z], pw);
            }
        if (any) P.poolDepths.add(depth);
    }

    /** A straight barrel-vaulted tunnel, 5 wide, with arched openings in its sides. */
    private static void tunnel(Plan P, RandomSource r) {
        int pw = P.walkway, c = HALF;
        boolean alongX = r.nextBoolean();
        int len = 24 + r.nextInt(33);
        int a0 = 4 + r.nextInt(SIZE - len - 8), axis = 6 + r.nextInt(SIZE - 12);
        int mode = r.nextInt(10);                                 // 0-5 flooded, 6-8 a channel, 9 dry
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
                    P.airTop[x][z] = arch ? pw + 4 : pw;
                    if (arch) {
                        Direction along = alongX ? Direction.EAST : Direction.SOUTH;
                        Direction f = m == 3 ? along : along.getOpposite();
                        P.arches.add(new int[]{x, pw + 5, z, ArchBlock.Shape.CORNER.ordinal(), f.ordinal(), pw + 4});
                    }
                    continue;
                }
                P.floorTop[x][z] = mode >= 6 && mode <= 8 && ad <= 1 ? pw - 2 : pw;
                P.airTop[x][z] = pw + (ad <= 1 ? 6 : 5);
                if (mode <= 5) P.water[x][z] = pw + 1;
                else if (mode <= 8 && ad <= 1) P.water[x][z] = pw;
                if (ad == 0 && (t - a0) % 8 == 0) P.light[x][z] = L_LAMP;
            }
    }

    /** Steps winding down around the column, from the backrooms floor into the pool. */
    private static void spiral(Plan P, RandomSource r, int c) {
        int top = P.backroomsFloor, bottom = P.walkway - 1;
        int steps = top - bottom + 1;                            // 14
        int perTurn = 16;
        double a0 = r.nextDouble() * Math.PI * 2;
        for (int x = c - 4; x <= c + 4; x++)
            for (int z = c - 4; z <= c + 4; z++) {
                double dx = x - c, dz = z - c, d = Math.hypot(dx, dz);
                if (d < RING_IN || d > RING_OUT) continue;
                double a = Math.atan2(dz, dx);
                double frac = ((a - a0) % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI) / (2 * Math.PI);
                int k = (int) (frac * perTurn);
                if (k >= steps) continue;
                // up the stairs = against the direction of travel (decreasing angle)
                double tx = Math.sin(a), tz = -Math.cos(a);
                Direction facing = Math.abs(tx) > Math.abs(tz) ? (tx > 0 ? Direction.EAST : Direction.WEST)
                        : (tz > 0 ? Direction.SOUTH : Direction.NORTH);
                P.stairs.add(new int[]{x, top - k, z, facing.ordinal()});
            }
    }

    // ------------------------------------------------------------------ placing

    private static void place(ServerLevel level, Plan P) {
        int flags = Block.UPDATE_CLIENTS;
        BlockState tile = BackroomsMod.POOL_TILE.defaultBlockState(), dark = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockState panel = BackroomsMod.POOL_LIGHT.defaultBlockState(), lamp = BackroomsMod.POOL_LAMP.defaultBlockState();
        BlockState darkLamp = BackroomsMod.DARK_POOL_LAMP.defaultBlockState();
        int bottom = P.walkway - 10, sealTop = P.backroomsFloor - 1;
        int c = HALF;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                BlockState t = P.dark[x][z] ? dark : tile;
                int ft = P.floorTop[x][z], at = P.airTop[x][z], wt = P.water[x][z];
                double dc = Math.hypot(x - c, z - c);
                boolean hole = dc <= HOLE_R && dc > COLUMN_R;
                for (int y = bottom; y <= sealTop; y++) {
                    BlockState s;
                    if (y <= ft) s = t;
                    else if (y <= at) s = y <= wt ? water : air;
                    else s = hole ? air : t;
                    set(level, p.set(P.x0 + x, y, P.z0 + z), s, flags);
                }
                if (hole) set(level, p.set(P.x0 + x, P.backroomsFloor, P.z0 + z), air, flags);
                int l = P.light[x][z];
                if (l == L_PANEL && !hole && at < P.ceiling) set(level, p.set(P.x0 + x, at + 1, P.z0 + z), panel, flags);
                if ((l == L_LAMP || l == L_DARK_LAMP) && at > wt && at > ft + 2)
                    set(level, p.set(P.x0 + x, at, P.z0 + z), l == L_LAMP ? lamp : darkLamp, flags);
            }

        // round arches, where the opening under them survived the rest of the plan
        for (int[] a : P.arches) {
            if (P.airTop[a[0]][a[2]] != a[5] || P.water[a[0]][a[2]] >= a[1] || Math.hypot(a[0] - c, a[2] - c) <= HOLE_R + 1) continue;
            Block mat = P.dark[a[0]][a[2]] ? BackroomsMod.DARK_POOL_TILE : BackroomsMod.POOL_TILE;
            set(level, p.set(P.x0 + a[0], a[1], P.z0 + a[2]), BackroomsMod.arch(mat, ArchBlock.Shape.values()[a[3]]).defaultBlockState()
                    .setValue(ArchBlock.FACING, Direction.values()[a[4]]), flags);
        }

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
            boolean wet = s[1] <= P.water[s[0]][s[2]];
            set(level, p, BackroomsMod.POOL_TILE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.values()[s[3]])
                    .setValue(BlockStateProperties.WATERLOGGED, wet), flags);
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, flags);
    }
}
