package net.lal.backrooms.collective;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.camp.CampGear;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Builds The Collective, a 32 x 32 cell at a time (all three strata at once), each the same for everyone (it all comes from the
 * world's seed). Cells group into sectors of 8 x 8 (256 blocks), each one style: bulb corridors, dark service passages, the
 * institutional wing, the ward corridors, the pillar hall, the column cistern, mine tunnels, the void, or the plaza (corridors
 * with an open plaza above). Every cell has doorways at fixed places on its edges that its neighbours agree on, and a corridor
 * from each to the middle, so everything joins up; whatever's left cut off gets a passage knocked through.
 */
public final class CollectiveBuilder {
    public static final int CELL = 32, SECTOR = 8, UNDER = 34, MAIN = 60, UPPER = 84;
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public enum Style { BULBS, DARK, INSTITUTION, WARD, PILLAR_HALL, CISTERN, MINE, VOID, PLAZA }

    public enum Landmark { NONE, HALL_OF_DOORS, CYLINDER_PLAZA, ENDLESS_HALL }

    // ---------------------------------------------------------------- deciding things (pure functions of the seed and place)

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static long hash(long seed, long a, long b, long c) {
        return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L)));
    }

    static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    static Style rawStyle(long seed, int sx, int sz, int salt) {
        CollectiveConfig c = CollectiveConfig.get();
        double[] w = c.weights();
        double sum = 0;
        for (double v : w) sum += v;
        double x = unit(hash(seed, sx, sz, 31 + salt)) * sum;
        for (int i = 0; i < w.length; i++) {
            x -= w[i];
            if (x < 0) return Style.values()[i];
        }
        return Style.BULBS;
    }

    /**
     * A sector's style: by weight, and never the same as a neighbour. On a checkerboard: the "black" sectors keep their first
     * pick; the "white" ones pick again until they differ from all four (black) neighbours round them.
     */
    public static Style style(long seed, int sx, int sz) {
        if (endlessAt(seed, sx, sz)) return Style.PILLAR_HALL;
        if (Math.floorMod(sx + sz, 2) == 0) return rawStyle(seed, sx, sz, 0);
        Style[] around = {black(seed, sx - 1, sz), black(seed, sx + 1, sz), black(seed, sx, sz - 1), black(seed, sx, sz + 1)};
        for (int salt = 0; salt < 24; salt++) {
            Style s = rawStyle(seed, sx, sz, salt);
            boolean clash = false;
            for (Style a : around) clash |= a == s;
            if (!clash) return s;
        }
        for (Style s : Style.values()) {
            boolean clash = false;
            for (Style a : around) clash |= a == s;
            if (!clash) return s;
        }
        return Style.BULBS;
    }

    static Style black(long seed, int sx, int sz) {
        return endlessAt(seed, sx, sz) ? Style.PILLAR_HALL : rawStyle(seed, sx, sz, 0);
    }

    /** The rare landmarks, one in a good many sectors. */
    public static Landmark landmark(long seed, int sx, int sz) {
        if (endlessAt(seed, sx, sz)) return Landmark.ENDLESS_HALL;
        double u = unit(hash(seed, sx, sz, 77));
        CollectiveConfig c = CollectiveConfig.get();
        Style st = style(seed, sx, sz);
        if (u < c.landmarkChance && st == Style.BULBS) return Landmark.HALL_OF_DOORS;
        if (u < c.landmarkChance * 2.5 && st == Style.PLAZA) return Landmark.CYLINDER_PLAZA;
        return Landmark.NONE;
    }

    static boolean endlessAt(long seed, int sx, int sz) {
        return unit(hash(seed, Math.floorDiv(sx, 2), Math.floorDiv(sz, 2), 91)) < CollectiveConfig.get().landmarkChance * 0.4;
    }

    /** Whether a sector is one of the unsafe ones (hazards: drops, flooded tunnels, failing lights). */
    public static boolean unsafe(long seed, int sx, int sz) {
        return unit(hash(seed, sx, sz, 55)) < CollectiveConfig.get().unsafeShare;
    }

    /** The doorways on a cell's edge (their middles, along the edge). Edge ids are shared by the two cells either side. */
    static int[] ports(long seed, long ea, long eb) {
        Random r = new Random(hash(seed, ea, eb, 1001));
        int n = 1 + (r.nextInt(3) == 0 ? 1 : 0);
        int[] out = new int[n];
        out[0] = 7 + r.nextInt(CELL - 14);
        if (n == 2) {
            int p;
            do p = 7 + r.nextInt(CELL - 14); while (Math.abs(p - out[0]) < 8);
            out[1] = p;
        }
        return out;
    }

    /** side 0 west (x = 0), 1 east (x = 31), 2 north (z = 0), 3 south (z = 31). */
    static int[] ports(long seed, int cx, int cz, int side) {
        return switch (side) {
            case 0 -> ports(seed, 2L * cx - 1, 2L * cz);
            case 1 -> ports(seed, 2L * cx + 1, 2L * cz);
            case 2 -> ports(seed, 2L * cx, 2L * cz - 1);
            default -> ports(seed, 2L * cx, 2L * cz + 1);
        };
    }

    /** The sector's code on its signs: letter (A-H) and number (0-7). */
    public static int code(int sx, int sz) {
        return Math.floorMod(sx * 5 + sz * 3, 8) * 8 + Math.floorMod(sz * 7 + sx, 8);
    }

    // ---------------------------------------------------------------- a cell's plan

    /** One stratum of a cell: per column its open height (0 is solid), floor raise, floor, wall and ceiling blocks, and a light. */
    static final class Plan {
        final int[][] h = new int[CELL][CELL], raise = new int[CELL][CELL];
        final BlockState[][] floor = new BlockState[CELL][CELL], wall = new BlockState[CELL][CELL], ceil = new BlockState[CELL][CELL];
        final boolean[][] noFloor = new boolean[CELL][CELL], noCeil = new boolean[CELL][CELL], fixed = new boolean[CELL][CELL];
        final List<int[]> seeds = new ArrayList<>();
        BlockState defFloor, defWall, defCeil;

        Plan(BlockState f, BlockState w, BlockState c) {
            defFloor = f;
            defWall = w;
            defCeil = c;
            for (int x = 0; x < CELL; x++)
                for (int z = 0; z < CELL; z++) {
                    floor[x][z] = f;
                    wall[x][z] = w;
                    ceil[x][z] = c;
                }
        }

        boolean in(int x, int z) {
            return x >= 0 && z >= 0 && x < CELL && z < CELL;
        }

        void open(int x, int z, int height) {
            if (!in(x, z) || fixed[x][z]) return;
            h[x][z] = Math.max(h[x][z], height);
        }

        void rect(int x0, int z0, int x1, int z1, int height) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) open(x, z, height);
        }

        void solid(int x, int z) {
            if (in(x, z) && !fixed[x][z]) h[x][z] = 0;
        }

        boolean open(int x, int z) {
            return in(x, z) && h[x][z] >= 2 && !noFloor[x][z];
        }
    }

    // ---------------------------------------------------------------- building one cell

    final ServerLevel L;
    final long seed;
    final ArrayDeque<Runnable> work = new ArrayDeque<>();
    final List<Object[]> extras = new ArrayList<>();          // {BlockPos, BlockState}, placed last
    boolean busy;
    int ci, cj;

    public CollectiveBuilder(ServerLevel L) {
        this.L = L;
        this.seed = L.getSeed();
    }

    public boolean busy() {
        return busy;
    }

    public int[] current() {
        return new int[]{ci, cj};
    }

    public void start(int cx, int cz) {
        work.clear();
        extras.clear();
        ci = cx;
        cj = cz;
        busy = true;
        Plan[] plans = new Plan[2];
        int[][][] edges = new int[2][][];
        work.add(() -> plans[0] = planMain(cx, cz));
        work.add(() -> plans[1] = planUnder(cx, cz));
        work.add(() -> { edges[0] = edgeHeights(cx, cz, true); edges[1] = edgeHeights(cx, cz, false); });
        boolean voidCell = isVoid(cx, cz);                                       // (the void has no tunnels under it: it's open all the way down)
        work.add(() -> { if (!voidCell) place(plans[1], cx, cz, UNDER, false, edges[1]); });
        work.add(() -> { if (!voidCell) photos(cx, cz); });
        work.add(() -> place(plans[0], cx, cz, MAIN, true, edges[0]));
        work.add(() -> special(cx, cz, plans[0]));
        work.add(() -> upper(cx, cz));
        work.add(() -> lights(cx, cz, plans[0], plans[1]));
        work.add(this::flushExtras);
        work.add(() -> photosUpstairs(cx, cz));
        work.add(() -> seal(cx, cz, plans[0]));
        work.add(() -> roof(cx, cz, plans[0]));
    }

    /** Runs for up to {@code nanos}; true once the cell is finished. */
    public boolean run(long nanos) {
        long until = System.nanoTime() + nanos;
        while (!work.isEmpty() && System.nanoTime() < until) work.poll().run();
        if (busy && work.isEmpty()) {
            busy = false;
            return true;
        }
        return false;
    }

    public void buildNow(int cx, int cz) {
        start(cx, cz);
        run(Long.MAX_VALUE / 4);
    }

    static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    void set(int x, int y, int z, BlockState st) {
        L.setBlock(new BlockPos(x, y, z), st, FLAGS);
    }

    void extra(int x, int y, int z, BlockState st) {
        extras.add(new Object[]{new BlockPos(x, y, z), st});
    }

    void flushExtras() {
        for (Object[] e : extras) L.setBlock((BlockPos) e[0], (BlockState) e[1], FLAGS);
        extras.clear();
    }

    int sectorX(int cx) {
        return Math.floorDiv(cx, SECTOR);
    }

    // ---------------------------------------------------------------- the main stratum

    Plan planMain(int cx, int cz) {
        int sx = sectorX(cx), sz = sectorX(cz);
        Style st = style(seed, sx, sz);
        Landmark lm = landmark(seed, sx, sz);
        boolean unsafe = unsafe(seed, sx, sz);
        Random r = new Random(hash(seed, cx, cz, 7));
        BlockState conc = s(CollectiveBlocks.CONCRETE_BOARD), floor = s(CollectiveBlocks.FLOOR), ceil = s(CollectiveBlocks.CONCRETE);
        Plan p = switch (st) {
            case INSTITUTION -> new Plan(s(CollectiveBlocks.TILE), s(CollectiveBlocks.PLASTER), s(CollectiveBlocks.CEILING_TILE));
            case WARD -> new Plan(s(CollectiveBlocks.CHECKER), s(CollectiveBlocks.YELLOW_PLASTER), s(CollectiveBlocks.PLASTER));
            case MINE -> new Plan(s(CollectiveBlocks.ROCK), s(CollectiveBlocks.ROCK), s(CollectiveBlocks.ROCK));
            case DARK -> new Plan(s(CollectiveBlocks.CONCRETE_DARK), s(CollectiveBlocks.CONCRETE_STAINED), s(CollectiveBlocks.CONCRETE_DARK));
            case CISTERN -> new Plan(s(CollectiveBlocks.CONCRETE_DAMP), s(CollectiveBlocks.CONCRETE), s(CollectiveBlocks.CONCRETE));
            default -> new Plan(floor, conc, ceil);
        };
        int corridorH = switch (st) { case WARD -> 6; case INSTITUTION -> 5; case MINE -> 3; case DARK -> 5; default -> 4; };
        int corridorW = switch (st) { case WARD -> 5; case INSTITUTION -> 4; case DARK -> 2; default -> 3; };
        int gx = cx * CELL, gz = cz * CELL;
        // halls fill their whole sector, pillar by pillar on a grid that runs on across cells
        if (st == Style.PILLAR_HALL || st == Style.CISTERN || st == Style.VOID) {
            int hh = st == Style.PILLAR_HALL ? CollectiveConfig.get().hallHeight : st == Style.CISTERN ? 20 : 8;
            p.rect(0, 0, CELL - 1, CELL - 1, hh);
            for (int x = 0; x < CELL; x++)
                for (int z = 0; z < CELL; z++) {
                    int wx = gx + x, wz = gz + z;
                    if (st == Style.PILLAR_HALL && Math.floorMod(wx, 10) < 2 && Math.floorMod(wz, 10) < 3) p.solid(x, z);
                    if (st == Style.CISTERN) {
                        double dx = Math.floorMod(wx, 14) - 7, dz = Math.floorMod(wz, 14) - 7;
                        if (dx * dx + dz * dz < 6.5) p.solid(x, z);
                    }
                    if (st == Style.VOID) p.noFloor[x][z] = true;
                }
            // walls where the hall meets a different sector, with the doorways through
            for (int side = 0; side < 4; side++) {
                int nsx = sx + (side == 0 ? -1 : side == 1 ? 1 : 0), nsz = sz + (side == 2 ? -1 : side == 3 ? 1 : 0);
                boolean edge = side == 0 ? Math.floorMod(cx, SECTOR) == 0 : side == 1 ? Math.floorMod(cx, SECTOR) == SECTOR - 1
                        : side == 2 ? Math.floorMod(cz, SECTOR) == 0 : Math.floorMod(cz, SECTOR) == SECTOR - 1;
                if (!edge || style(seed, nsx, nsz) == st) continue;
                for (int k = 0; k < CELL; k++)
                    for (int d = 0; d < 2; d++) {
                        int x = side == 0 ? d : side == 1 ? CELL - 1 - d : k, z = side == 2 ? d : side == 3 ? CELL - 1 - d : k;
                        p.h[x][z] = 0;
                        p.noFloor[x][z] = false;
                    }
            }
            if (st == Style.VOID) {                                                     // bridges along the doorway lines, and a platform in the middle
                p.rect(13, 13, 18, 18, hh);
                for (int x = 13; x <= 18; x++) for (int z = 13; z <= 18; z++) p.noFloor[x][z] = false;
            }
            if (unsafe && st != Style.VOID && r.nextInt(3) == 0) {                     // an unrailed drop: a shaft down to the tunnels
                int hx = 6 + r.nextInt(18), hz = 6 + r.nextInt(18);
                for (int x = hx; x < hx + 3; x++) for (int z = hz; z < hz + 3; z++) if (p.open(x, z)) p.noFloor[x][z] = true;
                extras.add(new Object[]{new BlockPos(gx + hx, 0, gz + hz), null});        // remembered: a pit to sink in special()
            }
        } else {
            // corridors: from each doorway to the middle
            int mid = CELL / 2;
            p.rect(mid - corridorW / 2, mid - corridorW / 2, mid + (corridorW - 1) / 2, mid + (corridorW - 1) / 2, corridorH);
            for (int side = 0; side < 4; side++)
                for (int port : ports(seed, cx, cz, side)) corridor(p, side, port, corridorW, corridorH);
            if (lm == Landmark.HALL_OF_DOORS) p.rect(0, 15, CELL - 1, 17, 4);         // the long corridor of doors, the length of the sector
            rooms(p, st, r, corridorH, unsafe);
            if (st == Style.DARK) {                                                    // a deep service channel with a raised walkway along it
                int z0 = 4 + r.nextInt(6);
                p.rect(0, z0, CELL - 1, z0 + 4, 6);
                for (int x = 0; x < CELL; x++) for (int z = z0; z <= z0 + 1; z++) if (p.h[x][z] > 0) p.raise[x][z] = 1;
            }
        }
        // doorways open on every edge (both sides agree), with the sector's code beside them
        for (int side = 0; side < 4; side++)
            for (int port : ports(seed, cx, cz, side)) {
                for (int q = port - 1; q <= port + 1; q++)
                    for (int d = 0; d < 3; d++) {
                        int x = side == 0 ? d : side == 1 ? CELL - 1 - d : q, z = side == 2 ? d : side == 3 ? CELL - 1 - d : q;
                        if (p.h[x][z] < 4) p.h[x][z] = Math.max(4, Math.min(corridorH, 6));
                        p.noFloor[x][z] = false;
                    }
                p.seeds.add(new int[]{side == 0 ? 0 : side == 1 ? CELL - 1 : port, side == 2 ? 0 : side == 3 ? CELL - 1 : port});
            }
        connect(p, corridorH);
        return p;
    }

    void corridor(Plan p, int side, int port, int w, int h) {
        int mid = CELL / 2, a = -(w / 2), b = (w - 1) / 2;
        if (side <= 1) {
            int x0 = side == 0 ? 0 : mid, x1 = side == 0 ? mid : CELL - 1;
            p.rect(x0, port + a, x1, port + b, h);
            p.rect(mid + a, Math.min(port, mid), mid + b, Math.max(port, mid), h);
        } else {
            int z0 = side == 2 ? 0 : mid, z1 = side == 2 ? mid : CELL - 1;
            p.rect(port + a, z0, port + b, z1, h);
            p.rect(Math.min(port, mid), mid + a, Math.max(port, mid), mid + b, h);
        }
    }

    /** Rooms off the corridors (by style), each with a way in from a corridor. */
    void rooms(Plan p, Style st, Random r, int ch, boolean unsafe) {
        int n = switch (st) { case INSTITUTION -> 4; case WARD -> 3; case BULBS, PLAZA -> 3; case DARK -> 2; case MINE -> 2; default -> 0; };
        for (int k = 0; k < n; k++) {
            int w = st == Style.INSTITUTION ? 7 + r.nextInt(6) : st == Style.MINE ? 4 + r.nextInt(4) : 5 + r.nextInt(5);
            int d = st == Style.INSTITUTION ? 7 + r.nextInt(6) : 4 + r.nextInt(5);
            int x0 = 2 + r.nextInt(CELL - w - 4), z0 = 2 + r.nextInt(CELL - d - 4);
            int rh = st == Style.INSTITUTION ? 5 : st == Style.MINE ? 3 : ch;
            if (st == Style.BULBS && r.nextInt(6) == 0) rh = 9 + r.nextInt(6);        // a small door into a room much too big for it
            p.rect(x0, z0, x0 + w - 1, z0 + d - 1, rh);
        }
    }

    /** Any open bit not reachable from the doorways gets a straight passage knocked to the middle. */
    void connect(Plan p, int h) {
        boolean[][] seen = new boolean[CELL][CELL];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int[] s0 : p.seeds) if (p.open(s0[0], s0[1]) && !seen[s0[0]][s0[1]]) { seen[s0[0]][s0[1]] = true; q.add(s0); }
        flood(p, seen, q);
        for (int guard = 0; guard < 30; guard++) {
            int[] lone = null;
            for (int x = 0; x < CELL && lone == null; x++) for (int z = 0; z < CELL && lone == null; z++) if (p.open(x, z) && !seen[x][z]) lone = new int[]{x, z};
            if (lone == null) return;
            int x = lone[0], z = lone[1], mid = CELL / 2;
            while (!(seen[x][z]) && (x != mid || z != mid)) {
                for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) if (p.in(x + dx, z + dz) && p.h[x + dx][z + dz] < 3) { p.open(x + dx, z + dz, Math.max(3, Math.min(h, 4))); p.noFloor[x + dx][z + dz] = false; }
                if (x != mid) x += Integer.signum(mid - x);
                else z += Integer.signum(mid - z);
            }
            q.add(lone);
            seen[lone[0]][lone[1]] = true;
            flood(p, seen, q);
        }
    }

    /** Test hook: a cell's open heights along one edge, and its doorways there (to see two neighbours agree). */
    public static String debugEdge(ServerLevel level, int cx, int cz, int side) {
        CollectiveBuilder b = new CollectiveBuilder(level);
        Plan p = b.planMain(cx, cz);
        StringBuilder sb = new StringBuilder("cell " + cx + "," + cz + " side " + side + " ports " + java.util.Arrays.toString(ports(b.seed, cx, cz, side)) + " style " + style(b.seed, b.sectorX(cx), b.sectorX(cz)) + "\n");
        for (int k = 0; k < 4; k++) {
            int row = side == 2 ? k : side == 3 ? CELL - 1 - k : -1;
            for (int x = 0; x < CELL; x++) sb.append(p.h[x][row] == 0 ? '#' : (char) ('0' + Math.min(9, p.h[x][row])));
            sb.append("  row ").append(row).append('\n');
        }
        return sb.toString();
    }

    static void flood(Plan p, boolean[][] seen, ArrayDeque<int[]> q) {
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], z = c[1] + d[1];
                if (p.open(x, z) && !seen[x][z]) { seen[x][z] = true; q.add(new int[]{x, z}); }
            }
        }
    }

    // ---------------------------------------------------------------- the tunnels underneath (every sector)

    /** Whether this cell is in one of the void's sectors. */
    boolean isVoid(int cx, int cz) {
        return style(seed, sectorX(cx), sectorX(cz)) == Style.VOID;
    }

    Plan planUnder(int cx, int cz) {
        Random r = new Random(hash(seed, cx, cz, 9));
        Plan p = new Plan(s(CollectiveBlocks.ROCK), s(CollectiveBlocks.ROCK), s(CollectiveBlocks.ROCK));
        if (isVoid(cx, cz)) return p;                                                  // nothing under the void: solid, so the cells beside it wall themselves off from it
        int mid = CELL / 2;
        p.rect(0, mid - 1, CELL - 1, mid + 1, 3);                                     // tunnels along the cell's middle lines: a grid, all joined
        p.rect(mid - 1, 0, mid + 1, CELL - 1, 3);
        for (int k = 0; k < 3; k++) {                                                  // and some spurs and chambers
            int x0 = 2 + r.nextInt(CELL - 8), z0 = 2 + r.nextInt(CELL - 8);
            if (r.nextBoolean()) p.rect(x0, z0, x0 + 1 + r.nextInt(5), z0 + 1 + r.nextInt(5), 3 + r.nextInt(2));
            else if (r.nextBoolean()) p.rect(x0, mid, x0 + 1, z0, 3);
            else p.rect(mid, z0, x0, z0 + 1, 3);
        }
        p.seeds.add(new int[]{0, mid});
        connect(p, 3);
        // a tunnel stops short of a void sector beside it (two blocks of rock between it and the open air), rather than opening onto it
        int[][] nb = {{cx - 1, cz}, {cx + 1, cz}, {cx, cz - 1}, {cx, cz + 1}};
        for (int side = 0; side < 4; side++) {
            if (!isVoid(nb[side][0], nb[side][1])) continue;
            for (int k = 0; k < CELL; k++)
                for (int d = 0; d < 2; d++) {
                    int x = side == 0 ? d : side == 1 ? CELL - 1 - d : k, z = side == 2 ? d : side == 3 ? CELL - 1 - d : k;
                    p.h[x][z] = 0;
                }
        }
        return p;
    }

    // ---------------------------------------------------------------- putting a stratum's plan into the world

    /**
     * How tall the open space is just across each edge of this cell, in the neighbouring cells (so a wall on the edge goes up as
     * high as whatever's beside it; without this, a corridor running along the edge of the next cell had no wall on this side).
     * Indexed [side][k]: side 0 west, 1 east, 2 north, 3 south; k along the edge.
     */
    int[][] edgeHeights(int cx, int cz, boolean main) {
        int[][] out = new int[4][CELL];
        int keep = extras.size();
        int[][] nb = {{cx - 1, cz}, {cx + 1, cz}, {cx, cz - 1}, {cx, cz + 1}};
        for (int side = 0; side < 4; side++) {
            Plan q = main ? planMain(nb[side][0], nb[side][1]) : planUnder(nb[side][0], nb[side][1]);
            for (int k = 0; k < CELL; k++) {
                int x = side == 0 ? CELL - 1 : side == 1 ? 0 : k, z = side == 2 ? CELL - 1 : side == 3 ? 0 : k;
                out[side][k] = q.h[x][z];
            }
        }
        while (extras.size() > keep) extras.removeLast();                         // planning the neighbours mustn't leave anything to build
        return out;
    }

    /** The tallest open space across the cell's edge from (x, z), if (x, z) is on the edge (0 if not). */
    static int across(int[][] edges, int x, int z) {
        if (edges == null) return 0;
        int t = 0;
        for (int k = -1; k <= 1; k++) {
            if (x == 0 && z + k >= 0 && z + k < CELL) t = Math.max(t, edges[0][z + k]);
            if (x == CELL - 1 && z + k >= 0 && z + k < CELL) t = Math.max(t, edges[1][z + k]);
            if (z == 0 && x + k >= 0 && x + k < CELL) t = Math.max(t, edges[2][x + k]);
            if (z == CELL - 1 && x + k >= 0 && x + k < CELL) t = Math.max(t, edges[3][x + k]);
        }
        return t;
    }

    void place(Plan p, int cx, int cz, int F, boolean main) {
        place(p, cx, cz, F, main, null);
    }

    void place(Plan p, int cx, int cz, int F, boolean main, int[][] edges) {
        int gx = cx * CELL, gz = cz * CELL;
        int sx = sectorX(cx), sz = sectorX(cz);
        Style st = main ? style(seed, sx, sz) : Style.MINE;
        boolean flood = !main && unsafe(seed, sx, sz) && unit(hash(seed, cx, cz, 13)) < 0.5;
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++) {
                int h = p.h[x][z], top = h;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (p.in(x + dx, z + dz)) top = Math.max(top, p.h[x + dx][z + dz]);
                if (h > 0 && (x == 0 || z == 0 || x == CELL - 1 || z == CELL - 1)) top = Math.max(top, h);
                if (h == 0) top = Math.max(top, across(edges, x, z));                // what's beside it in the next cell
                int wx = gx + x, wz = gz + z, raise = p.raise[x][z];
                if (h == 0) {
                    if (st == Style.VOID && main) {                                    // open air: the void's walls run from the bottom of the world to the top
                        for (int y = L.getMinY(); y < L.getMaxY(); y++) {
                            set(wx, y, wz, y == F ? p.defFloor : wallFor(st, p, x, z, Math.max(1, y - F)));
                        }
                        continue;
                    }
                    if (top == 0) continue;
                    for (int y = F; y <= F + top + 1; y++) set(wx, y, wz, y == F ? p.defFloor : wallFor(st, p, x, z, y - F));
                    continue;
                }
                if (!p.noFloor[x][z]) {
                    set(wx, F, wz, p.floor[x][z]);
                    if (raise > 0) set(wx, F + 1, wz, p.floor[x][z]);
                }
                for (int y = F + 1 + raise; y <= F + h; y++) set(wx, y, wz, Blocks.AIR.defaultBlockState());
                if (flood && h <= 3 && y0water(x, z)) set(wx, F + 1, wz, Blocks.WATER.defaultBlockState());
                if (st == Style.VOID && main) continue;                                // the void: no ceiling, nothing above
                for (int y = F + h + 1; y <= F + Math.max(h, top) + 1; y++) set(wx, y, wz, y == F + h + 1 ? p.ceil[x][z] : p.defWall);
            }
    }

    /**
     * The last look round a cell: anywhere you can stand that opens sideways straight onto nothing (no floor below it, no
     * ceiling above it: a gap into the void outside, left by something carved after the plan) gets walled up, as high as the
     * room it's in. The void's sectors are open air on purpose, and are left alone.
     */
    void seal(int cx, int cz, Plan p) {
        if (style(seed, sectorX(cx), sectorX(cz)) == Style.VOID) return;
        int gx = cx * CELL, gz = cz * CELL;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        for (int F : new int[]{UNDER, MAIN})                                           // the tunnels, and the main level
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++)
                for (int y = F + 1; y <= F + 8; y++) {
                    q.set(gx + x, y, gz + z);
                    if (!L.getBlockState(q).isAir() || L.getBlockState(q.below()).isAir()) continue;   // somewhere to stand
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        n.set(q.getX() + d.getStepX(), y, q.getZ() + d.getStepZ());
                        if (L.getChunkSource().getChunkNow(n.getX() >> 4, n.getZ() >> 4) == null || !nothing(n)) continue;
                        int ceil = 0;                                                      // as high as the room: up to its ceiling
                        while (ceil < 24 && L.getBlockState(q.above(ceil + 1)).isAir()) ceil++;
                        for (int yy = F; yy <= y + ceil + 1; yy++) set(n.getX(), yy, n.getZ(), F == UNDER ? s(CollectiveBlocks.ROCK) : p.defWall);
                        sealed++;
                    }
                }
    }

    /** Test hook: spots given a ceiling by the last look round. */
    public static int roofed;

    /**
     * Corridors have ceilings. Anywhere on the main level you can stand with nothing at all overhead (a gap left where a carved passage,
     * a stairwell's corridor, cut through the plan) gets one, at the height of the ceiling beside it. The open-air sectors are left alone.
     */
    void roof(int cx, int cz, Plan p) {
        Style st = style(seed, sectorX(cx), sectorX(cz));
        if (st == Style.VOID || st == Style.PLAZA || st == Style.PILLAR_HALL || st == Style.CISTERN) return;
        int gx = cx * CELL, gz = cz * CELL;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++)
                for (int y = MAIN + 1; y <= MAIN + 3; y++) {
                    q.set(gx + x, y, gz + z);
                    if (!L.getBlockState(q).isAir() || !L.getBlockState(q.above()).isAir() || L.getBlockState(q.below()).isAir()) continue;   // somewhere to stand
                    boolean sky = true;
                    for (int k = 2; k <= 14 && sky; k++) if (!L.getBlockState(q.above(k)).isAir()) sky = false;
                    if (!sky) break;
                    int head = 99;                                                        // as high as the ceiling over the open ground beside it
                    for (int dx = -1; dx <= 1; dx++)
                        for (int dz = -1; dz <= 1; dz++) {
                            n.set(q.getX() + dx, y, q.getZ() + dz);
                            if (L.getChunkSource().getChunkNow(n.getX() >> 4, n.getZ() >> 4) == null) continue;
                            if (!L.getBlockState(n).isAir() || !L.getBlockState(n.above()).isAir() || L.getBlockState(n.below()).isAir()) continue;
                            for (int k = 3; k <= 9; k++) if (!L.getBlockState(n.above(k)).isAir()) { head = Math.min(head, k); break; }
                        }
                    if (head == 99) head = 4;
                    set(q.getX(), y + head, q.getZ(), p.ceil[x][z]);
                    roofed++;
                    break;
                }
    }

    /** Open to the void: air here, and for 8 below and 10 above. */
    boolean nothing(BlockPos at) {
        for (int k = -8; k <= 10; k++) if (!L.getBlockState(at.above(k)).isAir()) return false;
        return true;
    }

    /** One tunnel cell in this many has a framed photo of her on a wall; one photo in TONGUE is the rare one. */
    public static int PHOTO_ODDS = 5, TONGUE = 200;
    /** One cell in this many, in the wards, institutions and concrete halls of the main level, has one too (the same photographs). */
    public static int UPSTAIRS_ODDS = 12;
    /** Test hooks. */
    public static int photosPlaced, photosUpstairs;
    public static boolean forcePhotos, forceUpstairs;

    /** Down in the tunnels, now and then: her photograph in a frame, on a wall, looking out. */
    void photos(int cx, int cz) {
        if (!forcePhotos && unit(hash(seed, cx, cz, 71)) >= 1.0 / PHOTO_ODDS) return;
        Random r = new Random(hash(seed, cx, cz, 73));
        int gx = cx * CELL, gz = cz * CELL, y = UNDER + 2;
        for (int t = 0; t < 400; t++) {
            BlockPos at = new BlockPos(gx + r.nextInt(CELL), y, gz + r.nextInt(CELL));
            if (!L.getBlockState(at).isAir() || L.getBlockState(at.below(2)).isAir()) continue;   // in a tunnel, with a floor under it
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos wall = at.relative(d);
                if (!L.getBlockState(wall).isSolidRender() || !L.getBlockState(at.relative(d.getOpposite())).isAir()) continue;
                int photo = r.nextInt(TONGUE) == 0 ? 5 : r.nextInt(5);
                set(at.getX(), y, at.getZ(), CollectiveBlocks.MOMO_PHOTO.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, d.getOpposite()).setValue(CollectiveBlocks.PHOTO, photo));
                photosPlaced++;
                return;
            }
        }
    }

    /** The kinds of place on the main level that can have her photograph on a wall: wards, institutions and the concrete halls. */
    public static boolean hangsPhotos(Style st) {
        return st == Style.WARD || st == Style.INSTITUTION || st == Style.BULBS || st == Style.DARK;
    }

    /** Upstairs, in some of the wards, institutions and concrete halls: a photograph of her at eye height on a wall. */
    void photosUpstairs(int cx, int cz) {
        int sx = sectorX(cx), sz = sectorX(cz);
        if (!hangsPhotos(style(seed, sx, sz)) || landmark(seed, sx, sz) != Landmark.NONE) return;
        if (!forceUpstairs && unit(hash(seed, cx, cz, 79)) >= 1.0 / UPSTAIRS_ODDS) return;
        Random r = new Random(hash(seed, cx, cz, 83));
        int gx = cx * CELL, gz = cz * CELL, y = MAIN + 2;
        for (int t = 0; t < 600; t++) {
            BlockPos at = new BlockPos(gx + r.nextInt(CELL), y, gz + r.nextInt(CELL));
            if (!L.getBlockState(at).isAir() || !L.getBlockState(at.below()).isAir() || !L.getBlockState(at.below(2)).isSolidRender()) continue;   // in a room, with its floor two blocks down
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos wall = at.relative(d);
                if (!L.getBlockState(wall).isSolidRender() || !L.getBlockState(at.relative(d.getOpposite())).isAir()) continue;
                int photo = r.nextInt(TONGUE) == 0 ? 5 : r.nextInt(5);
                set(at.getX(), y, at.getZ(), CollectiveBlocks.MOMO_PHOTO.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, d.getOpposite()).setValue(CollectiveBlocks.PHOTO, photo));
                photosUpstairs++;
                return;
            }
        }
    }

    /** Test hook: columns walled up by the last look round. */
    public static int sealed;

    static boolean y0water(int x, int z) {
        return (x + z) % 3 != 0;
    }

    BlockState wallFor(Style st, Plan p, int x, int z, int dy) {
        if (st == Style.WARD && dy == 1) return s(CollectiveBlocks.PLASTER_DARK);
        if (st == Style.INSTITUTION && dy == 1) return s(CollectiveBlocks.PLASTER_DARK);
        if (st == Style.BULBS || st == Style.PLAZA || st == Style.PILLAR_HALL) {
            int k = Math.floorMod(x * 7 + z * 13 + dy * 3, 23);
            if (k == 0) return s(CollectiveBlocks.CONCRETE_STAINED);
            if (k == 1) return s(CollectiveBlocks.CONCRETE_CRACKED);
        }
        return p.wall[x][z];
    }

    // ---------------------------------------------------------------- the things that make each place what it is

    void special(int cx, int cz, Plan p) {
        int gx = cx * CELL, gz = cz * CELL, F = MAIN;
        int sx = sectorX(cx), sz = sectorX(cz);
        Style st = style(seed, sx, sz);
        Landmark lm = landmark(seed, sx, sz);
        boolean unsafe = unsafe(seed, sx, sz);
        Random r = new Random(hash(seed, cx, cz, 21));
        // sector signs by the doorways
        int code = code(sx, sz);
        for (int side = 0; side < 4; side++)
            for (int port : ports(seed, cx, cz, side)) {
                int x = side == 0 ? 3 : side == 1 ? CELL - 4 : port + 2, z = side == 2 ? 3 : side == 3 ? CELL - 4 : port + 2;
                Direction face = side <= 1 ? Direction.SOUTH : Direction.WEST;
                int wx = side <= 1 ? x : x, wz = side <= 1 ? z : z;
                BlockPos at = new BlockPos(gx + wx, F + 3, gz + wz);
                if (p.in(wx, wz) && p.h[wx][wz] == 0) {
                    BlockPos front = at.relative(face);
                    if (L.getBlockState(front).isAir()) extra(front.getX(), front.getY(), front.getZ(), s(CollectiveBlocks.SIGN).setValue(HorizontalDirectionalBlock.FACING, face).setValue(CollectiveBlocks.CODE, code));
                }
            }
        // pits for the unrailed drops
        for (Object[] e : new ArrayList<>(extras))
            if (e[1] == null) {
                BlockPos hp = (BlockPos) e[0];
                extras.remove(e);
                for (int x = 0; x < 3; x++)
                    for (int z = 0; z < 3; z++)
                        for (int y = F - 10; y < F; y++) {
                            set(hp.getX() + x, y, hp.getZ() + z, y == F - 10 ? s(CollectiveBlocks.CONCRETE_DAMP) : Blocks.AIR.defaultBlockState());
                        }
                for (int k = -1; k <= 3; k++)
                    for (int y = F - 10; y < F; y++) {
                        set(hp.getX() - 1, y, hp.getZ() + k, s(CollectiveBlocks.CONCRETE));
                        set(hp.getX() + 3, y, hp.getZ() + k, s(CollectiveBlocks.CONCRETE));
                        set(hp.getX() + k, y, hp.getZ() - 1, s(CollectiveBlocks.CONCRETE));
                        set(hp.getX() + k, y, hp.getZ() + 3, s(CollectiveBlocks.CONCRETE));
                    }
                for (int y = F - 9; y < F; y++) set(hp.getX(), y, hp.getZ(), Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
            }
        // style details
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++) {
                if (!p.open(x, z)) continue;
                int wx = gx + x, wz = gz + z, y = F + 1 + p.raise[x][z];
                double u = r.nextDouble();
                switch (st) {
                    case DARK, MINE -> { if (u < 0.05) extra(wx, y, wz, s(CollectiveBlocks.DEBRIS)); }
                    case CISTERN -> {
                        if (u < 0.05) extra(wx, y, wz, s(CollectiveBlocks.PUDDLE));
                        else if (u < 0.054) extra(wx, F, wz, s(CollectiveBlocks.DRAIN));
                    }
                    case PILLAR_HALL -> { if (u < 0.006) extra(wx, y, wz, s(CollectiveBlocks.DEBRIS)); }
                    case INSTITUTION -> {
                        if (u < 0.008) extra(wx, y, wz, s(CollectiveBlocks.BARRIER).setValue(HorizontalDirectionalBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(rs(r))));
                        else if (u < 0.0105 && wallBeside(p, x, z) != null && p.h[x][z] >= 4) {          // a three-block fir, so it needs the head room
                            extra(wx, y, wz, s(CollectiveBlocks.PLANT));
                            extra(wx, y + 1, wz, s(CollectiveBlocks.PLANT_MID));
                            extra(wx, y + 2, wz, s(CollectiveBlocks.PLANT_TOP));
                        }
                    }
                    case WARD -> {
                        Direction wall = wallBeside(p, x, z);
                        if (wall != null && u < 0.03) extra(wx, y, wz, s(CollectiveBlocks.BENCH).setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()));
                        else if (wall != null && u < 0.05) extra(wx, y, wz, s(CollectiveBlocks.RADIATOR).setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()));
                    }
                    default -> { if (u < 0.004) extra(wx, y, wz, s(CollectiveBlocks.DEBRIS)); }
                }
                // walls: doors (most onto nothing), panels, vents
                Direction wall = wallBeside(p, x, z);
                if (wall != null && st != Style.MINE && st != Style.VOID) {
                    double v = r.nextDouble();
                    BlockState door = st == Style.INSTITUTION || st == Style.WARD ? s(CollectiveBlocks.DARK_DOOR) : s(CollectiveBlocks.STEEL_DOOR);
                    boolean doorsHall = lm == Landmark.HALL_OF_DOORS && z >= 14 && z <= 18 && Math.floorMod(wx, 2) == 0;
                    if (doorsHall || v < 0.012) {
                        extra(wx, y, wz, door.setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()));
                        if (p.h[x][z] >= 3) extra(wx, y + 1, wz, (st == Style.INSTITUTION || st == Style.WARD ? s(CollectiveBlocks.DARK_DOOR) : s(CollectiveBlocks.STEEL_DOOR_TOP))
                                .setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()));
                    } else if (v < 0.018) extra(wx, y + 1, wz, s(CollectiveBlocks.PANEL).setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()));
                    else if (v < 0.024 && p.h[x][z] >= 4) extra(wx, y + 2, wz, s(CollectiveBlocks.VENT).setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()));
                    else if (v < 0.027 && unit(hash(seed, wx, wz, 3)) < CollectiveConfig.get().noteChance)
                        extra(wx, y + 1, wz, s(CollectiveBlocks.SURVEY_NOTE).setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()).setValue(CollectiveBlocks.NOTE, r.nextInt(Collective.NOTES)));
                }
                // the timber props of the mine
                if (st == Style.MINE && wall != null && Math.floorMod(wx + wz, 4) == 0)
                    for (int dy = 0; dy < p.h[x][z]; dy++) extra(wx, y + dy, wz, s(CollectiveBlocks.TIMBER_POST));
            }
        // the ward's windows of light down one side
        if (st == Style.WARD)
            for (int x = 0; x < CELL; x++)
                for (int z = 0; z < CELL; z++)
                    if (p.h[x][z] == 0 && p.open(x, z - 1) && Math.floorMod(gx + x, 4) != 0)
                        for (int dy = 2; dy <= 5 && dy <= p.h[x][z - 1] - 1; dy++) set(gx + x, F + dy, gz + z, s(CollectiveBlocks.WINDOW));
        // the pillar hall's ceiling beams
        if (st == Style.PILLAR_HALL) {
            int hh = CollectiveConfig.get().hallHeight;
            for (int x = 0; x < CELL; x++) for (int z = 0; z < CELL; z++)
                if (p.open(x, z) && Math.floorMod(gz + z, 10) < 3) set(gx + x, F + hh, gz + z, s(CollectiveBlocks.CONCRETE));
        }
        // the void: towers rising out of the fog, blocks hanging in it, railings along the bridges
        if (st == Style.VOID) voidThings(cx, cz, p, r, unsafe);
        // the stairs: down to the tunnels, up to a plaza, up and out to Level 0, and the one that turns back into itself
        if (st != Style.VOID && st != Style.PILLAR_HALL && st != Style.CISTERN) {
            double u = unit(hash(seed, cx, cz, 41));
            CollectiveConfig c = CollectiveConfig.get();
            if (u < c.exitChance) stair(cx, cz, p, 26, F, F + 20, true, false);
            else if (u < c.exitChance + c.loopChance) stair(cx, cz, p, 26, F, F + 8, false, true);
            else if (st == Style.PLAZA && Math.floorMod(cx, 3) == 0 && Math.floorMod(cz, 3) == 0) stair(cx, cz, p, 26, F, UPPER, false, false);
            if (unit(hash(seed, cx, cz, 43)) < c.downChance) stairDown(cx, cz, p);
        } else if (unit(hash(seed, cx, cz, 43)) < CollectiveConfig.get().downChance && st != Style.VOID) stairDown(cx, cz, p);
        // the surveyors' camp
        if (st != Style.VOID && st != Style.PILLAR_HALL && st != Style.CISTERN && unit(hash(seed, cx, cz, 61)) < CollectiveConfig.get().campChance) camp(cx, cz, p, r);
    }

    static net.minecraft.util.RandomSource rs(Random r) {
        return net.minecraft.util.RandomSource.create(r.nextLong());
    }

    static Direction wallBeside(Plan p, int x, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = x + d.getStepX(), nz = z + d.getStepZ();
            if (p.in(nx, nz) && p.h[nx][nz] == 0) return d;
        }
        return null;
    }

    void voidThings(int cx, int cz, Plan p, Random r, boolean unsafe) {
        int gx = cx * CELL, gz = cz * CELL, F = MAIN;
        // towers on a wide grid, from far below to far above
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++) {
                int wx = gx + x, wz = gz + z;
                double dx = Math.floorMod(wx, 48) - 24, dz = Math.floorMod(wz, 48) - 24;
                double d2 = dx * dx + dz * dz;
                if (d2 < 16 && !p.open(x, z) && !bridge(p, x, z)) for (int y = L.getMinY(); y < F + 70; y++) set(wx, y, wz, s(y % 9 == 0 ? CollectiveBlocks.CONCRETE_DARK : CollectiveBlocks.CONCRETE));
                else if (d2 < 49 && !bridge(p, x, z) && Math.abs(dx) < 7 && Math.abs(dz) < 7)
                    for (int y = F + 24; y < F + 28; y++) set(wx, y, wz, s(CollectiveBlocks.CONCRETE));      // a drum on the tower
            }
        // (nothing hangs in the open air: only the towers, their drums and the bridges)
        // the bridges: floor along the doorway lines, railings at their edges (missing in places, where it isn't safe)
        int mid = CELL / 2;
        for (int side = 0; side < 4; side++)
            for (int port : ports(seed, cx, cz, side)) {
                int a0, a1, b;
                if (side <= 1) {
                    a0 = side == 0 ? 0 : mid; a1 = side == 0 ? mid : CELL - 1; b = port;
                    for (int x = a0; x <= a1; x++) for (int q = b - 1; q <= b + 1; q++) bridgeAt(gx + x, F, gz + q);
                    for (int z = Math.min(b, mid); z <= Math.max(b, mid); z++) for (int q = mid - 1; q <= mid + 1; q++) bridgeAt(gx + q, F, gz + z);
                } else {
                    a0 = side == 2 ? 0 : mid; a1 = side == 2 ? mid : CELL - 1; b = port;
                    for (int z = a0; z <= a1; z++) for (int q = b - 1; q <= b + 1; q++) bridgeAt(gx + q, F, gz + z);
                    for (int x = Math.min(b, mid); x <= Math.max(b, mid); x++) for (int q = mid - 1; q <= mid + 1; q++) bridgeAt(gx + x, F, gz + q);
                }
            }
        for (int x = 13; x <= 18; x++) for (int z = 13; z <= 18; z++) bridgeAt(gx + x, F, gz + z);
        // railings where a bridge has nothing beside it
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++) {
                BlockPos at = new BlockPos(gx + x, F, gz + z);
                if (!L.getBlockState(at).is(CollectiveBlocks.FLOOR_SLABS)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos n = at.relative(d);
                    if (L.getBlockState(n).isAir() && L.getBlockState(n.above()).isAir() && !(unsafe && r.nextInt(5) == 0))
                        extra(at.getX(), F + 1, at.getZ(), s(CollectiveBlocks.RAILING).setValue(HorizontalDirectionalBlock.FACING, d.getOpposite()));
                }
            }
    }

    boolean bridge(Plan p, int x, int z) {
        return false;
    }

    void bridgeAt(int x, int y, int z) {
        set(x, y, z, s(CollectiveBlocks.FLOOR_SLABS));
    }

    /**
     * A straight stairwell along z at x 26-28 from {@code y0} up to {@code y1}, from a corridor off the middle. Its top is a door out
     * to Level 0 ({@code exit}), the landing of the endless stair ({@code loop}), or (up to the plaza) open to the sky.
     */
    void stair(int cx, int cz, Plan p, int x0, int y0, int y1, boolean exit, boolean loop) {
        int gx = cx * CELL, gz = cz * CELL, rise = y1 - y0;
        int zs = 4, ze = zs + rise;                                                     // the run: one block up per block along
        if (ze > CELL - 3) { ze = CELL - 3; rise = ze - zs; y1 = y0 + rise; }
        // a corridor from the middle to the foot
        for (int x = Math.min(x0, CELL / 2); x <= Math.max(x0 + 2, CELL / 2); x++)
            for (int z = zs - 3; z <= zs - 1; z++) clear(gx + x, y0, gz + z, 4);
        for (int z = zs - 3; z <= CELL / 2; z++) for (int x = CELL / 2 - 1; x <= CELL / 2 + 1; x++) clear(gx + x, y0, gz + z, 4);
        for (int k = 0; k <= rise; k++) {
            int z = zs + k, y = y0 + k;
            for (int x = x0 - 1; x <= x0 + 3; x++) {
                boolean side = x == x0 - 1 || x == x0 + 3;
                for (int dy = 0; dy <= 5; dy++) set(gx + x, y + dy, gz + z, side || dy == 5 ? s(CollectiveBlocks.CONCRETE_BOARD) : Blocks.AIR.defaultBlockState());
                if (!side) set(gx + x, y, gz + z, s(CollectiveBlocks.STAIRS).setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM));
                if (!side) set(gx + x, y - 1, gz + z, s(CollectiveBlocks.CONCRETE));
            }
            if (k % 6 == 3) extra(gx + x0 + 1, y + 4, gz + z, s(CollectiveBlocks.BULB));
        }
        int top = y0 + rise + 1, tz = ze + 1;
        boolean closed = exit || loop;                                                  // a landing in a closed stairwell, or out onto the plaza
        for (int x = x0 - 1; x <= x0 + 3; x++)
            for (int z = tz; z <= tz + 1; z++)
                for (int dy = -1; dy <= 5; dy++) {
                    boolean shell = dy == -1 || closed && (dy == 5 || x == x0 - 1 || x == x0 + 3 || z == tz + 1);
                    set(gx + x, top + dy, gz + z, shell ? s(CollectiveBlocks.CONCRETE_BOARD) : Blocks.AIR.defaultBlockState());
                }
        if (exit) {
            extra(gx + x0 + 1, top, gz + tz + 1, s(CollectiveBlocks.EXIT_DOOR).setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            extra(gx + x0 + 1, top + 1, gz + tz + 1, s(CollectiveBlocks.EXIT_DOOR_TOP).setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            // mounted on the wall above the door (the door's own wall, to the south), only where there is one
            if (closed) extra(gx + x0 + 1, top + 2, gz + tz, s(CollectiveBlocks.EMERGENCY_LIGHT).setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        }
        if (loop) for (int x = x0; x <= x0 + 2; x++) extra(gx + x, top, gz + tz, s(CollectiveBlocks.LOOP));
    }

    void clear(int x, int y, int z, int h) {
        if (!L.getBlockState(new BlockPos(x, y, z)).isAir() || L.getBlockState(new BlockPos(x, y + 1, z)).isAir()) {
            set(x, y, z, s(CollectiveBlocks.FLOOR));
            for (int dy = 1; dy <= h; dy++) set(x, y + dy, z, Blocks.AIR.defaultBlockState());
            set(x, y + h + 1, z, s(CollectiveBlocks.CONCRETE));
        }
    }

    /** A stairwell down to the tunnels, at x 3-5. */
    void stairDown(int cx, int cz, Plan p) {
        int gx = cx * CELL, gz = cz * CELL, x0 = 3, rise = MAIN - UNDER, zs = 3;
        if (zs + rise > CELL - 2) rise = CELL - 2 - zs;
        int drop = MAIN - UNDER;
        // the shaft: steps down along z; the last steps reach the tunnel floor (a short ladder covers what's left)
        for (int x = Math.min(x0, CELL / 2); x <= Math.max(x0 + 2, CELL / 2); x++) for (int z = zs - 2; z <= zs; z++) clear(gx + x, MAIN, gz + z, 4);
        for (int z = zs - 2; z <= CELL / 2; z++) for (int x = CELL / 2 - 1; x <= CELL / 2 + 1; x++) clear(gx + x, MAIN, gz + z, 4);
        for (int k = 1; k <= rise; k++) {
            int z = zs + k, y = MAIN - k;
            for (int x = x0 - 1; x <= x0 + 3; x++) {
                boolean side = x == x0 - 1 || x == x0 + 3;
                for (int dy = 0; dy <= 5; dy++) set(gx + x, y + dy, gz + z, side || dy == 5 ? s(CollectiveBlocks.ROCK) : Blocks.AIR.defaultBlockState());
                if (!side) set(gx + x, y, gz + z, s(CollectiveBlocks.STAIRS).setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.BOTTOM));
            }
            if (k % 7 == 0) extra(gx + x0 + 1, y + 4, gz + z, s(CollectiveBlocks.BULB));
        }
        int bottomY = MAIN - rise, bz = zs + rise + 1;
        // the rest of the way: a ladder shaft to the tunnel, then a passage to the cell's tunnel cross
        for (int y = UNDER + 1; y <= bottomY + 3; y++)
            for (int x = x0 - 1; x <= x0 + 3; x++)
                for (int z = bz - 1; z <= bz + 1; z++) {
                    boolean side = x == x0 - 1 || x == x0 + 3 || z == bz + 1;
                    set(gx + x, y, gz + z, side ? s(CollectiveBlocks.ROCK) : Blocks.AIR.defaultBlockState());
                }
        for (int y = UNDER + 1; y < bottomY + 1; y++) set(gx + x0 + 1, y, gz + bz, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
        set(gx + x0 + 1, UNDER, gz + bz, s(CollectiveBlocks.ROCK));
        for (int x = x0; x <= CELL / 2; x++) for (int z = bz - 1; z <= bz; z++) clearU(gx + x, gz + z);
        for (int z = Math.min(bz, CELL / 2); z <= Math.max(bz, CELL / 2); z++) for (int x = CELL / 2 - 1; x <= CELL / 2; x++) clearU(gx + x, gz + z);
    }

    void clearU(int x, int z) {
        BlockPos f = new BlockPos(x, UNDER, z);
        if (L.getBlockState(f.above()).is(Blocks.LADDER)) return;
        set(x, UNDER, z, s(CollectiveBlocks.ROCK));
        for (int dy = 1; dy <= 3; dy++) if (!L.getBlockState(f.above(dy)).is(Blocks.LADDER)) set(x, UNDER + dy, z, Blocks.AIR.defaultBlockState());
        if (L.getBlockState(f.above(4)).isAir()) set(x, UNDER + 4, z, s(CollectiveBlocks.ROCK));
    }

    /** The surveyors' camp: a room off the corridors with cots, lamps, their map board, a stash of their notes. */
    void camp(int cx, int cz, Plan p, Random r) {
        int gx = cx * CELL, gz = cz * CELL, F = MAIN;
        int x0 = 18, z0 = 18;
        for (int x = x0; x < x0 + 10; x++)
            for (int z = z0; z < z0 + 10; z++) {
                boolean edge = x == x0 || z == z0 || x == x0 + 9 || z == z0 + 9;
                boolean door = (x == x0 + 4 || x == x0 + 5) && z == z0;
                set(gx + x, F, gz + z, s(CollectiveBlocks.FLOOR));
                for (int dy = 1; dy <= 4; dy++) set(gx + x, F + dy, gz + z, edge && !(door && dy <= 3) ? s(CollectiveBlocks.CONCRETE_BOARD) : Blocks.AIR.defaultBlockState());
                set(gx + x, F + 5, gz + z, s(CollectiveBlocks.CONCRETE));
            }
        for (int z = CELL / 2; z <= z0; z++) for (int x = x0 + 4; x <= x0 + 5; x++) clear(gx + x, F, gz + z, 3);
        for (int k = 0; k < 3; k++) extra(gx + x0 + 1 + k * 3, F + 1, gz + z0 + 8, s(CollectiveBlocks.COT).setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        extra(gx + x0 + 8, F + 1, gz + z0 + 2, s(CampGear.CAMP_LANTERN));
        extra(gx + x0 + 1, F + 1, gz + z0 + 2, s(CampGear.CAMP_LANTERN));
        extra(gx + x0 + 9 - 1, F + 2, gz + z0 + 5, s(CollectiveBlocks.MAP_BOARD).setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        extra(gx + x0 + 1, F + 2, gz + z0 + 5, s(CollectiveBlocks.SURVEY_NOTE).setValue(HorizontalDirectionalBlock.FACING, Direction.EAST).setValue(CollectiveBlocks.NOTE, 7));
        extra(gx + x0 + 3, F + 2, gz + z0 + 8, s(CollectiveBlocks.SURVEY_NOTE).setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(CollectiveBlocks.NOTE, 0));
        extra(gx + x0 + 7, F + 1, gz + z0 + 7, s(CampGear.STASH).setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        campStash = new BlockPos(gx + x0 + 7, F + 1, gz + z0 + 7);
    }

    BlockPos campStash;

    // ---------------------------------------------------------------- the plaza above (plaza sectors)

    void upper(int cx, int cz) {
        int sx = sectorX(cx), sz = sectorX(cz);
        if (style(seed, sx, sz) != Style.PLAZA) return;
        boolean cyl = landmark(seed, sx, sz) == Landmark.CYLINDER_PLAZA;
        int gx = cx * CELL, gz = cz * CELL, F = UPPER;
        int lx = Math.floorMod(cx, SECTOR), lz = Math.floorMod(cz, SECTOR);
        int sgx = sx * SECTOR * CELL, sgz = sz * SECTOR * CELL, size = SECTOR * CELL;
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++) {
                int wx = gx + x, wz = gz + z, ax = wx - sgx, az = wz - sgz;
                boolean rim = ax < 2 || az < 2 || ax >= size - 2 || az >= size - 2;
                set(wx, F, wz, s(Math.floorMod(ax / 4 + az / 4, 2) == 0 ? CollectiveBlocks.FLOOR_SLABS : CollectiveBlocks.FLOOR));
                if (rim) for (int y = F + 1; y < L.getMaxY(); y++) set(wx, y, wz, s(CollectiveBlocks.CONCRETE_BOARD));   // open to the sky: the rim walls go all the way up
                // the long low walls and benches of a courtyard
                else if (!cyl && Math.floorMod(ax, 40) == 20 && Math.floorMod(az, 40) < 24 && Math.floorMod(az, 40) > 4) for (int y = F + 1; y <= F + 3; y++) set(wx, y, wz, s(CollectiveBlocks.CONCRETE));
                if (Math.floorMod(wx, 7) == 3 && Math.floorMod(wz, 7) == 3) set(wx, F + 6, wz, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 12));
                if (cyl) cylinders(wx, wz, ax, az, size);
            }
    }

    /** The cylinder plaza: drum-topped towers on stalks round a sunken circle with steps down to a grate. */
    void cylinders(int wx, int wz, int ax, int az, int size) {
        int F = UPPER;
        double cxp = size / 2.0, czp = size / 2.0;
        double dc = Math.hypot(ax - cxp, az - czp);
        if (dc < 22) {                                                                  // the pit: rings of steps down
            int depth = dc < 6 ? 6 : dc < 10 ? 4 : dc < 14 ? 3 : dc < 18 ? 2 : dc < 21 ? 1 : 0;
            if (depth > 0) {
                for (int y = F - depth + 1; y <= F; y++) set(wx, y, wz, Blocks.AIR.defaultBlockState());
                set(wx, F - depth, wz, dc < 3 ? Blocks.IRON_BARS.defaultBlockState() : s(CollectiveBlocks.FLOOR));
                if (dc < 3) for (int y = F - depth - 6; y < F - depth; y++) set(wx, y, wz, Blocks.AIR.defaultBlockState());
            }
            if (Math.abs(dc - 21.5) < 0.6) set(wx, F + 1, wz, s(CollectiveBlocks.CONCRETE));      // its rim
            return;
        }
        int[][] towers = {{60, 70, 26}, {190, 60, 32}, {70, 190, 22}, {180, 185, 36}, {128, 40, 28}, {40, 128, 24}};
        for (int[] t : towers) {
            double d = Math.hypot(ax - t[0], az - t[1]);
            int top = F + t[2];
            if (d < 4) for (int y = F + 1; y < top; y++) set(wx, y, wz, s(y % 7 == 0 ? CollectiveBlocks.CONCRETE_STAINED : CollectiveBlocks.CONCRETE));
            if (d < 11) for (int y = top; y < top + 7; y++) set(wx, y, wz, s(y == top + 3 ? CollectiveBlocks.CONCRETE_DARK : CollectiveBlocks.CONCRETE));
            if (d < 8 && d >= 4) for (int y = top - 9; y < top - 6; y++) set(wx, y, wz, s(CollectiveBlocks.CONCRETE));     // a lower collar
        }
    }

    // ---------------------------------------------------------------- lights, by style (with the failing ones in unsafe sectors)

    void lights(int cx, int cz, Plan main, Plan under) {
        int gx = cx * CELL, gz = cz * CELL;
        int sx = sectorX(cx), sz = sectorX(cz);
        Style st = style(seed, sx, sz);
        boolean unsafe = unsafe(seed, sx, sz);
        Random r = new Random(hash(seed, cx, cz, 33));
        for (int x = 0; x < CELL; x++)
            for (int z = 0; z < CELL; z++) {
                int wx = gx + x, wz = gz + z;
                if (main.open(x, z) || (st == Style.VOID && L.getBlockState(new BlockPos(wx, MAIN, wz)).is(CollectiveBlocks.FLOOR_SLABS))) {
                    int h = main.h[x][z], top = MAIN + h;
                    boolean failing = unsafe && r.nextInt(3) == 0;
                    switch (st) {
                        case BULBS, PLAZA -> { if (Math.floorMod(wx, 6) == 0 && Math.floorMod(wz, 6) == 0) bulb(wx, top, wz, failing); }
                        case DARK -> { if (Math.floorMod(wx, 19) == 0 && Math.floorMod(wz, 17) == 0) bulb(wx, top, wz, failing); }
                        case INSTITUTION -> { if (Math.floorMod(wx, 4) == 1 && Math.floorMod(wz, 4) == 1)
                            set(wx, top + 1, wz, s(CollectiveBlocks.FLUORESCENT).setValue(CollectiveBlocks.FAILING, failing || r.nextInt(12) == 0)); }
                        case WARD -> { if (Math.floorMod(wx, 8) == 4 && Math.floorMod(wz, 8) == 4) bulb(wx, top, wz, false); }
                        case PILLAR_HALL -> { if (Math.floorMod(wz, 10) == 6 && Math.floorMod(wx, 3) == 0) set(wx, top + 1, wz, s(CollectiveBlocks.SKYLIGHT)); }
                        case CISTERN -> {
                            // a red lamp fixed to a wall (never hanging in the open): on the block beside it, facing away from it
                            Direction wall = wallBeside(main, x, z);
                            if (wall != null && h >= 3 && Math.floorMod(wx * 7 + wz * 13, 17) == 0)
                                extra(wx, top - 1, wz, s(CollectiveBlocks.EMERGENCY_LIGHT).setValue(HorizontalDirectionalBlock.FACING, wall.getOpposite()));
                        }
                        case MINE -> { if (Math.floorMod(wx * 3 + wz, 41) == 0) bulb(wx, top, wz, failing); }
                        case VOID -> { if (Math.floorMod(wx, 11) == 0 && Math.floorMod(wz, 11) == 0) set(wx, MAIN + 3, wz, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 9)); }
                    }
                }
                if (under.open(x, z) && Math.floorMod(wx * 7 + wz * 3, 53) == 0) bulb(wx, UNDER + under.h[x][z], wz, unsafe && r.nextInt(2) == 0);
            }
    }

    void bulb(int x, int y, int z, boolean failing) {
        if (L.getBlockState(new BlockPos(x, y, z)).isAir())
            set(x, y, z, s(CollectiveBlocks.BULB).setValue(CollectiveBlocks.FAILING, failing).setValue(CollectiveBlocks.LIT, true));
    }
}
