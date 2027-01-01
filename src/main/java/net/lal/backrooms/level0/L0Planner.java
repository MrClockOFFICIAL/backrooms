package net.lal.backrooms.level0;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.ArchBlock;
import net.lal.backrooms.BackroomsGenerator;
import net.minecraft.core.Direction;
import net.lal.backrooms.BackroomsGenerator.Layout;

/**
 * Plans one floor of one Level 0 section (the new generator, from Beta 1.0). The steps:
 * <ol>
 * <li>split the floor into zones of different sizes (a rough binary partition, so big blocks sit next to small);</li>
 * <li>give each zone a kind of space by the configured weights ({@link L0Config}), holding back a kind next to
 * the same kind, and pick its wallpaper and ceiling height;</li>
 * <li>let each zone's module ({@link L0Modules}) lay out its rooms, halls, corridors or oddity;</li>
 * <li>stamp the section's tall spaces and stairwells ({@link L0Tower}) through it;</li>
 * <li>open doorways between neighbouring zones, and stubs toward the section's edge doorways;</li>
 * <li>and finally make sure everything you can stand in is reachable: any pocket that isn't gets a passage
 * knocked through to the rest.</li>
 * </ol>
 * Everything comes from the world's seed and the section's place and floor, so the same world builds the same.
 */
public final class L0Planner {
    private L0Planner() {}

    public static final int SIZE = BackroomsGenerator.SIZE;

    public enum Kind { OFFICE, OPEN, CORRIDORS, ATRIUM, UNUSUAL, FURNISHED }

    /** A zone: the lines it's bounded by (shared with its neighbours), its kind, wallpaper and ceiling height. */
    public static final class Zone {
        public final int id, x0, z0, x1, z1;
        public Kind kind;
        public int paper, height, fin;
        public String variant = "";
        /** This one is {@link ThePhoto}. */
        public boolean photo;
        /** This one is {@link net.lal.backrooms.shop.EndShop The End Is Near}: solid here, built by its own class afterwards. */
        public boolean shop;
        /** Solid (as {@link #shop} is), with a {@link net.lal.backrooms.fisher_mill.TornWay torn wall}'s passage in it. */
        public boolean torn;
        /** The ceiling height this zone was dealt (V3 only; 0 = the module's own choice). */
        public int want;
        /** V3: how many blocks higher (+) or lower (-) than the main floor this zone's floor is (0 = the main floor). */
        public int rise;
        /** Close to the open space (Hybrid): plain yellow, mostly, and less in it. */
        public boolean near;
        /** One of {@link L0Scale}'s, or 0. */
        public int scale;
        /** The new planner's: the floor in front of the doorways in the section's edge that open into this one, {x0, z0, x1, z1, side}. */
        public final List<int[]> gates = new ArrayList<>();

        Zone(int id, int x0, int z0, int x1, int z1) {
            this.id = id;
            this.x0 = x0;
            this.z0 = z0;
            this.x1 = x1;
            this.z1 = z1;
        }

        public int w() {
            return x1 - x0;
        }

        public int d() {
            return z1 - z0;
        }
    }

    /** Everything the modules work with. */
    public static final class Ctx {
        public final Layout L;
        public final int k;
        /** This floor's own number, for dice that mustn't disturb {@link #r}. */
        public long salt;
        /** This floor's own finish weights (upper floors), worked out the first time a zone asks. */
        public double[] floorMood;
        public final Random r;
        /** Whether this section is one of the rare ones with split levels (about 1 in 50) [ANSWER 19 Dec]. */
        public boolean splitSection;
        public final L0Tower tower;
        /** Which zone owns a column (-1 nobody: a stair or a tall space). */
        public final int[][] owner = new int[SIZE][SIZE];
        /** Columns the passage-knocking mustn't touch (voids, stairs). */
        public final boolean[][] fixed = new boolean[SIZE][SIZE];
        /** Columns with something in the way at walking height (shelving, a sill, furniture): worked out just before the reachability pass. */
        public final boolean[][] blocked = new boolean[SIZE][SIZE];
        public final List<int[]> seeds = new ArrayList<>();
        public final List<Zone> zones = new ArrayList<>();
        /** The new planner's: rectangles that stay bare floor, and the doorways the zone being filled wants. */
        public final List<int[]> claims = new ArrayList<>();
        final List<L0Rooms.Door> doors = new ArrayList<>();

        Ctx(Layout L, int k, Random r, L0Tower tower) {
            this.L = L;
            this.k = k;
            this.r = r;
            this.tower = tower;
        }

        /** A module's ceiling height: the zone's dealt one in a V3 section, else the module's own. */
        public int h(Zone z, int own) {
            return L.v3 && z.want > 0 ? z.want : own;
        }

        public boolean in(int x, int z) {
            return x >= 1 && z >= 1 && x < SIZE - 1 && z < SIZE - 1;
        }

        /** Open from the floor to a ceiling this high. */
        public void open(int x, int z, int h) {
            if (!in(x, z)) return;
            L.ceil[x][z] = h;
            L.airTop[x][z] = h;
        }

        /** A wall this high (solid to the ceiling). */
        public void wall(int x, int z, int h) {
            if (x < 0 || z < 0 || x >= SIZE || z >= SIZE) return;
            L.ceil[x][z] = Math.max(L.ceil[x][z], h);
            L.airTop[x][z] = 0;
        }

        /** A doorway through a wall: open this high, wall above. */
        public void door(int x, int z, int h) {
            if (!in(x, z)) return;
            L.airTop[x][z] = Math.min(h, L.ceil[x][z]);
        }

        public void light(int x, int z, int kind) {
            if (in(x, z)) L.light[x][z] = kind;
        }

        public void extra(int x, int dy, int z, int kind, int face) {
            if (in(x, z)) L.extras.add(new int[]{x, dy, z, kind, face});
        }

        public boolean mine(Zone zn, int x, int z) {
            return in(x, z) && owner[x][z] == zn.id;
        }

        /** Whether a column is this zone's, the section's outermost included. */
        public boolean edge(Zone zn, int x, int z) {
            return owner[x][z] == zn.id;
        }

        public boolean open(int x, int z) {
            return in(x, z) && L.airTop[x][z] >= 2 && !L.noFloor[x][z] && !L.pit[x][z] && !blocked[x][z];
        }
    }

    /** Test hooks: what the last plans were made of. */
    public static final int[] KIND_COUNT = new int[Kind.values().length];
    public static int passagesKnocked;

    public static void plan(Layout L, long seed, int tx, int tz, int k, int spawnX, int spawnZ) {
        L0Config cfg = L0Config.get();
        L0Tower tower = L.v3 ? L0Tower.none(seed, tx, tz) : L0Tower.cached(seed, tx, tz);
        Random r = new Random(L0Tower.hash(seed, tx, tz, 500 + k));
        Ctx c = new Ctx(L, k, r, tower);
        c.salt = L0Tower.hash(seed, tx, tz, 900 + k);
        L.floorIndex = k;
        // 0. solid to start with
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                L.ceil[x][z] = 4;
                L.airTop[x][z] = 0;
                L.paper[x][z] = 0;
                c.owner[x][z] = -1;
            }
        // 1. zones
        var shop = L.v3 && k == 0 && (spawnX <= 0 || net.lal.backrooms.shop.EndShop.force) ? net.lal.backrooms.shop.EndShop.of(seed, tx, tz) : null;
        if (shop == null) split(c, 0, 0, SIZE - 1, SIZE - 1, cfg, 0);
        else {                                                                      // The End Is Near: its ground is kept free, and Level 0 goes on all round it
            L.shop = shop;
            L.noPits = L.noCrawl = true;
            int a = shop.x0(), b = shop.z0(), x1 = a + shop.w() - 1, z1 = b + shop.d() - 1;
            split(c, 0, 0, SIZE - 1, b, cfg, 0);
            split(c, 0, z1, SIZE - 1, SIZE - 1, cfg, 0);
            split(c, 0, b, a, z1, cfg, 0);
            split(c, x1, b, SIZE - 1, z1, cfg, 0);
            Zone z = new Zone(c.zones.size(), a, b, x1, z1);
            z.shop = true;
            c.zones.add(z);
        }
        // 2. their kinds: weighted, held back next to the same kind
        double[] target = {cfg.office, cfg.open, cfg.corridors, 0, cfg.unusual, cfg.furnished}, done = new double[6];
        if (k > 0) { target[4] *= 0.5; target[5] *= 0.5; }                           // [ANSWER 19 Dec] the upper floors are emptier: fewer oddities and furnished rooms
        double tsum = cfg.office + cfg.open + cfg.corridors + cfg.unusual + cfg.furnished, dsum = 0;
        for (Zone z : c.zones) {
            double[] w = target.clone();
            for (Zone o : c.zones)
                if (o != z && o.kind != null && touches(z, o)) w[o.kind.ordinal()] *= cfg.repeatDamping;
            // and steered toward the weights over the floor as a whole (the damping on its own favours the rarer kinds)
            if (dsum > 0 && tsum > 0)
                for (int i = 0; i < 6; i++)
                    if (target[i] > 0) w[i] *= Math.max(0.25, Math.min(4, (target[i] / tsum) / (done[i] / dsum + 0.02)));
            z.kind = z.shop ? Kind.UNUSUAL : Kind.values()[pick(r, w)];
            KIND_COUNT[z.kind.ordinal()]++;
            done[z.kind.ordinal()] += (double) z.w() * z.d();
            dsum += (double) z.w() * z.d();
            for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.owner[x][q] = z.id;
        }
        if (L.v3 && k == 0 && (spawnX <= 0 || ThePhoto.force) && ThePhoto.here(seed, tx, tz)) {               // The Photo: in the section's largest zone
            Zone big = null;
            for (Zone z : c.zones) if (ThePhoto.fits(z) && (big == null || (long) z.w() * z.d() > (long) big.w() * big.d())) big = z;
            if (big != null) { big.kind = Kind.UNUSUAL; big.photo = true; }
        }
        c.splitSection = c.r.nextDouble() < cfg.splitSections && shop == null;
        if (L.v3) for (Zone z : c.zones) {
            z.want = dealCeiling(c, z, cfg);
            z.rise = dealRise(c, z, cfg);
            if (z.want > 0 && z.rise < 0) z.want -= z.rise;                    // a sunken room keeps the ceiling it would have had: it feels taller
        }
        for (Zone z : c.zones) if (!z.shop) L0Modules.fill(c, z);
        if (shop != null) keep(c, shop);
        // 3. the tall spaces and stairwells through this floor
        for (L0Tower.Tall t : tower.talls) if (t.covers(k)) {
            KIND_COUNT[Kind.ATRIUM.ordinal()]++;
            L0Modules.tall(c, t);
        }
        for (L0Tower.Stair s : tower.stairs) {
            if (s.floor() == k) L0Modules.stairUp(c, s);
            if (s.floor() + 1 == k) L0Modules.stairArrival(c, s);
        }
        // 4. doorways between zones, and toward the edge doorways
        for (int i = 0; i < c.zones.size(); i++)
            for (int j = i + 1; j < c.zones.size(); j++) connect(c, c.zones.get(i), c.zones.get(j));
        for (int side = 0; side < 4; side++)
            for (int p : L0Tower.ports(seed, tx, tz, side, k)) port(c, side, p);
        if (spawnX > 0 && spawnZ > 0)
            for (int x = spawnX - 1; x <= spawnX + 1; x++) for (int z = spawnZ - 1; z <= spawnZ + 1; z++) if (!c.fixed[x][z]) c.open(x, z, Math.max(3, L.ceil[x][z]));
        if (spawnX > 0) c.seeds.add(new int[]{spawnX, spawnZ});
        // 5. nobody shut in
        connectAll(c);
        plugPockets(c);
        // the edges stay walls (the neighbours open them when they're built)
        for (int i = 0; i < SIZE; i++) {
            c.wall(0, i, L.ceil[1][i]);
            c.wall(SIZE - 1, i, L.ceil[SIZE - 2][i]);
            c.wall(i, 0, L.ceil[i][1]);
            c.wall(i, SIZE - 1, L.ceil[i][SIZE - 2]);
        }
        if (L.photo != null) ThePhoto.thin(c);
        L.extras.removeIf(e -> e[1] >= 1 && e[3] == BackroomsGenerator.K_WALL && L.noFloor[e[0]][e[2]]);
        if (L.v3) heights(c, spawnX, spawnZ);
        if (k > 0) {                                                               // [ANSWER 19 Dec] darker going up: every floor loses more of its lights
            double gone = Math.min(0.7, 0.18 * k + 0.1 * c.r.nextDouble());
            for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) if (L.light[x][z] != 0 && c.r.nextDouble() < gone) L.light[x][z] = 0;
        }
        for (Zone z : c.zones) {
            L.zones.add(new int[]{z.x0, z.z0, z.x1, z.z1, z.kind.ordinal()});
            L.zoneVariants.add(z.variant);
        }
    }

    /** The shop's ground: solid, nothing knocked through it, with its ways in through the wall round it and a clear bit of floor outside each. */
    private static void keep(Ctx c, net.lal.backrooms.shop.EndShop.Shop s) {
        Zone z = c.zones.get(c.zones.size() - 1);
        z.variant = net.lal.backrooms.shop.EndShop.NAME;
        c.L.extras.removeIf(e -> e[0] >= z.x0 && e[0] <= z.x1 && e[2] >= z.z0 && e[2] <= z.z1);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            c.L.ceil[x][q] = net.lal.backrooms.shop.EndShop.H;
            c.L.airTop[x][q] = 0;
            c.L.light[x][q] = 0;
            c.fixed[x][q] = true;
        }
        for (int[] w : s.ways()) {
            int wide = w[3], from = wide == 2 ? 0 : -1;
            for (int k = -2; k < wide + 2; k++) for (int out = 0; out <= 4; out++) {
                int along = from + k, u = w[2] == 0 ? w[0] + along : w[2] == 1 ? w[0] + out : -out, v = w[2] == 0 ? -out : w[1] + along;
                int x = s.x(u, v), q = s.z(u, v);
                if (out == 0) {
                    if (k < 0 || k >= wide) continue;
                    c.L.airTop[x][q] = wide == 2 ? 2 : 3;
                    continue;
                }
                c.open(x, q, Math.max(3, Math.min(5, c.L.ceil[x][q])));
                c.L.extras.removeIf(e -> e[0] == x && e[2] == q && e[1] >= 0);
                c.L.floorMat[x][q] = 0;
                if (out == 3 && k == 0) c.seeds.add(new int[]{x, q});
            }
        }
    }

    /** the Level 0 update: how far above or below the main floor a zone's floor sits: most zones none, some raised 1-2 or sunken 1-3. */
    static int dealRise(Ctx c, Zone z, L0Config cfg) {
        if (z.kind == Kind.UNUSUAL || z.kind == Kind.FURNISHED || z.want == 0) return 0;     // (the oddities and the furnished rooms keep the main floor for now)
        if (c.k > 0 && z.kind == Kind.OPEN && z.want - 2 >= 3 && c.r.nextInt(6) == 0) return 1 + c.r.nextInt(2);   // [ANSWER 19 Dec] a large open room upstairs: a long ramp up to a raised gallery
        if (!c.splitSection || c.r.nextDouble() >= cfg.splitShare) return 0;
        int i = pick(c.r, new double[]{cfg.raise1, cfg.raise2, cfg.sunk1, cfg.sunk2});
        int rise = new int[]{1, 2, -1, -2}[i];
        return rise > 0 && z.want - rise < 3 ? 0 : rise;       // a raised zone keeps at least 3 blocks of headroom (floor to ceiling)
    }

    /**
     * Gives every column its floor height (in half-blocks): its zone's, except that anywhere two open columns side by side would differ
     * by more than a half step, the higher one is brought down (or the lower one up, where the higher is pinned) until they don't,
     * so every change of level is a run of half-steps (slabs) you can walk up and down without jumping. The strip near the section's
     * edge, the spawn and any pitfall stay at the main floor, so neighbouring sections always meet at the same height.
     */
    static void heights(Ctx c, int spawnX, int spawnZ) {
        Layout L = c.L;
        boolean[][] pin = new boolean[SIZE][SIZE];
        int strip = 9;
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                int id = c.owner[x][z];
                L.rise[x][z] = id < 0 ? 0 : 2 * c.zones.get(id).rise;
                pin[x][z] = x < strip || z < strip || x >= SIZE - strip || z >= SIZE - strip || L.pit[x][z] || L.noFloor[x][z]
                        || (spawnX > 0 && Math.abs(x - spawnX) < 4 && Math.abs(z - spawnZ) < 4);
                if (pin[x][z]) L.rise[x][z] = 0;
            }
        if (L.v4) for (L0Rooms.Door d : L.doors)                               // a doorway is level, and so is the floor either side of it: the slope begins inside
            for (int n = -1; n <= d.deep; n++) for (int w = 0; w < d.wide; w++) {
                int x = d.alongX ? d.x + w : d.x + n, z = d.alongX ? d.z + n : d.z + w;
                if (x < 0 || z < 0 || x >= SIZE || z >= SIZE) continue;
                pin[x][z] = true;
                L.rise[x][z] = 0;
            }
        // 1. nothing near a pinned column may be lower than the slope allows: raise it to (minus its distance from the nearest pinned column)
        int[][] dist = new int[SIZE][SIZE];
        for (int[] row : dist) java.util.Arrays.fill(row, Integer.MAX_VALUE);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++)
                if (pin[x][z] && L.airTop[x][z] > 0) { dist[x][z] = 0; q.add(new int[]{x, z}); }
        while (!q.isEmpty()) {
            int[] a = q.poll();
            for (int[] d : DIRS) {
                int bx = a[0] + d[0], bz = a[1] + d[1];
                if (bx < 0 || bz < 0 || bx >= SIZE || bz >= SIZE || L.airTop[bx][bz] == 0 || dist[bx][bz] != Integer.MAX_VALUE) continue;
                dist[bx][bz] = dist[a[0]][a[1]] + 1;
                q.add(new int[]{bx, bz});
            }
        }
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++)
                if (L.airTop[x][z] > 0 && dist[x][z] != Integer.MAX_VALUE && L.rise[x][z] < -(dist[x][z] / 2)) setRise(c, x, z, -(dist[x][z] / 2));
        // 2. then the lower envelope: no column more than a quarter step per column above its neighbour, so a change of level is a long gentle
        // ramp (a half-block step every two columns) [ANSWER 19 Dec: gradual]
        int[][] F = new int[SIZE][SIZE];
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) { F[x][z] = 2 * L.rise[x][z]; if (L.airTop[x][z] > 0) q.add(new int[]{x, z}); }
        while (!q.isEmpty()) {
            int[] a = q.poll();
            int fa = F[a[0]][a[1]];
            for (int[] d : DIRS) {
                int bx = a[0] + d[0], bz = a[1] + d[1];
                if (bx < 0 || bz < 0 || bx >= SIZE || bz >= SIZE || L.airTop[bx][bz] == 0) continue;
                if (F[bx][bz] > fa + 1) {
                    F[bx][bz] = fa + 1;
                    q.add(new int[]{bx, bz});
                }
            }
        }
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++)
                if (L.airTop[x][z] > 0 && Math.floorDiv(F[x][z], 2) < L.rise[x][z]) setRise(c, x, z, Math.floorDiv(F[x][z], 2));
        // the walls: stand on the lowest floor beside them and rise to the highest ceiling beside them
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                if (L.airTop[x][z] > 0) continue;
                int lowRise = Integer.MAX_VALUE, topAbs = Integer.MIN_VALUE;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        int nx = x + dx, nz = z + dz;
                        if (nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE || L.airTop[nx][nz] == 0 || L.v4 && c.owner[nx][nz] != c.owner[x][z]) continue;
                        lowRise = Math.min(lowRise, L.rise[nx][nz]);
                        topAbs = Math.max(topAbs, floorBlock(L.rise[nx][nz]) + L.ceil[nx][nz] + 1);
                    }
                if (lowRise == Integer.MAX_VALUE) continue;
                if (L.v4) lowRise &= ~1;
                L.rise[x][z] = lowRise;
                L.ceil[x][z] = Math.max(L.ceil[x][z], topAbs - floorBlock(lowRise) - 1);
            }
    }

    private static int floorBlock(int half) {
        return Math.floorDiv(half + 1, 2);
    }

    /** Moves one open column to a new half-block height, keeping its ceiling where it was in the world and clearing what stood on it if it's now a half step. */
    private static void setRise(Ctx c, int x, int z, int h) {
        Layout L = c.L;
        int before = floorBlock(L.rise[x][z]), after = floorBlock(h);
        if (L.airTop[x][z] == L.ceil[x][z]) L.airTop[x][z] += before - after;
        L.ceil[x][z] += before - after;
        L.rise[x][z] = h;
        if ((h & 1) != 0) {
            final int fx = x, fz = z;
            L.extras.removeIf(e -> e[0] == fx && e[2] == fz && e[1] >= 1 && e[3] != BackroomsGenerator.K_WALL);
            c.blocked[x][z] = false;
        }
    }

    /** the Level 0 update: each zone is dealt a ceiling height by the configured shares, leaning by kind (offices and corridors low, open rooms high). */
    static int dealCeiling(Ctx c, Zone z, L0Config cfg) {
        if (z.kind == Kind.FURNISHED) return 0;                                // furnished rooms keep their own (5)
        double low = cfg.ceil3, norm = cfg.ceil4, mid = cfg.ceil56, big = cfg.ceil812;
        switch (z.kind) {
            case OFFICE -> { low *= 1.2; mid *= 0.5; big = 0; }
            case CORRIDORS -> { low *= 2.5; mid *= 0.3; big = 0; }
            case OPEN -> { low *= 0.2; norm *= 0.5; mid *= 2.0; big *= 2.5; }
            default -> { big *= 0.4; low *= 0.6; }
        }
        if (Math.min(z.w(), z.d()) < 30) big = 0;                              // a tall hall needs floor to match
        int i = pick(c.r, new double[]{low, norm, mid, big});
        return switch (i) {
            case 0 -> 3;
            case 1 -> 4;
            case 2 -> 5 + c.r.nextInt(2);
            default -> 8 + c.r.nextInt(5);
        };
    }

    static int pick(Random r, double[] w) {
        double sum = 0;
        for (double v : w) sum += v;
        double x = r.nextDouble() * sum;
        for (int i = 0; i < w.length; i++) {
            x -= w[i];
            if (x < 0 && w[i] > 0) return i;
        }
        for (int i = w.length - 1; i >= 0; i--) if (w[i] > 0) return i;
        return 0;
    }

    /** Splits a rectangle (bounded by shared wall lines) until it's zone-sized, a bit randomly so sizes vary a lot. */
    private static void split(Ctx c, int x0, int z0, int x1, int z1, L0Config cfg, int depth) {
        int w = x1 - x0, d = z1 - z0;
        int limit = cfg.zoneMin + c.r.nextInt(Math.max(1, cfg.zoneMax - cfg.zoneMin));
        boolean big = Math.max(w, d) > limit;
        if (!big || depth > 9 || (depth >= 2 && c.r.nextInt(9) == 0 && Math.min(w, d) > cfg.zoneMin)) {
            c.zones.add(new Zone(c.zones.size(), x0, z0, x1, z1));
            return;
        }
        boolean alongX = w > d ? c.r.nextInt(5) != 0 : c.r.nextInt(5) == 0;
        if (alongX && w < 2 * cfg.zoneMin / 2 + 4) alongX = false;
        if (!alongX && d < 2 * cfg.zoneMin / 2 + 4) alongX = true;
        int span = alongX ? w : d, min = Math.max(10, cfg.zoneMin / 2);
        if (span < 2 * min) {
            c.zones.add(new Zone(c.zones.size(), x0, z0, x1, z1));
            return;
        }
        int at = min + c.r.nextInt(span - 2 * min + 1);
        if (alongX) {
            split(c, x0, z0, x0 + at, z1, cfg, depth + 1);
            split(c, x0 + at, z0, x1, z1, cfg, depth + 1);
        } else {
            split(c, x0, z0, x1, z0 + at, cfg, depth + 1);
            split(c, x0, z0 + at, x1, z1, cfg, depth + 1);
        }
    }

    static boolean touches(Zone a, Zone b) {
        boolean xs = a.x0 <= b.x1 && b.x0 <= a.x1, zs = a.z0 <= b.z1 && b.z0 <= a.z1;
        return xs && zs;
    }

    /** One to three doorways (or, now and then, a wide opening) on the wall two zones share, where both sides are open. */
    private static void connect(Ctx c, Zone a, Zone b) {
        int line;
        boolean vertical;                                                     // the shared line runs along z (a vertical wall in plan)
        int from, to;
        if (a.x1 == b.x0 || b.x1 == a.x0) {
            vertical = true;
            line = a.x1 == b.x0 ? a.x1 : a.x0;
            from = Math.max(a.z0, b.z0) + 1;
            to = Math.min(a.z1, b.z1) - 1;
        } else if (a.z1 == b.z0 || b.z1 == a.z0) {
            vertical = false;
            line = a.z1 == b.z0 ? a.z1 : a.z0;
            from = Math.max(a.x0, b.x0) + 1;
            to = Math.min(a.x1, b.x1) - 1;
        } else return;
        if (to - from < 4) return;
        List<Integer> ok = new ArrayList<>();
        for (int p = from; p <= to; p++) {
            int x = vertical ? line : p, z = vertical ? p : line;
            if (c.fixed[x][z]) continue;
            boolean s1 = vertical ? c.open(x - 1, z) : c.open(x, z - 1), s2 = vertical ? c.open(x + 1, z) : c.open(x, z + 1);
            if (s1 && s2) ok.add(p);
        }
        if (ok.isEmpty()) return;
        int n = 1 + c.r.nextInt(3);
        boolean wide = c.r.nextInt(6) == 0;
        Direction along = vertical ? Direction.SOUTH : Direction.EAST;
        for (int i = 0; i < n; i++) {
            int p = ok.get(c.r.nextInt(ok.size()));
            if (arch(c, line, vertical, along, p, to)) continue;
            int width = wide ? 3 + c.r.nextInt(5) : (c.r.nextInt(4) == 0 ? 2 : 1);
            for (int q = p; q < p + width && q <= to; q++) {
                int x = vertical ? line : q, z = vertical ? q : line;
                if (c.fixed[x][z]) continue;
                int h = wide ? c.L.ceil[x][z] : (c.r.nextInt(4) == 0 ? 2 : 3);
                c.L.ceil[x][z] = Math.max(c.L.ceil[x][z], Math.min(c.L.ceil[vertical ? x - 1 : x][vertical ? z : z - 1], c.L.ceil[vertical ? x + 1 : x][vertical ? z : z + 1]));
                c.door(x, z, Math.max(2, h));
            }
        }
    }

    /**
     * Now and then a doorway is round-topped, two wide, or (rarer) a big round arch four wide, papered like the wall:
     * where the wall runs straight and both sides are at least four high. Returns whether it made one.
     */
    private static boolean arch(Ctx c, int line, boolean vertical, Direction along, int p, int to) {
        float roll = c.r.nextFloat();
        int width = roll < 0.07f ? 4 : roll < 0.3f ? 2 : 0;
        if (width == 0 || p + width - 1 > to) return false;
        int lo = Integer.MAX_VALUE;
        for (int q = p - 1; q <= p + width; q++) {
            int x = vertical ? line : q, z = vertical ? q : line;
            if (c.fixed[x][z] || c.L.airTop[x][z] != 0) return false;       // the wall has to be whole either side
            if (q < p || q >= p + width) continue;
            boolean s1 = vertical ? c.open(x - 1, z) : c.open(x, z - 1), s2 = vertical ? c.open(x + 1, z) : c.open(x, z + 1);
            if (!s1 || !s2) return false;
            lo = Math.min(lo, Math.min(c.L.ceil[vertical ? x - 1 : x][vertical ? z : z - 1], c.L.ceil[vertical ? x + 1 : x][vertical ? z : z + 1]));
        }
        if (lo < 4) return false;
        for (int k = 0; k < width; k++) {
            int x = vertical ? line : p + k, z = vertical ? p + k : line;
            c.L.ceil[x][z] = Math.max(c.L.ceil[x][z], lo);
            Direction f = k < width / 2 ? along : along.getOpposite();
            if (width == 2) {
                c.door(x, z, 3);
                c.L.arches.add(new int[]{x, 4, z, ArchBlock.Shape.CORNER.ordinal(), f.ordinal()});
            } else {
                boolean outer = k == 0 || k == 3;
                c.door(x, z, outer ? lo - 2 : lo - 1);
                if (outer) {
                    c.L.arches.add(new int[]{x, lo - 1, z, ArchBlock.Shape.BASE.ordinal(), f.ordinal()});
                    c.L.arches.add(new int[]{x, lo, z, ArchBlock.Shape.HAUNCH.ordinal(), f.ordinal()});
                } else c.L.arches.add(new int[]{x, lo, z, ArchBlock.Shape.TOP.ordinal(), f.ordinal()});
            }
        }
        return true;
    }

    /** An edge doorway: the cells just inside it opened, and a short stub in. */
    private static void port(Ctx c, int side, int p) {
        for (int depth = 1; depth <= 7; depth++)
            for (int q = p - 1; q <= p + 1; q++) {
                int x = side == 0 ? depth : side == 1 ? SIZE - 1 - depth : q;
                int z = side == 2 ? depth : side == 3 ? SIZE - 1 - depth : q;
                if (!c.in(x, z) || c.fixed[x][z]) continue;
                if (c.L.airTop[x][z] < 3) c.open(x, z, Math.max(3, c.L.ceil[x][z]));
                c.L.extras.removeIf(e -> e[0] == x && e[2] == z && e[1] >= 1);
            }
        int x = side == 0 ? 1 : side == 1 ? SIZE - 2 : p, z = side == 2 ? 1 : side == 3 ? SIZE - 2 : p;
        c.seeds.add(new int[]{x, z});
    }

    /** Every open bit reachable from every other: the first seed's region grows by knocking the cheapest passage to each pocket left. */
    private static void connectAll(Ctx c) {
        for (int[] e : c.L.extras)
            if ((e[1] == 1 || e[1] == 2) && c.in(e[0], e[2]) && switch (e[3]) {
                case BackroomsGenerator.K_STAIRS, BackroomsGenerator.K_CARPET, BackroomsGenerator.K_SLAB, BackroomsGenerator.K_AIR -> false;
                case BackroomsGenerator.K_HOME -> HomeBlocks.blocksWalking(e[5]);
                default -> true;
            }) c.blocked[e[0]][e[2]] = true;
        int[][] mark = new int[SIZE][SIZE];
        for (int[] s : c.seeds) if (c.in(s[0], s[1]) && !c.fixed[s[0]][s[1]] && c.L.airTop[s[0]][s[1]] < 2) c.open(s[0], s[1], Math.max(3, c.L.ceil[s[0]][s[1]]));
        int[] start = null;
        for (int[] s : c.seeds) if (c.open(s[0], s[1])) { start = s; break; }
        if (start == null)
            for (int x = 1; x < SIZE - 1 && start == null; x++) for (int z = 1; z < SIZE - 1 && start == null; z++) if (c.open(x, z)) start = new int[]{x, z};
        if (start == null) return;
        flood(c, mark, start[0], start[1]);
        for (int guard = 0; guard < 400; guard++) {
            int[] lone = null;
            for (int[] s : c.seeds) if (c.open(s[0], s[1]) && mark[s[0]][s[1]] == 0) { lone = s; break; }
            if (lone == null)
                outer:
                for (int x = 1; x < SIZE - 1; x++)
                    for (int z = 1; z < SIZE - 1; z++)
                        if (c.open(x, z) && mark[x][z] == 0) { lone = new int[]{x, z}; break outer; }
            if (lone == null) return;
            if (!knock(c, mark, lone)) {                                       // can't reach it: fill it in rather than leave a sealed pocket
                fillPocket(c, mark, lone);
                continue;
            }
            passagesKnocked++;
            flood(c, mark, lone[0], lone[1]);
        }
    }

    /** Furniture can leave a cell or two walled in (a corner behind a lamp and a shelf): a basket goes there, so nothing open is cut off. */
    private static void plugPockets(Ctx c) {
        boolean any = false;
        for (int[] e : c.L.extras) if (e[3] == BackroomsGenerator.K_HOME) { any = true; break; }
        if (!any) return;
        int[][] mark = new int[SIZE][SIZE];
        int[] start = null;
        for (int[] s : c.seeds) if (c.open(s[0], s[1])) { start = s; break; }
        for (int x = 1; x < SIZE - 1 && start == null; x++) for (int z = 1; z < SIZE - 1 && start == null; z++) if (c.open(x, z)) start = new int[]{x, z};
        if (start == null) return;
        flood(c, mark, start[0], start[1]);
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++)
                if (c.open(x, z) && mark[x][z] == 0 && !c.fixed[x][z]) {
                    int[][] m2 = new int[SIZE][SIZE];
                    flood(c, m2, x, z);
                    int size = 0;
                    for (int i = 1; i < SIZE - 1; i++) for (int j = 1; j < SIZE - 1; j++) if (m2[i][j] == 1) size++;
                    if (size > 6) continue;
                    for (int i = 1; i < SIZE - 1; i++)
                        for (int j = 1; j < SIZE - 1; j++)
                            if (m2[i][j] == 1) {
                                c.L.extras.add(new int[]{i, 1, j, BackroomsGenerator.K_HOME, Direction.NORTH.ordinal(), HomeBlocks.I_BASKET, 0});
                                c.blocked[i][j] = true;
                                mark[i][j] = 3;
                            }
                }
    }

    private static void flood(Ctx c, int[][] mark, int x0, int z0) {
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x0, z0});
        mark[x0][z0] = 1;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : DIRS) {
                int x = p[0] + d[0], z = p[1] + d[1];
                if (c.in(x, z) && mark[x][z] == 0 && c.open(x, z) && passable(c, p[0], p[1], x, z)) {
                    mark[x][z] = 1;
                    q.add(new int[]{x, z});
                }
            }
        }
    }

    /** You can't step up more than one block of floor; nothing here has steps, so just: is there headroom both sides. */
    private static boolean passable(Ctx c, int ax, int az, int bx, int bz) {
        return true;
    }

    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** The cheapest way (fewest walls) from this pocket to the reached part, knocked through, two wide. */
    private static boolean knock(Ctx c, int[][] mark, int[] from) {
        int[][] dist = new int[SIZE][SIZE];
        int[][] prev = new int[SIZE][SIZE];
        for (int[] row : dist) java.util.Arrays.fill(row, Integer.MAX_VALUE);
        java.util.ArrayDeque<int[]> dq = new java.util.ArrayDeque<>();
        dist[from[0]][from[1]] = 0;
        prev[from[0]][from[1]] = -1;
        dq.add(from);
        int[] goal = null;
        while (!dq.isEmpty()) {
            int[] p = dq.pollFirst();
            if (mark[p[0]][p[1]] == 1) { goal = p; break; }
            int dp = dist[p[0]][p[1]];
            for (int i = 0; i < 4; i++) {
                int x = p[0] + DIRS[i][0], z = p[1] + DIRS[i][1];
                if (!c.in(x, z) || c.L.noFloor[x][z]) continue;
                boolean open = c.open(x, z);
                if (c.fixed[x][z] && !open) continue;                         // walk through a stairwell's landing, never knock its walls
                int cost = open ? 0 : 1;
                if (dp + cost < dist[x][z]) {
                    dist[x][z] = dp + cost;
                    prev[x][z] = p[0] * SIZE + p[1];
                    if (cost == 0) dq.addFirst(new int[]{x, z});
                    else dq.addLast(new int[]{x, z});
                }
            }
        }
        if (goal == null) return false;
        int[] p = goal;
        while (true) {
            int x = p[0], z = p[1];
            if (!c.open(x, z)) {
                int h = Math.max(3, Math.min(c.L.ceil[x][z], 4));
                if (c.L.airTop[x][z] < 2 || c.L.pit[x][z]) c.open(x, z, h);  // (only in the way: just cleared)
                c.L.light[x][z] = 0;
                final int fx = x, fz = z;
                c.L.extras.removeIf(e -> e[0] == fx && e[2] == fz && e[1] >= 1);
                c.L.pit[x][z] = false;
                c.blocked[x][z] = false;
            }
            int pv = prev[x][z];
            if (pv < 0) break;
            p = new int[]{pv / SIZE, pv % SIZE};
        }
        return true;
    }

    private static void fillPocket(Ctx c, int[][] mark, int[] from) {
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(from);
        mark[from[0]][from[1]] = 2;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            if (!c.fixed[p[0]][p[1]]) c.L.airTop[p[0]][p[1]] = 0;
            for (int[] d : DIRS) {
                int x = p[0] + d[0], z = p[1] + d[1];
                if (c.in(x, z) && mark[x][z] == 0 && c.open(x, z)) {
                    mark[x][z] = 2;
                    q.add(new int[]{x, z});
                }
            }
        }
    }
}
