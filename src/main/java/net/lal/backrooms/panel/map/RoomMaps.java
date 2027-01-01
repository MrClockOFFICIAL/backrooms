package net.lal.backrooms.panel.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.Strata;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.MillLayout;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunPlan;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomePlan;
import net.lal.backrooms.layers.BasementLayer;
import net.lal.backrooms.layers.LayerPlaces;
import net.lal.backrooms.layers.Layers;
import net.lal.backrooms.layers.Shaft;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.PassageBuilder;
import net.lal.backrooms.level1.halls.Passages;
import net.lal.backrooms.level1.halls.Region;
import net.lal.backrooms.level1.halls.Ways;
import net.lal.backrooms.offices.OfficePlan;
import net.lal.backrooms.offices.Offices;
import net.lal.backrooms.pools.PoolLook;
import net.lal.backrooms.studio.StudioLevels;
import net.lal.backrooms.studio.StudioMaze;
import net.lal.backrooms.studio.StudioRegions;
import net.lal.backrooms.studio.StudioRender;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The maps of the levels that are planned a section at a time and built as somebody comes near. */
final class RoomMaps {
    private RoomMaps() {}

    static void init() {
        Maps.source("offices", new OfficeMap());
        Maps.source("liminal_home", new HomeMap());
        Maps.source("level_fun", new FunMap());
        Maps.source("parking_lot", new LotMap());
        Maps.source("poolrooms", new PoolMap());
        Maps.source("studio", new StudioMap());
        Maps.source("basement", new LayerMap("basement", Layers.BASEMENT));
        Maps.source("water_damage", new LayerMap("water_damage", Layers.WATER));
        Maps.source("fisher_mill", new MillMap());
    }

    /** One go, or nothing to go at. */
    private static java.util.function.BooleanSupplier once(java.util.function.BooleanSupplier again) { return () -> { if (!again.getAsBoolean()) throw new net.lal.backrooms.panel.api.PanelApi.Refused("Nobody has been there yet."); return true; }; }

    private static String words(Enum<?> e) { return Level0Map.words(e.name().toLowerCase(Locale.ROOT)); }

    // ------------------------------------------------------------------ the Office Floors

    private static final class OfficeMap extends PlanMap {
        private static final int S = OfficePlan.S;
        OfficeMap() { super("offices"); }

        @Override public String climbs() { return "core"; }
        @Override public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return once(() -> net.lal.backrooms.offices.Offices.again(L, floor, Math.floorDiv(x, unit()), Math.floorDiv(z, unit()))); }
        @Override protected int unit() { return S; }
        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            for (int f = Strata.OFFICE_COUNT - 1; f >= 0; f--) out.add(new Floor("floor_" + (f + 1), "Floor " + (f + 1), Offices.y(f) + 1, Offices.y(f) + Strata.OFFICE_PITCH - 1));
            return out;
        }

        private static int storey(int floor) { return Strata.OFFICE_COUNT - 1 - floor; }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("rare", "Rare places", "star", STAR, false, false), new Kind("core", "Cores (lifts and stairs)", "stairs", 0xFF9AA3BD, false, false), new Kind("room", "Rooms", "place", WAY, true, false),
                    new Kind("hole", "Holes in the floor", "down", DOWN, true, false), new Kind("home", "Doors to Liminal Home", "door", 0xFFF0C987, false, false), new Kind("down", "Ways down to Level 0", "down", 0xFFD9C35A, false, false),
                    new Kind("roof", "Roof doors", "door", 0xFF63C98A, false, false));
        }

        @Override protected String kindOf(String m) { return switch (m) { case "of:down" -> "down"; case "of:roof_door" -> "roof"; default -> null; }; }
        @Override public int size(int detail) { return detail == 0 ? 6 * S : S; }

        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            int f = storey(floor), y = Offices.y(f) + 1;
            OfficePlan p = OfficePlan.of(seed, f, i, j);
            Cut c = new Cut(S, false);
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) c.set(x, z, p.door[x][z] != 0 ? DOOR : switch (p.cell[x][z]) {
                case OfficePlan.WALL, OfficePlan.PILLAR, OfficePlan.SOLID -> WALL;
                case OfficePlan.GLASS -> GLASS;
                case OfficePlan.LOW, OfficePlan.HIGH -> LOW;
                case OfficePlan.FILES, OfficePlan.PROP -> THING;
                case OfficePlan.STAIR -> STAIR;
                case OfficePlan.SHAFT, OfficePlan.HOLE -> DROP;
                case OfficePlan.HALL -> UNSURE;
                default -> FLOOR;
            });
            for (OfficePlan.Area a : p.areas) {
                BlockPos at = new BlockPos(i * S + (a.x0 + a.x1) / 2, y, j * S + (a.z0 + a.z1) / 2);
                if (a.rare != null) c.marks.add(new Mark("rare", Level0Map.words(a.rare), at));
                else if (a.kind != OfficePlan.Kind.CORE && (a.kind.weight == 0 || Offices.THINGS.contains(a.kind.name().toLowerCase(Locale.ROOT)))) c.marks.add(new Mark("room", words(a.kind), at));
            }
            for (int[] h : p.holes) c.marks.add(new Mark("hole", "A hole in the floor", new BlockPos(i * S + h[0], y, j * S + h[1])));
            for (int[] d : p.glowing) c.marks.add(new Mark("home", "A glowing door, to Liminal Home", new BlockPos(i * S + d[0], y, j * S + d[1])));
            core(c.marks, seed, i, j, y);
            return c;
        }

        private static void core(List<Mark> to, long seed, int i, int j, int y) {
            int[] o = OfficePlan.coreAt(seed, i, j);
            if (o != null) to.add(new Mark("core", "Lifts and stairs", new BlockPos(i * S + o[0] + 12, y, j * S + o[1] + 11)));
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            int f = storey(floor), y = Offices.y(f) + 1;
            for (int i = Math.floorDiv(c.x0, S); i < Math.floorDiv(c.x0 + c.size, S); i++) for (int j = Math.floorDiv(c.z0, S); j < Math.floorDiv(c.z0 + c.size, S); j++) {
                OfficePlan p = OfficePlan.inside(seed, f, i, j);
                for (OfficePlan.Area a : p.areas) {
                    c.box(i * S + a.x0 + 1, j * S + a.z0 + 1, i * S + Math.min(S, a.x1) - 1, j * S + Math.min(S, a.z1) - 1, a.dark ? mix(tint, 0xFF1C1E24, .8) : a.decayed ? 0xFF6E6250 : a.kind == OfficePlan.Kind.GLASS ? 0xFF7FA3B0 : mix(tint, 0xFF1C1E24, .3 + (a.kind.ordinal() % 5) * .08));
                    if (a.rare != null) c.point("rare", Level0Map.words(a.rare), i * S + (a.x0 + a.x1) / 2., y, j * S + (a.z0 + a.z1) / 2.);
                }
                List<Mark> m = new ArrayList<>();
                core(m, seed, i, j, y);
                for (Mark q : m) c.point(q.kind(), q.title(), q.at().getX(), y, q.at().getZ());
            }
        }
    }

    // ------------------------------------------------------------------ Liminal Home

    private static final class HomeMap extends PlanMap {
        private static final int S = HomePlan.S;
        HomeMap() { super("liminal_home"); }

        @Override public String climbs() { return "tower"; }
        @Override public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return once(() -> net.lal.backrooms.home.Home.again(L, net.lal.backrooms.home.Home.floorAt(floors(L).get(floor).y0()), Math.floorDiv(x, unit()), Math.floorDiv(z, unit()))); }
        @Override protected int unit() { return S; }
        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            for (int k = HomePlan.FLOORS - 1; k >= 0; k--) {
                int g = k - HomePlan.GROUND;
                out.add(new Floor("floor_" + k, g == 0 ? "Ground floor" : g > 0 ? "Floor " + g : "Basement " + -g, Home.y(k) + 1, Home.y(k + 1) - 1));
            }
            return out;
        }

        private static int storey(int floor) { return HomePlan.FLOORS - 1 - floor; }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("rare", "Strange rooms and places", "star", STAR, false, false), new Kind("street", "Indoor streets", "place", 0xFF9AB6D9, false, false), new Kind("room", "Rooms", "place", WAY, true, false),
                    new Kind("tower", "Endless stairwells", "stairs", DOWN, false, false), new Kind("black", "Void doorways", "warn", 0xFF8E7FB8, false, false), new Kind("back", "Doors back to the offices", "door", 0xFFF0C987, false, false),
                    new Kind("front", "The front door (a way out)", "door", 0xFF63C98A, false, true));
        }

        @Override protected String kindOf(String m) { return switch (m) { case "lh:way_back" -> "back"; case "lh:front_door" -> "front"; default -> null; }; }
        @Override public int size(int detail) { return detail == 0 ? 8 * S : S; }

        private static boolean strange(HomePlan.Kind k) {
            return switch (k) { case HALL, LIVING, KITCHEN, DINING, BED, BATH, BASEMENT, LAUNDRY, CLOSET, GREAT, SUNROOM, THEATRE, ATTIC, GARAGE, NOOK, NORMAL, RENOVATION, ODD, BLACK, STAIRWELL, STREET -> false; default -> true; };
        }

        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            int k = storey(floor), y = Home.y(k) + 1;
            HomePlan p = HomePlan.get(seed, k, i, j);
            Cut c = new Cut(S, false);
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) c.set(x, z, p.big > 0 ? UNSURE : switch (p.cell[x][z]) {
                case HomePlan.WALL, HomePlan.SOLID -> WALL;
                case HomePlan.STEP, HomePlan.STACK -> STAIR;
                case HomePlan.HALF, HomePlan.LEDGE, HomePlan.TOP -> LOW;
                case HomePlan.VOID, HomePlan.HOLE -> DROP;
                case HomePlan.ROOF -> UNSURE;
                default -> FLOOR;
            });
            if (p.big == 0) for (HomePlan.Door d : p.doors) if (HomePlan.in(d.x(), d.z())) c.set(d.x(), d.z(), DOOR);
            for (HomePlan.Area a : p.areas) if (!a.kind.big()) c.marks.add(new Mark(strange(a.kind) ? "rare" : "room", words(a.kind), new BlockPos(i * S + (a.x0 + a.x1) / 2, y, j * S + (a.z0 + a.z1) / 2)));
            c.marks.addAll(places(seed, k, i, j, y));
            return c;
        }

        /** What a section is known to have before any of its rooms are planned. */
        private static List<Mark> places(long seed, int k, int i, int j, int y) {
            List<Mark> out = new ArrayList<>();
            BlockPos m = new BlockPos(i * S + S / 2, y, j * S + S / 2);
            int g = HomePlan.big(seed, k, i, j);
            if (g > 0 && g % 10 == 1) out.add(new Mark("rare", words(HomePlan.bigKind(g)), m));
            if (HomePlan.street(seed, k, i, j) > 0) out.add(new Mark("street", "An indoor street", m));
            if (HomePlan.tower(seed, i, j)) out.add(new Mark("tower", "The endless stairwell", m));
            if (HomePlan.black(seed, k, i, j)) out.add(new Mark("black", "A void doorway", m));
            if (HomePlan.wayBack(seed, k, i, j) || HomePlan.nook(k, i, j)) out.add(new Mark("back", "A door back to the offices", m));
            return out;
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            int k = storey(floor), y = Home.y(k) + 1;
            for (int i = Math.floorDiv(c.x0, S); i < Math.floorDiv(c.x0 + c.size, S); i++) for (int j = Math.floorDiv(c.z0, S); j < Math.floorDiv(c.z0 + c.size, S); j++) {
                int col = HomePlan.black(seed, k, i, j) ? 0xFF0C0C10 : HomePlan.street(seed, k, i, j) > 0 ? 0xFF6A7B8C : HomePlan.suburb(seed, k, i, j) > 0 ? 0xFF7F9A6C : HomePlan.big(seed, k, i, j) > 0 ? 0xFFB9875A : HomePlan.houses(i, j) ? mix(tint, 0xFF1C1E24, .35) : mix(tint, 0xFF1C1E24, .55);
                c.box(i * S + 1, j * S + 1, i * S + S - 2, j * S + S - 2, col);
                for (Mark m : places(seed, k, i, j, y)) c.point(m.kind(), m.title(), m.at().getX(), y, m.at().getZ());
            }
        }
    }

    // ------------------------------------------------------------------ Level Fun

    private static final class FunMap extends PlanMap {
        private static final int S = FunPlan.S;
        FunMap() { super("level_fun"); }

        @Override public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return once(() -> net.lal.backrooms.fun.Fun.again(L, Math.floorDiv(x, unit()), Math.floorDiv(z, unit()))); }
        @Override protected int unit() { return S; }
        @Override protected List<Floor> plans(ServerLevel L) { return List.of(new Floor("main", "Level Fun", Fun.FLOOR + 1, Fun.FLOOR + 40)); }
        @Override public List<Kind> kinds() {
            return List.of(new Kind("entrance", "Entrance Rooms", "star", STAR, false, false), new Kind("big", "Play rooms, kitchens, music rooms", "place", 0xFFE58FB5, false, false), new Kind("room", "Rooms", "place", WAY, true, false),
                    new Kind("camp", "Camps", "bed", 0xFFD98F4F, false, false), new Kind("exit", "Exits", "door", WAY, false, false), new Kind("exit_real", "Real exits", "door", 0xFF63C98A, false, true), new Kind("exit_fake", "Fake exits", "door", 0xFFE06C5B, false, true));
        }

        @Override public int size(int detail) { return detail == 0 ? 6 * S : S; }

        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            FunPlan p = FunPlan.of(seed, i, j);
            Cut c = new Cut(S, false);
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) c.set(x, z, p.wall[x][z] ? WALL : FLOOR);
            for (int[] h : net.lal.backrooms.fun.FunPits.pits(p)) for (int x = h[0]; x <= h[2]; x++) for (int z = h[1]; z <= h[3]; z++) if (x >= 0 && z >= 0 && x < S && z < S) c.set(x, z, UNSURE);
            for (FunPlan.Door d : p.doors) if (d.x() < S && d.z() < S && d.x() >= 0 && d.z() >= 0) c.set(d.x(), d.z(), d.way() == FunPlan.Way.BLOCKED ? UNSURE : DOOR);
            for (FunPlan.Room r : p.rooms) if (r.kind != FunPlan.Kind.HALL) c.marks.add(new Mark(sort(r.kind), said(r.kind), new BlockPos(i * S + (r.x0 + r.x1) / 2, Fun.FLOOR + 1, j * S + (r.z0 + r.z1) / 2)));
            return c;
        }

        private static String said(FunPlan.Kind k) { String s = Fun.name(k); return Character.toUpperCase(s.charAt(0)) + s.substring(1); }
        private static String sort(FunPlan.Kind k) { return switch (k) { case ENTRANCE -> "entrance"; case CAMP -> "camp"; case PLAY, KITCHEN, MUSIC, BLACKLIGHT, LONG -> "big"; default -> "room"; }; }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) { exits(c, FunPlan.of(seed, Math.floorDiv(c.x0, S), Math.floorDiv(c.z0, S))); }

        private static void exits(Canvas c, FunPlan p) {
            for (FunPlan.Exit e : p.exits) c.point(e.real() ? "exit_real" : "exit_fake", e.real() ? "A real exit" : "A fake exit", p.i * S + e.x() + .5, Fun.FLOOR + 1, p.j * S + e.z() + .5, false, "exit");
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            for (int i = Math.floorDiv(c.x0, S); i < Math.floorDiv(c.x0 + c.size, S); i++) for (int j = Math.floorDiv(c.z0, S); j < Math.floorDiv(c.z0 + c.size, S); j++) {
                FunPlan p = FunPlan.of(seed, i, j);
                c.box(i * S, j * S, i * S + S - 1, j * S + S - 1, mix(tint, 0xFF1C1E24, .72));
                for (FunPlan.Room r : p.rooms) if (r.kind != FunPlan.Kind.HALL) {
                    c.box(i * S + r.x0 + 1, j * S + r.z0 + 1, i * S + r.x1 - 1, j * S + r.z1 - 1, switch (r.kind) { case DARK, SEALED -> 0xFF3A2F3A; case PLAY -> 0xFFE0A050; case KITCHEN -> 0xFFB8C2C8; case BLACKLIGHT -> 0xFF6B4FC0; case MUSIC -> 0xFF5FA8C9; case ENTRANCE, FOYER -> STAR; default -> mix(tint, 0xFF1C1E24, .25); });
                    String t = sort(r.kind);
                    if (!t.equals("room")) c.point(t, said(r.kind), i * S + (r.x0 + r.x1) / 2., Fun.FLOOR + 1, j * S + (r.z0 + r.z1) / 2.);
                }
                exits(c, p);
            }
        }
    }

    // ------------------------------------------------------------------ the Parking Lot

    private static final class LotMap extends PlanMap {
        private static final int S = Halls.SIZE, C = Halls.CELL;
        private static final int[] SECTOR = {0xFF7C7F86, 0xFFC9A04F, 0xFF7A6E9A, 0xFFB4703C, 0xFF9C3F3A, 0xFF5F9A56};
        private static final String[] NAMES = {"The Aquila Sector", "The Gild Sector", "The Gothic Sector", "The Ouroboros Sector", "The Fabled Sector", "The Garden"};
        LotMap() { super("parking_lot"); }

        @Override public String climbs() { return "stairs"; }
        @Override public int piece() { return net.lal.backrooms.level1.Level1Builder.CELL; }
        @Override public int[] span(ServerLevel L, int floor) { return new int[]{L.getMinY(), L.getMaxY()}; }
        @Override public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return once(() -> net.lal.backrooms.level1.Level1.again(L, Math.floorDiv(x, piece()), Math.floorDiv(z, piece()))); }
        @Override protected int unit() { return S; }
        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            for (int s = Passages.STOREYS - 1; s >= 0; s--) out.add(new Floor("corridors_" + (s + 1), "Corridors, storey " + (s + 1), Passages.y(s), Passages.y(s) + Passages.STOREY - 1));
            for (int f = Halls.TOP; f >= Halls.LOW; f--) out.add(new Floor("floor_" + (char) ('A' + Halls.TOP - f), "Floor " + (char) ('A' + Halls.TOP - f), Halls.floorY(f), Halls.floorY(f) + Halls.STOREY - 1));
            return out;
        }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("sector", "Rare sectors", "star", STAR, false, false), new Kind("settlement", "Settlements", "bed", 0xFFD98F4F, false, false), new Kind("stairs", "Stairwells", "stairs", 0xFF9AA3BD, true, false),
                    new Kind("ramp", "Ramps", "up", 0xFF9AA3BD, true, false), new Kind("corridors", "Ways into the Corridors", "door", 0xFFB9D0C0, false, false), new Kind("thing", "Odd things", "place", WAY, true, false),
                    new Kind("room", "Rooms", "place", WAY, true, false));
        }

        @Override public int size(int detail) { return detail == 0 ? 4 * S : S; }

        /** What a region's plan calls its things, and which of them are worth a mark. */
        private static String sort(String mark) {
            return switch (mark) {
                case "stairs", "ramp", "settlement" -> mark;
                case "generator", "strongroom", "great pillar", "machine", "radio", "map", "sun" -> "thing";
                case "fabled_door" -> "sector";
                default -> null;
            };
        }

        @Override protected Object know(ServerLevel L, int floor, int i, int j) {
            Region.Spec s = Level1.builder(L).halls.spec(i, j);
            Level1.Data d = Level1.Data.get(L);
            StringBuilder b = new StringBuilder();
            for (int q = 0; q < 9; q++) b.append(d.hasCell(i * 3 + q % 3, j * 3 + q / 3) ? d.isHall(i * 3 + q % 3, j * 3 + q / 3) ? 'h' : 'o' : '.');
            return new Known(b.toString(), s);
        }

        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            Region g = new Region((Region.Spec) ((Known) known).it());
            String stamp = known.toString();
            List<Mark> marks = new ArrayList<>();
            for (Map.Entry<String, List<BlockPos>> e : g.marks.entrySet()) { String k = sort(e.getKey()); if (k != null) for (BlockPos p : e.getValue()) marks.add(new Mark(k, Level0Map.words(e.getKey().replace(' ', '_')), p)); }
            for (Ways.Way w : g.ways) marks.add(new Mark("corridors", "Doors to the Corridors", w.front()));
            Cut mine = null;
            Passages[] p = new Passages[9];
            for (int f = 0; f < Passages.STOREYS + Halls.FLOORS; f++) {
                Cut c = new Cut(S, false);
                boolean up = f < Passages.STOREYS;
                int y = up ? Passages.y(Passages.STOREYS - 1 - f) : Halls.floorY(Halls.TOP - (f - Passages.STOREYS));
                for (int q = 0; q < 9; q++) {
                    int cx = q % 3 * C, cz = q / 3 * C;
                    if (stamp.charAt(q) == 'o') continue;                                  // (from before there were Halls: nobody's plan says what's there now)
                    if (up && p[q] == null) {
                        p[q] = new Passages(seed, i * 3 + q % 3, j * 3 + q / 3, PassageBuilder.ways(g, i * 3 + q % 3, j * 3 + q / 3));
                        for (Passages.Put r : p[q].rooms) marks.add(new Mark("room", words(r.of()), r.at()));
                    }
                    Passages in = p[q];
                    Blocks b = up ? (x, h, z) -> { var s = in.get(x, h, z); return s == null ? net.lal.backrooms.level1.halls.HallBlocks.PALE.defaultBlockState() : s; } : g::get;
                    for (int x = cx; x < cx + C; x++) for (int z = cz; z < cz + C; z++) c.set(x, z, PlanMap.sort(b, i * S + x, y, j * S + z));
                }
                c.marks.addAll(marks);
                if (f == floor) mine = c; else keep(seed, f, i, j, c, known);
            }
            mine.marks.clear();
            mine.marks.addAll(marks);
            return mine;
        }

        @Override protected Object look(ServerLevel L, int floor, int x0, int z0, int size) {
            StringBuilder b = new StringBuilder();
            for (int x = x0; x < x0 + size; x += C) for (int z = z0; z < z0 + size; z += C) b.append((char) ('0' + Level1.sector(L, x, z)));
            return b.toString();
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            String s = (String) known;
            int n = c.size / C, y = floors(null).get(floor).y0();
            for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) {
                int k = s.charAt(a * n + b) - '0', x = c.x0 + a * C, z = c.z0 + b * C;
                c.box(x + 1, z + 1, x + C - 2, z + C - 2, floor < Passages.STOREYS ? mix(SECTOR[0], 0xFF1C1E24, .6) : mix(SECTOR[k], 0xFF1C1E24, .3));
                boolean first = k > 2 || Math.floorMod(x, S) == C && Math.floorMod(z, S) == C;
                if (k > 0 && first && floor >= Passages.STOREYS) c.point("sector", NAMES[k], x + C / 2., y, z + C / 2.);
            }
        }
    }

    // ------------------------------------------------------------------ the poolrooms

    private static final class PoolMap extends PlanMap {
        private static final int C = 64, R = 128;
        private static final int[] ZONE = {0xFF62C7CF, 0xFF4AA0B8, 0xFF7FD1C0, 0xFF5C8FA8, 0xFF8FB8C9, 0xFFA9D6B0, 0xFF9FE0C8, 0xFFD6E6E8, 0xFF3D6E86};
        PoolMap() { super("poolrooms"); }

        @Override public String climbs() { return "way"; }
        @Override public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return once(() -> net.lal.backrooms.pools.Poolrooms.again(L, new BlockPos(x, floors(L).get(floor).y0() + 1, z))); }
        @Override public int[] span(ServerLevel L, int floor) { int y = PoolLook.walk(L, floor); return new int[]{y + PoolLook.deepest() - 1, y + PoolLook.highest()}; }     // (its pools too)
        @Override protected int unit() { return C; }
        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            for (int f = 0; f < PoolLook.floors(L); f++) {
                String t = PoolLook.kind(L, f).title;
                out.add(new Floor("pools_" + f, Character.toUpperCase(t.charAt(0)) + t.substring(1), PoolLook.walk(L, f), PoolLook.walk(L, f) + PoolLook.highest()));
            }
            return out;
        }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("rare", "One-of-a-kind areas", "star", STAR, false, false), new Kind("way", "Ways between the floors", "stairs", 0xFF9AA3BD, false, false));
        }

        @Override public int size(int detail) { return detail == 0 ? 512 : C; }
        @Override protected Object know(ServerLevel L, int floor, int i, int j) { return new Known(Integer.toString(PoolLook.version(L, i, j)), PoolLook.of(L)); }
        @Override protected boolean built(ServerLevel L, int floor, int i, int j) { return PoolLook.built(L, floor, i, j); }
        @Override protected Object look(ServerLevel L, int floor, int x0, int z0, int size) { return new Known("", PoolLook.of(L)); }

        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            Cut c = new Cut(C, false);
            ((PoolLook) ((Known) known).it()).cell(floor, i, j, c);
            return c;
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) { places(c, floor, (PoolLook) ((Known) known).it(), true); }

        private static void places(Canvas c, int floor, PoolLook k, boolean rooms) {
            for (int i = Math.floorDiv(c.x0, R); i <= Math.floorDiv(c.x0 + c.size - 1, R); i++) for (int j = Math.floorDiv(c.z0, R); j <= Math.floorDiv(c.z0 + c.size - 1, R); j++)
                k.places(floor, i, j, rooms, (t, p) -> c.point("way", Character.toUpperCase(t.charAt(0)) + t.substring(1), p.getX(), p.getY(), p.getZ()), (t, p) -> c.point("rare", Character.toUpperCase(t.charAt(0)) + t.substring(1), p.getX(), p.getY(), p.getZ()));
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            PoolLook k = (PoolLook) ((Known) known).it();
            for (int i = Math.floorDiv(c.x0, R); i < Math.floorDiv(c.x0 + c.size, R); i++) for (int j = Math.floorDiv(c.z0, R); j < Math.floorDiv(c.z0 + c.size, R); j++) {
                int z = k.zone(floor, i, j);
                c.box(i * R + 1, j * R + 1, i * R + R - 2, j * R + R - 2, mix(ZONE[z % ZONE.length], 0xFF1C1E24, .3));
                String t = PoolLook.title(z);
                c.label(Character.toUpperCase(t.charAt(0)) + t.substring(1), i * R + R / 2., j * R + R / 2., R - 12);
            }
            places(c, floor, k, true);
        }
    }

    // ------------------------------------------------------------------ the Abandoned Studio

    private static final class StudioMap extends PlanMap {
        private static final int S = StudioRender.S;
        StudioMap() { super("studio"); }

        @Override public String climbs() { return "stairs"; }
        @Override public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return once(() -> net.lal.backrooms.studio.Studio.again(L, storey(floor), Math.floorDiv(x, unit()), Math.floorDiv(z, unit()))); }
        @Override protected int unit() { return S; }
        @Override protected List<Floor> plans(ServerLevel L) {
            return List.of(new Floor("top", "Top level", StudioLevels.floor(StudioLevels.TOP) + 1, StudioLevels.floor(StudioLevels.TOP) + StudioRender.LOFT), new Floor("middle", "Middle level", StudioLevels.floor(StudioLevels.MIDDLE) + 1, StudioLevels.floor(StudioLevels.TOP) - 3),
                    new Floor("bottom", "Bottom level", StudioLevels.floor(StudioLevels.BOTTOM) + 1, StudioLevels.floor(StudioLevels.MIDDLE) - 3));
        }

        private static int storey(int floor) { return StudioLevels.TOP - floor; }

        @Override public List<Kind> kinds() {
            return List.of(new Kind("hall", "Big halls", "star", STAR, false, false), new Kind("strange", "Strange rooms", "star", 0xFFAB82D9, false, false), new Kind("room", "Rooms", "sounds", WAY, true, false), new Kind("stairs", "Stairwells", "stairs", 0xFF9AA3BD, false, false),
                    new Kind("rig", "The Rigging", "up", 0xFFD9C35A, false, false), new Kind("suburb", "Ways to the Hollow Suburb", "door", 0xFFE5484D, false, true), new Kind("street", "Ways to the Red Street", "door", 0xFFE5484D, false, true));
        }

        @Override public int size(int detail) { return detail == 0 ? 4 * S : S; }
        @Override protected Object know(ServerLevel L, int floor, int i, int j) { return new Known(StudioRegions.stamp(L, storey(floor), i, j), StudioRegions.foresee(L, storey(floor), i, j)); }

        @Override protected Object look(ServerLevel L, int floor, int x0, int z0, int size) {
            if (size == S) return null;
            List<Supplier<StudioMaze>> all = new ArrayList<>();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) { int rx = Math.floorDiv(x0, S) + i, rz = Math.floorDiv(z0, S) + j; all.add(StudioRegions.foreseePlan(L, storey(floor), rx, rz)); b.append(StudioRegions.stamp(L, storey(floor), rx, rz)); }
            return new Known(b.toString(), all);
        }

        private static String sort(StudioMaze.Kind k) { return k == StudioMaze.Kind.STAIR ? "stairs" : k.strange() ? "strange" : k.hall() ? "hall" : "room"; }

        @SuppressWarnings("unchecked")
        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            StudioRender r = ((Supplier<StudioRender>) ((Known) known).it()).get();
            int y = StudioLevels.floor(storey(floor)) + 1;
            Cut c = new Cut(S, false);
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) c.set(x, z, PlanMap.sort((a, h, b) -> r.get(a, Math.max(StudioRender.LOW, h), b), x, 1, z));
            for (int a = 0; a < StudioMaze.N; a++) for (int b = 0; b < StudioMaze.N; b++) if (r.maze.owner[a][b] == StudioMaze.OLD) for (int q = 0; q < 16; q++) c.set(a * 4 + q / 4, b * 4 + q % 4, NONE);
            for (StudioRender.Room q : r.rooms) c.marks.add(new Mark(sort(q.s.kind), words(q.s.kind), new BlockPos(i * S + q.x0 + q.w / 2, y, j * S + q.z0 + q.d / 2)));
            for (StudioRender.Special s : r.specials) if (s.kind() > 0) c.marks.add(new Mark(s.kind() == 1 ? "suburb" : "street", s.kind() == 1 ? "A way to the Hollow Suburb" : "A way to the Red Street", new BlockPos(i * S + s.x(), y, j * S + s.z())));
            if (r.rig != null) { BlockPos p = r.rig.stand(); c.marks.add(new Mark("rig", "The Rigging", new BlockPos(i * S + p.getX(), y, j * S + p.getZ()))); }
            return c;
        }

        @SuppressWarnings("unchecked")
        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            List<Supplier<StudioMaze>> all = (List<Supplier<StudioMaze>>) ((Known) known).it();
            int y = StudioLevels.floor(storey(floor)) + 1, n = 0;
            for (Supplier<StudioMaze> q : all) {
                StudioMaze m = q.get();
                int x0 = m.rx * S, z0 = m.rz * S;
                c.box(x0, z0, x0 + S - 1, z0 + S - 1, 0xFF17151C);
                for (int a = 0; a < StudioMaze.N; a++) for (int b = 0; b < StudioMaze.N; b++) if (m.owner[a][b] == StudioMaze.HALL) c.box(x0 + a * 4, z0 + b * 4, x0 + a * 4 + 3, z0 + b * 4 + 3, mix(tint, 0xFF1C1E24, .65));
                for (StudioMaze.Space s : m.spaces) {
                    c.box(x0 + s.a * 4 + 1, z0 + s.b * 4 + 1, x0 + (s.a + s.w) * 4 - 1, z0 + (s.b + s.d) * 4 - 1, s.kind.strange() ? 0xFFAB82D9 : s.kind.hall() ? mix(tint, 0xFFFFFFFF, .15) : mix(tint, 0xFF1C1E24, .3));
                    String k = sort(s.kind);
                    if (!k.equals("room")) c.point(k, words(s.kind), x0 + s.a * 4 + s.w * 2, y, z0 + s.b * 4 + s.d * 2);
                }
                for (StudioMaze.End e : m.ends) if (e.kind() == StudioMaze.END_SUBURB || e.kind() == StudioMaze.END_STREET) {
                    boolean sub = e.kind() == StudioMaze.END_SUBURB;
                    c.point(sub ? "suburb" : "street", sub ? "A way to the Hollow Suburb" : "A way to the Red Street", x0 + e.a() * 4 + 2, y, z0 + e.b() * 4 + 2, true, null);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the Basement and Water Damage

    private static final class LayerMap extends PlanMap {
        private static final int T = Layers.TILE;
        private static final int[] KIND = {0xFF77736B, 0xFF8A6A4A, 0xFF6B5F55, 0xFF85806F};
        private final int layer;
        LayerMap(String word, int layer) { super(word); this.layer = layer; }

        private boolean basement() { return layer == Layers.BASEMENT; }

        @Override public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return once(() -> net.lal.backrooms.layers.Layers.again(L, layer, Math.floorDiv(x, unit()), Math.floorDiv(z, unit()))); }
        @Override protected int unit() { return T; }
        @Override protected List<Floor> plans(ServerLevel L) { return List.of(new Floor("main", basement() ? "The Basement" : "Water Damage", Layers.floorOf(layer) + 1, (basement() ? Strata.BASEMENT_TOP : Strata.WATER_TOP) - 1)); }

        @Override public List<Kind> kinds() {
            return basement() ? List.of(new Kind("up", "Stairwells up (the Studio)", "up", 0xFFAB82D9, false, false), new Kind("down", "Stairwells down (Water Damage)", "down", 0xFF6F9BB0, false, false),
                            new Kind("rotten", "Rotten patches", "down", 0xFF6F9BB0, false, false), new Kind("nowhere", "Stairs to nowhere", "stairs", WAY, false, false))
                    : List.of(new Kind("up", "Stairwells up (the Basement)", "up", 0xFF8C7A5E, false, false));
        }

        @Override protected String kindOf(String m) { return !basement() ? null : switch (m) { case "l0:rotten_patch" -> "rotten"; case "l0:stairs_to_nowhere" -> "nowhere"; default -> null; }; }
        @Override public int size(int detail) { return detail == 0 ? 4 * T : T; }

        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            BackroomsGenerator.Layout p = Layers.foresee(seed, layer, i, j);
            Cut c = new Cut(T, false);
            for (int x = 0; x < T; x++) for (int z = 0; z < T; z++) c.set(x, z, p.airTop[x][z] >= 2 ? FLOOR : WALL);
            return c;
        }

        @Override protected void marks(Canvas c, long seed, int floor, Object known) { stairs(c, seed, Math.floorDiv(c.x0, T), Math.floorDiv(c.z0, T)); }

        private void stairs(Canvas c, long seed, int i, int j) {
            int y = Layers.floorOf(layer) + 1;
            for (int[] s : LayerPlaces.stairs(seed, layer, i, j)) c.point(s[2] > 0 ? "up" : "down", s[2] > 0 ? "A stairwell up" : "A stairwell down", s[0] + .5, y, s[1] + .5);
        }

        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            if (basement()) coarse(c, 8, (x, z) -> mix(KIND[Math.floorMod(BasementLayer.kind(seed, x, z), KIND.length)], 0xFF1C1E24, .3)); else c.fill(0, 0, c.size, c.size, mix(tint, 0xFF1C1E24, .5));
            for (int i = Math.floorDiv(c.x0, T); i < Math.floorDiv(c.x0 + c.size, T); i++) for (int j = Math.floorDiv(c.z0, T); j < Math.floorDiv(c.z0 + c.size, T); j++) {
                c.frame(i * T, j * T, i * T + T - 1, j * T + T - 1, 2, 0xFF1C1E24);
                stairs(c, seed, i, j);
            }
        }
    }

    // ------------------------------------------------------------------ the Fisher Mill

    private static final class MillMap extends PlanMap {
        private static final int S = 64, FAR = 512;
        MillMap() { super("fisher_mill"); }

        @Override public String climbs() { return "stairs"; }
        @Override protected int unit() { return S; }
        @Override protected List<Floor> plans(ServerLevel L) {
            List<Floor> out = new ArrayList<>();
            int y = FisherMillPortal.ground();
            for (int f = MillLayout.FLOORS; f >= 1; f--) out.add(new Floor("floor_" + f, "Floor " + f, y + MillLayout.floorY(f) + 1, y + MillLayout.floorY(f) + MillLayout.FH - 1));
            out.add(new Floor("basement", "The basement", y - MillLayout.BASEMENT + 1, y - 1));
            return out;
        }

        @Override public List<Kind> kinds() { return List.of(new Kind("mill", "Mills", "star", STAR, false, false), new Kind("room", "Rooms", "place", WAY, true, false), new Kind("stairs", "Stairs", "stairs", 0xFF9AA3BD, true, false), new Kind("den", "Momo's den", "skull", 0xFFE5484D, false, false)); }
        @Override public int size(int detail) { return detail == 0 ? FAR : S; }
        @Override public String note() { return "A mill is only built once somebody has found a way to it."; }

        private static Object near(ServerLevel L, int x0, int z0, int size) {
            List<BlockPos> out = new ArrayList<>();
            for (BlockPos o : FisherMills.get(L).origins()) if (o.getX() < x0 + size && o.getX() + MillLayout.W > x0 && o.getZ() < z0 + size && o.getZ() + MillLayout.D > z0) out.add(o);
            return out;
        }

        @Override protected Object know(ServerLevel L, int floor, int i, int j) { return near(L, i * S, j * S, S); }
        @Override protected Object look(ServerLevel L, int floor, int x0, int z0, int size) { return near(L, x0, z0, size); }
        @Override protected List<Mark> places(ServerLevel L) {
            List<Mark> out = new ArrayList<>();
            for (BlockPos d : FisherMills.get(L).denDoors()) out.add(new Mark("den", "The door of Momo's den", d));
            return out;
        }

        @SuppressWarnings("unchecked")
        @Override protected Cut cut(long seed, int floor, int i, int j, Object known) {
            Cut c = new Cut(S, false);
            for (BlockPos o : (List<BlockPos>) known) {
                int y = floors(null).get(floor).y0() - o.getY();
                for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) {
                    int a = i * S + x - o.getX(), b = j * S + z - o.getZ();
                    if (a < 0 || b < 0 || a >= MillLayout.W || b >= MillLayout.D) continue;
                    c.set(x, z, y < 0 ? UNSURE : MillLayout.real(a, y, b) ? stair(a, y, b) ? STAIR : pillar(floor, a, b) ? THING : FLOOR : beside(a, y, b) ? WALL : NONE);   // (between the rooms and the walls outside it's hollow)
                }
            }
            return c;
        }

        private static boolean beside(int a, int y, int b) {
            for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) if (MillLayout.real(a + p, y, b + q)) return true;
            return false;
        }

        private static int number(int floor) { return MillLayout.FLOORS - floor; }
        private static boolean pillar(int floor, int a, int b) { MillLayout.Room r = MillLayout.roomAt(number(floor), a, b); return r != null && MillLayout.column(r, a, b); }
        private static boolean stair(int a, int y, int b) { for (MillLayout.Stair s : MillLayout.STAIRS) if (s.has(a, b) && y > s.y0() && y < s.y1()) return true; return false; }

        @SuppressWarnings("unchecked")
        @Override protected void marks(Canvas c, long seed, int floor, Object known) {
            for (BlockPos o : (List<BlockPos>) known) {
                int y = floors(null).get(floor).y0();
                if (number(floor) >= 1) for (MillLayout.Room r : MillLayout.ROOMS) if (r.floor() == number(floor)) c.point("room", r.name(), o.getX() + (r.x0() + r.x1()) / 2., y, o.getZ() + (r.z0() + r.z1()) / 2.);
                for (MillLayout.Stair s : MillLayout.STAIRS) if (y - o.getY() > s.y0() && y - o.getY() < s.y1()) c.point("stairs", "Stair " + s.id(), o.getX() + (s.x0() + s.x1()) / 2., y, o.getZ() + (s.z0() + s.z1()) / 2.);
            }
        }

        @SuppressWarnings("unchecked")
        @Override protected void far(Canvas c, long seed, int floor, Object known) {
            for (BlockPos o : (List<BlockPos>) known) {
                c.box(o.getX(), o.getZ(), o.getX() + MillLayout.W - 1, o.getZ() + MillLayout.D - 1, mix(tint, 0xFF1C1E24, .75));
                for (MillLayout.Room r : MillLayout.ROOMS) if (r.floor() == number(floor)) c.box(o.getX() + r.x0(), o.getZ() + r.z0(), o.getX() + r.x1(), o.getZ() + r.z1(), mix(tint, 0xFF1C1E24, .35));
                c.point("mill", "The Fisher Flour Mill", o.getX() + MillLayout.W / 2., floors(null).get(floor).y0(), o.getZ() + MillLayout.D / 2.);
            }
        }
    }
}
