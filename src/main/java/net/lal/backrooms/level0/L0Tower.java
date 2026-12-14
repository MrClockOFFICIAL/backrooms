package net.lal.backrooms.level0;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsGenerator;

/**
 * What one Level 0 section is like top to bottom, decided once (from the world's seed and the section's place)
 * so every floor agrees: its tall spaces (atriums with balconies round them, and open halls and shafts you can
 * fall down, two to six floors high) and its stairwells (from each floor to the one above). Also the doorways
 * between sections, which both neighbours work out the same way.
 */
public final class L0Tower {
    public static final int SIZE = BackroomsGenerator.SIZE;

    /** A space through several floors: its footprint, its bottom floor and how many floors high, and whether it has balconies (else it's a sheer drop). */
    public record Tall(int x0, int z0, int x1, int z1, int floor, int floors, boolean balconies, int ring) {
        public boolean covers(int k) {
            return k >= floor && k < floor + floors;
        }

        public boolean contains(int x, int z) {
            return x >= x0 && x <= x1 && z >= z0 && z <= z1;
        }

        /** The open middle (on floors above the bottom one). */
        public boolean voidAt(int x, int z, int k) {
            if (!covers(k) || k == floor) return false;
            int r = balconies ? ring : 0;
            return x > x0 + r && x < x1 - r && z > z0 + r && z < z1 - r;
        }
    }

    /** A stairwell from floor {@code floor} to the one above: the foot of its run, and which way it climbs (0 east, 1 south, 2 west, 3 north). */
    public record Stair(int floor, int x, int z, int dir) {
        /** Local (along, across) to section (x, z). */
        public int[] at(int along, int across) {
            return switch (dir) {
                case 0 -> new int[]{x + along, z + across};
                case 1 -> new int[]{x - across, z + along};
                case 2 -> new int[]{x - along, z - across};
                default -> new int[]{x + across, z - along};
            };
        }

        /** Its whole footprint with the walls round it: along -2..12, across -2..4. */
        public int[] box() {
            int[] a = at(-2, -2), b = at(12, 4);
            return new int[]{Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
        }
    }

    public final List<Tall> talls = new ArrayList<>();
    public final List<Stair> stairs = new ArrayList<>();
    final long seed;
    final int tx, tz;

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static long hash(long seed, long a, long b, long c) {
        return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L)));
    }

    private static final java.util.Map<String, L0Tower> CACHE = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<String, L0Tower> e) {
            return size() > 64;
        }
    });

    public static L0Tower cached(long seed, int tx, int tz) {
        return CACHE.computeIfAbsent(seed + ":" + tx + ":" + tz, k -> new L0Tower(seed, tx, tz));
    }

    /** V3 sections (the Level 0 update) have no tower: no tall spaces and no stacked stairwells. */
    public static L0Tower none(long seed, int tx, int tz) {
        return new L0Tower(seed, tx, tz, true);
    }

    public L0Tower(long seed, int tx, int tz) {
        this(seed, tx, tz, false);
    }

    private L0Tower(long seed, int tx, int tz, boolean empty) {
        this.seed = seed;
        this.tx = tx;
        this.tz = tz;
        if (empty) return;
        Random r = new Random(hash(seed, tx, tz, 77));
        L0Config cfg = L0Config.get();
        double total = cfg.office + cfg.open + cfg.corridors + cfg.atriums + cfg.unusual;
        double target = total <= 0 ? 0 : cfg.atriums / total;                   // the share of every floor that's in a tall space
        double covered = 0;
        for (int t = 0; t < 60 && covered < target; t++) {
            int w = 26 + r.nextInt(40), d = 26 + r.nextInt(40);
            int x0 = 8 + r.nextInt(SIZE - 16 - w), z0 = 8 + r.nextInt(SIZE - 16 - d);
            int floors = 2 + r.nextInt(5), floor = r.nextInt(L0Config.FLOORS - floors + 1);
            Tall n = new Tall(x0, z0, x0 + w, z0 + d, floor, floors, r.nextInt(10) < 7, 3 + r.nextInt(3));
            boolean clash = false;
            for (Tall o : talls)
                if (n.x0 <= o.x1 + 6 && n.x1 >= o.x0 - 6 && n.z0 <= o.z1 + 6 && n.z1 >= o.z0 - 6
                        && n.floor < o.floor + o.floors && o.floor < n.floor + n.floors) clash = true;
            if (clash) continue;
            talls.add(n);
            covered += (double) w * d * floors / ((double) SIZE * SIZE * L0Config.FLOORS);
        }
        // one or two stairwells up from each floor, out of the way of the tall spaces and of the stairs on the floors either side
        for (int k = 0; k + 1 < L0Config.FLOORS; k++) {
            int want = 1 + r.nextInt(2), got = 0;
            for (int t = 0; t < 80 && got < want; t++) {
                Stair s = new Stair(k, 16 + r.nextInt(SIZE - 32), 16 + r.nextInt(SIZE - 32), r.nextInt(4));
                int[] b = s.box();
                if (b[0] < 3 || b[1] < 3 || b[2] > SIZE - 4 || b[3] > SIZE - 4) continue;
                boolean ok = true;
                for (Tall o : talls)
                    if ((o.covers(k) || o.covers(k + 1)) && b[0] <= o.x1 + 3 && b[2] >= o.x0 - 3 && b[1] <= o.z1 + 3 && b[3] >= o.z0 - 3) ok = false;
                for (Stair o : stairs) {
                    if (Math.abs(o.floor - k) > 1) continue;
                    int[] c = o.box();
                    if (b[0] <= c[2] + 4 && b[2] >= c[0] - 4 && b[1] <= c[3] + 4 && b[3] >= c[1] - 4) ok = false;
                }
                if (!ok) continue;
                stairs.add(s);
                got++;
            }
        }
    }

    /** The doorways on one edge of a section, on one floor: their positions along the edge (centres). Both sections sharing the edge get the same. */
    public static int[] ports(long seed, long edgeA, long edgeB, int k) {
        Random r = new Random(hash(seed, edgeA, edgeB, 1000 + k));
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            int p;
            int tries = 0;
            do {
                p = 14 + r.nextInt(SIZE - 28);
                boolean near = false;
                for (int j = 0; j < i; j++) near |= Math.abs(out[j] - p) < 28;
                if (!near) break;
            } while (++tries < 30);
            out[i] = p;
        }
        return out;
    }

    /** Ports along one side of section (tx, tz): side 0 west (x = 0), 1 east (x = SIZE-1), 2 north (z = 0), 3 south (z = SIZE-1). */
    public static int[] ports(long seed, int tx, int tz, int side, int k) {
        return switch (side) {
            case 0 -> ports(seed, 2L * tx - 1, 2L * tz, k);
            case 1 -> ports(seed, 2L * tx + 1, 2L * tz, k);
            case 2 -> ports(seed, 2L * tx, 2L * tz - 1, k);
            default -> ports(seed, 2L * tx, 2L * tz + 1, k);
        };
    }
}
