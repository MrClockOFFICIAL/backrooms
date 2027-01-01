package net.lal.backrooms.pools;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/**
 * {@code config/backrooms_poolrooms.json}: how the Deep Poolrooms' main floor is laid out [20 Dec redesign; every number is a [DEFAULT], the author gave none].
 * A missing, old (older {@code version}) or broken file falls back to these defaults and is written again with the new fields.
 */
public final class PoolConfig {
    public static final int VERSION = 5;
    /** Which layout this file has, so that old ones can be brought up to date. Not to be changed. */
    public int version = VERSION;

    /** "v4" builds new ground as a stack of floors, each a maze; "v3" as one floor of maze; "v2" as the open main floor it was before; "v1" as the old five levels. Ground already built always stays as it is. */
    public String layout = "v4";

    /** The two fogs [ANSWER 24 Dec]: how many hours spent in the poolrooms there are between them (0: never), how long they last, how long the warning is, what the chlorine does every two
     *  seconds (2: a heart), how much of that gets through a Dust Respirator, and whether it blurs your sight. */
    public Fog fog = new Fog();

    public static final class Fog {
        /** Hours spent in the poolrooms between two thick fogs, and between two leaks of chlorine (0: never). */
        public double hoursPerThick = 1, hoursPerChlorine = 4;
        /** Seconds a thick fog and a leak last, and how long the warning is. */
        public int thickSeconds = 180, chlorineSeconds = 90, warningSeconds = 10;
        /** What chlorine does every two seconds (2: a heart), and how much of that gets through a Dust Respirator (0 to 1). */
        public float damage = 2, respirator = 0.5f;
        /** Whether chlorine blurs your sight. */
        public boolean blur = true;
    }

    /** The stack of floors [23 Dec]. */
    public FloorSet floors = new FloorSet();
    /** No water drips through a ceiling in the poolrooms, but from the pipes that are meant to. False: the game's own drips. */
    public boolean noDrips = true;

    public static final class FloorSet {
        /** How many floors there are, 4 to 8. A world keeps the number it started with. */
        public int count = 6;
        /** How likely an area of 128 by 128 is to have an atrium. */
        public double atriums = 1 / 12.0;
        /** How likely each floor of such an area is to have one of the big areas, and each of two small ones. */
        public double big = 0.3, small = 0.24;
        /** How likely each kind of thing is, by its name in small letters; what is not named here keeps its own chance ({@link Ways}). */
        public java.util.Map<String, Double> rates = new java.util.TreeMap<>();

        double rate(Ways w) {
            Double v = rates.get(w.name().toLowerCase(java.util.Locale.ROOT));
            return v == null ? w.rate : v;
        }
    }

    /** The maze [22 Dec]. The numbers are the brief's where it gives any, else [DEFAULT]. A region keeps the ones it was planned with. */
    public Maze maze = new Maze();

    public static final class Maze {
        /** The most ways out of an ordinary room (1 to 4), the share of passages that end nowhere, the share of extra links that make loops, how far you can see (in blocks). */
        public int exits = 3;
        /** The share of passages that end nowhere, and of extra links that make loops (0 to 1). */
        public double deadEnds = 0.25, loops = 0.15;
        /** How far you can see at most, in blocks. */
        public int sightline = 28;
        /** Of a maze's rooms: how many are of the region's own family, how many are small, how many are lookalike junctions, how many are big halls. */
        public double ownFamily = 0.65, smallRooms = 0.22, junctions = 0.09, bigHalls = 0.06;
        /** How much of the ground may be passages (0 to 1): pool rooms are fitted in until it is no more [BRIEF 23 Dec "less halls, more pools"; ANSWER 23 Dec: about 30%, it was 62%]. 1: as it was.
         *  And how many stretches of passage have water in them (it was 0.45) [ANSWER 23 Dec; the number is a DEFAULT]. */
        public double hallways = 0.30, wetHallways = 0.70;
        /** How often a straight stretch of passage that is long enough is a low one, a flooded crawl culvert, an underwater passage, a catwalk over a channel, a stair up and over, or one-way. */
        public double lowPassages = 0.25, culverts = 0.15, underwaterPassages = 0.35, catwalks = 0.15, stairs = 0.15, oneWays = 0.10;
        /** One region of this many has a one-of-a-kind area (0: none), and how often it is each of them (weights). */
        public int uniqueEvery = 12;
        /** How often a one-of-a-kind area is each of them, next to the others. */
        public java.util.Map<String, Double> unique = weights();

        private static java.util.Map<String, Double> weights() {
            java.util.Map<String, Double> m = new java.util.LinkedHashMap<>();
            for (PoolMaze.Kind k : PoolMaze.Kind.values()) if (k.unique()) m.put(k.name().toLowerCase(java.util.Locale.ROOT), 1.0);
            return m;
        }

        /** Which one-of-a-kind area a region has, or null. The dark ones are under the main floor, so only where nothing else is ({@code deep}). */
        PoolMaze.Kind unique(double u, double which, boolean deep, Floors.Kind floor) {
            if (uniqueEvery <= 0 || u * uniqueEvery >= 1 || unique == null) return null;
            double sum = 0;
            for (PoolMaze.Kind k : PoolMaze.Kind.values()) if (fits(k, deep, floor)) sum += weight(k);
            which *= sum;
            for (PoolMaze.Kind k : PoolMaze.Kind.values()) if (fits(k, deep, floor) && (which -= weight(k)) < 0) return k;
            return null;
        }

        private static boolean fits(PoolMaze.Kind k, boolean deep, Floors.Kind floor) {
            return k.unique() && (floor == null ? deep || !k.below() : Floors.home(k) == floor);
        }

        private double weight(PoolMaze.Kind k) {
            Double w = unique.get(k.name().toLowerCase(java.util.Locale.ROOT));
            return w == null ? 1 : Math.max(0, w);
        }
        /** How often a region of an ordinary family could be one great pool hall instead of a maze; no two of them touch, so about one in nine is (it was 0.04: one in 13) (the lap hall, the drained pool and the like always are, unless two would touch). */
        public double openHalls = 0.60;
        /** How many great pool halls, 40 to 60 blocks wide, are in each region of the maze. With the open regions, about a quarter of the ground is large pools [ANSWER 23 Dec]. */
        public double greatHalls = 1.0;

        PoolMaze.Params params() {
            PoolMaze.Params p = new PoolMaze.Params();
            p.maxExits = Math.clamp(exits, 1, 4);
            p.sight = Math.clamp(sightline, 16, 64);
            p.deadEnds = Math.clamp(deadEnds, 0.0, 0.6);
            p.loops = Math.clamp(loops, 0.0, 0.5);
            p.own = Math.clamp(ownFamily, 0.0, 1.0);
            p.small = Math.clamp(smallRooms, 0.0, 0.9);
            p.great = Math.clamp(greatHalls, 0.0, 3.0);
            p.halls = Math.clamp(hallways, 0.0, 1.0);
            p.wet = Math.clamp(wetHallways, 0.0, 0.85);
            p.junction = Math.clamp(junctions, 0.0, 0.5);
            p.hall = Math.clamp(bigHalls, 0.0, 0.5);
            p.low = Math.clamp(lowPassages, 0.0, 1.0);
            p.culvert = Math.clamp(culverts, 0.0, 1.0);
            p.swim = Math.clamp(underwaterPassages, 0.0, 1.0);
            p.catwalk = Math.clamp(catwalks, 0.0, 1.0);
            p.stairs = Math.clamp(stairs, 0.0, 1.0);
            p.oneWay = Math.clamp(oneWays, 0.0, 1.0);
            return p;
        }
    }

    /** The objects [22 Dec]. How many (1: as made) in ordinary rooms, passages and big halls; how often a dead end, a closet or a corner has a little scene; and how often a scene is a wrong one. */
    public Objects objects = new Objects();

    public static final class Objects {
        /** Objects: how many there are in ordinary rooms, passages and big halls (1: as made); how often a corner has a little scene, and how often a scene is a wrong one (0 to 1). */
        public double rooms = 1, passages = 1, bigHalls = 0.3, scenes = 0.45, wrongScenes = 0.02;
    }

    /** Relative weights of the zone kinds on the main floor (stage 2 has three; the photo families and lore areas join them in later stages). */
    public double hall = 45, flood = 30, court = 25, tunnel = 20, vault = 20, terrace = 15, mint = 5;

    /** Stage 4, the rest of the photo families [DEFAULT, rarer than the first ones]: light corridors, narrow pool corridors, split-level channels, the dark deep, the infinity view.
     *  ({@code dark} is kept so old config files and old rolls still mean the same, but since [ANSWER 22 Dec] the dark is only below: its share of the main floor is pool halls.) */
    public double light = 14, narrow = 10, channels = 10, dark = 8, infinity = 2;

    /** Stage 4, lore areas on the main floor [DEFAULT]: tiled corridors, stepped basins, pillar forests, lap halls, drained pools, the long lane, children's pools, wave pools, bathhouses. */
    public double corridor = 10, basins = 8, forest = 8, lap = 6, drained = 3, lane = 3, children = 3, wave = 3, bath = 5;

    /** The weights in zone order (the order of the zone numbers in DeckLayout). */
    public double[] weights() {
        return new double[]{hall, flood, court, tunnel, vault, terrace, mint, light, narrow, channels, dark, infinity, corridor, basins, forest, lap, drained, lane, children, wave, bath};
    }

    /** The chance a bay of a pool hall has a sunk pool, and of a court bay being a raised platform, a sunken lounge or a basin (the rest are plain). */
    public double poolBay = 0.55, platform = 0.30, lounge = 0.25, basin = 0.20;

    /** Stage 5, between floors: the way out is in one region of this many [ANSWER 21 Dec: about one per 64]. */
    public int manholeEvery = 64;

    /** The chance a region (where its zone has room for one) has a lower floor, a deep basin, a glass floor, a walkway round its walls, a slide from the walkway, or a round terrace on a spiral stair [DEFAULT]. */
    public double lowerRate = 0.30, basinRate = 0.08, glassRate = 0.015, upperRate = 0.35, slideRate = 0.35, terraceRate = 0.6;

    /** Which kind a lower floor is (weights) [DEFAULT]. */
    public double plant = 25, service = 30, undercroft = 25, darkDeep = 20;

    /** The chance a 64-block cell of a dim area has its one odd thing [DEFAULT]. */
    public double stainRate = 1.0 / 300;

    public static boolean newLayout() {
        return !"v1".equalsIgnoreCase(get().layout);
    }

    /** Whether new ground is the stack of floors. */
    public static boolean floorLayout() {
        return mazeLayout() && !"v3".equalsIgnoreCase(get().layout);
    }

    public static boolean mazeLayout() {
        return newLayout() && !"v2".equalsIgnoreCase(get().layout);
    }

    private static PoolConfig INSTANCE;

    public static PoolConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    /** Test hook: forget what was read, so the next call reads the file again. */
    public static void reset() {
        INSTANCE = null;
    }

    /** A config read from text: null if it is not valid, is older than this version, or has weights that cannot be used. */
    public static PoolConfig fromJson(String s) {
        try {
            return parse(new java.io.StringReader(s));
        } catch (Exception e) {
            return null;
        }
    }

    static PoolConfig parse(Reader r) {
        Gson g = new Gson();
        PoolConfig c = g.fromJson(r, PoolConfig.class);
        if (c == null || c.version < VERSION || c.layout == null || c.maze == null || c.objects == null || c.floors == null) return null;
        double sum = 0;
        for (double w : c.weights()) {
            if (!(w >= 0)) return null;
            sum += w;
        }
        if (sum <= 0) return null;
        c.poolBay = Math.clamp(c.poolBay, 0.0, 1.0);
        c.manholeEvery = Math.clamp(c.manholeEvery, 1, 4096);
        for (double w : new double[]{c.plant, c.service, c.undercroft, c.darkDeep}) if (!(w >= 0)) return null;
        return c;
    }

    private static PoolConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_poolrooms.json");
        PoolConfig c = null;
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                c = parse(r);
            }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
        }
        boolean fresh = c == null;
        if (fresh) c = new PoolConfig();
        try {
            if (fresh) {
                Files.createDirectories(p.getParent());
                try (Writer w = Files.newBufferedWriter(p)) {
                    g.toJson(c, w);
                }
            }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't write {}", p, e);
        }
        return c;
    }
}
