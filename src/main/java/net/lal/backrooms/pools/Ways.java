package net.lal.backrooms.pools;

import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

import net.lal.backrooms.pools.Stack.Feature;
import net.lal.backrooms.pools.Stack.Planner;

/** The kinds of feature a region's stack of floors can have ({@link Stack}), in the order they are planned: the big ones first, then the ways between floors, the stairs last, since they must fit. */
public enum Ways {
    // ---- the atriums: at most one to a region
    ATRIUM(AtriumShapes::atrium, "an atrium", 8, 8, 2, 6, 5) {
        @Override
        int[] size(Random r) {
            return new int[]{8 + r.nextInt(3), 8 + r.nextInt(3)};
        }

        @Override
        void plan(Planner p, PoolConfig.FloorSet c) {
            atriums(p, c);
        }
    },
    DIVING(AtriumShapes::diving, "the Diving Tower", 8, 8, 3, 4, 1),
    CASCADE(AtriumShapes::cascade, "the Terraced Cascade", 12, 6, 2, 3, 1) {
        @Override
        int w(int span) {
            return span * 8 - 4;
        }
    },
    RIVER(AtriumShapes::river, "the Spiral River", 10, 10, 2, 3, 0.4),
    BRIDGES(AtriumShapes::bridges, "the Bridge Hall", 9, 8, 3, 5, 1),
    ESCALATORS(AtriumShapes::escalators, "the Escalator Atrium", 9, 7, 3, 5, 2.5),
    WATER_WALL(AtriumShapes::waterWall, "the Water Wall", 9, 7, 2, 3, 1),
    WATER_TOWER(AtriumShapes::tank, "the Water Tower", 8, 8, 3, 3, 0.4),
    SPIRAL_HALL(AtriumShapes::spiralHall, "the Spiral Stair Hall", 6, 6, 2, 6, 2.5),
    MOSAIC(AtriumShapes::mosaicAtrium, "the Mosaic Atrium", 9, 9, 2, 3, 1),
    // ---- the halls two or three floors high
    AQUEDUCT(AtriumShapes::aqueduct, "the Aqueduct Hall", 10, 9, 2, 2, -0.05),
    FLUMES(AtriumShapes::flumes, "the Flume Hub", 8, 8, 2, 2, -0.03),
    TWIN(AtriumShapes::twin, "a pool hall with a balcony", 9, 8, 2, 2, -0.12),
    TALL(AtriumShapes::tall, "a very tall hall", 8, 7, 2, 3, -0.05),
    SPECTATORS(AreaShapes::spectators, "the Spectator Hall", 10, 7, 2, 2, -0.08) {
        @Override
        int top(Planner p, int span) {
            return List.of(p.kinds()).indexOf(Floors.Kind.UPPER);
        }
    },
    BALLROOM(AreaShapes::ballroom, "the Underwater Ballroom", 9, 7, 2, 2, -0.02) {
        @Override
        int top(Planner p, int span) {
            return List.of(p.kinds()).indexOf(Floors.Kind.MAIN);
        }
    },
    // ---- the big areas of a single floor, and the floors they are on (Roof, Upper, Main, Lower, underCroft, Deep)
    THEATRE(AreaShapes::theatre, "the Synchronised Theatre", 9, 9, "UM", 0.4),
    REFLECTING(AreaShapes::reflecting, "the Reflecting Hall", 11, 5, "RU", 1),
    PLAZA(AreaShapes::plaza, "the Fountain Plaza", 8, 8, "RM", 1),
    GREENHOUSE(AreaShapes::greenhouse, "the Greenhouse Pool", 9, 7, "R", 0.4),
    ROOFTOP(AreaShapes::rooftop, "the Rooftop", 11, 9, "R", 1),
    NIGHT(AreaShapes::night, "the Night Pool", 8, 7, "LD", 0.4),
    HOTEL(AreaShapes::hotel, "the Hotel Pool", 9, 7, "UM", 0.4),
    GYM(AreaShapes::gym, "the Gymnasium Pool", 9, 6, "ML", 0.4),
    POLO(AreaShapes::polo, "the Water Polo Hall", 9, 6, "UM", 1),
    FLOODED(AreaShapes::flooded, "the Flooded Floor", 10, 9, "C", 1),
    DRY(AreaShapes::dry, "the Dry Floor", 10, 9, "L", 1),
    GRAND_CISTERN(AreaShapes::cistern, "the Grand Cistern", 13, 11, "D", 0.4),
    GLASS_TUNNEL(AreaShapes::tunnel, "the Underwater Tunnel", 9, 5, "ML", 0.4),
    ARCHES(AreaShapes::arches, "the blue arches", 9, 7, "CD", 1),
    PORTHOLES(AreaShapes::portholes, "the porthole pool", 9, 6, "M", 1),
    DRUM(AreaShapes::drum, "the round white hall", 6, 6, "U", 1),
    // ---- the small ones
    GROTTO(AreaShapes::grotto, "the Grotto", 6, 5, "LC", 1),
    HAMMAM(AreaShapes::hammam, "the Hammam", 5, 5, "ML", 0.4),
    ICE_BATH(AreaShapes::ice, "the Ice Bath", 4, 4, "L", 1),
    SAUNAS(AreaShapes::saunas, "the Sauna Row", 7, 3, "ML", 1),
    SPA(AreaShapes::spa, "the Spa Labyrinth", 7, 6, "UM", 1),
    SPLASH(AreaShapes::splash, "the Splash Pad", 5, 5, "RU", 1),
    HYDRO(AreaShapes::hydro, "the Hydrotherapy Pool", 6, 4, "ML", 1),
    CAFE(AreaShapes::cafe, "the Pool Cafe", 6, 5, "UM", 0.4),
    LIFT_LOBBY(AreaShapes::lobby, "the Elevator Lobby", 5, 3, "RUMLCD", 0.25),
    ORGAN(AreaShapes::organ, "the Pipe Organ Room", 6, 5, "CD", 0.4),
    GUARD_TOWER(AreaShapes::tower, "the Lifeguard Tower Room", 5, 5, "UM", 1),
    SHOP(AreaShapes::shop, "the Pool Shop", 3, 3, "M", 0.4),
    FIRST_POOL(AreaShapes::first, "the First Pool", 4, 4, "D", 0.06),
    PLASTER_TUNNEL(AreaShapes::plaster, "the plaster tunnel", 9, 3, "L", 1),
    // ---- the ways between floors
    /** A lift: a car in a tiled shaft, and doors on each of its floors. */
    LIFT(WayShapes::lift, true, "a lift", 3, 3, 0.10) {
        @Override
        int span(Planner p) {
            return 3 + p.r.nextInt(p.kinds().length - 2);
        }
    },
    /** A long ramp round a square well, half a step at a time. */
    RAMP(WayShapes::ramp, true, "a ramp", 7, 7, 0.16),
    /** Wide straight flights with a landing between them. */
    GRAND(WayShapes::grand, true, "the grand stairs", 10, 4, 0.35),
    /** A pool with a chrome ladder that goes on up through a round hole in the ceiling. */
    LADDER(WayShapes::ladder, true, "a pool ladder", 3, 3, 0.35),
    /** A tiled shaft full of water from one pool to another. */
    PLUNGE(WayShapes::plunge, true, "a plunge shaft", 5, 3, 0.16),
    /** A flume in a tube, down into a pool. */
    SLIDE(WayShapes::slide, false, "a slide", 5, 5, 0.22),
    /** A hole in the deck over deep water a floor below. */
    DROP(WayShapes::drop, false, "a drop", 4, 4, 0.18),
    /** A sheet of water over a weir, down into the basin of the floor below. */
    WATERFALL(WayShapes::waterfall, false, "a waterfall", 5, 4, 0.18),
    /** A crawlspace in the slab between two floors. */
    CRAWL(WayShapes::crawl, true, "a crawlspace", 6, 3, 0.45),
    /** A light well, seen through its glass. */
    WELL(WayShapes::well, false, "a light well", 3, 3, 0.35) {
        @Override
        int span(Planner p) {
            return 2 + p.r.nextInt(2);
        }
    },
    /** Square flights of stairs round a tiled core, two turns from floor to floor. */
    STAIRS(StairShapes::square, true, null, 3, 3, 1) {
        @Override
        void plan(Planner p, PoolConfig.FloorSet c) {
            for (int f = 0; f + 1 < p.kinds().length; f++) for (Ways w : p.r.nextDouble() < 0.7 ? new Ways[]{STAIRS, SPIRAL} : new Ways[]{SPIRAL, STAIRS}) if (p.put(w, 3, 3, f, f + 1)) break;
        }
    },
    /** A round stair, two turns from floor to floor. */
    SPIRAL(StairShapes::spiral, true, null, 3, 3, 0);

    /** How many kinds there are up to the last atrium, tall hall, big area and small area. */
    private static final int ATRIUMS = 10, TALLS = 16, BIG = 32, SMALL = 46;

    private final Consumer<Canvas> painter;
    private final boolean both;
    /** What /backrooms where calls it; null: a stairwell. */
    public final String title;
    final int w, d;
    /** How likely a region is to have one (or, for what joins two floors, twice what each pair of floors is); for an atrium, its share of them. */
    final double rate;
    /** The fewest and the most floors it can be on. */
    final int least, most;
    /** The letters of the floors an area is on; null: any. */
    private final String floors;

    Ways(Consumer<Canvas> painter, boolean both, String title, int w, int d, double rate) {
        this.painter = painter;
        this.both = both;
        this.title = title;
        this.w = w;
        this.d = d;
        this.rate = rate;
        least = most = 2;
        floors = null;
    }

    /** An atrium with its share of them, or (a rate under nothing) a tall hall with its own chance in a region. */
    Ways(Consumer<Canvas> painter, String title, int w, int d, int least, int most, double rate) {
        this.painter = painter;
        this.both = false;
        this.title = title;
        this.w = w;
        this.d = d;
        this.least = least;
        this.most = most;
        this.rate = Math.abs(rate);
        floors = null;
    }

    /** An area of one floor, with its share of those there. */
    Ways(Consumer<Canvas> painter, String title, int w, int d, String floors, double rate) {
        this.painter = painter;
        this.both = false;
        this.title = title;
        this.w = w;
        this.d = d;
        this.rate = rate;
        this.floors = floors;
        least = most = 1;
    }

    /** Its loop ({@link PoolSounds#SPACES}); null: that of the floor it is on. */
    String sound() {
        return switch (this) {
            case WATER_WALL, WATERFALL, CASCADE, FLUMES -> "waterfall";
            case AQUEDUCT, TWIN, TALL, SPECTATORS -> null;
            case BALLROOM, GLASS_TUNNEL -> "underwater";
            case GREENHOUSE -> "greenhouse";
            case ROOFTOP, PLAZA, SPLASH -> "open_air";
            case NIGHT, REFLECTING -> "mirror";
            case HOTEL, SHOP, GUARD_TOWER -> "hush";
            case DRY, FIRST_POOL -> "dry";
            case GRAND_CISTERN -> "cistern";
            case HAMMAM -> "steam";
            case ICE_BATH -> "ice";
            case SAUNAS -> "sauna";
            case SPA -> "whirlpools";
            case CAFE -> "counter";
            case LIFT, LIFT_LOBBY -> "lift";
            case ORGAN -> "organ";
            case PLUNGE, CRAWL -> "culvert";
            default -> ordinal() < ATRIUMS ? "atrium" : null;
        };
    }

    /** Whether it is an area of one floor. */
    public boolean area() {
        return ordinal() >= TALLS && ordinal() < SMALL;
    }

    /** Whether it can be on a floor of this kind. */
    public boolean likes(Floors.Kind k) {
        return floors == null || floors.indexOf("RUMLCD".charAt(k.ordinal())) >= 0;
    }

    /** Which floor its top is to be on, or under none: any. */
    int top(Planner p, int span) {
        return -1;
    }

    /** Areas on every floor: maybe a big one, and a small one or two, by their shares. */
    private static void areas(Planner p, int from, int to, double chance, PoolConfig.FloorSet c) {
        for (int f = 0; f < p.kinds().length; f++) {
            double all = 0;
            for (int k = from; k < to; k++) if (values()[k].likes(p.kinds()[f])) all += c.rate(values()[k]);
            if (p.r.nextDouble() >= chance * Math.min(1, all / 2.5)) continue;                      // (a floor with little to choose from has fewer, not more of the same)
            double x = p.r.nextDouble() * all;
            for (int k = from; k < to; k++) if (values()[k].likes(p.kinds()[f]) && (x -= c.rate(values()[k])) < 0) {
                p.put(values()[k], values()[k].w, values()[k].d, f, f);
                break;
            }
        }
    }

    /** One region in twelve has an atrium [ANSWER 23 Dec]: which one goes by their shares. */
    private static void atriums(Planner p, PoolConfig.FloorSet c) {
        if (p.r.nextDouble() >= c.atriums) return;
        for (int t = 0; t < 6; t++) {
            double all = 0;
            for (int k = 0; k < ATRIUMS; k++) all += c.rate(values()[k]);
            double x = p.r.nextDouble() * all;
            for (int k = 0; k < ATRIUMS; k++) if ((x -= c.rate(values()[k])) < 0) {
                if (values()[k].place(p)) return;
                break;
            }
        }
    }

    /** Puts one in, over as many floors as it likes (fewer are likelier), if there is room. */
    boolean place(Planner p) {
        int n = p.kinds().length, top = Math.min(most, n);
        if (least > n) return false;
        int s = least + (int) (Math.pow(p.r.nextDouble(), 1.6) * (top - least + 1)), t = p.r.nextInt(n - s + 1);
        if (top(p, s) >= 0) t = top(p, s);
        int[] q = size(p.r);
        return p.put(this, q == null ? w(s) : q[0], q == null ? d : q[1], t, t + s - 1);
    }

    /** How big it is, where that is not always the same. */
    int[] size(Random r) {
        return null;
    }

    int w(int span) {
        return w;
    }

    /** Whether you can go up it as well as down. */
    public boolean bothWays() {
        return both;
    }

    /** Whether it is one of the ways between floors, small enough to stand beside an open region. */
    public boolean small() {
        return ordinal() >= SMALL;
    }

    /** Whether you can get from its top floor to its bottom one by it at all. */
    public boolean joins() {
        return this != WELL && this != AQUEDUCT && this != TWIN && this != TALL && this != MOSAIC && this != WATER_WALL && this != SPECTATORS && this != BALLROOM && !area();
    }

    /** Whether a door may be beside this column against its walls. */
    public boolean door(Feature f, int u, int v) {
        return true;
    }

    /** For tests: how many floors a sample of it joins, and its top one. */
    public int sampleSpan() {
        return this == LIFT || this == WELL ? 3 : ordinal() < TALLS ? Math.max(least, Math.min(most, 3)) : area() ? 1 : 2;
    }

    public int sampleTop(int floors, int span) {
        if (this == SPECTATORS || this == BALLROOM) return this == BALLROOM ? 2 : 1;
        for (int f = 0; area() && f < floors; f++) if (likes(Floors.stack(floors)[f])) return f;
        return ordinal() % (floors - span + 1);
    }

    void paint(Canvas c) {
        painter.accept(c);
    }

    int span(Planner p) {
        return 2;
    }

    void plan(Planner p, PoolConfig.FloorSet c) {
        double chance = c.rate(this);
        if (ordinal() < ATRIUMS) return;                                                   // (planned together)
        if (ordinal() < TALLS) {
            if (p.r.nextDouble() < chance) place(p);
            return;
        }
        if (area()) {
            if (ordinal() == TALLS) {
                areas(p, TALLS, BIG, c.big, c);
                for (int k = 0; k < 2; k++) areas(p, BIG, SMALL, c.small, c);
            }
            return;
        }
        int n = p.kinds().length, s = Math.min(n, span(p));
        if (s > 2) {
            if (p.r.nextDouble() < chance) {
                int t = p.r.nextInt(n - s + 1);
                p.put(this, w, d, t, t + s - 1);
            }
        } else for (int f = 0; f + 1 < n; f++) if (p.r.nextDouble() < chance / 2) p.put(this, w, d, f, f + 1);
    }

    /** The lowest and the highest block it is made of. */
    int lowest(Feature f) {
        return f.bottom == f.stack.count - 1 ? f.lo - 44 : f.lo - 15;
    }

    int highest(Feature f) {
        return f.top == 0 ? f.hi + 44 : f.hi + 14;
    }
}
