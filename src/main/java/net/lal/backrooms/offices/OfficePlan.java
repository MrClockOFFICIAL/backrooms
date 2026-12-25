package net.lal.backrooms.offices;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The plan of one section (64 x 64) of one office floor: a pure function of the world's seed, the floor and the section, so next door can be asked for its plan without being built.
 * A section owns the wall on its west and north edges. A plan is drawn in two steps: {@link #inside} (rooms and the walls between them, which knows nothing of next door) and
 * {@link #of} (that, with the ways through to the four next door, chosen where both sides are clear).
 */
public final class OfficePlan {
    public static final int S = 64, CORE_W = 24, CORE_D = 20;
    /** What stands in a cell. STAIR and SHAFT are the core's, built by {@link OfficeRender} on their own. */
    public static final byte FREE = 0, WALL = 1, PILLAR = 2, GLASS = 3, LOW = 4, HIGH = 5, FILES = 6, STAIR = 7, SHAFT = 8, SOLID = 9, PROP = 10, HOLE = 11, HALL = 12;

    public enum Kind {
        VACANT(18, true), CUBES(18, false), FILING(10, false), GLASS(10, false), DOORS(16, false), SERVICE(9, false), MEETING(8, false),
        PILLARS(5, true), INTERIOR(4, false), ODD(5, false), DARK(4, true), DECAY(4, false), CORE(0, false),
        // rooms, set here and there among the rest: never what a whole part of a floor is
        BREAK(0, false), COPY(0, false), TRAINING(0, false), MAIL(0, false), RECEPTION(0, false), SERVER(0, false), EXECUTIVE(0, false), ARCHIVE(0, false), SUNKEN(0, false),
        // the newer ones [ANSWER 23 Dec], only on ground nobody had been near: working life, back of house, big spaces on one floor, and the corridor that shrinks
        CAFETERIA(0, false), CALLS(0, false), BOARDROOM(0, false), NURSE(0, false), MOTHERS(0, false), GYM(0, false), SUPPLY(0, false),
        BOILER(0, false), AIR(0, false), LOADING(0, false), SECURITY(0, false), PRINT(0, false), PHONES(0, false),
        GALLERY(0, false), PARKING(0, false), SHRINK(0, false),
        // and those through more than one floor (OfficeHalls)
        ATRIUM(0, false), MEZZANINE(0, false), AUDITORIUM(0, false);

        public final int weight;
        /** Runs on into the next room of its sort, with no door between. */
        public final boolean open;

        Kind(int weight, boolean open) { this.weight = weight; this.open = open; }
    }

    /** A room or an area: its walls are on x0, z0, x1 and z1, its floor inside them. */
    public static final class Area {
        public final Kind kind;
        public final int x0, z0, x1, z1;
        public boolean dark, decayed, tall, windows;
        /** A dice roll of its own, for its finishes. */
        public long roll;
        /** One of the very rare places: "window", "no_carpet", "department", "left_on", "endless", "sunken", and of the newer ones "lawn", "flooded", "sheets" and "seventies"; or null. */
        public String rare;

        Area(Kind kind, int x0, int z0, int x1, int z1) { this.kind = kind; this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; }

        public int w() { return x1 - x0 - 1; }

        public int d() { return z1 - z0 - 1; }
    }

    public final int floor, i, j;
    public final byte[][] cell = new byte[S][S];
    /** Which area a cell is in (an index in {@link #areas}). */
    public final short[][] area = new short[S][S];
    /** Cells nothing may stand in: doorways, and just inside them. */
    public final boolean[][] keep = new boolean[S][S];
    public final List<Area> areas = new ArrayList<>();
    /** Doorways with a door in them, and doors that are only shut doors in a wall: which one (1 wood, 2 dark red, 3 glass, 4 fire; + 10 if it's shut for good; + 20 if it stands open). */
    public final byte[][] door = new byte[S][S];
    /** An object: its first block, its height over the floor, and the way it faces (0 north, 1 east, 2 south, 3 west). */
    public record Thing(String name, int x, int y, int z, int f) {}

    public final List<Thing> things = new ArrayList<>();
    /** The big space that goes through this floor and others, or null. */
    public OfficeHalls.Hall hall;
    /** The core's corner, or null. */
    public int[] core;

    private OfficePlan(int floor, int i, int j) { this.floor = floor; this.i = i; this.j = j; }

    static long mix(long s, long... v) {
        for (long q : v) {
            s = (s ^ q * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
            s ^= s >>> 29;
        }
        s = s * 0x94D049BB133111EBL;
        return s ^ s >>> 32;
    }

    // ------------------------------------------------------------------ cores: one in every two sections by two, at the same place on every floor

    /** The section with a block of four's core in it. */
    public static int[] coreSection(long seed, int bi, int bj) {
        long h = mix(seed, bi, bj, 0xC02EL);
        return new int[]{bi * 2 + (int) (h & 1), bj * 2 + (int) (h >>> 1 & 1)};
    }

    /** Where in its section a core's north-west corner is, or null if the section has none. */
    public static int[] coreAt(long seed, int i, int j) {
        int bi = Math.floorDiv(i, 2), bj = Math.floorDiv(j, 2);
        int[] s = coreSection(seed, bi, bj);
        if (s[0] != i || s[1] != j) return null;
        long h = mix(seed, bi, bj, 0xC03EL);
        return new int[]{12 + 4 * (int) ((h >>> 8 & 0xFF) % 5), 12 + 4 * (int) ((h >>> 20 & 0xFF) % 5)};
    }

    /** The share of each floor that is dark, and decayed [DEFAULT]; the config sets them. */
    static final double[] DARK = {.05, .10, .35, .45, .80, .95}, DECAYED = {.02, .05, .20, .30, .60, .75};
    public static volatile int LIFTS_MOVE = 45, LIFTS_JAMMED = 25;
    public static final int MOVES = 0, JAMMED = 1, DEAD = 2;

    /** What a core's lift number n (0 to 2) is like [ANSWER 23 Dec: some really move, others are jammed open with a ladder in the shaft; DEFAULT: 45%, 25%, and the rest never open]. */
    public static int shaft(long seed, int i, int j, int n) {
        int q = (int) ((mix(seed, i, j, n, 0x11F7L) >>> 9) % 100 + 100) % 100;
        return q < LIFTS_MOVE ? MOVES : q < LIFTS_MOVE + LIFTS_JAMMED ? JAMMED : DEAD;
    }

    /** Whether a jammed lift's doors are the open ones on a floor (always on the first, so there's a way out at the bottom). */
    public static boolean ajar(long seed, int i, int j, int n, int floor) {
        return floor == 0 || (mix(seed, i, j, n, floor, 0xA7A2L) >>> 7 & 1) == 0;
    }

    /** Whether a core has the way out on the top floor. */
    public static boolean roofDoor(long seed, int i, int j) { return ROOF_DOOR_IN > 0 && Math.floorMod(mix(seed, i, j, 0x200FD0L) >>> 13, ROOF_DOOR_IN) == 0; }

    /** Holes through the floor in decayed parts, down to the one below: the middle of each (the hole is 2 x 2: that cell and the next each way). */
    public final List<int[]> holes = new ArrayList<>();
    /** Glowing doors to Liminal Home: {x, z of the wall cell, the way it faces}. */
    public final List<int[]> glowing = new ArrayList<>();
    /** The holes of the floor over this one. */
    public final List<int[]> under = new ArrayList<>();
    private static final int FLOORS = 6;
    /** One decayed area in so many has one; one core in so many has the door that leads out, on the top floor [DEFAULT both]. */
    public static volatile int HOLES_IN = 25, ROOF_DOOR_IN = 40;

    // ------------------------------------------------------------------ zones

    /** The kind most of the rooms round a section are: patches of about two and a half sections, different on every floor. */
    static Kind zone(long seed, int floor, int i, int j) {
        double best = 1e9;
        Kind k = Kind.VACANT;
        for (int a = Math.floorDiv(i, 3) - 1; a <= Math.floorDiv(i, 3) + 1; a++)
            for (int b = Math.floorDiv(j, 3) - 1; b <= Math.floorDiv(j, 3) + 1; b++) {
                Random r = new Random(mix(seed, floor, a, b, 0x20DEL));
                double x = a * 3 + r.nextDouble() * 3, z = b * 3 + r.nextDouble() * 3, d = (x - i) * (x - i) + (z - j) * (z - j);
                Kind q = pick(r, floor);
                if (d < best) { best = d; k = q; }
            }
        return k;
    }

    static Kind pick(Random r, int floor) {
        double[] w = new double[Kind.values().length];
        double all = 0;
        for (Kind k : Kind.values()) {
            w[k.ordinal()] = k.weight * (k == Kind.DARK || k == Kind.DECAY || k == Kind.PILLARS ? .4 + floor * .75 : 1);
            all += w[k.ordinal()];
        }
        double d = r.nextDouble() * all;
        for (Kind k : Kind.values()) if ((d -= w[k.ordinal()]) < 0) return k;
        return Kind.VACANT;
    }

    // ------------------------------------------------------------------ the rooms

    private static final java.util.Map<List<Object>, OfficePlan> INSIDES = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, .75f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<List<Object>, OfficePlan> e) { return size() > 160; }
    });

    /** The plans remembered are of other numbers now. */
    public static void forget() { INSIDES.clear(); }

    public static OfficePlan inside(long seed, int floor, int i, int j) {
        return INSIDES.computeIfAbsent(List.of(seed, floor, i, j), k -> draw(seed, floor, i, j));
    }

    private static OfficePlan draw(long seed, int floor, int i, int j) {
        OfficePlan p = new OfficePlan(floor, i, j);
        Random r = new Random(mix(seed, floor, i, j, 0x0FF1CEL));
        Kind zone = zone(seed, floor, i, j);
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) p.area[x][z] = -1;
        p.core = coreAt(seed, i, j);
        List<int[]> rects = new ArrayList<>();
        boolean endless = endless(seed, floor, i, j);
        if (endless) zone = Kind.VACANT;
        OfficeHalls.Hall hall = OfficeHalls.at(seed, i, j);
        if (hall != null && hall.on(floor)) p.hall = hall;
        if (p.core == null && p.hall == null) rects.add(new int[]{0, 0, S, S});
        else {                                                                         // four strips round the core, like a pinwheel
            int a = p.core != null ? p.core[0] : hall.x(), b = p.core != null ? p.core[1] : hall.z(), c = a + (p.core != null ? CORE_W : hall.w()), d = b + (p.core != null ? CORE_D : hall.d());
            if (r.nextBoolean()) {
                rects.add(new int[]{0, 0, c, b});
                rects.add(new int[]{c, 0, S, d});
                rects.add(new int[]{a, d, S, S});
                rects.add(new int[]{0, b, a, S});
            } else {
                rects.add(new int[]{a, 0, S, b});
                rects.add(new int[]{c, b, S, S});
                rects.add(new int[]{0, d, c, S});
                rects.add(new int[]{0, 0, a, d});
            }
        }
        double[] gloom = DARK, rot = DECAYED;
        for (int[] q : rects) if (endless) p.areas.add(new Area(Kind.VACANT, q[0], q[1], q[2], q[3])); else p.split(r, q, zone);
        for (Area a : p.areas) {
            a.roll = r.nextLong();
            a.dark = a.kind == Kind.DARK || r.nextDouble() < gloom[Math.min(5, floor)];
            a.decayed = a.kind == Kind.DECAY || r.nextDouble() < rot[Math.min(5, floor)];
            a.tall = a.kind.open || r.nextInt(5) == 0;
            a.windows = a.kind.open ? r.nextInt(5) < 3 : (a.kind == Kind.CUBES || a.kind == Kind.MEETING) && r.nextInt(5) == 0;
        }
        for (Area a : p.areas) {                                                         // the very rare places
            if (endless) { a.rare = "endless"; a.dark = a.decayed = a.windows = false; a.tall = true; continue; }
            if (a.kind == Kind.SUNKEN) { a.rare = "sunken"; a.dark = a.decayed = a.windows = false; a.tall = false; }
            else if (a.kind == Kind.CUBES && rare(r, RARE_DEPARTMENT)) { a.rare = "department"; a.dark = a.decayed = false; }
            else if (a.kind == Kind.DOORS && rare(r, RARE_LEFT_ON)) a.rare = "left_on";
            else if ((a.kind == Kind.VACANT || a.kind == Kind.MEETING) && rare(r, RARE_WINDOW)) { a.rare = "window"; a.windows = true; a.decayed = false; }
            else if (a.kind != Kind.SERVICE && a.w() > 14 && a.d() > 14 && rare(r, RARE_NO_CARPET)) a.rare = "no_carpet";
        }
        if (!endless && !old(i, j)) p.renew(new Random(mix(seed, floor, i, j, 0x2E3A5L)));
        for (int k = 0; k < p.areas.size(); k++) p.lay(k);
        if (endless) for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) if (p.cell[x][z] == WALL && x > 0 && z > 0) p.cell[x][z] = FREE;
        if (p.core != null) p.layCore(r);
        if (p.hall != null) p.layHall(r);
        for (int k = 0; k < p.areas.size(); k++) if (p.areas.get(k).kind != Kind.CORE && (p.hall == null || p.areas.get(k).kind != p.hall.kind())) p.fit(new Random(p.areas.get(k).roll), p.areas.get(k));
        p.join(r);
        return p;
    }

    /** One in so many of the areas each could be. [DEFAULT] The config sets them. */
    public static volatile int RARE_DEPARTMENT = 160, RARE_LEFT_ON = 220, RARE_WINDOW = 220, RARE_NO_CARPET = 260, RARE_SUNKEN = 900, RARE_ENDLESS = 30, ROOMS = 18;

    /** Blocks of ground somebody had been on, or next to, before the newer areas were made: they stay as they were planned. */
    public static volatile java.util.Set<Long> OLD = java.util.Set.of();

    public static long column(int i, int j) { return (long) i << 32 ^ j & 0xFFFFFFFFL; }

    static boolean old(int i, int j) { return !OLD.isEmpty() && OLD.contains(column(i, j)); }

    /** Of a hundred areas big enough, how many are one of the newer sorts; and one cubicle farm or empty floor in so many is one of the wrong places, each. [DEFAULT] The config sets them. */
    public static volatile int NEW_AREAS = 15, RARE_LAWN = 130, RARE_FLOODED = 130, RARE_SHEETS = 110, RARE_SEVENTIES = 110, RARE_SHRINK = 30;

    /** Some of the areas made into newer ones, by dice of their own, so everything else is as it was. */
    private void renew(Random r) {
        for (int k = 0; k < areas.size(); k++) {
            Area a = areas.get(k);
            int lo = Math.min(a.w(), a.d()), hi = Math.max(a.w(), a.d()), dice = r.nextInt(100);
            if (a.rare != null) continue;
            if ((a.kind == Kind.CUBES || a.kind == Kind.VACANT || a.kind == Kind.INTERIOR) && lo >= 14 && hi <= 40) {
                String q = rare(r, RARE_LAWN) ? "lawn" : rare(r, RARE_FLOODED) ? "flooded" : rare(r, RARE_SHEETS) ? "sheets" : rare(r, RARE_SEVENTIES) ? "seventies" : null;
                if (q != null) {
                    Area n = again(k, Kind.CUBES);
                    n.rare = q;
                    n.dark = n.decayed = n.windows = false;
                    n.tall = true;
                    n.roll |= 3;                                                             // (low cubicles, so it's seen from the door)
                    continue;
                }
            }
            if (hi >= 26 && lo >= 7 && lo <= 18 && rare(r, RARE_SHRINK)) { Area n = again(k, Kind.SHRINK); n.dark = n.decayed = n.windows = false; n.tall = true; continue; }
            if (dice >= NEW_AREAS || lo < 8) continue;
            List<Kind> can = new ArrayList<>();
            if (hi <= 17) can.addAll(List.of(Kind.NURSE, Kind.MOTHERS, Kind.SECURITY));
            if (lo >= 10 && hi <= 32) can.addAll(List.of(Kind.SUPPLY, Kind.BOARDROOM, Kind.PHONES, Kind.AIR, Kind.PRINT));
            if (lo >= 12 && hi <= 40) can.addAll(List.of(Kind.GYM, Kind.BOILER));
            if (lo >= 13 && hi <= 44) can.addAll(List.of(Kind.CAFETERIA, Kind.CALLS));
            if (lo >= 16 && hi <= 44) { can.add(Kind.LOADING); if (floor < 2) can.addAll(List.of(Kind.PARKING, Kind.PARKING)); }
            if (hi >= 24 && lo <= 16) can.addAll(List.of(Kind.GALLERY, Kind.GALLERY, Kind.GALLERY, Kind.GALLERY));
            if (can.isEmpty()) continue;
            Area n = again(k, can.get(r.nextInt(can.size())));
            n.tall = switch (n.kind) { case NURSE, MOTHERS, SECURITY, SUPPLY, PHONES -> false; default -> true; };
            n.windows = n.kind == Kind.GALLERY;
            if (n.kind == Kind.GALLERY) { n.dark = false; n.roll = n.roll & ~(3L << 32) | (long) ((n.w() >= n.d() ? 0 : 1) + (r.nextBoolean() ? 2 : 0)) << 32; }      // windows down a long side
        }
    }

    private Area again(int k, Kind to) {
        Area a = areas.get(k), n = new Area(to, a.x0, a.z0, a.x1, a.z1);
        n.dark = a.dark; n.decayed = a.decayed; n.tall = a.tall; n.windows = a.windows; n.roll = a.roll;
        areas.set(k, n);
        return n;
    }

    /** The big space's part of this floor: its walls, the atrium's with glass in them, and what can be walked on. */
    private void layHall(Random r) {
        int k = areas.size(), q = floor - hall.lo();
        Area a = new Area(hall.kind(), hall.x(), hall.z(), hall.x() + hall.w(), hall.z() + hall.d());
        a.roll = r.nextLong();
        a.tall = true;
        areas.add(a);
        lay(k);
        for (int x = a.x0; x <= a.x1; x++) for (int z = a.z0; z <= a.z1; z++) {
            boolean ex = x == a.x0 || x == a.x1, ez = z == a.z0 || z == a.z1;
            if (ex && ez) continue;
            if (ex || ez) { if (hall.kind() == Kind.ATRIUM && Math.floorMod(ex ? z - a.z0 : x - a.x0, 5) != 3) cell[x][z] = GLASS; continue; }
            int[] o = hall.own(x, z);
            cell[x][z] = OfficeHalls.cell(hall, q, o[0], o[1]);
            if (hall.kind() != Kind.AUDITORIUM && Math.abs(o[0] - 5) <= 2 && (Math.abs(o[1] - 8) <= 1 || Math.abs(o[1] - 18) <= 1) || hall.kind() == Kind.MEZZANINE && o[0] <= 4 && (o[1] >= 10 && o[1] <= 12 || o[1] >= 20 && o[1] <= 22)) keep[x][z] = true;
        }
    }

    /** How a corridor that shrinks is at one place along it (0 to 1 along): how far its walls are from the middle, and how high its ceiling is. */
    public static int ceiling(Area a, int x, int z) {
        int len = Math.max(a.w(), a.d()), u = a.w() >= a.d() ? x - a.x0 - 1 : z - a.z0 - 1;
        if ((a.roll & 4) != 0) u = len - 1 - u;
        double t = u / (double) (len - 1);
        return t < .3 ? 5 : t < .62 ? 4 : t < .9 ? 3 : 2;
    }

    private static boolean rare(Random r, int in) { return in > 0 && r.nextInt(in) == 0; }

    /** The floor that doesn't end: five sections by five with not a wall in them. */
    static boolean endless(long seed, int floor, int i, int j) {
        int a = Math.floorDiv(i, 12), b = Math.floorDiv(j, 12), x = Math.floorMod(i, 12), z = Math.floorMod(j, 12);
        if (RARE_ENDLESS <= 0 || a == 0 && b == 0) return false;
        Random r = new Random(mix(seed, floor, a, b, 0xE2D1E55L));
        if (r.nextInt(RARE_ENDLESS) != 0) return false;
        int u = r.nextInt(7), v = r.nextInt(7);
        return x >= u && x < u + 5 && z >= v && z < v + 5;
    }

    private static Kind room(Random r, boolean core) {
        int n = r.nextInt(100);
        return n < 22 ? Kind.BREAK : n < 42 ? Kind.COPY : n < 58 ? Kind.TRAINING : n < 66 ? Kind.MAIL : n < (core ? 84 : 72) ? Kind.RECEPTION : n < 90 ? Kind.SERVER : n < 95 ? Kind.EXECUTIVE : Kind.ARCHIVE;
    }

    private void split(Random r, int[] q, Kind zone) {
        int w = q[2] - q[0], d = q[3] - q[1];
        Kind k = r.nextInt(100) < 62 ? zone : pick(r, floor);
        int most = switch (k) { case VACANT, PILLARS, DARK -> 64; case CUBES, FILING, INTERIOR -> 36; case DOORS, GLASS, DECAY -> 32; case SERVICE -> 20; default -> 16; };
        boolean cut = Math.max(w, d) > most || Math.max(w, d) > 2.6 * Math.min(w, d) && Math.max(w, d) >= 24;
        if (cut) {
            boolean across = w > d || w == d && r.nextBoolean();
            int len = across ? w : d, at = 4 * Math.round((len * (.32f + r.nextFloat() * .36f)) / 4);
            at = Math.max(8, Math.min(len - 8, at));
            if (len >= 16) {
                split(r, across ? new int[]{q[0], q[1], q[0] + at, q[3]} : new int[]{q[0], q[1], q[2], q[1] + at}, zone);
                split(r, across ? new int[]{q[0] + at, q[1], q[2], q[3]} : new int[]{q[0], q[1] + at, q[2], q[3]}, zone);
                return;
            }
        }
        if (Math.min(w, d) < 12 && k != Kind.MEETING && k != Kind.ODD && k != Kind.SERVICE) k = r.nextBoolean() ? Kind.MEETING : Kind.SERVICE;
        if (Math.min(w, d) >= 12 && Math.max(w, d) <= 28 && !k.open) {
            if (rare(r, RARE_SUNKEN)) k = Kind.SUNKEN;
            else if (r.nextInt(100) < ROOMS) k = room(r, core != null);
        }
        areas.add(new Area(k, q[0], q[1], q[2], q[3]));
    }

    boolean in(int x, int z) { return x >= 0 && z >= 0 && x < S && z < S; }

    private void set(int x, int z, byte v) { if (in(x, z)) cell[x][z] = v; }

    private void lay(int k) {
        Area a = areas.get(k);
        for (int x = a.x0; x <= a.x1; x++)
            for (int z = a.z0; z <= a.z1; z++) {
                if (!in(x, z)) continue;
                boolean edge = x == a.x0 || z == a.z0 || x == a.x1 || z == a.z1;
                if (edge) cell[x][z] = WALL;
                if (!edge || area[x][z] < 0) area[x][z] = (short) k;
            }
    }

    /**
     * The core: two stairwells at its north corners, a lift lobby with three shafts between them, a corridor right through from west to east, and south of it the restrooms, the
     * janitor's closet and the riser cupboard.
     */
    private void layCore(Random r) {
        int k = areas.size(), a = core[0], b = core[1];
        Area c = new Area(Kind.CORE, a, b, a + CORE_W, b + CORE_D);
        c.dark = floor >= 4 && r.nextInt(3) > 0;
        c.decayed = floor >= 4;
        areas.add(c);
        lay(k);
        for (int x = 0; x <= CORE_W; x++)
            for (int z = 1; z < CORE_D; z++) {
                byte v = FREE;
                if (x == 0 || x == CORE_W) v = WALL;
                else if (z <= 9) {
                    if (x == 6 || x == 18) v = WALL;
                    else if (x < 6 || x > 18) v = z == 9 ? x == 3 || x == 21 ? FREE : WALL : STAIR;
                    else if (z <= 3) v = x == 10 || x == 14 ? WALL : SHAFT;
                    else if (z == 4) v = WALL;
                } else if (z == 13) v = x == 4 || x == 12 || x == 18 || x == 22 ? FREE : WALL;
                else if (z > 13 && (x == 8 || x == 16 || x == 20)) v = WALL;
                set(a + x, b + z, v);
                area[a + x][b + z] = (short) k;
            }
        for (int z = 10; z <= 11; z++) { gap(a, b + z); gap(a + CORE_W, b + z); }          // both ends of the corridor
        for (int z = 10; z <= 11; z++) { carve(a - 1, b + z, -1, 0); carve(a + CORE_W + 1, b + z, 1, 0); }
        for (int x : new int[]{3, 21}) { keep[a + x][b + 9] = keep[a + x][b + 10] = true; }
    }

    private void gap(int x, int z) {
        if (!in(x, z)) return;
        cell[x][z] = FREE;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (in(x + dx, z + dz)) keep[x + dx][z + dz] = true;
    }

    /** From just inside a doorway, straight on till there's floor. */
    private void carve(int x, int z, int dx, int dz) {
        for (int n = 0; in(x, z) && n < 24; n++, x += dx, z += dz) {
            boolean free = cell[x][z] == FREE;
            cell[x][z] = FREE;
            keep[x][z] = true;
            if (free && n > 0) return;
        }
    }

    /** Puts something in a cell if that leaves the cells round it joined to each other as they were (so nothing is ever closed off). */
    boolean put(int x, int z, byte v) {
        if (!in(x, z) || cell[x][z] != FREE || keep[x][z]) return false;
        int[][] ring = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
        boolean[] f = new boolean[8];
        for (int n = 0; n < 8; n++) f[n] = in(x + ring[n][0], z + ring[n][1]) && cell[x + ring[n][0]][z + ring[n][1]] == FREE;
        int runs = 0;                                                                    // groups of floor round it that touch one of its sides
        for (int n = 0; n < 8; n++) {
            if (!f[n] || f[(n + 7) % 8]) continue;
            boolean side = false;
            for (int m = 0; m < 8 && f[(n + m) % 8]; m++) side |= (n + m) % 2 == 1;
            if (side) runs++;
        }
        if (runs > 1) return false;
        cell[x][z] = v;
        return true;
    }

    // ------------------------------------------------------------------ what each kind has in it

    private void fit(Random r, Area a) {
        boolean along = a.w() >= a.d();                                                  // its long way is west to east
        int len = along ? a.w() : a.d(), deep = along ? a.d() : a.w();
        switch (a.kind) {
            case VACANT, PILLARS, DARK -> {
                int step = a.kind == Kind.PILLARS ? 6 : 8, size = a.kind == Kind.PILLARS ? 2 : 1;
                for (int x = a.x0 + 1; x < a.x1; x++) for (int z = a.z0 + 1; z < a.z1; z++) {
                    int gx = Math.floorMod(x, step), gz = Math.floorMod(z, step == 6 ? 7 : 8);
                    if (gx >= 4 && gx < 4 + size && gz >= 4 && gz < 5 && x > a.x0 + 2 && x < a.x1 - 2 && z > a.z0 + 2 && z < a.z1 - 2) set(x, z, PILLAR);
                }
            }
            case CUBES -> {
                boolean high = (a.roll & 3) == 0;
                for (int v = 3; v + 6 <= deep; v += 9)                                   // blocks of cubicles back to back, an aisle between the blocks
                    for (int u = 2; u + 4 <= len - 1; u += 4)
                        if (r.nextInt(12) > 0) cubicles(a, along, u, v, high ? HIGH : LOW);
            }
            case FILING -> {
                for (int v = 3; v < deep - 2; v += 4) for (int u = 2; u < len - 2; u++) if (u % 13 != 12) at(a, along, u, v, r.nextInt(30) == 0 ? FREE : FILES);
            }
            case GLASS -> {
                if (deep < 13) break;
                int v = 6;
                for (int u = 0; u < len; u++) at(a, along, u, v, GLASS);
                for (int u = 6; u < len - 4; u += 6) for (int q = 0; q < v; q++) at(a, along, u, q, WALL);
                for (int u = 2; u < len; u += 6) open(a, along, u, v, 1);
            }
            case DOORS, DECAY -> {
                if (deep < 10) break;
                int c = deep / 2 - 1;                                                    // the corridor is c .. c + 2
                for (int side = 0; side < 2; side++) {
                    int wall = side == 0 ? c - 1 : c + 3;
                    for (int u = 0; u < len; u++) at(a, along, u, wall, WALL);
                    int from = 0;
                    while (from < len) {
                        int n = 4 + r.nextInt(4), to = len - (from + n) < 5 ? len : from + n;
                        if (to < len) for (int q = side == 0 ? 0 : c + 4; q < (side == 0 ? c - 1 : deep); q++) at(a, along, to, q, WALL);
                        open(a, along, from + 1 + r.nextInt(Math.max(1, to - from - 2)), wall, 1);
                        from = to + 1;
                    }
                }
            }
            case SERVICE -> {
                int c = deep / 2 - 1, m = 3 + r.nextInt(Math.max(1, len - 8));
                for (int u = 0; u < len; u++) for (int v = 0; v < deep; v++) if (!(v >= c && v <= c + 2 || u >= m && u <= m + 2)) at(a, along, u, v, SOLID);
            }
            case INTERIOR -> {
                if (deep < 11) break;
                for (int u = 0; u < len; u++) at(a, along, u, 4, GLASS);
                open(a, along, len - 2, 4, 1);
                for (int u = 3; u + 4 < len - 2; u += 4) cubicles(a, along, u, 7, LOW);
            }
            case ODD -> {
                int n = Math.min(5, Math.min(len, deep) / 3);
                for (int u = 0; u < n; u++) for (int v = 0; v < n - u; v++) { at(a, along, u, v, SOLID); at(a, along, len - 1 - u, deep - 1 - v, SOLID); }
                int m = len / 2 - deep / 2;                                              // a wall set at 45 degrees across the middle, with a way through
                int gap = 2 + r.nextInt(Math.max(1, deep - 5));
                for (int v = 0; v < deep; v++) if (v != gap && v != gap + 1) { at(a, along, m + v, v, WALL); at(a, along, m + v + 1, v, WALL); }
            }
            case CAFETERIA -> {                                                              // the kitchen across one end, behind a counter
                for (int v = 0; v < deep; v++) at(a, along, 6, v, GLASS);
                at(a, along, 6, 0, WALL); at(a, along, 6, 1, WALL); at(a, along, 6, deep - 1, WALL); at(a, along, 6, deep - 2, WALL);
                open(a, along, 6, 1, 1);
            }
            case SUPPLY -> {                                                                 // a cage round everything but a strip by the door
                for (int u = 0; u < len; u++) at(a, along, u, 3, GLASS);
                open(a, along, len / 2, 3, 1);
            }
            case MOTHERS -> { if (len >= 11 && deep >= 7) for (int v = 0; v < deep - 2; v++) at(a, along, len / 2, v, WALL); }
            case BOARDROOM -> { if (deep >= 12) { for (int u = 0; u < len; u++) at(a, along, u, 3, GLASS); open(a, along, 1 + r.nextInt(3), 3, 1); } }
            case SHRINK -> {
                boolean back = (a.roll & 4) != 0;
                for (int u = 0; u < len; u++) {
                    double t = (back ? len - 1 - u : u) / (double) (len - 1);
                    double half = Math.max(.5, (Math.min(deep, 9) / 2.) * (1 - t * 1.12));
                    for (int v = 0; v < deep; v++) if (Math.abs(v - (deep - 1) / 2.) > half) at(a, along, u, v, SOLID);
                    else if (t >= .9) at(a, along, u, v, PROP);                              // (too low to go into)
                }
            }
            case LOADING -> {
                for (int u = 5; u < len - 4; u += 9) for (int v = deep - 7; v < deep - 5; v++) at(a, along, u, v, PILLAR);
            }
            case PARKING -> { for (int u = 9; u < len - 4; u += 10) at(a, along, u, deep / 2, PILLAR); }
            default -> {}
        }
    }

    /** A cell of an area counted along its long way (u) and across it (v). */
    private void at(Area a, boolean along, int u, int v, byte what) {
        int x = a.x0 + 1 + (along ? u : v), z = a.z0 + 1 + (along ? v : u);
        if (x > a.x0 && z > a.z0 && x < a.x1 && z < a.z1 && !keep[x][z]) set(x, z, what);
    }

    private void open(Area a, boolean along, int u, int v, int n) {
        for (int q = 0; q < n; q++) for (int s = -1; s <= 1; s++) {
            int x = a.x0 + 1 + (along ? u + q : v + s), z = a.z0 + 1 + (along ? v + s : u + q);
            if (x <= a.x0 || z <= a.z0 || x >= a.x1 || z >= a.z1) continue;
            cell[x][z] = FREE;
            keep[x][z] = true;
        }
    }

    /** Two cubicles back to back, four long: a partition down the middle and one at the end of each, open on the aisle. */
    private void cubicles(Area a, boolean along, int u, int v, byte what) {
        for (int q = 0; q < 4; q++) at(a, along, u + q, v + 2, what);
        for (int q = 0; q < 5; q++) at(a, along, u, v + q, what);
    }

    // ------------------------------------------------------------------ doors

    private int root(int[] up, int k) { while (up[k] != k) k = up[k]; return k; }

    private record Way(int x, int z, int dx, int dz) {}

    /** Doorways between the rooms: enough that every one can be walked to, by flooding from one and opening walls until everything is reached; then a few more. */
    private void join(Random r) {
        int[][] mark = new int[S][S];
        int n = 0;
        for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) if (cell[x][z] == FREE && mark[x][z] == 0) flood(mark, x, z, ++n);
        int[] up = new int[n + 1];
        for (int k = 0; k <= n; k++) up[k] = k;
        List<Way> ways = new ArrayList<>();
        for (int x = 2; x < S - 1; x++)
            for (int z = 2; z < S - 1; z++) {
                if (cell[x][z] != WALL && cell[x][z] != GLASS || core(x, z)) continue;
                if (mark[x - 1][z] > 0 && mark[x + 1][z] > 0) ways.add(new Way(x, z, 1, 0));
                if (mark[x][z - 1] > 0 && mark[x][z + 1] > 0) ways.add(new Way(x, z, 0, 1));
            }
        java.util.Collections.shuffle(ways, r);
        int left = 3 + r.nextInt(4);
        for (Way w : ways) {
            int a = mark[w.x - w.dx][w.z - w.dz], b = mark[w.x + w.dx][w.z + w.dz];
            boolean fresh = root(up, a) != root(up, b);
            Area p = areas.get(area[w.x - w.dx][w.z - w.dz]), q = areas.get(area[w.x + w.dx][w.z + w.dz]);
            boolean wide = p != q && p.kind.open && q.kind.open;
            if (!fresh && (p == q || left <= 0 || keep[w.x][w.z])) continue;
            if (!fresh) left--;
            up[root(up, a)] = root(up, b);
            int half = wide ? 7 : 0;
            for (int s = -half; s <= half; s++) {
                int x = w.x + w.dz * s, z = w.z + w.dx * s;
                if (x < 1 || z < 1 || x > S - 2 || z > S - 2 || core(x, z)) continue;
                if (s != 0 && (cell[x][z] != WALL || mark[x - w.dx][z - w.dz] == 0 || mark[x + w.dx][z + w.dz] == 0)) continue;
                gap(x, z);
            }
        }
        // a pocket with solid wall all round it: dug out to
        for (int again = 0; again < 40; again++) {
            int[][] m = new int[S][S];
            int[] from = null;
            for (int x = 1; x < S && from == null; x++) for (int z = 1; z < S; z++) if (cell[x][z] == FREE) { from = new int[]{x, z}; break; }
            int size = flood(m, from[0], from[1], 1);
            int[] lost = null, seen = null;
            for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) if (cell[x][z] == FREE && m[x][z] == 0 && lost == null) lost = new int[]{x, z};
            if (lost == null || size == 0) break;
            int far = Integer.MAX_VALUE;
            for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) if (m[x][z] == 1 && !core(x, z)) { int d = Math.abs(x - lost[0]) + Math.abs(z - lost[1]); if (d < far) { far = d; seen = new int[]{x, z}; } }
            if (seen == null) break;
            for (int x = lost[0]; x != seen[0]; x += Integer.signum(seen[0] - lost[0])) dig(x, lost[1]);
            for (int z = lost[1]; z != seen[1]; z += Integer.signum(seen[1] - lost[1])) dig(seen[0], z);
        }
    }

    private void dig(int x, int z) { if (!core(x, z) && cell[x][z] != HALL) { cell[x][z] = FREE; keep[x][z] = true; } }

    boolean core(int x, int z) {
        return core != null && x >= core[0] && x <= core[0] + CORE_W && z >= core[1] && z <= core[1] + CORE_D;
    }

    private int flood(int[][] mark, int x, int z, int n) {
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{x, z});
        mark[x][z] = n;
        int size = 0;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            size++;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = c[0] + d[0], b = c[1] + d[1];
                if (a < 1 || b < 1 || a >= S || b >= S || cell[a][b] != FREE || mark[a][b] != 0) continue;
                mark[a][b] = n;
                q.add(new int[]{a, b});
            }
        }
        return size;
    }

    // ------------------------------------------------------------------ next door

    /**
     * The ways through the wall on the west (or north) edge of a section, as cells along it: where both sides have floor against the wall. Two or three of them, two wide; and
     * where an open floor meets another, the wall is mostly not there. If the two never have floor at the same place, one way is cut through whatever is there.
     */
    static List<Integer> ways(long seed, int floor, int i, int j, boolean west) {
        OfficePlan me = inside(seed, floor, i, j), it = inside(seed, floor, west ? i - 1 : i, west ? j : j - 1);
        Random r = new Random(mix(seed, floor, i, j, west ? 0xD001L : 0xD002L));
        List<Integer> out = new ArrayList<>(), can = new ArrayList<>();
        boolean[] ok = new boolean[S];
        if (endless(seed, floor, i, j) && endless(seed, floor, west ? i - 1 : i, west ? j : j - 1)) { for (int t = 0; t < S; t++) out.add(t); return out; }
        for (int t = 1; t < S - 1; t++) {
            int mx = west ? 1 : t, mz = west ? t : 1, ox = west ? S - 1 : t, oz = west ? t : S - 1;
            ok[t] = me.cell[mx][mz] == FREE && it.cell[ox][oz] == FREE;
            if (ok[t] && me.areas.get(me.area[mx][mz]).kind.open && it.areas.get(it.area[ox][oz]).kind.open && t % 16 != 0) out.add(t);
        }
        for (int t = 1; t < S - 2; t++) if (ok[t] && ok[t + 1]) can.add(t);
        java.util.Collections.shuffle(can, r);
        int want = 2 + r.nextInt(2);
        for (int t : can) {
            if (want == 0) break;
            boolean near = false;
            for (int o : out) near |= Math.abs(o - t) < 10;
            if (near) continue;
            out.add(t);
            out.add(t + 1);
            want--;
        }
        if (out.isEmpty()) { int t = 8 + r.nextInt(S - 16); out.add(t); out.add(t + 1); }
        return out;
    }

    /** A section with its ways to next door, before anything stands in it. */
    private static OfficePlan joined(long seed, int floor, int i, int j) {
        OfficePlan in = inside(seed, floor, i, j), p = new OfficePlan(floor, i, j);
        for (int x = 0; x < S; x++) {
            System.arraycopy(in.cell[x], 0, p.cell[x], 0, S);
            System.arraycopy(in.area[x], 0, p.area[x], 0, S);
            System.arraycopy(in.keep[x], 0, p.keep[x], 0, S);
        }
        p.areas.addAll(in.areas);
        p.core = in.core;
        p.hall = in.hall;
        for (int t : ways(seed, floor, i, j, true)) { p.gap(0, t); p.carve(1, t, 1, 0); }
        for (int t : ways(seed, floor, i, j, false)) { p.gap(t, 0); p.carve(t, 1, 0, 1); }
        for (int t : ways(seed, floor, i + 1, j, true)) p.carve(S - 1, t, -1, 0);
        for (int t : ways(seed, floor, i, j + 1, false)) p.carve(t, S - 1, 0, -1);
        return p;
    }

    /** The holes in a floor: never in the lowest, always over clear floor (and never over another hole), so whoever goes through one lands. */
    static List<int[]> holes(long seed, int floor, int i, int j, OfficePlan p) {
        List<int[]> out = new ArrayList<>();
        if (floor < 1 || floor >= FLOORS || HOLES_IN <= 0) return out;
        Random r = new Random(mix(seed, floor, i, j, 0x401EL));
        OfficePlan under = null;
        List<int[]> below = List.of();
        for (int k = 0; k < inside(seed, floor, i, j).areas.size(); k++) {
            Area a = inside(seed, floor, i, j).areas.get(k);
            if (!a.decayed || a.kind == Kind.CORE || a.kind == Kind.SUNKEN || a.kind == Kind.AUDITORIUM || r.nextInt(HOLES_IN) != 0) continue;
            if (p == null) p = joined(seed, floor, i, j);
            if (under == null) { under = joined(seed, floor - 1, i, j); below = holes(seed, floor - 1, i, j, under); }
            for (int n = 0; n < 60; n++) {
                int x = 3 + r.nextInt(S - 7), z = 3 + r.nextInt(S - 7);
                boolean ok = true;
                for (int[] h : below) ok &= Math.abs(h[0] - x) > 3 || Math.abs(h[1] - z) > 3;
                for (int u = -1; u <= 2 && ok; u++) for (int v = -1; v <= 2 && ok; v++) ok = p.area[x + u][z + v] == k && p.cell[x + u][z + v] == FREE && !p.keep[x + u][z + v] && under.cell[x + u][z + v] == FREE && !under.core(x + u, z + v);
                if (!ok) continue;
                out.add(new int[]{x, z});
                break;
            }
        }
        return out;
    }

    /** A section's plan, with its ways to next door, its holes and everything in it. */
    public static OfficePlan of(long seed, int floor, int i, int j) {
        OfficePlan p = joined(seed, floor, i, j);
        p.holes.addAll(holes(seed, floor, i, j, p));
        List<int[]> over = holes(seed, floor + 1, i, j, null);
        for (int[] h : p.holes) for (int u = 0; u < 2; u++) for (int v = 0; v < 2; v++) p.cell[h[0] + u][h[1] + v] = HOLE;           // (floor all round it, so nothing is cut off)
        for (int[] h : over) for (int u = 0; u < 2; u++) for (int v = 0; v < 2; v++) p.keep[h[0] + u][h[1] + v] = true;
        p.under.addAll(over);
        OfficeRooms.furnish(p, new Random(mix(seed, floor, i, j, 0xF02L)));
        return p;
    }

    /** Which way the window in a cell of wall looks (into its area), or -1: runs of three and a post, where there's floor in front. */
    public int window(int x, int z) {
        Area a = areas.get(area[x][z]);
        if (!a.windows || cell[x][z] != WALL || door[x][z] != 0 || hall != null && x >= hall.x() && z >= hall.z() && x <= hall.x() + hall.w() && z <= hall.z() + hall.d()) return -1;
        int side = (int) (a.roll >>> 32 & 3);
        for (int n = 0; n < 2; n++, side = side + 2 & 3) {
            boolean on = switch (side) { case 0 -> z == a.z0; case 1 -> x == a.x0; case 2 -> z == a.z1; default -> x == a.x1; };
            int t = side % 2 == 0 ? x : z, lo = side % 2 == 0 ? a.x0 : a.z0, hi = side % 2 == 0 ? a.x1 : a.z1;
            if (!on || t <= lo + 1 || t >= hi - 1 || (t - lo) % 4 == 0) continue;
            int ix = x + (side == 1 ? 1 : side == 3 ? -1 : 0), iz = z + (side == 0 ? 1 : side == 2 ? -1 : 0);
            if (!in(ix, iz) || cell[ix][iz] != FREE && cell[ix][iz] != PROP) continue;
            return side == 0 ? 2 : side == 1 ? 1 : side == 2 ? 0 : 3;
        }
        return -1;
    }

    /** How much of a section's floor can be walked to from its first free cell, and how much there is (for the tests). */
    public int[] reach() {
        int all = 0, best = 0;
        int[][] m = new int[S][S];
        for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) if (cell[x][z] == FREE) { all++; if (m[x][z] == 0) best = Math.max(best, flood(m, x, z, 1)); }
        return new int[]{best, all};
    }
}
