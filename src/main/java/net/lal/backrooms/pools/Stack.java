package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.lal.backrooms.maze.MazeGrid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What is planned for all the floors of a region at once [23 Dec]: the stairs and the other ways between floors, the atriums, and every area that is made block by block. A feature
 * is a rectangle of the maze's nodes, kept clear for it on every floor it touches, with a walkway inside its walls on each; painted once, as a {@link Canvas}, whichever floor is
 * asking. Each floor builds only its own 32 blocks of height of it, so floors can be built in any order and always meet.
 */
public final class Stack {
    static final int N = MazeGrid.N, R = PoolBuilder.REGION;

    /** How many nodes a region has each way. */
    public static int nodes() {
        return N;
    }

    public static final class Feature {
        public final Ways type;
        /** Its nodes, and the floors it touches, the top one first. */
        public final int a, b, w, d, top, bottom;
        public final long salt;
        public final int rx, rz;
        final Stack stack;
        /** The first column inside its walls, and how many there are. */
        public final int x0, z0, wide, deep;
        /** The walking height of its top floor and its bottom floor. */
        public final int hi, lo;

        Feature(Stack s, int rx, int rz, Ways type, int a, int b, int w, int d, int top, int bottom, long salt) {
            stack = s;
            this.rx = rx;
            this.rz = rz;
            this.type = type;
            this.a = a;
            this.b = b;
            this.w = w;
            this.d = d;
            this.top = top;
            this.bottom = bottom;
            this.salt = salt;
            x0 = rx * R + a * 4 + 1;
            z0 = rz * R + b * 4 + 1;
            wide = w * 4 - 1;
            deep = d * 4 - 1;
            hi = s.walk(top);
            lo = s.walk(bottom);
        }

        /** What it is made of. */
        Canvas canvas() {
            Canvas c = stack.canvases.get(this);
            if (c == null) stack.canvases.put(this, c = new Canvas(this));
            return c;
        }

        /** How many floors it joins. */
        public int span() {
            return bottom - top + 1;
        }

        String save() {
            return type.name() + "," + a + "," + b + "," + w + "," + d + "," + top + "," + bottom + "," + salt;
        }

        boolean on(int floor) {
            return floor >= top && floor <= bottom;
        }

        boolean holds(int x, int z) {
            return x >= x0 && z >= z0 && x < x0 + wide && z < z0 + deep;
        }

        /** How many columns from the wall: 0 against it. */
        public int edge(int u, int v) {
            return Math.min(Math.min(u, wide - 1 - u), Math.min(v, deep - 1 - v));
        }

        /** The deck's walking height of the floor whose band a height is in, and how far over it that height is. */
        public int deck(int y) {
            return stack.walk(Floors.at(stack.count, y));
        }

        public Floors.Kind kind(int y) {
            return stack.kinds[Floors.at(stack.count, y)];
        }

        /** A number from 0 to 1, always the same for this feature. */
        public double pick(int k) {
            return (MazeGrid.mix(salt, k, 77, 5) >>> 11) * 0x1.0p-53;
        }
    }

    final ServerLevel level;
    public final int count;
    public final Floors.Kind[] kinds;
    final PoolBuilder[] floors;
    private final long seed;
    private final Map<Long, List<Feature>> plans = new HashMap<>();
    /** The last few features painted: a floor's cell is built in pieces, and the floors one after another. */
    private final Map<Feature, Canvas> canvases = new java.util.LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Feature, Canvas> e) {
            return size() > 14;
        }
    };

    Stack(ServerLevel level, long seed, int count) {
        this.level = level;
        this.seed = seed;
        this.count = count;
        kinds = Floors.stack(count);
        floors = new PoolBuilder[count];
        for (int f = 0; f < count; f++) floors[f] = new PoolBuilder(level, seed ^ MazeGrid.mix(0x5AF3L, Floors.rise(count, f), 1, 2), this, f);
    }

    public PoolBuilder floor(int f) {
        return floors[f];
    }

    /** Builds every floor of a region, at once (tests, commands). */
    public void buildAll(int rx, int rz) {
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) for (int f = 0; f < count; f++) Poolrooms.ensure(level, rx * 2 + i, rz * 2 + j, Poolrooms.FLOOR + f);
    }

    public int main() {
        return Floors.main(count);
    }

    public int walk(int f) {
        return Floors.walk(count, f);
    }

    private static long key(int rx, int rz) {
        return ((long) rx << 32) ^ (rz & 0xFFFFFFFFL);
    }

    /** What a region has. The same until it is built, and written down with the first of it ({@link #note}). */
    public List<Feature> of(int rx, int rz) {
        List<Feature> l = plans.get(key(rx, rz));
        if (l != null) return l;
        l = new ArrayList<>();
        String s = Poolrooms.Data.get(level).find("s|" + rx + "|" + rz + "|");
        if (s != null) {
            for (String t : s.split(";")) {
                if (t.isEmpty()) continue;
                String[] q = t.split(",");
                l.add(new Feature(this, rx, rz, Ways.valueOf(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3]), Integer.parseInt(q[4]), Integer.parseInt(q[5]), Integer.parseInt(q[6]), Long.parseLong(q[7])));
            }
        } else l = new Planner(rx, rz).list;
        if (plans.size() > 400) plans.clear();
        plans.put(key(rx, rz), l);
        return l;
    }

    void note(int rx, int rz) {
        Poolrooms.Data d = Poolrooms.Data.get(level);
        String k = "s|" + rx + "|" + rz + "|";
        if (d.find(k) != null) return;
        StringBuilder b = new StringBuilder();
        for (Feature f : of(rx, rz)) b.append(b.isEmpty() ? "" : ";").append(f.save());
        d.write(k + b);
    }

    /** For tests: forget what was planned and not written down (after a change of the config). */
    public void forget() {
        plans.clear();
    }

    /** For tests and photos: one feature by itself, in a region with nothing else in it, from this floor down over so many; its walls are tile, and nothing is round it. */
    public Feature sample(Ways type, int rx, int rz, int top, int span) {
        Feature f = new Feature(this, rx, rz, type, 2, 2, type.w(span), type.d, top, top + span - 1, MazeGrid.mix(seed, rx, rz, 99));
        plans.put(key(rx, rz), new ArrayList<>(List.of(f)));
        for (int k = f.top; k <= f.bottom; k++) {
            int deck = walk(k);
            for (int x = f.x0 - 1; x <= f.x0 + f.wide; x++) for (int z = f.z0 - 1; z <= f.z0 + f.deep; z++) if (!f.holds(x, z)) for (int y = deck - 16; y <= deck + 15; y++) floors[k].put(x, y - floors[k].dy, z, PoolStyle.TILE.defaultBlockState());
            for (int x = Math.floorDiv(f.x0, 16) * 16; x < f.x0 + f.wide; x += 16) for (int z = Math.floorDiv(f.z0, 16) * 16; z < f.z0 + f.deep; z += 16) build(floors[k], k, x, z);
        }
        return f;
    }

    /** The feature a column belongs to on a floor, or null. */
    public Feature at(int floor, int x, int z) {
        for (Feature f : of(Math.floorDiv(x, R), Math.floorDiv(z, R))) if (f.on(floor) && f.holds(x, z)) return f;
        return null;
    }

    /** The feature a place is in, or null. */
    public Feature within(int x, int y, int z) {
        return at(Floors.at(count, y), x, z);
    }

    // ------------------------------------------------------------------ planning a region

    final class Planner {
        final List<Feature> list = new ArrayList<>();
        final boolean[][][] taken = new boolean[count][N][N];
        final Random r;
        final int rx, rz;

        Planner(int rx, int rz) {
            this.rx = rx;
            this.rz = rz;
            r = new Random(MazeGrid.mix(seed, rx, rz, 0x57ACL));
            PoolBuilder b = floors[main()];
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++)
                if (b.version(rx * 2 + i, rz * 2 + j) < 3) for (int f = 0; f < count; f++) block(f, i * 16 - 1, j * 16 - 1, 18, 18);      // (ground from before)
            if (rx == 0 && rz == 0) block(main(), 2, 2, 6, 6);                          // where you come in
            block(main(), 0, 18, 3, 4);                                                 // the way out's ladder
            PoolConfig.FloorSet c = PoolConfig.get().floors;
            for (Ways w : Ways.values()) w.plan(this, c);
        }

        Floors.Kind[] kinds() {
            return kinds;
        }

        private void block(int f, int a, int b, int w, int d) {
            for (int x = Math.max(0, a); x < Math.min(N, a + w); x++) for (int z = Math.max(0, b); z < Math.min(N, b + d); z++) taken[f][x][z] = true;
        }

        private boolean free(int f, int a, int b, int w, int d) {
            for (int x = a; x < a + w; x++) for (int z = b; z < b + d; z++) if (taken[f][x][z]) return false;
            return true;
        }

        /** Finds room for a feature on every floor from {@code top} to {@code bottom}: never against the region's edge, and a node from any other. */
        boolean put(Ways type, int w, int d, int top, int bottom) {
            next:
            for (int t = 0; t < 240; t++) {
                boolean turn = w != d && r.nextBoolean();
                int x = turn ? d : w, z = turn ? w : d;
                if (x > N - 2 || z > N - 2) return false;
                int a = 1 + r.nextInt(N - x - 1), b = 1 + r.nextInt(N - z - 1);
                for (int f = top; f <= bottom; f++) if (!free(f, a, b, x, z)) continue next;
                for (int f = top; f <= bottom; f++) block(f, a - 1, b - 1, x + 2, z + 2);
                list.add(new Feature(Stack.this, rx, rz, type, a, b, x, z, top, bottom, r.nextLong()));
                return true;
            }
            return false;
        }

        /** Whether a way that goes both ways joins these two floors. */
        boolean joined(int upper) {
            for (Feature f : list) if (f.type.bothWays() && f.on(upper) && f.on(upper + 1)) return true;
            return false;
        }
    }

    // ------------------------------------------------------------------ building

    /** Builds this floor's part of what is in a 16 x 16 square. */
    void build(PoolBuilder b, int floor, int x0, int z0) {
        int deck = walk(floor), from = floor == count - 1 ? -63 : deck - 16, to = floor == 0 ? 318 : deck + 15;
        for (Feature f : of(Math.floorDiv(x0, R), Math.floorDiv(z0, R))) {
            if (!f.on(floor)) continue;
            Canvas c = f.canvas();
            int lo = Math.max(from, c.lo), hi = Math.min(to, c.hi);
            for (int x = Math.max(x0, f.x0); x < Math.min(x0 + 16, f.x0 + f.wide); x++)
                for (int z = Math.max(z0, f.z0); z < Math.min(z0 + 16, f.z0 + f.deep); z++)
                    for (int y = lo; y <= hi; y++) {
                        BlockState s = c.real(x - f.x0, y, z - f.z0);
                        b.put(x, y - b.dy, z, s == null ? PoolStyle.TILE.defaultBlockState() : s);
                    }
        }
    }

    /** The round stairs in this floor's part of a cell, as they are painted now where they are still as they used to be. */
    int mend(PoolBuilder b, int floor, int x0, int z0) {
        int deck = walk(floor), from = floor == count - 1 ? -63 : deck - 16, to = floor == 0 ? 318 : deck + 15, n = 0;
        for (Feature f : of(Math.floorDiv(x0, R), Math.floorDiv(z0, R))) {
            if (!f.on(floor) || f.type != Ways.SPIRAL && f.type.title == null || f.x0 >= x0 + PoolBuilder.CELL || f.z0 >= z0 + PoolBuilder.CELL || f.x0 + f.wide <= x0 || f.z0 + f.deep <= z0) continue;
            Canvas now = f.canvas(), old;
            RoundStair.OLD.set(true);
            try { old = new Canvas(f); } finally { RoundStair.OLD.set(false); }
            for (int x = Math.max(x0, f.x0); x < Math.min(x0 + PoolBuilder.CELL, f.x0 + f.wide); x++)
                for (int z = Math.max(z0, f.z0); z < Math.min(z0 + PoolBuilder.CELL, f.z0 + f.deep); z++)
                    for (int y = Math.max(from, now.lo); y <= Math.min(to, now.hi); y++) {
                        BlockState s = now.real(x - f.x0, y, z - f.z0), t = old.real(x - f.x0, y, z - f.z0);
                        if (s != t) n += b.mendAt(x, y - b.dy, z, t == null ? PoolStyle.TILE.defaultBlockState() : t, s == null ? PoolStyle.TILE.defaultBlockState() : s);
                    }
        }
        return n;
    }
}
