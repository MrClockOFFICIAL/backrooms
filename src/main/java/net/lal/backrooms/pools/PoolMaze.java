package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.maze.MazeGrid;

/**
 * The plan of the Poolrooms' maze [22 Dec]: rooms of the photo families, small rooms and lookalike junctions joined by narrow turning passages, a region (128 x 128 blocks) at
 * a time from the seed alone. No blocks and no game code here: {@link MazeRooms} turns a plan into columns. The maze itself is {@link MazeGrid}, shared with the Studio.
 *
 * <p>Some regions are not a maze but one big open space, as they were before it (see {@link #open}): those have two or three ways in, all told. No two of them touch, not even at a
 * corner, so the mazes round them always join up.
 */
public final class PoolMaze extends MazeGrid<PoolMaze.Space> {
    /** What a room is. The fixed ones stand where something else needs them (a stairwell, a ladder, the place you come in). */
    public enum Kind {
        START(3, 'S'), WELL(3, 'W'), LADDER(2, 'L'), FALL(2, 'F'), BASIN(3, 'O'), STACK(4, 'X'), EXIT(1, 'E'),
        POOL(3, 'p'), FLOOD(3, 'f'), COURT(3, 'c'), TUNNEL(3, 't'), VAULT(3, 'v'), TERRACE(3, 'r'), MINT(3, 'm'), FOREST(3, 'o'), BASINS(3, 'b'), BATH(3, 'd'),
        HALL(3, 'H'), GREAT(4, 'G'), JUNCTION(6, 'J'), PLUNGE(2, 'g'), CLOSET(1, 'k'), VESTIBULE(2, 'e'),
        SHOWERS(3, 's'), LOCKERS(3, 'l'), CUBICLES(3, 'u'), STAIRWELL(2, 'z'), PUMPS(2, 'q'),
        // the one-of-a-kind areas, each with its size in nodes (a node is four blocks)
        LOCKER_LABYRINTH("the Locker Labyrinth", 8, 7), SHOWER_HALL("the Shower Hall", 8, 3), PUMP_HEART("the Pump Heart", 5, 5), CISTERN("the Cistern", 8, 8),
        OVERFLOW("the Overflow Channel", 9, 2), VIEWING_GALLERY("the Viewing Gallery", 6, 3), MIRROR_POOL("the Mirror Pool", 8, 8), TUBE_MAZE("the Tube Maze", 8, 8),
        STEAM("the Steam Corridors", 5, 4), LOST_PROPERTY("the Lost Property Office", 3, 3), CLOCK_ROOM("the Clock Room", 2, 2), FLOODED_STAIR("the Flooded Stairwell", 6, 2),
        TILE_STORE("the Tile Store", 4, 3), QUIET_ROOM("the Quiet Room", 2, 2), ROPE_ROOM("the Lane Rope Room", 3, 3), DIVING_BELL("the Diving Bell", 4, 4),
        NURSERY("the Nursery Pools", 5, 4), GUARD_OFFICE("the Lifeguard Office", 4, 3), DRAIN_CHAPEL("the Drain Chapel", 5, 3), ENDLESS_BENCH("the Endless Bench", 14, 1);

        /** A unique area's name for /backrooms where, or null. */
        public final String title;
        final int long_, wide;

        Kind(String title, int l, int w) {
            exits = 3;
            letter = 'U';
            this.title = title;
            long_ = l;
            wide = w;
        }

        public final int exits;
        final char letter;

        Kind(int exits, char letter) {
            this.exits = exits;
            this.letter = letter;
            title = null;
            long_ = wide = 0;
        }

        /** Whether it lies in the dark below the main floor, down a stair [ANSWER 22 Dec]. */
        public boolean below() {
            return this == CISTERN || this == MIRROR_POOL || this == TUBE_MAZE;
        }

        public boolean unique() {
            return title != null;
        }

        public boolean fixed() {
            return ordinal() <= EXIT.ordinal();
        }

        /** A room of one of the photo families. */
        public boolean family() {
            return ordinal() >= POOL.ordinal() && ordinal() <= GREAT.ordinal();
        }

        public boolean small() {
            return ordinal() >= PLUNGE.ordinal() && title == null;
        }
    }

    /** How a dead end ends: a bare wall, a drain in the floor, a grille in the wall, a pool that fills it. */
    public static final int END_WALL = 0, END_DRAIN = 1, END_GRILLE = 2, END_POOL = 3;

    /** What shapes a plan. Saved with a region when its first cell is built, so a changed config never splits one. */
    public static final class Params extends Shape {
        /** How many of the rooms are of the region's own family, and how many are small or lookalike junctions (shares); how often a room is a big hall. */
        public double own = 0.65, small = 0.22, junction = 0.09, hall = 0.06;
        /** How often a straight stretch of passage that could be something else is: low, a crawl culvert, an underwater way, a catwalk, up and over a stair, one-way. */
        public double low = 0.25, culvert = 0.15, swim = 0.35, catwalk = 0.15, stairs = 0.15, oneWay = 0.10;

        /** How much of the ground may be left to passages: more pool rooms are fitted in until it is no more [BRIEF 23 Dec: "less halls, more pools"; ANSWER 23 Dec: about 30%]. 1: none are (plans from before that). */
        public double halls = 0.30;
        /** How many stretches of passage have water: a gutter down one side (two in three of them) or shin-deep from wall to wall [ANSWER 23 Dec: "Water in the halls too"]. */
        public double wet = 0.70;
        /** How many great pool halls, 40 to 60 blocks wide, a region has [ANSWER 23 Dec]: a whole number and a chance of one more. 0 in plans from before them. */
        public double great = 1.0;

        {
            sight = 28;
        }

        public String save() {
            return maxExits + "," + sight + "," + deadEnds + "," + loops + "," + own + "," + small + "," + junction + "," + hall + "," + low + "," + culvert + "," + swim + "," + catwalk + "," + stairs + "," + oneWay + "," + halls + "," + wet + "," + great;
        }

        public static Params load(String s) {
            Params p = new Params();
            String[] q = s.split(",");
            p.maxExits = Integer.parseInt(q[0]);
            p.sight = Integer.parseInt(q[1]);
            p.deadEnds = Double.parseDouble(q[2]);
            p.loops = Double.parseDouble(q[3]);
            p.own = Double.parseDouble(q[4]);
            p.small = Double.parseDouble(q[5]);
            p.junction = Double.parseDouble(q[6]);
            p.hall = Double.parseDouble(q[7]);
            p.low = Double.parseDouble(q[8]);
            p.culvert = Double.parseDouble(q[9]);
            p.swim = Double.parseDouble(q[10]);
            p.catwalk = Double.parseDouble(q[11]);
            p.stairs = Double.parseDouble(q[12]);
            p.oneWay = Double.parseDouble(q[13]);
            p.halls = q.length > 14 ? Double.parseDouble(q[14]) : 1;
            p.wet = q.length > 15 ? Double.parseDouble(q[15]) : 0.45;
            p.great = q.length > 16 ? Double.parseDouble(q[16]) : 0;
            return p;
        }
    }

    public static final class Space extends MazeGrid.Room {
        public final Kind kind;
        /** The long way of a long room. */
        public final boolean alongX;

        Space(int id, Kind kind, int a, int b, int w, int d, long salt) {
            super(id, a, b, w, d, salt);
            this.kind = kind;
            alongX = w > d || w == d && (salt & 1) == 0;
        }
    }

    /** What a straight stretch of passage is, instead of plain. The one-way ones: a ledge you drop from into deep water , and a door that shuts. */
    public enum Way { LOW, CULVERT, SWIM, CATWALK, STAIRS, DROP, SHUT;
        public boolean oneWay() {
            return ordinal() >= DROP.ordinal();
        }
    }

    /** A stretch of {@code n} nodes from (a, b) east or south. A one-way one leads that way, or back if {@code flip}. */
    public record Run(Way way, int a, int b, int n, boolean alongX, boolean flip) {}

    /** The special stretches, and which one (plus 1) a node is of. */
    public final List<Run> runs = new ArrayList<>();
    public final byte[][] run = new byte[N][N];

    /** A room that has to stand somewhere: what, and its rectangle of nodes. */
    public record Fixed(Kind kind, int a, int b, int w, int d) {}

    /** Which of the regions round this one are big open spaces: asked of the world, since it depends on the ground there being new. */
    public interface Open {
        boolean at(int rx, int rz);
    }

    public final Params params;

    /**
     * @param family the family most rooms of this region are of
     * @param unique the one-of-a-kind area this region has, or null
     * @param mouths where cells built before the maze can be walked into from this region: {node a, node b, side}
     */
    public PoolMaze(long seed, int rx, int rz, Params params, Kind family, Kind unique, List<Fixed> fixed, boolean[][] old, List<int[]> mouths, Open open) {
        super(seed, rx, rz, params, old, 0x9001L);
        this.params = params;
        for (int side = 0; side < 4; side++)
            for (int k : ways(seed, rx, rz, side, open)) {
                int a = side == 0 ? 0 : side == 1 ? N - 1 : k, b = side == 2 ? 0 : side == 3 ? N - 1 : k, c = k / CELL_NODES + 1;
                if (old != null && (side == 0 ? old[0][c] : side == 1 ? old[5][c] : side == 2 ? old[c][0] : old[c][5])) continue;     // (an old cell there: its own way in is among the mouths)
                gate(a, b, side);
            }
        for (int[] m : mouths) gate(m[0], m[1], m[2]);
        for (Fixed f : fixed) {
            for (int x = f.a; x < f.a + f.w; x++) for (int z = f.b; z < f.b + f.d; z++) if (owner[x][z] == HALL) owner[x][z] = SOLID;        // (a gate may open straight into it)
            if (free(f.a, f.b, f.w, f.d)) add(f.kind, f.a, f.b, f.w, f.d);
        }
        if (unique != null) unique(unique);
        if (params.great > 0) great();
        rooms(family);
        if (params.halls < 1) pools();
        passages();
        join();
        junctions();
        loops();
        prune(0);
        sightlines();
        count();
        runs();
    }

    // ------------------------------------------------------------------ open regions, and the ways between regions

    static double roll(long seed, int rx, int rz, long salt) {
        return (mix(seed, rx, rz, salt) >>> 11) / (double) (1L << 53);
    }

    /** Whether a region that could be one big open space is one: the lowest roll of those round it, so no two touch. */
    static boolean open(long seed, int rx, int rz, java.util.function.BiPredicate<Integer, Integer> could) {
        if (!could.test(rx, rz)) return false;
        double u = roll(seed, rx, rz, 0x0BE4L);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++)
            if ((i | j) != 0 && roll(seed, rx + i, rz + j, 0x0BE4L) < u && could.test(rx + i, rz + j)) return false;
        return true;
    }

    /** The two or three ways into an open region: {side, node along it}. Always at the nodes its own doorways have (12 to 15 mod 32). */
    static int[][] doors(long seed, int rx, int rz) {
        Random q = new Random(mix(seed, rx, rz, 0xD0025L));
        int n = 2 + q.nextInt(2), first = q.nextInt(4);
        int[][] out = new int[n][];
        for (int k = 0; k < n; k++) out[k] = new int[]{(first + (n == 2 ? k * (1 + q.nextInt(3)) : k + (k == 2 ? q.nextInt(2) : 0))) & 3, 3 + 8 * q.nextInt(4)};
        return out;
    }

    /** The nodes along a side of a region (0 west, 1 east, 2 north, 3 south) with a way to the next region. The same whichever of the two asks. */
    static List<Integer> ways(long seed, int rx, int rz, int side, Open open) {
        int ox = rx + DX[side], oz = rz + DZ[side];
        List<Integer> out = new ArrayList<>();
        if (open.at(rx, rz)) {
            for (int[] d : doors(seed, rx, rz)) if (d[0] == side) out.add(d[1]);
        } else if (open.at(ox, oz)) {
            for (int[] d : doors(seed, ox, oz)) if (d[0] == (side ^ 1)) out.add(d[1]);
        } else for (int k : openings(seed ^ 0x9001L, side == 1 ? ox : rx, side == 3 ? oz : rz, side >> 1)) out.add(k);
        return out;
    }

    // ------------------------------------------------------------------ rooms

    private Space add(Kind k, int a, int b, int w, int d) {
        Space s = new Space(spaces.size(), k, a, b, w, d, r.nextLong());
        s.cap = k == Kind.JUNCTION ? 4 + r.nextInt(3) : k == Kind.GREAT ? 4 + r.nextInt(3) : k == Kind.HALL || k.unique() ? 2 + r.nextInt(2) : k == Kind.STAIRWELL ? 2 : k.fixed() ? k.exits : 1 + r.nextInt(Math.min(k.exits, params.maxExits));
        spaces.add(s);
        fill(a, b, w, d, s.id);
        return s;
    }

    private static final Kind[] FAMILIES = {Kind.POOL, Kind.POOL, Kind.POOL, Kind.FLOOD, Kind.FLOOD, Kind.COURT, Kind.TUNNEL, Kind.VAULT, Kind.VAULT, Kind.TERRACE, Kind.MINT, Kind.FOREST,
            Kind.BASINS, Kind.BATH};

    private static final Kind[] SMALL = {Kind.PLUNGE, Kind.PLUNGE, Kind.CLOSET, Kind.CLOSET, Kind.CLOSET, Kind.CLOSET, Kind.VESTIBULE, Kind.VESTIBULE, Kind.VESTIBULE, Kind.SHOWERS, Kind.SHOWERS, Kind.LOCKERS,
            Kind.LOCKERS, Kind.CUBICLES, Kind.CUBICLES, Kind.STAIRWELL, Kind.STAIRWELL, Kind.PUMPS};

    /** The one-of-a-kind area: put down before anything else, never against the region's edge. */
    private void unique(Kind k) {
        for (int t = 0; t < 600; t++) {
            boolean along = r.nextBoolean();
            int x = along ? k.long_ : k.wide, z = along ? k.wide : k.long_, a = 1 + r.nextInt(N - x - 1), b = 1 + r.nextInt(N - z - 1);
            if (!free(a, b, x, z)) continue;
            add(k, a, b, x, z);
            return;
        }
    }

    /** The great pool halls: next, while there is room for them. */
    private void great() {
        int n = (int) params.great + (r.nextDouble() < params.great - (int) params.great ? 1 : 0);
        for (int k = 0; k < n; k++)
            for (int t = 0; t < 400; t++) {
                int x = 10 + r.nextInt(6), z = 10 + r.nextInt(6), a = r.nextInt(N - x + 1), b = r.nextInt(N - z + 1);       // 39 to 59 blocks
                if (!free(a, b, x, z)) continue;
                add(Kind.GREAT, a, b, x, z);
                break;
            }
    }

    private void rooms(Kind family) {
        List<Kind> want = new ArrayList<>();
        for (int n = 0; n < 30; n++) {
            double u = r.nextDouble();
            if ((u -= params.small) < 0) want.add(SMALL[r.nextInt(SMALL.length)]);
            else if ((u -= params.junction) < 0) want.add(Kind.JUNCTION);
            else if ((u -= params.hall) < 0) want.add(Kind.HALL);
            else want.add(r.nextDouble() < params.own ? family : FAMILIES[r.nextInt(FAMILIES.length)]);
        }
        want.sort((p, q) -> rank(p) - rank(q));                                             // the big ones first, or there is no room left for them
        for (Kind k : want)
            for (int t = 0; t < 40; t++) {
                boolean along = r.nextBoolean();
                int x, z;
                switch (k) {
                    case HALL -> { x = 7 + r.nextInt(3); z = 6 + r.nextInt(2); if (!along) { int q = x; x = z; z = q; } }                              // 23 to 35
                    case POOL -> { x = 4 + r.nextInt(2); z = 4 + r.nextInt(2); }                                                                       // 15 or 19
                    case FLOOD, FOREST -> { x = 4 + r.nextInt(2); z = 3 + r.nextInt(3); }
                    case COURT, TERRACE, BASINS -> { x = 5 + r.nextInt(2); z = 5; }                                                                    // 19 or 23
                    case BATH -> { x = 6; z = 6; }                                                                                                     // 23: one dome
                    case TUNNEL -> { int len = 4 + r.nextInt(3); x = along ? len : 4; z = along ? 4 : len; }                                           // 15 across
                    case VAULT -> { int len = 4 + r.nextInt(3); x = along ? len : 3; z = along ? 3 : len; }                                            // 11 across
                    case MINT -> { int len = 3 + r.nextInt(2); x = along ? len : 3; z = along ? 3 : len; }
                    case JUNCTION, PLUNGE -> { x = 2; z = 2; }
                    case SHOWERS, PUMPS -> { x = along ? 3 : 2; z = along ? 2 : 3; }
                    case LOCKERS -> { x = along ? 4 : 3; z = along ? 3 : 4; }
                    case CUBICLES -> { x = 4; z = 4; }
                    case STAIRWELL -> { x = along ? 4 : 2; z = along ? 2 : 4; }
                    case VESTIBULE -> { x = along ? 2 : 1; z = along ? 1 : 2; }
                    default -> { x = 1; z = 1; }
                }
                int a = r.nextInt(N - x + 1), b = r.nextInt(N - z + 1);
                if (!free(a, b, x, z) || k == Kind.STAIRWELL && (a == 0 || b == 0 || a + x == N || b + z == N)) continue;
                add(k, a, b, x, z);
                break;
            }
    }

    /** What fills the ground that would be passages: rooms with water in them, the bigger ones where they fit. */
    private static final Kind[] WET = {Kind.POOL, Kind.POOL, Kind.POOL, Kind.FLOOD, Kind.BASINS, Kind.BATH};

    /** Fits in more pool rooms, wherever there is room, until the passages have no more than their share; the narrow gaps get small deep pools. */
    private void pools() {
        int left = 0;
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (owner[a][b] == SOLID || owner[a][b] == HALL) left++;
        int most = (int) Math.round(params.halls * N * N);
        for (int t = 0; t < 4000 && left > most; t++) {
            Kind k = t < 3000 ? WET[r.nextInt(WET.length)] : Kind.PLUNGE;
            int x, z;
            switch (k) {
                case POOL -> { x = 4 + r.nextInt(2); z = 4 + r.nextInt(2); }
                case FLOOD -> { x = 4 + r.nextInt(2); z = 3 + r.nextInt(3); }
                case BASINS -> { x = 5 + r.nextInt(2); z = 5; }
                case BATH -> { x = 6; z = 6; }
                default -> { x = 2; z = 2; }
            }
            int a = r.nextInt(N - x + 1), b = r.nextInt(N - z + 1);
            if (!free(a, b, x, z) || crowds(a, b, x, z)) continue;
            add(k, a, b, x, z);
            left -= x * z;
        }
    }

    /** Whether a room here would stand right against one that can only be walked into in some places (a stairwell's ends, a landing): those keep a passage round them. */
    private boolean crowds(int a, int b, int w, int d) {
        for (Space s : spaces)
            if ((s.kind == Kind.STAIRWELL || s.kind.unique()) && a <= s.a + s.w && s.a <= a + w && b <= s.b + s.d && s.b <= b + d) return true;
        return false;
    }

    @Override
    protected boolean careful() {
        return params.halls < 1;
    }

    private static int rank(Kind k) {
        return k == Kind.HALL ? 0 : k == Kind.BATH ? 1 : k == Kind.COURT || k == Kind.TERRACE || k == Kind.BASINS ? 2 : k.family() || k == Kind.CUBICLES || k == Kind.LOCKERS ? 3 : k == Kind.JUNCTION || k == Kind.SHOWERS || k == Kind.STAIRWELL || k == Kind.PUMPS ? 4 : 5;
    }

    /** Never two ways straight across: rooms have doglegs behind most of their ways in. */
    @Override
    protected byte opening(Space s, Space t) {
        if (s != null && t != null) return DOORWAY;
        Space q = s != null ? s : t;
        if (q == null) return OPEN;
        if (q.kind == Kind.JUNCTION || q.kind == Kind.HALL || q.kind == Kind.GREAT || q.kind == Kind.VESTIBULE || q.kind.unique()) return DOOR;
        return r.nextInt(100) < 60 ? DOOR : DOORWAY;
    }

    /** Not in the corners of a family's room: a vault or a tube is solid there. */
    @Override
    protected boolean blocked(Space s, int a, int b, int side) {
        if (s != null && !s.kind.family()) return !mayEnter(s, a, b, side) || careful() && s.kind == Kind.OVERFLOW && (s.alongX ? b - s.b : a - s.a) > 0;      // (the weir is in the way of its second row)
        if (s == null) return false;
        int k = side < 2 ? b - s.b : a - s.a, len = side < 2 ? s.d : s.w;
        return k == 0 || k == len - 1;
    }

    /** Where a room can be walked into, in its own terms: u along its long way, v across. */
    private static boolean mayEnter(Space s, int a, int b, int side) {
        int u = s.alongX ? a - s.a : b - s.b, v = s.alongX ? b - s.b : a - s.a, L = s.alongX ? s.w : s.d;
        boolean end = side < 2 == s.alongX, low = (side & 1) == 0;                                // (an end of it, or a long side; the lower of the two)
        return switch (s.kind) {
            case STAIRWELL, FLOODED_STAIR, OVERFLOW, ENDLESS_BENCH -> end;
            case CISTERN, MIRROR_POOL, TUBE_MAZE -> !end && low;                                 // (the landing at the top of its stair)
            case VIEWING_GALLERY, LOST_PROPERTY, GUARD_OFFICE -> end ? v == 0 : low;
            case SHOWER_HALL -> !end || low;
            case DRAIN_CHAPEL -> end ? low : u <= L / 2;
            default -> true;
        };
    }

    @Override
    protected boolean mayBeLong(Space s) {
        return s.kind == Kind.HALL || s.kind == Kind.GREAT || s.kind == Kind.ENDLESS_BENCH;
    }

    /** The lookalike junctions: never fewer than four ways out, all the same. */
    private void junctions() {
        for (Space s : spaces) {
            if (s.kind != Kind.JUNCTION) continue;
            for (int[] w : walls()) {
                if (s.degree >= s.cap) break;
                Space p = space(w[0], w[1]), q = space(w[0] + DX[w[2]], w[1] + DZ[w[2]]);
                if ((p == s && q == null) || (q == s && p == null)) link(w[0], w[1], w[2], DOOR);
            }
        }
    }

    /** Turns some straight stretches of passage into low ones, culverts, underwater ways, catwalks, stairs up and over, and one-way ones. */
    private void runs() {
        List<int[]> all = new ArrayList<>();
        for (int ax = 0; ax < 2; ax++)
            for (int p = 0; p < N; p++)
                for (int q = 0, len = 0; q <= N; q++) {
                    if (q < N && straight(ax == 0 ? q : p, ax == 0 ? p : q, ax)) len++;
                    else {
                        if (len >= 2) all.add(new int[]{ax == 0 ? q - len : p, ax == 0 ? p : q - len, len, ax});
                        len = 0;
                    }
                }
        java.util.Collections.shuffle(all, r);
        for (int[] c : all) {
            int len = c[2], first = 0;
            double u = r.nextDouble();
            Way w;
            if (len >= 3 && r.nextDouble() < params.oneWay) w = r.nextBoolean() ? Way.DROP : Way.SHUT;
            else if (len >= 4 && r.nextDouble() < params.swim) w = Way.SWIM;
            else if (len >= 3 && r.nextDouble() < params.stairs) w = Way.STAIRS;
            else if (len >= 3 && r.nextDouble() < params.culvert) w = Way.CULVERT;
            else if (u < params.low) w = Way.LOW;
            else if (u < params.low + params.catwalk) w = Way.CATWALK;
            else continue;
            int n = switch (w) {
                case CULVERT -> Math.min(len, 3 + r.nextInt(2));
                case STAIRS, DROP -> Math.min(len, 5);
                case SWIM -> Math.min(len, 6);
                case SHUT -> 2;
                default -> len;
            };
            first = r.nextInt(len - n + 1);
            Run v = new Run(w, c[0] + (c[3] == 0 ? first : 0), c[1] + (c[3] == 1 ? first : 0), n, c[3] == 0, r.nextBoolean());
            runs.add(v);
            mark(v, runs.size());
            if (w.oneWay() && !joinedWithout()) {                                             // there must be another way round, that is not one-way either
                runs.removeLast();
                mark(v, 0);
            }
        }
    }

    private void mark(Run v, int k) {
        for (int i = 0; i < v.n; i++) run[v.a + (v.alongX ? i : 0)][v.b + (v.alongX ? 0 : i)] = (byte) k;
    }

    /** A passage node open to both sides along an axis, to passages, and shut to the others: nothing else there. */
    private boolean straight(int a, int b, int axis) {
        if (a < 1 || b < 1 || a >= N - 1 || b >= N - 1 || owner[a][b] != HALL) return false;
        for (int s = 0; s < 4; s++) {
            byte g = get(a, b, s);
            if (s >> 1 == axis ? g != OPEN || owner[a + DX[s]][b + DZ[s]] != HALL : g != WALL) return false;
        }
        for (End e : ends) if (e.a() == a && e.b() == b) return false;
        return run[a][b] == 0;
    }

    /** Whether everything is still joined up with every one-way stretch shut. */
    public boolean joinedWithout() {
        boolean[][] seen = new boolean[N][N];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        int all = 0, got = 0;
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (counts(a, b)) {
            all++;
            if (q.isEmpty() && got == 0) { q.add(new int[]{a, b}); seen[a][b] = true; got = 1; }
        }
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int s = 0; s < 4; s++) {
                int x = p[0] + DX[s], z = p[1] + DZ[s];
                if (x < 0 || z < 0 || x >= N || z >= N || seen[x][z] || !counts(x, z)) continue;
                if (get(p[0], p[1], s) == WALL && !(owner[x][z] >= 0 && owner[x][z] == owner[p[0]][p[1]])) continue;
                seen[x][z] = true;
                got++;
                q.add(new int[]{x, z});
            }
        }
        return got == all;
    }

    private boolean counts(int a, int b) {
        return (owner[a][b] >= 0 || owner[a][b] == HALL) && (run[a][b] == 0 || !runs.get(run[a][b] - 1).way.oneWay());
    }

    @Override
    protected int endKind(int n) {
        return new int[]{END_WALL, END_WALL, END_DRAIN, END_GRILLE, END_POOL}[r.nextInt(5)];
    }

    @Override
    protected char letter(Space s) {
        return s.kind.letter;
    }
}
