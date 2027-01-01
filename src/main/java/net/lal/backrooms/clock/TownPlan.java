package net.lal.backrooms.clock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * The clock town, as data [BRIEF 29 Dec: "Plan each block of the town first, then build it once"]: which column is road, pavement, water or
 * garden, where every building stands and which way its door looks, every lamp and tree. It follows from the world's seed alone and never
 * changes. {@link TownGen} only writes down what this says; {@link TownCheck} walks through it.
 *
 * <p>XII is north. An hour's district lies either side of its own avenue; districts meet along the narrower streets halfway between.
 */
public final class TownPlan {
    /** The highest solid block of the streets; you stand on the one above. */
    public static final int G = 143, Y = G + 1;
    public static final int PLAZA = 64, WALL = 612, WALL_OUT = 628, R = 640;
    /** The ring roads: how far out, and how wide. */
    public static final int[][] RINGS = {{70, 11}, {150, 7}, {236, 11}, {338, 7}, {440, 11}, {526, 7}, {604, 9}};
    /** Half an avenue's road, and with its pavements. */
    public static final double AVENUE = 6, AVENUE_WALK = 11;
    public static final int XII = 0, MARKET = 1, SCHOOL = 2, HOSPITAL = 3, WORKSHOPS = 4, STATION = 5, LOW_TOWN = 6, PARKS = 7, SUBURBS = 8, ESTATE = 9, BASE = 10, UNFINISHED = 11;
    public static final String[] NUMERAL = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"},
            DISTRICT = {"Civic", "Market", "School", "Hospital", "Workshops", "Station", "Low Town", "Parks", "Suburbs", "Estate", "Base", "Unfinished"};

    // ------------------------------------------------------------------ what a column is
    public static final byte OUT = 0, FREE = 1, ROAD = 2, LINE = 3, KERB = 4, WALK = 5, PAVED = 6, WATER = 7, YARD = 8, PATH = 9, HOUSE = 10, FENCE = 11, GATEWAY = 12, RIM = 13, COURT = 14;
    private static final int HALF = R + 16, SIZE = 2 * HALF;
    private final byte[] ground = new byte[SIZE * SIZE];
    private final short[] lotAt = new short[SIZE * SIZE];
    /** Water runs here, under whatever road crosses it. */
    private final java.util.BitSet wet = new java.util.BitSet(SIZE * SIZE);
    /** Small lanes and park paths: a great building may take their place. */
    private final java.util.BitSet soft = new java.util.BitSet(SIZE * SIZE);

    /** What stands on a lot: how wide its front is, how deep, how far it keeps from its neighbours and the street, and the garden behind. */
    public enum Type {
        TOWN_HALL(47, 31, 4, 5, 9, 2), COURT(39, 27, 4, 5, 9, 2), POLICE(41, 33, 3, 2, 6, 3), BANK(19, 17, 2, 1, 5, 1), THEATRE(27, 33, 2, 2, 6, 2), OFFICES(21, 17, 1, 1, 5, 1), FLATS(17, 15, 1, 1, 5, 2),
        MARKET_HALL(31, 21, 3, 3, 8, 3), BAKERY(13, 17, 1, 0, 4, 1), DINER(21, 15, 1, 1, 5, 1), SHOP(11, 15, 0, 0, 4, 1), CORNER_SHOP(9, 9, 0, 0, 7, 0), HOTEL(23, 17, 1, 1, 5, 1), PUB(15, 13, 1, 0, 4, 1),
        SCHOOL_HOUSE(55, 33, 4, 6, 12, 4), LIBRARY(33, 25, 3, 4, 9, 2), FIELD(49, 35, 2, 1, 7, 1), TERRACE(9, 13, 0, 1, 5, 4), COTTAGE(13, 11, 2, 3, 7, 5),
        HOSPITAL_HOUSE(57, 41, 4, 6, 12, 4), CLINIC(21, 17, 2, 2, 7, 2),
        CLOCK_WORKS(61, 37, 3, 3, 9, 3), FACTORY(33, 23, 3, 2, 7, 3), WAREHOUSE(27, 21, 2, 1, 6, 2), RAIL_YARD(61, 37, 2, 2, 12, 2),
        FIRE(35, 25, 2, 2, 7, 2), POST(29, 21, 2, 1, 6, 2), BUSES(61, 35, 2, 2, 9, 2),
        CROOKED(9, 9, 0, 0, 4, 0), CROOKED_LONG(9, 12, 0, 0, 4, 1), CROOKED_WIDE(11, 9, 0, 0, 4, 1), WORKS_SHED(13, 13, 2, 1, 6, 1),
        BANDSTAND(17, 17, 3, 2, 14, 3), CEMETERY(59, 43, 2, 1, 12, 2), LODGE(13, 11, 2, 2, 8, 3), GLASSHOUSE(15, 27, 2, 2, 9, 2), PLAYGROUND(27, 21, 2, 1, 8, 2),
        HOME(23, 17, 3, 5, 10, 6), VILLA(33, 21, 5, 4, 12, 2), GARDEN_SHED(7, 7, 2, 2, 30, 2),
        HEADQUARTERS(25, 19, 3, 2, 14, 3), BARRACKS(33, 13, 3, 2, 14, 3), MOTOR_POOL(35, 23, 3, 2, 16, 3), STORES(21, 15, 3, 2, 14, 3), WATCHTOWER(7, 7, 2, 1, 40, 2), BUNKER(13, 13, 3, 2, 24, 3),
        SHELL(13, 11, 2, 3, 7, 4), FRAME(13, 11, 2, 3, 7, 4), FOUNDATIONS(13, 11, 2, 3, 7, 3), SITE(27, 21, 2, 2, 8, 2);

        public final int w, d, side, near, far, back;

        Type(int w, int d, int side, int near, int far, int back) {
            this.w = w;
            this.d = d;
            this.side = side;
            this.near = near;
            this.far = far;
            this.back = back;
        }

        /** Somewhere the public goes in by day. */
        public boolean open() {
            return switch (this) {
                case TERRACE, COTTAGE, HOME, VILLA, CROOKED, CROOKED_LONG, CROOKED_WIDE, FLATS, LODGE, SHELL, FRAME, FOUNDATIONS, GARDEN_SHED, HEADQUARTERS, BARRACKS, MOTOR_POOL, STORES, WATCHTOWER, BUNKER -> false;
                default -> true;
            };
        }

        /** How far from the middle the front door is: narrow houses have it at one side, with the stairs behind it. */
        int off() { return this == TERRACE || this == CROOKED || this == CROOKED_LONG || this == CROOKED_WIDE ? w / 2 - 1 : 0; }

        /** No walls of its own: grass, stones, rails. */
        public boolean yard() { return this == FIELD || this == CEMETERY || this == PLAYGROUND || this == BANDSTAND || this == FOUNDATIONS || this == SITE || this == RAIL_YARD; }
    }

    /**
     * A building: the rectangle it stands on (all four edges are its own blocks), the way its front looks, and the column in front of its
     * front door, which is {@code doorU} off the middle of the front. {@code kind} tells shops and houses of one type apart.
     */
    public record Lot(int id, Type type, int hour, int x0, int z0, int x1, int z1, Direction front, int doorX, int doorZ, int doorU, long seed, int kind, int y) {
        public int cx() { return (x0 + x1) / 2; }
        public int cz() { return (z0 + z1) / 2; }
    }

    /** A street lamp; {@code along} tells the hands which one it is: its angle on the clock, and how far out. */
    public record Lamp(int x, int z, int kind, float turn, float far) {}
    /** Kinds: 0 to 2 street trees and garden trees by size, 3 a pine, 4 a poplar; 10 bench, 11 bin, 12 post box, 13 bus stop, 14 the avenue's number, 15 notice board, 16 market stall, 17 bollard. */
    public record Thing(int kind, int x, int z, Direction face, int hour, long seed) {}

    public final long seed;
    public final List<Lot> lots = new ArrayList<>();
    public final List<Lamp> lamps = new ArrayList<>();
    public final List<Thing> things = new ArrayList<>();
    /** By region of 64 blocks. */
    private final Map<Long, List<Lot>> lotsBy = new ConcurrentHashMap<>();
    private final Map<Long, List<Thing>> thingsBy = new ConcurrentHashMap<>();
    private final Map<Long, List<Lamp>> lampsBy = new ConcurrentHashMap<>();

    private static final Map<Long, TownPlan> PLANS = new ConcurrentHashMap<>();

    public static TownPlan of(long seed) { return PLANS.computeIfAbsent(seed, TownPlan::new); }

    public static TownPlan of(ServerLevel L) { return of(L.getSeed()); }

    // ------------------------------------------------------------------ asking
    private static int at(int x, int z) { return (x + HALF) * SIZE + z + HALF; }

    public static boolean inside(int x, int z) { return x >= -HALF && x < HALF && z >= -HALF && z < HALF; }

    public byte ground(int x, int z) { return inside(x, z) ? ground[at(x, z)] : OUT; }

    public boolean wet(int x, int z) { return inside(x, z) && wet.get(at(x, z)); }

    public Lot lot(int x, int z) {
        int k = inside(x, z) ? lotAt[at(x, z)] : 0;
        return k == 0 ? null : lots.get(k - 1);
    }

    public static double far(double x, double z) { return Math.sqrt(x * x + z * z); }

    /** The place on the dial, in hours from 0 up to 12: 0 at XII, 3 at III. */
    public static double dial(double x, double z) { return (Math.toDegrees(Math.atan2(x, -z)) + 360) % 360 / 30; }

    /** Whose district this is, 0 (XII) to 11. */
    public static int hour(double x, double z) { return (int) Math.floor(dial(x, z) + .5) % 12; }

    /** A place on the dial. */
    public static double px(double dial, double far) { return Math.sin(Math.toRadians(dial * 30)) * far; }

    public static double pz(double dial, double far) { return -Math.cos(Math.toRadians(dial * 30)) * far; }

    /** You can walk along here, out of doors. */
    public static boolean street(byte g) { return g == ROAD || g == LINE || g == KERB || g == WALK || g == PAVED || g == PATH || g == GATEWAY || g == COURT; }

    private static long cell(int x, int z) { return ((long) (x >> 6) << 32) ^ ((z >> 6) & 0xffffffffL); }

    public List<Lot> lotsIn(int x, int z) { return lotsBy.getOrDefault(cell(x, z), List.of()); }

    public List<Thing> thingsIn(int x, int z) { return thingsBy.getOrDefault(cell(x, z), List.of()); }

    public List<Lamp> lampsIn(int x, int z) { return lampsBy.getOrDefault(cell(x, z), List.of()); }

    public Lot nearest(double x, double z, java.util.function.Predicate<Lot> ok) {
        Lot best = null;
        double b = Double.MAX_VALUE;
        for (Lot l : lots) {
            double d = far(l.doorX - x, l.doorZ - z);
            if (d < b && ok.test(l)) { b = d; best = l; }
        }
        return best;
    }

    public long hash(long a, long b, int salt) {
        long h = seed * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 29;
        return h;
    }

    /** 0 to 1, by place. */
    public double unit(long a, long b, int salt) { return (hash(a, b, salt) >>> 11) * 0x1.0p-53; }

    // ------------------------------------------------------------------ laying it out

    private TownPlan(long seed) {
        this.seed = seed;
        streets();
        enclosures();
        connect();
        build();
        furnish();
        for (Lot l : lots) for (int x = (l.x0 - 2) >> 6; x <= (l.x1 + 2) >> 6; x++) for (int z = (l.z0 - 2) >> 6; z <= (l.z1 + 2) >> 6; z++) lotsBy.computeIfAbsent(cell(x << 6, z << 6), k -> new ArrayList<>()).add(l);
        for (Thing t : things) for (int x = (t.x - 6) >> 6; x <= (t.x + 6) >> 6; x++) for (int z = (t.z - 6) >> 6; z <= (t.z + 6) >> 6; z++) thingsBy.computeIfAbsent(cell(x << 6, z << 6), k -> new ArrayList<>()).add(t);
        for (Lamp t : lamps) for (int x = (t.x - 1) >> 6; x <= (t.x + 1) >> 6; x++) for (int z = (t.z - 1) >> 6; z <= (t.z + 1) >> 6; z++) lampsBy.computeIfAbsent(cell(x << 6, z << 6), k -> new ArrayList<>()).add(t);
    }

    /** How far apart a district's own small streets are; 0 has none. */
    private static final int[] STEP = {74, 50, 70, 74, 84, 66, 42, 0, 62, 0, 0, 58};

    private void streets() {
        int[] ox = new int[12], oz = new int[12];
        Random r = new Random(seed ^ 0xC10CL);
        for (int h = 0; h < 12; h++) if (STEP[h] > 0) { ox[h] = r.nextInt(STEP[h]); oz[h] = r.nextInt(STEP[h]); }
        for (int x = -HALF; x < HALF; x++)
            for (int z = -HALF; z < HALF; z++) {
                double cx = x + .5, cz = z + .5, f = far(cx, cz);
                int i = at(x, z);
                if (f >= WALL_OUT) continue;
                double dial = dial(cx, cz), da = (dial + .5) % 1 - .5, ds = dial % 1 - .5;
                int h = (int) Math.floor(dial + .5) % 12;
                double offA = Math.abs(Math.sin(Math.toRadians(da * 30))) * f, offS = Math.abs(Math.sin(Math.toRadians(ds * 30))) * f;
                boolean gate = h % 3 == 0;
                if (f >= WALL) {
                    ground[i] = gate && offA < 6.5 ? GATEWAY : RIM;
                    if (h == LOW_TOWN) canal(i, cx, cz, f);
                    continue;
                }
                if (f < PLAZA) { ground[i] = PAVED; continue; }
                // how far off the nearest road's edge is: below 0 on the road itself
                double edge = Math.min(99, offA - AVENUE), walk = offA < AVENUE_WALK + 6 ? 5 : 3;
                double near = edge, wide = walk;
                for (int[] q : RINGS) {
                    double e = Math.abs(f - q[0]) - q[1] / 2.0;
                    if (e < near) { near = e; wide = Math.max(3, offA < AVENUE_WALK ? walk : 3); }
                }
                if (f > 78 && offS - 3.5 < near) { near = offS - 3.5; wide = 2.5; }
                double lane = 99;
                if (STEP[h] > 0 && f > 156 && f < 600) {
                    int s = STEP[h];
                    double lx = Math.floorMod(x + ox[h], s) + .5, lz = Math.floorMod(z + oz[h], s) + .5;
                    lx = Math.min(lx, s - lx);
                    lz = Math.min(lz, s - lz);
                    double half = h == LOW_TOWN ? 1.5 : 2.5;
                    lane = Math.min(lx, lz) - half;
                    // a lane that would run along right beside a big road stops short of it instead
                    if (lane < 2.5 && near < 11 && near > 0) {
                        boolean alongX = lz <= lx;                                     // the lane that's here runs east and west
                        double tx = near == edge ? Math.sin(Math.toRadians(h * 30)) : near == offS - 3.5 ? Math.sin(Math.toRadians((Math.floor(dial) + .5) * 30)) : cz / f;
                        double tz = near == edge ? -Math.cos(Math.toRadians(h * 30)) : near == offS - 3.5 ? -Math.cos(Math.toRadians((Math.floor(dial) + .5) * 30)) : -cx / f;
                        if (Math.abs(alongX ? tx : tz) > .84) lane = 99;
                    }
                }
                boolean square = h == MARKET && f > 168 && f < 226 && offA < 34;
                if (square) lane = 99;
                byte g = FREE;
                if (near < 0) {
                    g = ROAD;
                    if (near == edge && h % 3 == 0 && offA < .8 && ringGap(f) && f % 6 < 3) g = LINE;
                } else if (lane < 0) g = ROAD;
                else if (near < 1 || lane < 1) g = KERB;
                else if (near < wide || lane < 2.5) g = WALK;
                ground[i] = g;
                if (g != FREE && near >= wide) soft.set(i);
                if (h == PARKS && g == FREE) {
                    double u = da * 30, bend = 7 * Math.sin(f / 23) + 4 * Math.sin(f / 9.7);
                    double off = Math.sin(Math.toRadians(u)) * f;
                    if (Math.abs(f - 292 - 9 * Math.sin(u * .9)) < 1.8 || Math.abs(f - 392 - 8 * Math.sin(u * .8 + 1)) < 1.8 || Math.abs(f - 480 - 6 * Math.sin(u)) < 1.8 || Math.abs(f - 566) < 1.8
                            || Math.abs(Math.abs(off) - f * .13 - bend) < 1.8 && f > 160) { ground[i] = PATH; soft.set(i); }
                    if (blob(cx, cz, 6.93, 345, 46, 27) || blob(cx, cz, 7.24, 495, 24, 18)) { ground[i] = WATER; wet.set(i); }
                }
                if (h == LOW_TOWN) canal(i, cx, cz, f);
                if (square && (g == FREE || g == WALK && near > 1)) ground[i] = PAVED;            // the market square, either side of the avenue
            }
    }

    private static boolean ringGap(double f) {
        for (int[] q : RINGS) if (Math.abs(f - q[0]) < q[1] / 2.0 + 3) return false;
        return true;
    }

    private static boolean blob(double x, double z, double dial, double far, double rx, double rz) {
        double a = (x - px(dial, far)) / rx, b = (z - pz(dial, far)) / rz, w = 1 + .16 * Math.sin(3 * Math.atan2(b, a) + dial) + .08 * Math.sin(5 * Math.atan2(b, a));
        return a * a + b * b < w * w;
    }

    /** Where the Low Town's canal runs: a line out at a little past six, from the ring road to under the rim. */
    public static final double CANAL = 6.3, CANAL_FROM = 246;

    private void canal(int i, double x, double z, double f) {
        double a = Math.toRadians(CANAL * 30), along = x * Math.sin(a) - z * Math.cos(a), off = Math.abs(x * Math.cos(a) + z * Math.sin(a));
        if (along < CANAL_FROM || off > 8) return;
        byte g = ground[i];
        if (off < 4) {
            wet.set(i);
            if (g == FREE || g == WALK && !nearRoad(f) || g == RIM) ground[i] = g == RIM ? RIM : WATER;
        } else if (off < 7 && g == FREE) ground[i] = WALK;
    }

    private static boolean nearRoad(double f) {
        for (int[] q : RINGS) if (Math.abs(f - q[0]) < q[1] / 2.0 + 3) return true;
        return false;
    }

    // ------------------------------------------------------------------ the Estate's walls and the Base's fence

    /** Inside one of the Estate's walled gardens, or the Base. */
    public static boolean enclosed(double x, double z) {
        double f = far(x, z), dial = dial(x, z);
        int h = hour(x, z);
        if (h != ESTATE && h != BASE || f < 450 || f > 595) return false;
        double ds = Math.abs(Math.sin(Math.toRadians((dial % 1 - .5) * 30))) * f;
        if (ds < 8) return false;
        if (h == BASE) return true;
        double da = Math.abs(Math.sin(Math.toRadians(((dial + .5) % 1 - .5) * 30))) * f;
        return da > 13 && Math.abs(f - 526) > 8.5;
    }

    /** Where the Base's gate is on its avenue, and the Estate's on theirs (four walled gardens, each with a gate to the avenue). */
    public static final int BASE_GATE = 450;

    private void enclosures() {
        for (int x = -HALF + 1; x < HALF - 1; x++)
            for (int z = -HALF + 1; z < HALF - 1; z++) {
                if (!enclosed(x + .5, z + .5)) {
                    double f = far(x + .5, z + .5);                                       // up to the Estate's gates from the avenue
                    if (hour(x + .5, z + .5) == ESTATE && ground[at(x, z)] == FREE && Math.abs(z + .5) < 16 && Math.abs(f - (f < 526 ? 484 : 566)) < 3.2) ground[at(x, z)] = COURT;
                    continue;
                }
                boolean rim = !enclosed(x + 1.5, z + .5) || !enclosed(x - .5, z + .5) || !enclosed(x + .5, z + 1.5) || !enclosed(x + .5, z - .5);
                int i = at(x, z), h = hour(x + .5, z + .5);
                double f = far(x + .5, z + .5);
                if (rim) {
                    if (h == BASE) {
                        double da = Math.abs(Math.sin(Math.toRadians(((dial(x + .5, z + .5) + .5) % 1 - .5) * 30))) * f;
                        ground[i] = da < 5.5 && f < 500 ? GATEWAY : FENCE;
                    } else ground[i] = Math.abs(f - (f < 526 ? 484 : 566)) < 3.2 && Math.abs(z + .5) < 15 ? GATEWAY : FENCE;
                }
                else if (h == BASE && ground[i] == FREE && inFar(x, z, 7) && !inFar(x, z, 12)) ground[i] = COURT;                                    // the patrols' track, all the way round
                else if (h == ESTATE && Math.abs(Math.abs(x + .5) - (f < 526 ? 484 : 566)) < 2.2 && f > 453 && f < 592) ground[i] = COURT;           // a drive, straight in from the gate
            }
    }

    private static boolean inFar(int x, int z, int k) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if ((a != 0 || b != 0) && !enclosed(x + .5 + a * (a != 0 && b != 0 ? k * .7 : k), z + .5 + b * (a != 0 && b != 0 ? k * .7 : k))) return false;
        return true;
    }

    // ------------------------------------------------------------------ no street without a way to it

    private void connect() {
        java.util.BitSet seen = flood();
        for (int i = 0; i < ground.length; i++) if (street(ground[i]) && !seen.get(i)) ground[i] = FREE;
    }

    /** Every column of street you can walk to from the plaza. */
    java.util.BitSet flood() {
        java.util.BitSet seen = new java.util.BitSet(ground.length);
        ArrayDeque<Integer> q = new ArrayDeque<>();
        int s = at(30, 30);
        q.add(s);
        seen.set(s);
        while (!q.isEmpty()) {
            int i = q.poll();
            for (int d : new int[]{1, -1, SIZE, -SIZE}) {
                int j = i + d;
                if (j < 0 || j >= ground.length || seen.get(j) || !street(ground[j])) continue;
                seen.set(j);
                q.add(j);
            }
        }
        return seen;
    }

    boolean reached(java.util.BitSet seen, int x, int z) { return inside(x, z) && seen.get(at(x, z)); }

    // ------------------------------------------------------------------ the buildings

    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    /** For each district and way of looking: columns beside a pavement a front path could start from. */
    private int[][][] fronts;

    private void findFronts() {
        fronts = new int[12][4][];
        int[][] n = new int[12][4];
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) for (int h = 0; h < 12; h++) for (int k = 0; k < 4; k++) { fronts[h][k] = new int[n[h][k]]; n[h][k] = 0; }
            for (int x = -HALF + 1; x < HALF - 1; x++)
                for (int z = -HALF + 1; z < HALF - 1; z++) {
                    int i = at(x, z);
                    if (ground[i] != FREE) continue;
                    int h = -1;
                    for (int k = 0; k < 4; k++) {
                        byte g = ground[at(x + SIDES[k].getStepX(), z + SIDES[k].getStepZ())];
                        if (g != WALK && g != PATH && g != PAVED && g != COURT) continue;
                        if (h < 0) h = hour(x + .5, z + .5);
                        if (pass == 1) fronts[h][k][n[h][k]] = i;
                        n[h][k]++;
                    }
                }
        }
    }

    private void build() {
        findFronts();
        // the great ones first, over whatever lanes were in their way: type, district, from how far out to how far out, how many
        big(Type.TOWN_HALL, XII, 160, 338, 1); big(Type.POLICE, XII, 160, 440, 1); big(Type.COURT, XII, 160, 440, 1); big(Type.THEATRE, XII, 80, 440, 1); big(Type.SCHOOL_HOUSE, SCHOOL, 160, 526, 1); big(Type.HOSPITAL_HOUSE, HOSPITAL, 160, 526, 1); big(Type.CLOCK_WORKS, WORKSHOPS, 240, 600, 1);
        big(Type.RAIL_YARD, WORKSHOPS, 240, 604, 1); big(Type.BUSES, STATION, 160, 600, 1); big(Type.CEMETERY, PARKS, 160, 604, 1); big(Type.MARKET_HALL, MARKET, 160, 440, 1); big(Type.FIELD, SCHOOL, 240, 600, 2);
        connect();
        findFronts();
        big(Type.BANK, XII, 80, 235, 1);
        big(Type.DINER, MARKET, 80, 335, 2); big(Type.BAKERY, MARKET, 80, 335, 2); big(Type.HOTEL, MARKET, 80, 240, 1);
        big(Type.LIBRARY, SCHOOL, 160, 440, 1); big(Type.PLAYGROUND, SCHOOL, 160, 600, 1);
        big(Type.CLINIC, HOSPITAL, 80, 600, 2);
        big(Type.FACTORY, WORKSHOPS, 160, 604, 5); big(Type.WAREHOUSE, WORKSHOPS, 160, 604, 5);
        big(Type.FIRE, STATION, 160, 440, 1); big(Type.POST, STATION, 80, 440, 1); big(Type.HOTEL, STATION, 160, 440, 1);
        big(Type.WORKS_SHED, LOW_TOWN, 240, 440, 1); big(Type.PUB, LOW_TOWN, 160, 600, 3);
        big(Type.BANDSTAND, PARKS, 160, 440, 1); big(Type.GLASSHOUSE, PARKS, 160, 604, 1); big(Type.LODGE, PARKS, 160, 604, 2); big(Type.PLAYGROUND, PARKS, 160, 440, 1);
        big(Type.GARDEN_SHED, ESTATE, 460, 590, 1); big(Type.VILLA, ESTATE, 446, 600, 9);
        big(Type.HEADQUARTERS, BASE, 450, 590, 1); big(Type.BUNKER, BASE, 530, 590, 1); big(Type.MOTOR_POOL, BASE, 450, 590, 1); big(Type.STORES, BASE, 450, 590, 2); big(Type.BARRACKS, BASE, 450, 590, 4); big(Type.WATCHTOWER, BASE, 450, 595, 5);
        big(Type.SITE, UNFINISHED, 240, 600, 3);
        // then the rest of the town, packed along its streets in rows
        for (int h = 0; h < 12; h++) fill(h);
    }

    private void big(Type t, int h, int from, int to, int n) {
        Random r = new Random(hash(t.ordinal(), h, 1));
        boolean town = h < BASE && h != ESTATE;
        for (int k = 0; k < n; k++)
            for (int go = 0; go < 60000 + (k == 0 && town ? 200000 : 0); go++) {
                if (go == 60000) { from = 79; to = 606; }                                  // the town has to have one: anywhere in the district, then
                int side = r.nextInt(4);
                int[] f = fronts[h][side];
                if (f.length == 0) continue;
                int i = f[r.nextInt(f.length)], x = i / SIZE - HALF, z = i % SIZE - HALF;
                double d = far(x, z);
                if (d < from || d > to) continue;
                if (place(t, h, x, z, SIDES[side], 0, r, k) != null) break;
            }
    }

    private void fill(int h) {
        Random r = new Random(hash(h, 7, 2));
        int none = 0, shop = 0;
        boolean small = false;
        while (true) {
            if (none > 9000) {
                if (small) return;
                small = true;                                                          // and little ones in the corners that are left
                none = 0;
            }
            int side = r.nextInt(4);
            int[] f = fronts[h][side];
            if (f.length == 0) return;
            int i = f[r.nextInt(f.length)], x = i / SIZE - HALF, z = i % SIZE - HALF;
            Type t = ordinary(h, far(x, z), r);
            if (small && t != null) t = switch (h) { case LOW_TOWN -> Type.CROOKED; case UNFINISHED -> Type.FOUNDATIONS; case SUBURBS, SCHOOL, HOSPITAL -> far(x, z) < 236 ? Type.CORNER_SHOP : Type.COTTAGE; case BASE, ESTATE -> far(x, z) < 236 ? Type.CORNER_SHOP : Type.COTTAGE; default -> far(x, z) < 338 ? Type.CORNER_SHOP : Type.TERRACE; };
            if (t == null) { none++; continue; }
            Lot a = place(t, h, x, z, SIDES[side], r.nextBoolean() ? t.off() : -t.off(), r, shop);
            if (a == null) { none++; continue; }
            none = 0;
            shop++;
            // and its neighbours along the row, both ways, stepping back or forward with the street
            for (int s : new int[]{1, -1}) {
                Lot last = a;
                for (int k = 0; k < 9; k++) {
                    Type u = ordinary(h, far(last.doorX, last.doorZ), r);
                    if (u == null) break;
                    Lot b = beside(last, u, s, r, shop);
                    if (b == null) break;
                    shop++;
                    last = b;
                }
            }
        }
    }

    private static Type pick(Random r, Object... a) {
        int sum = 0;
        for (int k = 1; k < a.length; k += 2) sum += (Integer) a[k];
        int q = r.nextInt(sum);
        for (int k = 0; k < a.length; k += 2) if ((q -= (Integer) a[k + 1]) < 0) return (Type) a[k];
        return null;
    }

    private static Type ordinary(int h, double f, Random r) {
        boolean down = f < 236;
        return switch (h) {
            case XII -> down ? pick(r, Type.OFFICES, 3, Type.BANK, 1, Type.FLATS, 2) : f < 440 ? pick(r, Type.FLATS, 3, Type.TERRACE, 4, Type.OFFICES, 1) : pick(r, Type.TERRACE, 3, Type.COTTAGE, 3, Type.FLATS, 1);
            case MARKET -> f < 338 ? pick(r, Type.SHOP, 8, Type.FLATS, 1, Type.PUB, 1) : f < 440 ? pick(r, Type.SHOP, 3, Type.TERRACE, 5) : pick(r, Type.TERRACE, 5, Type.COTTAGE, 3, Type.SHOP, 1);
            case SCHOOL -> down ? pick(r, Type.SHOP, 4, Type.FLATS, 3) : pick(r, Type.TERRACE, 5, Type.COTTAGE, 4);
            case HOSPITAL -> down ? pick(r, Type.SHOP, 3, Type.FLATS, 3, Type.OFFICES, 1) : pick(r, Type.TERRACE, 3, Type.COTTAGE, 6);
            case WORKSHOPS -> down ? pick(r, Type.SHOP, 3, Type.OFFICES, 2, Type.PUB, 1) : f < 440 ? pick(r, Type.TERRACE, 7, Type.WAREHOUSE, 1) : pick(r, Type.WAREHOUSE, 1, Type.FACTORY, 1, Type.TERRACE, 3);
            case STATION -> down ? pick(r, Type.SHOP, 4, Type.FLATS, 2, Type.HOTEL, 1) : pick(r, Type.TERRACE, 7, Type.PUB, 1, Type.FLATS, 1);
            case LOW_TOWN -> down ? pick(r, Type.SHOP, 2, Type.CROOKED_LONG, 3, Type.PUB, 1) : pick(r, Type.CROOKED, 4, Type.CROOKED_LONG, 4, Type.CROOKED_WIDE, 3);
            case PARKS -> down ? pick(r, Type.SHOP, 3, Type.FLATS, 2) : null;
            case SUBURBS -> down ? pick(r, Type.SHOP, 3, Type.FLATS, 2, Type.TERRACE, 1) : pick(r, Type.HOME, 6, Type.COTTAGE, 1);
            case ESTATE -> down ? pick(r, Type.OFFICES, 1, Type.SHOP, 3, Type.FLATS, 2) : f < 446 ? pick(r, Type.HOME, 1) : null;
            case BASE -> down ? pick(r, Type.SHOP, 3, Type.FLATS, 2, Type.PUB, 1) : f < 440 ? pick(r, Type.TERRACE, 1, Type.COTTAGE, 1) : null;
            default -> down ? pick(r, Type.SHOP, 1, Type.SHELL, 1) : pick(r, Type.SHELL, 4, Type.FRAME, 3, Type.FOUNDATIONS, 2);
        };
    }

    /** A lot whose front path starts at this column (beside the pavement), if there's room; the nearer the street the better. */
    private Lot place(Type t, int h, int x, int z, Direction front, int u, Random r, int kind) {
        for (int back = t.near; back <= t.far; back++) {
            Lot l = lot(t, h, x, z, front, back, u, r, kind);
            if (l != null) return l;
        }
        return null;
    }

    private Lot beside(Lot a, Type t, int s, Random r, int kind) {
        Direction side = s > 0 ? a.front.getClockWise() : a.front.getCounterClockWise();
        int gap = Math.max(a.type.side, t.side), off = a.type.w / 2 + t.w / 2 + 1 + gap;
        Direction right = a.front.getClockWise();
        int u = r.nextBoolean() ? t.off() : -t.off(), across = u - a.doorU;
        int x = a.doorX + side.getStepX() * off + right.getStepX() * across, z = a.doorZ + side.getStepZ() * off + right.getStepZ() * across;
        // from there out to the street, which may lie nearer or farther than it did for the last one
        for (int k = 0; k <= 12; k++) {
            for (int q : k == 0 ? new int[]{0} : new int[]{k, -k}) {
                int px = x + a.front.getStepX() * q, pz = z + a.front.getStepZ() * q;
                if (!inside(px, pz) || ground(px, pz) != FREE) continue;
                byte g = ground(px + a.front.getStepX(), pz + a.front.getStepZ());
                if (g == WALK || g == PATH || g == PAVED || g == COURT) return place(t, a.hour, px, pz, a.front, u, r, kind);
            }
        }
        return null;
    }

    private Lot lot(Type t, int h, int x, int z, Direction front, int back, int u, Random r, int kind) {
        Direction in = front.getOpposite(), right = front.getClockWise();
        // the front path: from the pavement to the front wall
        boolean great = t.w >= 41 || t == Type.MARKET_HALL;
        if (great && soft.get(at(x + front.getStepX(), z + front.getStepZ()))) return null;
        for (int k = 0; k < back; k++) if (ground(x + in.getStepX() * k, z + in.getStepZ() * k) != FREE) return null;
        int fx = x + in.getStepX() * back, fz = z + in.getStepZ() * back, half = t.w / 2;
        int m = t.side, b = t.back;
        int px0 = fx, pz0 = fz;                                                             // the door; from here on fx, fz is the middle of the front
        fx -= right.getStepX() * u;
        fz -= right.getStepZ() * u;
        int ax = fx + right.getStepX() * (half + m) , az = fz + right.getStepZ() * (half + m);
        int bx = fx - right.getStepX() * (half + m) + in.getStepX() * (t.d - 1 + b), bz = fz - right.getStepZ() * (half + m) + in.getStepZ() * (t.d - 1 + b);
        int x0 = Math.min(ax, bx), x1 = Math.max(ax, bx), z0 = Math.min(az, bz), z1 = Math.max(az, bz);
        if (!inside(x0, z0) || !inside(x1, z1)) return null;
        int[] corner = {at(x0, z0), at(x1, z0), at(x0, z1), at(x1, z1)};
        for (int i : corner) if (ground[i] != FREE && !(great && soft.get(i))) return null;
        for (int px = x0; px <= x1; px++) for (int pz = z0; pz <= z1; pz++) { int i = at(px, pz); if (ground[i] != FREE && !(great && soft.get(i) && ground[i] != HOUSE && ground[i] != YARD && !wet.get(i))) return null; }
        for (int i : corner) if (hour(i / SIZE - HALF + .5, i % SIZE - HALF + .5) != h) return null;
        int cx = fx + right.getStepX() * half, cz = fz + right.getStepZ() * half, dx = fx - right.getStepX() * half + in.getStepX() * (t.d - 1), dz = fz - right.getStepZ() * half + in.getStepZ() * (t.d - 1);
        int bx0 = Math.min(cx, dx), bx1 = Math.max(cx, dx), bz0 = Math.min(cz, dz), bz1 = Math.max(cz, dz);
        Lot l = new Lot(lots.size(), t, h, bx0, bz0, bx1, bz1, front, px0 + front.getStepX(), pz0 + front.getStepZ(), u, r.nextLong(), kind, Y);
        lots.add(l);
        short id = (short) lots.size();
        for (int px = x0; px <= x1; px++)
            for (int pz = z0; pz <= z1; pz++) {
                int i = at(px, pz);
                ground[i] = px >= bx0 && px <= bx1 && pz >= bz0 && pz <= bz1 ? HOUSE : YARD;
                lotAt[i] = id;
            }
        int wide = t.w >= 25 && t.near > 0 ? 2 : t.w >= 15 ? 1 : 0;
        for (int k = 0; k < back; k++)
            for (int s = -wide; s <= wide; s++) {
                int i = at(x + in.getStepX() * k + right.getStepX() * s, z + in.getStepZ() * k + right.getStepZ() * s);
                if (ground[i] == FREE || ground[i] == YARD) ground[i] = PATH;
            }
        return l;
    }

    // ------------------------------------------------------------------ lamps, trees, benches

    private void furnish() {
        java.util.BitSet used = new java.util.BitSet();
        for (int h = 0; h < 12; h++) {
            int kind = h == LOW_TOWN ? 2 : h == BASE ? 3 : h == XII || h == ESTATE ? 1 : 0;
            for (double f = 84; f < WALL - 14; f += 15) for (int s : new int[]{-1, 1}) lamp(used, px(h, f) + Math.cos(Math.toRadians(h * 30)) * s * 7.6, pz(h, f) + Math.sin(Math.toRadians(h * 30)) * s * 7.6, h == BASE && f < 450 ? 0 : kind);
            for (double f = 100; f < WALL - 12; f += 24) lamp(used, px(h + .5, f) + Math.cos(Math.toRadians(h * 30 + 15)) * ((int) (f / 24) % 2 * 2 - 1) * 5, pz(h + .5, f) + Math.sin(Math.toRadians(h * 30 + 15)) * ((int) (f / 24) % 2 * 2 - 1) * 5, h == LOW_TOWN ? 2 : 0);
        }
        for (int[] q : RINGS) {
            int n = (int) Math.round(2 * Math.PI * q[0] / (q[0] < 100 ? 14 : 19) / 12) * 12;
            for (int k = 0; k < n; k++) {
                double d = (k + .5) * 12.0 / n, f = q[0] + (q[1] / 2.0 + 1.6) * (q[0] < 100 ? -1 : k % 2 * 2 - 1);
                int h = (int) Math.floor(d + .5) % 12;
                lamp(used, px(d, f), pz(d, f), h == LOW_TOWN && f > 100 ? 2 : h == XII ? 1 : 0);
            }
        }
        for (int x = -HALF + 8; x < HALF - 8; x++)
            for (int z = -HALF + 8; z < HALF - 8; z++) {
                byte g = ground[at(x, z)];
                if (g == WALK && Math.floorMod(x * 7 + z * 13, 61) == 0) {                         // the small streets: wherever it's dark
                    if (ground[at(x + 1, z)] == KERB || ground[at(x - 1, z)] == KERB || ground[at(x, z + 1)] == KERB || ground[at(x, z - 1)] == KERB) lamp(used, x + .5, z + .5, hour(x, z) == LOW_TOWN ? 2 : hour(x, z) == BASE ? 3 : 0, 13);
                }
            }
        // on the pavements: benches, bins, post boxes, the avenue's number, bus stops
        for (int h = 0; h < 12; h++) {
            double c = Math.cos(Math.toRadians(h * 30)), s = Math.sin(Math.toRadians(h * 30));
            for (int k = 0; k < 40; k++) {
                double f = 92 + k * 13;
                int side = k % 2 * 2 - 1, kind = k % 9 == 4 ? 12 : k % 3 == 0 ? 10 : k % 3 == 1 ? 11 : 0;
                if (f > WALL - 20) break;
                int x = (int) Math.floor(px(h, f) + c * side * 9.6), z = (int) Math.floor(pz(h, f) + s * side * 9.6);
                if (kind == 0) { if (h != LOW_TOWN && h != WORKSHOPS && h != UNFINISHED && h != BASE) tree(h == XII ? 4 : 0, x, z, h, WALK); continue; }
                Direction face = Direction.getApproximateNearest(-c * side, 0, -s * side);
                if (clear(x, z, WALK, 1)) things.add(new Thing(kind, x, z, face, h, hash(x, z, 3)));
            }
            for (int[] q : new int[][]{{80, 1}, {250, -1}, {454, 1}, {590, -1}}) {
                int x = (int) Math.floor(px(h, q[0]) + c * q[1] * 9), z = (int) Math.floor(pz(h, q[0]) + s * q[1] * 9);
                if (ground(x, z) == WALK) things.add(new Thing(14, x, z, Direction.getApproximateNearest(-c * q[1], 0, -s * q[1]), h, h));
            }
            for (double f : new double[]{196, 392, 560}) {
                if (h == BASE && f > 446) continue;
                int x = (int) Math.floor(px(h, f) + c * 8.6), z = (int) Math.floor(pz(h, f) + s * 8.6);
                if (ground(x, z) == WALK) things.add(new Thing(13, x, z, Direction.getApproximateNearest(-c, 0, -s), h, (long) f));
            }
        }
        for (int k = 0; k < 24; k++) {                                                  // round the plaza
            double d = k * .5 + .25;
            int x = (int) Math.floor(px(d, 52)), z = (int) Math.floor(pz(d, 52));
            if (k % 2 == 0) tree(4, x, z, 0, PAVED);
            else things.add(new Thing(10, x, z, Direction.getApproximateNearest(-px(d, 1), 0, -pz(d, 1)), 0, k));
        }
        // the market square's stalls, in four rows
        for (int a = -30; a <= 30; a += 5) for (int f = 174; f <= 222; f += 9) {
            if (Math.abs(a) < 14) continue;
            double c = Math.cos(Math.toRadians(30)), s = Math.sin(Math.toRadians(30));
            int x = (int) Math.floor(px(1, f) + c * a), z = (int) Math.floor(pz(1, f) + s * a);
            if (clear(x, z, PAVED, 2) && spaced(16, x, z, 7)) things.add(new Thing(16, x, z, Direction.SOUTH, MARKET, hash(x, z, 4)));
        }
        // trees in the gardens and wherever a curved street left a corner over
        double[] many = {.10, .05, .22, .25, .03, .06, .04, .62, .34, .46, .10, .05};
        for (int gx = -HALF / 6; gx < HALF / 6; gx++)
            for (int gz = -HALF / 6; gz < HALF / 6; gz++) {
                int x = gx * 6 + (int) (unit(gx, gz, 5) * 5), z = gz * 6 + (int) (unit(gx, gz, 6) * 5);
                if (!inside(x, z)) continue;
                byte g = ground[at(x, z)];
                if (g != FREE && g != YARD) continue;
                int h = hour(x, z);
                if (unit(gx, gz, 7) < many[h] * (g == YARD ? .7 : 1)) tree(h == PARKS || h == ESTATE ? (int) (unit(gx, gz, 8) * 4) : (int) (unit(gx, gz, 8) * 2), x, z, h, g);
            }
    }

    private boolean spaced(int kind, int x, int z, int d) {
        for (int k = things.size() - 1; k >= 0 && things.get(k).kind == kind; k--) if (Math.abs(things.get(k).x - x) < d && Math.abs(things.get(k).z - z) < 5) return false;
        return true;
    }

    private boolean clear(int x, int z, byte g, int r) {
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) if (ground(x + a, z + b) != g) return false;
        return true;
    }

    /** A tree, if no house, road or water is too near its trunk. */
    private void tree(int kind, int x, int z, int h, byte on) {
        int r = kind == 4 ? 1 : kind == 2 ? 3 : 2;
        if (ground(x, z) != on) return;
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) { byte g = ground(x + a, z + b); if (g == HOUSE || g == OUT || g == RIM || g == FENCE || g == GATEWAY || (g == PATH || g == ROAD || g == LINE) && Math.max(Math.abs(a), Math.abs(b)) < 2) return; }
        things.add(new Thing(kind, x, z, Direction.NORTH, h, hash(x, z, 9)));
    }

    private void lamp(java.util.BitSet used, double x, double z, int kind) { lamp(used, x, z, kind, 7); }

    private void lamp(java.util.BitSet used, double x, double z, int kind, int apart) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        byte g = ground(bx, bz);
        if (g != WALK && g != KERB && g != PAVED) return;
        if (wet(bx, bz)) return;
        for (Lot l : lots) if (Math.abs(l.doorX() - bx) < 2 && Math.abs(l.doorZ() - bz) < 2) return;              // nor on a doorstep
        for (Direction d : SIDES) if (ground(bx + d.getStepX(), bz + d.getStepZ()) == PATH) return;            // not in front of somebody's gate
        for (int a = -apart; a <= apart; a++) for (int b = -apart; b <= apart; b++) if (inside(bx + a, bz + b) && used.get(at(bx + a, bz + b))) return;
        used.set(at(bx, bz));
        lamps.add(new Lamp(bx, bz, kind, (float) dial(x, z), (float) far(x, z)));
    }

    // ------------------------------------------------------------------ for the map and the tests

    byte[] raw() { return Arrays.copyOf(ground, ground.length); }

    static int half() { return HALF; }
}
