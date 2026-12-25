package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.maze.MazeGrid;

/**
 * The plan of the redesigned Studio [22 Dec]: a maze of rooms and turning corridors, worked out a region (128 x 128 blocks) at a time from the seed alone. No blocks and no
 * game code here: {@link StudioRender} turns a plan into blocks.
 *
 * <p>The maze itself (the grid, passages, exits, dead ends, loops, sightlines) is {@link MazeGrid}; the rooms are chosen here.
 */
public final class StudioMaze extends MazeGrid<StudioMaze.Space> {
    public enum Kind {
        STAIR(4, 0), CARPET(3, 0), SPEAKER(3, 1), LONG(4, 2), ANTENNA(4, 3), VHS(2, 4), JUNCTION(6, 5), CLOSET(1, 6), CONTROL(1, 7), BOOTH(1, 8), GREEN(2, 9), CAGE(1, 10),
        /** [23 Dec] The working rooms, the big halls, and the strange ones: at most one of those in a region, and in very few regions. */
        DRUM(2, 11), PIANO(2, 12), ECHO(2, 13), ARCHIVE(3, 14), STORE(2, 15), REPAIR(1, 16), ORCHESTRA(3, 17), SET(3, 18), THEATRE(3, 19),
        AIRCON(1, 20), COPY(1, 21), CLOCKS(1, 22), LONE(1, 23), CHAIRS(1, 24),
        /** [23 Dec, with the three levels] More working rooms, the two great halls, and where a ladder comes up from the Rigging under a level. */
        FOLEY(2, 25), MASTER(1, 26), DUPE(2, 27), RADIO(1, 28), LAMPS(2, 29), DOCK(4, 30), LOT(4, 31), HATCH(2, 32);

        /** The most exits a room of this kind gets (the config can lower it). */
        public final int exits;
        final int order;

        Kind(int exits, int order) {
            this.exits = exits;
            this.order = order;
        }

        public boolean small() {
            return ordinal() >= CLOSET.ordinal() && ordinal() <= CAGE.ordinal();
        }

        public boolean working() {
            return ordinal() >= DRUM.ordinal() && ordinal() <= REPAIR.ordinal() || ordinal() >= FOLEY.ordinal() && ordinal() <= LAMPS.ordinal();
        }

        public boolean hall() {
            return ordinal() >= ORCHESTRA.ordinal() && ordinal() <= THEATRE.ordinal();
        }

        public boolean strange() {
            return ordinal() >= AIRCON.ordinal() && ordinal() <= CHAIRS.ordinal();
        }
    }

    /** How a dead end ends. */
    public static final int END_WALL = 0, END_LOCKED = 1, END_FIRE = 2, END_STAGE = 3, END_SUBURB = 4, END_STREET = 5;

    /** What shapes the plan. Saved with a region when its first cell is built, so a changed config never splits one. */
    public static final class Params extends Shape {
        public double decor = 1;
        /** carpet, speaker, small, long, antenna, vhs, junction; and since 23 Dec: working rooms, big halls */
        public double[] weights = {32, 25, 30, 4, 5, 1, 3, 16, 5};
        /** One region in this many has one of the strange rooms. 0: none do. */
        public int strangeEvery = 20;
        /** 1: ground planned before 23 Dec, which comes out exactly as it did then. 2: before the three levels, and as it did too. 3: since. */
        public int gen = 3;
        /** One region in this many has a Loading Dock, and one a Backlot. */
        public int dockEvery = 4, lotEvery = 4;

        /** What is not saved, as it is known without: the level, the cell where a ladder comes up through the floor (-1: none), whether the Rigging is over the rooms, the cell where
         * its own ladder goes on up (-1), and stretches of nodes to leave solid. */
        public int level = StudioLevels.MIDDLE, hatch = -1, ladder = -1;
        public boolean rig;
        public List<int[]> pipes = List.of();

        private static final int OLD_WEIGHTS = 7;

        public String save() {
            StringBuilder b = new StringBuilder(maxExits + "," + sight + "," + deadEnds + "," + loops + "," + decor);
            for (int k = 0; k < (gen < 2 ? OLD_WEIGHTS : weights.length); k++) b.append(',').append(weights[k]);
            if (gen >= 2) b.append(',').append(strangeEvery);
            if (gen >= 3) b.append(',').append(dockEvery).append(',').append(lotEvery);
            return b.toString();
        }

        public static Params load(String s) {
            Params p = new Params();
            String[] q = s.split(",");
            p.maxExits = Integer.parseInt(q[0]);
            p.sight = Integer.parseInt(q[1]);
            p.deadEnds = Double.parseDouble(q[2]);
            p.loops = Double.parseDouble(q[3]);
            p.decor = Double.parseDouble(q[4]);
            p.gen = q.length > 5 + OLD_WEIGHTS ? 2 : 1;
            if (p.gen < 2) { p.weights = java.util.Arrays.copyOf(p.weights, OLD_WEIGHTS); p.strangeEvery = 0; }
            for (int k = 0; k < p.weights.length && k + 5 < q.length; k++) p.weights[k] = Double.parseDouble(q[k + 5]);
            int more = 5 + p.weights.length;
            if (p.gen >= 2 && q.length > more) p.strangeEvery = Integer.parseInt(q[more]);
            if (p.gen >= 2 && q.length > more + 2) { p.gen = 3; p.dockEvery = Integer.parseInt(q[more + 1]); p.lotEvery = Integer.parseInt(q[more + 2]); }
            return p;
        }
    }

    /** A room, and what it is. */
    public static final class Space extends MazeGrid.Room {
        public final Kind kind;
        /** (The room with a copy of itself uses these too: the copy is at the {@code darkHigh} end.) A long hall: which end is the dark one (0 the low end, 1 the high end), and whether it runs along x. */
        public boolean alongX, darkHigh;

        Space(int id, Kind kind, int a, int b, int w, int d, long salt) {
            super(id, a, b, w, d, salt);
            this.kind = kind;
        }
    }

    public final Params params;
    private final int[] special;

    /**
     * @param stairs  the cells of this region (0..3, 0..3 as i * 4 + j) with a stairwell in their middle
     * @param old     which cells were built before the redesign (they are left alone and planned round): 6 x 6, the region's own 4 x 4 with one more all round; or null
     * @param mouths  the corridors of old cells that end at a cell of this region: {node a, node b, side}
     * @param special how many stage, Suburb and Street doors belong to this region
     */
    public StudioMaze(long seed, int rx, int rz, Params params, int[] stairs, boolean[][] old, List<int[]> mouths, int[] special) {
        super(seed, rx, rz, params, old, 0x3A2EL);
        this.params = params;
        this.special = special;
        for (int[] p : params.pipes) fill(p[0], p[1], p[2], p[3], OLD);
        borders(old, mouths);
        for (int c : stairs) {
            int a = c / 4 * CELL_NODES + 2, b = c % 4 * CELL_NODES + 2;
            if (free(a, b, 4, 4)) add(Kind.STAIR, a, b, 4, 4);
        }
        if (params.hatch >= 0) {
            int a = params.hatch / 4 * CELL_NODES + 3, b = params.hatch % 4 * CELL_NODES + 3;
            if (free(a, b, 2, 2)) add(Kind.HATCH, a, b, 2, 2);
        }
        rooms();
        passages();
        join();
        junctions();
        loops();
        prune(special[0] + special[1] + special[2]);
        darkHalls();
        sightlines();
        count();
    }

    private Space add(Kind k, int a, int b, int w, int d) {
        Space s = new Space(spaces.size(), k, a, b, w, d, r.nextLong());
        int most = k == Kind.STAIR || k == Kind.JUNCTION || k == Kind.LONG || k == Kind.ANTENNA ? k.exits : Math.min(k.exits, params.maxExits);
        s.cap = k == Kind.JUNCTION ? 4 + r.nextInt(3) : k == Kind.CARPET || k == Kind.SPEAKER ? 1 + r.nextInt(most) : most;
        spaces.add(s);
        fill(a, b, w, d, s.id);
        return s;
    }



    // ------------------------------------------------------------------ rooms

    /** How much an area leans towards one kind of room: a slow change over a few regions, 0.4 to 1.8. */
    private double lean(int k) {
        double x = rx / 2.3 + k * 17.31, z = rz / 2.3 - k * 9.17;
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0, v = 0;
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++)
            v += ((mix(seed, x0 + i, z0 + j, 0x1EA0L + k) >>> 11) / (double) (1L << 53)) * (i == 0 ? 1 - fx : fx) * (j == 0 ? 1 - fz : fz);
        return 0.4 + 1.4 * v;
    }

    private static final Kind[] WORKING = {Kind.DRUM, Kind.PIANO, Kind.ECHO, Kind.ARCHIVE, Kind.STORE, Kind.REPAIR}, HALLS = {Kind.ORCHESTRA, Kind.SET, Kind.THEATRE},
            WORKING_TOO = {Kind.DRUM, Kind.PIANO, Kind.ECHO, Kind.ARCHIVE, Kind.STORE, Kind.REPAIR, Kind.FOLEY, Kind.MASTER, Kind.DUPE, Kind.RADIO, Kind.LAMPS},
            STRANGE = {Kind.AIRCON, Kind.COPY, Kind.CLOCKS, Kind.LONE, Kind.CHAIRS};

    /** The strange room a region has, or null, as nearly all of them have none. */
    public static Kind strange(long seed, int rx, int rz, int every) {
        if (every <= 0) return null;
        long h = mix(seed, rx, rz, 0x57A6EL) >>> 1;
        return h % every == 0 ? STRANGE[(int) ((h / every) % STRANGE.length)] : null;
    }

    /** Whether a region has a Loading Dock, and whether it has a Backlot (both of them only if it is let have them, and there is room). */
    public static boolean dock(long seed, int rx, int rz, int every) {
        return every > 0 && Math.floorMod(mix(seed, rx, rz, 0xD0C4L) >>> 7, every) == 0;
    }

    public static boolean lot(long seed, int rx, int rz, int every) {
        return every > 0 && Math.floorMod(mix(seed, rx, rz, 0xBAC1L) >>> 7, every) == 0;
    }

    /** A great hall, before anything else can take its place. */
    private void great(Kind k, int longer, int shorter) {
        for (int t = 0; t < 600; t++) {
            boolean along = r.nextBoolean();
            int x = along ? longer : shorter, z = along ? shorter : longer, a = r.nextInt(N - x + 1), b = r.nextInt(N - z + 1);
            if (!free(a, b, x, z)) continue;
            Space s = add(k, a, b, x, z);
            s.alongX = along;
            s.darkHigh = r.nextBoolean();
            return;
        }
    }

    /** The one strange room goes in before anything else can take its place. */
    private void strange() {
        Kind k = strange(seed, rx, rz, params.strangeEvery);
        if (k == null) return;
        boolean along = r.nextBoolean(), high = r.nextBoolean();
        int x = switch (k) { case CLOCKS -> 2; case LONE -> 6; case COPY -> along ? 4 : 3; default -> 4; }, z = k == Kind.COPY ? 7 - x : x;
        for (int t = 0; t < 300; t++) {
            int a = 1 + r.nextInt(N - x - 1), b = 1 + r.nextInt(N - z - 1);
            if (!free(a, b, x, z)) continue;
            Space s = add(k, a, b, x, z);
            s.alongX = along;
            s.darkHigh = high;
            return;
        }
    }

    private void rooms() {
        if (params.gen >= 3) {
            if (lot(seed, rx, rz, params.lotEvery)) great(Kind.LOT, 12, 7);                 // 47 by 27
            if (dock(seed, rx, rz, params.dockEvery)) great(Kind.DOCK, 8, 6);               // 31 by 23
        }
        if (params.gen >= 2) strange();
        double[] w = params.weights.clone();
        if (params.gen >= 3) w[7] *= WORKING_TOO.length / (double) WORKING.length;          // (more kinds of them, each as common as they were)
        double sum = 0;
        for (int k = 0; k < w.length; k++) sum += w[k] *= lean(k);
        int total = params.gen >= 3 ? 43 : params.gen >= 2 ? 40 : 34;
        List<Kind> want = new ArrayList<>();
        for (int n = 0; n < total && sum > 0; n++) {
            double q = r.nextDouble() * sum;
            int k = 0;
            while (k < w.length - 1 && (q -= w[k]) >= 0) k++;
            want.add(switch (k) {
                case 0 -> Kind.CARPET;
                case 1 -> Kind.SPEAKER;
                case 2 -> new Kind[]{Kind.CLOSET, Kind.CONTROL, Kind.BOOTH, Kind.GREEN, Kind.CAGE}[r.nextInt(5)];
                case 3 -> Kind.LONG;
                case 4 -> Kind.ANTENNA;
                case 5 -> Kind.VHS;
                case 6 -> Kind.JUNCTION;
                case 7 -> params.gen >= 3 ? WORKING_TOO[r.nextInt(WORKING_TOO.length)] : WORKING[r.nextInt(WORKING.length)];
                default -> HALLS[r.nextInt(HALLS.length)];
            });
        }
        // the big ones first, or there is no room left for them; the control rooms look into a bright room, so they come once those stand
        int[] rank = {0, 5, 3, 0, 1, 2, 4, 7, 6, 7, 7, 7, 4, 4, 4, 3, 4, 4, 0, 1, 1, 0, 0, 0, 0, 0, 4, 4, 4, 4, 4, 0, 0, 0};
        want.sort((p, q) -> rank[p.ordinal()] - rank[q.ordinal()]);
        Space cluster = null;
        for (Kind k : want) {
            for (int t = 0; t < 40; t++) {
                int a, b, x, z;
                boolean along = r.nextBoolean();
                switch (k) {
                    case LONG -> { int len = 13 + r.nextInt(12); x = along ? len : 3; z = along ? 3 : len; }                                       // 51 to 95 by 11
                    case ANTENNA -> { x = 5 + r.nextInt(4); z = 5 + r.nextInt(4); }                                                                 // 19 to 31
                    case VHS -> { x = 4; z = 4; }                                                                                                  // 15
                    case SPEAKER -> { x = 4 + r.nextInt(3); z = 4 + r.nextInt(3); if (x + z > 11) x--; }                                           // 15 to 23
                    case CARPET -> { x = 2 + r.nextInt(2); z = 2 + r.nextInt(2); }                                                                 // 7 to 11
                    case JUNCTION -> { x = 2; z = 2; }
                    case GREEN, CONTROL -> { x = along ? 2 : 1; z = along ? 1 : 2; if (k == Kind.GREEN) { x = 2; z = along ? 2 : 1; } }
                    case CAGE -> { x = 2; z = 2; }
                    case DRUM, REPAIR, STORE -> { x = along ? 3 : 2; z = along ? 2 : 3; }                                                          // 11 by 7
                    case FOLEY, MASTER, LAMPS -> { x = 3; z = 3; }                                                                                  // 11
                    case DUPE -> { x = along ? 4 : 3; z = along ? 3 : 4; }                                                                         // 15 by 11
                    case RADIO -> { x = along ? 3 : 2; z = along ? 2 : 3; }                                                                        // 11 by 7
                    case PIANO -> { x = 3; z = 3; }                                                                                                // 11
                    case ECHO -> { x = along ? 4 : 2; z = along ? 2 : 4; }                                                                         // 15 by 7
                    case ARCHIVE -> { x = 3 + r.nextInt(3); z = 3 + r.nextInt(3); }                                                                // 11 to 19
                    case ORCHESTRA -> { x = 6 + r.nextInt(2); z = 6 + r.nextInt(2); }                                                              // 23 to 27
                    case SET -> { x = 5; z = 5; }                                                                                                  // 19
                    case THEATRE -> { x = along ? 6 : 5; z = along ? 5 : 6; }                                                                      // 23 by 19
                    default -> { x = 1; z = 1; }                                                                                                    // closets and booths: 3
                }
                if (k == Kind.CARPET && cluster != null && t < 25) {                       // offices come in clusters
                    a = cluster.a + r.nextInt(9) - 4;
                    b = cluster.b + r.nextInt(9) - 4;
                } else {
                    a = r.nextInt(N - x + 1);
                    b = r.nextInt(N - z + 1);
                }
                if (!free(a, b, x, z)) continue;
                if (k == Kind.CONTROL && t < 39 && !besideSpeaker(a, b, x, z)) continue;
                boolean high = r.nextBoolean();
                if (k == Kind.LONG) {                                                       // the dark end needs somewhere to lead
                    int ea = along ? (high ? a + x : a - 1) : a + 1, eb = along ? b + 1 : (high ? b + z : b - 1);
                    if (!in(ea, eb) || (owner[ea][eb] != SOLID && owner[ea][eb] != HALL)) continue;
                    owner[ea][eb] = HALL;
                }
                Space s = add(k, a, b, x, z);
                s.alongX = along;
                s.darkHigh = high;
                if (k == Kind.CARPET && (cluster == null || r.nextInt(4) == 0)) cluster = s;
                break;
            }
        }
    }

    private boolean besideSpeaker(int a, int b, int w, int d) {
        for (int x = a; x < a + w; x++) for (int z = b; z < b + d; z++) for (int s = 0; s < 4; s++) {
            int p = x + DX[s], q = z + DZ[s];
            if (in(p, q) && owner[p][q] >= 0 && spaces.get(owner[p][q]).kind == Kind.SPEAKER) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ passages

    /** A way into a room or between two: a door, mostly, or an open doorway. Big halls sometimes have the full width. */
    @Override
    protected byte opening(Space s, Space t) {
        if (s != null && t != null) return DOOR;
        Space q = s != null ? s : t;
        if (q == null) return OPEN;
        if (q.kind == Kind.JUNCTION || q.kind.small() || q.kind == Kind.VHS || q.kind.working() || q.kind.strange()) return DOOR;
        if (q.kind == Kind.HATCH) return DOOR;
        if (q.kind == Kind.DOCK || q.kind == Kind.LOT) return r.nextInt(3) == 0 ? DOORWAY : DOOR;
        if (q.kind == Kind.STAIR || q.kind == Kind.LONG || q.kind == Kind.ANTENNA) return r.nextInt(3) == 0 ? DOORWAY : OPEN;
        return r.nextInt(100) < 65 ? DOOR : DOORWAY;
    }

    /** Whether a side of a node is in the last, dark stretch of a long hall (only its one opening goes there). */
    @Override
    protected boolean blocked(Space s, int a, int b, int side) {
        if (s != null && s.kind == Kind.COPY) return s.darkHigh == (s.alongX ? a - s.a : b - s.b) >= 2;       // (no way into the copy)
        if (s == null || s.kind != Kind.LONG) return false;
        int along = s.alongX ? a - s.a : b - s.b, len = s.alongX ? s.w : s.d;
        return (s.darkHigh ? len - 1 - along : along) < 3;
    }

    /** The lookalike junctions: never fewer than four doors. */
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

    // ------------------------------------------------------------------ sightlines

    /** The opening at a long hall's dark end: never a door. */
    @Override
    protected boolean keepOpen(int a, int b, int side) {
        Space s = space(a, b), t = space(a + DX[side], b + DZ[side]);
        return get(a, b, side) == OPEN && (blocked(s, a, b, side) || blocked(t, a + DX[side], b + DZ[side], side ^ 1));
    }

    @Override
    protected boolean mayBeLong(Space s) {
        return s.kind == Kind.LONG;
    }

    @Override
    protected void firstLinks() {
        for (Space s : spaces) if (s.kind == Kind.LONG) {                                  // first, the long halls' dark ends
            int ea = s.alongX ? (s.darkHigh ? s.a + s.w - 1 : s.a) : s.a + 1, eb = s.alongX ? s.b + 1 : (s.darkHigh ? s.b + s.d - 1 : s.b);
            int side = s.alongX ? (s.darkHigh ? 1 : 0) : (s.darkHigh ? 3 : 2);
            if (in(ea + DX[side], eb + DZ[side]) && owner[ea + DX[side]][eb + DZ[side]] == HALL) link(ea, eb, side, OPEN);
        }
    }

    private void darkHalls() {
        for (Space s : spaces) if (s.kind == Kind.LONG) {                                   // no light for the first few steps past a long hall's dark end
            int ea = s.alongX ? (s.darkHigh ? s.a + s.w : s.a - 1) : s.a + 1, eb = s.alongX ? s.b + 1 : (s.darkHigh ? s.b + s.d : s.b - 1);
            if (!in(ea, eb) || owner[ea][eb] != HALL) continue;
            int[] dist = distances(ea, eb, 3);
            for (int i = 0; i < dist.length; i++) if (dist[i] >= 0 && owner[i / N][i % N] == HALL) dark[i / N][i % N] = true;
        }
    }

    @Override
    protected int endKind(int n) {
        int doors = special[0] + special[1] + special[2];
        return n < special[2] ? END_STREET : n < special[2] + special[1] ? END_SUBURB : n < doors ? END_STAGE : new int[]{END_WALL, END_WALL, END_LOCKED, END_LOCKED, END_FIRE}[r.nextInt(5)];
    }

    @Override
    protected boolean backWay(int kind) {
        return kind >= END_STAGE || r.nextInt(3) == 0;
    }

    @Override
    protected char letter(Space s) {
        return "TcsLAVJkmbgqdpearwOSHacklmfMDRPWBh".charAt(s.kind.ordinal());
    }
}
