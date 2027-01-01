package net.lal.backrooms.collective.plan;

import java.util.LinkedHashMap;
import java.util.Map;

/** The whole level, as something you can ask about: every answer comes from the world's seed and the place, so everyone gets the same. */
public final class Gen {
    /** A sector is 256 blocks across; the lines everything is set out on run 16 apart, the first 8 in. */
    public static final int SECTOR = 256, LINES = 16, UNDER = 18, MAIN = 60, UPPER = 112;
    /** North, east, south, west. */
    static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    public enum Area { CORRIDORS, DARK, HALL, WARD, INSTITUTION, CISTERN, VOID, PLAZA, COPIES, HOUSING, MACHINES, ARCHIVE }

    public final long seed;
    final double[] weights;
    public final double unsafe, wells;
    /** How often the surveyors left a note where they could have, and how often her photograph hangs in a tunnel or a corridor (one in so many). */
    public double notes = .35, photoUnder = 5, photoMain = 12;
    /** The share of areas that are something to talk about, and the share with a way out, a stair with no top, a camp. */
    public double landmarks = .06, exits = .5, loops = .2, camps = .3;

    public Gen(long seed, double[] weights, double unsafe, double wells) {
        this.seed = seed; this.weights = weights; this.unsafe = unsafe; this.wells = wells;
    }

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static long hash(long seed, long a, long b, long c) {
        return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L)));
    }

    public static double unit(long h) { return (h >>> 11) * 0x1.0p-53; }

    private Area pick(int sx, int sz, int salt) {
        double sum = 0;
        for (double w : weights) sum += w;
        double x = unit(hash(seed, sx, sz, 31 + salt)) * sum;
        for (int i = 0; i < weights.length; i++) if ((x -= weights[i]) < 0) return Area.values()[i];
        return Area.CORRIDORS;
    }

    /** Rarely, four areas together are one hall. */
    public boolean endless(int sx, int sz) { return weights[Area.HALL.ordinal()] > 0 && !blank(sx & ~1, sz & ~1) && !blank(sx | 1, sz & ~1) && !blank(sx & ~1, sz | 1) && !blank(sx | 1, sz | 1) && unit(hash(seed, sx >> 1, sz >> 1, 91)) < landmarks * .4; }

    private Area first(int sx, int sz) {
        if (blank(sx, sz)) return Area.CORRIDORS;
        if (endless(sx, sz)) return Area.HALL;
        Area a = pick(sx, sz, 0);
        if (a == Area.CORRIDORS && (blank(sx, sz - 1) || blank(sx + 1, sz) || blank(sx, sz + 1) || blank(sx - 1, sz)))
            for (int salt = 200; salt < 264 && a == Area.CORRIDORS; salt++) a = pick(sx, sz, salt);
        if (a == Area.HALL && (endless(sx, sz - 1) || endless(sx + 1, sz) || endless(sx, sz + 1) || endless(sx - 1, sz)))              // (beside an endless one, no ordinary one)
            for (int salt = 100; salt < 164 && a == Area.HALL; salt++) a = pick(sx, sz, salt);
        return a == Area.HALL && weights[Area.CORRIDORS.ordinal()] > 0 && (endless(sx, sz - 1) || endless(sx + 1, sz) || endless(sx, sz + 1) || endless(sx - 1, sz)) ? Area.CORRIDORS : a;
    }

    /** Never the same as the area beside it: on a chessboard, the black squares keep their first pick and the white ones choose round them. (Only a hall may run on into a hall, where there's an endless one.) */
    public Area area(int sx, int sz) {
        if (Math.floorMod(sx + sz, 2) == 0 || endless(sx, sz) || blank(sx, sz)) return first(sx, sz);
        Area[] by = {first(sx, sz - 1), first(sx + 1, sz), first(sx, sz + 1), first(sx - 1, sz)};
        next:
        for (int salt = 0; salt < 64; salt++) {
            Area a = pick(sx, sz, salt);
            for (Area b : by) if (a == b) continue next;
            return a;
        }
        next:
        for (Area a : Area.values()) {
            if (weights[a.ordinal()] <= 0) continue;
            for (Area b : by) if (a == b) continue next;
            return a;
        }
        return Area.CORRIDORS;
    }

    /** Both areas beside an edge get the same number for it. */
    long edge(int sx, int sz, int side, int salt) { return hash(seed, 2L * sx + DX[side], 2L * sz + DZ[side], 1000 + salt); }

    /** Which line the wide street crosses this edge on. */
    public int gate(int sx, int sz, int side) { return 3 + 2 * (int) Long.remainderUnsigned(edge(sx, sz, side, 0), 5); }

    /** Whether a smaller way crosses it on line {@code i}. */
    boolean way(int sx, int sz, int side, int i) { return Math.abs(i - gate(sx, sz, side)) > 1 && i > 0 && i < LINES - 1 && unit(edge(sx, sz, side, 10 + i)) < .28; }

    /** Whether a tunnel does (tunnels lie under the odd lines); where the street crosses there's always one. */
    boolean tunnel(int sx, int sz, int side, int i) { return (i & 1) == 1 && (i == gate(sx, sz, side) || unit(edge(sx, sz, side, 40 + i)) < .45); }

    /** The number on an area's signs: a letter, A to H, and a figure. */
    public static int code(int sx, int sz) { return Math.floorMod(sx, 8) * 8 + Math.floorMod(sz, 8); }

    /** The code that is on no wall in this world. */
    public int missing() { return (int) Long.remainderUnsigned(hash(seed, 3, 7, 64), 64); }

    /** An area that ought to have it: its signs are blank, and the first room is in it (the same room, whichever of them you come to). */
    public boolean blank(int sx, int sz) { return weights[Area.CORRIDORS.ordinal()] > 0 && code(sx, sz) == missing(); }

    /** The first room, if it's in this area: its lowest corner, and its door. */
    public int[] firstRoom(int sx, int sz) { return blank(sx, sz) ? sector(sx, sz).first : null; }

    private final Map<Long, Sector> made = new LinkedHashMap<>(16, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Sector> e) { return size() > 24; }
    };

    public synchronized Sector sector(int sx, int sz) {
        long k = (long) sx << 32 ^ sz & 0xffffffffL;
        Sector s = made.get(k);
        if (s == null) made.put(k, s = new Sector(this, sx, sz));
        return s;
    }

    /** What has been built since: by area, {kind, line, line, way (1 east, 2 south) or side}. */
    private final Map<Long, java.util.List<int[]>> changes = new java.util.HashMap<>();
    public static final int OPEN = 0, CLOSE = 1, ROOM = 2;

    public synchronized void change(int sx, int sz, int[] c) {
        long k = (long) sx << 32 ^ sz & 0xffffffffL;
        changes.computeIfAbsent(k, q -> new java.util.ArrayList<>()).add(c);
        made.remove(k);
    }

    /** Takes back the last one. */
    public synchronized void unchange(int sx, int sz) {
        long k = (long) sx << 32 ^ sz & 0xffffffffL;
        changes.get(k).removeLast();
        made.remove(k);
    }

    java.util.List<int[]> changes(int sx, int sz) { return changes.getOrDefault((long) sx << 32 ^ sz & 0xffffffffL, java.util.List.of()); }

    /** What could be built about a crossing without anyone ending up shut in: a new way, a way walled up where there's another round, a new room. */
    public java.util.List<int[]> could(int sx, int sz, int i, int j) { return sector(sx, sz).could(i, j); }

    /** Where things are in an area, or null: its surveyors' camp's chest, the foot of its way out, the foot of its stair with no top, the middle of its cylinder plaza. */
    public int[] camp(int sx, int sz) { return sector(sx, sz).camp; }

    public int[] exit(int sx, int sz) { return sector(sx, sz).exit; }

    public int[] loop(int sx, int sz) { return sector(sx, sz).loop; }

    public int[] cylinders(int sx, int sz) { return sector(sx, sz).cylinders; }

    public int[] doors(int sx, int sz) { return sector(sx, sz).doors; }

    public int[] great(int sx, int sz) { return sector(sx, sz).great; }

    /** The north-west corner of an area's well, or null. */
    public int[] well(int sx, int sz) {
        Sector s = sector(sx, sz);
        return s.wi < 0 ? null : new int[]{s.lx(s.wi) - 4, s.lz(s.wj) - 4};
    }

    /** Everything in a rectangle of ground, worked out. */
    public Vox vox(int x0, int z0, int x1, int z1) {
        Vox v = new Vox(seed, x0, z0, x1, z1);
        for (int sx = Math.floorDiv(v.x0, SECTOR); sx <= Math.floorDiv(v.x0 + v.X - 1, SECTOR); sx++)
            for (int sz = Math.floorDiv(v.z0, SECTOR); sz <= Math.floorDiv(v.z0 + v.Z - 1, SECTOR); sz++) sector(sx, sz).draw(v);
        Dress.all(this, v);
        return v;
    }
}
