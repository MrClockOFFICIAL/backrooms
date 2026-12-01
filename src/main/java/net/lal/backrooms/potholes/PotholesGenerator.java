package net.lal.backrooms.potholes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.SupplyBoxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Potholes: an ultra-rare level reached only through a Potholes Generator, in a dimension of
 * its own. A closed lot of broken pavement {@link #SIZE} blocks square (thousands of blocks across)
 * under a concrete roof fifty blocks up, held up by board-formed pillars four blocks square,
 * about every twenty blocks. The ground is asphalt (plain, cracked, alligator-cracked, patched,
 * worn, with faded painted lines) and concrete slabs (plain, cracked, oil-stained), riddled with
 * potholes from shallow dips to craters eighteen wide and fifteen deep, some with stagnant water
 * in the bottom. Black obelisks shoot up between the pillars, from a few blocks to nearly the
 * roof; about one in ten is hollow, with a doorway, storeys reached by a metal ladder, and a strange
 * room on every storey. Sodium lamps in the roof, on the pillars and on rusted street lamps give
 * it a dim orange light; past them, thick dark fog.
 *
 * <p>It's far too big to build in one go, so it is built a chunk at a time around whoever is in
 * it ({@link PotholesBuilder}). Everything in it follows from its seed: any chunk can be built on
 * its own, in any order, and comes out the same, joining its neighbours exactly. Features are
 * laid out on grids of cells (pillars every 20, obelisks one per 36-block cell, potholes one or
 * two per 14-block cell, street lamps one per 24), each worked out from its cell's own hash.
 */
public final class PotholesGenerator {
    public static final int SIZE = 2048;             // blocks across, walls included
    public static final int HEADROOM = 50;           // floor to roof
    public static final int UNDER = 18;              // solid ground under the floor (potholes are cut into it)
    public static final int MAX_DEPTH = 15;
    public static final int FLOOR_Y = 100;
    /** About one chunk in this many has a stair-shaft down into The Collective. */
    public static int SHAFT_RARITY = 900;
    public static final int PILLAR = 4, PILLAR_SPACING = 20;
    public static final int OB_CELL = 36, HOLE_CELL = 14, POST_CELL = 24, WALL = 2;
    /** Each Potholes has its own square of the dimension, this far apart along x. */
    public static final int SPACING = 4096;

    private PotholesGenerator() {}

    public record Pothole(int x, int z, double r, int depth, double steep, int water, double[] wobble) {}
    public record Obelisk(int x0, int z0, int w, int d, int h, boolean interior, Direction door) {}

    public static BlockPos originOf(int index) {
        return new BlockPos(index * SPACING, FLOOR_Y, 0);
    }

    public static BlockPos spawnOf(int index) {
        return originOf(index).offset(SIZE / 2, 1, SIZE / 2);
    }

    public static BlockPos exitOf(int index) {
        return spawnOf(index).offset(2, 0, 0);
    }

    // ------------------------------------------------------------------ hashing

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    static double hash(long seed, int x, int z) {
        return (mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL)) >>> 11) / (double) (1L << 53);
    }

    static long cellSeed(long seed, long salt, int i, int j) {
        return mix(seed ^ salt ^ (i * 0x9E3779B97F4A7C15L) ^ (j * 0xC2B2AE3D27D4EB4FL));
    }

    /** A tiny, cheap random sequence from a seed (for the per-column lookups, which run millions of times). */
    static final class Rand {
        long s;

        Rand(long seed) {
            s = seed;
        }

        int nextInt(int n) {
            s += 0x9E3779B97F4A7C15L;
            return (int) Math.floorMod(mix(s), (long) n);
        }

        float nextFloat() {
            s += 0x9E3779B97F4A7C15L;
            return (mix(s) >>> 40) / (float) (1L << 24);
        }

        boolean nextBoolean() {
            return nextInt(2) == 0;
        }
    }

    /** Smooth value noise in [0, 1). */
    static double noise(long seed, int x, int z, int scale) {
        double fx = x / (double) scale, fz = z / (double) scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = hash(seed, ix, iz), b = hash(seed, ix + 1, iz), c = hash(seed, ix, iz + 1), d = hash(seed, ix + 1, iz + 1);
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    // ------------------------------------------------------------------ the layout

    /** One Potholes: what's where, worked out from its seed on demand (and remembered). Local coordinates: 0 to SIZE - 1. */
    public static final class World {
        public final long seed;
        public final int index;
        public final BlockPos origin;
        final int c = SIZE / 2;
        private final Map<Long, Obelisk> obelisks = new HashMap<>();
        private final Map<Long, Pothole[]> holes = new HashMap<>();
        private final Map<Long, int[]> posts = new HashMap<>();
        private final Map<Long, Canvas> canvases = new LinkedHashMap<>(64, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, Canvas> e) {
                return size() > 48;
            }
        };
        private static final Obelisk NONE = new Obelisk(0, 0, 0, 0, 0, false, Direction.NORTH);
        private static final int[] NO_POST = new int[0];
        private static final Pothole[] NO_HOLES = new Pothole[0];

        public World(long seed, int index) {
            this.seed = seed;
            this.index = index;
            this.origin = originOf(index);
        }

        public boolean inside(int x, int z) {
            return x >= 0 && z >= 0 && x < SIZE && z < SIZE;
        }

        public boolean wall(int x, int z) {
            return x < WALL || z < WALL || x >= SIZE - WALL || z >= SIZE - WALL;
        }

        private final Map<Long, int[]> pillars = new HashMap<>();

        /** The pillar of grid cell (i, j): {x0, z0}, or null (none by the way in, none past the walls, none where an obelisk stands). */
        public synchronized int[] pillar(int i, int j) {
            long key = ((long) i << 32) | (j & 0xffffffffL);
            int[] p = pillars.get(key);
            if (p == null) {
                p = makePillar(i, j);
                if (p == null) p = NO_POST;
                pillars.put(key, p);
            }
            return p.length == 0 ? null : p;
        }

        private int[] makePillar(int i, int j) {
            if (i < 0 || j < 0) return null;
            Rand r = new Rand(cellSeed(seed, 0x50111A5L, i, j));
            int cx = 10 + i * PILLAR_SPACING + r.nextInt(7) - 3, cz = 10 + j * PILLAR_SPACING + r.nextInt(7) - 3;
            int x0 = cx - PILLAR / 2, z0 = cz - PILLAR / 2;
            if (x0 < WALL || z0 < WALL || x0 + PILLAR > SIZE - WALL || z0 + PILLAR > SIZE - WALL) return null;
            if (Math.abs(cx - c) <= 6 && Math.abs(cz - c) <= 6) return null;
            // an obelisk (and three blocks round it) takes the pillar's place
            for (int a = Math.floorDiv(x0 - 3, OB_CELL); a <= Math.floorDiv(x0 + PILLAR + 2, OB_CELL); a++)
                for (int b = Math.floorDiv(z0 - 3, OB_CELL); b <= Math.floorDiv(z0 + PILLAR + 2, OB_CELL); b++) {
                    Obelisk o = obelisk(a, b);
                    if (o != null && x0 + PILLAR + 3 > o.x0() && x0 - 3 < o.x0() + o.w() && z0 + PILLAR + 3 > o.z0() && z0 - 3 < o.z0() + o.d()) return null;
                }
            return new int[]{x0, z0};
        }

        /** (A cell's pillar always lies within its own 20-block cell: x0 is 5 to 11 blocks in.) */
        public boolean pillarAt(int x, int z) {
            int[] p = pillar(Math.floorDiv(x, PILLAR_SPACING), Math.floorDiv(z, PILLAR_SPACING));
            return p != null && x >= p[0] && x < p[0] + PILLAR && z >= p[1] && z < p[1] + PILLAR;
        }

        private boolean pillarNear(int x0, int z0, int x1, int z1) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (pillarAt(x, z)) return true;
            return false;
        }

        /** The obelisk of cell (i, j) (it sits wholly inside its cell, three blocks clear of the edge), or null. */
        public synchronized Obelisk obelisk(int i, int j) {
            long key = ((long) i << 32) | (j & 0xffffffffL);
            Obelisk o = obelisks.get(key);
            if (o == null) {
                o = makeObelisk(i, j);
                obelisks.put(key, o == null ? NONE : o);
            }
            return o == NONE ? null : o;
        }

        private Obelisk makeObelisk(int i, int j) {
            if (i < 0 || j < 0) return null;
            RandomSource r = RandomSource.create(cellSeed(seed, 0x0BE115CL, i, j));
            if (r.nextFloat() > 0.8f) return null;
            boolean interior = r.nextFloat() < 0.1f;
            int w = interior ? 9 + r.nextInt(3) : pickWidth(r);
            int d = interior ? w : Math.max(1, w + (r.nextFloat() < 0.3f ? r.nextInt(3) - 1 : 0));
            int h = interior ? 18 + r.nextInt(26) : pickHeight(r, w);
            int x0 = i * OB_CELL + 4 + r.nextInt(Math.max(1, OB_CELL - 8 - w)), z0 = j * OB_CELL + 4 + r.nextInt(Math.max(1, OB_CELL - 8 - d));
            Direction door = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            if (x0 - 3 < WALL || z0 - 3 < WALL || x0 + w + 3 > SIZE - WALL || z0 + d + 3 > SIZE - WALL) return null;
            if (near(x0, z0, w, d, c, c, 10)) return null;
            return new Obelisk(x0, z0, w, d, h, interior, door);
        }

        /** The obelisk whose footprint, widened by m (up to 3), takes in (x, z). */
        public Obelisk obeliskNear(int x, int z, int m) {
            Obelisk o = obelisk(Math.floorDiv(x, OB_CELL), Math.floorDiv(z, OB_CELL));
            if (o == null || x < o.x0() - m || x >= o.x0() + o.w() + m || z < o.z0() - m || z >= o.z0() + o.d() + m) return null;
            return o;
        }

        /** Where a hollow obelisk's doorstep is: {x, z}, or null. */
        static int[] doorstep(Obelisk o) {
            if (o == null || !o.interior()) return null;
            return new int[]{o.x0() + o.w() / 2 + o.door().getStepX() * (o.w() / 2 + 1), o.z0() + o.d() / 2 + o.door().getStepZ() * (o.d() / 2 + 1)};
        }

        /** The street lamp of cell (i, j): {x, z, height}, or null. */
        public synchronized int[] post(int i, int j) {
            long key = ((long) i << 32) | (j & 0xffffffffL);
            int[] p = posts.get(key);
            if (p == null) {
                p = makePost(i, j);
                if (p == null) p = NO_POST;
                posts.put(key, p);
            }
            return p.length == 0 ? null : p;
        }

        private int[] makePost(int i, int j) {
            if (i < 0 || j < 0) return null;
            RandomSource r = RandomSource.create(cellSeed(seed, 0x9057L, i, j));
            int x = 14 + i * POST_CELL + r.nextInt(9) - 4, z = 14 + j * POST_CELL + r.nextInt(9) - 4;
            if (x < WALL + 2 || z < WALL + 2 || x >= SIZE - WALL - 2 || z >= SIZE - WALL - 2) return null;
            if (pillarNear(x - 1, z - 1, x + 1, z + 1) || obeliskNear(x, z, 2) != null || Math.hypot(x - c, z - c) < 4) return null;
            return new int[]{x, z, 5 + r.nextInt(3)};
        }

        /** (A cell's street lamp is 10 to 18 blocks into its cell.) */
        public boolean postAt(int x, int z) {
            int[] p = post(Math.floorDiv(x - 10, POST_CELL), Math.floorDiv(z - 10, POST_CELL));
            return p != null && p[0] == x && p[1] == z;
        }

        /** What stands on this column: 0 open, 1 pillar, 2 obelisk, 3 wall, 4 a hollow obelisk's doorstep, 5 a street lamp. */
        public int occ(int x, int z) {
            if (!inside(x, z) || wall(x, z)) return 3;
            if (pillarAt(x, z)) return 1;
            Obelisk o = obeliskNear(x, z, 3);
            if (o != null) {
                if (x >= o.x0() && x < o.x0() + o.w() && z >= o.z0() && z < o.z0() + o.d()) return 2;
                int[] ds = doorstep(o);
                if (ds != null && Math.abs(x - ds[0]) <= 1 && Math.abs(z - ds[1]) <= 1) return 4;
            }
            if (postAt(x, z)) return 5;
            return 0;
        }

        /** The potholes of cell (i, j): one, often two, of every size. */
        public synchronized Pothole[] potholes(int i, int j) {
            long key = ((long) i << 32) | (j & 0xffffffffL);
            Pothole[] h = holes.get(key);
            if (h == null) {
                h = makeHoles(i, j);
                holes.put(key, h);
            }
            return h;
        }

        private Pothole[] makeHoles(int i, int j) {
            if (i < 0 || j < 0) return NO_HOLES;
            RandomSource r = RandomSource.create(cellSeed(seed, 0x407E5L, i, j));
            List<Pothole> out = new ArrayList<>();
            int n = (r.nextFloat() < 0.85f ? 1 : 0) + (r.nextFloat() < 0.3f ? 1 : 0);
            for (int k = 0; k < n; k++) {
                double rad = 1.0 + 9.0 * Math.pow(r.nextDouble(), 2.3);               // mostly small, a few huge
                int depth = (int) Math.round(Math.min(MAX_DEPTH, 1 + rad * (0.45 + r.nextDouble() * 1.3) + r.nextInt(2)));
                double steep = r.nextFloat() < 0.25f ? 5 + r.nextDouble() * 4 : 1.2 + r.nextDouble() * 2.5;
                int water = depth >= 3 && r.nextFloat() < 0.3f ? 1 + r.nextInt(Math.min(3, depth - 1)) : 0;
                double[] wob = {r.nextDouble() * 0.28, r.nextDouble() * 6.3, r.nextDouble() * 0.16, r.nextDouble() * 6.3, r.nextDouble() * 0.09, r.nextDouble() * 6.3};
                int x = i * HOLE_CELL + r.nextInt(HOLE_CELL), z = j * HOLE_CELL + r.nextInt(HOLE_CELL);
                int reach = (int) Math.ceil(rad * 1.6) + 1, core = (int) Math.min(3, Math.ceil(rad * 0.5));
                if (x - reach < WALL + 1 || z - reach < WALL + 1 || x + reach >= SIZE - WALL - 1 || z + reach >= SIZE - WALL - 1) continue;
                if (Math.hypot(x - c, z - c) < reach + 6) continue;
                boolean clear = true;
                for (int dx = -core; dx <= core && clear; dx++) for (int dz = -core; dz <= core; dz++) if (occ(x + dx, z + dz) != 0) { clear = false; break; }
                if (!clear) continue;
                // keep clear of hollow obelisks' doorways
                for (int a = -1; a <= 1 && clear; a++)
                    for (int b = -1; b <= 1; b++) {
                        int[] ds = doorstep(obelisk(Math.floorDiv(x, OB_CELL) + a, Math.floorDiv(z, OB_CELL) + b));
                        if (ds != null && Math.hypot(ds[0] - x, ds[1] - z) < reach + 2) { clear = false; break; }
                    }
                if (clear) out.add(new Pothole(x, z, rad, depth, steep, water, wob));
            }
            return out.toArray(NO_HOLES);
        }

        /** {depth dug out, water surface (blocks below the floor, or 0)} for one column. */
        public int[] dug(int x, int z) {
            if (occ(x, z) != 0) return new int[]{0, 0};
            int depth = 0, water = 0;
            int i0 = Math.floorDiv(x, HOLE_CELL), j0 = Math.floorDiv(z, HOLE_CELL);
            for (int i = i0 - 2; i <= i0 + 2; i++)
                for (int j = j0 - 2; j <= j0 + 2; j++)
                    for (Pothole h : potholes(i, j)) {
                        double dx = x - h.x(), dz = z - h.z(), dist = Math.hypot(dx, dz);
                        if (dist > h.r() * 1.6) continue;
                        double R = edge(h, Math.atan2(dz, dx));
                        if (dist >= R) continue;
                        int d = (int) Math.ceil(h.depth() * (1 - Math.pow(dist / R, h.steep())));
                        if (d <= 0) continue;
                        depth = Math.max(depth, d);
                        if (h.water() > 0) water = Math.max(water, h.depth() - h.water());
                    }
            return new int[]{depth, water};
        }

        /** Every pothole whose cell is in this square of cells (for tests and photos). */
        public List<Pothole> potholesIn(int x0, int z0, int x1, int z1) {
            List<Pothole> out = new ArrayList<>();
            for (int i = Math.floorDiv(x0, HOLE_CELL); i <= Math.floorDiv(x1, HOLE_CELL); i++)
                for (int j = Math.floorDiv(z0, HOLE_CELL); j <= Math.floorDiv(z1, HOLE_CELL); j++)
                    out.addAll(List.of(potholes(i, j)));
            return out;
        }

        public List<Obelisk> obelisksIn(int x0, int z0, int x1, int z1) {
            List<Obelisk> out = new ArrayList<>();
            for (int i = Math.floorDiv(x0, OB_CELL); i <= Math.floorDiv(x1, OB_CELL); i++)
                for (int j = Math.floorDiv(z0, OB_CELL); j <= Math.floorDiv(z1, OB_CELL); j++) {
                    Obelisk o = obelisk(i, j);
                    if (o != null) out.add(o);
                }
            return out;
        }

        public List<int[]> pillarsIn(int x0, int z0, int x1, int z1) {
            List<int[]> out = new ArrayList<>();
            for (int i = Math.floorDiv(x0, PILLAR_SPACING); i <= Math.floorDiv(x1, PILLAR_SPACING); i++)
                for (int j = Math.floorDiv(z0, PILLAR_SPACING); j <= Math.floorDiv(z1, PILLAR_SPACING); j++) {
                    int[] p = pillar(i, j);
                    if (p != null) out.add(p);
                }
            return out;
        }

        public List<int[]> postsIn(int x0, int z0, int x1, int z1) {
            List<int[]> out = new ArrayList<>();
            for (int i = Math.floorDiv(x0 - 10, POST_CELL); i <= Math.floorDiv(x1 - 10, POST_CELL); i++)
                for (int j = Math.floorDiv(z0 - 10, POST_CELL); j <= Math.floorDiv(z1 - 10, POST_CELL); j++) {
                    int[] p = post(i, j);
                    if (p != null && p[0] >= x0 && p[0] <= x1 && p[1] >= z0 && p[1] <= z1) out.add(p);
                }
            return out;
        }

        /** Fresh patching: a few rectangles per 40-block cell. */
        boolean patched(int x, int z) {
            for (int a = -1; a <= 0; a++)
                for (int b = -1; b <= 0; b++) {
                    int i = Math.floorDiv(x, 40) + a, j = Math.floorDiv(z, 40) + b;
                    Rand r = new Rand(cellSeed(seed, 0xBA7C4L, i, j));
                    int n = r.nextInt(4);
                    for (int k = 0; k < n; k++) {
                        int px = i * 40 + r.nextInt(40), pz = j * 40 + r.nextInt(40), w = 2 + r.nextInt(7), d = 2 + r.nextInt(7);
                        if (x >= px && x < px + w && z >= pz && z < pz + d) return true;
                    }
                }
            return false;
        }

        /** Faded painted lines: a dashed line through some 160-block cells, one way or the other. */
        boolean painted(int x, int z) {
            int i = Math.floorDiv(x, 160), j = Math.floorDiv(z, 160);
            Rand r = new Rand(cellSeed(seed, 0x11AE5L, i, j));
            if (r.nextFloat() > 0.55f) return false;
            boolean alongX = r.nextBoolean();
            int at = 6 + r.nextInt(148), from = r.nextInt(60), to = from + 40 + r.nextInt(100);
            int along = alongX ? x - i * 160 : z - j * 160, across = alongX ? z - j * 160 : x - i * 160;
            return across == at && along >= from && along < to && Math.floorMod(along, 6) < 4;
        }

        /** The block on top of the ground here. */
        Block surface(int x, int z, boolean rim) {
            boolean concrete = noise(seed, x, z, 34) > 0.68;
            double v = noise(seed + 1, x, z, 11), f = hash(seed + 2, x, z);
            if (concrete) {
                if (rim || f < 0.12) return BackroomsMod.POTHOLES_CONCRETE_CRACKED;
                if (noise(seed + 3, x, z, 9) > 0.72) return BackroomsMod.POTHOLES_CONCRETE_STAINED;
                return BackroomsMod.POTHOLES_CONCRETE;
            }
            if (patched(x, z)) return BackroomsMod.POTHOLES_ASPHALT_PATCHED;
            if (rim) return f < 0.55 ? BackroomsMod.POTHOLES_ASPHALT_GATOR : BackroomsMod.POTHOLES_ASPHALT_CRACKED;
            if (painted(x, z)) return BackroomsMod.POTHOLES_ASPHALT_LINE;
            if (v > 0.74) return BackroomsMod.POTHOLES_ASPHALT_GATOR;
            if (v < 0.2) return BackroomsMod.POTHOLES_ASPHALT_WORN;
            if (f < 0.14) return BackroomsMod.POTHOLES_ASPHALT_CRACKED;
            return BackroomsMod.POTHOLES_ASPHALT;
        }

        /** A hollow obelisk, built in memory (the same whichever chunk asks first). */
        public synchronized Canvas canvas(Obelisk o) {
            long key = ((long) o.x0() << 32) | (o.z0() & 0xffffffffL);
            Canvas cv = canvases.get(key);
            if (cv == null) {
                cv = new Canvas();
                buildObelisk(cv, this, o);
                canvases.put(key, cv);
            }
            return cv;
        }
    }

    private static int pickWidth(RandomSource r) {
        float t = r.nextFloat();
        return t < 0.25f ? 1 + r.nextInt(2) : t < 0.7f ? 3 + r.nextInt(2) : 5 + r.nextInt(3);
    }

    private static int pickHeight(RandomSource r, int w) {
        float t = r.nextFloat();
        int h = t < 0.35f ? 5 + r.nextInt(8) : t < 0.8f ? 13 + r.nextInt(16) : 29 + r.nextInt(18);
        return Math.min(HEADROOM - 3, Math.max(h, w + 3));
    }

    private static boolean near(int x0, int z0, int w, int d, int cx, int cz, int m) {
        return cx >= x0 - m && cx < x0 + w + m && cz >= z0 - m && cz < z0 + d + m;
    }

    /** How far out the pothole's ragged edge is, in this direction. */
    static double edge(Pothole h, double ang) {
        double[] k = h.wobble();
        return h.r() * (1 + k[0] * Math.sin(ang + k[1]) + k[2] * Math.sin(2 * ang + k[3]) + k[4] * Math.sin(5 * ang + k[5]));
    }

    // ------------------------------------------------------------------ building a chunk

    /** Never set off neighbours or fluids: each chunk is built whole, and water sits still in its holes. */
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;

    /** Builds one chunk of a Potholes (world chunk coordinates). Returns the number of lamps placed (for tests). */
    public static int buildChunk(ServerLevel level, World W, int chunkX, int chunkZ) {
        int ox = W.origin.getX(), oz = W.origin.getZ(), F = W.origin.getY();
        int lx0 = chunkX * 16 - ox, lz0 = chunkZ * 16 - oz;                       // local corner of this chunk
        if (lx0 + 16 <= 0 || lz0 + 16 <= 0 || lx0 >= SIZE || lz0 >= SIZE) return 0;
        level.getChunk(chunkX, chunkZ);
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockState gravel = BackroomsMod.POTHOLES_GRAVEL.defaultBlockState(), sub = BackroomsMod.POTHOLES_SUBBASE.defaultBlockState();
        BlockState rubble = BackroomsMod.POTHOLES_RUBBLE.defaultBlockState(), roof = BackroomsMod.POTHOLES_ROOF.defaultBlockState();
        BlockState wall = BackroomsMod.POTHOLES_PILLAR.defaultBlockState(), lamp = BackroomsMod.POTHOLES_LAMP.defaultBlockState();
        BlockState asphalt = BackroomsMod.POTHOLES_ASPHALT.defaultBlockState(), concrete = BackroomsMod.POTHOLES_CONCRETE.defaultBlockState();
        // the ground: what's dug out, with a margin so the rims can be seen across the chunk's edge
        int M = 2, N = 16 + 2 * M;
        int[][] hole = new int[N][N], wl = new int[N][N], occ = new int[N][N];
        for (int a = 0; a < N; a++)
            for (int b = 0; b < N; b++) {
                int x = lx0 + a - M, z = lz0 + b - M;
                occ[a][b] = W.occ(x, z);
                int[] dg = occ[a][b] == 0 ? W.dug(x, z) : new int[]{0, 0};
                hole[a][b] = dg[0];
                wl[a][b] = dg[1];
            }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int lamps = 0;
        for (int a = M; a < M + 16; a++)
            for (int b = M; b < M + 16; b++) {
                int x = lx0 + a - M, z = lz0 + b - M;
                if (!W.inside(x, z)) continue;
                int o = occ[a][b], h = hole[a][b], wtr = wl[a][b];
                boolean rim = false;
                if (h == 0)
                    for (int da = -2; da <= 2 && !rim; da++) for (int db = -2; db <= 2; db++) if (hole[a + da][b + db] > 0) { rim = true; break; }
                Block top = W.surface(x, z, rim);
                boolean isConcrete = top == BackroomsMod.POTHOLES_CONCRETE || top == BackroomsMod.POTHOLES_CONCRETE_CRACKED || top == BackroomsMod.POTHOLES_CONCRETE_STAINED;
                for (int dy = -UNDER; dy <= HEADROOM + 2; dy++) {
                    BlockState s;
                    if (o == 3) s = dy > HEADROOM ? roof : wall;
                    else if (dy > HEADROOM) {
                        boolean lit = dy == HEADROOM + 1 && Math.floorMod(x - 8, 16) == 0 && Math.floorMod(z - 8, 16) == 0 && o != 1;
                        s = lit ? lamp : roof;
                        if (lit) lamps++;
                    } else if (dy > 0) s = o == 1 ? wall : air;
                    else {
                        int below = -dy;                                                  // 0 is the floor block
                        if (below < h) s = wtr > 0 && below >= wtr ? water : air;          // dug out (and maybe flooded)
                        else if (h > 0 && below == h) s = rubble;                          // the bottom of a hole
                        else if (below == 0) s = top.defaultBlockState();
                        else if (isConcrete ? below <= 3 : below <= 1) s = isConcrete ? concrete : asphalt;
                        else if (below <= (isConcrete ? 5 : 4)) s = gravel;
                        else s = sub;
                    }
                    level.setBlock(p.set(ox + x, F + dy, oz + z), s, FLAGS);
                }
            }
        // a lamp on each face of each pillar, eight blocks up
        for (int[] pl : W.pillarsIn(lx0 - PILLAR_SPACING, lz0 - PILLAR_SPACING, lx0 + 16 + PILLAR_SPACING, lz0 + 16 + PILLAR_SPACING))
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int mx = d.getStepX() > 0 ? pl[0] + PILLAR - 1 : d.getStepX() < 0 ? pl[0] : pl[0] + PILLAR / 2;
                int mz = d.getStepZ() > 0 ? pl[1] + PILLAR - 1 : d.getStepZ() < 0 ? pl[1] : pl[1] + PILLAR / 2;
                if (mx >= lx0 && mx < lx0 + 16 && mz >= lz0 && mz < lz0 + 16) { level.setBlock(p.set(ox + mx, F + 8, oz + mz), lamp, FLAGS); lamps++; }
            }
        // street lamps
        BlockState post = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int[] l : W.postsIn(lx0, lz0, lx0 + 15, lz0 + 15)) {
            for (int k = 1; k <= l[2]; k++) level.setBlock(p.set(ox + l[0], F + k, oz + l[1]), post, FLAGS);
            level.setBlock(p.set(ox + l[0], F + l[2] + 1, oz + l[1]), lamp, FLAGS);
            lamps++;
        }
        // obelisks (each cell's one sits wholly in its cell, but may cross this chunk's edges)
        for (Obelisk o : W.obelisksIn(lx0 - OB_CELL, lz0 - OB_CELL, lx0 + 16, lz0 + 16)) {
            if (o.x0() - 1 >= lx0 + 16 || o.x0() + o.w() + 1 <= lx0 || o.z0() - 1 >= lz0 + 16 || o.z0() + o.d() + 1 <= lz0) continue;
            Canvas cv = W.canvas(o);
            for (var e : cv.blocks.entrySet()) {
                long k = e.getKey();
                int x = Canvas.x(k), y = Canvas.y(k), z = Canvas.z(k);
                if (x < lx0 || x >= lx0 + 16 || z < lz0 || z >= lz0 + 16) continue;
                if (y == 1 && !cv.isObelisk(o, x, z) && hole[x - lx0 + M][z - lz0 + M] > 0) continue;   // no plinth over a hole
                level.setBlock(p.set(ox + x, F + y, oz + z), e.getValue(), FLAGS);
                if (e.getValue().is(BackroomsMod.POTHOLES_LAMP)) lamps++;
            }
        }
        // now and then, a concrete stair-shaft going down: the way into The Collective
        if (Math.floorMod(net.lal.backrooms.collective.CollectiveBuilder.hash(level.getSeed(), chunkX, chunkZ, 404), SHAFT_RARITY) == 0) {
            int sx = chunkX * 16 + 8, sz = chunkZ * 16 + 8;
            BlockState shaftWall = net.lal.backrooms.collective.CollectiveBlocks.CONCRETE_BOARD.defaultBlockState();
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++)
                    for (int y = 1; y <= 4; y++) {
                        boolean shell = Math.abs(x) == 2 || Math.abs(z) == 2 || y == 4;
                        boolean doorway = z == -2 && x == 0 && y <= 2;
                        level.setBlock(new BlockPos(sx + x, F + y, sz + z), shell && !doorway ? shaftWall : Blocks.AIR.defaultBlockState(), FLAGS);
                    }
            level.setBlock(new BlockPos(sx, F + 1, sz), net.lal.backrooms.collective.CollectiveBlocks.SHAFT.defaultBlockState(), FLAGS);
            level.setBlock(new BlockPos(sx, F + 3, sz), net.lal.backrooms.collective.CollectiveBlocks.BULB.defaultBlockState(), FLAGS);
        }
        // the manhole out, by the way in
        BlockPos exit = exitOf(W.index);
        if (exit.getX() >> 4 == chunkX && exit.getZ() >> 4 == chunkZ) {
            level.setBlock(exit.below(), asphalt, FLAGS);
            level.setBlock(exit, BackroomsMod.POTHOLES_MANHOLE.defaultBlockState(), FLAGS);
        }
        return lamps;
    }

    // ------------------------------------------------------------------ obelisks, in memory

    /** Blocks keyed by local position, with the strange rooms recorded too. */
    public static final class Canvas {
        public final Map<Long, BlockState> blocks = new HashMap<>();
        /** {centre x, floor dy (first air), centre z, kind, ceiling dy} for each storey. */
        public final List<int[]> rooms = new ArrayList<>();

        static long key(int x, int y, int z) {
            return ((long) (x & 0x3FFFFF) << 42) | ((long) (z & 0x3FFFFF) << 20) | (y & 0xFFFFF);
        }

        static int x(long k) {
            return (int) (k >>> 42);
        }

        static int z(long k) {
            return (int) ((k >>> 20) & 0x3FFFFF);
        }

        static int y(long k) {
            int y = (int) (k & 0xFFFFF);
            return y >= 0x80000 ? y - 0x100000 : y;
        }

        void set(int x, int y, int z, BlockState s) {
            blocks.put(key(x, y, z), s);
        }

        BlockState get(int x, int y, int z) {
            return blocks.getOrDefault(key(x, y, z), y > 0 ? Blocks.AIR.defaultBlockState() : BackroomsMod.POTHOLES_ASPHALT.defaultBlockState());
        }

        boolean isObelisk(Obelisk o, int x, int z) {
            return x >= o.x0() && x < o.x0() + o.w() && z >= o.z0() && z < o.z0() + o.d();
        }
    }

    /** An obelisk: a plinth, a shaft, a pointed cap; hollow ones get a doorway, storeys, ladders, lamps and strange rooms. */
    static void buildObelisk(Canvas cv, World W, Obelisk o) {
        RandomSource r = RandomSource.create(cellSeed(W.seed, 0x1A51DEL, o.x0(), o.z0()));
        BlockState stone = BackroomsMod.POTHOLES_OBELISK.defaultBlockState(), inner = BackroomsMod.POTHOLES_OBELISK_INNER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState(), lamp = BackroomsMod.POTHOLES_LAMP.defaultBlockState();
        int cap = Math.max(1, (Math.min(o.w(), o.d()) + 1) / 2), shaft = Math.max(1, o.h() - cap);
        for (int x = o.x0(); x < o.x0() + o.w(); x++)
            for (int z = o.z0(); z < o.z0() + o.d(); z++)
                for (int dy = -4; dy <= 0; dy++) cv.set(x, dy, z, stone);
        if (Math.min(o.w(), o.d()) >= 3)
            for (int x = o.x0() - 1; x <= o.x0() + o.w(); x++)
                for (int z = o.z0() - 1; z <= o.z0() + o.d(); z++) cv.set(x, 1, z, stone);
        for (int k = 1; k <= o.h(); k++) {
            int in = k <= shaft ? 0 : k - shaft;                                      // the cap narrows a block a layer
            if (in * 2 >= Math.min(o.w(), o.d())) in = (Math.min(o.w(), o.d()) - 1) / 2;
            for (int x = o.x0() + in; x < o.x0() + o.w() - in; x++)
                for (int z = o.z0() + in; z < o.z0() + o.d() - in; z++) cv.set(x, k, z, stone);
        }
        if (!o.interior()) return;

        // hollow: one block of stone round it, masonry inside, a storey every six blocks
        int top = shaft - 1;
        int x0 = o.x0() + 1, z0 = o.z0() + 1, x1 = o.x0() + o.w() - 2, z1 = o.z0() + o.d() - 2;
        for (int k = 1; k < top; k++)
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    boolean liner = x == x0 || x == x1 || z == z0 || z == z1;
                    cv.set(x, k, z, liner ? inner : air);
                }
        int ix0 = x0 + 1, iz0 = z0 + 1, ix1 = x1 - 1, iz1 = z1 - 1;
        Direction ladderWall = o.door().getOpposite();
        int lx = ladderWall.getAxis() == Direction.Axis.X ? (ladderWall == Direction.EAST ? ix1 : ix0) : ix0;
        int lz = ladderWall.getAxis() == Direction.Axis.Z ? (ladderWall == Direction.SOUTH ? iz1 : iz0) : iz0;
        int lastFloor = 0;
        for (int k = 6; k + 4 < top; k += 6) {                                        // floors, with the ladder's hole
            lastFloor = k;
            for (int x = ix0; x <= ix1; x++)
                for (int z = iz0; z <= iz1; z++)
                    if (!(x == lx && z == lz)) cv.set(x, k, z, inner);
            cv.set((ix0 + ix1) / 2, k, (iz0 + iz1) / 2, lamp);
        }
        cv.set((ix0 + ix1) / 2, top, (iz0 + iz1) / 2, lamp);
        BlockState ladder = BackroomsMod.POTHOLES_LADDER.defaultBlockState().setValue(LadderBlock.FACING, ladderWall.getOpposite());
        for (int k = 1; k <= lastFloor + 1; k++) cv.set(lx, k, lz, ladder);
        // the doorway, two wide and three high, through the liner, the stone and the plinth
        int mx = o.x0() + o.w() / 2, mz = o.z0() + o.d() / 2;
        Direction side = o.door().getClockWise();
        boolean pos = o.door().getStepX() + o.door().getStepZ() > 0;
        for (int t = 0; t <= 2; t++) {
            int wx = mx, wz = mz;
            if (o.door().getAxis() == Direction.Axis.X) wx = pos ? o.x0() + o.w() - 2 + t : o.x0() + 1 - t;
            else wz = pos ? o.z0() + o.d() - 2 + t : o.z0() + 1 - t;
            for (int q = 0; q <= 1; q++)
                for (int k = 1; k <= 3; k++) cv.set(wx + side.getStepX() * q, k, wz + side.getStepZ() * q, air);
        }
        // a supply box at the bottom, in the far corner along the ladder's wall
        int bx = ladderWall.getAxis() == Direction.Axis.X ? lx : ix1, bz = ladderWall.getAxis() == Direction.Axis.X ? iz1 : lz;
        cv.set(bx, 1, bz, BackroomsMod.SUPPLY_BOX.defaultBlockState().setValue(SupplyBoxBlock.FACING, o.door()));

        // and in every storey, something strange: the top is always a shrine with a reliquary
        Room room = new Room(cv, ix0, iz0, ix1, iz1, lx, lz, o.door(), r);
        room.keep(bx, bz);
        for (int q = 0; q <= 1; q++) {
            int fx = mx + side.getStepX() * q, fz = mz + side.getStepZ() * q;
            if (o.door().getAxis() == Direction.Axis.X) fx = pos ? ix1 : ix0; else fz = pos ? iz1 : iz0;
            room.keep(fx, fz);
            room.keep(fx - o.door().getStepX(), fz - o.door().getStepZ());
        }
        List<int[]> storeys = new ArrayList<>();
        int b = 1;
        for (int k = 6; k <= lastFloor; k += 6) { storeys.add(new int[]{b, k}); b = k + 1; }
        storeys.add(new int[]{b, top});
        for (int si = 0; si < storeys.size(); si++) {
            int[] st = storeys.get(si);
            int kind = si == storeys.size() - 1 ? ROOM_SHRINE : si == 0 ? (storeys.size() <= 2 && r.nextFloat() < CLASSIFIED_ENTRY ? ROOM_CLASSIFIED : ROOM_ENTRY)
                    : new int[]{ROOM_GLYPHS, ROOM_INVERTED, ROOM_SHRINE, ROOM_EMBERS, ROOM_CLASSIFIED}[r.nextInt(5)];
            room.build(kind, st[0], st[1], si == 0);
            cv.rooms.add(new int[]{(ix0 + ix1) / 2, st[0], (iz0 + iz1) / 2, kind, st[1]});
        }
    }

    public static final int ROOM_ENTRY = 0, ROOM_SHRINE = 1, ROOM_GLYPHS = 2, ROOM_INVERTED = 3, ROOM_EMBERS = 4, ROOM_CLASSIFIED = 5;
    public static final String[] ROOM_NAMES = {"entry", "shrine", "glyphs", "inverted", "embers", "classified"};
    /** How often a short hollow obelisk's ground floor is the classified facility instead (taller ones can have it on any middle storey). */
    public static float CLASSIFIED_ENTRY = 0.3f;

    /**
     * The strange rooms inside a hollow obelisk, storey by storey.
     * <ul>
     * <li><b>entry</b>: the ground floor: a supply box, and a few glyphs high on the walls;</li>
     * <li><b>shrine</b>: a pedestal in the middle with a reliquary on it, a ring of glyphs, embers in the corners up by the ceiling;</li>
     * <li><b>glyphs</b>: every wall covered in glowing glyphs, floor to ceiling;</li>
     * <li><b>inverted</b>: the road is on the ceiling: asphalt and a painted line overhead, a street lamp hanging upside down
     * from it, and the floor is the Potholes' roof concrete;</li>
     * <li><b>embers</b>: sodium embers hanging in the air, unsupported, all through the room.</li>
     * </ul>
     */
    private static final class Room {
        final Canvas cv;
        final int ix0, iz0, ix1, iz1, lx, lz;
        final Direction door;
        final RandomSource r;
        final java.util.Set<Long> kept = new java.util.HashSet<>();

        Room(Canvas cv, int ix0, int iz0, int ix1, int iz1, int lx, int lz, Direction door, RandomSource r) {
            this.cv = cv; this.ix0 = ix0; this.iz0 = iz0; this.ix1 = ix1; this.iz1 = iz1; this.lx = lx; this.lz = lz;
            this.door = door; this.r = r;
            keep(lx, lz);
        }

        void keep(int x, int z) {
            kept.add(((long) x << 32) | (z & 0xffffffffL));
        }

        boolean free(int x, int z) {
            return !kept.contains(((long) x << 32) | (z & 0xffffffffL));
        }

        void glyphs(int y0, int y1, float chance, boolean ground) {
            for (int x = ix0; x <= ix1; x++)
                for (int z = iz0; z <= iz1; z++) {
                    if (x == lx && z == lz) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int wx = x - d.getStepX(), wz = z - d.getStepZ();
                        if (wx >= ix0 && wx <= ix1 && wz >= iz0 && wz <= iz1) continue;
                        for (int y = y0; y <= y1; y++) {
                            if (r.nextFloat() >= chance || !cv.get(x, y, z).isAir()) continue;
                            if (ground && y <= 3 && !free(x, z)) continue;
                            cv.set(x, y, z, BackroomsMod.OBELISK_GLYPH.defaultBlockState().setValue(GlyphBlock.FACING, d)
                                    .setValue(GlyphBlock.GLYPH, r.nextInt(GlyphBlock.KINDS)));
                        }
                        break;
                    }
                }
        }

        void build(int kind, int b, int c, boolean ground) {
            int cx = (ix0 + ix1) / 2, cz = (iz0 + iz1) / 2;
            BlockState ember = BackroomsMod.OBELISK_EMBER.defaultBlockState();
            switch (kind) {
                case ROOM_ENTRY -> glyphs(b + 3, c - 1, 0.35f, true);
                case ROOM_SHRINE -> {
                    cv.set(cx, b, cz, BackroomsMod.POTHOLES_OBELISK.defaultBlockState());
                    cv.set(cx, b + 1, cz, BackroomsMod.OBELISK_RELIQUARY.defaultBlockState().setValue(ReliquaryBlock.FACING, door));
                    glyphs(b + 1, b + 2, 0.5f, false);
                    for (int[] k : new int[][]{{ix0, iz0}, {ix0, iz1}, {ix1, iz0}, {ix1, iz1}})
                        if (free(k[0], k[1]) && cv.get(k[0], c - 1, k[1]).isAir()) cv.set(k[0], c - 1, k[1], ember);
                }
                case ROOM_GLYPHS -> {
                    glyphs(b, c - 1, 0.6f, false);
                    if (r.nextFloat() < 0.3f) cv.set(cx, b, cz, BackroomsMod.OBELISK_RELIQUARY.defaultBlockState().setValue(ReliquaryBlock.FACING, door));
                }
                case ROOM_INVERTED -> {
                    for (int x = ix0; x <= ix1; x++)
                        for (int z = iz0; z <= iz1; z++) {
                            if (x == lx && z == lz) continue;
                            if (!cv.get(x, c, z).is(BackroomsMod.POTHOLES_LAMP))
                                cv.set(x, c, z, (door.getAxis() == Direction.Axis.X ? z == cz : x == cx)
                                        ? BackroomsMod.POTHOLES_ASPHALT_LINE.defaultBlockState() : BackroomsMod.POTHOLES_ASPHALT_CRACKED.defaultBlockState());
                            BlockState below = cv.get(x, b - 1, z);
                            if (!below.is(BackroomsMod.POTHOLES_LAMP) && !below.is(BackroomsMod.POTHOLES_LADDER))
                                cv.set(x, b - 1, z, BackroomsMod.POTHOLES_ROOF.defaultBlockState());
                        }
                    int hx = cx + 1 <= ix1 && free(cx + 1, cz + 1) ? cx + 1 : cx - 1, hz = cz + 1 <= iz1 ? cz + 1 : cz - 1;
                    cv.set(hx, c - 1, hz, BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                    cv.set(hx, c - 2, hz, BackroomsMod.POTHOLES_LAMP.defaultBlockState());
                    glyphs(b, b + 1, 0.2f, false);
                }
                case ROOM_EMBERS -> {
                    int n = 4 + r.nextInt(5);
                    for (int t = 0; t < 40 && n > 0; t++) {
                        int x = ix0 + r.nextInt(ix1 - ix0 + 1), z = iz0 + r.nextInt(iz1 - iz0 + 1), y = b + 1 + r.nextInt(Math.max(1, c - b - 2));
                        if (!free(x, z) || !cv.get(x, y, z).isAir()) continue;
                        cv.set(x, y, z, ember);
                        n--;
                    }
                    glyphs(b, c - 1, 0.15f, false);
                }
                case ROOM_CLASSIFIED -> classified(b, c);
                default -> { }
            }
        }

        /**
         * The classified facility (the Reality Displacement Device's last research): containment units with Reality Fragments,
         * lab benches with the advanced papers, a terminal still logged in and a research computer, all along the walls.
         */
        void classified(int b, int c) {
            java.util.List<int[]> wall = new java.util.ArrayList<>();
            for (int x = ix0; x <= ix1; x++)
                for (int z = iz0; z <= iz1; z++) {
                    if (!free(x, z) || !cv.get(x, b, z).isAir() || !cv.get(x, b + 1, z).isAir()) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int wx = x - d.getStepX(), wz = z - d.getStepZ();
                        if (wx >= ix0 && wx <= ix1 && wz >= iz0 && wz <= iz1) continue;
                        wall.add(new int[]{x, z, d.get2DDataValue()});
                        break;
                    }
                }
            java.util.Collections.shuffle(wall, new java.util.Random(r.nextLong()));
            net.minecraft.world.level.block.state.BlockState[] kit = {
                    net.lal.backrooms.rdd.RddResearch.CONTAINMENT.defaultBlockState(), net.lal.backrooms.rdd.RddResearch.CONTAINMENT.defaultBlockState(),
                    net.lal.backrooms.rdd.RddResearch.CONTAINMENT.defaultBlockState(), net.lal.backrooms.rdd.RddResearch.CONTAINMENT.defaultBlockState(),
                    net.lal.backrooms.rdd.RddResearch.LAB_BENCH.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Bench.TIER, 3),
                    net.lal.backrooms.rdd.RddResearch.LAB_BENCH.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Bench.TIER, 3),
                    net.lal.backrooms.rdd.RddResearch.TERMINAL.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Terminal.DOC, 9 + r.nextInt(3)),
                    net.lal.backrooms.rdd.RddResearch.RESEARCH_COMPUTER.defaultBlockState()};
            for (int i = 0; i < kit.length && i < wall.size(); i++) {
                int[] w = wall.get(i);
                Direction facing = Direction.from2DDataValue(w[2]);
                cv.set(w[0], b, w[1], kit[i].setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing));
            }
            glyphs(c - 1, c - 1, 0.1f, false);
        }
    }
}
