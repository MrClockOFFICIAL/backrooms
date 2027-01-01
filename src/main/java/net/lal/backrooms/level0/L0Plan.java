package net.lal.backrooms.level0;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.ArchBlock;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.level0.L0Planner.Ctx;
import net.lal.backrooms.level0.L0Planner.Kind;
import net.lal.backrooms.level0.L0Planner.Zone;
import net.lal.backrooms.level0.L0Rooms.Door;
import net.minecraft.core.Direction;

/**
 * Plans one floor of one section of Level 0, whole, before a block of it is placed [BRIEF 28 Dec: "Redo Level 0 generation from scratch"].
 *
 * <p>What keeps the walls clean:
 * <ul>
 * <li>Every piece of ground belongs to one zone, or to the section's open space, or to the next section, and each has <b>its own wall</b> all the way round. So where
 * two meet the wall is two blocks thick, and each side has its own paper, molding and height.</li>
 * <li>Every way through a wall is a {@link Door}: one width, one height, clear of corners and of other doorways. Nothing is ever knocked through.</li>
 * <li>A zone that doesn't hang together, or can't be got into, isn't built: it's rolled again, and in the end it's plain offices.</li>
 * <li>What is on a section's edge comes from {@link L0Style}, not from what the next section happens to have there.</li>
 * </ul>
 */
public final class L0Plan {
    private L0Plan() {}

    private static final int SIZE = BackroomsGenerator.SIZE, TILE = BackroomsGenerator.TILE;
    /** What's over an edge: nothing yet, a section made the same way, or one that wasn't (an older one, or one of another style). */
    public static final int NONE = 0, SAME = 1, OTHER = 2;

    /** Test hooks: zones rolled again by what they were to be, zones given up on, and bits that couldn't be reached and were filled in. */
    public static final java.util.Map<String, int[]> rolls = java.util.Collections.synchronizedMap(new java.util.TreeMap<>());
    public static int filled;

    /**
     * @param over what's over each side (west, east, north, south)
     * @param theirs for a side that is {@link #OTHER}: where along it there's floor on their side to walk on to
     * @param claims rectangles that must be bare floor (stairs will be cut there)
     */
    public static void plan(Layout L, long seed, L0Style style, int tx, int tz, int k, int spawnX, int spawnZ, int[] over, boolean[][] theirs, boolean oldWest, boolean oldNorth, List<int[]> claims) {
        L0Config cfg = L0Config.get();
        Random r = new Random(L0Tower.hash(seed, tx, tz, 500 + k));
        Ctx c = new Ctx(L, k, r, null);
        c.salt = L0Tower.hash(seed, tx, tz, 900 + k);
        L.floorIndex = k;
        L.style = style;
        L0Style.Section s = L0Style.section(seed, style, tx, tz, k);
        int lx = oldWest ? 1 : 0, lz = oldNorth ? 1 : 0;                      // (an older section's edge wall stands on our first column)
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                L.ceil[x][z] = 4;
                L.airTop[x][z] = 0;
                L.paper[x][z] = 0;
                c.owner[x][z] = -1;
                L.theirs[x][z] = x >= TILE || z >= TILE || x < lx || z < lz;
            }
        c.claims.addAll(claims);
        if (s.shaft != null) c.claims.add(new int[]{s.shaft[0] - 7, s.shaft[1] - 7, s.shaft[0] + 7, s.shaft[1] + 7});

        // 1. the ways over the edges
        List<int[]> gates = new ArrayList<>(), edgeKeep = new ArrayList<>();   // {side, at, wide, high}
        for (int side = 0; side < 4; side++) {
            if (over[side] != OTHER) for (L0Style.Gate g : L0Style.gates(seed, style, s, side)) gates.add(new int[]{side, g.at(), g.wide(), g.high()});
            else {
                List<int[]> got = new ArrayList<>();
                for (int t = 0; t < 600 && got.size() < 3; t++) {
                    int w = t < 300 ? 2 : 1, p = 26 + r.nextInt(TILE - 54);
                    boolean ok = !L0Style.onLine(s, side, p, w) && !L0Style.byLane(s, side, p, w);
                    for (int q = p - 5; q < p + w + 5 && ok; q++) ok = L0Style.openAt(s, side, q) == L0Style.openAt(s, side, p);
                    for (int q = p; q < p + w && ok; q++) ok = theirs[side][q];
                    for (int[] g : got) ok &= Math.abs(g[1] - p) > 30;
                    if (ok) got.add(new int[]{side, p, w, 3});
                }
                gates.addAll(got);
                for (int[] g : got) edgeKeep.add(gateBox(g, 0, 0, 5));
            }
        }
        L.gates.addAll(gates);

        // 2. the ground of each zone
        var shop = k == 0 && s.shop && (spawnX <= 0 || net.lal.backrooms.shop.EndShop.force) ? net.lal.backrooms.shop.EndShop.of(seed, tx, tz) : null;
        if (shop != null) {                                                    // The End Is Near keeps its ground, and Level 0 goes on all round it
            L.shop = shop;
            L.noPits = L.noCrawl = true;
            int a = shop.x0(), b = shop.z0(), x1 = a + shop.w() - 1, z1 = b + shop.d() - 1;
            split(c, gates, lx, lz, TILE - 1, b - 1, cfg, 0);
            split(c, gates, lx, z1 + 1, TILE - 1, TILE - 1, cfg, 0);
            split(c, gates, lx, b, a - 1, z1, cfg, 0);
            split(c, gates, x1 + 1, b, TILE - 1, z1, cfg, 0);
            Zone z = new Zone(c.zones.size(), a, b, x1, z1);
            z.shop = true;
            c.zones.add(z);
        } else
            for (int[] m : blocks(s, r)) split(c, gates, Math.max(lx, m[0]), Math.max(lz, m[1]), m[2], m[3], cfg, 0);
        int rooms = c.zones.size();
        if (s.lane != null) {
            boolean ax = s.lane[0] == 0;
            int p = s.lane[1], q = p + L0Scale.LANE - 1;
            Zone z = new Zone(rooms, ax ? lx : p, ax ? p : lz, ax ? TILE - 1 : q, ax ? q : TILE - 1);
            z.kind = Kind.CORRIDORS;
            z.scale = L0Scale.CORRIDOR;
            c.zones.add(z);
        }
        L0Scale.place(c, s, cfg, forceScale);
        pieces(c, s, cfg);                                                     // now and then a room standing in the open space, all by itself
        if (shop == null) tear(c, s, gates, rooms, spawnX, spawnZ);
        Zone open = new Zone(c.zones.size(), lx, lz, TILE - 1, TILE - 1);
        open.kind = Kind.OPEN;
        open.variant = "open_space";
        open.want = open.height = 4;
        for (Zone z : c.zones) for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.owner[x][q] = z.id;
        boolean any = false;
        for (int x = lx; x < TILE; x++) for (int q = lz; q < TILE; q++) if (c.owner[x][q] < 0) { c.owner[x][q] = open.id; any = true; }
        L.openShare = s.share();
        for (Zone z : c.zones) for (int[] g : gates) {
            int[] b = gateBox(g, lx, lz, 4);
            if (b[0] >= z.x0 && b[2] <= z.x1 && b[1] >= z.z0 && b[3] <= z.z1) z.gates.add(new int[]{b[0], b[1], b[2], b[3], g[0]});
        }

        // 3. what each one is
        for (Zone z : c.zones) if (z.scale == 0 && !z.shop) z.near = near(c, s, z, open.id, cfg.hybridFade);
        deal(c, rooms, cfg);
        if (k == 0 && s.photo && spawnX <= 0 || ThePhoto.force && s.photo) {
            Zone big = null;
            for (Zone z : c.zones) if (z.id < rooms && z.gates.isEmpty() && !z.torn && ThePhoto.fits(z) && !claimed(c, z) && (big == null || (long) z.w() * z.d() > (long) big.w() * big.d())) big = z;
            if (big == null) for (Zone z : c.zones) if (z.id < rooms && !z.torn && ThePhoto.fits(z) && !claimed(c, z) && (big == null || (long) z.w() * z.d() > (long) big.w() * big.d())) big = z;
            if (big != null) { big.kind = Kind.UNUSUAL; big.photo = true; }
        }
        c.splitSection = r.nextDouble() < cfg.splitSections && shop == null;
        for (Zone z : c.zones) {
            if (z.scale > 0) { z.want = 4; continue; }
            z.want = L0Planner.dealCeiling(c, z, cfg);
            if (!z.gates.isEmpty() && z.want == 3) z.want = 4;                 // (the doorways over an edge are three high)
            if (claimed(c, z)) z.want = 4;                                     // (a staircase needs an ordinary ceiling)
            z.rise = z.id < rooms && !claimed(c, z) ? L0Planner.dealRise(c, z, cfg) : 0;
            if (z.want > 0 && z.rise < 0) z.want -= z.rise;
        }

        // 4. the open space
        L0Open.Field f = null;
        if (any) {
            L0Open.Mask mine = (x, z) -> c.owner[x][z] == open.id;
            List<int[]> bare = new ArrayList<>();
            for (int[] m : c.claims) bare.add(new int[]{m[0] - 2, m[1] - 2, m[2] + 2, m[3] + 2});
            f = L0Open.field(seed, style, s, mine, over, bare, edgeKeep, new Random(c.salt ^ 0x51ED27L));
            for (int x = 0; x < TILE; x++)
                for (int z = 0; z < TILE; z++) {
                    if (c.owner[x][z] != open.id) continue;
                    byte b = f.b[x][z];
                    boolean wall = f.skin[x][z] || b == L0Open.WALL;
                    L.airTop[x][z] = wall ? 0 : b == L0Open.LINTEL ? 3 : 4;
                    if (!f.skin[x][z] && b == L0Open.HALF) {
                        L.extras.add(new int[]{x, 1, z, BackroomsGenerator.K_WALL, 0});
                        L.extras.add(new int[]{x, 2, z, BackroomsGenerator.K_WALL, 0});
                        L.extras.add(new int[]{x, 3, z, BackroomsGenerator.K_CAP, 0});
                    }
                    L.openFloor[x][z] = true;
                    L.light[x][z] = L0Open.light(seed, (long) tx * TILE + x, (long) tz * TILE + z, k, wall);
                    if (L.light[x][z] == 0 && !wall && r.nextInt(260) == 0) L.ceilStyle[x][z] = 6;       // a stained tile
                }
            lintels(c, f, open);
        }
        c.zones.add(open);

        // 5. each zone, until it's one that hangs together
        for (Zone z : c.zones) if (z != open && !z.shop) fill(c, z);
        if (shop != null) keep(c, shop);
        if (L.tear != null) torn(c);

        // 6. the ways between them, and over the edges
        for (int[] g : gates) {
            int[] b = gateBox(g, lx, lz, 0);
            boolean alongX = g[0] >= 2;
            Door d = new Door(alongX, alongX ? g[1] : b[0], alongX ? b[1] : g[1], g[2], g[3], 1, g[2] <= 2 ? Door.FRAMED : Door.BARE);
            apply(c, d);
        }
        for (Zone z : c.zones) if (z.scale == L0Scale.CORRIDOR) lane(c, z);
        for (Zone z : c.zones) if (z != open && !z.shop && z.scale != L0Scale.CORRIDOR) between(c, z, open.id, false);
        reach(c, open, spawnX, spawnZ);

        // 7. floors that go up and down
        if (L.photo != null) ThePhoto.thin(c);
        L.extras.removeIf(e -> e[1] >= 1 && e[3] == BackroomsGenerator.K_WALL && L.noFloor[e[0]][e[2]]);
        L0Planner.heights(c, -1, -1);
        if (f != null) for (int[] p : f.steps) step(c, p);
        if (f != null && r.nextDouble() * Math.max(1, cfg.openLoneThing) < s.share()) L0Modules.lone(c, open);
        if (k > 0) {                                                           // [ANSWER 19 Dec] darker going up: every floor loses more of its lights
            double gone = Math.min(0.7, 0.18 * k + 0.1 * r.nextDouble());
            for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) if (L.light[x][z] != 0 && r.nextDouble() < gone) L.light[x][z] = 0;
        }
        for (Zone z : c.zones) {
            if (z == open) continue;
            L0Planner.KIND_COUNT[z.kind.ordinal()]++;
            L.zones.add(new int[]{z.x0, z.z0, z.x1, z.z1, z.kind.ordinal()});
            L.zoneVariants.add(z.variant);
        }
    }

    /** The floor in front of a gate ({@code deep} columns in from the wall) with a column to spare either side; with deep 0, just its place in the wall. */
    private static int[] gateBox(int[] g, int lx, int lz, int deep) {
        int a = g[1] - 1, b = g[1] + g[2];
        return switch (g[0]) {
            case 0 -> new int[]{lx, a, lx + deep, b};
            case 1 -> new int[]{TILE - 1 - deep, a, TILE - 1, b};
            case 2 -> new int[]{a, lz, b, lz + deep};
            default -> new int[]{a, TILE - 1 - deep, b, TILE - 1};
        };
    }

    // ------------------------------------------------------------------ the ground

    /** The section's Rooms cells, put together into rectangles. */
    private static List<int[]> blocks(L0Style.Section s, Random r) {
        int n = L0Style.CELLS;
        boolean[][] done = new boolean[n][n];
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                if (done[i][j] || s.open[i][j]) continue;
                int a = 1, b = 1;
                boolean first = r.nextBoolean();
                for (int pass = 0; pass < 2; pass++)
                    if ((pass == 0) == first) {
                        grow:
                        while (i + a < n) { for (int q = j; q < j + b; q++) if (done[i + a][q] || s.open[i + a][q]) break grow; a++; }
                    } else {
                        grow:
                        while (j + b < n) { for (int q = i; q < i + a; q++) if (done[q][j + b] || s.open[q][j + b]) break grow; b++; }
                    }
                for (int x = i; x < i + a; x++) for (int y = j; y < j + b; y++) done[x][y] = true;
                int[] m = {s.x[i], s.z[j], s.x[i + a] - 1, s.z[j + b] - 1};
                int q = s.lane == null ? 0 : 1 - s.lane[0];                    // (the long corridor goes between)
                if (s.lane != null && m[q] < s.lane[1] && m[q + 2] >= s.lane[1] + L0Scale.LANE) {
                    int[] e = m.clone();
                    m[q + 2] = s.lane[1] - 1;
                    e[q] = s.lane[1] + L0Scale.LANE;
                    out.add(e);
                }
                out.add(m);
            }
        return out;
    }

    /** Splits a rectangle into zones of different sizes, each with its own walls; never through a gate or a claim. */
    private static void split(Ctx c, List<int[]> gates, int x0, int z0, int x1, int z1, L0Config cfg, int depth) {
        int w = x1 - x0 + 1, d = z1 - z0 + 1, limit = cfg.zoneMin + c.r.nextInt(Math.max(1, cfg.zoneMax - cfg.zoneMin)), min = Math.max(12, cfg.zoneMin / 2);
        if (Math.max(w, d) > limit && depth <= 9 && !(depth >= 2 && c.r.nextInt(9) == 0 && Math.min(w, d) > cfg.zoneMin)) {
            boolean alongX = w > d ? c.r.nextInt(5) != 0 : c.r.nextInt(5) == 0;
            for (int axis = 0; axis < 2; axis++, alongX = !alongX) {
                int span = alongX ? w : d;
                if (span < 2 * min) continue;
                for (int t = 0; t < 20; t++) {
                    int at = (alongX ? x0 : z0) + min + c.r.nextInt(span - 2 * min + 1);        // the first column of the second one
                    boolean ok = true;
                    for (int[] g : gates) {
                        boolean touches = alongX ? g[0] == 2 && z0 <= 1 || g[0] == 3 && z1 == TILE - 1 : g[0] == 0 && x0 <= 1 || g[0] == 1 && x1 == TILE - 1;
                        if (touches && at >= g[1] - 4 && at <= g[1] + g[2] + 4) ok = false;
                    }
                    for (int[] m : c.claims)
                        if (m[0] <= x1 && m[2] >= x0 && m[1] <= z1 && m[3] >= z0 && (alongX ? at >= m[0] - 2 && at <= m[2] + 2 : at >= m[1] - 2 && at <= m[3] + 2)) ok = false;
                    if (!ok) continue;
                    if (alongX) { split(c, gates, x0, z0, at - 1, z1, cfg, depth + 1); split(c, gates, at, z0, x1, z1, cfg, depth + 1); }
                    else { split(c, gates, x0, z0, x1, at - 1, cfg, depth + 1); split(c, gates, x0, at, x1, z1, cfg, depth + 1); }
                    return;
                }
            }
        }
        c.zones.add(new Zone(c.zones.size(), x0, z0, x1, z1));
    }

    private static boolean claimed(Ctx c, Zone z) {
        for (int[] m : c.claims) if (m[0] <= z.x1 && m[2] >= z.x0 && m[1] <= z.z1 && m[3] >= z.z0) return true;
        return false;
    }

    /** Test hook: every section with room for it has this change of scale ({@link L0Scale}). */
    public static volatile int forceScale;

    /** Whether a rectangle of the open space has nothing in it, with room to walk round it. */
    static boolean vacant(Ctx c, L0Style.Section s, int x, int z, int w, int d) {
        if (!s.open(x, z) || !s.even(x - 5, z - 5, x + w + 4, z + d + 4)) return false;
        for (int[] m : c.claims) if (m[0] <= x + w + 4 && m[2] >= x - 5 && m[1] <= z + d + 4 && m[3] >= z - 5) return false;
        for (Zone o : c.zones) if (o.x0 <= x + w + 6 && o.x1 >= x - 7 && o.z0 <= z + d + 6 && o.z1 >= z - 7) return false;
        return true;
    }

    /** Whether there's open space within {@code far} columns of a zone. */
    private static boolean near(Ctx c, L0Style.Section s, Zone z, int open, int far) {
        for (int x = Math.max(1, z.x0 - far); x <= Math.min(TILE - 1, z.x1 + far); x += 4) for (int q = Math.max(1, z.z0 - far); q <= Math.min(TILE - 1, z.z1 + far); q += 4) if (c.owner[x][q] == open) return true;
        return false;
    }

    /** One of the special rooms standing in the open space: as many to the acre as there are where it's all rooms. */
    private static void pieces(Ctx c, L0Style.Section s, L0Config cfg) {
        double all = cfg.office + cfg.open + cfg.corridors + cfg.unusual + cfg.furnished, special = (cfg.unusual + cfg.furnished) * (c.k > 0 ? 0.5 : 1);
        double left = all <= 0 ? 0 : s.share() * TILE * TILE * special / all;
        for (int n = 0; n < 6; n++) {
            int w = 26 + c.r.nextInt(20), d = 26 + c.r.nextInt(20);
            boolean here = c.r.nextDouble() * w * d < left;
            left -= w * d;
            if (!here) return;
            for (int t = 0; t < 60; t++) {
                int x = 27 + c.r.nextInt(TILE - 54 - w), z = 27 + c.r.nextInt(TILE - 54 - d);
                if (!vacant(c, s, x, z, w, d)) continue;
                Zone z2 = new Zone(c.zones.size(), x, z, x + w - 1, z + d - 1);
                z2.kind = c.r.nextDouble() * (cfg.unusual + cfg.furnished) < cfg.unusual ? Kind.UNUSUAL : Kind.FURNISHED;
                c.zones.add(z2);
                break;
            }
        }
    }

    /** Their kinds: by the configured weights, held back next to the same kind. */
    private static void deal(Ctx c, int rooms, L0Config cfg) {
        double[] target = {cfg.office, cfg.open, cfg.corridors, 0, cfg.unusual, cfg.furnished}, done = new double[6];
        if (c.k > 0) { target[4] *= 0.5; target[5] *= 0.5; }
        double tsum = cfg.office + cfg.open + cfg.corridors + cfg.unusual + cfg.furnished, dsum = 0;
        for (Zone z : c.zones) {
            if (z.kind != null) continue;
            double[] w = target.clone();
            for (Zone o : c.zones) if (o != z && o.kind != null && o.x0 <= z.x1 + 1 && o.x1 >= z.x0 - 1 && o.z0 <= z.z1 + 1 && o.z1 >= z.z0 - 1) w[o.kind.ordinal()] *= cfg.repeatDamping;
            if (dsum > 0 && tsum > 0)
                for (int i = 0; i < 6; i++) if (target[i] > 0) w[i] *= Math.max(0.25, Math.min(4, (target[i] / tsum) / (done[i] / dsum + 0.02)));
            if (!z.gates.isEmpty()) w[4] = w[5] = 0;                           // the special ones never stand against a doorway in the section's edge
            if (z.near) { w[4] *= cfg.hybridKeep; w[5] *= cfg.hybridKeep; }
            if (Math.min(z.w(), z.d()) < 13) w[4] = w[5] = 0;
            if (claimed(c, z)) { w = new double[6]; w[1] = 1; }
            double sum = 0;
            for (double v : w) sum += v;
            z.kind = z.shop ? Kind.UNUSUAL : sum <= 0 ? Kind.OFFICE : Kind.values()[L0Planner.pick(c.r, w)];
            done[z.kind.ordinal()] += (double) z.w() * z.d();
            dsum += (double) z.w() * z.d();
        }
    }

    // ------------------------------------------------------------------ one zone

    private static void fill(Ctx c, Zone z) {
        for (int t = 0; ; t++) {
            c.doors.clear();
            if (t == 5 && z.scale == 0) { z.kind = Kind.OFFICE; z.variant = ""; z.photo = false; z.rise = 0; z.want = Math.max(4, Math.min(z.want, 6)); }
            L0Modules.fill(c, z);
            seal(c, z);
            for (Door d : c.doors) if (sound(c, d)) apply(c, d);
            c.doors.clear();
            String what = z.variant.isEmpty() ? z.kind.name().toLowerCase(java.util.Locale.ROOT) : z.variant;
            boolean ok = whole(c, z);
            for (int m = 0; !ok && m < 12 && mend(c, z); m++) ok = whole(c, z);
            int[] n = rolls.computeIfAbsent(what, q -> new int[3]);
            n[ok ? 0 : 1]++;
            if (ok || t >= 12) { if (!ok) n[2]++; return; }
            wipe(c, z);
        }
    }

    /** Its outermost columns are its own wall, whatever was put in it. */
    private static void seal(Ctx c, Zone z) {
        for (int x = z.x0; x <= z.x1; x++)
            for (int q = z.z0; q <= z.z1; q++) {
                if (x != z.x0 && x != z.x1 && q != z.z0 && q != z.z1) continue;
                final int fx = x, fz = q;
                c.L.airTop[x][q] = c.L.light[x][q] = 0;
                c.L.ceil[x][q] = Math.max(3, z.height);
                c.L.noFloor[x][q] = c.L.noCeil[x][q] = c.L.pit[x][q] = c.L.hang[x][q] = false;
                c.L.extras.removeIf(e -> e[0] == fx && e[2] == fz);
                c.L.arches.removeIf(e -> e[0] == fx && e[2] == fz);
            }
    }

    /** Back to solid. */
    private static void wipe(Ctx c, Zone z) {
        Layout L = c.L;
        for (int x = z.x0; x <= z.x1; x++)
            for (int q = z.z0; q <= z.z1; q++) {
                L.ceil[x][q] = 4;
                L.airTop[x][q] = L.light[x][q] = L.paper[x][q] = L.floorMat[x][q] = 0;
                L.noFloor[x][q] = L.noCeil[x][q] = L.pit[x][q] = L.hang[x][q] = c.fixed[x][q] = c.blocked[x][q] = false;
                L.ceilStyle[x][q] = L.lightStyle[x][q] = L.hangTilt[x][q] = 0;
            }
        L.extras.removeIf(e -> e[0] >= z.x0 && e[0] <= z.x1 && e[2] >= z.z0 && e[2] <= z.z1);
        L.arches.removeIf(e -> e[0] >= z.x0 && e[0] <= z.x1 && e[2] >= z.z0 && e[2] <= z.z1);
        L.doors.removeIf(d -> d.x >= z.x0 && d.x <= z.x1 && d.z >= z.z0 && d.z <= z.z1);
        c.seeds.removeIf(e -> e[0] >= z.x0 && e[0] <= z.x1 && e[1] >= z.z0 && e[1] <= z.z1);
        if (z.photo) L.photo = null;
        if (L.deepPit != null && L.deepPit[0] >= z.x0 && L.deepPit[0] <= z.x1 && L.deepPit[1] >= z.z0 && L.deepPit[1] <= z.z1) L.deepPit = null;
        z.variant = "";
    }

    private static void block(Ctx c, Zone z) {
        for (int[] e : c.L.extras)
            if ((e[1] == 1 || e[1] == 2) && e[0] >= z.x0 && e[0] <= z.x1 && e[2] >= z.z0 && e[2] <= z.z1 && switch (e[3]) {
                case BackroomsGenerator.K_STAIRS, BackroomsGenerator.K_CARPET, BackroomsGenerator.K_SLAB, BackroomsGenerator.K_AIR -> false;
                case BackroomsGenerator.K_HOME -> HomeBlocks.blocksWalking(e[5]);
                case BackroomsGenerator.K_BLOCK -> e[5] != L0Modules.B_LOW;
                default -> true;
            }) c.blocked[e[0]][e[2]] = true;
    }

    /** Gives a part of a zone that nothing leads to a doorway, where there's a whole wall for it to go in. Whether it could. */
    private static boolean mend(Ctx c, Zone z) {
        int[][] id = new int[SIZE][SIZE];
        List<Integer> size = new ArrayList<>();
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (id[x][q] == 0 && c.open(x, q)) size.add(flood(c, id, x, q, size.size() + 1));
        List<Door> at = new ArrayList<>();
        for (int x = z.x0 + 2; x < z.x1 - 1; x++)
            for (int q = z.z0 + 2; q < z.z1 - 1; q++)
                for (int axis = 0; axis < 2; axis++) {
                    int ax = 1 - axis, aq = axis, ux = axis, uq = 1 - axis;    // along the wall, and through it
                    if (c.L.airTop[x][q] != 0) continue;
                    int deep = c.L.airTop[x + ux][q + uq] == 0 ? 2 : 1, ex = x + ux * deep, eq = q + uq * deep;
                    if (ex >= z.x1 || eq >= z.z1) continue;
                    int a = id[x - ux][q - uq], b = id[ex][eq];
                    if (a == 0 || b == 0 || a == b) continue;
                    boolean ok = true;
                    int top = Math.min(c.L.airTop[x - ux][q - uq], c.L.airTop[ex][eq]);
                    for (int n = 0; n < deep && ok; n++) for (int w = -1; w <= 1; w++) {
                        int i = x + ux * n + ax * w, j = q + uq * n + aq * w;
                        ok &= c.L.airTop[i][j] == 0 && !c.fixed[i][j];
                        for (int[] e : c.L.extras) ok &= e[0] != i || e[2] != j;
                    }
                    if (ok && top >= 2) at.add(new Door(axis == 0, x, q, 1, top <= 3 ? 2 : 3, deep, Door.FRAMED));
                }
        if (at.isEmpty()) return false;
        apply(c, at.get(c.r.nextInt(at.size())));
        return true;
    }

    /** Whether everything open in a zone can be walked to from everything else in it. A cell or two shut in behind the furniture gets a basket. */
    private static boolean whole(Ctx c, Zone z) {
        block(c, z);
        int[][] id = new int[z.w() + 1][z.d() + 1];
        List<List<int[]>> parts = new ArrayList<>();
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (id[x - z.x0][q - z.z0] == 0 && c.open(x, q)) {
            List<int[]> part = new ArrayList<>();
            ArrayDeque<int[]> todo = new ArrayDeque<>();
            todo.add(new int[]{x, q});
            id[x - z.x0][q - z.z0] = parts.size() + 1;
            while (!todo.isEmpty()) {
                int[] p = todo.poll();
                part.add(p);
                for (int[] e : L0Open.DIRS) {
                    int a = p[0] + e[0], b = p[1] + e[1];
                    if (a <= z.x0 || b <= z.z0 || a >= z.x1 || b >= z.z1 || id[a - z.x0][b - z.z0] != 0 || !c.open(a, b)) continue;
                    id[a - z.x0][b - z.z0] = parts.size() + 1;
                    todo.add(new int[]{a, b});
                }
            }
            parts.add(part);
        }
        if (parts.isEmpty()) return false;
        parts.sort((a, b) -> b.size() - a.size());
        for (int i = 1; i < parts.size(); i++) if (parts.get(i).size() > 6 || z.kind != Kind.FURNISHED) return false;
        for (int i = 1; i < parts.size(); i++) for (int[] p : parts.get(i)) {
            c.L.extras.add(new int[]{p[0], 1, p[1], BackroomsGenerator.K_HOME, Direction.NORTH.ordinal(), HomeBlocks.I_BASKET, 0});
            c.blocked[p[0]][p[1]] = true;
        }
        return true;
    }

    // ------------------------------------------------------------------ ways through

    /** Whether a doorway inside a zone can stand where it was put: whole wall where it goes and either side of it. */
    private static boolean sound(Ctx c, Door d) {
        for (int w = -1; w <= d.wide; w++) if (c.L.airTop[d.alongX ? d.x + w : d.x][d.alongX ? d.z : d.z + w] != 0) return false;
        return true;
    }

    /** Opens a doorway (in the plan). */
    static void apply(Ctx c, Door d) {
        Layout L = c.L;
        Direction along = d.alongX ? Direction.EAST : Direction.SOUTH;
        for (int n = 0; n < d.deep; n++)
            for (int w = 0; w < d.wide; w++) {
                int x = d.alongX ? d.x + w : d.x + n, z = d.alongX ? d.z + n : d.z + w, h = d.high, top = L.ceil[x][z];
                L.light[x][z] = 0;
                L.extras.removeIf(e -> e[0] == x && e[2] == z && e[1] >= 1 && e[1] <= h);   // (something let into the wall there: it goes)
                if (d.kind != Door.ROUND) { L.airTop[x][z] = Math.min(h, top); continue; }
                Direction f = w < d.wide / 2 ? along : along.getOpposite();
                if (d.wide == 2) {                                             // round-topped: the corners cut off the top of it
                    L.airTop[x][z] = h - 1;
                    L.arches.add(new int[]{x, h, z, ArchBlock.Shape.CORNER.ordinal(), f.ordinal()});
                } else {                                                       // a big round arch, four wide
                    boolean outer = w == 0 || w == 3;
                    L.airTop[x][z] = outer ? h - 2 : h - 1;
                    if (outer) {
                        L.arches.add(new int[]{x, h - 1, z, ArchBlock.Shape.BASE.ordinal(), f.ordinal()});
                        L.arches.add(new int[]{x, h, z, ArchBlock.Shape.HAUNCH.ordinal(), f.ordinal()});
                    } else L.arches.add(new int[]{x, h, z, ArchBlock.Shape.TOP.ordinal(), f.ordinal()});
                }
            }
        L.doors.add(d);
    }

    /** The framed doorways standing in the open space's own walls. */
    private static void lintels(Ctx c, L0Open.Field f, Zone open) {
        for (int x = 1; x < TILE - 1; x++)
            for (int z = 1; z < TILE - 1; z++) {
                if (f.b[x][z] != L0Open.LINTEL || c.owner[x][z] != open.id) continue;
                boolean alongX = c.L.airTop[x][z - 1] > 3 && c.L.airTop[x][z + 1] > 3;
                int px = alongX ? x - 1 : x, pz = alongX ? z : z - 1;
                if (f.b[px][pz] == L0Open.LINTEL) continue;                    // (the second column of one)
                int nx = alongX ? x + 1 : x, nz = alongX ? z : z + 1, w = f.b[nx][nz] == L0Open.LINTEL ? 2 : 1;
                int ex = alongX ? x + w : x, ez = alongX ? z : z + w;
                if (c.L.airTop[px][pz] == 0 && ex < TILE && ez < TILE && c.L.airTop[ex][ez] == 0) c.L.doors.add(new Door(alongX, x, z, w, 3, 1, Door.FRAMED));
                else for (int i = 0; i < w; i++) c.L.airTop[alongX ? x + i : x][alongX ? z : z + i] = 4;
            }
    }

    /** Doorways from a zone into whatever's beside it: one to three on each stretch of wall, at both sides at once. {@code all}: as many as it takes, anywhere they fit. */
    private static int between(Ctx c, Zone z, int open, boolean all) {
        int made = 0;
        for (int side = 0; side < 4; side++) {
            boolean alongX = side >= 2, low = (side & 1) == 0;
            int line = side == 0 ? z.x0 : side == 1 ? z.x1 : side == 2 ? z.z0 : z.z1, out = line + (low ? -1 : 1);
            if (out < 0 || out >= TILE) continue;
            int a = alongX ? z.x0 : z.z0, b = alongX ? z.x1 : z.z1;
            for (int p = a; p <= b; ) {
                int o = c.owner[alongX ? p : out][alongX ? out : p], q = p;
                while (q <= b && c.owner[alongX ? q : out][alongX ? out : q] == o) q++;
                int from = p, to = q - 1;
                p = q;
                if (o < 0 || c.zones.get(o).shop || !all && c.zones.get(o).scale == L0Scale.CORRIDOR || !all && low && o != open) continue;      // (two zones: from one of them only)
                Zone y = c.zones.get(o);
                int want = all ? 1 : 1 + c.r.nextInt(to - from > 40 ? 3 : 2);
                boolean wide = !all && c.r.nextInt(6) == 0;
                for (int n = 0; n < want; n++) {
                    int lo = Math.min(z.height, y.height), w = wide ? 3 + c.r.nextInt(4) : c.r.nextInt(3) == 0 ? 2 : 1;
                    int kind = wide ? Door.BARE : Door.FRAMED, high = wide ? lo : lo <= 3 ? 2 : 3, roll = c.r.nextInt(100);
                    if (!wide && lo >= 5 && roll < 12) { kind = Door.ROUND; w = 4; high = Math.min(lo - 1, 5); }
                    else if (!wide && lo >= 4 && roll < 24) { kind = Door.ROUND; w = 2; high = lo >= 5 ? 4 : 3; }
                    List<Integer> fits = new ArrayList<>();
                    for (int strict = 1; strict >= 0 && fits.isEmpty(); strict--) {
                        for (int i = from + 2; i + w - 1 <= to - 2; i++) if (fits(c, alongX, line, out, low, i, w, strict == 1, o)) fits.add(i);
                        if (fits.isEmpty() && w > 1 && strict == 1) { w = 1; strict = 2; kind = Door.FRAMED; high = lo <= 3 ? 2 : 3; }
                    }
                    if (fits.isEmpty()) break;
                    int i = fits.get(c.r.nextInt(fits.size())), at = Math.min(line, out);
                    apply(c, new Door(alongX, alongX ? i : at, alongX ? at : i, w, high, 2, kind));
                    made++;
                }
            }
        }
        return made;
    }

    /** The long corridor's doorways: the same distance apart all the way, wherever there's floor to come out on. */
    private static void lane(Ctx c, Zone z) {
        boolean alongX = z.w() > z.d();
        for (int side = 0; side < 2; side++) {
            int line = alongX ? side == 0 ? z.z0 : z.z1 : side == 0 ? z.x0 : z.x1, out = line + (side == 0 ? -1 : 1);
            for (int p = 8 + side * 4; p < TILE - 8; p += L0Scale.DOORS) {
                int o = c.owner[alongX ? p : out][alongX ? out : p];
                if (o < 0 || c.zones.get(o).height < 4 || !fits(c, alongX, line, out, side == 0, p, 1, false, o)) continue;
                int at = Math.min(line, out);
                apply(c, new Door(alongX, alongX ? p : at, alongX ? at : p, 1, 3, 2, Door.FRAMED));
            }
        }
    }

    private static boolean fits(Ctx c, boolean alongX, int line, int out, boolean low, int at, int w, boolean strict, int other) {
        int in = low ? 1 : -1;
        for (int p = at - 2; p <= at + w + 1; p++) {
            for (int l : new int[]{line, out}) {
                int x = alongX ? p : l, z = alongX ? l : p;
                if (c.L.airTop[x][z] != 0 || c.fixed[x][z]) return false;      // whole wall, for two columns either side
            }
            if (p == at - 2 || p == at + w + 1) continue;
            boolean way = p >= at && p < at + w;
            if (!way && !strict) continue;
            for (int n = 1; n <= (way ? 2 : 1); n++) {
                int l0 = line + in * n, l1 = out - in * n;
                if (!c.open(alongX ? p : l0, alongX ? l0 : p) || !c.open(alongX ? p : l1, alongX ? l1 : p)) return false;
            }
        }
        return true;
    }

    /** Everything open can be walked to from everything else in the section; what can't gets another doorway, and a zone that still can't is made offices. */
    /** A doorway from one part of the floor into another, anywhere the two stand back to back. False if there's no such place. */
    private static boolean way(Ctx c, int[][] id, int a, int b) {
        for (int strict = 1; strict >= 0; strict--) {
            List<int[]> at = new ArrayList<>();
            for (int axis = 0; axis < 2; axis++) {
                boolean alongX = axis == 1;
                for (int l = 2; l < TILE - 3; l++) for (int p = 4; p < TILE - 5; p++) {
                    int near = alongX ? id[p][l - 1] : id[l - 1][p], far = alongX ? id[p][l + 2] : id[l + 2][p];
                    if (!(near == a && far == b || near == b && far == a)) continue;
                    int u = alongX ? c.owner[p][l] : c.owner[l][p], v = alongX ? c.owner[p][l + 1] : c.owner[l + 1][p];
                    if (u < 0 || v < 0 || u == v || c.zones.get(u).shop || c.zones.get(v).shop) continue;
                    if (fits(c, alongX, l + 1, l, true, p, 1, strict == 1, u)) at.add(new int[]{axis, l, p, Math.min(c.L.ceil[alongX ? p : l - 1][alongX ? l - 1 : p], c.L.ceil[alongX ? p : l + 2][alongX ? l + 2 : p])});
                }
            }
            if (at.isEmpty()) continue;
            int[] d = at.get(c.r.nextInt(at.size()));
            apply(c, new Door(d[0] == 1, d[0] == 1 ? d[2] : d[1], d[0] == 1 ? d[1] : d[2], 1, d[3] <= 3 ? 2 : 3, 2, Door.FRAMED));
            return true;
        }
        return tunnel(c, id, a, b);
    }

    /** Where the two have nothing but solid ground between them: the shortest passage straight through it. */
    private static boolean tunnel(Ctx c, int[][] id, int a, int b) {
        Door best = null;
        for (int axis = 0; axis < 2; axis++) {
            boolean alongX = axis == 1;
            for (int p = 4; p < TILE - 4; p++) for (int l = 2; l < TILE - 2; l++) {
                int from = alongX ? id[p][l - 1] : id[l - 1][p];
                if (from != a && from != b) continue;
                int n = 0, most = best == null ? 40 : best.deep;
                while (l + n < TILE - 1 && n < most && solid(c, alongX, p, l + n)) n++;
                if (n == 0 || n == most || l + n >= TILE - 1 || (alongX ? id[p][l + n] : id[l + n][p]) != (from == a ? b : a) || best != null && best.deep <= n) continue;
                best = new Door(alongX, alongX ? p : l, alongX ? l : p, 1, 3, n, Door.BARE);
            }
        }
        if (best == null) return false;
        apply(c, best);
        return true;
    }

    /** Solid ground, a column either side as well, in the rooms' part of the section (the open space's thin walls would be left as posts). */
    private static boolean solid(Ctx c, boolean alongX, int p, int l) {
        for (int q = p - 1; q <= p + 1; q++) {
            int x = alongX ? q : l, z = alongX ? l : q;
            if (c.L.airTop[x][z] != 0 || c.fixed[x][z] || c.L.noFloor[x][z] || c.owner[x][z] < 0 || c.zones.get(c.owner[x][z]).shop || c.zones.get(c.owner[x][z]).kind == Kind.OPEN && "open_space".equals(c.zones.get(c.owner[x][z]).variant)) return false;
        }
        return true;
    }

    private static void reach(Ctx c, Zone open, int spawnX, int spawnZ) {
        block(c, open);
        int extra = 0;
        for (int round = 0; round < 6; round++) {
            int[][] id = new int[SIZE][SIZE];
            List<int[]> first = new ArrayList<>();
            List<Integer> size = new ArrayList<>();
            for (int x = 1; x < TILE; x++) for (int z = 1; z < TILE; z++) if (id[x][z] == 0 && c.open(x, z)) {
                first.add(new int[]{x, z});
                size.add(flood(c, id, x, z, first.size()));
            }
            int big = 0;
            for (int i = 1; i < size.size(); i++) if (size.get(i) > size.get(big)) big = i;
            if (size.size() < 2) { spawn(c, id, big + 1, spawnX, spawnZ); return; }
            if (round >= 1 && extra < 8) {                                         // straight from the part that's shut in to the rest, wherever along it a doorway fits
                boolean cut = false;
                for (int i = 0; i < first.size(); i++) if (i != big && size.get(i) > 3) cut |= way(c, id, i + 1, big + 1);
                if (cut) { extra++; round--; continue; }
            }
            java.util.Set<Integer> zones = new java.util.TreeSet<>();
            for (int i = 0; i < first.size(); i++) if (i != big) zones.add(c.owner[first.get(i)[0]][first.get(i)[1]]);
            for (int o : zones) {
                if (o < 0 || o == open.id || c.zones.get(o).shop) continue;
                Zone z = c.zones.get(o);
                if (round >= 2 && z.scale == 0) {                                              // its neighbours keep their ends of what doorways it had: they go
                    for (Door d : List.copyOf(c.L.doors)) if (d.deep == 2 && touches(z, d)) undo(c, d);
                    wipe(c, z);
                    z.kind = Kind.OFFICE;
                    z.photo = false;
                    z.rise = 0;
                    z.want = Math.max(4, Math.min(z.want, 6));
                    fill(c, z);
                    for (int[] g : c.L.gates) {
                        int[] b = gateBox(g, c.L.theirs[0][5] ? 1 : 0, c.L.theirs[5][0] ? 1 : 0, 0);
                        if (b[0] >= z.x0 && b[2] <= z.x1 && b[1] >= z.z0 && b[3] <= z.z1) {
                            boolean alongX = g[0] >= 2;
                            apply(c, new Door(alongX, alongX ? g[1] : b[0], alongX ? b[1] : g[1], g[2], g[3], 1, g[2] <= 2 ? Door.FRAMED : Door.BARE));
                        }
                    }
                }
                between(c, z, open.id, true);
            }
            if (round == 5 || zones.size() == 1 && zones.contains(open.id) && round > 2)
                for (int i = 0; i < first.size(); i++) {
                    if (i == big) continue;
                    int[] at = first.get(i);
                    boolean edge = false;                                      // (a bit of the open space that goes on in the next section is reached from there)
                    for (int p = 0; p < TILE; p++) edge |= id[1][p] == i + 1 || id[TILE - 1][p] == i + 1 || id[p][1] == i + 1 || id[p][TILE - 1] == i + 1;
                    if (edge && c.owner[at[0]][at[1]] == open.id) continue;
                    filled++;
                    for (int x = 1; x < TILE; x++) for (int z = 1; z < TILE; z++) if (id[x][z] == i + 1 && !c.fixed[x][z]) {
                        c.L.airTop[x][z] = 0;
                        final int fx = x, fz = z;
                        c.L.extras.removeIf(e -> e[0] == fx && e[2] == fz);
                    }
                }
            if (round == 5) spawn(c, id, big + 1, spawnX, spawnZ);
        }
    }

    private static boolean touches(Zone z, Door d) {
        for (int n = 0; n < 2; n++) {
            int x = d.alongX ? d.x : d.x + n, q = d.alongX ? d.z + n : d.z;
            if (x >= z.x0 && x <= z.x1 && q >= z.z0 && q <= z.z1) return true;
        }
        return false;
    }

    private static void undo(Ctx c, Door d) {
        c.L.doors.remove(d);
        for (int n = 0; n < d.deep; n++) for (int w = 0; w < d.wide; w++) {
            int x = d.alongX ? d.x + w : d.x + n, z = d.alongX ? d.z + n : d.z + w;
            c.L.airTop[x][z] = 0;
            c.L.arches.removeIf(e -> e[0] == x && e[2] == z);
        }
    }

    private static int flood(Ctx c, int[][] id, int x0, int z0, int n) {
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x0, z0});
        id[x0][z0] = n;
        int size = 0;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            size++;
            for (int[] e : L0Open.DIRS) {
                int x = p[0] + e[0], z = p[1] + e[1];
                if (x < 1 || z < 1 || x >= TILE || z >= TILE || id[x][z] != 0 || !c.open(x, z)) continue;
                id[x][z] = n;
                q.add(new int[]{x, z});
            }
        }
        return size;
    }

    /** Where whoever asked for this section arrives: the nearest bit of bare floor to where they were. */
    private static void spawn(Ctx c, int[][] id, int main, int sx, int sz) {
        if (sx <= 0) return;
        double best = 1e18;
        for (int x = 2; x < TILE - 2; x++)
            for (int z = 2; z < TILE - 2; z++) {
                double d = Math.hypot(x - sx, z - sz);
                if (d >= best || id[x][z] != main || c.L.floorMat[x][z] != 0) continue;
                boolean ok = true;
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) ok &= c.open(x + i, z + j);
                if (!ok) continue;
                best = d;
                c.L.arrive = new int[]{x, z};
            }
    }

    // ------------------------------------------------------------------ odds and ends

    /** A patch of the open space's floor, half a block to a block and a half up or down, in steps of half a block all round it ({x0, z0, x1, z1, half-blocks, how deep each step is, 1 if the ceiling goes up with it}). */
    private static void step(Ctx c, int[] p) {
        Layout L = c.L;
        for (int x = p[0]; x <= p[2]; x++)
            for (int z = p[1]; z <= p[3]; z++) {
                int in = Math.min(Math.min(x - p[0], p[2] - x), Math.min(z - p[1], p[3] - z)), h = Math.min(Math.abs(p[4]), in / p[5] + 1) * Integer.signum(p[4]);
                if (L.airTop[x][z] == 0) h &= ~1;                              // (a wall stands on a whole block, the lower one)
                int up = Math.floorDiv(h + 1, 2), keep = p[6] == 1 && h == p[4] ? 0 : up;
                if (L.airTop[x][z] == L.ceil[x][z]) L.airTop[x][z] -= keep;
                L.ceil[x][z] -= keep;
                L.rise[x][z] = h;
                if ((h & 1) != 0) { final int fx = x, fz = z; L.extras.removeIf(e -> e[0] == fx && e[2] == fz && e[1] >= 1); }
            }
    }

    /** Whether a floor of a section is one of those that might have a torn wall. (Whether there's room for one, only its plan knows.) */
    public static boolean mayTear(long seed, int tx, int tz, int k) {
        return new Random(L0Tower.hash(seed, tx, tz, 900 + k) ^ 0x7EA4_0F11L).nextInt(Math.max(1, BackroomsGenerator.CRAWL_RARITY)) == 0;
    }

    /** Now and then a wall that's been torn open, into the Fisher Mill: one of the rooms isn't there (or, where it's all open, there's a block of wall), and what's behind the wall is a {@link net.lal.backrooms.fisher_mill.TornWay}. */
    private static void tear(Ctx c, L0Style.Section s, List<int[]> gates, int rooms, int spawnX, int spawnZ) {
        Random r = new Random(c.salt ^ 0x7EA4_0F11L);
        if (r.nextInt(Math.max(1, BackroomsGenerator.CRAWL_RARITY)) != 0) return;       // (and in mayTear)
        int W = net.lal.backrooms.fisher_mill.TornWay.WIDE, D = net.lal.backrooms.fisher_mill.TornWay.DEEP;
        Zone best = null;
        int bx = 0, bz = 0;
        for (Zone z : c.zones) {
            if (z.id >= rooms || z.scale != 0 || z.shop || z.w() + 1 < W || claimed(c, z) || best != null && (long) z.w() * z.d() >= (long) best.w() * best.d()) continue;
            if (z.x0 <= 1 || z.z0 <= 6 || z.x1 >= TILE - 2 || z.z1 >= TILE - 2 || spawnX >= z.x0 - 6 && spawnX <= z.x1 + 6 && spawnZ >= z.z0 - 6 && spawnZ <= z.z1 + 6) continue;
            for (int t = 0; t < 12; t++) {
                int ox = z.x0 + 1 + r.nextInt(z.x1 - z.x0 + 2 - W);
                Zone y = null;
                boolean none = true;
                for (Zone o : c.zones) if (o != z && o.x0 <= ox + 5 && o.x1 >= ox - 3 && o.z0 <= z.z0 - 1 && o.z1 >= z.z0 - 7) { none = false; if (o.x0 <= ox - 3 && o.x1 >= ox + 5 && o.z1 == z.z0 - 1 && o.z0 <= z.z0 - 7 && o.scale == 0 && o.id < rooms) y = o; }
                int oz = none ? z.z0 : z.z0 - 1;
                if (y == null && !none || oz + D - 1 > z.z1) continue;
                boolean clear = true;
                for (int[] m : c.claims) if (m[0] <= ox + 6 && m[2] >= ox - 4 && m[1] <= oz && m[3] >= oz - 8) clear = false;
                if (!clear) continue;
                best = z; bx = ox; bz = oz;
                break;
            }
        }
        if (best == null || (long) best.w() * best.d() > 1100) for (int t = 0; t < 300; t++) {
            int x = 8 + r.nextInt(TILE - 40), z = 14 + r.nextInt(TILE - 50);
            if (!vacant(c, s, x, z, W + 1, D + 1) || spawnX >= x - 8 && spawnX <= x + W + 8 && spawnZ >= z - 10 && spawnZ <= z + D + 8) continue;
            c.zones.add(best = new Zone(c.zones.size(), x, z, x + W, z + D));
            bx = x + 1; bz = z;
            break;
        }
        if (best == null) return;
        best.shop = best.torn = true;
        c.L.tear = new int[]{bx, bz};
        c.claims.add(new int[]{bx - 2, bz - 5, bx + 4, bz - 1});
    }

    private static void torn(Ctx c) {
        for (Zone z : c.zones) if (z.torn) {
            z.variant = "torn_wall";
            z.height = 4;
            for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) { c.L.ceil[x][q] = 4; c.L.airTop[x][q] = 0; c.L.light[x][q] = 0; c.fixed[x][q] = true; }
        }
        for (int x = c.L.tear[0] - 1; x <= c.L.tear[0] + 3; x++) for (int q = c.L.tear[1] - 4; q < c.L.tear[1]; q++) {
            int o = c.owner[x][q], fx = x, fq = q;
            if (o < 0) continue;
            c.open(x, q, Math.max(c.L.ceil[x][q], 3));
            c.L.extras.removeIf(e -> e[0] == fx && e[2] == fq && e[1] >= 0);
            c.blocked[x][q] = false;
        }
        for (int x = c.L.tear[0] - 4; x <= c.L.tear[0] + 6; x++) for (int q = c.L.tear[1] - 8; q < c.L.tear[1]; q++)          // (a wall cut off by the clear floor can leave a post)
            if (c.in(x, q) && c.owner[x][q] >= 0 && c.zones.get(c.owner[x][q]).kind == Kind.OPEN && c.L.airTop[x][q] == 0 && !c.fixed[x][q] && c.L.airTop[x - 1][q] > 0 && c.L.airTop[x + 1][q] > 0 && c.L.airTop[x][q - 1] > 0 && c.L.airTop[x][q + 1] > 0) c.open(x, q, 4);
    }

    /** The shop's ground: solid, its ways in through its own wall and the wall round it, and a clear bit of floor outside each. */
    private static void keep(Ctx c, net.lal.backrooms.shop.EndShop.Shop s) {
        Zone z = null;
        for (Zone o : c.zones) if (o.shop) z = o;
        z.variant = net.lal.backrooms.shop.EndShop.NAME;
        z.height = net.lal.backrooms.shop.EndShop.H;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            c.L.ceil[x][q] = net.lal.backrooms.shop.EndShop.H;
            c.L.airTop[x][q] = 0;
            c.fixed[x][q] = true;
        }
        for (int[] w : s.ways()) {
            int wide = w[3], from = wide == 2 ? 0 : -1, high = wide == 2 ? 2 : 3;
            for (int k = -2; k < wide + 2; k++) for (int out = 0; out <= 5; out++) {
                int along = from + k, u = w[2] == 0 ? w[0] + along : w[2] == 1 ? w[0] + out : -out, v = w[2] == 0 ? -out : w[1] + along;
                int x = s.x(u, v), q = s.z(u, v);
                if (!c.in(x, q)) continue;
                boolean way = k >= 0 && k < wide;
                if (out == 0) { if (way) c.L.airTop[x][q] = high; continue; }
                if (out == 1) { if (way) { c.L.airTop[x][q] = Math.min(3, c.L.ceil[x][q]); c.L.light[x][q] = 0; } continue; }
                int o = c.owner[x][q];
                if (o < 0) continue;
                Zone y = c.zones.get(o);
                if (x == y.x0 || q == y.z0 || x == y.x1 || q == y.z1) continue;
                c.open(x, q, y.height);
                c.L.extras.removeIf(e -> e[0] == x && e[2] == q && e[1] >= 0);
                c.blocked[x][q] = false;
            }
        }
    }
}
