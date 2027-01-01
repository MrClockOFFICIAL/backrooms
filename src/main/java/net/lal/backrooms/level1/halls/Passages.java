package net.lal.backrooms.level1.halls;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.offices.OfficeProps;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The Corridors: a tight maze of pale passages, three storeys of it, standing high above the Halls and only to be got to through push doors ({@link Ways}). It's as wide
 * as the Halls are, block for block, and nothing in it moves. One of these is a 48 x 48 cell of it, always the same for the same seed and ways in: a grid of 6 x 6 places
 * a storey, 8 apart, some joined by passages 3 wide, some taken up by a room with no use.
 */
public final class Passages {
    public static final int BASE = 130, STOREYS = 3, STOREY = 5, N = 6, STEP = 8, CELL = Halls.CELL, LOW = BASE - 1, HIGH = STOREYS * STOREY;
    /** The rooms: what they're called, and how many places of the grid they take up. */
    public enum Room {
        BARBER(1, 1), OFFICE(1, 1), BRICK(1, 1), RUBBER(1, 1), DOORS(1, 1), WAITING(1, 1), TAP(1, 1), PAINTINGS(2, 1), INFIRMARY(2, 2);
        final int w, d;
        Room(int w, int d) { this.w = w; this.d = d; }
    }
    /** A room: its lowest corner inside (feet), how far it goes, and the place just inside its door, facing in. */
    public record Put(Room of, BlockPos at, int w, int d, BlockPos door, Direction in) {}

    /** Feet height on a storey. */
    public static int y(int storey) { return BASE + storey * STOREY; }
    public static boolean in(double y) { return y >= BASE - 2; }

    public final int i, j, x0, z0;
    public final List<Ways.Way> ways;
    public final List<Put> rooms = new ArrayList<>();
    public final List<Region.Shot> shots = new ArrayList<>();
    /** Somewhere to stand in a passage. */
    public BlockPos middle;
    private final long seed;
    private final Random r;
    private final BlockState[] at = new BlockState[CELL * CELL * HIGH];
    private final boolean[] open = new boolean[CELL * CELL * HIGH];
    /** What a place of the grid is: 0 a passage's, 1 a room's, 2 where a way in is, 3 nothing any more. */
    private final int[] use = new int[N * N * STOREYS];
    private final boolean[] keep = new boolean[N * N * STOREYS];
    /** Joined to the next one east, and south; and which of those no passage may be in (there's a flight of steps). */
    private final boolean[][] join = new boolean[2][N * N * STOREYS], shut = new boolean[2][N * N * STOREYS];

    private record Flight(int k, int m, int s, Direction up) {}

    private static int n(int k, int m, int s) { return (s * N + m) * N + k; }

    public Passages(long seed, int i, int j, List<Ways.Way> ways) {
        this.seed = seed;
        this.i = i;
        this.j = j;
        this.ways = ways;
        x0 = i * CELL;
        z0 = j * CELL;
        r = Halls.dice(seed, i, j, 600);
        List<int[]> long_ = new ArrayList<>();
        for (Ways.Way w : ways) {
            int k = (w.x() - x0) / STEP, m = Math.floorDiv(w.z(Ways.DEEP + 1) - z0, STEP), s = w.storey(), on = w.south() ? 1 : -1;
            use[n(k, m - on, s)] = 2;
            keep[n(k, m, s)] = true;
        }
        for (Ways.Way w : ways) {                                                                          // the long straight one that ends at the doors, where there's room for it
            int k = (w.x() - x0) / STEP, m = Math.floorDiv(w.z(Ways.DEEP + 1) - z0, STEP), s = w.storey(), on = w.south() ? 1 : -1, len = 0;
            while (len < 3 && m + on * (len + 1) >= 0 && m + on * (len + 1) < N && use[n(k, m + on * (len + 1), s)] == 0) len++;
            for (int q = 1; q <= len; q++) { keep[n(k, m + on * q, s)] = true; join[1][n(k, Math.min(m + on * q, m + on * (q - 1)), s)] = true; }
            if (len == 3) long_.add(new int[]{k, m, s, on});
        }
        for (int s = 0; s < STOREYS; s++) for (boolean west : new boolean[]{true, false}) {
            for (int q : links(seed, i, j, west, s)) keep[west ? n(0, q, s) : n(q, 0, s)] = true;
            for (int q : links(seed, west ? i + 1 : i, west ? j : j + 1, west, s)) keep[west ? n(N - 1, q, s) : n(q, N - 1, s)] = true;
        }
        List<Put> want = new ArrayList<>();
        int small = 5 + r.nextInt(3);
        if (r.nextInt(3) == 0) want.add(room(Room.INFIRMARY));
        if (r.nextInt(3) == 0) want.add(room(Room.PAINTINGS));
        Room[] ones = Arrays.stream(Room.values()).filter(q -> q.w == 1).toArray(Room[]::new);
        for (int q = 0; q < small; q++) want.add(room(ones[r.nextInt(ones.length)]));
        for (Put p : want) if (p != null) rooms.add(p);
        List<Flight> flights = new ArrayList<>();
        for (int s = 0; s < STOREYS - 1; s++) for (int q = 0, had = 0, need = 1 + r.nextInt(2); q < 400 && had < need; q++) {
            Flight f = new Flight(r.nextInt(N), r.nextInt(N), s, Direction.from2DDataValue(r.nextInt(4)));
            if (flight(f)) { flights.add(f); had++; }
        }
        for (int s = 0; s < STOREYS; s++) maze(s);
        for (int q = 0; q < 3; q++) prune();
        for (int s = 0; s < STOREYS; s++) for (int m = 0; m < N; m++) for (int k = 0; k < N; k++) dig(k, m, s);
        for (Flight f : flights) for (int t = 0; t < 5; t++) { int x = X(f.k) + f.up.getStepX() * (2 + t), z = Z(f.m) + f.up.getStepZ() * (2 + t); for (int e = -1; e <= 1; e++) for (int up = 0; up < 3; up++) hollow(x + e * f.up.getStepZ(), y(f.s) + t + up + (up == 2 && t == 4 ? 0 : 0), z + e * f.up.getStepX()); }
        for (Flight f : flights) for (int t = 0; t < 4; t++) for (int e = -1; e <= 1; e++) hollow(X(f.k) + f.up.getStepX() * (2 + t) + e * f.up.getStepZ(), y(f.s) + t + 3, Z(f.m) + f.up.getStepZ() * (2 + t) + e * f.up.getStepX());
        for (Put p : rooms) inside(p);
        shell();
        for (Flight f : flights) for (int t = 0; t < 5; t++) for (int e = -1; e <= 1; e++) set(X(f.k) + f.up.getStepX() * (2 + t) + e * f.up.getStepZ(), y(f.s) + t, Z(f.m) + f.up.getStepZ() * (2 + t) + e * f.up.getStepX(), HallBlocks.STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.up));
        lights(flights);
        for (Ways.Way w : ways) Ways.build(w, y(w.storey()), this::set);
        for (Put p : rooms) new Fit(p).out();
        for (int[] l : long_) straight(l[0], l[1], l[2], l[3]);
        for (int s = 0; s < STOREYS && middle == null; s++) for (int q = 0; q < N * N && middle == null; q++) if (use[s * N * N + q] == 0) middle = new BlockPos(X(q % N), y(s), Z(q / N));
    }

    private int X(int k) { return x0 + k * STEP + 4; }
    private int Z(int m) { return z0 + m * STEP + 4; }

    /** The two rows (or columns) where passages cross a cell's west (or north) side on a storey: the same whichever side asks. */
    static int[] links(long seed, int i, int j, boolean west, int s) {
        Random r = Halls.dice(seed, i, j, s, west ? 601 : 602);
        int a = r.nextInt(N), b = (a + 2 + r.nextInt(N - 3)) % N;
        return new int[]{a, b};
    }

    // ------------------------------------------------------------------ the plan

    /** Whether everything a storey's passages use still hangs together. */
    private boolean whole(int s) {
        int first = -1, all = 0;
        for (int q = 0; q < N * N; q++) if (use[s * N * N + q] == 0) { all++; first = q; }
        if (all == 0) return false;
        boolean[] been = new boolean[N * N];
        var q = new ArrayDeque<Integer>(List.of(first));
        been[first] = true;
        int got = 0;
        while (!q.isEmpty()) {
            int p = q.poll();
            got++;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int k = p % N + d.getStepX(), m = p / N + d.getStepZ();
                if (k < 0 || m < 0 || k >= N || m >= N || been[m * N + k] || use[n(k, m, s)] != 0 || shut[edge(d)][from(p % N, p / N, s, d)]) continue;
                been[m * N + k] = true;
                q.add(m * N + k);
            }
        }
        return got == all;
    }

    private static int edge(Direction d) { return d.getAxis() == Direction.Axis.X ? 0 : 1; }
    private static int from(int k, int m, int s, Direction d) { return n(k + Math.min(0, d.getStepX()), m + Math.min(0, d.getStepZ()), s); }

    /** Somewhere a room fits and cuts nothing off, with a passage to open on. */
    private Put room(Room of) {
        for (int t = 0; t < 60; t++) {
            boolean turn = r.nextBoolean();
            int w = turn ? of.d : of.w, d = turn ? of.w : of.d, k = r.nextInt(N - w + 1), m = r.nextInt(N - d + 1), s = r.nextInt(STOREYS);
            boolean ok = true;
            for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) ok &= use[n(k + a, m + b, s)] == 0 && !keep[n(k + a, m + b, s)];
            if (!ok) continue;
            for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) use[n(k + a, m + b, s)] = 1;
            if (whole(s)) for (int g = 0; g < 12; g++) {
                Direction out = Direction.from2DDataValue(r.nextInt(4));
                boolean x = out.getAxis() == Direction.Axis.X;
                if (of == Room.PAINTINGS && x == (w == 2)) continue;                                        // (you come in on its long side)
                int a = x ? (out == Direction.EAST ? w - 1 : 0) : r.nextInt(w), b = x ? r.nextInt(d) : (out == Direction.SOUTH ? d - 1 : 0), ok_ = k + a + out.getStepX(), om = m + b + out.getStepZ();
                if (ok_ < 0 || om < 0 || ok_ >= N || om >= N || use[n(ok_, om, s)] != 0) continue;
                keep[n(ok_, om, s)] = true;
                int dx = X(k + a) + (out == Direction.EAST ? 2 : out == Direction.WEST ? -3 : 0), dz = Z(m + b) + (out == Direction.SOUTH ? 2 : out == Direction.NORTH ? -3 : 0);
                return new Put(of, new BlockPos(X(k) - 3, y(s), Z(m) - 3), w * STEP - 2, d * STEP - 2, new BlockPos(dx, y(s), dz), out.getOpposite());
            }
            for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) use[n(k + a, m + b, s)] = 0;
        }
        return null;
    }

    private boolean flight(Flight f) {
        int k = f.k + f.up.getStepX(), m = f.m + f.up.getStepZ(), e = edge(f.up);
        if (k < 0 || m < 0 || k >= N || m >= N) return false;
        for (int s = f.s; s <= f.s + 1; s++) if (use[n(f.k, f.m, s)] != 0 || use[n(k, m, s)] != 0 || shut[e][from(f.k, f.m, s, f.up)] || join[e][from(f.k, f.m, s, f.up)]) return false;
        for (int s = f.s; s <= f.s + 1; s++) shut[e][from(f.k, f.m, s, f.up)] = true;
        if (!whole(f.s) || !whole(f.s + 1)) { for (int s = f.s; s <= f.s + 1; s++) shut[e][from(f.k, f.m, s, f.up)] = false; return false; }
        keep[n(f.k, f.m, f.s)] = keep[n(k, m, f.s + 1)] = true;
        return true;
    }

    /** Joins up a storey: a tree that likes long straight runs, and a few loops in it. */
    private void maze(int s) {
        record Edge(int e, int a, int b, double w) {}
        List<Edge> all = new ArrayList<>();
        double[][] run = new double[2][N];
        for (double[] q : run) for (int k = 0; k < N; k++) q[k] = r.nextDouble();
        for (int m = 0; m < N; m++) for (int k = 0; k < N; k++) for (int e = 0; e < 2; e++) {
            int o = e == 0 ? n(k + 1, m, s) : n(k, m + 1, s);
            if ((e == 0 ? k : m) == N - 1 || use[n(k, m, s)] != 0 || use[o] != 0 || shut[e][n(k, m, s)]) continue;
            all.add(new Edge(e, n(k, m, s), o, join[e][n(k, m, s)] ? -1 : r.nextDouble() + .8 * run[e][e == 0 ? m : k]));
        }
        all.sort((a, b) -> Double.compare(a.w, b.w));
        int[] root = new int[use.length];
        for (int q = 0; q < root.length; q++) root[q] = q;
        for (Edge q : all) {
            int a = q.a, b = q.b;
            while (root[a] != a) a = root[a];
            while (root[b] != b) b = root[b];
            if (a != b) { root[a] = b; join[q.e][q.a] = true; } else if (r.nextInt(100) < 12) join[q.e][q.a] = true;
        }
    }

    private int ends(int k, int m, int s) { return (k < N - 1 && join[0][n(k, m, s)] ? 1 : 0) + (k > 0 && join[0][n(k - 1, m, s)] ? 1 : 0) + (m < N - 1 && join[1][n(k, m, s)] ? 1 : 0) + (m > 0 && join[1][n(k, m - 1, s)] ? 1 : 0); }

    /** Most of the dead ends go. */
    private void prune() {
        for (int s = 0; s < STOREYS; s++) for (int m = 0; m < N; m++) for (int k = 0; k < N; k++) {
            if (use[n(k, m, s)] != 0 || keep[n(k, m, s)] || ends(k, m, s) != 1 || r.nextInt(10) >= 6) continue;
            use[n(k, m, s)] = 3;
            join[0][n(k, m, s)] = join[1][n(k, m, s)] = false;
            if (k > 0) join[0][n(k - 1, m, s)] = false;
            if (m > 0) join[1][n(k, m - 1, s)] = false;
        }
    }

    // ------------------------------------------------------------------ hollowing it out

    private boolean within(int x, int y, int z) { return x >= x0 && z >= z0 && x < x0 + CELL && z < z0 + CELL && y >= LOW && y < LOW + HIGH; }
    private int at(int x, int y, int z) { return ((y - LOW) * CELL + z - z0) * CELL + x - x0; }
    private void hollow(int x, int y, int z) { if (within(x, y, z)) open[at(x, y, z)] = true; }
    private void hollow(int xa, int za, int xb, int zb, int s, int high) { for (int x = Math.min(xa, xb); x <= Math.max(xa, xb); x++) for (int z = Math.min(za, zb); z <= Math.max(za, zb); z++) for (int up = 0; up < high; up++) hollow(x, y(s) + up, z); }
    private boolean open(int x, int y, int z) { return within(x, y, z) && open[at(x, y, z)]; }

    /** A block, air, or null where there's nothing at all (and nobody can see). */
    public BlockState get(int x, int y, int z) { return within(x, y, z) ? at[at(x, y, z)] : null; }
    private void set(int x, int y, int z, BlockState s) { if (within(x, y, z)) at[at(x, y, z)] = s == null ? Blocks.AIR.defaultBlockState() : s; }
    private boolean air(int x, int y, int z) { BlockState s = get(x, y, z); return s != null && s.isAir(); }

    private void dig(int k, int m, int s) {
        if (use[n(k, m, s)] != 0) return;
        int x = X(k), z = Z(m);
        hollow(x - 1, z - 1, x + 1, z + 1, s, 3);
        for (Ways.Way w : ways) if (w.storey() == s && w.x() == x && Math.floorDiv(w.z(Ways.DEEP + 1) - z0, STEP) == m) hollow(x - 1, z - 1, x + 2, z + 1, s, 3);
        if (k < N - 1 && join[0][n(k, m, s)]) hollow(x, z - 1, x + STEP, z + 1, s, 3);
        if (m < N - 1 && join[1][n(k, m, s)]) hollow(x - 1, z, x + 1, z + STEP, s, 3);
        if (k == 0) for (int q : links(seed, i, j, true, s)) if (q == m) hollow(x0, z - 1, x, z + 1, s, 3);
        if (m == 0) for (int q : links(seed, i, j, false, s)) if (q == k) hollow(x - 1, z0, x + 1, z, s, 3);
        if (k == N - 1) for (int q : links(seed, i + 1, j, true, s)) if (q == m) hollow(x, z - 1, x0 + CELL - 1, z + 1, s, 3);
        if (m == N - 1) for (int q : links(seed, i, j + 1, false, s)) if (q == k) hollow(x - 1, z, x + 1, z0 + CELL - 1, s, 3);
    }

    private void inside(Put p) {
        int s = (p.at.getY() - BASE) / STOREY;
        hollow(p.at.getX(), p.at.getZ(), p.at.getX() + p.w - 1, p.at.getZ() + p.d - 1, s, 3);
        Direction out = p.in.getOpposite();
        hollow(p.door.getX(), p.door.getZ(), p.door.getX() + out.getStepX() * 5, p.door.getZ() + out.getStepZ() * 5, s, 2);
    }

    private void shell() {
        for (int y = LOW; y < LOW + HIGH; y++) for (int z = z0; z < z0 + CELL; z++) for (int x = x0; x < x0 + CELL; x++) {
            if (open(x, y, z)) { set(x, y, z, null); continue; }
            boolean near = false;
            for (int a = -1; a <= 1 && !near; a++) for (int b = -1; b <= 1 && !near; b++) for (int c = -1; c <= 1 && !near; c++) near = open(x + a, y + b, z + c);
            if (!near) continue;
            int v = (int) Math.floorMod(Halls.hash(seed, x >> 2, z >> 2, y / STOREY, 603), 4L), up = Math.floorMod(y - BASE, STOREY);
            boolean grey = Halls.unit(seed, x >> 4, z >> 4, (y - BASE) / STOREY, 604) < .2;
            if (open(x, y + 1, z)) set(x, y, z, Halls.flat(HallBlocks.PALE_FLOOR, x, z, v));
            else set(x, y, z, Halls.wall(grey ? HallBlocks.CONCRETE : HallBlocks.PALE, x, z, Math.min(up, 3), open(x, y, z - 1) || open(x, y, z + 1), v));
        }
    }

    private void lights(List<Flight> flights) {
        for (int s = 0; s < STOREYS; s++) for (int m = 0; m < N; m++) for (int k = 0; k < N; k++) {
            if (use[n(k, m, s)] != 0) continue;
            boolean x = k < N - 1 && join[0][n(k, m, s)] || k > 0 && join[0][n(k - 1, m, s)];
            set(X(k), y(s) + 2, Z(m), Halls.batten(x, r.nextInt(100) < 78));
        }
        for (Flight f : flights) set(X(f.k), y(f.s) + 2, Z(f.m), Halls.batten(f.up.getAxis() == Direction.Axis.X, true));
    }

    // ------------------------------------------------------------------ the passage with the doors at its end

    /** As in the author's picture: seen from three places away, the doors at the far end, a big painting leaning on the right with its back half turned, timbers on the left. */
    private void straight(int k, int m, int s, int on) {
        int x = X(k), z = Z(m), y = y(s);
        Direction to = on > 0 ? Direction.NORTH : Direction.SOUTH, right = to.getClockWise();
        int rx = right.getStepX();
        for (int q = 0; q <= 3; q++) set(x, y + 2, z + on * STEP * q, Halls.batten(false, true));
        if (r.nextInt(3) < 2) lay(x + rx, y, z + on * 17, Halls.facing(HallBlocks.PAINTING, right.getOpposite()).setValue(HallBlocks.ART, r.nextInt(6)).setValue(HallBlocks.POSE, 1));
        lay(x - rx, y, z + on * 11, Halls.facing(HallBlocks.TIMBERS, right));
        lay(x - rx, y, z + on * 10, Halls.facing(HallBlocks.RUBBLE, to));
        for (int q = 17; q <= 23; q++) if (get(x, y - 1, z + on * q) != null) set(x, y - 1, z + on * q, Halls.flat(HallBlocks.PALE_FLOOR, x, z + on * q, 1));
        shots.add(new Region.Shot("11a", x + .5 - .3 * rx, y, z + .5 + on * 24.4, on > 0 ? 180 : 0, 0, 70));
    }

    private void lay(int x, int y, int z, BlockState s) { if (air(x, y, z)) set(x, y, z, s); }

    // ------------------------------------------------------------------ the rooms

    private static final Map<String, Block> NAMED = new java.util.concurrent.ConcurrentHashMap<>();
    static Block named(String n) { return NAMED.computeIfAbsent(n, q -> BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, q))); }

    /** Fits out a room. Everything's given as seen from its door: so far to the right (or left, less than 0), up, and in. */
    private final class Fit {
        final Put p;
        final Direction on, back, right, left;
        int lo, hi, deep;

        Fit(Put p) {
            this.p = p;
            on = p.in;
            back = on.getOpposite();
            right = on.getClockWise();
            left = right.getOpposite();
            while (has(hi + 1, 0)) hi++;
            while (has(lo - 1, 0)) lo--;
            while (has(0, deep + 1)) deep++;
        }

        BlockPos to(int r, int up, int in) { return p.door.offset(right.getStepX() * r + on.getStepX() * in, up, right.getStepZ() * r + on.getStepZ() * in); }
        boolean has(int r, int in) { BlockPos q = to(r, 0, in); return q.getX() >= p.at.getX() && q.getZ() >= p.at.getZ() && q.getX() < p.at.getX() + p.w && q.getZ() < p.at.getZ() + p.d; }
        void put(int r, int up, int in, BlockState s) { BlockPos q = to(r, up, in); set(q.getX(), q.getY(), q.getZ(), s); }
        void thing(int r, int up, int in, Block b, Direction d) { put(r, up, in, b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, d)); }
        void thing(int r, int up, int in, String n, Direction d) { thing(r, up, in, named(n), d); }
        void office(int r, int in, String n, Direction d) { var q = OfficeProps.spec(n); BlockPos a = to(r, 0, in); for (int k = 0; k < q.parts().size(); k++) { BlockPos o = a.offset(StudioProps.offset(q.parts().get(k), d)); set(o.getX(), o.getY(), o.getZ(), OfficeProps.state(n, d, k)); } }
        void lamp(int r, int in, boolean across, boolean lit) { put(r, 2, in, Halls.batten(across == (right.getAxis() == Direction.Axis.X), lit)); }
        /** Another wall, floor and ceiling. */
        void line(Block wall, Block floor, Block roof) {
            for (int a = lo - 1; a <= hi + 1; a++) for (int in = -1; in <= deep + 1; in++) for (int up = -1; up <= 3; up++) {
                BlockPos q = to(a, up, in);
                BlockState s = get(q.getX(), q.getY(), q.getZ());
                boolean side = a < lo || a > hi || in < 0 || in > deep;
                if (s == null || s.isAir() || !side && up >= 0 && up < 3) continue;
                Block b = up < 0 ? floor : up > 2 ? roof : wall;
                if (b == null || side && (up < 0 || up > 2)) continue;
                int v = (int) Math.floorMod(Halls.hash(seed, q.getX() >> 2, q.getZ() >> 2, 605), 4L);
                boolean alongX = (in < 0 || in > deep) == (right.getAxis() == Direction.Axis.X);
                put(a, up, in, up < 0 || up > 2 ? Halls.flat(b, q.getX(), q.getZ(), v) : Halls.wall(b, q.getX(), q.getZ(), up, alongX, v));
            }
        }
        void view(String n, double r, double in, float turn, float down, int fov) { BlockPos a = to(0, 0, 0); shots.add(new Region.Shot(n, a.getX() + .5 + right.getStepX() * r + on.getStepX() * in, a.getY(), a.getZ() + .5 + right.getStepZ() * r + on.getStepZ() * in, on.toYRot() + turn, down, fov)); }
        void painting(int r, int up, int in, Direction d, int pose) { put(r, up, in, Halls.facing(HallBlocks.PAINTING, d).setValue(HallBlocks.ART, Passages.this.r.nextInt(6)).setValue(HallBlocks.POSE, pose)); }

        void out() {
            Random r = Passages.this.r;
            switch (p.of) {
                case BARBER -> {
                    line(HallBlocks.PALE, null, HallBlocks.PALE);
                    thing(-1, 0, 2, HallBlocks.BARBER_CHAIR, back.getAxis() == Direction.Axis.X ? right : right); thing(0, 0, 4, HallBlocks.BARBER_CHAIR, right);
                    thing(1, 0, 5, "po_bin", back); thing(hi, 0, 3, "po_wet_floor_sign", back);
                    var ac = StudioProps.spec("ac_window");
                    if (ac != null) { BlockPos a = to(hi, 0, 2); for (int k = 0; k < ac.parts().size(); k++) { BlockPos o = a.offset(StudioProps.offset(ac.parts().get(k), left)); set(o.getX(), o.getY(), o.getZ(), StudioProps.state("ac_window", left, k)); } }
                    lamp(1, 4, false, true);
                    for (int in = 0; in <= deep; in++) if (in != 4) put(hi, 2, in, Halls.over(HallBlocks.CREAM_PIPE, on.getAxis() == Direction.Axis.X, in % 3 == 0));
                    view("11b", 0, -.6, 0, 10, 72);
                }
                case OFFICE -> {
                    office(0, deep, "desk_crt_saver", back); office(0, deep - 1, "chair", on); office(lo, deep, "files_a", back); office(hi, 1, "bin", left);
                    put(0, 2, 2, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
                    painting(hi, 1, 3, left, 0);
                    view("office", 0, -.4, 0, 8, 72);
                }
                case BRICK -> {
                    line(HallBlocks.BRICK, null, null);
                    for (int in = 1; in <= deep; in++) for (int a = lo; a <= hi; a++) if (in == 1 && a != lo || in == 3 && a != hi) for (int up = 0; up < 3; up++) { BlockPos q = to(a, up, in); put(a, up, in, Halls.wall(HallBlocks.BRICK, q.getX(), q.getZ(), up, right.getAxis() == Direction.Axis.X, 0)); }
                    put(lo, 2, 0, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
                    put(hi, 2, 5, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
                    view("brick", hi - .2, 4.6, -90, 4, 75);
                }
                case RUBBER -> {
                    line(HallBlocks.PADDING, HallBlocks.PADDING, HallBlocks.PADDING);
                    thing(0, 0, 3, HallBlocks.SUNK_CHAIR, right);
                    put(0, 2, 2, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
                    view("rubber", .2, -.4, 0, 14, 72);
                }
                case DOORS -> {
                    for (int a = lo; a <= hi; a++) { thing(a, 0, deep, Level1Blocks.DOOR, back); if (a == lo || a == hi || r.nextInt(3) > 0) thing(a, 0, deep - 1, Level1Blocks.DOOR, back); if (a > lo && a < hi && r.nextInt(3) == 0) thing(a, 0, deep - 2, Level1Blocks.DOOR, back); }
                    for (int in = 1; in < deep - 2; in++) { thing(lo, 0, in, Level1Blocks.DOOR, right); thing(hi, 0, in, Level1Blocks.DOOR, left); }
                    lamp(0, 2, true, true);
                    view("doors", 0, -.4, 0, 4, 72);
                }
                case WAITING -> {
                    for (int row = 1; row <= 3; row += 2) for (int a = lo + 1; a <= hi - 1; a++) thing(a, 0, row, "home_waiting_chair", right);
                    for (int a = lo + 1; a <= hi - 1; a++) for (int row = 1; row <= 3; row += 2) thing(a, 0, row, "home_waiting_chair", on);
                    thing(0, 2, deep, "l1_clock", back);
                    lamp(0, 2, true, true);
                    view("waiting", hi - .3, -.2, -28, 8, 75);
                }
                case TAP -> {
                    thing(0, 1, deep, "po_tap", back);
                    for (int[] q : new int[][]{{0, 0}, {-1, 0}, {1, 0}, {0, 1}, {1, 1}, {0, 2}}) if (has(q[0], deep - q[1])) put(q[0], 0, deep - q[1], HallBlocks.WATER.defaultBlockState().setValue(side(back), has(q[0], deep - q[1] - 1) && q[1] < (q[0] == 0 ? 2 : q[0] == 1 ? 1 : 0)).setValue(side(on), q[1] > 0).setValue(side(right), q[1] == 0 && q[0] < 1 || q[1] == 1 && q[0] == 0).setValue(side(left), q[1] == 0 && q[0] > -1 || q[1] == 1 && q[0] == 1));
                    lamp(0, 3, true, true);
                    view("tap", 0, -.2, 0, 10, 65);
                }
                case PAINTINGS -> {
                    for (int a = lo; a <= hi; a += 1 + r.nextInt(2)) painting(a, 1, deep, back, 0);
                    for (int in = 1; in < deep; in += 2) { painting(lo, 1, in, right, 0); painting(hi, 1, in, left, 0); }
                    for (int t = 0; t < 9; t++) { int a = lo + 1 + r.nextInt(hi - lo - 1), in = 1 + r.nextInt(deep - 1); if (a != 0) painting(a, 0, in, Direction.from2DDataValue(r.nextInt(4)), 2); }
                    for (int a = lo + 2; a < hi - 1; a += 5) painting(a, 0, deep, back, 1);
                    for (int a = lo + 2; a <= hi; a += 5) lamp(a, 3, true, true);
                    view("paintings", 0, -.6, 0, 8, 85);
                }
                case INFIRMARY -> {
                    int mid = (lo + hi) / 2, in = deep / 2;
                    office(mid, in + 1, "exam_bed", back);
                    for (int a = lo; a <= hi; a++) if (Math.abs(a) > 1 && a % 4 != 0) thing(a, 0, deep, HallBlocks.TABLE, back);
                    for (int q = 1; q < deep; q++) if (q % 5 != 0) { thing(lo, 0, q, HallBlocks.TABLE, right); thing(hi, 0, q, HallBlocks.TABLE, left); }
                    office(mid + 2, in, "trolley", left);
                    thing(mid - 3, 1, deep, OfficeProps.get("medicine"), back); thing(mid + 3, 1, deep, OfficeProps.get("medicine"), back);
                    for (int a = -1; a <= 1; a++) for (int q = -1; q <= 1; q++) lamp(mid + a * 5, in + q * 5, true, a == 0 && q == 0 || a != 0 && q != 0 && r.nextInt(3) == 0);
                    view("infirmary", 0, -.4, mid * 9f, 6, 80);
                }
            }
        }
    }

    private static net.minecraft.world.level.block.state.properties.BooleanProperty side(Direction d) { return switch (d) { case NORTH -> HallBlocks.NORTH; case SOUTH -> HallBlocks.SOUTH; case EAST -> HallBlocks.EAST; default -> HallBlocks.WEST; }; }
}
