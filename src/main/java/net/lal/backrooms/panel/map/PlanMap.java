package net.lal.backrooms.panel.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.lal.backrooms.Strata;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Locator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * A map drawn from a level's own planner, a square of the plan at a time: what stands in every column of a floor ({@link Cut}). A level only has to say how to cut
 * its plan, what it looks like from afar, and which places are worth a mark.
 */
public abstract class PlanMap implements MapSource {
    public static final byte NONE = 0, FLOOR = 1, WALL = 2, THING = 3, WATER = 4, DROP = 5, STAIR = 6, GLASS = 7, DOOR = 8, LOW = 9, UNSURE = 10;

    /** A square of one floor of the plan, {@code n} blocks wide: what's in each column (x first), and, for places under the sky, its colour from above and how high its top is. */
    public static final class Cut {
        /** The columns that something else is built into afterwards: drawn, but never held against the world. Null for none. */
        public boolean[] loose;
        public final int n;
        public final byte[] what;
        public final int[] colour;
        public final short[] top;
        /** What the planner says there is in it worth a mark (on any floor; only this one's are shown). */
        public final List<Mark> marks = new ArrayList<>();

        public Cut(int n, boolean sky) { this.n = n; what = new byte[n * n]; colour = sky ? new int[n * n] : null; top = sky ? new short[n * n] : null; }

        public void set(int x, int z, byte w) { what[x * n + z] = w; }
    }

    protected final String word;
    protected final int tint;
    private List<Floor> floors;

    protected PlanMap(String word) {
        this.word = word;
        tint = 0xFF000000 | Locator.level(word).colour();
    }

    /** How wide the squares its plan comes in are. */
    protected abstract int unit();

    protected abstract List<Floor> plans(ServerLevel L);

    @Override public int piece() { return unit(); }
    @Override public int[] span(ServerLevel L, int floor) { Floor f = floors(L).get(floor); return new int[]{f.y0() - 1, f.y1()}; }

    /** One square of the plan; on a thread of the map's. {@code known}: what {@link #know} gave for it. */
    protected abstract Cut cut(long seed, int floor, int i, int j, Object known);

    /** What one square needs to be told about the world, on the server's thread and quickly. Null: the seed says it all. */
    protected Object know(ServerLevel L, int floor, int i, int j) { return null; }

    /** Something known about the world, with a word for it that changes whenever it does (which is all that's compared). */
    protected record Known(String stamp, Object it) {
        @Override public String toString() { return stamp; }
    }

    /** From afar. {@code known}: what {@link #look} gave. */
    protected abstract void far(Canvas c, long seed, int floor, Object known);

    /** What the view from afar needs to know about the world. */
    protected Object look(ServerLevel L, int floor, int x0, int z0, int size) { return null; }

    /** Marks and names close to; the plan's own, not those that were written down as they were built. */
    protected void marks(Canvas c, long seed, int floor, Object known) {}

    /** Places written down as they were built: which kind of mark each sort is. Null: not one of this level's. */
    protected String kindOf(String landmark) { return null; }

    @Override
    public List<Floor> floors(ServerLevel L) { return floors == null ? floors = down(L, plans(L)) : floors; }

    /** Every floor reaches down to the one under it (or 24 blocks): whoever's in a pit, a pool or a hole in it is still on it. Never into the level below, where there is one. */
    private static List<Floor> down(ServerLevel L, List<Floor> all) {
        List<Floor> out = new ArrayList<>();
        for (Floor f : all) {
            int low = f.y0() - 24;
            for (Floor q : all) if (q != f && java.util.Arrays.equals(q.at(), f.at()) && q.y0() < f.y0()) low = Math.max(low, q.y1() + 1);
            if (L != null && Strata.isLevel0Dim(L)) while (low < f.y0() && Strata.at(low) != Strata.at(f.y0())) low++;
            out.add(f.downTo(Math.min(low, f.y0() - 1)));
        }
        return List.copyOf(out);
    }

    /** Whether the level's got anything there at all. */
    protected boolean within(int floor, int i, int j) { return true; }

    /** Whether a piece is finished: while it's still being built there's nothing to hold against the plan. On the server's thread. */
    protected boolean built(ServerLevel L, int floor, int i, int j) { return true; }

    // ------------------------------------------------------------------ the squares

    private static final Map<String, Cut> CUTS = Collections.synchronizedMap(new LinkedHashMap<>(1024, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Cut> e) { return size() > 6000; }
    });

    static void forget() { CUTS.clear(); }

    protected String key(long seed, int floor, int i, int j) { return word + "," + seed + "," + floor + "," + i + "," + j; }

    /** For planners that make every floor at once: the others are kept too. */
    protected void keep(long seed, int floor, int i, int j, Cut c) { CUTS.put(key(seed, floor, i, j), c); }

    protected void keep(long seed, int floor, int i, int j, Cut c, Object known) { CUTS.put(key(seed, floor, i, j) + "," + known, c); }

    protected Cut got(long seed, int floor, int i, int j, Object known) {
        String k = key(seed, floor, i, j) + (known == null ? "" : "," + known);
        Cut c = CUTS.get(k);
        if (c == null) CUTS.put(k, c = within(floor, i, j) ? cut(seed, floor, i, j, known) : new Cut(unit(), false));
        return c;
    }

    /** A place worth a mark. */
    public record Mark(String kind, String title, BlockPos at) {}

    /** Places there is only one of, known without looking: asked for once a world, on the server's thread. */
    protected List<Mark> places(ServerLevel L) { return List.of(); }


    private static final Map<String, List<Mark>> MARKS = new HashMap<>();
    private static long marked = Long.MIN_VALUE;
    private static Object of;

    /** What has been written down on this floor of this level; looked through every couple of seconds at most. */
    private List<Mark> written(ServerLevel L, Floor f) {
        long now = L.getServer().getTickCount();
        if (of != L.getServer() || now - marked > 40 || now < marked) { MARKS.clear(); of = L.getServer(); marked = now; }
        return MARKS.computeIfAbsent(word + "/" + f.id(), w -> {
            List<Mark> out = new ArrayList<>();
            for (Mark m : places(L)) if (m.at.getY() >= f.low() - 1 && m.at.getY() <= f.y1()) out.add(m);
            Landmarks l = Landmarks.get(L.getServer());
            String dim = L.dimension().identifier().toString();
            for (String q : List.copyOf(l.kinds())) {
                String k = kindOf(q);
                if (k == null) continue;
                for (Landmarks.At a : l.all(q)) if (a.dimension().equals(dim) && a.pos().getY() >= f.low() - 1 && a.pos().getY() <= f.y1()) out.add(new Mark(k, Level0Map.words(q.substring(q.indexOf(':') + 1)), a.pos()));
            }
            return out;
        });
    }

    private static final Object EMPTY = new Object();

    @Override
    public Job ask(ServerLevel L, int floor, int detail, int i, int j) {
        long seed = L.getSeed();
        int size = size(detail), x0 = i * size, z0 = j * size, u = unit();
        Floor f = floors(L).get(floor);
        List<Mark> here = written(L, f).stream().filter(m -> m.at.getX() >= x0 && m.at.getX() < x0 + size && m.at.getZ() >= z0 && m.at.getZ() < z0 + size).toList();
        StringBuilder stamp = new StringBuilder();
        for (Mark m : here) stamp.append(m.kind).append(m.at.asLong());
        Object far = look(L, floor, x0, z0, size);
        if (far != null) stamp.append(far);
        Map<Long, Object> known = new HashMap<>();
        if (detail == 1) for (int a = Math.floorDiv(x0 - 1, u); a <= Math.floorDiv(x0 + size, u); a++) for (int b = Math.floorDiv(z0 - 1, u); b <= Math.floorDiv(z0 + size, u); b++) {
            Object q = know(L, floor, a, b);
            known.put((long) a << 32 | b & 0xFFFFFFFFL, q == null ? EMPTY : q);
            if (q != null) stamp.append(q);
        }
        return new Job(stamp.toString(), c -> {
            if (detail == 0) far(c, seed, floor, far);
            else {
                near(c, seed, floor, known);
                marks(c, seed, floor, far);
            }
            for (Mark m : here) c.point(m.kind, m.title, m.at.getX() + .5, m.at.getY(), m.at.getZ() + .5);
        });
    }

    private void near(Canvas c, long seed, int floor, Map<Long, Object> known) {
        int u = unit(), n = c.size;
        byte[] w = new byte[(n + 2) * (n + 2)];
        int[] rgb = new int[n * n];
        boolean sky = false;
        for (int a = Math.floorDiv(c.x0 - 1, u); a <= Math.floorDiv(c.x0 + n, u); a++) for (int b = Math.floorDiv(c.z0 - 1, u); b <= Math.floorDiv(c.z0 + n, u); b++) {
            Object k = known.get((long) a << 32 | b & 0xFFFFFFFFL);
            Cut q = got(seed, floor, a, b, k == EMPTY ? null : k);
            for (Mark m : q.marks) point(c, floor, m.kind, m.title, m.at.getX() + .5, m.at.getY(), m.at.getZ() + .5);
            for (int x = Math.max(c.x0 - 1, a * u); x <= Math.min(c.x0 + n, a * u + u - 1); x++) for (int z = Math.max(c.z0 - 1, b * u); z <= Math.min(c.z0 + n, b * u + u - 1); z++) {
                int s = (x - a * u) * u + z - b * u;
                w[(x - c.x0 + 1) * (n + 2) + z - c.z0 + 1] = q.what[s];
                if (q.colour != null && x >= c.x0 && z >= c.z0 && x < c.x0 + n && z < c.z0 + n) { rgb[(x - c.x0) * n + z - c.z0] = q.colour[s]; sky = true; }
            }
        }
        if (sky) { c.grid(0, 0, n, n, (x, z) -> rgb[x * n + z]); return; }
        c.grid(0, 0, n, n, (x, z) -> {
            int at = (x + 1) * (n + 2) + z + 1;
            if (w[at] == WALL) {
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { byte q = w[at + a * (n + 2) + b]; if (q != WALL && q != NONE) return colour(WALL); }
                return 0;                                                              // (solid all round: nothing to see)
            }
            return colour(w[at]);
        });
    }

    protected int colour(byte w) {
        return switch (w) {
            case FLOOR, UNSURE -> mix(tint, 0xFF1C1E24, .62);
            case WALL -> mix(tint, 0xFFFFFFFF, .22);
            case LOW -> mix(tint, 0xFF1C1E24, .2);
            case THING -> mix(tint, 0xFF4A4038, .5);
            case WATER -> 0xFF2E6381;
            case DROP -> 0xFF08090C;
            case STAIR -> mix(tint, 0xFFFFFFFF, .5);
            case GLASS -> 0xFF86B3C4;
            case DOOR -> 0xFFE9D9A0;
            default -> 0;
        };
    }

    /** {@code by} 0: all of the first, 1: all of the second. */
    static int mix(int a, int b, double by) {
        int r = (int) ((a >> 16 & 255) * (1 - by) + (b >> 16 & 255) * by), g = (int) ((a >> 8 & 255) * (1 - by) + (b >> 8 & 255) * by), l = (int) ((a & 255) * (1 - by) + (b & 255) * by);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    /** A colour for every {@code step} blocks each way, by the place in the world in the middle of them; rows of the same are one shape. */
    protected static void coarse(Canvas c, int step, Canvas.Colour by) {
        for (int z = 0; z < c.size; z += step) for (int x = 0; x < c.size; ) {
            int k = by.at(c.x0 + x + step / 2, c.z0 + z + step / 2), e = x + step;
            while (e < c.size && by.at(c.x0 + e + step / 2, c.z0 + z + step / 2) == k) e += step;
            c.fill(x, z, e - x, step, k);
            x = e;
        }
    }

    /** A mark, if it's on this floor. */
    protected void point(Canvas c, int floor, String kind, String title, double x, double y, double z) {
        Floor f = floors == null || floor >= floors.size() ? null : floors.get(floor);
        if (f == null || y >= f.low() - 1 && y <= f.y1()) c.point(kind, title, x, y, z);
    }

    static final int STAR = 0xFFE7C94F, WAY = 0xFFB9BDC9, DOWN = 0xFFA9A79C;

    // ------------------------------------------------------------------ what a column of blocks is

    private static final int REACH = 4;

    /** What's in a column, to somebody standing at {@code y}. */
    static byte sort(Blocks b, int x, int y, int z) {
        BlockState feet = b.at(x, y, z), mid = b.at(x, y + 1, z);
        if (Real.solid(mid) && Real.solid(b.at(x, y + 2, z))) return WALL;
        if (!feet.getFluidState().isEmpty()) return WATER;
        for (BlockState s : new BlockState[]{mid, feet}) {
            if (s.isAir()) continue;
            Block k = s.getBlock();
            if (k instanceof DoorBlock) return DOOR;
            if (k instanceof StairBlock || k instanceof LadderBlock) return STAIR;
            if (k instanceof TransparentBlock) return GLASS;
            if (!s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) return Real.solid(s) ? LOW : THING;
        }
        for (int d = 1; d <= REACH; d++) {
            BlockState s = b.at(x, y - d, z);
            if (!s.getFluidState().isEmpty()) return WATER;
            if (s.getBlock() instanceof StairBlock) return STAIR;
            if (!s.isAir() && !s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) return FLOOR;
        }
        return DROP;
    }

    /** From above: the first thing down from {@code y1} there is any colour to; how high it is goes in {@code top}. */
    static int above(Blocks b, int x, int z, int y1, int y0, int low, short[] top, int at) {
        for (int y = y1; y >= low; y--) {
            BlockState s = b.at(x, y, z);
            if (s.isAir()) continue;
            MapColor m = s.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            if (m == MapColor.NONE) continue;
            top[at] = (short) y;
            return Canvas.shade(0xFF000000 | m.col, Math.clamp(.72 + Math.floorDiv(y - y0 + 1, 3) * .03, .5, 1.05));
        }
        top[at] = Short.MIN_VALUE;
        return 0;
    }

    // ------------------------------------------------------------------ along a line

    @Override
    public Supplier<Slice[]> slice(ServerLevel L, int[] x, int[] z) {
        long seed = L.getSeed();
        int u = unit(), n = floors(L).size();
        List<Map<Long, Object>> known = new ArrayList<>();
        for (int f = 0; f < n; f++) {
            Map<Long, Object> m = new HashMap<>();
            for (int i = 0; i < x.length; i++) {
                int a = Math.floorDiv(x[i], u), b = Math.floorDiv(z[i], u);
                long k = (long) a << 32 | b & 0xFFFFFFFFL;
                if (m.containsKey(k)) continue;
                Object q = know(L, f, a, b);
                m.put(k, q == null ? EMPTY : q);
            }
            known.add(m);
        }
        return () -> {
            Slice[] out = new Slice[n];
            for (int f = 0; f < n; f++) {
                byte[] w = new byte[x.length];
                short[] top = null;
                for (int i = 0; i < x.length; i++) {
                    int a = Math.floorDiv(x[i], u), b = Math.floorDiv(z[i], u);
                    Object q = known.get(f).get((long) a << 32 | b & 0xFFFFFFFFL);
                    Cut c = got(seed, f, a, b, q == EMPTY ? null : q);
                    int at = (x[i] - a * u) * u + z[i] - b * u;
                    w[i] = c.what[at];
                    if (c.top != null) { if (top == null) { top = new short[x.length]; java.util.Arrays.fill(top, Short.MIN_VALUE); } top[i] = c.top[at]; }
                }
                out[f] = new Slice(w, top);
            }
            return out;
        };
    }

    // ------------------------------------------------------------------ against the world

    @Override
    public Supplier<Check> check(ServerLevel L, int floor, int x0, int z0, int w, int d) {
        long seed = L.getSeed();
        int u = unit(), ax = Math.floorDiv(x0, u), az = Math.floorDiv(z0, u), nx = Math.floorDiv(x0 + w - 1, u) - ax + 1, nz = Math.floorDiv(z0 + d - 1, u) - az + 1, low = L.getMinY();
        Floor f = floors(L).get(floor);
        Object[][] known = new Object[nx][nz];
        for (int a = 0; a < nx; a++) for (int b = 0; b < nz; b++) known[a][b] = know(L, floor, ax + a, az + b);
        boolean[][] done = new boolean[nx][nz];
        for (int a = 0; a < nx; a++) for (int b = 0; b < nz; b++) done[a][b] = built(L, floor, ax + a, az + b);
        return () -> {
            Cut[][] all = new Cut[nx][nz];
            for (int a = 0; a < nx; a++) for (int b = 0; b < nz; b++) all[a][b] = got(seed, floor, ax + a, az + b, known[a][b]);
            return (x, z, r, cx, cz) -> {
                int a = Math.floorDiv(x, u) - ax, b = Math.floorDiv(z, u) - az;
                if (a < 0 || b < 0 || a >= nx || b >= nz || !done[a][b]) return 0;
                Cut q = all[a][b];
                int at = Math.floorMod(x, u) * u + Math.floorMod(z, u);
                if (q.loose != null && q.loose[at]) return 0;
                if (q.top != null) {
                    if (q.top[at] == Short.MIN_VALUE) return 0;
                    short[] t = new short[1];
                    above(r, cx, cz, f.y1(), f.y0(), low, t, 0);
                    return Math.abs(t[0] - q.top[at]) <= 1 ? 1 : 2;
                }
                return switch (q.what[at]) {
                    case NONE, UNSURE, THING, LOW, DOOR, GLASS -> 0;
                    case WALL -> Real.solid(r.at(cx, f.y0() + 1, cz)) && Real.solid(r.at(cx, f.y0() + 2, cz)) ? 1 : 2;
                    default -> Real.solid(r.at(cx, f.y0() + 1, cz)) && Real.solid(r.at(cx, f.y0() + 2, cz)) ? 2 : 1;
                };
            };
        };
    }
}
