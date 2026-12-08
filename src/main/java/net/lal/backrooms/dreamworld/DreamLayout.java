package net.lal.backrooms.dreamworld;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything in the Dreamworld is. Eight areas sit {@link #SPACING} apart along x (area i is centred on x = i * SPACING and owns
 * the strip round it). Everything here is a pure function of the config and the numbers below, so the builder, the links
 * between areas, the commands and the tests never disagree.
 */
public final class DreamLayout {
    private DreamLayout() {}

    public static final int HILLS = 0, SKY = 1, CORRIDOR = 2, ROOM = 3, LONELY = 4, POPPY = 5, HALLS = 6, WIND = 7, AREAS = 8;
    public static final int SPACING = 4096;
    public static final String[] NAMES = {"Village Hills", "Sky Platform", "Cornflower Corridor", "Wooden Room", "Lonely Houses", "Poppy Line",
            "Overgrown Halls", "Wind Farm City"};
    public static final String[] IDS = {"village_hills", "sky_platform", "cornflower_corridor", "wooden_room", "lonely_houses", "poppy_line",
            "overgrown_halls", "wind_farm"};
    /** The flat areas' floor: the top block is at FLOOR - 1... no: the ground block is at GROUND, you stand at GROUND + 1. */
    public static final int GROUND = 63;
    /** The Sky Platform's walkway floor. */
    public static final int SKY_FLOOR = 200;
    /** Below this, falling from the Sky Platform sends you elsewhere. */
    public static final int SKY_FALL_Y = 110;
    /** Below this, anywhere else, you've fallen out of the world: you're put back at the area's arrival. */
    public static final int VOID_Y = 12;

    public static int cx(int area) {
        return area * SPACING;
    }

    public static int areaOf(double x) {
        return Math.max(0, Math.min(AREAS - 1, Math.floorDiv((int) Math.floor(x) + SPACING / 2, SPACING)));
    }

    public static int byName(String s) {
        for (int i = 0; i < AREAS; i++) if (IDS[i].equals(s)) return i;
        return -1;
    }

    // ------------------------------------------------------------------ Village Hills: smooth rolling ground

    /** The hills, before houses and the hole: wide, smooth and gentle. */
    public static int natural(int x, int z) {
        double h = 66 + 6.0 * Math.sin(x * 0.021) * Math.cos(z * 0.017) + 4.0 * Math.sin((x + z) * 0.013 + 1.7)
                + 2.0 * Math.sin(x * 0.007 - z * 0.011 + 0.4) * 2.0;
        return (int) Math.round(h);
    }

    /** A flat pad for something that sits on the hills (a house, the slit): x0..x1, z0..z1 at height y. */
    public record Pad(int x0, int z0, int x1, int z1, int y) {
        public boolean has(int x, int z) {
            return x >= x0 && x <= x1 && z >= z0 && z <= z1;
        }
    }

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

    /** The Village Hills' house in grid square (gi, gj), or null. Footprint 9 x 7 from (x, z). */
    public static int[] hillHouse(int gi, int gj) {
        DreamConfig c = DreamConfig.get();
        if (unit(gi, gj, 1) >= c.houseChance) return null;
        int hs = c.houseSpacing;
        int x = gi * hs + 24 + (int) (unit(gi, gj, 2) * (hs - 48));
        int z = gj * hs + 24 + (int) (unit(gi, gj, 3) * (hs - 48));
        // keep the arrival and the hole's rim clear
        if (Math.abs(x) < 24 && Math.abs(z) < 24) return null;
        DreamConfig k = c;
        if (Math.hypot(x - k.pitX, z - k.pitZ) < k.pitRadius + 14) return null;
        if (Math.abs(x - SLIT_HILLS_X) < 14 && Math.abs(z - SLIT_HILLS_Z) < 14) return null;
        return new int[]{x, z, natural(x + 4, z + 3)};
    }

    /** The houses sunk into the hole's slopes: footprint 9 x 7 from (x, z), pad y. */
    public static List<int[]> pitHouses() {
        DreamConfig c = DreamConfig.get();
        List<int[]> l = new ArrayList<>();
        for (int i = 0; i < c.pitHouses; i++) {
            double a = i * 2 * Math.PI / Math.max(1, c.pitHouses) + 0.6;
            double r = c.pitRadius * (0.55 + 0.3 * unit(i, 9, 4));
            int x = (int) Math.round(c.pitX + Math.cos(a) * r) - 4, z = (int) Math.round(c.pitZ + Math.sin(a) * r) - 3;
            l.add(new int[]{x, z, pitGround(x + 4, z + 3) - 2});
        }
        return l;
    }

    // ------------------------------------------------------------------ the terraced hole (back to Motion)

    /** The ground at (x, z) inside the hole's terraces (concentric steps funnelling to a narrow shaft), or Integer.MIN_VALUE for the shaft itself. */
    public static int pitGround(int x, int z) {
        DreamConfig c = DreamConfig.get();
        double r = Math.hypot(x + 0.5 - c.pitX, z + 0.5 - c.pitZ);
        int base = natural(c.pitX, c.pitZ);
        if (r > c.pitRadius) return natural(x, z);
        if (r <= 3.5) return Integer.MIN_VALUE;
        int ring = (int) (r / 2);
        double t = 1.0 - (ring * 2.0) / c.pitRadius;
        int g = base - (int) Math.round(c.pitDepth * t * t);
        return Math.max(g, 5);
    }

    /** The ground one terrace further in, for filling the walls solid. */
    public static int pitInnerGround(int x, int z) {
        DreamConfig c = DreamConfig.get();
        double r = Math.hypot(x + 0.5 - c.pitX, z + 0.5 - c.pitZ);
        double rin = Math.max(0, r - 2.0);
        int ring = (int) (rin / 2);
        if (rin <= 3.5) return 3;
        double t = 1.0 - (ring * 2.0) / c.pitRadius;
        int base = natural(c.pitX, c.pitZ);
        return Math.max(base - (int) Math.round(c.pitDepth * t * t), 5);
    }

    public static boolean inPit(int x, int z) {
        DreamConfig c = DreamConfig.get();
        return Math.hypot(x + 0.5 - c.pitX, z + 0.5 - c.pitZ) <= c.pitRadius;
    }

    // ------------------------------------------------------------------ slits: a one-block-wide gap through a 3-thick wall

    /** A slit in a wall (the wall is 5 wide in x and 3 thick in z); stepping into the gap leads to {@code to}. */
    public record Slit(int area, int x, int y, int z, int to) {}

    public static final int SLIT_HILLS_X = -70, SLIT_HILLS_Z = 40;

    public static List<Slit> slits() {
        DreamConfig c = DreamConfig.get();
        List<Slit> l = new ArrayList<>();
        l.add(new Slit(HILLS, SLIT_HILLS_X, natural(SLIT_HILLS_X, SLIT_HILLS_Z) + 1, SLIT_HILLS_Z, SKY));
        l.add(new Slit(SKY, cx(SKY), SKY_FLOOR + 1, c.skyLength, CORRIDOR));
        l.add(new Slit(CORRIDOR, cx(CORRIDOR), GROUND + 1, c.corridorLength, ROOM));
        l.add(new Slit(ROOM, cx(ROOM), GROUND + 1, ROOM_STUB_END, LONELY));
        l.add(new Slit(LONELY, cx(LONELY) + 14, GROUND + 1, LONELY_HOUSE_Z, POPPY));
        l.add(new Slit(POPPY, cx(POPPY) + 9, GROUND + 1, c.carriages * 16 + 1, HALLS));
        l.add(new Slit(HALLS, cx(HALLS) + 6, GROUND + 1, -HALLS_HALF, WIND));
        l.add(new Slit(HALLS, cx(HALLS) + 6, GROUND + 1, HALLS_HALF - 3, CORRIDOR));
        l.add(new Slit(WIND, cx(WIND) + 60, GROUND + 1, 40, HILLS));
        return l;
    }

    /** The slit that leads out of an area at index i of the list above (the first for that area). */
    public static Slit slitOf(int area) {
        for (Slit s : slits()) if (s.area == area) return s;
        return null;
    }

    public static final int ROOM_STUB_END = 80, LONELY_HOUSE_Z = 1040, HALLS_HALF = 300;

    // ------------------------------------------------------------------ where you land

    /** Where you stand when you arrive in an area, and which way you face. */
    public record Arrival(double x, double y, double z, float yaw) {}

    public static Arrival arrival(int area) {
        int cx = cx(area);
        return switch (area) {
            case HILLS -> new Arrival(0.5, natural(0, 0) + 1, 0.5, 0);
            case SKY -> new Arrival(cx + 0.5, SKY_FLOOR + 1, 8.5, 0);
            case CORRIDOR -> new Arrival(cx + 0.5, GROUND + 1, 4.5, 0);
            case ROOM -> new Arrival(cx + 0.5, GROUND + 1, 3.5, 0);
            case LONELY -> new Arrival(cx - 30 + 0.5, GROUND + 1, 0.5, 90);
            case POPPY -> new Arrival(cx + 2.5, GROUND + 1, -6.5, 0);
            case HALLS -> new Arrival(cx + 6.5, GROUND + 1, 6.5, 0);
            default -> new Arrival(cx + 0.5, GROUND + 1, 70.5, 180);
        };
    }
}
