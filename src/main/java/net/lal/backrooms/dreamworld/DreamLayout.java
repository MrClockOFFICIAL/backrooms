package net.lal.backrooms.dreamworld;

import java.util.List;

/**
 * Where everything in the Dreamworld is (the remodel of 27 Dec 2026). The outdoor places are one open world: square regions {@link #REGION}
 * across that run into one another in every direction, the first four taking turns and one in four of the rest one of the three rarer ones. The
 * places with walls round them (or nothing but sky) stand far away, over a sea of cloud, and only the slits (and a few doors) lead there. Everything is a pure function of position and the config, so the ground, the links,
 * the commands and the tests never disagree.
 */
public final class DreamLayout {
    private DreamLayout() {}

    public static final int HILLS = 0, SKY = 1, CORRIDOR = 2, ROOM = 3, LONELY = 4, POPPY = 5, HALLS = 6, WIND = 7,
            BEACH = 8, MEADOW = 9, BALLOONS = 10, SKYHALL = 11, INHILLS = 12, GLASS = 13, CLASS = 14, RAIL = 15, FLOAT = 16, MOON = 17, STAIRS = 18, AREAS = 19;
    /** The first eight are the ones in the author's photos; the rest [ANSWERS 27 Dec] are rarer: about one place found in four. */
    public static final int FIRST = 8;
    public static final String[] NAMES = {"Village Hills", "Sky Platform", "Cornflower Corridor", "Wooden Room", "Lonely Houses", "Poppy Line",
            "Overgrown Halls", "Wind Farm City",
            "Beach of Doors", "Sunken Meadow", "Balloon Fields", "Sky Hallway", "Indoor Hills", "Glasshouse", "Empty Classroom", "Cloud Railway", "Floating Houses",
            "Moon Garden", "Staircase in the Clouds"};
    public static final String[] IDS = {"village_hills", "sky_platform", "cornflower_corridor", "wooden_room", "lonely_houses", "poppy_line",
            "overgrown_halls", "wind_farm",
            "beach_of_doors", "sunken_meadow", "balloon_fields", "sky_hallway", "indoor_hills", "glasshouse", "empty_classroom", "cloud_railway", "floating_houses",
            "moon_garden", "cloud_staircase"};
    /** Flat ground: the top block is here, you stand one above. The pockets' floors are at the same height. */
    public static final int GROUND = 128;
    public static final int SKY_FLOOR = 200;
    /** Fall this far from one of the places in the sky (into the cloud) and you are somewhere else. */
    public static final int SKY_FALL_Y = 98;
    /** The cloud sea's top, near enough, under the pockets. */
    public static final int CLOUD = 100;
    /** Below this, anywhere else, you've fallen out of the world: you're put back at the area's arrival. */
    public static final int VOID_Y = 9;
    /** One outdoor region, and half of one. */
    public static final int REGION = 768, HALF = REGION / 2;
    /** Past this, the pockets: one every POCKET_STEP along x, starting at POCKETS. */
    public static final int POCKETS_FROM = 900_000, POCKETS = 1_000_000, POCKET_STEP = 4096;
    private static final int[] POCKET_AREAS = {SKY, CORRIDOR, ROOM, HALLS, SKYHALL, INHILLS, GLASS, CLASS, RAIL, FLOAT, MOON, STAIRS};
    /** The outdoor regions, as a two by two square that repeats. */
    private static final int[] OUTDOORS = {HILLS, WIND, POPPY, LONELY};

    /** What stands at region (i, j): in each two by two square but the first, one of the four gives way to a rarer place. */
    public static int outdoor(int i, int j) {
        int slot = (i & 1) + 2 * (j & 1), I = i >> 1, J = j >> 1;
        if (I == 0 && J == 0) return OUTDOORS[slot];
        if (I == -1 && J == 0) return slot == 1 ? BEACH : OUTDOORS[slot];               // (the three nearest ones are next door to the Village Hills)
        if (I == 0 && J == -1) return slot == 2 ? MEADOW : OUTDOORS[slot];
        if (I == -1 && J == -1) return slot == 3 ? BALLOONS : OUTDOORS[slot];
        return slot == (int) (unit(I, J, 301) * 4) ? BEACH + (int) (unit(I, J, 302) * 3) : OUTDOORS[slot];
    }

    /** Somewhere else than {@code not}: a rarer place one time in four. */
    public static int somewhere(double u, double v, int not) {
        boolean rare = u < 0.25;
        int n = rare ? AREAS - FIRST : FIRST, k = (rare ? FIRST : 0) + Math.min(n - 1, (int) (v * n));
        return k != not ? k : rare ? (k - FIRST + 1) % n + FIRST : (k + 1) % n;
    }

    /** A place that a fall from the sky ends in the clouds of. */
    static boolean falls(int area) {
        return area == SKY || area == SKYHALL || area == RAIL || area == FLOAT || area == MOON || area == STAIRS;
    }

    // ------------------------------------------------------------------ which place is this?

    public static boolean pocket(double x) {
        return x >= POCKETS_FROM;
    }

    /** The pocket area nearest x (past {@link #POCKETS_FROM}). */
    /** The pockets that are out of doors, under a sky of their own. */
    public static boolean open(int area) { return area == FLOAT || area == MOON || area == RAIL || area == STAIRS || area == SKY; }

    static int pocketArea(double x) {
        return POCKET_AREAS[Math.max(0, Math.min(POCKET_AREAS.length - 1, (int) Math.round((x - POCKETS) / POCKET_STEP)))];
    }

    private static double warpX(double x, double z) {
        return x + 30 * Math.sin(z * 0.013 + 1) + 12 * Math.sin(z * 0.041) + 4 * Math.sin(z * 0.13 + x * 0.02);
    }

    private static double warpZ(double x, double z) {
        return z + 30 * Math.sin(x * 0.012 + 2) + 12 * Math.sin(x * 0.037 + 0.5) + 4 * Math.sin(x * 0.12 - z * 0.02);
    }

    /** The outdoor region a column belongs to: which square (i, j) of regions, and how far in from its edge. */
    public record Region(int i, int j, int area, double in) {
        public int cx() { return i * REGION; }
        public int cz() { return j * REGION; }
    }

    public static Region region(int x, int z) {
        double wx = warpX(x, z), wz = warpZ(x, z);
        int i = (int) Math.floor((wx + HALF) / REGION), j = (int) Math.floor((wz + HALF) / REGION);
        double in = Math.min(HALF - Math.abs(wx - i * (double) REGION), HALF - Math.abs(wz - j * (double) REGION));
        return new Region(i, j, outdoor(i, j), in);
    }

    public static int areaOf(double x, double z) {
        return pocket(x) ? pocketArea(x) : region((int) Math.floor(x), (int) Math.floor(z)).area;
    }

    /** The middle of an area (outdoors: the one nearest the origin). */
    public static int cx(int area) {
        for (int k = 0; k < POCKET_AREAS.length; k++) if (POCKET_AREAS[k] == area) return POCKETS + k * POCKET_STEP;
        return switch (area) {
            case WIND, LONELY -> REGION;
            case BEACH, BALLOONS -> -REGION;
            default -> 0;
        };
    }

    public static int cz(int area) {
        return area == POPPY || area == LONELY ? REGION : area == MEADOW || area == BALLOONS ? -REGION : 0;
    }

    public static int byName(String s) {
        for (int i = 0; i < AREAS; i++) if (IDS[i].equals(s)) return i;
        return -1;
    }

    // ------------------------------------------------------------------ chance

    private static long mix(long a, long b, long salt) {
        long h = a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    public static double unit(long a, long b, long salt) {
        return (mix(a, b, salt) >>> 11) * 0x1.0p-53;
    }

    /** Smooth noise, 0..1, about {@code size} blocks to a lump. */
    static double noise(double x, double z, double size, long salt) {
        double u = x / size, v = z / size;
        long i = (long) Math.floor(u), j = (long) Math.floor(v);
        double fu = u - i, fv = v - j;
        fu = fu * fu * (3 - 2 * fu);
        fv = fv * fv * (3 - 2 * fv);
        double a = unit(i, j, salt), b = unit(i + 1, j, salt), c = unit(i, j + 1, salt), d = unit(i + 1, j + 1, salt);
        return (a + (b - a) * fu) * (1 - fv) + (c + (d - c) * fu) * fv;
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ the ground

    /** No ground here at all: a drop to the clouds. */
    public static final int NOTHING = -1;
    /** The crater's shaft, straight down at the middle. */
    static final int SHAFT = 13;

    /** The rolling ground of the Village Hills with the crater not dug yet; flat everywhere else. */
    public static int natural(int x, int z) {
        return natural(region(x, z), x, z);
    }

    private static int natural(Region r, int x, int z) {
        if (r.area == BALLOONS) return GROUND + (int) Math.round(DreamWilds.hills(x, z) * smooth(r.in / 70));
        if (r.area != HILLS) return GROUND;
        double h = 5 + 6.5 * Math.sin(x * 0.019 + 0.6) * Math.cos(z * 0.016) + 4.0 * Math.sin((x + z) * 0.012 + 1.7) + 3.0 * Math.sin(x * 0.007 - z * 0.011 + 0.4);
        return GROUND + (int) Math.round(h * smooth(r.in / 110));
    }

    static double craterDistance(Region r, int x, int z) {
        DreamConfig c = DreamConfig.get();
        return Math.hypot(x + 0.5 - (r.cx() + c.craterX), z + 0.5 - (r.cz() + c.craterZ));
    }

    /** Inside the great crater (the way back to Motion)? */
    public static boolean inCrater(int x, int z) {
        if (pocket(x)) return false;
        Region r = region(x, z);
        return r.area == HILLS && craterDistance(r, x, z) <= DreamConfig.get().craterRadius;
    }

    /** The top block of the ground at (x, z) outdoors, or {@link #NOTHING}. */
    public static int ground(int x, int z) {
        return ground(region(x, z), x, z);
    }

    static int ground(Region r, int x, int z) {
        int n = natural(r, x, z);
        if (r.area == HILLS) {
            DreamConfig c = DreamConfig.get();
            double d = craterDistance(r, x, z);
            if (d >= c.craterRadius) return n;
            if (d < SHAFT) return NOTHING;
            double t = 1 - d / c.craterRadius;
            // a wide shallow bowl that steepens into a funnel
            return Math.max(8, (int) Math.round(n - (GROUND - 6) * (0.10 * t + 0.90 * Math.pow(t, 2.9)) * 1.18));
        }
        if (r.area == LONELY) return DreamOutdoors.hole(x - r.cx(), z - r.cz()) ? NOTHING : GROUND;
        if (r.area == BALLOONS) return n;
        if (r.area == BEACH) return GROUND - DreamWilds.sea(r, x - r.cx(), z - r.cz());
        if (r.area == MEADOW) return DreamWilds.flooded(r, x, z) ? GROUND - 1 : GROUND;
        if (r.area == WIND) return GROUND + DreamOutdoors.forest(r, x - r.cx(), z - r.cz());
        return GROUND;
    }

    // ------------------------------------------------------------------ the little white houses

    /** The Village Hills' house in grid square (gi, gj), or null: {middle x, middle z, floor y, quarter turns, roof (0 dark, 1 pale), lean in degrees}. */
    public static int[] hillHouse(int gi, int gj) {
        DreamConfig c = DreamConfig.get();
        int hs = Math.max(24, c.houseEvery);
        if (unit(gi, gj, 1) >= c.houseOdds) return null;
        int x = gi * hs + 10 + (int) (unit(gi, gj, 2) * (hs - 20)), z = gj * hs + 10 + (int) (unit(gi, gj, 3) * (hs - 20));
        if (pocket(x)) return null;
        Region r = region(x, z);
        if (r.area != HILLS || r.in < 24) return null;
        int lx = x - r.cx(), lz = z - r.cz();
        if (Math.hypot(lx, lz) < 26 || Math.hypot(lx - SLIT_HILLS_X, lz - SLIT_HILLS_Z) < 22) return null;
        double d = craterDistance(r, x, z);
        if (d < 48) return null;
        int lean = 0;
        if (d < c.craterRadius * 0.86) lean = 10 + (int) (unit(gi, gj, 6) * 26);
        else if (unit(gi, gj, 7) < 0.12) lean = 8 + (int) (unit(gi, gj, 6) * 14);
        int y = ground(r, x, z) - (lean > 0 ? 1 : 0);
        return new int[]{x, z, y, (int) (unit(gi, gj, 4) * 4), unit(gi, gj, 5) < 0.3 ? 1 : 0, lean};
    }

    // ------------------------------------------------------------------ slits

    /**
     * A gap a hand wide in a wall, three blocks high from (x, y, z); slip through it to {@code to}. {@code dir}: which way along z it leads
     * (you come at it from the other side). Outdoor slits stand in every region of their kind.
     */
    public record Slit(int area, int x, int y, int z, int to, int dir) {}

    public static final int SLIT_HILLS_X = -46, SLIT_HILLS_Z = 40;
    /** Lengths of the made places, in their own coordinates. */
    public static final int ROOM_BACK = 13, HALLS_HALF = 280;

    private static List<Slit> cached;
    private static DreamConfig cachedFor;

    public static List<Slit> slits() {
        DreamConfig c = DreamConfig.get();
        if (cached == null || cachedFor != c) {
            cached = List.of(
                    new Slit(HILLS, SLIT_HILLS_X, natural(SLIT_HILLS_X, SLIT_HILLS_Z) + 1, SLIT_HILLS_Z, SKY, 1),
                    new Slit(SKY, cx(SKY), SKY_FLOOR + 1, c.skyLength, CORRIDOR, 1),
                    new Slit(SKY, cx(SKY), SKY_FLOOR + 1, -2, HILLS, -1),
                    new Slit(CORRIDOR, cx(CORRIDOR), GROUND + 1, c.corridorLength, ROOM, 1),
                    new Slit(CORRIDOR, cx(CORRIDOR), GROUND + 1, -2, WIND, -1),
                    new Slit(ROOM, cx(ROOM) - 4, GROUND + 1, ROOM_BACK, LONELY, 1),
                    new Slit(ROOM, cx(ROOM) + 1, GROUND + 1, -1, CORRIDOR, -1),
                    new Slit(LONELY, cx(LONELY) + DreamOutdoors.FAR_HOUSE_A, GROUND + 1, cz(LONELY) + DreamOutdoors.FAR_HOUSE_B - 2, ROOM, -1),
                    new Slit(POPPY, cx(POPPY), GROUND + 1, cz(POPPY) + DreamOutdoors.trainEnd() + 5, HALLS, 1),
                    new Slit(HALLS, cx(HALLS), GROUND + 1, -HALLS_HALF, WIND, -1),
                    new Slit(HALLS, cx(HALLS), GROUND + 1, HALLS_HALF, CORRIDOR, 1),
                    new Slit(HALLS, cx(HALLS) + 10, GROUND + 1, -10, POPPY, -1),
                    new Slit(WIND, cx(WIND) + DreamVilla.SLIT_A, GROUND + 1, cz(WIND) + DreamVilla.SLIT_B, CORRIDOR, -1),
                    new Slit(MEADOW, cx(MEADOW) + DreamWilds.SLIT_A, GROUND + 1, cz(MEADOW) + DreamWilds.SLIT_B, GLASS, 1),
                    new Slit(SKYHALL, cx(SKYHALL), SKY_FLOOR + 1, DreamPockets.HALL, STAIRS, 1),
                    new Slit(SKYHALL, cx(SKYHALL), SKY_FLOOR + 1, -4, HILLS, -1),
                    new Slit(INHILLS, cx(INHILLS) - 20, GROUND + 1, DreamPockets.BIG, CLASS, 1),
                    new Slit(INHILLS, cx(INHILLS) + 24, GROUND + 1, -DreamPockets.BIG, HILLS, -1),
                    new Slit(GLASS, cx(GLASS), GROUND + 1, DreamPockets.GLASS_LONG, MOON, 1),
                    new Slit(GLASS, cx(GLASS), GROUND + 1, -DreamPockets.GLASS_LONG, MEADOW, -1),
                    new Slit(CLASS, cx(CLASS) - 3, GROUND + 1, DreamPockets.ROOMS * DreamPockets.ROOM, RAIL, 1),
                    new Slit(CLASS, cx(CLASS) - 3, GROUND + 1, 0, LONELY, -1),
                    new Slit(RAIL, cx(RAIL) - 6, DreamPockets.DECK + 2, DreamPockets.LINE + 12, FLOAT, 1),
                    new Slit(RAIL, cx(RAIL) - 6, DreamPockets.DECK + 2, -12, POPPY, -1),
                    new Slit(FLOAT, cx(FLOAT) + 4 * DreamPockets.APART, DreamPockets.ISLAND + 1, 6, INHILLS, 1),
                    new Slit(FLOAT, cx(FLOAT) - 4 * DreamPockets.APART, DreamPockets.ISLAND + 1, -6, BALLOONS, -1),
                    new Slit(MOON, cx(MOON), DreamPockets.GARDEN + 1, DreamPockets.GARDEN_R - 2, SKY, 1),
                    new Slit(MOON, cx(MOON), DreamPockets.GARDEN + 1, 2 - DreamPockets.GARDEN_R, GLASS, -1),
                    new Slit(STAIRS, cx(STAIRS), DreamPockets.STAIR_TOP + 1, 3, MOON, 1),
                    new Slit(STAIRS, cx(STAIRS) + 9, DreamPockets.STAIR_FOOT + 1, -4, SKYHALL, -1));
            cachedFor = c;
        }
        return cached;
    }

    /** Where a slit leads in region (i, j): the first of its kind always where the list says, one in four of the others to a rarer place with walls or sky. */
    public static Slit of(Slit s, int i, int j) {
        if (i * REGION == cx(s.area) && j * REGION == cz(s.area) || unit(i, j, 310 + s.area) >= 0.25) return s;
        int to = SKYHALL + (int) (unit(i, j, 330 + s.area) * (AREAS - SKYHALL));
        return new Slit(s.area, s.x, s.y, s.z, to, s.dir);
    }

    /** The slit {@code (x, y, z)} is inside, or null; every repeat of an outdoor region has its own. */
    public static Slit slitAt(double x, double y, double z) {
        int area = areaOf(x, z);
        double lx = x, lz = z;
        Region at = null;
        if (!pocket(x)) {
            Region r = region((int) Math.floor(x), (int) Math.floor(z));
            lx = x - r.cx() + cx(area);
            lz = z - r.cz() + cz(area);
            at = r;
        }
        for (Slit s : slits())
            if (s.area == area && Math.abs(lx - (s.x + 0.5)) < 0.5 && Math.abs(lz - (s.z + 0.5)) < 0.42) {
                int sy = area == HILLS ? natural((int) Math.floor(x), (int) Math.floor(z)) + 1 : s.y;
                if (y > sy - 1.2 && y < sy + 2.8) return at == null ? s : of(s, at.i, at.j);
            }
        return null;
    }

    // ------------------------------------------------------------------ where you land

    /** Where you stand when you arrive in an area, and which way you face. */
    public record Arrival(double x, double y, double z, float yaw) {}

    public static Arrival arrival(int area) {
        int cx = cx(area), cz = cz(area);
        DreamConfig c = DreamConfig.get();
        return switch (area) {
            case HILLS -> new Arrival(0.5, ground(0, 0) + 1, 0.5, (float) Math.toDegrees(Math.atan2(-c.craterX, c.craterZ)));
            case SKY -> new Arrival(cx + 0.5, SKY_FLOOR + 1, 3.5, 0);
            case CORRIDOR -> new Arrival(cx + 0.5, GROUND + 1, 4.5, 0);
            case ROOM -> new Arrival(cx + 0.5, GROUND + 1, 8.5, 160);
            case LONELY -> new Arrival(cx + 47.5, GROUND + 1, cz + 104.5, -78);
            case POPPY -> new Arrival(cx + 13.5, GROUND + 1, cz - 30.5, 24);
            case HALLS -> new Arrival(cx + 0.5, GROUND + 1, 0.5, 0);
            case BEACH -> new Arrival(cx - 8.5, GROUND + 1, cz - 34.5, -20);
            case MEADOW -> new Arrival(cx + 0.5, GROUND + 1, cz + 0.5, -52);
            case BALLOONS -> new Arrival(cx + 0.5, ground(cx, cz) + 1, cz + 0.5, 150);
            case SKYHALL -> new Arrival(cx + 0.5, SKY_FLOOR + 1, 2.5, 0);
            case INHILLS -> new Arrival(cx + 24.5, GROUND + 1, 6.5 - DreamPockets.BIG, 25);
            case GLASS -> new Arrival(cx + 0.5, GROUND + 1, 6.5, 0);
            case CLASS -> new Arrival(cx + 0.5, GROUND + 1, 4 * DreamPockets.ROOM + 9.5, -150);
            case RAIL -> new Arrival(cx - 5.5, DreamPockets.DECK + 2, 6.5, 10);
            case FLOAT -> new Arrival(cx + 0.5, DreamPockets.ISLAND + 1, -6.5, 0);
            case MOON -> new Arrival(cx + 0.5, DreamPockets.GARDEN + 1, 12.5 - DreamPockets.GARDEN_R, 0);
            case STAIRS -> new Arrival(cx + 9.5, DreamPockets.STAIR_FOOT + 1, 0.5, 0);
            default -> new Arrival(cx + 6.5, GROUND + 1, cz + 76.5, 180);
        };
    }
}
