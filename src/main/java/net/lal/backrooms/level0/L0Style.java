package net.lal.backrooms.level0;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.lal.backrooms.BackroomsGenerator;

/**
 * Level 0's three styles [BRIEF 28 Dec]: <b>Rooms</b> (rooms, halls and corridors with walls round them), <b>Open</b> (one endless space, walls standing about in
 * it) and <b>Hybrid</b> (areas of both, running into each other). A world keeps its own ({@link net.lal.backrooms.BackroomsTiles#style}).
 *
 * <p>Which it is at any place comes from the world's seed and the place alone, so a section can be planned without looking at the ones round it, and they will still
 * agree about what is on the edge between them.
 */
public enum L0Style {
    ROOMS, OPEN, HYBRID;

    /** Test hook: every new section in this style, whatever the world's is. */
    public static volatile L0Style force;

    /** Cells of a section, each way; each one is Rooms or Open. */
    public static final int CELLS = 5;
    private static final int TILE = BackroomsGenerator.TILE;

    public static L0Style named(String s) {
        for (L0Style v : values()) if (v.name().equalsIgnoreCase(s)) return v;
        return HYBRID;
    }

    /** What one section is, before anything is built in it: the lines its cells lie between, which of them are open, and the stairwell to the Studio. */
    public static final class Section {
        public final int tx, tz, k;
        /** Six lines each way: cell i is from x[i] to x[i + 1] - 1. */
        public final int[] x = new int[CELLS + 1], z = new int[CELLS + 1];
        public final boolean[][] open = new boolean[CELLS][CELLS];
        /** The middle of the stairwell down to the Studio, or null. */
        public final int[] shaft;
        /** The End Is Near stands here, or The Photo: then it is all Rooms. */
        public final boolean shop, photo;
        /** The long corridor, if it goes through here: {0 along x or 1 along z, its first column across, 0 the section it starts in or 1 where it ends}. */
        public final int[] lane;
        private final byte[] ix = new byte[TILE], iz = new byte[TILE];

        Section(long seed, L0Style style, int tx, int tz, int k) {
            this.tx = tx;
            this.tz = tz;
            this.k = k;
            shop = k == 0 && net.lal.backrooms.shop.EndShop.of(seed, tx, tz) != null;
            photo = k == 0 && !shop && ThePhoto.here(seed, tx, tz);
            if (k == 0 && net.lal.backrooms.studio.StudioLinks.hasLevel0Stair(seed, tx, tz)) {
                int[] c = net.lal.backrooms.layers.Shaft.cellCenter(seed, tx, tz, net.lal.backrooms.layers.Shaft.SALT_LS);
                shaft = new int[]{c[0] - tx * TILE, c[1] - tz * TILE};
            } else shaft = null;
            int[] w = k == 0 && style != ROOMS && !shop && !photo ? lane(seed, tx, tz) : null;
            lane = w;
            lines(x, seed, 1, shaft == null ? -99 : shaft[0], w != null && w[0] == 1 ? w[1] + 2 : -99);
            lines(z, seed, 2, shaft == null ? -99 : shaft[1], w != null && w[0] == 0 ? w[1] + 2 : -99);
            for (int i = 0; i < CELLS; i++) {
                for (int a = x[i]; a < x[i + 1]; a++) ix[a] = (byte) i;
                for (int a = z[i]; a < z[i + 1]; a++) iz[a] = (byte) i;
                for (int j = 0; j < CELLS; j++) open[i][j] = !shop && !photo && cell(seed, style, tx * CELLS + i, tz * CELLS + j);
            }
        }

        /** The lines, a little off an even grid, and never through the stairwell. */
        private void lines(int[] at, long seed, int salt, int keep, int way) {
            at[CELLS] = TILE;
            for (int i = 1; i < CELLS; i++) {
                int p = TILE / CELLS * i + (int) Math.floorMod(L0Tower.hash(seed, tx, tz, 31000 + salt * 100 + i + 1000L * k), 13L) - 6;
                if (Math.abs(p - keep) < 12) p = p < keep ? keep - 12 : keep + 12;
                if (Math.abs(p - way) < 15) p = p < way ? way - 15 : way + 15;
                at[i] = p;
            }
        }

        public boolean open(int lx, int lz) {
            return open[ix[lx]][iz[lz]] && !inLane(lx, lz);
        }

        public boolean inLane(int lx, int lz) {
            if (lane == null) return false;
            int a = lane[0] == 0 ? lz : lx;
            return a >= lane[1] && a < lane[1] + L0Scale.LANE;
        }

        /** Whether a rectangle is all one or all the other. */
        public boolean even(int x0, int z0, int x1, int z1) {
            if (x0 < 0 || z0 < 0 || x1 >= TILE || z1 >= TILE) return false;
            if (lane != null && (lane[0] == 0 ? z0 < lane[1] + L0Scale.LANE && z1 >= lane[1] : x0 < lane[1] + L0Scale.LANE && x1 >= lane[1])) return false;
            boolean o = open(x0, z0);
            for (int i = ix[x0]; i <= ix[x1]; i++) for (int j = iz[z0]; j <= iz[z1]; j++) if (open[i][j] != o) return false;
            return true;
        }

        /** How much of it is open, 0 to 1. */
        public double share() {
            double n = 0;
            for (int i = 0; i < CELLS; i++) for (int j = 0; j < CELLS; j++) if (open[i][j]) n += (double) (x[i + 1] - x[i]) * (z[j + 1] - z[j]);
            return n / TILE / TILE;
        }
    }

    private static final Map<String, Section> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Section> e) {
            return size() > 256;
        }
    });

    public static Section section(long seed, L0Style style, int tx, int tz, int k) {
        String key = seed + ":" + style.ordinal() + ":" + tx + ":" + tz + ":" + k + ":" + ThePhoto.force + net.lal.backrooms.shop.EndShop.force + forceLane + BackroomsGenerator.forceStudioStair;
        Section s = CACHE.get(key);
        if (s == null) CACHE.put(key, s = new Section(seed, style, tx, tz, k));
        return s;
    }

    /** The long corridor: one to a big square of sections, running through two of them. */
    private static int[] lane(long seed, int tx, int tz) {
        double every = L0Config.get().longCorridor;
        if (forceLane) { if (Math.floorMod(tz, 2) == 0) return new int[]{0, laneAt(seed, tx - Math.floorMod(tx, 2), tz, 0), Math.floorMod(tx, 2)}; return null; }
        if (every <= 0) return null;
        int n = Math.max(3, (int) Math.round(Math.sqrt(every))), bx = Math.floorDiv(tx, n), bz = Math.floorDiv(tz, n);
        long h = L0Tower.hash(seed, bx, bz, 53000);
        int axis = (int) (h >>> 3 & 1), a = (int) Math.floorMod(h >>> 5, (long) (n - 1)), b = (int) Math.floorMod(h >>> 25, (long) n);
        int x = bx * n + (axis == 0 ? a : b), z = bz * n + (axis == 0 ? b : a), part = axis == 0 ? tx - x : tz - z;
        if (part < 0 || part > 1 || (axis == 0 ? tz != z : tx != x)) return null;
        for (int i = 0; i < 2; i++) {                                         // (never through The End Is Near or The Photo)
            int sx = x + (axis == 0 ? i : 0), sz = z + (axis == 1 ? i : 0);
            if (net.lal.backrooms.shop.EndShop.of(seed, sx, sz) != null || ThePhoto.here(seed, sx, sz)) return null;
        }
        int at = laneAt(seed, x, z, axis);
        return at < 0 ? null : new int[]{axis, at, part};
    }

    /** Test hook: every other row of sections has one. */
    public static volatile boolean forceLane;

    /** Where across the two sections it runs: well clear of a stairwell in either. */
    private static int laneAt(long seed, int x, int z, int axis) {
        for (int t = 0; t < 40; t++) {
            int p = 40 + (int) Math.floorMod(L0Tower.hash(seed, x, z, 54000 + t), 115L);
            boolean ok = true;
            for (int i = 0; i < 2; i++) {
                int sx = x + (axis == 0 ? i : 0), sz = z + (axis == 1 ? i : 0);
                if (!net.lal.backrooms.studio.StudioLinks.hasLevel0Stair(seed, sx, sz)) continue;
                int[] c = net.lal.backrooms.layers.Shaft.cellCenter(seed, sx, sz, net.lal.backrooms.layers.Shaft.SALT_LS);
                if (Math.abs((axis == 0 ? c[1] - sz * TILE : c[0] - sx * TILE) - p) < 30) ok = false;
            }
            if (ok) return p;
        }
        return -1;
    }

    /** Whether a cell is open. In Hybrid: wide areas (about 3 to 8 sections across) with ragged borders and strays either side of them, so one runs into the other; rooms are likelier near the middle of the world. */
    static boolean cell(long seed, L0Style style, int cx, int cz) {
        if (style != HYBRID) return style == OPEN;
        double area = Math.max(0.5, L0Config.get().hybridArea) * CELLS;
        double d = Math.hypot(cx, cz) / CELLS / 6;
        double v = 0.62 * noise(seed, 41, cx / area, cz / area) + 0.26 * noise(seed, 42, cx / 4.0, cz / 4.0) + 0.12 * (Math.floorMod(L0Tower.hash(seed, cx, cz, 43), 1000L) / 1000.0);
        return v > 0.49 + (0.5 - L0Config.get().hybridOpen) * 0.6 + 0.2 * Math.exp(-d * d);
    }

    /** Smooth noise, 0 to 1. */
    static double noise(long seed, int salt, double x, double z) {
        long ix = (long) Math.floor(x), iz = (long) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = at(seed, salt, ix, iz), b = at(seed, salt, ix + 1, iz), c = at(seed, salt, ix, iz + 1), e = at(seed, salt, ix + 1, iz + 1);
        return (a + (b - a) * fx) * (1 - fz) + (c + (e - c) * fx) * fz;
    }

    private static double at(long seed, int salt, long ix, long iz) {
        return (L0Tower.hash(seed, ix, iz, 52000 + salt) >>> 11) * 0x1.0p-53;
    }

    private static double[] RANK;

    /** The same noise, evened out: a tenth of all places are under 0.1, half under 0.5, and so on. */
    static double even(long seed, int salt, double x, double z) {
        if (RANK == null) {
            double[] s = new double[20001];
            java.util.Random r = new java.util.Random(5);
            for (int i = 0; i < s.length; i++) s[i] = noise(12345, 7, r.nextDouble() * 1000, r.nextDouble() * 1000);
            java.util.Arrays.sort(s);
            RANK = s;
        }
        int i = java.util.Arrays.binarySearch(RANK, noise(seed, salt, x, z));
        return (i < 0 ? -i - 1 : i) / (double) RANK.length;
    }

    // ------------------------------------------------------------------ the edges between sections

    /** A doorway in an edge: how far along it, how wide, and how high. */
    public record Gate(int at, int wide, int high) {}

    /** Whether a doorway there would be in the way of a long corridor's end. */
    static boolean byLane(Section s, int side, int p, int w) {
        return s.lane != null && s.lane[0] == side / 2 && p + w + 6 > s.lane[1] && p - 6 < s.lane[1] + L0Scale.LANE;
    }

    /** Whether a doorway there would come out where one of the section's areas stops and the next one starts. */
    static boolean onLine(Section s, int side, int p, int w) {
        for (int at : side < 2 ? s.z : s.x) if (p + w + 3 > at && p - 3 < at) return true;
        return false;
    }

    /** The section either side of an edge: side 0 west, 1 east, 2 north, 3 south. */
    static Section over(long seed, L0Style style, Section s, int side) {
        return section(seed, style, s.tx + (side == 0 ? -1 : side == 1 ? 1 : 0), s.tz + (side == 2 ? -1 : side == 3 ? 1 : 0), s.k);
    }

    /** Whether a section is open right at one of its edges. */
    static boolean openAt(Section s, int side, int p) {
        return switch (side) { case 0 -> s.open(0, p); case 1 -> s.open(TILE - 1, p); case 2 -> s.open(p, 0); default -> s.open(p, TILE - 1); };
    }

    /**
     * The doorways in one edge, the same from both sides: 3 to 6 of them [BRIEF], wherever it isn't open on both sides (there it needs none), well clear of the
     * corners, of each other, and of where one kind gives way to the other.
     */
    public static java.util.List<Gate> gates(long seed, L0Style style, Section s, int side) {
        Section o = over(seed, style, s, side);
        int opp = side ^ 1;
        java.util.Random r = new java.util.Random(L0Tower.hash(seed, 2L * s.tx + (side == 0 ? -1 : side == 1 ? 1 : 0), 2L * s.tz + (side == 2 ? -1 : side == 3 ? 1 : 0), 61000 + s.k));
        java.util.List<Gate> out = new java.util.ArrayList<>();
        if (s.lane != null && s.lane[0] == side / 2 && o.lane != null && o.lane[0] == s.lane[0] && (side & 1) == 1 - s.lane[2]) out.add(new Gate(s.lane[1] + 1, L0Scale.LANE - 2, 4));   // the long corridor goes straight on
        int walled = 0;
        for (int p = 0; p < TILE; p++) if (!openAt(s, side, p) || !openAt(o, opp, p)) walled++;
        if (walled < 20) return out;
        int want = Math.max(1, (3 + r.nextInt(4)) * walled / TILE) + out.size();
        for (int t = 0; t < 200 && out.size() < want; t++) {
            boolean plain = r.nextInt(5) == 0;
            int w = plain ? 3 + r.nextInt(3) : r.nextInt(10) < 6 ? 1 : 2, p = 10 + r.nextInt(TILE - 20 - w);
            boolean ok = !byLane(s, side, p, w) && !byLane(o, opp, p, w) && !onLine(s, side, p, w) && !onLine(o, opp, p, w);
            if (openAt(s, side, p) || openAt(o, opp, p)) ok &= p >= 26 && p + w <= TILE - 26;      // (the open space's corners are laid without looking at the doorways)
            for (Gate g : out) ok &= p > g.at + g.wide + 14 || p + w + 14 < g.at;
            for (int q = p - 5; q < p + w + 5 && ok; q++)
                ok = !(openAt(s, side, q) && openAt(o, opp, q)) && openAt(s, side, q) == openAt(s, side, p) && openAt(o, opp, q) == openAt(o, opp, p);
            if (ok) out.add(new Gate(p, w, 3));
        }
        return out;
    }
}
