package net.lal.backrooms.level94;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Where everything in Motion is [ANSWER 27 Dec: "A big town, then hills"]: one town round the square with the fountain, with ring roads,
 * streets, dead ends and a round hill in every gap between them with a house on top; past it, more round hills for ever, with roads winding between them, a lone house or a
 * water tower on some, and now and then something that makes no sense. All of it follows from the world's seed and the position alone, so
 * any chunk can work out its own piece.
 */
public final class MotionPlan {
    /** You stand at this height on the roads and the square. */
    public static final int GROUND = 64;
    /** Half the width of a road, and of the road and its kerbs. */
    public static final double ROAD = 3.5, KERB = 4.9;
    /** The fountain square: half its paved length and width; the road round it runs just outside. */
    public static final int SQ_X = 18, SQ_Z = 14;
    /** The town's edge. The hills beyond are laid out in cells this wide. */
    public static final int TOWN = 300, CELL = 112;
    /** The big roads that go on for ever, this far apart. */
    public static final int GRID = 336;
    public static final int RING1 = 92, RING2 = 170, RING3 = 250;
    /** The castle's glass mountain: its middle, how wide it is at the bottom and on top, and how high. */
    public static final int CASTLE_X = 0, CASTLE_Z = -206, CONE_R = 82, CONE_TOP_R = 30, CONE_H = 48;
    /** The terraced pit down to the Dreamworld. */
    public static final int PIT_X = 424, PIT_Z = 152, PIT_R = 46, PIT_TUBE = 5;
    public static final BlockPos SPAWN = new BlockPos(0, GROUND, 9), DOOR = new BlockPos(0, GROUND, 12), FOUNTAIN = new BlockPos(0, GROUND, 0);

    public enum Kind { HOUSE, COTTAGE, SHOP, TOWER, TREE, BEDROOM, LONE_WALL, PARKED, CELLAR, POND, NONE }

    /** A house, or anything else that has a place of its own. {@code y} is where you stand outside it; {@code face} is where its front looks. */
    public record Spot(Kind kind, int x, int z, int y, Direction face, long seed, boolean hill) {}
    /** A round hill. */
    public record Hill(double x, double z, double r, double h) {}
    /** A dirt path from one place to another. */
    public record Path(double x0, double z0, double x1, double z1) {}
    /** Something small beside a road: 0 street lamp, 1 siren pole, 2 no outlet sign, 3 stop sign, 4 curve sign, 5 car, 6 milk van, 7 tree. */
    public record Thing(int kind, int x, int z, Direction face, long seed) {}

    private static final Map<Long, MotionPlan> PLANS = new ConcurrentHashMap<>();

    public static MotionPlan of(long worldSeed) { return PLANS.computeIfAbsent(worldSeed, MotionPlan::new); }

    public static MotionPlan of(ServerLevel L) { return of(L.getSeed()); }

    public final long seed;
    /** The town's. */
    public final List<Spot> spots = new ArrayList<>();
    public final List<Hill> hills = new ArrayList<>();
    public final List<Path> paths = new ArrayList<>();
    public final List<Thing> things = new ArrayList<>();
    private final Map<Long, Cell> cells = new ConcurrentHashMap<>();

    private MotionPlan(long worldSeed) {
        seed = worldSeed ^ 0x94L;
        town();
    }

    // ------------------------------------------------------------------ chance

    static long hash(long s, long a, long b, long salt) {
        long h = s * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    public double unit(long a, long b, long salt) { return (hash(seed, a, b, salt) >>> 11) * 0x1.0p-53; }

    static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ roads

    /** The streets inside the town that aren't rings: from (angle, radius) to radius, straight out from the middle. The last ones end in a turning circle. */
    private static final double[][] SPOKES = {{45, RING1, RING2}, {135, RING1, RING2}, {62, RING2, RING3}, {118, RING2, RING3}, {20, RING2, RING3}, {158, RING2, RING3},
            {-22, RING1, 146}, {202, RING1, 146}, {-14, RING2, 226}, {194, RING2, 226}, {40, RING3, 306}, {135, RING3, 304}};
    /** Where the outer ring stops, short of the castle: degrees, east side and west side (0 is east, 90 south). */
    private static final double RING2_FROM = -32, RING2_TO = 212, RING3_FROM = 2, RING3_TO = 178;
    public record Circle(double x, double z, double dx, double dz) {}
    /** The turning circles at the ends of roads that go nowhere, and the way out of each. */
    public static final List<Circle> ENDS = new ArrayList<>();
    private static final double[][] LINES = new double[SPOKES.length + 1][];
    static {
        for (int i = 0; i < SPOKES.length; i++) {
            double a = Math.toRadians(SPOKES[i][0]), c = Math.cos(a), s = Math.sin(a);
            LINES[i] = new double[]{c * SPOKES[i][1], s * SPOKES[i][1], c * SPOKES[i][2], s * SPOKES[i][2]};
            if (SPOKES[i][2] != RING2 && SPOKES[i][2] != RING3) ENDS.add(new Circle(c * SPOKES[i][2], s * SPOKES[i][2], -c, -s));
        }
        for (double d : new double[]{RING2_FROM, RING2_TO}) {
            double a = Math.toRadians(d), t = d == RING2_FROM ? 1 : -1;
            ENDS.add(new Circle(Math.cos(a) * RING2, Math.sin(a) * RING2, -Math.sin(a) * t, Math.cos(a) * t));
        }
        LINES[SPOKES.length] = new double[]{0, -SQ_Z - 5, 0, CASTLE_Z + CONE_R + 1};          // north, to the foot of the castle's mountain
    }

    private static double segment(double x, double z, double[] s) { return segment(x, z, s[0], s[1], s[2], s[3]); }

    static double segment(double x, double z, double x0, double z0, double x1, double z1) {
        double dx = x1 - x0, dz = z1 - z0, t = ((x - x0) * dx + (z - z0) * dz) / Math.max(1e-6, dx * dx + dz * dz);
        t = Math.max(0, Math.min(1, t));
        return Math.hypot(x - x0 - t * dx, z - z0 - t * dz);
    }

    /** The middle of the endless road that crosses the hills north to south (number {@code i}), at z. They run straight near the town. */
    private double across(int i, double z) {
        double far = smooth((Math.abs(z) - 40) / 120), k = seed % 97 * .1 + i * 2.1;
        return i * GRID + (i == 0 ? far : 1) * (24 * Math.sin(z / 71 + k) - 24 * (i == 0 ? Math.sin(k) : 0) + 9 * Math.sin(z / 29 + k * 1.7)) * (i == 0 && z < 0 && z > -200 ? 0 : 1);
    }

    private double along(int j, double x) {
        double far = smooth((Math.abs(x) - 40) / 120), k = seed % 89 * .1 + j * 1.7;
        return j * GRID + (j == 0 ? far : 1) * (24 * Math.sin(x / 67 + k) - 24 * (j == 0 ? Math.sin(k) : 0) + 9 * Math.sin(x / 31 + k * 1.3));
    }

    private static boolean castleSide(double x, double z) { return Math.hypot(x - CASTLE_X, z - CASTLE_Z) < CONE_R + 14; }

    /** How far this is from the middle of the nearest road (well over a hundred if there's none near). */
    public double road(double x, double z) {
        double best = 999;
        // the road round the square
        double qx = Math.abs(x), qz = Math.abs(z), hx = SQ_X + 5, hz = SQ_Z + 5;
        if (qx < 60 && qz < 60) best = qx <= hx && qz <= hz ? Math.min(hx - qx, hz - qz) : Math.hypot(Math.max(0, qx - hx), Math.max(0, qz - hz));
        double rr = Math.hypot(x, z);
        if (rr < TOWN + 40) {
            best = Math.min(best, Math.abs(rr - RING1));
            if (rr > 100) {
                double a = Math.toDegrees(Math.atan2(z, x));
                if (a < -90) a += 360;
                if (a >= RING2_FROM && a <= RING2_TO) best = Math.min(best, Math.abs(rr - RING2));
                if (a >= RING3_FROM && a <= RING3_TO) best = Math.min(best, Math.abs(rr - RING3));
            }
            for (double[] l : LINES) best = Math.min(best, segment(x, z, l));
            for (Circle c : ENDS) best = Math.min(best, Math.max(0, Math.hypot(x - c.x, z - c.z) - 6));
        }
        // the endless ones
        for (int i = (int) Math.floor(x / GRID); i <= (int) Math.floor(x / GRID) + 1; i++) {
            if (i == 0 && z > along(-1, x) && z < SQ_Z + 5) continue;                      // (the square's in the way, and the castle)
            double m = across(i, z), slope = across(i, z + 1) - across(i, z - 1);
            best = Math.min(best, Math.abs(x - m) / Math.sqrt(1 + slope * slope / 4));
        }
        for (int j = (int) Math.floor(z / GRID); j <= (int) Math.floor(z / GRID) + 1; j++) {
            if (j == 0 && Math.abs(x) < SQ_X + 5) continue;
            double m = along(j, x), slope = along(j, x + 1) - along(j, x - 1);
            best = Math.min(best, Math.abs(z - m) / Math.sqrt(1 + slope * slope / 4));
        }
        return best;
    }

    /** The way to the nearest road from here (a cardinal one), and how far; null if there's none within {@code max}. */
    private double[] toRoad(double x, double z, double max) {
        double[] best = null;
        for (int k = 0; k < 32; k++) {
            double a = Math.PI * 2 * k / 32, c = Math.cos(a), s = Math.sin(a);
            for (double d = 0; d < (best == null ? max : best[0]); ) {
                double r = road(x + c * d, z + s * d);
                if (r < KERB) { best = new double[]{d, c, s}; break; }
                d += Math.max(.6, r - KERB);
            }
        }
        return best;
    }

    /**
     * The path from the nearest road up to here, added to {@code out}, and which way the front should look; null if there's no road near.
     * A house's path comes in at its gate, in the middle of the front fence, whichever side of it that makes the shortest.
     */
    private Direction way(double x, double z, boolean house, double max, List<Path> out) {
        if (!house) {
            double[] to = toRoad(x, z, max);
            if (to == null) return null;
            Path p = new Path(x, z, x + to[1] * to[0], z + to[2] * to[0]);
            if (!throughYard(p, x, z)) out.add(p);
            return cardinal(to[1], to[2]);
        }
        Direction best = null;
        double[] way = null;
        for (Direction f : Direction.Plane.HORIZONTAL) {
            double[] to = toRoad(x + f.getStepX() * (YARD_D + 1.0), z + f.getStepZ() * (YARD_D + 1.0), max);
            if (to == null || to[1] * f.getStepX() + to[2] * f.getStepZ() < .1 || way != null && to[0] >= way[0]) continue;
            double sx = x + f.getStepX() * (YARD_D + 1.0), sz = z + f.getStepZ() * (YARD_D + 1.0);
            if (throughYard(new Path(sx, sz, sx + to[1] * to[0], sz + to[2] * to[0]), x, z)) continue;
            way = to;
            best = f;
        }
        if (best == null) return null;
        double gx = x + best.getStepX() * (YARD_D + 1.0), gz = z + best.getStepZ() * (YARD_D + 1.0);
        out.add(new Path(x + best.getStepX() * 8.0, z + best.getStepZ() * 8.0, gx, gz));
        out.add(new Path(gx, gz, gx + way[1] * way[0], gz + way[2] * way[0]));
        return best;
    }

    /** Would this path from (x, z) cross the top of somebody else's hill in the town? */
    private boolean throughYard(Path p, double x, double z) {
        for (Hill h : hills) if (Math.hypot(h.x - x, h.z - z) > 3 && segment(h.x, h.z, p.x0, p.z0, p.x1, p.z1) < 19) return true;
        return false;
    }

    static Direction cardinal(double dx, double dz) {
        return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // ------------------------------------------------------------------ the town

    /** Half of what a yard takes up, across the front and front to back. */
    public static final int YARD_W = 9, YARD_D = 11;
    /** The smallest and the widest hill in the town, and how flat the ground may be under a house anywhere: they only stand on hills [BRIEF 27 Dec]. */
    private static final double HILL_MIN = 22, HILL_MAX = 34, HOUSE_HIGH = 7;
    /** The most a path climbs in one block: you can always walk (and jump) up it. */
    private static final double STEEP = .92;

    private static int halfX(Spot s) { return s.kind == Kind.SHOP ? 7 : s.face.getAxis() == Direction.Axis.Z ? YARD_W : YARD_D; }

    private static int halfZ(Spot s) { return s.kind == Kind.SHOP ? 7 : s.face.getAxis() == Direction.Axis.Z ? YARD_D : YARD_W; }

    /** Round hills in every block between the streets, the widest first, as many as fit. */
    private void hills() {
        List<double[]> at = new ArrayList<>();
        for (int x = -TOWN; x <= TOWN; x += 3)
            for (int z = -TOWN; z <= TOWN; z += 3) {
                if (Math.hypot(x, z) > TOWN - 6) continue;
                double r = Math.min(HILL_MAX, road(x, z) - 5);
                r = Math.min(r, Math.hypot(x - CASTLE_X, z - CASTLE_Z) - CONE_R - 8);
                r = Math.min(r, Math.max(Math.abs(x) - SQ_X - 34, Math.abs(z) - SQ_Z - 32) + 4);   // (the shops' ground is flat)
                if (r >= HILL_MIN) at.add(new double[]{x, z, r, Math.round(r) + unit(x, z, 60)});
            }
        at.sort((a, b) -> Double.compare(b[3], a[3]));
        for (double[] c : at) {
            boolean ok = true;
            for (Hill h : hills) if (Math.hypot(h.x - c[0], h.z - c[1]) < (h.r + c[2]) * .86) { ok = false; break; }
            if (ok) hills.add(new Hill(c[0], c[1], c[2], Math.min(Math.min(c[2] * .54, (c[2] - YARD_D - 1) * STEEP + 1), 13 + unit((long) c[0], (long) c[1], 63) * 6)));
        }
    }

    private void town() {
        // the shops on the square: four on the north side, four on the south
        int n = 0;
        for (int x : new int[]{-31, -17, 17, 31}) {
            spots.add(new Spot(Kind.SHOP, x, -SQ_Z - 5 - 16, GROUND, Direction.SOUTH, n++, false));
            spots.add(new Spot(Kind.SHOP, x, SQ_Z + 5 + 16, GROUND, Direction.NORTH, n++, false));
        }
        // a house on top of each round hill, but for a few with a water tower, a tree or nothing at all
        hills();
        for (int k = 0; k < hills.size(); k++) {
            Hill h = hills.get(k);
            int x = (int) Math.round(h.x), z = (int) Math.round(h.z);
            double u = unit(x, z, 65), high = land(x, z, hills, road(x, z));
            Kind kind = k % 13 == 4 ? Kind.TOWER : u < .06 ? Kind.TREE : u < .12 ? Kind.NONE : u < .78 ? Kind.HOUSE : Kind.COTTAGE;
            if ((kind == Kind.HOUSE || kind == Kind.COTTAGE) && high < HOUSE_HIGH) kind = Kind.TREE;
            if (kind == Kind.NONE) continue;
            List<Path> way = new ArrayList<>();
            Direction face = way(x, z, kind == Kind.HOUSE || kind == Kind.COTTAGE, 90, way);
            spots.add(new Spot(kind, x, z, GROUND + (int) Math.round(high) - 1, face == null ? Direction.SOUTH : face, hash(seed, x, z, 64), true));
            paths.addAll(way);
        }
        roadside();
    }

    private boolean free(double x, double z, double m) {
        for (Spot o : spots) if (!o.hill && Math.abs(o.x - x) < halfX(o) + m && Math.abs(o.z - z) < halfZ(o) + m) return false;
        for (Path p : paths) if (segment(x, z, p.x0, p.z0, p.x1, p.z1) < 2.5 + m) return false;
        return true;
    }

    /** Lamps, siren poles, signs, parked cars, and trees where there's nothing else. */
    private void roadside() {
        List<double[]> walk = new ArrayList<>();                                            // a point on the road, the way along it
        for (double d = 0; d < 360; d += Math.toDegrees(1.0 / RING1)) walk.add(ringAt(RING1, d));
        for (double d = RING2_FROM; d < RING2_TO; d += Math.toDegrees(1.0 / RING2)) walk.add(ringAt(RING2, d));
        for (double d = RING3_FROM; d < RING3_TO; d += Math.toDegrees(1.0 / RING3)) walk.add(ringAt(RING3, d));
        for (double[] l : LINES) line(walk, l[0], l[1], l[2], l[3]);
        for (int s = -1; s <= 1; s += 2) line(walk, s * (SQ_X + 5), 0, s * TOWN, 0);
        line(walk, 0, SQ_Z + 5, 0, TOWN);
        int n = 0;
        for (double[] w : walk) {
            n++;
            int side = (n / 23 & 1) == 0 ? 1 : -1;
            double x = w[0] - w[3] * side * 5.8, z = w[1] + w[2] * side * 5.8;
            if (n % 23 == 0 && road(x, z) > KERB + .6 && free(x, z, 0)) things.add(new Thing(n % 161 == 0 ? 1 : 0, (int) Math.floor(x), (int) Math.floor(z), cardinal(w[3] * side, -w[2] * side), n));
            // a car at the kerb, where the road runs straight along an axis
            if (n % 31 == 12 && (Math.abs(w[2]) > .97 || Math.abs(w[3]) > .97) && unit(n, 0, 70) < .5) {
                int s = unit(n, 0, 71) < .5 ? 1 : -1;
                double cx = w[0] - w[3] * s * 2.3, cz = w[1] + w[2] * s * 2.3;
                if (road(cx, cz) < 2.7 && Math.hypot(w[0], w[1]) > 45) things.add(new Thing(unit(n, 0, 72) < .16 ? 6 : 5, (int) Math.floor(cx), (int) Math.floor(cz), cardinal(w[2] * s, w[3] * s), hash(seed, n, 0, 73)));
            }
        }
        for (Circle c : ENDS) {                                                            // "no outlet", at the way in to every dead end
            double x = c.x + c.dx * 24 - c.dz * 6, z = c.z + c.dz * 24 + c.dx * 6;
            if (road(x, z) > KERB + .4) things.add(new Thing(2, (int) Math.floor(x), (int) Math.floor(z), cardinal(c.dx, c.dz), 0));
        }
        for (double d : new double[]{0, 90, 180, 45, 135})                                  // stop signs where streets meet the outer ring
            for (int r : new int[]{RING1, RING2}) {
                double a = Math.toRadians(d), c = Math.cos(a), s = Math.sin(a), x = c * (r - 7) - s * 6, z = s * (r - 7) + c * 6;
                if (road(x, z) > KERB + .3) things.add(new Thing(3, (int) Math.floor(x), (int) Math.floor(z), cardinal(-c, -s), 0));
            }
        for (int i = 0; i < 640; i++) {
            double a = unit(i, 0, 74) * Math.PI * 2, r = 40 + Math.sqrt(unit(i, 1, 74)) * (TOWN - 44), x = Math.cos(a) * r, z = Math.sin(a) * r;
            if (road(x, z) < KERB + 5 || castleSide(x, z) || !free(x, z, 3) || Math.hypot(x - PIT_X, z - PIT_Z) < PIT_R + 8) continue;
            boolean top = false;
            for (Hill h : hills) top |= Math.hypot(h.x - x, h.z - z) < h.r * .75;
            boolean near = false;
            for (Thing t : things) near |= t.kind == 7 && Math.hypot(t.x - x, t.z - z) < 9;
            if (!top && !near) things.add(new Thing(7, (int) Math.floor(x), (int) Math.floor(z), Direction.NORTH, hash(seed, i, 2, 74)));
        }
    }

    private static double[] ringAt(double r, double deg) {
        double a = Math.toRadians(deg);
        return new double[]{Math.cos(a) * r, Math.sin(a) * r, -Math.sin(a), Math.cos(a)};
    }

    private static void line(List<double[]> out, double x0, double z0, double x1, double z1) {
        double len = Math.hypot(x1 - x0, z1 - z0);
        for (double d = 14; d < len; d++) out.add(new double[]{x0 + (x1 - x0) * d / len, z0 + (z1 - z0) * d / len, (x1 - x0) / len, (z1 - z0) / len});
    }

    // ------------------------------------------------------------------ the hills past the town

    /** One cell of the hills: its hill, what's on it, and the path up to that. */
    public record Cell(Hill hill, Spot spot, List<Path> paths, List<Thing> things) {}

    public Cell cell(int i, int j) { return cells.computeIfAbsent((long) i << 32 | j & 0xffffffffL, k -> plan(i, j)); }

    /** How many of the hundred: a lone house, a cottage, a water tower, a tree, a bedroom with no house, a wall by itself, parked cars, a cellar, a pond. [DEFAULT] */
    private static final int[] ODDS = {17, 6, 9, 14, 3, 3, 3, 4, 7};
    private static final Kind[] ODD_KINDS = {Kind.HOUSE, Kind.COTTAGE, Kind.TOWER, Kind.TREE, Kind.BEDROOM, Kind.LONE_WALL, Kind.PARKED, Kind.CELLAR, Kind.POND};

    /** The round hill in a cell, if there's room for one. */
    private Hill hillAt(int i, int j) {
        double x = (i + .5) * CELL + (unit(i, j, 1) - .5) * 62, z = (j + .5) * CELL + (unit(i, j, 2) - .5) * 62;
        double r = 58 + unit(i, j, 3) * 26;
        if (Math.hypot(x, z) < TOWN + 130) for (Hill o : hills) r = Math.min(r, Math.hypot(o.x - x, o.z - z) - o.r * .9);   // clear of the town's own hills
        if (r < 34 || Math.hypot(x, z) < TOWN + r * .55 || Math.hypot(x - CASTLE_X, z - CASTLE_Z) < CONE_R + r * .8 || Math.hypot(x - PIT_X, z - PIT_Z) < PIT_R + 40) return null;
        return new Hill(x, z, r, Math.min(r * .6, 20 + unit(i, j, 4) * 24));
    }

    /** Is this the top of a hill, and not a dip between higher ones? */
    private boolean onTop(int i, int j, Hill own) {
        List<Hill> all = new ArrayList<>(hills);
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) { Hill h = hillAt(i + a, j + b); if (h != null) all.add(h); }
        double here = land(own.x, own.z, all, road(own.x, own.z)), round = 0;
        for (int k = 0; k < 24; k++) {
            double x = own.x + Math.cos(k * Math.PI / 12) * 28, z = own.z + Math.sin(k * Math.PI / 12) * 28;
            round += land(x, z, all, road(x, z)) / 24;
        }
        return here - round >= 5.2;
    }

    private Cell plan(int i, int j) {
        Hill hill = hillAt(i, j);
        if (hill == null) return new Cell(null, null, List.of(), List.of());
        double x = hill.x, z = hill.z;
        int u = (int) (unit(i, j, 5) * 100);
        Kind kind = Kind.NONE;
        for (int k = 0; k < ODDS.length; k++) {
            if (u < ODDS[k]) { kind = ODD_KINDS[k]; break; }
            u -= ODDS[k];
        }
        List<Thing> things = new ArrayList<>();
        Spot spot = null;
        List<Path> path = new ArrayList<>();
        int sx = (int) Math.round(x), sz = (int) Math.round(z);
        double rd = road(x, z);
        if (kind == Kind.POND || kind == Kind.PARKED) {                                     // down on the flat: no hill here
            if (rd < 26) kind = Kind.NONE;
            else {
                hill = null;
                spot = new Spot(kind, sx, sz, GROUND, Direction.from2DDataValue((int) (unit(i, j, 6) * 4)), hash(seed, i, j, 7), false);
            }
        }
        if (hill != null && kind != Kind.NONE) {
            double top = shape(x, z, hill) * cut(rd);
            if ((kind == Kind.HOUSE || kind == Kind.COTTAGE) && !onTop(i, j, hill)) kind = Kind.TREE;
            if (rd < 24 || top < ((kind == Kind.HOUSE || kind == Kind.COTTAGE) ? HOUSE_HIGH : 5)) kind = Kind.NONE;
            else {
                Direction f = way(sx, sz, kind == Kind.HOUSE || kind == Kind.COTTAGE, 190, path);
                if (f == null) f = Direction.from2DDataValue((int) (unit(i, j, 6) * 4));
                spot = new Spot(kind, sx, sz, GROUND + (int) Math.round(top) - 1, f, hash(seed, i, j, 7), true);
                if (kind == Kind.TREE || kind == Kind.LONE_WALL || unit(i, j, 8) >= .85) path.clear();
            }
        }
        for (int k = 0; k < 3; k++) {                                                        // now and then a tree on the slopes
            double a = unit(i, j, 20 + k) * 6.283, d = 26 + unit(i, j, 30 + k) * 30, tx = x + Math.cos(a) * d, tz = z + Math.sin(a) * d;
            if (unit(i, j, 40 + k) < .3 && road(tx, tz) > 12 && path.stream().allMatch(p -> segment(tx, tz, p.x0, p.z0, p.x1, p.z1) > 6))
                things.add(new Thing(7, (int) Math.floor(tx), (int) Math.floor(tz), Direction.NORTH, hash(seed, i, j, 50 + k)));
        }
        if (unit(i, j, 9) < .35)                                                             // and signs along the roads
            for (int t = 0; t < 40; t++) {
                double tx = i * CELL + unit(i, j, 100 + t) * CELL, tz = j * CELL + unit(i, j, 200 + t) * CELL, q = road(tx, tz);
                if (q < KERB + .8 || q > KERB + 2.2) continue;
                things.add(new Thing(unit(i, j, 10) < .3 ? 1 : unit(i, j, 10) < .5 ? 5 : 4, (int) Math.floor(tx), (int) Math.floor(tz), cardinal(unit(i, j, 11) - .5, unit(i, j, 12) - .5), hash(seed, i, j, 13)));
                break;
            }
        return new Cell(hill, spot, path, things);
    }

    // ------------------------------------------------------------------ how high the ground is

    private static double shape(double x, double z, Hill h) {
        double q = Math.hypot(x - h.x, z - h.z) / h.r;
        if (q >= 1) return 0;
        double s = 1 - q * q;
        return h.h * s * (.72 + .28 * s);
    }

    private static double cut(double road) { return smooth((road - KERB - 1.2) / 30); }

    private double swell(double x, double z) {
        return 3.2 + 1.7 * Math.sin(x * .031 + seed % 7) * Math.cos(z * .027 + seed % 5) + 1.3 * Math.sin((x + z) * .017 + seed % 3);
    }

    /** How high the land is with only the hills on it. */
    private double land(double x, double z, List<Hill> hills, double rd) {
        double town = smooth((Math.hypot(x, z) - 60) / (TOWN - 60.0)), h = swell(x, z) * (.45 + .55 * town), sum = 0;
        for (Hill k : hills) {
            double s = shape(x, z, k);
            sum += s * s * s;                                                               // run into one another softly
        }
        return Math.max(h, Math.cbrt(sum + h * h * h)) * cut(rd);
    }

    /** How high each path is, a block at a time from its upper end. */
    private final Map<Path, double[]> climbs = new ConcurrentHashMap<>();

    /** How high a path is beside (x, z). It follows the land, but never climbs more than {@link #STEEP}: it cuts into the hill, or is banked up. */
    private double climb(Path p, double x, double z) {
        double dx = p.x1 - p.x0, dz = p.z1 - p.z0, len = Math.max(1e-6, Math.hypot(dx, dz));
        double[] y = climbs.get(p);
        if (y == null) {
            Near n = new Near((int) Math.floor(Math.min(p.x0, p.x1)) - 1, (int) Math.floor(Math.min(p.z0, p.z1)) - 1, (int) Math.ceil(Math.max(p.x0, p.x1)) + 1, (int) Math.ceil(Math.max(p.z0, p.z1)) + 1);
            y = new double[(int) Math.ceil(len) + 1];
            for (int i = 0; i < y.length; i++) y[i] = n.bare(p.x0 + dx * Math.min(1, i / len), p.z0 + dz * Math.min(1, i / len));
            double top = y[0];
            for (int i = 1; i < y.length; i++) y[i] = Math.min(y[i], y[i - 1] + STEEP);
            for (int i = y.length - 2; i >= 0; i--) y[i] = Math.min(y[i], y[i + 1] + STEEP);
            for (int i = 0; i < y.length; i++) y[i] = Math.max(y[i], top - i * STEEP);
            climbs.put(p, y);
        }
        double t = Math.max(0, Math.min(len, ((x - p.x0) * dx + (z - p.z0) * dz) / len));
        int i = Math.min(y.length - 1, (int) t), j = Math.min(y.length - 1, i + 1);
        return y[i] + (y[j] - y[i]) * (t - i);
    }

    /** What's near a chunk, gathered once, for everything the chunk asks. */
    public final class Near {
        public final List<Hill> hills = new ArrayList<>();
        public final List<Spot> spots = new ArrayList<>();
        public final List<Path> paths = new ArrayList<>();
        public final List<Thing> things = new ArrayList<>();

        /** Everything that could reach into the square from (x0, z0) to (x1, z1). */
        Near(int x0, int z0, int x1, int z1) {
            double mx = (x0 + x1) / 2.0, mz = (z0 + z1) / 2.0, half = Math.hypot(x1 - x0, z1 - z0) / 2;
            for (Hill h : MotionPlan.this.hills) if (Math.hypot(h.x - mx, h.z - mz) < h.r + half) hills.add(h);
            for (Spot s : MotionPlan.this.spots) if (Math.hypot(s.x - mx, s.z - mz) < 42 + half) spots.add(s);
            for (Path p : MotionPlan.this.paths) if (segment(mx, mz, p.x0, p.z0, p.x1, p.z1) < 9 + half) paths.add(p);
            for (Thing t : MotionPlan.this.things) if (Math.hypot(t.x - mx, t.z - mz) < 12 + half) things.add(t);
            int ci = Math.floorDiv((int) mx, CELL), cj = Math.floorDiv((int) mz, CELL);
            int n = 1 + (int) Math.ceil((half + 90) / CELL);
            for (int i = ci - n; i <= ci + n; i++)
                for (int j = cj - n; j <= cj + n; j++) {
                    Cell c = cell(i, j);
                    if (c.hill != null && Math.hypot(c.hill.x - mx, c.hill.z - mz) < c.hill.r + half) hills.add(c.hill);
                    if (c.spot != null && Math.hypot(c.spot.x - mx, c.spot.z - mz) < 42 + half) spots.add(c.spot);
                    for (Path p : c.paths) if (segment(mx, mz, p.x0, p.z0, p.x1, p.z1) < 9 + half) paths.add(p);
                    for (Thing t : c.things) if (Math.hypot(t.x - mx, t.z - mz) < 12 + half) things.add(t);
                }
        }

        /** Where you'd stand here, to the eighth of a block. (Not the glass mountain: the land under it.) */
        public double height(double x, double z) {
            double h = bare(x, z);
            List<double[]> on = null;                                                       // the paths here: how much of each, and how high it is
            for (Path p : paths) {
                double d = segment(x, z, p.x0, p.z0, p.x1, p.z1);
                if (d >= 6) continue;
                if (on == null) on = new ArrayList<>(2);
                on.add(new double[]{1 - smooth((d - 1.9) / 4.1), climb(p, x, z)});
            }
            if (on != null) {
                double keep = 1;
                for (Spot s : spots) if (s.kind == Kind.HOUSE || s.kind == Kind.COTTAGE) {   // (never through anybody's yard)
                    double[] pad = pad(s);
                    keep = Math.min(keep, Math.max(Math.abs(x - s.x) - pad[0], Math.abs(z - s.z) - pad[1]) > 0 ? 1 : 0);
                }
                on.sort((a, b) -> Double.compare(a[0], b[0]));
                for (double[] w : on) h += (w[1] - h) * w[0] * keep;
            }
            return GROUND + Math.round(h * 8) / 8.0;
        }

        /** The same before the paths are cut into it, and from the ground up. */
        private double bare(double x, double z) {
            double rd = road(x, z);
            double h = land(x, z, hills, rd);
            for (Spot s : spots) {
                double[] pad = pad(s);
                double dx = Math.max(0, Math.abs(x - s.x) - pad[0]), dz = Math.max(0, Math.abs(z - s.z) - pad[1]), d = Math.hypot(dx, dz);
                if (d >= pad[2]) continue;
                double t = smooth(d / pad[2]);
                h = h * t + (s.y - GROUND) * (1 - t) * (s.hill ? 1 : smooth((rd - KERB - .8) / 4));
            }
            double sq = Math.max(Math.abs(x) - SQ_X - 34, Math.abs(z) - SQ_Z - 32);
            h *= smooth(sq / 9);                                                            // the square, and the ground its shops stand on
            return h * smooth((Math.hypot(x - CASTLE_X, z - CASTLE_Z) - CONE_R - 2) / 12);
        }

        /** How far round it a thing has its ground level: half across, half deep, and how gently it runs out. */
        private double[] pad(Spot s) {
            boolean z = s.face.getAxis() == Direction.Axis.Z;
            return switch (s.kind) {
                case HOUSE, COTTAGE -> s.hill ? z ? new double[]{9.5, 11.5, 9} : new double[]{11.5, 9.5, 9} : new double[]{halfX(s), halfZ(s), 6};
                case SHOP -> new double[]{8, 8, 4};
                case TOWER -> new double[]{4, 4, 7};
                case POND -> new double[]{17, 13, 9};
                case PARKED -> new double[]{12, 9, 9};
                case BEDROOM, LONE_WALL, CELLAR -> new double[]{6, 6, 7};
                default -> new double[]{1, 1, 4};
            };
        }

        public boolean path(double x, double z) {
            for (Path p : paths) if (segment(x, z, p.x0, p.z0, p.x1, p.z1) < 1.35) return true;
            return false;
        }
    }

    public Near near(int x0, int z0, int x1, int z1) { return new Near(x0, z0, x1, z1); }

    /** Where you'd stand here, if nothing's been put on the spot. */
    public double height(int x, int z) { return near(x - 1, z - 1, x + 1, z + 1).height(x + .5, z + .5); }

    // ------------------------------------------------------------------ finding things

    /** The nearest of a kind, looking {@code cells} cells out from here; null if there isn't one. */
    public Spot nearest(int x, int z, int out, java.util.function.Predicate<Spot> what) {
        Spot best = null;
        double bd = Double.MAX_VALUE;
        List<Spot> all = new ArrayList<>(spots);
        int ci = Math.floorDiv(x, CELL), cj = Math.floorDiv(z, CELL);
        for (int i = ci - out; i <= ci + out; i++) for (int j = cj - out; j <= cj + out; j++) if (cell(i, j).spot != null) all.add(cell(i, j).spot);
        for (Spot s : all) {
            double d = Math.hypot(s.x - x, s.z - z);
            if (what.test(s) && d < bd) { bd = d; best = s; }
        }
        return best;
    }

    /** Where the sirens are, within {@code r} of here: on their poles and on the water towers. */
    public List<BlockPos> sirens(double x, double z, double r) {
        List<BlockPos> out = new ArrayList<>();
        Near n = near((int) (x - r), (int) (z - r), (int) (x + r), (int) (z + r));
        for (Thing t : n.things) if (t.kind == 1) out.add(new BlockPos(t.x, (int) height(t.x, t.z), t.z));
        for (Spot s : n.spots) if (s.kind == Kind.TOWER) out.add(new BlockPos(s.x, s.y + 20, s.z));
        for (int i = -1; i <= 1; i += 2) out.add(new BlockPos(i * (SQ_X - 2), GROUND, i * (SQ_Z - 2)));
        return out;
    }
}
