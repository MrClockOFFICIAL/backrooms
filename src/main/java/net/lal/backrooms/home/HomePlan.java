package net.lal.backrooms.home;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What one floor of one 40 x 40 section of Liminal Home is, from the seed alone: walls, rooms, doorways, and the stairs, galleries and holes that join it to the floors over and under it.
 * Nothing here touches the world, so the plans can be checked and drawn by themselves.
 *
 * <p>Floors are counted from the lowest (0) to the attic of attics (12); the ground floor is 8. What joins floor k to the one over it stands in one of two opposite quarters of the
 * section, which two depends on whether k is even, so what comes up from below and what goes on up are never in each other's way. A section's west and north walls are its own; its
 * east and south walls are its neighbours'.
 */
public final class HomePlan {
    public static final int S = 40, FLOORS = 13, GROUND = 8;
    public static final byte FREE = 0, WALL = 1, SOLID = 2, STEP = 3, HALF = 4, VOID = 5, LEDGE = 6, TOP = 7, HOLE = 8, STACK = 9, ROOF = 10;
    static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    public enum Kind {
        HALL, LIVING, KITCHEN, DINING, BED, BATH, BASEMENT, LAUNDRY, CLOSET, GREAT, SUNROOM, THEATRE, ATTIC, GARAGE, NOOK, NORMAL, RENOVATION, DUNES, ODD, BLACK, STAIRWELL, STREET, UPSIDE, REPEAT, TREE,
        BIRTHDAY, MODEL, YOURS, DEEP_DOOR,
        // strange rooms, and strange places as big as a section [ANSWER 24 Dec]: only on ground nobody had been near
        SQUASH, DOORS, SINKS, BEDS, SETS, GIANT, TAPER, COPIES, YARD, FLIGHTS, NEST, CELLAR;

        /** A section to itself, painted by {@link HomeBig}. */
        public boolean big() { return ordinal() >= GIANT.ordinal(); }
    }

    /** A room: its walls are on x0, z0, x1, z1. */
    public static final class Area {
        public Kind kind;
        public final int x0, z0, x1, z1;
        public long roll;
        /** The room keeps its kind whatever the dice say. */
        boolean fixed;
        /** There is no room along its wall for the front of a house. */
        boolean noFront;
        Area(int x0, int z0, int x1, int z1) { this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; }
        public int w() { return x1 - x0 - 1; }
        public int d() { return z1 - z0 - 1; }
    }

    /** A way through a wall: its cell, whether you walk north or south through it, 0 a door, 1 a plain doorway, 2 an arch three wide, 3 a front door, 4 a very wide opening. */
    public record Door(int x, int z, boolean ns, int type) {}

    /** What joins a floor to the next: 0 a flight of stairs, 1 a great room with a gallery, 2 a piece of the endless stairwell. (x, z) is a corner; f the way you walk up; w, d the size on the ground. */
    public record Link(int kind, int x, int z, int f, int w, int d) {}

    public static volatile int GREAT_IN = 7, SECOND_IN = 3, SUBURB_IN = 2, TOWER_IN = 22, BLACK_IN = 70, STREET_IN = 3, WAY_BACK_IN = 40, FRONT_IN = 400;
    /** The chance in ten thousand of each rare room, for a room that could be one. */
    public static volatile int RARE_BIRTHDAY = 12, RARE_MODEL = 10, RARE_YOURS = 12, RARE_DEEP = 25, RARE_UPSIDE = 30, RARE_REPEAT = 200, RARE_TREE = 40, RARE_DUNES = 170;

    /** One room in so many is a strange one, and one section in so many on the ground floor a strange place (below it four times as many, as they are spread over four floors). */
    public static volatile int STRANGE_ROOM = 51, STRANGE_PLACE = 50;

    /** The lowest and highest floors stairs go to, how much likelier each sort of room is than it was, and how many more of a floor's lights are out for each floor down. */
    public static volatile int LOW = 0, HIGH = FLOORS - 1;
    public static final double[] WEIGHT = new double[Kind.values().length];
    public static volatile double DARKER = .055;
    static { java.util.Arrays.fill(WEIGHT, 1); }

    public final long seed;
    public final int k, i, j;
    public final byte[][] cell = new byte[S][S], step = new byte[S][S], dir = new byte[S][S];
    public final short[][] area = new short[S][S];
    /** Nothing may stand here: by doorways, and where stairs start and end. */
    public final boolean[][] keep = new boolean[S][S];
    public final List<Area> areas = new ArrayList<>();
    public final List<Door> doors = new ArrayList<>();
    /** Whether this ground is laid out as houses, and which storey of a street with houses on it (0 none, 1 to 4), and which side of that street (0 north, 1 south). */
    public final boolean houses;
    public final int sub, side;
    /** Which strange place this is, and which storey of it ({@link #big}), or 0. */
    public final int big;
    /** The front doors of the houses here that don't open: the wall cell, and the way into the house. */
    public final List<int[]> fronts = new ArrayList<>();
    /** 0 none, 1 to 3 the Indoor Street's ground, its walkways, and its top; and which half of it this section is. */
    public final int street, half;
    public final boolean black, tower;
    private final Random r;
    private final List<int[]> solidRects = new ArrayList<>();

    static long mix(long... v) {
        long h = 0x9E3779B97F4A7C15L;
        for (long a : v) { h ^= a + 0x9E3779B97F4A7C15L + (h << 6) + (h >>> 2); h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; h ^= h >>> 32; }
        return h;
    }

    static int dice(int in, long... v) { return in <= 0 ? -1 : (int) Math.floorMod(mix(v) >>> 7, (long) in); }

    // ------------------------------------------------------------------ what is where, before any walls

    /** A section's floor of the Indoor Street: 0 none, else 1 to 3, + 10 in its east half. One block of 4 x 4 sections in so many has one, two sections long and three floors high. */
    public static int street(long seed, int k, int i, int j) {
        int bi = Math.floorDiv(i, 4), bj = Math.floorDiv(j, 4);
        if (bi == 0 && bj == 0 || dice(STREET_IN, seed, bi, bj, 0x57EE7) != 0) return 0;
        if (houses(i, j)) { if (dice(4, seed, bi, bj, 0x57EEA) != 0) return 0; for (int n = 0; n < 3; n++) if (row(seed, n, bi, bj) >= 0) return 0; }
        int at = dice(12, seed, bi, bj, 0x57EE8), g = new int[]{GROUND, 5, 2, GROUND}[dice(4, seed, bi, bj, 0x57EE9)];
        int si = bi * 4 + at % 3, sj = bj * 4 + at / 3;
        if (j != sj || i < si || i > si + 1 || k < g || k > g + 2 || g < LOW || g + 2 > HIGH) return 0;
        return k - g + 1 + (i > si ? 10 : 0);
    }

    /** Whether a section holds the endless stairwell, on every floor. */
    public static boolean tower(long seed, int i, int j) {
        if ((i & 7) == 0 && (j & 7) == 0 || dice(TOWER_IN, seed, i, j, 0x70EE4) != 0) return false;
        for (int k = 0; k < FLOORS; k++) if (street(seed, k, i, j) > 0 || suburb(seed, k, i, j) > 0) return false;
        return true;
    }

    /** Whether a section's floor is one empty black room. */
    public static boolean black(long seed, int k, int i, int j) {
        return !nook(k, i, j) && dice(BLACK_IN, seed, k, i, j, 0xB1AC4) == 0 && !tower(seed, i, j) && street(seed, k, i, j) == 0 && suburb(seed, k, i, j) == 0;
    }

    /** Whether a section's floor has the office nook you arrive in. */
    public static boolean nook(int k, int i, int j) { return k == GROUND && (i & 7) == 0 && (j & 7) == 0; }

    /** What joins floor k of a section to floor k + 1. */
    public static List<Link> links(long seed, int k, int i, int j) {
        List<Link> out = new ArrayList<>();
        if (k < LOW || k >= HIGH) return out;
        if (tower(seed, i, j)) { out.add(new Link(2, 12, 12, k & 1, 16, 16)); return out; }
        if (street(seed, k, i, j) > 0 || street(seed, k + 1, i, j) > 0) return out;
        if (houses(i, j)) {
            for (int q = 0; q < 4; q++) if (flight(seed, k, i, j, q)) {
                int t = turn(seed, i, j, q);
                int[] a = HomeHouses.stairs(t, 0, 0), b = HomeHouses.stairs(t, 3, 8);
                out.add(new Link(0, q % 2 * 20 + Math.min(a[0], b[0]), q / 2 * 20 + Math.min(a[1], b[1]), HomeHouses.turn(t, 0), Math.abs(a[0] - b[0]) + 1, Math.abs(a[1] - b[1]) + 1));
            }
            return out;
        }
        Random r = new Random(mix(seed, k, i, j, 0x11E5L));
        boolean first = r.nextBoolean(), great = GREAT_IN > 0 && r.nextInt(GREAT_IN) == 0 && !black(seed, k, i, j) && !black(seed, k + 1, i, j), more = SECOND_IN > 0 && r.nextInt(SECOND_IN) == 0;
        for (int q = 0; q < 2; q++) {
            boolean main = q == 0 == first;
            if (!main && !more && !great) continue;
            int qx = (k & 1) == 0 ? q * 20 : 20 - q * 20, qz = q * 20;
            if (!main && great) out.add(new Link(1, qx + 4, qz + 4, 0, 15, 15));
            else {
                int f = r.nextInt(4), w = (f & 1) == 0 ? 4 : 9, d = (f & 1) == 0 ? 9 : 4;
                out.add(new Link(0, qx + 4 + r.nextInt(15 - w), qz + 4 + r.nextInt(15 - d), f, w, d));
            }
        }
        return out;
    }

    /**
     * Where the ways through a side are: {place along it, type} twice. side 0 is the section's north wall, 3 its west one; both sections ask for the same.
     */
    static List<int[]> gates(long seed, int k, int i, int j, int side) {
        int oi = side == 3 ? i - 1 : i, oj = side == 0 ? j - 1 : j;
        int sa = street(seed, k, i, j) , sb = street(seed, k, oi, oj);
        List<int[]> out = new ArrayList<>();
        if (side == 3 && sa > 10 && sb > 0 && sb < 10) return out;                                 // the street goes through
        Random r = new Random(mix(seed, k, i, j, side, 0x6A7E5L));
        int ua = suburb(seed, k, i, j), ub = suburb(seed, k, oi, oj);
        if (ua > 0 && ub > 0) return out;                                                          // (one street)
        boolean[] stands = new boolean[2];
        for (int h = 0; h < 2; h++) stands[h] = stands(seed, k, i, j, side == 3 ? h * 2 : h) && stands(seed, k, oi, oj, side == 3 ? 1 + h * 2 : 2 + h);
        if (houses(i, j) && houses(oi, oj) && sa == 0 && sb == 0 && !black(seed, k, i, j) && !black(seed, k, oi, oj)) {
            // from the corner room of one house into the corner room of the next
            for (int h = 0; h < 2; h++) {
                int at = h * 20 + new int[]{3, 4, 16, 17}[r.nextInt(4)], q = r.nextInt(100);
                if (stands[h]) out.add(new int[]{at, q < 62 ? 0 : q < 88 ? 1 : 2});
            }
            return out;
        }
        int[] a = {5, 6, 7, 8, 9, 13}, b = {26, 30, 31, 32, 33, 34};
        boolean dark = black(seed, k, i, j) || black(seed, k, oi, oj);
        for (int q = 0; q < 2; q++) {
            int at = (q == 0 ? a : b)[r.nextInt(6)], type = dark ? 4 : r.nextInt(100) < 50 ? 0 : r.nextInt(100) < 70 ? 1 : 2;
            if (type == 4) at = q == 0 ? 7 : 32;
            boolean band = at == 13 || at == 26;
            if (band && side == 3 && (sa % 10 == 3 || sb % 10 == 3)) continue;                       // nothing to stand on up there
            if (band && type == 2) type = 1;
            if (!stands[at / 20]) continue;
            out.add(new int[]{at, type});
        }
        return out;
    }

    // ------------------------------------------------------------------ houses, and the streets they stand on

    /** Blocks of 4 x 4 sections somebody had been in before the houses were made: they go on as they were. */
    public static volatile java.util.Set<Long> OLD = java.util.Set.of();

    public static long block(int bi, int bj) { return (long) bi << 32 | bj & 0xFFFFFFFFL; }

    /** Whether a section is laid out as houses [ANSWER 23 Dec]. */
    public static boolean houses(int i, int j) { return !OLD.contains(block(Math.floorDiv(i, 4), Math.floorDiv(j, 4))); }

    /** The ground floors the streets are on: the ground floor's own, and two under it. */
    static final int[] GROUNDS = {GROUND, 4, 0};

    /** Blocks of 4 x 4 sections somebody had been in before the strange places were made: none there. */
    public static volatile java.util.Set<Long> PLAIN = java.util.Set.of();

    static boolean strange(int i, int j) { return houses(i, j) && !PLAIN.contains(block(Math.floorDiv(i, 4), Math.floorDiv(j, 4))); }

    /** The strange places, and how many floors high each is. */
    static final Kind[] BIGS = {Kind.GIANT, Kind.TAPER, Kind.COPIES, Kind.YARD, Kind.FLIGHTS, Kind.NEST, Kind.CELLAR};
    static final int[] HIGH_BIG = {2, 1, 1, 2, 4, 3, 2};

    /** One strange place in so many is the carpeted basement instead [ANSWER 24 Dec, evening: rarer than the others]: with six others, a third as likely as each of them. */
    public static volatile int CELLAR_IN = 19;

    /** Blocks of 4 x 4 sections somebody had been in before the carpeted basement was made: none there. */
    public static volatile java.util.Set<Long> NO_CELLAR = java.util.Set.of();

    /** What sort of strange place a number from {@link #big} is. */
    public static Kind bigKind(int big) { return BIGS[big / 10 - 1]; }

    /** Which strange place a section's floor is part of: 0 none, else 10 times its number in {@link #BIGS} plus one, and its storey there from 1. */
    public static int big(long seed, int k, int i, int j) {
        int g = k >= GROUND ? 0 : k >= 4 ? 1 : 2, at = GROUNDS[g];
        if (STRANGE_PLACE <= 0 || dice(g == 0 ? STRANGE_PLACE : Math.max(1, STRANGE_PLACE / 4), seed, g, i, j, 0xB160) != 0 || !strange(i, j) || nook(GROUND, i, j)) return 0;
        int t = CELLAR_IN > 0 && dice(CELLAR_IN, seed, g, i, j, 0xB165) == 0 && !NO_CELLAR.contains(block(Math.floorDiv(i, 4), Math.floorDiv(j, 4))) ? BIGS.length - 1 : dice(BIGS.length - 1, seed, g, i, j, 0xB161);
        int n = HIGH_BIG[t], o = g == 0 ? 0 : dice(5 - n, seed, g, i, j, 0xB162), from = at + o;
        if (k < from || k >= from + n || from < LOW || from + n - 1 > HIGH || tower(seed, i, j) || suburb(seed, from, i, j) > 0) return 0;
        for (int f = 0; f < 4; f++) if (!strange(i + DX[f], j + DZ[f])) return 0;
        for (int q = from - 1; q <= from + n; q++) {
            if (street(seed, q, i, j) > 0) return 0;
            if (q >= from && q < from + n) { if (black(seed, q, i, j)) return 0; for (int f = 0; f < 4; f++) if (black(seed, q, i + DX[f], j + DZ[f]) || street(seed, q, i + DX[f], j + DZ[f]) > 0) return 0; }
        }
        return (t + 1) * 10 + k - from + 1;
    }

    /** Whether a strange place can be walked into in a quarter of one of its storeys: all round its lowest; in a house of stairs from galleries at two corners; in a row of copies by its ends; and both floors of the carpeted basement. */
    static boolean way(int big, int q) {
        Kind t = BIGS[big / 10 - 1];
        int s = big % 10;
        return t == Kind.COPIES ? (q & 1) == 0 : s == 1 || t == Kind.CELLAR || t == Kind.FLIGHTS && (s == 3 ? q == 1 || q == 2 : q == 0 || q == 3);
    }

    /** Which row of sections (0 to 2) in a block the north side of a street on one of those floors is in, or -1: no street. */
    static int row(long seed, int n, int bi, int bj) {
        if (bi == 0 && bj == 0 || !houses(bi * 4, bj * 4) || SUBURB_IN <= 0 || GROUNDS[n] < LOW || GROUNDS[n] + 3 > HIGH || dice(n == 0 ? SUBURB_IN : SUBURB_IN * 2, seed, bi, bj, n, 0x5B0B) != 0) return -1;
        return dice(3, seed, bi, bj, n, 0x5B0C);
    }

    /**
     * A street with whole houses on both sides [ANSWER 23 Dec], four sections long, two wide and four floors high: 0 none, else its storey here, 1 to 4, + 10 on its south side.
     */
    public static int suburb(long seed, int k, int i, int j) {
        int n = k >= GROUND ? 0 : k >= 4 ? 1 : 2, at = row(seed, n, Math.floorDiv(i, 4), Math.floorDiv(j, 4)), h = Math.floorMod(j, 4) - at;
        return at < 0 || h < 0 || h > 1 ? 0 : k - GROUNDS[n] + 1 + h * 10;
    }

    /** Whether the house on a street's section has two floors over the ground. */
    static boolean two(long seed, int k, int i, int j) { return dice(100, seed, k >= GROUND ? 0 : k >= 4 ? 1 : 2, i, j, 0x2F10) < 62; }

    /** What a quarter of a section's floor is: 0 part of a house among houses, 1 a street house's ground floor, 2 its upstairs, 3 its roof, 4 the street itself, 5 the air over it. */
    static int quarter(long seed, int k, int i, int j, int q) {
        int u = suburb(seed, k, i, j), s = u % 10;
        if (u == 0) { int b = big(seed, k, i, j); return b == 0 ? 0 : way(b, q) ? 4 : 5; }
        if (q != (u > 10 ? 2 : 0)) return s == 1 ? 4 : 5;
        boolean two = two(seed, k, i, j);
        return s == 1 ? 1 : s == 2 ? two ? 2 : 3 : s == 3 && two ? 3 : 5;
    }

    /** Whether there is a floor to stand on in a quarter. */
    static boolean stands(long seed, int k, int i, int j, int q) { int a = quarter(seed, k, i, j, q); return a < 3 || a == 4; }

    /** Whether a quarter's stairs go up from floor k. */
    static boolean flight(long seed, int k, int i, int j, int q) {
        if (k < LOW || k >= HIGH || !houses(i, j) || tower(seed, i, j) || street(seed, k, i, j) > 0 || street(seed, k + 1, i, j) > 0) return false;
        int a = quarter(seed, k, i, j, q), b = quarter(seed, k + 1, i, j, q);
        return a < 3 && b < 3;
    }

    /** How the houses of a quarter are turned, on every floor: a street's looks on to its street. */
    static int turn(long seed, int i, int j, int q) {
        Random r = new Random(mix(seed, i, j, q, 0x7024L));
        if ((q & 1) == 0) for (int g : GROUNDS) { int u = suburb(seed, g, i, j); if (u > 0 && q == (u > 10 ? 2 : 0)) return (q == 2 ? 2 : 0) + r.nextInt(2); }
        int[] t = HomeHouses.turns(q);
        return t[r.nextInt(t.length)];
    }

    /** Which storey of a house a quarter's floor is. */
    static HomeHouses.Storey storey(long seed, int k, int i, int j, int q) {
        int a = quarter(seed, k, i, j, q);
        if (a != 1 && k > 0 && k != GROUND && flight(seed, k - 1, i, j, q) && storey(seed, k - 1, i, j, q).tall() != null) return HomeHouses.PLANS.get(HomeHouses.GALLERY).get(0);
        Random r = new Random(mix(seed, k, i, j, q, 0x57013L));
        boolean whole = k < GROUND - 1 && r.nextInt(100) < 22 && quarter(seed, k + 1, i, j, q) != 1;                                       // (a whole main floor, down there)
        int of = a == 1 ? HomeHouses.MAIN : a == 2 ? HomeHouses.BEDS : k == GROUND || whole ? HomeHouses.MAIN : k > GROUND + 2 ? HomeHouses.ATTIC : k > GROUND ? HomeHouses.BEDS : HomeHouses.BASEMENT;
        List<HomeHouses.Storey> all = HomeHouses.PLANS.get(of);
        double sum = 0;
        double[] w = new double[all.size()];
        for (int n = 0; n < w.length; n++) {
            boolean great = all.get(n).tall() != null;
            w[n] = great ? GREAT_IN <= 0 ? 0 : 1.2 / GREAT_IN * 4 : 1;
            for (HomeHouses.Room m : all.get(n).rooms()) w[n] *= Math.min(3, Math.pow(WEIGHT[m.kind().ordinal()], .5));
            sum += w[n];
        }
        double g = r.nextDouble() * sum;
        for (int n = 0; n < w.length; n++) if ((g -= w[n]) < 0) return all.get(n);
        return all.get(r.nextInt(all.size()));
    }

    /** One floor of four houses, or of a piece of a street. */
    private void build() {
        for (short[] s : area) java.util.Arrays.fill(s, (short) -1);
        if (black || sub > 0 || big > 0) {
            Area a = new Area(0, 0, S, S);
            a.kind = black ? Kind.BLACK : big > 0 ? BIGS[big / 10 - 1] : Kind.STREET;
            a.fixed = true;
            a.roll = r.nextLong();
            areas.add(a);
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) { area[x][z] = 0; cell[x][z] = black || sub == 1 || big % 10 == 1 ? FREE : VOID; }
            // the sides that are walls: a black room's, and the hall's own ends
            boolean west = black || big > 0 || Math.floorMod(i, 4) == 0, north = black || big > 0 || side == 0;
            for (int c = 0; c < S; c++) { if (west) cell[0][c] = WALL; if (north) cell[c][0] = WALL; }
        }
        List<int[]> mains = new ArrayList<>();
        for (int q = 0; q < 4; q++) {
            int ox = q % 2 * 20, oz = q / 2 * 20, what = quarter(seed, k, i, j, q), t = turn(seed, i, j, q);
            if (what == 3) { for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++) if (in(ox + x, oz + z)) cell[ox + x][oz + z] = ROOF; continue; }
            if (what > 3) continue;
            HomeHouses.Storey h = storey(seed, k, i, j, q);
            if (!black) house(h, ox, oz, t, what);
            stairs(ox, oz, t, flight(seed, k, i, j, q), flight(seed, k - 1, i, j, q));
            if (black) continue;
            // a great room downstairs: a gallery round the end of it, and the air over it
            if (k > 0 && flight(seed, k - 1, i, j, q)) { HomeHouses.Storey under = storey(seed, k - 1, i, j, q); if (under.tall() != null && quarter(seed, k - 1, i, j, q) < 2) gallery(under.tall(), ox, oz, t); }
            if (h.ways().stream().anyMatch(w -> w.type() == 2) && what < 2 && HomeHouses.PLANS.get(HomeHouses.MAIN).contains(h)) mains.add(new int[]{q, t});
        }
        if (sub == 1) garage();
        if (sub == 2) { int n = garageOf(seed, k, i, j); for (int x = 21; n > 0 && x <= 20 + n; x++) for (int z = 0; z <= 12; z++) cell[x][side == 0 ? 8 + z : 20 + z] = ROOF; }
        nookIn();
        for (int[] g : gates(seed, k, i, j, 0)) { gate(g, true, 0); clear(g, true, 1); }
        for (int[] g : gates(seed, k, i, j, 3)) { gate(g, false, 0); clear(g, false, 1); }
        for (int[] g : gates(seed, k, i, j + 1, 0)) { for (int d = S - 2; d < S; d++) hold(g[0], d, g[1], true); clear(g, true, S - 1); }
        for (int[] g : gates(seed, k, i + 1, j, 3)) { for (int d = S - 2; d < S; d++) hold(d, g[0], g[1], false); clear(g, false, S - 1); }
        if (!black) for (int[] m : mains) front(m[0], m[1]);
        if (sub == 0 && !black && big == 0) {
            int skip = r.nextInt(100) < 45 ? r.nextInt(4) : -1;
            for (int n = 0; n < 4; n++) if (n != skip) join(n < 2, n % 2 * 20);
        }
        for (Area a : areas) if (!a.fixed) {
            Kind rare = Math.min(a.w(), a.d()) >= 5 && a.kind != Kind.HALL && a.kind != Kind.GREAT ? rare(a, r.nextInt(10000)) : null;
            if (rare != null) a.kind = rare;
            else if (a.kind == Kind.HALL && Math.max(a.w(), a.d()) >= 10 && r.nextInt(10000) < RARE_REPEAT) a.kind = Kind.REPEAT;
            else if (WEIGHT[a.kind.ordinal()] <= 0) a.kind = k < GROUND ? Kind.BASEMENT : Kind.LIVING;
            else if (a.kind == Kind.LIVING && r.nextInt(6) == 0) a.kind = Kind.NORMAL;
            else if (a.kind == Kind.BED && k < GROUND && r.nextInt(5) == 0 || a.kind == Kind.CLOSET && r.nextInt(12) == 0) a.kind = Kind.ODD;
            else if (r.nextInt(70) == 0 && a.kind != Kind.HALL && a.kind != Kind.GREAT) a.kind = Kind.RENOVATION;
        }
        if (strange(i, j)) for (Area a : areas) if (!a.fixed && dice(STRANGE_ROOM, a.roll, 0x57A9E) == 0) { Kind n = odder(a, dice(100, a.roll, 0x57A9F)); if (n != null) a.kind = n; }
        for (Area a : areas) if (houseFront(a) >= 0) a.noFront = frontDoorAt(a) < 0;
    }

    /** What an ordinary room is when it's a strange one: too low, or far too many of one thing. */
    private static Kind odder(Area a, int q) {
        boolean roomy = Math.min(a.w(), a.d()) >= 5;
        return switch (a.kind) {
            case KITCHEN, DINING -> roomy ? q < 70 ? Kind.SQUASH : Kind.DOORS : null;
            case BATH -> Kind.SINKS;
            case BED, ATTIC -> roomy ? q < 60 ? Kind.BEDS : q < 80 ? Kind.DOORS : Kind.SETS : null;
            case LIVING, NORMAL, BASEMENT, THEATRE, SUNROOM -> roomy ? q < 45 ? Kind.SETS : q < 75 ? Kind.DOORS : Kind.SQUASH : null;
            case CLOSET, LAUNDRY, ODD -> Math.min(a.w(), a.d()) >= 3 ? Kind.DOORS : null;
            default -> null;
        };
    }

    private void house(HomeHouses.Storey h, int ox, int oz, int t, int what) {
        int from = areas.size();
        for (HomeHouses.Room m : h.rooms()) {
            int[] b = HomeHouses.rect(t, m.x0(), m.z0(), m.x1(), m.z1());
            Area a = new Area(ox + b[0], oz + b[1], ox + b[2], oz + b[3]);
            a.kind = m.kind();
            a.roll = r.nextLong();
            areas.add(a);
        }
        boolean[][] mine = new boolean[21][21];
        for (int n = from; n < areas.size(); n++) {
            Area a = areas.get(n);
            for (int x = a.x0; x <= Math.min(S - 1, a.x1); x++) for (int z = a.z0; z <= Math.min(S - 1, a.z1); z++) {
                boolean w = x == a.x0 || z == a.z0 || x == a.x1 || z == a.z1;
                if (!w) { cell[x][z] = FREE; area[x][z] = (short) n; }
                else { cell[x][z] = WALL; if (!mine[x - ox][z - oz] && (x - ox > 0 && z - oz > 0 || area[x][z] < 1)) area[x][z] = (short) n; mine[x - ox][z - oz] = true; }
            }
        }
        for (int[] o : h.open()) {
            int[] b = HomeHouses.rect(t, o[0], o[1], o[2], o[3]);
            for (int x = b[0]; x <= b[2]; x++) for (int z = b[1]; z <= b[3]; z++) { cell[ox + x][oz + z] = FREE; keep[ox + x][oz + z] = true; }
        }
        for (HomeHouses.Way w : h.ways()) {
            int[] c = HomeHouses.turn(t, w.x(), w.z());
            way(ox + c[0], oz + c[1], (t & 4) != 0 ? !w.ns() : w.ns(), w.type());
        }
    }

    /** A way through a wall, with nothing standing by it. */
    private void way(int x, int z, boolean ns, int type) {
        int w = type == 2 ? 1 : 0;
        for (int q = -w; q <= w; q++) cell[ns ? x + q : x][ns ? z : z + q] = FREE;
        doors.add(new Door(x, z, ns, type));
        for (int d = -2; d <= 2; d++) hold(ns ? x : x + d, ns ? z + d : z, type, ns);
    }

    /** A house's stairs, one flight over another: the one up, the opening of the one down, or both. */
    private void stairs(int ox, int oz, int t, boolean up, boolean down) {
        if (!up && !down) return;
        int f = HomeHouses.turn(t, 0);
        for (int b = 0; b < 9; b++) for (int a = 0; a < 4; a++) {
            int[] c = HomeHouses.stairs(t, a, b);
            int x = ox + c[0], z = oz + c[1];
            if (a == 0) { cell[x][z] = WALL; continue; }
            if (b < 2) { if (up && a < 3) keep[x][z] = true; if (!up && b == 1) cell[x][z] = LEDGE; continue; }
            if (b > 6) { if (down) keep[x][z] = true; continue; }
            step[x][z] = (byte) (b - 2);
            dir[x][z] = (byte) f;
            cell[x][z] = a == 3 ? up ? HALF : LEDGE : up ? down ? STACK : STEP : b == 6 ? TOP : VOID;
        }
    }

    /** What is over a great room: air, with a rail across each end of it, and floor beyond. */
    private void gallery(int[] tall, int ox, int oz, int t) {
        for (int x = tall[0] + 1; x < tall[2]; x++) for (int z = tall[1] + 1; z < tall[3]; z++) {
            int[] c = HomeHouses.turn(t, x, z);
            int u = ox + c[0], v = oz + c[1];
            if (z < 6 || z > 14) continue;
            cell[u][v] = z == 6 || z == 14 ? LEDGE : VOID;
        }
    }

    /** An opening's own cell is kept clear on a side a wall of the house ends at. */
    private void clear(int[] g, boolean ns, int at) {
        int w = g[1] == 4 ? 3 : g[1] == 2 ? 1 : 0;
        for (int a = -w; a <= w; a++) { int x = ns ? g[0] + a : at, z = ns ? at : g[0] + a; if (in(x, z) && !stand(cell[x][z]) && cell[x][z] != STEP && cell[x][z] != STACK) cell[x][z] = FREE; }
    }

    /** A house's front door: into the house across, if it has its own there; out on to the street; or a front door that doesn't open. */
    private void front(int q, int t) {
        int ox = q % 2 * 20, oz = q / 2 * 20, f = HomeHouses.turn(t, 0);
        int[] c = HomeHouses.turn(t, HomeHouses.FRONT, HomeHouses.H);
        int x = ox + c[0], z = oz + c[1], u = x - DX[f], v = z - DZ[f];
        if (!in(x, z) || cell[x][z] != WALL || cell[x + DX[f]][z + DZ[f]] != FREE) return;
        for (Door d : doors) if (Math.abs(d.x - x) + Math.abs(d.z - z) < 3) return;
        boolean ns = (f & 1) == 0;
        if (in(u, v) && cell[u][v] == FREE && cell[x + DZ[f]][z + DX[f]] == WALL && cell[x - DZ[f]][z - DX[f]] == WALL && (sub == 1 || r.nextInt(100) < 70)) { way(x, z, ns, 3); return; }
        fronts.add(new int[]{x, z, f});
        keep[x + DX[f]][z + DZ[f]] = true;
    }

    /** From one house of a section to the next, through whatever rooms are there: a closet if there is one, or a hallway. */
    private void join(boolean x, int from) {
        int[] best = null;
        double least = 1e9;
        for (Door d : doors) if (x ? d.x == 20 && d.z > from && d.z < from + 20 : d.z == 20 && d.x > from && d.x < from + 20) return;           // (a front door already)
        for (int c = from + 2; c < from + 19; c++) {
            int u = x ? 20 : c, v = x ? c : 20, ax = x ? 19 : c, az = x ? c : 19, bx = x ? 21 : c, bz = x ? c : 21;
            if (cell[u][v] != WALL || cell[ax][az] != FREE || cell[bx][bz] != FREE || cell[x ? u : u - 1][x ? v - 1 : v] != WALL || cell[x ? u : u + 1][x ? v + 1 : v] != WALL) continue;
            boolean near = false;
            for (Door d : doors) near |= Math.abs(d.x - u) + Math.abs(d.z - v) < 3;
            for (int[] d : fronts) near |= Math.abs(d[0] - u) + Math.abs(d[1] - v) < 4;
            double s = r.nextDouble() * 3 + (near ? 6 : 0);
            for (int n = 0; n < 2; n++) { Kind m = areas.get(area[n == 0 ? ax : bx][n == 0 ? az : bz]).kind; s += m == Kind.CLOSET ? -2 : m == Kind.HALL ? -1 : m == Kind.BATH ? 2 : m == Kind.BED ? .5 : 0; }
            if (s < least) { least = s; best = new int[]{u, v}; }
        }
        if (best != null) way(best[0], best[1], !x, r.nextInt(100) < 70 ? 0 : 1);
    }

    /** By a street's house, its garage: most have one. */
    private void garage() {
        int n = garageOf(seed, k, i, j);
        if (n == 0) return;
        Area a = side == 0 ? new Area(20, 8, 20 + n, 20) : new Area(20, 20, 20 + n, 32);
        a.kind = Kind.GARAGE;
        a.fixed = true;
        a.roll = r.nextLong();
        areas.add(a);
        for (int x = a.x0; x <= a.x1; x++) for (int z = a.z0; z <= a.z1; z++) {
            boolean w = x == a.x0 || z == a.z0 || x == a.x1 || z == a.z1;
            cell[x][z] = w ? WALL : FREE;
            if (x > a.x0) area[x][z] = (short) (areas.size() - 1);
        }
        List<int[]> at = new ArrayList<>();
        for (int z = a.z0 + 2; z < a.z1 - 1; z++) if (cell[19][z] == FREE && cell[20][z - 1] == WALL && cell[20][z + 1] == WALL) at.add(new int[]{20, z});
        if (!at.isEmpty()) { int[] c = at.get(r.nextInt(at.size())); way(c[0], c[1], false, 0); }
        way(a.x1, side == 0 ? 11 : 29, false, 0);                                                      // (and a door to the yard)
    }

    /** How wide the garage by a street's house is: none, one car's, two. */
    static int garageOf(long seed, int k, int i, int j) { int n = dice(10, seed, k >= GROUND ? 0 : k >= 4 ? 1 : 2, i, j, 0x6A2A6E); return n < 2 ? 0 : n < 6 ? 8 : 13; }

    /** The office you arrive in: the room nearest the middle that nobody walks through. */
    private void nookIn() {
        if (!nook(k, i, j) || black) return;
        Area best = null;
        double least = 1e9;
        for (Area a : areas) {
            double d = Math.hypot((a.x0 + a.x1) / 2. - 20, (a.z0 + a.z1) / 2. - 20) + (a.w() < 6 || a.d() < 6 ? 100 : 0) + (a.kind == Kind.HALL || a.kind == Kind.GREAT ? 200 : 0);
            if (d < least) { least = d; best = a; }
        }
        best.kind = Kind.NOOK;
        best.fixed = true;
    }

    // ------------------------------------------------------------------ the walls

    private static final Map<Long, HomePlan> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(256, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, HomePlan> e) { return size() > 400; }
    });

    /** The same, remembered for a while: a floor's neighbours are asked for again and again. Don't change what it gives. */
    public static HomePlan get(long seed, int k, int i, int j) {
        long key = mix(seed, k, i, j);
        HomePlan p = CACHE.get(key);
        if (p == null) CACHE.put(key, p = of(seed, k, i, j));
        return p;
    }

    public static void forget() { CACHE.clear(); HomeBig.forget(); }

    private HomePlan(long seed, int k, int i, int j) {
        this.seed = seed; this.k = k; this.i = i; this.j = j;
        r = new Random(mix(seed, k, i, j, 0x40BEL));
        int st = street(seed, k, i, j);
        street = st % 10; half = st / 10;
        black = black(seed, k, i, j);
        houses = houses(i, j);
        int su = suburb(seed, k, i, j);
        sub = su % 10; side = su / 10;
        tower = tower(seed, i, j);
        big = su > 0 || black || street > 0 || tower ? 0 : big(seed, k, i, j);
    }

    public static HomePlan of(long seed, int k, int i, int j) {
        HomePlan p = new HomePlan(seed, k, i, j);
        p.make();
        return p;
    }

    /** Rectangles no wall may cut, walls included; and those that must be rooms of their own. */
    private final List<int[]> whole = new ArrayList<>(), own = new ArrayList<>();
    private final boolean[] noX = new boolean[S + 1], noZ = new boolean[S + 1];

    private void make() {
        if (houses && street == 0 && !tower) { build(); return; }
        List<Link> up = links(seed, k, i, j), down = links(seed, k - 1, i, j);
        for (List<Link> l : List.of(up, down)) for (Link q : l) {
            int[] b = {q.x, q.z, q.x + q.w - 1, q.z + q.d - 1};
            if (q.kind == 0) whole.add(b); else if (own.stream().noneMatch(o -> java.util.Arrays.equals(o, b))) own.add(b);
        }
        for (int[] g : gates(seed, k, i, j, 0)) ban(noX, g);
        for (int[] g : gates(seed, k, i, j + 1, 0)) ban(noX, g);
        for (int[] g : gates(seed, k, i, j, 3)) ban(noZ, g);
        for (int[] g : gates(seed, k, i + 1, j, 3)) ban(noZ, g);
        if (street > 0) {
            split(0, 0, S, 11, 0);
            split(0, 28, S, S, 0);
            Area a = new Area(0, 11, S, 28);
            a.kind = Kind.STREET; a.fixed = true;
            areas.add(a);
        } else if (black) {
            Area a = new Area(0, 0, S, S);
            a.kind = Kind.BLACK; a.fixed = true;
            areas.add(a);
        } else split(0, 0, S, S, 0);
        for (short[] s : area) java.util.Arrays.fill(s, (short) -1);
        for (int n = 0; n < areas.size(); n++) {
            Area a = areas.get(n);
            a.roll = r.nextLong();
            for (int x = a.x0; x <= Math.min(S - 1, a.x1); x++) for (int z = a.z0; z <= Math.min(S - 1, a.z1); z++) {
                boolean w = x == a.x0 || z == a.z0 || x == a.x1 || z == a.z1;
                if (w) { cell[x][z] = WALL; if (area[x][z] < 0) area[x][z] = (short) n; } else area[x][z] = (short) n;
            }
        }
        if (street > 0) street();
        for (Link q : down) arrive(q);
        for (Link q : up) leave(q);
        nookAt();
        for (int[] g : gates(seed, k, i, j, 0)) gate(g, true, 0);
        for (int[] g : gates(seed, k, i, j, 3)) gate(g, false, 0);
        for (int[] g : gates(seed, k, i, j + 1, 0)) for (int d = S - 2; d < S; d++) hold(g[0], d, g[1], true);
        for (int[] g : gates(seed, k, i + 1, j, 3)) for (int d = S - 2; d < S; d++) hold(d, g[0], g[1], false);
        if (street > 0 && half == 1) for (int z = 12; z < 28; z++) if (cell[0][z] == WALL) cell[0][z] = street == 1 || street == 2 && (z < 15 || z > 24) ? FREE : street == 2 && (z == 15 || z == 24) ? LEDGE : VOID;
        openUp();
        connect();
        for (Area a : areas) if (a.kind == null) a.kind = kind(a);
        neighbours();
        for (Area a : areas) if (houseFront(a) >= 0) a.noFront = frontDoorAt(a) < 0;
    }

    /** Where along a room's house front its door goes: the middle of the longest plain stretch of wall, seven cells at least (door, a lamp each side, windows); or -1. */
    int frontDoorAt(Area a) {
        boolean along = houseFront(a) == 0;
        int lo = (along ? a.x0 : a.z0) + 1, hi = Math.min(S - 1, along ? a.x1 : a.z1) - 1, w = along ? a.z0 : a.x0, run = 0, most = 0, end = 0;
        for (int c = lo; c <= hi; c++) {
            int x = along ? c : w, z = along ? w : c;
            boolean plain = cell[x][z] == WALL && cell[along ? x : x + 1][along ? z + 1 : z] == FREE;
            for (Door d : doors) if (Math.abs(d.x - x) + Math.abs(d.z - z) < 3) plain = false;
            run = plain ? run + 1 : 0;
            if (run > most) { most = run; end = c; }
        }
        return most < 7 ? -1 : end - most / 2;
    }

    private static void ban(boolean[] no, int[] g) {
        int w = g[1] == 4 ? 4 : g[1] == 2 ? 2 : 1;
        for (int a = -w; a <= w; a++) if (g[0] + a >= 0) no[g[0] + a] = true;
    }

    private void hold(int x, int z, int type, boolean ns) {
        int w = type == 4 ? 3 : type == 2 ? 1 : 0;
        for (int a = -w; a <= w; a++) { int u = ns ? x + a : x, v = ns ? z : z + a; if (in(u, v)) keep[u][v] = true; }
    }

    private void gate(int[] g, boolean ns, int at) {
        int x = ns ? g[0] : at, z = ns ? at : g[0], w = g[1] == 4 ? 3 : g[1] == 2 ? 1 : 0;
        doors.add(new Door(x, z, ns, g[1]));
        for (int a = -w; a <= w; a++) cell[ns ? x + a : x][ns ? z : z + a] = FREE;
        for (int d = 0; d < 3; d++) hold(ns ? x : x + d, ns ? z + d : z, g[1], ns);
    }

    public static boolean in(int x, int z) { return x >= 0 && z >= 0 && x < S && z < S; }

    /** Whether a wall may stand on this line, between these ends. */
    private boolean may(boolean x, int c, int from, int to) {
        if ((x ? noX : noZ)[c] && (from <= 0 || to >= S)) {
            // (only where it would meet a section's side at a doorway)
            return false;
        }
        for (int[] b : whole) if (x ? c >= b[0] - 1 && c <= b[2] + 1 && to >= b[1] - 1 && from <= b[3] + 1 : c >= b[1] - 1 && c <= b[3] + 1 && to >= b[0] - 1 && from <= b[2] + 1) return false;
        for (int[] b : own) if (x ? c > b[0] - 4 && c < b[2] + 4 && c != b[0] && c != b[2] && to > b[1] && from < b[3] : c > b[1] - 4 && c < b[3] + 4 && c != b[1] && c != b[3] && to > b[0] && from < b[2]) return false;
        return true;
    }

    private void split(int x0, int z0, int x1, int z1, int depth) {
        int w = x1 - x0 - 1, d = z1 - z0 - 1;
        int[] mine = null;
        for (int[] b : own) if (b[0] >= x0 && b[1] >= z0 && b[2] <= x1 && b[3] <= z1) mine = b;
        if (mine != null) {
            if (mine[0] == x0 && mine[1] == z0 && mine[2] == x1 && mine[3] == z1) {
                Area a = new Area(x0, z0, x1, z1);
                a.kind = tower ? Kind.STAIRWELL : Kind.GREAT; a.fixed = true;
                areas.add(a);
                return;
            }
            List<int[]> c = new ArrayList<>();
            for (int s : new int[]{mine[0], mine[2]}) if (s > x0 && s < x1 && may(true, s, z0, z1)) c.add(new int[]{0, s});
            for (int s : new int[]{mine[1], mine[3]}) if (s > z0 && s < z1 && may(false, s, x0, x1)) c.add(new int[]{1, s});
            if (c.isEmpty()) {
                if (x0 < 20 && x1 > 20 && may(true, 20, z0, z1)) c.add(new int[]{0, 20});
                if (z0 < 20 && z1 > 20 && may(false, 20, x0, x1)) c.add(new int[]{1, 20});
            }
            if (c.isEmpty()) {                                                                      // (a doorway in the way: the wall stops being so strict)
                for (int s : new int[]{mine[0], mine[2]}) if (s > x0 && s < x1) c.add(new int[]{0, s});
                for (int s : new int[]{mine[1], mine[3]}) if (s > z0 && s < z1) c.add(new int[]{1, s});
            }
            int[] q = c.get(r.nextInt(c.size()));
            cut(q[0] == 0, q[1], x0, z0, x1, z1, depth);
            return;
        }
        int most = 34 + r.nextInt(86);
        // (a long strip is cut again: it would look like a hallway)
        if (w * d <= most && (Math.max(w, d) < 9 || Math.max(w, d) <= Math.min(w, d) * 1.8) || depth > 9) { areas.add(new Area(x0, z0, x1, z1)); return; }
        // a hallway straight through, with rooms off both sides
        if (depth < 3 && Math.max(w, d) >= 15 && Math.min(w, d) >= 11 && r.nextInt(100) < 65) for (int t = 0; t < 12; t++) {
            boolean alongZ = d > w || d == w && r.nextBoolean();
            int lo = alongZ ? x0 : z0, hi = alongZ ? x1 : z1, wide = r.nextInt(4) == 0 ? 4 : 3, c = lo + 4 + r.nextInt(Math.max(1, hi - lo - 7 - wide));
            if (c + wide > hi - 4 || !may(alongZ, c, alongZ ? z0 : x0, alongZ ? z1 : x1) || !may(alongZ, c + wide, alongZ ? z0 : x0, alongZ ? z1 : x1)) continue;
            if (crossed(alongZ, c, c + wide, alongZ ? z0 : x0, alongZ ? z1 : x1)) continue;
            Area a = alongZ ? new Area(c, z0, c + wide, z1) : new Area(x0, c, x1, c + wide);
            a.kind = Kind.HALL;
            areas.add(a);
            if (alongZ) { split(x0, z0, c, z1, depth + 1); split(c + wide, z0, x1, z1, depth + 1); } else { split(x0, z0, x1, c, depth + 1); split(x0, c + wide, x1, z1, depth + 1); }
            return;
        }
        for (int t = 0; t < 26; t++) {
            boolean x = t > 14 ? r.nextBoolean() : w > d || w == d && r.nextBoolean();
            int lo = x ? x0 : z0, hi = x ? x1 : z1;
            if (hi - lo < 8) continue;
            int m = hi - lo >= 13 && t < 12 ? 6 : 4, c = lo + m + r.nextInt(hi - lo - 2 * m + 1);
            if (!may(x, c, x ? z0 : x0, x ? z1 : x1)) continue;
            cut(x, c, x0, z0, x1, z1, depth);
            return;
        }
        areas.add(new Area(x0, z0, x1, z1));
    }

    /** Whether stairs stand between two lines. */
    private boolean crossed(boolean x, int a, int b, int from, int to) {
        for (int[] q : whole) if (x ? q[0] <= b && q[2] >= a && q[1] <= to && q[3] >= from : q[1] <= b && q[3] >= a && q[0] <= to && q[2] >= from) return true;
        return false;
    }

    private void cut(boolean x, int c, int x0, int z0, int x1, int z1, int depth) {
        if (x) { split(x0, z0, c, z1, depth + 1); split(c, z0, x1, z1, depth + 1); } else { split(x0, z0, x1, c, depth + 1); split(x0, c, x1, z1, depth + 1); }
    }

    // ------------------------------------------------------------------ up and down

    /** The cell of a flight: a across it (0 the wall, 1 and 2 the steps, 3 the half wall), b along it (0, 1 before it; 2 to 6 the steps; 7, 8 past it). */
    static int[] at(Link q, int a, int b) {
        return switch (q.f) { case 0 -> new int[]{q.x + a, q.z + 8 - b}; case 2 -> new int[]{q.x + 3 - a, q.z + b}; case 1 -> new int[]{q.x + b, q.z + a}; default -> new int[]{q.x + 8 - b, q.z + 3 - a}; };
    }

    /** The flight inside a great room or the endless stairwell: along one wall of it. */
    static Link inner(Link q) {
        if (q.kind == 0) return q;
        if (q.kind == 1) return new Link(0, q.x, q.z + 4, 0, 4, 9);
        return q.f == 0 ? new Link(0, q.x, q.z + 4, 0, 4, 9) : new Link(0, q.x + 12, q.z + 3, 2, 4, 9);
    }

    private void leave(Link l) {
        Link q = inner(l);
        for (int b = 0; b < 9; b++) for (int a = 0; a < 4; a++) {
            int[] c = at(q, a, b);
            if (a == 0) { if (l.kind == 0) { cell[c[0]][c[1]] = WALL; } continue; }
            if (b < 2) { if (a < 3) keep[c[0]][c[1]] = true; continue; }
            if (b > 6) continue;
            cell[c[0]][c[1]] = a == 3 ? HALF : STEP;
            step[c[0]][c[1]] = (byte) (b - 2);
            dir[c[0]][c[1]] = (byte) q.f;
        }
    }

    private void arrive(Link l) {
        if (l.kind == 1) for (int x = l.x + 3; x < l.x + 12; x++) for (int z = l.z + 3; z < l.z + 12; z++) cell[x][z] = x == l.x + 3 || z == l.z + 3 || x == l.x + 11 || z == l.z + 11 ? LEDGE : VOID;
        if (l.kind == 2) {                                                                          // a hole in the carpet, straight down to the same room again
            int hx = l.x + ((k & 1) == 0 ? 5 : 8), hz = l.z + ((k & 1) == 0 ? 8 : 5);
            for (int x = hx; x < hx + 3; x++) for (int z = hz; z < hz + 3; z++) cell[x][z] = HOLE;
        }
        Link q = inner(l);
        for (int b = 0; b < 9; b++) for (int a = 0; a < 4; a++) {
            int[] c = at(q, a, b);
            if (a == 0) { if (l.kind == 0) cell[c[0]][c[1]] = WALL; continue; }
            if (b == 0) continue;
            if (b == 1) { cell[c[0]][c[1]] = LEDGE; continue; }                                      // (the rail at the head of the opening: it starts over the first step, for headroom)
            if (b > 6) { if (a < 3 || cell[c[0]][c[1]] != LEDGE) keep[c[0]][c[1]] = true; continue; }
            cell[c[0]][c[1]] = a == 3 ? LEDGE : b == 6 ? TOP : VOID;
            step[c[0]][c[1]] = (byte) (b - 2);
            dir[c[0]][c[1]] = (byte) q.f;
        }
    }

    // ------------------------------------------------------------------ the Indoor Street

    private void street() {
        for (int x = half == 1 ? 0 : 1; x < S; x++) for (int z = 12; z < 28; z++) {
            boolean walk = z < 15 || z > 24;
            if (street == 1) cell[x][z] = FREE;
            else if (street == 2) cell[x][z] = walk ? FREE : z == 15 || z == 24 ? LEDGE : VOID;
            else cell[x][z] = VOID;
        }
        // two wide flights a section up to the walkways, one to each side
        if (street == 3) return;
        for (int q = 0; q < 2; q++) for (int a = -1; a <= 4; a++) for (int b = 0; b < 7; b++) {
            int x = (q == 0 ? 11 : 25) + a, z = q == 0 ? 21 - b : 18 + b;                              // b 0, 1 the foot; 2 to 6 the steps
            boolean rail = a < 0 || a > 3;
            if (b < 2) { if (street == 1 && !rail) keep[x][z] = true; continue; }
            step[x][z] = (byte) (b - 2);
            dir[x][z] = (byte) (q == 0 ? 0 : 2);
            if (street == 1) cell[x][z] = rail ? HALF : STEP;
            else { cell[x][z] = rail ? LEDGE : b == 2 ? VOID : b == 6 ? TOP : VOID; if (b == 6 && !rail) for (int n = 1; n < 3; n++) keep[x][z + (q == 0 ? -n : n)] = true; }
        }
    }

    // ------------------------------------------------------------------ rooms joined

    /** Takes a wall down here and there, so a kitchen runs into a dining room. */
    private void openUp() {
        for (int t = 0; t < 3; t++) {
            int a = r.nextInt(areas.size()), b = r.nextInt(areas.size());
            Area p = areas.get(a), q = areas.get(b);
            if (a == b || p.fixed || q.fixed || p.kind == Kind.HALL || q.kind == Kind.HALL || p.w() < 4 || p.d() < 4 || q.w() < 4 || q.d() < 4) continue;
            if (p.x1 == q.x0) { int lo = Math.max(p.z0, q.z0) + 2, hi = Math.min(p.z1, q.z1) - 2; if (hi - lo >= 2) for (int z = lo; z <= hi; z++) take(p.x1, z, true); }
            else if (p.z1 == q.z0) { int lo = Math.max(p.x0, q.x0) + 2, hi = Math.min(p.x1, q.x1) - 2; if (hi - lo >= 2) for (int x = lo; x <= hi; x++) take(x, p.z1, false); }
        }
    }

    private void take(int x, int z, boolean we) {
        if (!in(x, z) || cell[x][z] != WALL || we && (!in(x + 1, z) || cell[x - 1][z] != FREE || cell[x + 1][z] != FREE) || !we && (!in(x, z + 1) || cell[x][z - 1] != FREE || cell[x][z + 1] != FREE)) return;
        for (int[] b : whole) if (x >= b[0] && x <= b[2] && z >= b[1] && z <= b[3]) return;
        cell[x][z] = FREE;
    }

    static boolean stand(byte c) { return c == FREE || c == TOP; }

    /** Which piece of floor each cell is in; pieces of a few cells that nothing needs are filled in. */
    private int[][] pieces(int[] count) {
        int[][] id = new int[S][S];
        for (int[] q : id) java.util.Arrays.fill(q, -1);
        int n = 0;
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) {
            if (id[x][z] >= 0 || !stand(cell[x][z])) continue;
            ArrayDeque<int[]> open = new ArrayDeque<>(List.of(new int[]{x, z}));
            List<int[]> all = new ArrayList<>();
            boolean needed = false;
            id[x][z] = n;
            while (!open.isEmpty()) {
                int[] c = open.poll();
                all.add(c);
                needed |= keep[c[0]][c[1]] || cell[c[0]][c[1]] == TOP;
                for (int f = 0; f < 4; f++) {
                    int u = c[0] + DX[f], v = c[1] + DZ[f];
                    if (in(u, v) && id[u][v] < 0 && stand(cell[u][v]) && passes(c[0], c[1], u, v)) { id[u][v] = n; open.add(new int[]{u, v}); }
                }
            }
            if (all.size() < 6 && !needed) { for (int[] c : all) { cell[c[0]][c[1]] = SOLID; id[c[0]][c[1]] = -2; } } else n++;
        }
        count[0] = n;
        return id;
    }

    /** The top step can only be walked on to from its own end. */
    private boolean passes(int x, int z, int u, int v) {
        if (cell[x][z] == TOP && cell[u][v] == TOP) return true;
        if (cell[x][z] == TOP) return u - x == DX[dir[x][z]] && v - z == DZ[dir[x][z]];
        if (cell[u][v] == TOP) return x - u == DX[dir[u][v]] && z - v == DZ[dir[u][v]];
        return true;
    }

    private void connect() {
        int[] n = new int[1];
        int[][] id = pieces(n);
        Map<Long, List<int[]>> pairs = new LinkedHashMap<>();
        for (int x = 1; x < S - 1; x++) for (int z = 1; z < S - 1; z++) {
            if (cell[x][z] != WALL) continue;
            for (int ns = 0; ns < 2; ns++) {
                int ax = ns == 1 ? x : x - 1, az = ns == 1 ? z - 1 : z, bx = ns == 1 ? x : x + 1, bz = ns == 1 ? z + 1 : z;
                int a = id[ax][az], b = id[bx][bz];
                if (a < 0 || b < 0 || a == b || cell[ax][az] != FREE || cell[bx][bz] != FREE) continue;
                if (ns == 1 ? stand(cell[x - 1][z]) || stand(cell[x + 1][z]) : stand(cell[x][z - 1]) || stand(cell[x][z + 1])) continue;      // (a post by an opening)
                pairs.computeIfAbsent((long) Math.min(a, b) << 32 | Math.max(a, b), q -> new ArrayList<>()).add(new int[]{x, z, ns});
            }
        }
        int[] root = new int[n[0]];
        for (int q = 0; q < root.length; q++) root[q] = q;
        List<Map.Entry<Long, List<int[]>>> all = new ArrayList<>(pairs.entrySet());
        Collections.shuffle(all, r);
        List<Map.Entry<Long, List<int[]>>> rest = new ArrayList<>();
        for (var e : all) {
            int a = find(root, (int) (e.getKey() >> 32)), b = find(root, (int) (long) e.getKey());
            if (a == b) { rest.add(e); continue; }
            root[a] = b;
            door(e.getValue());
        }
        for (var e : rest) if (r.nextInt(100) < 30 || street == 1 && fronts(e.getValue()) && r.nextInt(100) < 40) door(e.getValue());
    }

    private boolean fronts(List<int[]> at) { return at.get(0)[2] == 1 && (at.get(0)[1] == 11 || at.get(0)[1] == 28); }

    static int find(int[] root, int a) { while (root[a] != a) a = root[a] = root[root[a]]; return a; }

    private void door(List<int[]> at) {
        for (int t = 0; t < 12; t++) {
            int[] c = at.get(r.nextInt(at.size()));
            int x = c[0], z = c[1];
            boolean ns = c[2] == 1, front = street > 0 && ns && (z == 11 || z == 28);
            if (t < 11) for (Door d : doors) if (Math.abs(d.x - x) + Math.abs(d.z - z) < 3) { ns = !ns; break; }
            if (ns != (c[2] == 1)) continue;
            int type = front ? 3 : r.nextInt(100) < 58 ? 0 : r.nextInt(100) < 55 ? 1 : 2;
            if (type == 2) for (int q = -1; q <= 1; q += 2) { int u = ns ? x + q : x, v = ns ? z : z + q; boolean ok = false; for (int[] o : at) ok |= o[0] == u && o[1] == v; if (!ok) type = 1; }
            for (int q = type == 2 ? -1 : 0; q <= (type == 2 ? 1 : 0); q++) cell[ns ? x + q : x][ns ? z : z + q] = FREE;
            doors.add(new Door(x, z, ns, type));
            for (int d = -2; d <= 2; d++) hold(ns ? x : x + d, ns ? z + d : z, type, ns);
            return;
        }
    }

    // ------------------------------------------------------------------ what the rooms are

    /** The room you arrive in is the one nearest the middle that isn't a hallway. */
    private void nookAt() {
        if (!nook(k, i, j)) return;
        Area best = null;
        double least = 1e9;
        for (Area a : areas) {
            double d = Math.hypot((a.x0 + a.x1) / 2. - 20, (a.z0 + a.z1) / 2. - 20) + (a.w() < 5 || a.d() < 5 ? 100 : 0) + (a.kind != null ? 200 : 0);
            if (d < least) { least = d; best = a; }
        }
        best.kind = Kind.NOOK;
        best.fixed = true;
    }

    /** A long room, now and then, has the front of a house along one wall, lit windows and all: which wall (0 its north, 3 its west), or -1 [BRIEF 23 Dec "sometimes a house front is inside a house"; one in 32 is a DEFAULT]. */
    public static int houseFront(Area a) {
        if (a.kind != Kind.HALL && a.kind != Kind.LIVING && a.kind != Kind.DINING && a.kind != Kind.BASEMENT || a.noFront || (a.roll >>> 52 & 31) != 0 || Math.max(a.w(), a.d()) < 8 || Math.min(a.w(), a.d()) < 3) return -1;
        return a.w() >= a.d() ? 0 : 3;
    }

    /** One of the rare rooms, if the dice say so and it would fit. */
    private Kind rare(Area a, int q) {
        int up = k - GROUND, n = a.w() * a.d(), least = Math.min(a.w(), a.d());
        if (least < 5) return null;
        if (up >= 0 && up < 2 && n >= 30 && (q -= RARE_BIRTHDAY) < 0) return Kind.BIRTHDAY;
        if (up >= 0 && n >= 40 && (q -= RARE_MODEL) < 0) return Kind.MODEL;
        if (up > 0 && n >= 25 && (q -= RARE_YOURS) < 0) return Kind.YOURS;
        if (k == 0 && (q -= RARE_DEEP * 6) < 0) return Kind.DEEP_DOOR;
        if ((q -= RARE_UPSIDE) < 0) return Kind.UPSIDE;
        if (up >= 0 && n >= 30 && (q -= RARE_TREE) < 0) return Kind.TREE;
        if (n >= 40 && (q -= RARE_DUNES) < 0) return Kind.DUNES;
        return null;
    }

    private Kind kind(Area a) {
        int up = k - GROUND, n = a.w() * a.d(), least = Math.min(a.w(), a.d());
        Kind rare = rare(a, r.nextInt(10000));
        if (rare != null) return rare;
        if (n <= 14 || least <= 2) return least <= 2 && n > 14 ? Kind.HALL : r.nextInt(up < 0 ? 5 : 3) == 0 ? Kind.BATH : Kind.CLOSET;
        Object[] w;
        if (up < 0) w = new Object[]{Kind.BASEMENT, 52, Kind.LAUNDRY, 12, Kind.THEATRE, n >= 45 ? 9 : 0, Kind.GARAGE, n >= 45 && up > -3 ? 6 : 0, Kind.LIVING, up > -4 ? 8 : 2, Kind.BED, 6, Kind.BATH, n < 36 ? 6 : 0, Kind.KITCHEN, 4, Kind.ODD, 8 - up,
                Kind.NOOK, 3, Kind.RENOVATION, 4 - up};
        else if (up < 2) w = new Object[]{Kind.LIVING, 24, Kind.KITCHEN, 16, Kind.DINING, 11, Kind.BED, up == 0 ? 8 : 24, Kind.BATH, n < 36 ? 10 : 0, Kind.SUNROOM, n >= 36 ? 5 : 0, Kind.NORMAL, 6, Kind.RENOVATION, 4, Kind.ODD, 5, Kind.NOOK, 2, Kind.LAUNDRY, 4, Kind.GARAGE, up == 0 && n >= 45 ? 4 : 0};
        else w = new Object[]{Kind.ATTIC, 20 + up * 18, Kind.BED, 26, Kind.BATH, n < 36 ? 8 : 0, Kind.LIVING, 10, Kind.NORMAL, 6, Kind.ODD, 6, Kind.RENOVATION, 4};
        int sum = 0;
        for (int t = 1; t < w.length; t += 2) sum += (int) (w[t] = (int) Math.round((int) w[t] * WEIGHT[((Kind) w[t - 1]).ordinal()]));
        if (sum <= 0) return up < 0 ? Kind.BASEMENT : Kind.LIVING;
        int g = r.nextInt(sum);
        for (int t = 0; t < w.length; t += 2) if ((g -= (int) w[t + 1]) < 0) return (Kind) w[t];
        return Kind.BASEMENT;
    }

    /** A long hallway, very rarely, is the same few steps of hallway over and over; and a dining room goes by a kitchen if there is one. */
    private void neighbours() {
        for (Area a : areas) {
            if (a.kind == Kind.HALL && Math.max(a.w(), a.d()) >= 20 && r.nextInt(10000) < RARE_REPEAT) a.kind = Kind.REPEAT;
            if (a.kind != Kind.KITCHEN) continue;
            for (Area b : areas) if (b.kind == Kind.BED && !b.fixed && (b.x0 == a.x1 || b.x1 == a.x0) && b.z0 < a.z1 && b.z1 > a.z0 && r.nextBoolean()) b.kind = Kind.DINING;
        }
    }

    /** Whether a section's floor has a glowing door back to the offices, or the one front door that's real. */
    public static boolean wayBack(long seed, int k, int i, int j) { return dice(WAY_BACK_IN, seed, k, i, j, 0xBAC4D002L) == 0 && big(seed, k, i, j) == 0; }

    public static boolean frontDoor(long seed, int k, int i, int j) { return k >= GROUND && dice(Math.max(1, FRONT_IN * 5 / FLOORS), seed, k, i, j, 0xF207D002L) == 0 && FRONT_IN > 0 && big(seed, k, i, j) == 0; }
}
