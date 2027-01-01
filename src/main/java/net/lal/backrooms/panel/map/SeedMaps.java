package net.lal.backrooms.panel.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.clock.TownFind;
import net.lal.backrooms.clock.TownGen;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownWorks;
import net.lal.backrooms.collective.CollectiveGen;
import net.lal.backrooms.collective.plan.Gen;
import net.lal.backrooms.dreamworld.DreamGen;
import net.lal.backrooms.dreamworld.DreamLayout;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.LatticeGen;
import net.lal.backrooms.lattice.OosnaDen;
import net.lal.backrooms.lattice.Wreck;
import net.lal.backrooms.level94.MotionGen;
import net.lal.backrooms.level94.MotionPlan;
import net.lal.backrooms.longstair.Doors;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.StairGen;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeGen;
import net.lal.backrooms.pipes.Rooms;
import net.lal.backrooms.potholes.LotGen;
import net.lal.backrooms.potholes.plan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The maps of the levels that come straight out of the seed, chunk by chunk. */
final class SeedMaps {
    private SeedMaps() {}

    static void init() {
        Maps.source("clock", new Town());
        Maps.source("motion", new Motion());
        Maps.source("dreamworld", new Dream());
        Maps.source("lattice", new LatticeMap());
        Maps.source("level_64bit", new LongStairMap());
        Maps.source("pipe_dreams", new Pipes());
        Maps.source("potholes", new Potholes());
        Maps.source("collective", new Collective());
    }

    // ------------------------------------------------------------------ the Clock Dimension

    private static final class Town extends SliceMap {
        Town() { super("clock"); }

        @Override protected List<Floor> plans(ServerLevel L) {
            return List.of(new Floor("street", "The town", TownPlan.Y, 330, true), new Floor("tunnels", "Tunnels", TownWorks.TUNNEL, TownWorks.TUNNEL + 7),
                    new Floor("deep_1", "Deep tunnels, first", 122, 128), new Floor("bunker", "Deep tunnels and the bunker", 115, 121), new Floor("deep_3", "Deep tunnels, third", 108, 114),
                    new Floor("deep_4", "Deep tunnels, fourth", 101, 107), new Floor("deep_5", "Deep tunnels, lowest", 94, 100), new Floor("walks", "The Works, upper walks", TownWorks.WALK, 93),
                    new Floor("works", "The Works, floor", TownWorks.FLOOR, TownWorks.WALK - 1), new Floor("spring", "The mainspring", TownWorks.SPRING, TownWorks.FLOOR - 1));
        }

        @Override public List<Kind> kinds() { return List.of(new Kind("place", "Buildings and places", "place", STAR, false, false), new Kind("district", "Districts", "star", 0xFFD98F4F, false, false)); }
        @Override public int size(int detail) { return detail == 0 ? 512 : 64; }
        @Override protected Blocks chunk(long seed, int cx, int cz) { return TownGen.look(seed, cx, cz); }

        @Override protected List<Mark> places(ServerLevel L) {
            List<Mark> out = new ArrayList<>();
            for (String t : TownFind.things()) for (Map.Entry<BlockPos, String> e : TownFind.find(L, t, BlockPos.ZERO).entrySet())
                out.add(new Mark(TownFind.district(t) ? "district" : "place", Level0Map.words(t), e.getKey()));
            return out;
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            TownPlan p = TownPlan.of(seed);
            if (floor == 0) coarse(c, 2, (x, z) -> switch (p.ground(x, z)) {
                case TownPlan.ROAD, TownPlan.LINE -> 0xFF4B4C52;
                case TownPlan.KERB, TownPlan.WALK, TownPlan.PAVED, TownPlan.COURT, TownPlan.GATEWAY -> 0xFF8C8A84;
                case TownPlan.WATER -> 0xFF2E6381;
                case TownPlan.PATH -> 0xFFA39770;
                case TownPlan.HOUSE -> tint;
                case TownPlan.RIM, TownPlan.FENCE -> 0xFFC9BFA8;
                case TownPlan.YARD -> 0xFF5F7C4C;
                case TownPlan.OUT -> 0xFF46603B;
                default -> 0xFF54704A;
            });
            else coarse(c, 4, (x, z) -> {                                           // (what's over it, faintly)
                byte g = p.ground(x, z);
                return g == TownPlan.OUT ? 0 : TownPlan.street(g) ? 0xFF2A2B31 : 0xFF202127;
            });
        }
    }

    // ------------------------------------------------------------------ Motion

    private static final class Motion extends SliceMap {
        Motion() { super("motion"); }

        @Override protected List<Floor> plans(ServerLevel L) { return List.of(new Floor("ground", "The town and the hills", MotionPlan.GROUND + 1, 180, true)); }
        @Override public List<Kind> kinds() { return List.of(new Kind("place", "Places", "star", STAR, false, false), new Kind("odd", "Odd things on the hills", "place", 0xFFD98FBF, false, false)); }
        @Override public int size(int detail) { return detail == 0 ? 448 : 64; }                            // (four of its cells)
        @Override protected Blocks chunk(long seed, int cx, int cz) { return MotionGen.look(seed, cx, cz); }

        @Override protected List<Mark> places(ServerLevel L) {
            return List.of(new Mark("place", "The town square", new BlockPos(0, 65, 0)), new Mark("place", "The castle on the glass mountain", new BlockPos(MotionPlan.CASTLE_X, 65 + MotionPlan.CONE_H, MotionPlan.CASTLE_Z)),
                    new Mark("place", "The fun-house", new BlockPos(MotionPlan.PIT_X, 65, MotionPlan.PIT_Z)));
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            MotionPlan p = MotionPlan.of(seed);
            MotionPlan.Near n = p.near(c.x0 - 1, c.z0 - 1, c.x0 + c.size, c.z0 + c.size);
            coarse(c, 4, (x, z) -> {
                if (p.road(x, z) < 4.5) return 0xFF5B5A62;
                if (Math.hypot(x - MotionPlan.CASTLE_X, z - MotionPlan.CASTLE_Z) < MotionPlan.CONE_R) return 0xFF9DC6D6;
                return Canvas.shade(0xFF5E8F45, Math.clamp(.8 + (int) ((n.height(x + .5, z + .5) - MotionPlan.GROUND) / 3) * .06, .7, 1.35));
            });
            int C = MotionPlan.CELL;
            for (int i = Math.floorDiv(c.x0, C) - 1; i <= Math.floorDiv(c.x0 + c.size, C) + 1; i++) for (int j = Math.floorDiv(c.z0, C) - 1; j <= Math.floorDiv(c.z0 + c.size, C) + 1; j++) {
                MotionPlan.Spot s = p.cell(i, j).spot();
                if (s == null || s.kind() == MotionPlan.Kind.NONE || s.kind() == MotionPlan.Kind.TREE) continue;
                c.box(s.x() - 6, s.z() - 6, s.x() + 6, s.z() + 6, 0xFFE4D6B8);
            }
            marks(c, seed, floor, known);
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) {
            MotionPlan p = MotionPlan.of(seed);
            int C = MotionPlan.CELL;
            for (int i = Math.floorDiv(c.x0, C) - 1; i <= Math.floorDiv(c.x0 + c.size, C) + 1; i++) for (int j = Math.floorDiv(c.z0, C) - 1; j <= Math.floorDiv(c.z0 + c.size, C) + 1; j++) {
                MotionPlan.Spot s = p.cell(i, j).spot();
                if (s == null) continue;
                String t = switch (s.kind()) {
                    case TOWER -> "A tower"; case BEDROOM -> "A bedroom"; case LONE_WALL -> "A wall by itself"; case PARKED -> "Something parked"; case CELLAR -> "A cellar"; case POND -> "A pond";
                    default -> null;
                };
                if (t != null) c.point("odd", t, s.x() + .5, s.y() + 1, s.z() + .5);
            }
        }
    }

    // ------------------------------------------------------------------ the Dreamworld

    private static final class Dream extends SliceMap {
        private static final int[] LAND = {0xFF6E9E57, 0xFF9CC4E0, 0, 0, 0xFF7C9A62, 0xFFB9574B, 0, 0xFFA7B79A, 0xFFE0CF9A, 0xFF86AA5C, 0xFF9BBF74};

        Dream() { super("dreamworld"); }

        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            out.add(new Floor("land", "Outdoors", DreamLayout.GROUND + 1, DreamLayout.SKY_FLOOR + 60, true));
            for (int a = 0; a < DreamLayout.AREAS; a++) if (DreamLayout.pocket(DreamLayout.cx(a)))
                out.add(new Floor(DreamLayout.IDS[a], DreamLayout.NAMES[a], (int) Math.min(DreamLayout.GROUND + 1, DreamLayout.arrival(a).y()), DreamLayout.SKY_FLOOR + 60, DreamLayout.open(a), new int[]{DreamLayout.cx(a), DreamLayout.cz(a)}));
            return out;
        }

        @Override public List<Kind> kinds() { return List.of(new Kind("area", "Areas", "star", STAR, false, false), new Kind("hole", "The hole back to Motion", "down", DOWN, false, false)); }
        @Override public int size(int detail) { return detail == 0 ? 512 : 64; }
        @Override protected Blocks chunk(long seed, int cx, int cz) { return DreamGen.look(seed, cx, cz); }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            if (!DreamLayout.pocket(c.x0 + c.size / 2)) coarse(c, 8, (x, z) -> LAND[Math.min(LAND.length - 1, DreamLayout.region(x, z).area())]);
            marks(c, seed, floor, known);
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) {
            if (DreamLayout.pocket(c.x0 + c.size / 2)) {
                for (int a = 0; a < DreamLayout.AREAS; a++) if (DreamLayout.pocket(DreamLayout.cx(a))) { var p = DreamLayout.arrival(a); c.point("area", DreamLayout.NAMES[a], p.x(), p.y(), p.z()); }
                return;
            }
            int R = DreamLayout.REGION;
            for (int i = Math.floorDiv(c.x0 + R / 2, R); i <= Math.floorDiv(c.x0 + c.size + R / 2, R); i++) for (int j = Math.floorDiv(c.z0 + R / 2, R); j <= Math.floorDiv(c.z0 + c.size + R / 2, R); j++)
{
                int a = DreamLayout.outdoor(i, j);
                boolean first = DreamLayout.cx(a) == i * R && DreamLayout.cz(a) == j * R;                 // (the one /backrooms go takes you to: where it puts you)
                c.point("area", DreamLayout.NAMES[a], first ? DreamLayout.arrival(a).x() : i * R, DreamLayout.GROUND + 1, first ? DreamLayout.arrival(a).z() : j * R);
            }
            var dc = net.lal.backrooms.dreamworld.DreamConfig.get();
            if (floor == 0) c.point("hole", "The hole back to Motion", dc.craterX, DreamLayout.GROUND, dc.craterZ);
        }
    }

    // ------------------------------------------------------------------ the Lattice

    private static final class LatticeMap extends SliceMap {
        LatticeMap() { super("lattice"); }

        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            for (int k = Math.floorDiv(Lattice.MAX_Y - 13, Lattice.PERIOD); k >= 0; k--) { int y = k * Lattice.PERIOD + 12; out.add(new Floor("y" + y, "Beams at " + y, y, y + Lattice.PERIOD - 1)); }
            return out;
        }

        @Override public List<Kind> kinds() { return List.of(new Kind("wreck", "Wrecks", "place", STAR, false, false), new Kind("den", "The den", "skull", 0xFFE5484D, false, true)); }
        @Override public int size(int detail) { return detail == 0 ? 480 : 48; }
        @Override protected Blocks chunk(long seed, int cx, int cz) { return LatticeGen.look(seed, cx, cz); }

        @Override protected List<Mark> places(ServerLevel L) {
            int[] o = OosnaDen.origin(L.getSeed());
            return List.of(new Mark("den", "The den", new BlockPos(o[0] + 60, o[1] + 2, o[2] + 60)));
        }

        @Override protected int colour(byte w) { return w == DROP ? 0xFF0D0E12 : super.colour(w); }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            int P = Lattice.PERIOD;
            c.fill(0, 0, c.size, c.size, 0xFF0D0E12);
            for (int q = 0; q < c.size; q += P) { c.fill(q + 2, 0, 8, c.size, mix(tint, 0xFF1C1E24, .55)); c.fill(0, q + 2, c.size, 8, mix(tint, 0xFF1C1E24, .55)); }
            for (int a = 0; a < c.size; a += P) for (int b = 0; b < c.size; b += P) c.fill(a, b, 12, 12, mix(tint, 0xFF1C1E24, .3));
            marks(c, seed, floor, known);
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) {
            int E = Wreck.EVERY;
            for (int i = Math.floorDiv(c.x0, E) - 1; i <= Math.floorDiv(c.x0 + c.size, E); i++) for (int k = Math.floorDiv(c.z0, E) - 1; k <= Math.floorDiv(c.z0 + c.size, E); k++) {
                Wreck.Spot s = Wreck.in(seed, i, k);
                point(c, floor, "wreck", "A wreck", s.x(), s.y(), s.z());
            }
        }
    }

    // ------------------------------------------------------------------ 64-bit Integer

    private static final class LongStairMap extends SliceMap {
        LongStairMap() { super("level_64bit"); }

        @Override protected List<Floor> plans(ServerLevel L) {
            return List.of(new Floor("room", "The Starting Room", 0, LongStair.ROOM_H - 1), new Floor("stairs", "The staircases", 0, 255, false, new int[]{LongStair.COLUMNS_X, 0}),
                    new Floor("doors", "Behind the doors", Doors.Y, Doors.Y + 60, false, new int[]{Doors.X, 0}));
        }

        @Override public List<Kind> kinds() { return List.of(new Kind("place", "Places", "star", STAR, false, false)); }
        @Override public int size(int detail) { return detail == 0 ? 512 : 64; }
        @Override protected boolean on(Floor f, int cx, int cz) { return f.at() == null ? cx * 16 < LongStair.ROOM_END : Math.abs(cx * 16L - f.at()[0]) < 4096; }
        @Override protected Blocks chunk(long seed, int cx, int cz) { return StairGen.look(cx, cz); }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            if (floor == 0) {
                c.fill(0, 0, c.size, c.size, colour(FLOOR));
                int P = LongStair.PILLARS;
                for (int x = Math.floorDiv(c.x0, P) * P; x <= c.x0 + c.size; x += P) for (int z = Math.floorDiv(c.z0, P) * P; z <= c.z0 + c.size; z += P) c.box(x - 2, z - 2, x + 1, z + 1, colour(WALL));
                c.box(-18, -18, 17, 17, colour(DROP));
            } else if (floor == 1) {
                int G = LongStair.COLUMN_GAP;
                for (int z = Math.floorDiv(c.z0, G) * G; z <= c.z0 + c.size + G; z += G) c.frame(LongStair.COLUMNS_X - 48, z - 48, LongStair.COLUMNS_X + 47, z + 47, 6, colour(WALL));
            } else c.fill(0, 0, c.size, c.size, mix(tint, 0xFF1C1E24, .85));
            marks(c, seed, floor, known);
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) {
            if (floor == 0) c.point("place", "The staircase", 0, 0, 0);
            else if (floor == 1) for (int z = Math.floorDiv(c.z0, LongStair.COLUMN_GAP) * LongStair.COLUMN_GAP; z <= c.z0 + c.size; z += LongStair.COLUMN_GAP) c.point("place", "A staircase somebody is on, when there is one", LongStair.COLUMNS_X, 0, z);
        }
    }

    // ------------------------------------------------------------------ Pipe Dreams

    private static final class Pipes extends SliceMap {
        Pipes() { super("pipe_dreams"); }

        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            for (int d = 0; d < Maze.DEPTHS; d++) out.add(new Floor("depth_" + (d + 1), d == 0 ? "Depth 1 (top)" : "Depth " + (d + 1), Maze.floorY(d), Maze.floorY(d) + Maze.PITCH - 3));
            return out;
        }

        @Override public String climbs() { return "down"; }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("room", "Rooms", "place", 0xFFC9A66B, true, false), new Kind("big", "Digs and garages", "star", STAR, false, false), new Kind("mill", "The way to the Fisher Mill", "exit", 0xFFC9604A, false, false),
                    new Kind("down", "Ways down", "down", DOWN, true, false), new Kind("up", "Ways up", "up", 0xFFD9C35A, true, false));
        }

        @Override public int size(int detail) { return detail == 0 ? 8 * Maze.S : Maze.S; }
        @Override protected Blocks chunk(long seed, int cx, int cz) { return PipeGen.look(seed, cx, cz); }

        @Override protected void far(Canvas c, long seed, int d, Object known) {
            for (int i = Math.floorDiv(c.x0, Maze.S); i < Math.floorDiv(c.x0 + c.size, Maze.S); i++) for (int j = Math.floorDiv(c.z0, Maze.S); j < Math.floorDiv(c.z0 + c.size, Maze.S); j++) {
                Maze.Plan p = Maze.of(seed, i, j, d);
                for (Maze.Seg s : p.segs) {
                    int h = s.kind().half, a = Math.min(s.from(), s.to()) - h, b = Math.max(s.from(), s.to()) + h, k = switch (s.kind()) {
                        case STEAM -> tint; case DARK -> mix(tint, 0xFF1C1E24, .65); case WARM -> 0xFFB5683C; case SQUEEZE -> mix(tint, 0xFF1C1E24, .4); case DIG -> 0xFF8A6A48; case GARAGE -> 0xFF5D7F91;
                    };
                    if (s.alongX()) c.box(a, s.line() - h, b, s.line() + h, k); else c.box(s.line() - h, a, s.line() + h, b, k);
                }
                points(c, p, d);
            }
        }

        @Override protected void marks(Canvas c, long seed, int d, Object known) { points(c, Maze.at(seed, c.x0, c.z0, d), d); }

        private static void points(Canvas c, Maze.Plan p, int d) {
            int y = Maze.floorY(d);
            if (p.special != null) c.point("big", p.special == Maze.Kind.DIG ? "The dig" : "A flooded garage", p.i * Maze.S + 24, y, p.j * Maze.S + 24);
            for (Rooms.Room r : p.rooms) { BlockPos m = r.middle(d); c.point(r.what() == Rooms.What.MILL ? "mill" : "room", r.what() == Rooms.What.MILL ? "The way to the Fisher Mill" : Level0Map.words(r.what().name().toLowerCase(java.util.Locale.ROOT)), m.getX(), y, m.getZ()); }
            if (p.down != null) c.point("down", p.down.stairs() ? "Stairs down" : "A ladder down", p.down.x() + .5, y, p.down.line() + p.down.side() * 3 + .5);
            if (p.up != null) c.point("up", p.up.stairs() ? "Stairs up" : "A ladder up", p.up.x() + .5, y, p.up.line() + p.up.side() * 3 + .5);
        }
    }

    // ------------------------------------------------------------------ the Potholes

    private static final class Potholes extends SliceMap {
        Potholes() { super("potholes"); }

        @Override protected List<Floor> plans(ServerLevel L) {
            return List.of(new Floor("lot", "The lot", Lot.ROAD + 1, Lot.ROOF - 1, true), new Floor("drains", "Drains and caves", Lot.DRAIN + 1, Lot.ROAD - 4),
                    new Floor("old_road", "The older road", Lot.OLD + 1, Lot.DRAIN - 4));
        }

        @Override public String climbs() { return "ladder"; }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("place", "Sinkholes, roadworks, fields", "star", STAR, false, false), new Kind("obelisk", "Hollow obelisks", "place", 0xFFC9C9D2, false, false),
                    new Kind("manhole", "Manholes (ways in)", "up", 0xFF9AA3BD, false, false), new Kind("ladder", "Ladders down", "down", DOWN, true, false), new Kind("shaft", "The stair shaft (the Collective)", "down", 0xFFE5484D, false, true));
        }

        @Override public int size(int detail) { return detail == 0 ? 512 : 64; }
        @Override protected Blocks chunk(long seed, int cx, int cz) { return LotGen.look(seed, cx, cz); }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            Lot l = LotGen.of(seed);
            int A = Lot.AREA;
            if (floor == 0) coarse(c, 8, (x, z) -> l.flooded(x, z) ? 0xFF3B5B6B : switch (l.kind(Math.floorDiv(x, A), Math.floorDiv(z, A))) { case WORKS -> 0xFF5F574A; case FIELD -> 0xFF56565E; default -> 0xFF4A4B50; });
            else c.fill(0, 0, c.size, c.size, 0xFF16171B);
            for (int i = Math.floorDiv(c.x0, A) - 1; i <= Math.floorDiv(c.x0 + c.size, A); i++) for (int j = Math.floorDiv(c.z0, A) - 1; j <= Math.floorDiv(c.z0 + c.size, A); j++) {
                Lot.Sink s = l.sink(i, j);
                if (s != null) for (int z = -s.r(); z <= s.r(); z += 4) { int w = (int) Math.sqrt(s.r() * s.r() - z * z); c.box(s.x() - w, s.z() + z, s.x() + w, s.z() + z + 3, colour(DROP)); }
                if (floor == 1) for (Lot.Edge e : l.edges(i, j)) {
                    int x0 = e.a().x(), z0 = e.a().z(), x1 = e.b().x(), z1 = e.b().z(), n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)) / 4), k = e.cave() ? 0xFF7A6A55 : 0xFF7F8A8C;
                    for (int q = 0; q <= n; q++) { int x = x0 + (x1 - x0) * q / n, z = z0 + (z1 - z0) * q / n; c.box(x - 3, z - 3, x + 3, z + 3, k); }
                }
            }
            if (floor == 0) for (Lot.Obelisk o : l.obelisks(c.x0, c.z0, c.x0 + c.size - 1, c.z0 + c.size - 1)) c.box(o.x0(), o.z0(), o.x0() + o.w() - 1, o.z0() + o.d() - 1, o.hollow() ? 0xFFE0E0E8 : 0xFF9C9CA6);
            if (floor == 2) for (int row = Math.floorDiv(c.z0, Lot.ROW) - 1; row <= Math.floorDiv(c.z0 + c.size, Lot.ROW); row++) for (int x = c.x0; x < c.x0 + c.size; x += 4) { int z = l.oldRoad(row, x); c.box(x, z - 8, x + 3, z + 8, 0xFF55565C); }
            points(c, l, floor);
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) { points(c, LotGen.of(seed), floor); }

        private void points(Canvas c, Lot l, int floor) {
            int A = Lot.AREA, y = Lot.ROAD + 1;
            for (int i = Math.floorDiv(c.x0, A); i <= Math.floorDiv(c.x0 + c.size - 1, A); i++) for (int j = Math.floorDiv(c.z0, A); j <= Math.floorDiv(c.z0 + c.size - 1, A); j++) {
                if (floor == 0) {
                    for (Lot.Spot s : l.spots(i, j)) if (s.what() != Lot.What.ARRIVE) c.point(s.what() == Lot.What.MANHOLE ? "manhole" : "shaft", s.what() == Lot.What.MANHOLE ? "A manhole" : "The stair shaft", s.x(), y, s.z(), s.what() == Lot.What.SHAFT, null);
                    Lot.Site w = l.site(i, j);
                    if (w != null) c.point("place", "Roadworks", w.x(), y, w.z());
                    Lot.Kind k = l.kind(i, j);
                    if (k == Lot.Kind.FLOOD) c.point("place", "A flooded lot", i * A + 128, y, j * A + 128);
                    if (k == Lot.Kind.FIELD) c.point("place", "An obelisk field", i * A + 128, y, j * A + 128);
                }
                Lot.Sink s = l.sink(i, j);
                if (s != null) c.point("place", "A giant sinkhole", s.x(), y, s.z());
            }
            if (floor == 0) for (Lot.Obelisk o : l.obelisks(c.x0, c.z0, c.x0 + c.size - 1, c.z0 + c.size - 1)) if (o.hollow()) c.point("obelisk", "A hollow obelisk", o.x0() + o.w() / 2., y, o.z0() + o.d() / 2.);
            for (int i = Math.floorDiv(c.x0, Lot.NODE) - 1; i <= Math.floorDiv(c.x0 + c.size - 1, Lot.NODE) + 1; i++) for (int j = Math.floorDiv(c.z0, Lot.NODE) - 1; j <= Math.floorDiv(c.z0 + c.size - 1, Lot.NODE) + 1; j++) {
                Lot.Node n = l.node(i, j);
                if (floor < 2 && n != null && n.up() == Lot.Up.LADDER) c.point("ladder", floor == 0 ? "A ladder down" : "A ladder up", n.x() + .5, floor == 0 ? y : Lot.DRAIN + 1, n.z() + .5);
            }
        }
    }

    // ------------------------------------------------------------------ the Collective

    private static final class Collective extends SliceMap {
        private static final int[] AREA = {0xFF6B6C74, 0xFF3A3B42, 0xFF8E8F98, 0xFF7F9A94, 0xFF8A8570, 0xFF3F6B80, 0xFF101116, 0xFF9A9384, 0xFF6F6888, 0xFF87705C, 0xFF7C5F4E, 0xFF75734F};

        Collective() { super("collective"); }

        @Override protected List<Floor> plans(ServerLevel L) {
            return List.of(new Floor("upper", "Upper level", Gen.UPPER + 1, Gen.UPPER + 40), new Floor("main", "Main level", Gen.MAIN + 1, Gen.UPPER - 6), new Floor("under", "Tunnels", Gen.UNDER + 1, Gen.MAIN - 6));
        }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("exit", "Ways out", "exit", 0xFF63C98A, false, false), new Kind("place", "Landmarks", "star", STAR, false, false), new Kind("camp", "Camps", "bed", 0xFFD98F4F, false, false),
                    new Kind("well", "Wells", "down", DOWN, false, false), new Kind("first", "The first room", "star", 0xFFE5484D, false, true));
        }

        @Override public int size(int detail) { return detail == 0 ? 512 : 64; }
        @Override protected Blocks chunk(long seed, int cx, int cz) { return CollectiveGen.look(seed, cx, cz); }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            Gen g = CollectiveGen.of(seed);
            int S = Gen.SECTOR;
            double by = floor == 1 ? 1 : .55;
            for (int i = Math.floorDiv(c.x0, S); i <= Math.floorDiv(c.x0 + c.size - 1, S); i++) for (int j = Math.floorDiv(c.z0, S); j <= Math.floorDiv(c.z0 + c.size - 1, S); j++) {
                Gen.Area a = g.area(i, j);
                c.box(i * S + 2, j * S + 2, i * S + S - 3, j * S + S - 3, Canvas.shade(AREA[a.ordinal() % AREA.length], by));
                c.label(Level0Map.words(a.name().toLowerCase(java.util.Locale.ROOT)), i * S + S / 2., j * S + S / 2., S - 20);
            }
            marks(c, seed, floor, known);
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) {
            Gen g = CollectiveGen.of(seed);
            int S = Gen.SECTOR;
            for (int i = Math.floorDiv(c.x0, S); i <= Math.floorDiv(c.x0 + c.size - 1, S); i++) for (int j = Math.floorDiv(c.z0, S); j <= Math.floorDiv(c.z0 + c.size - 1, S); j++) {
                at(c, floor, "exit", "A way out", g.exit(i, j), Gen.MAIN);
                at(c, floor, "camp", "A camp", g.camp(i, j), Gen.MAIN);
                at(c, floor, "place", "The endless stair", g.loop(i, j), Gen.MAIN);
                at(c, floor, "place", "The cylinder plaza", g.cylinders(i, j), Gen.UPPER);
                at(c, floor, "place", "The hall of doors", g.doors(i, j), Gen.MAIN);
                at(c, floor, "well", "A well", g.well(i, j), Gen.MAIN);
                at(c, floor, "first", "The first room", g.firstRoom(i, j), Gen.MAIN);
            }
        }

        private void at(Canvas c, int floor, String kind, String title, int[] p, int y) { if (p != null) point(c, floor, kind, title, p[0], y + 1, p[1]); }
    }
}
