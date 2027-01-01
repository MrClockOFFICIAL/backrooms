package net.lal.backrooms.panel.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.UpperFloors;
import net.lal.backrooms.level0.L0Build;
import net.lal.backrooms.level0.L0Dice;
import net.lal.backrooms.level0.L0Notes;
import net.lal.backrooms.level0.L0Spots;
import net.lal.backrooms.level0.L0Style;
import net.lal.backrooms.level0.ThePhoto;
import net.lal.backrooms.shop.EndShop;
import net.lal.backrooms.studio.StudioLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Level 0 itself, main floor and the five over it: every section as {@link net.lal.backrooms.level0.L0Plan} would have it. */
public final class Level0Map implements MapSource {
    private static final int TILE = BackroomsGenerator.TILE, FAR = 8;

    /** What's known of one floor of a section: gathered on the server's thread. */
    private record Known(int y, boolean built, boolean planned, L0Style style, L0Notes.Note note, List<Object[]> marks) {}

    private static final Map<String, Layout> PLANS = Collections.synchronizedMap(new LinkedHashMap<>(32, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Layout> e) { return size() > 24; }
    });

    @Override public int piece() { return TILE; }

    @Override public int[] span(ServerLevel L, int floor) { Floor f = floors(L).get(floor); return new int[]{f.y0() - 1, f.y1()}; }

    /** One section's main floor. (An upper one is planned round the stairs of its neighbours as they were on the day: built again it would come out another, and its stairs wouldn't meet.) */
    @Override
    public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) {
        int tx = Math.floorDiv(x, TILE), tz = Math.floorDiv(z, TILE);
        BackroomsTiles t = BackroomsTiles.get(L);
        if (floor != 0) throw new net.lal.backrooms.panel.api.PanelApi.Refused("Only Level 0's main floor can be built again: the stairs of an upper one wouldn't meet.");
        if (!t.has(tx, tz) || !t.isV3(tx, tz)) return null;
        int base = t.floorY(tx, tz), y = base + floor * BackroomsGenerator.FLOOR_GAP;
        if (!t.hasFloor(tx, tz, y)) return null;
        return () -> {
            t.forgetFloor(tx, tz, y);
            BackroomsGenerator.generateFloor(L, tx, tz, floor, base, null, L.getRandom());
            return true;
        };
    }

    @Override
    public List<Floor> floors(ServerLevel L) {
        List<Floor> f = new ArrayList<>();
        int y = Level0Dimension.arrivalFloor(0);
        for (int k = 0; k <= UpperFloors.TOP; k++) f.add(new Floor("" + k, k == 0 ? "Level 0" : "Upper floor " + k, y + k * BackroomsGenerator.FLOOR_GAP, y + (k + 1) * BackroomsGenerator.FLOOR_GAP - 1));
        return f;
    }

    @Override
    public List<Kind> kinds() {
        return List.of(new Kind("exit", "Exits", "door", 0xFFB9BDC9, false, false), new Kind("exit_real", "Real exits", "door", 0xFF63C98A, false, true), new Kind("exit_fake", "Fake exits", "door", 0xFFE06C5B, false, true),
                new Kind("shop", "The End Is Near", "star", 0xFFE7C94F, false, false), new Kind("photo", "The Photo", "star", 0xFFE7C94F, false, false),
                new Kind("torn", "Torn walls (the Fisher Mill)", "link", 0xFFC9604A, false, false), new Kind("odd", "Odd doors (Motion)", "door", 0xFF7FC46B, false, false),
                new Kind("lot", "Stairs to the Parking Lot", "down", 0xFFA9A79C, false, false), new Kind("basement", "Basement stairs", "down", 0xFF8C7A5E, true, false),
                new Kind("studio", "Stairwells to the Studio", "down", 0xFFAB82D9, true, false), new Kind("pit", "Bottomless pits (the Studio)", "down", 0xFFAB82D9, false, false),
                new Kind("offices", "Ways up to the Office Floors", "up", 0xFF9AA3BD, false, false), new Kind("up", "Stairs up", "up", 0xFFD9C35A, true, false), new Kind("down", "Stairs down", "down", 0xFFD9C35A, true, false),
                new Kind("flicker", "Flickering wallpaper", "bolt", 0xFFF0E6A8, true, false), new Kind("rotten", "Rotten patches (Water Damage)", "down", 0xFF6F9BB0, true, false), new Kind("fun", "A hole to Level Fun", "link", 0xFFE8779F, true, true), new Kind("room", "Special rooms", "star", 0xFFD9A066, true, false));
    }

    @Override
    public int size(int detail) { return detail == 0 ? TILE * FAR : TILE; }

    private static Known known(ServerLevel L, BackroomsTiles t, L0Style style, Map<Long, List<Object[]>> marks, int tx, int tz, int k) {
        Integer f = t.floorY(tx, tz);
        int y = (f == null ? Level0Dimension.arrivalFloor(0) : f) + k * BackroomsGenerator.FLOOR_GAP;
        boolean built = t.hasFloor(tx, tz, y), old = f != null && (!t.isV3(tx, tz) || built && t.planned(tx, tz, y) == null);
        List<Object[]> here = new ArrayList<>();
        for (Object[] m : marks.getOrDefault((long) tx << 32 | tz & 0xFFFFFFFFL, List.of())) { int at = ((BlockPos) m[2]).getY(); if (at >= y && at < y + BackroomsGenerator.FLOOR_GAP) here.add(m); }
        return new Known(y, built, !old, built && !old ? t.planned(tx, tz, y) : style, built ? L0Notes.get(L).at(tx, tz, y) : null, here);
    }

    /** Landmarks that have a kind of their own on the map; every other one of this level's is a special room by its own name. */
    private static final Map<String, String[]> MARKS = Map.ofEntries(Map.entry("l0:exit", new String[]{"exit_real", "A real exit"}), Map.entry("l0:fake_exit", new String[]{"exit_fake", "A fake exit"}),
            Map.entry("l0:stairwell_up", new String[]{"offices", "Stairwell to the Office Floors"}), Map.entry("l0:hatch_up", new String[]{"offices", "Hatch to the Office Floors"}), Map.entry("l0:lift", new String[]{"offices", "Lift to the Office Floors"}),
            Map.entry("fun_hole", new String[]{"fun", "A crawl hole to Level Fun"}), Map.entry("l0:rotten_patch", new String[]{"rotten", "A rotten patch, into Water Damage"}));
    /** Those the plan knows of anyway. */
    private static final java.util.Set<String> PLANNED = java.util.Set.of("l0:deep_pit", "l0:upper_stair", "l0:basement_stair", "l0:studio_stair", "l0:water_stair", "l0:furnished");
    private static Map<Long, List<Object[]>> marks = Map.of();
    private static long marked = Long.MIN_VALUE;
    private static Object of;

    /** The places written down as they were built, by section: {kind, title, where}. Looked through again every couple of seconds at most. */
    private static Map<Long, List<Object[]>> marks(ServerLevel L) {
        long now = L.getServer().getTickCount();
        if (of == L.getServer() && now - marked < 40 && now >= marked) return marks;
        Map<Long, List<Object[]>> out = new java.util.HashMap<>();
        Landmarks l = Landmarks.get(L.getServer());
        String dim = L.dimension().identifier().toString();
        for (String q : List.copyOf(l.kinds())) {
            String[] to = MARKS.get(q);
            if (to == null) { if (!q.startsWith("l0:") || PLANNED.contains(q)) continue; to = new String[]{"room", words(q.substring(3))}; }
            for (Landmarks.At a : l.all(q)) {
                BlockPos p = a.pos();
                if (a.dimension().equals(dim)) out.computeIfAbsent((long) Math.floorDiv(p.getX(), TILE) << 32 | Math.floorDiv(p.getZ(), TILE) & 0xFFFFFFFFL, w -> new ArrayList<>()).add(new Object[]{to[0], to[1], p});
            }
        }
        of = L.getServer();
        marked = now;
        return marks = out;
    }

    @Override
    public Job ask(ServerLevel L, int k, int detail, int i, int j) {
        BackroomsTiles t = BackroomsTiles.get(L);
        L0Style style = t.style();
        long seed = L.getSeed();
        int n = detail == 0 ? FAR : 1;
        Map<Long, List<Object[]>> marks = marks(L);
        Known[][] all = new Known[n][n];
        StringBuilder stamp = new StringBuilder(style.name());
        for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) {
            Known q = all[a][b] = known(L, t, style, marks, i * n + a, j * n + b, k);
            stamp.append(q.built ? 'b' : '.').append(q.planned ? q.style.ordinal() : 9);
            for (Object[] m : q.marks) stamp.append(m[0]).append(((BlockPos) m[2]).asLong());
        }
        return new Job(stamp.toString(), c -> {
            for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) if (n == 1) near(c, seed, i, j, k, all[0][0]); else far(c, seed, i * n + a, j * n + b, k, all[a][b]);
        });
    }

    /** A floor of a section, planned (and kept a while: looking closer asks for it again). */
    public static Layout plan(long seed, L0Style style, int tx, int tz, int k, int y, L0Notes.Note note) {
        String key = seed + "," + style + "," + tx + "," + tz + "," + k + "," + y + "," + (note == null);
        Layout L = PLANS.get(key);
        if (L == null) PLANS.put(key, L = L0Build.foresee(seed, style, tx, tz, k, y, note));
        return L;
    }

    // ------------------------------------------------------------------ from afar

    private static final int ROOMS = 0xFF8A7A3C, OPEN = 0xFFB5A55A, OLD = 0xFF4B4F5C;

    private static void far(Canvas c, long seed, int tx, int tz, int k, Known q) {
        int x0 = tx * TILE, z0 = tz * TILE;
        double lit = q.built ? 1.18 : 1;                                       // (somebody has been there)
        if (!q.planned) c.box(x0 + 2, z0 + 2, x0 + TILE - 3, z0 + TILE - 3, Canvas.shade(OLD, lit));
        else {
            L0Style.Section s = L0Style.section(seed, q.style, tx, tz, k);
            double by = lit * (1 - .06 * k);
            c.box(x0 + 2, z0 + 2, x0 + TILE - 3, z0 + TILE - 3, Canvas.shade(ROOMS, by));
            for (int b = 0; b < L0Style.CELLS; b++) for (int a = 0; a < L0Style.CELLS; a++) if (s.open[a][b]) {
                int e = a;
                while (e + 1 < L0Style.CELLS && s.open[e + 1][b]) e++;
                c.box(x0 + Math.max(2, s.x[a]), z0 + Math.max(2, s.z[b]), x0 + Math.min(TILE - 3, s.x[e + 1] - 1), z0 + Math.min(TILE - 3, s.z[b + 1] - 1), Canvas.shade(OPEN, by));
                a = e;
            }
            if (s.lane != null) { if (s.lane[0] == 0) c.box(x0, z0 + s.lane[1], x0 + TILE - 1, z0 + s.lane[1] + 7, 0xFFE9DFA6); else c.box(x0 + s.lane[1], z0, x0 + s.lane[1] + 7, z0 + TILE - 1, 0xFFE9DFA6); }
        }
        places(c, seed, tx, tz, k, q);
    }

    /** The rare places: worked out for this section alone, and only planned if there's one whose spot comes from the plan. */
    private static void places(Canvas c, long seed, int tx, int tz, int k, Known q) {
        int x0 = tx * TILE, z0 = tz * TILE, y = q.y + 1;
        for (Object[] m : q.marks) mark(c, (String) m[0], (String) m[1], (BlockPos) m[2]);
        if (!q.planned) return;
        BlockPos o = new BlockPos(x0, q.y, z0);
        boolean exit = !q.built && L0Dice.exit(seed, o) != 0, odd = L0Dice.odd(seed, tx, tz, k), down = k == 0 && (L0Dice.lot(seed, tx, tz) || L0Dice.basement(seed, tx, tz)), photo = k == 0 && ThePhoto.here(seed, tx, tz);
        EndShop.Shop shop = k == 0 ? EndShop.of(seed, tx, tz) : null;
        if (!exit && !odd && !down && !photo && shop == null && !net.lal.backrooms.level0.L0Plan.mayTear(seed, tx, tz, k)) return;
        points(c, seed, plan(seed, q.style, tx, tz, k, q.y, q.note), q);
    }

    private static void mark(Canvas c, String kind, String title, BlockPos p) {
        boolean exit = kind.startsWith("exit");
        c.point(kind, title, p.getX() + .5, p.getY(), p.getZ() + .5, kind.equals("fun"), exit ? "exit" : null);
    }

    private static void points(Canvas c, long seed, Layout L, Known q) {
        int y = L.origin.getY() + 1, x0 = L.origin.getX(), z0 = L.origin.getZ(), k = L.floorIndex;
        L0Spots s = L.spots;
        if (!q.built && s.exit != null) mark(c, s.real ? "exit_real" : "exit_fake", s.real ? "A real exit" : "A fake exit", L0Spots.at(L, s.exit));
        if (s.odd != null) mark(c, "odd", "The odd door to Motion", L0Spots.at(L, s.odd));
        if (s.flicker != null) mark(c, "flicker", "Flickering wallpaper", L0Spots.at(L, s.flicker));
        if (L.shop != null) mark(c, "shop", "The End Is Near", new BlockPos(x0 + L.shop.x0() + L.shop.w() / 2, y, z0 + L.shop.z0() + L.shop.d() / 2));
        if (L.photo != null) mark(c, "photo", "The Photo", new BlockPos(x0 + L.photo.x(), y, z0 + L.photo.z()));
        if (L.tear != null) mark(c, "torn", "A torn wall, into the Fisher Mill", new BlockPos(x0 + L.tear[0], y, z0 + L.tear[1]));
        if (L.deepPit != null) mark(c, "pit", "A pit with no bottom", new BlockPos(x0 + L.deepPit[0], y, z0 + L.deepPit[1]));
        if (L.stairDown != null && L.photo == null && L.shop == null) {
            boolean lot = L0Dice.lot(seed, L.tileX, L.tileZ);
            mark(c, lot ? "lot" : "basement", lot ? "Stairs to the Parking Lot" : "Stairs to a basement", new BlockPos(x0 + L.stairDown[0], y, z0 + L.stairDown[1]));
        }
        if (k == 0 && StudioLinks.hasLevel0Stair(seed, L.tileX, L.tileZ)) {
            int[] h = net.lal.backrooms.layers.Shaft.cellCenter(seed, L.tileX, L.tileZ, net.lal.backrooms.layers.Shaft.SALT_LS);
            mark(c, "studio", "Stairwell to the Studio", new BlockPos(h[0], y, h[1]));
        }
        if (L.stairUp != null) mark(c, "up", "Stairs up", new BlockPos(x0 + L.stairUp[0], y, z0 + L.stairUp[1]));
        for (int[] d : L.stairs) if (d[4] == L.origin.getY()) mark(c, "down", "Stairs down", new BlockPos(x0 + d[0], y, z0 + d[1]));
    }

    // ------------------------------------------------------------------ close to

    /** By what the floor's made of, as the builder numbers them: carpet, concrete, asphalt and its line, red carpet, wood, mustard, pale, the shop's, tan. */
    private static final int[] FLOORS = {0xFF6B6032, 0xFF55575C, 0xFF3C3E44, 0xFF8A8A7A, 0xFF7A3530, 0xFF6E5036, 0xFF7D6A2C, 0xFF8C8566, 0xFF5F6B6E, 0xFF7A6748};
    private static final int WALL = 0xFFD9C97A, LOW = 0xFFA59A5E, HOLE = 0xFF08090C, THING = 0xFF9C8352, BOX = 0xFFB98A4E, STAIR = 0xFFCDBB72;

    private static void near(Canvas c, long seed, int tx, int tz, int k, Known q) {
        int x0 = tx * TILE, z0 = tz * TILE;
        if (!q.planned) {
            c.box(x0, z0, x0 + TILE - 1, z0 + TILE - 1, 0xFF23262E);
            c.label("From before Beta 1.3: turn on real blocks to see it", x0 + TILE / 2., z0 + TILE / 2., TILE);
            for (Object[] m : q.marks) mark(c, (String) m[0], (String) m[1], (BlockPos) m[2]);
            return;
        }
        Layout L = plan(seed, q.style, tx, tz, k, q.y, q.note);
        int[][] on = new int[BackroomsGenerator.SIZE][BackroomsGenerator.SIZE];
        for (int[] e : L.extras) {
            int v = switch (e[3]) {
                case BackroomsGenerator.K_WALL, BackroomsGenerator.K_CAP -> LOW;
                case BackroomsGenerator.K_BOX, BackroomsGenerator.K_SUPPLY, BackroomsGenerator.K_SHELVING -> BOX;
                case BackroomsGenerator.K_CARPET, BackroomsGenerator.K_SLAB, BackroomsGenerator.K_AIR -> 0;
                case BackroomsGenerator.K_STAIRS -> STAIR;
                default -> e[1] <= 2 ? THING : 0;
            };
            if (v != 0 && e[1] <= 3) on[e[0]][e[2]] = v;
        }
        c.grid(0, 0, TILE, TILE, (x, z) -> {
            if (L.airTop[x][z] == 0) {
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                    int p = x + a, r = z + b;
                    if (p < 0 || r < 0 || p >= TILE || r >= TILE || L.airTop[p][r] > 0) return WALL;
                }
                return 0;                                                      // (solid all round: nothing to see)
            }
            if (L.noFloor[x][z] || L.pit[x][z]) return HOLE;
            if (on[x][z] != 0) return on[x][z];
            int m = L.floorMat[x][z], f = FLOORS[m >= 0 && m < FLOORS.length ? m : 0];
            return Canvas.shade(f, (L.openFloor[x][z] ? 1.12 : 1) + L.rise[x][z] * .07);
        });
        for (int[] r : new int[][]{L.stairUp, L.stairDown}) if (r != null && L.photo == null && L.shop == null) {
            int[] m = L0Build.rect(r, 1, r == L.stairUp ? BackroomsGenerator.STAIR_LEN : 9);
            c.box(x0 + m[0], z0 + m[1], x0 + m[2], z0 + m[3], WALL);
            c.box(x0 + m[0] + 1, z0 + m[1] + 1, x0 + m[2] - 1, z0 + m[3] - 1, STAIR);
        }
        if (L.shop != null) c.label("The End Is Near", x0 + L.shop.x0() + L.shop.w() / 2., z0 + L.shop.z0() + L.shop.d() / 2., L.shop.w());
        for (int i = 0; i < L.zones.size() && i < L.zoneVariants.size(); i++) {
            int[] z = L.zones.get(i);
            String v = L.zoneVariants.get(i);
            if (v == null || v.isEmpty() || v.equals("open_space")) continue;
            c.label(words(v), x0 + (z[0] + z[2]) / 2., z0 + (z[1] + z[3]) / 2., z[2] - z[0]);
        }
        for (Object[] m : q.marks) mark(c, (String) m[0], (String) m[1], (BlockPos) m[2]);
        points(c, seed, L, q);
    }

    static String words(String id) {
        String s = id.replace('_', ' ').strip();
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @Override public String climbs() { return "up"; }

    @Override
    public java.util.function.Supplier<Slice[]> slice(ServerLevel L, int[] x, int[] z) {
        BackroomsTiles t = BackroomsTiles.get(L);
        long seed = L.getSeed();
        int n = floors(L).size();
        List<Map<Long, Known>> known = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            Map<Long, Known> m = new java.util.HashMap<>();
            for (int i = 0; i < x.length; i++) { int a = Math.floorDiv(x[i], TILE), b = Math.floorDiv(z[i], TILE), f = k; m.computeIfAbsent((long) a << 32 | b & 0xFFFFFFFFL, q -> known(L, t, t.style(), Map.of(), a, b, f)); }
            known.add(m);
        }
        return () -> {
            Slice[] out = new Slice[n];
            for (int k = 0; k < n; k++) {
                byte[] w = new byte[x.length];
                for (int i = 0; i < x.length; i++) {
                    int a = Math.floorDiv(x[i], TILE), b = Math.floorDiv(z[i], TILE), p = x[i] - a * TILE, o = z[i] - b * TILE;
                    Known q = known.get(k).get((long) a << 32 | b & 0xFFFFFFFFL);
                    if (!q.planned) { w[i] = PlanMap.UNSURE; continue; }
                    Layout M = plan(seed, q.style, a, b, k, q.y, q.note);
                    w[i] = M.airTop[p][o] == 0 ? PlanMap.WALL : M.noFloor[p][o] || M.pit[p][o] ? PlanMap.DROP : M.airTop[p][o] < 3 ? PlanMap.LOW : PlanMap.FLOOR;
                }
                out[k] = new Slice(w, null);
            }
            return out;
        };
    }

    // ------------------------------------------------------------------ against the world

    @Override
    public java.util.function.Supplier<Check> check(ServerLevel L, int k, int x0, int z0, int w, int d) {
        BackroomsTiles t = BackroomsTiles.get(L);
        long seed = L.getSeed();
        int y = floors(L).get(k).y0(), ax = Math.floorDiv(x0, TILE), az = Math.floorDiv(z0, TILE), nx = Math.floorDiv(x0 + w - 1, TILE) - ax + 1, nz = Math.floorDiv(z0 + d - 1, TILE) - az + 1;
        Known[][] all = new Known[nx][nz];
        for (int a = 0; a < nx; a++) for (int b = 0; b < nz; b++) all[a][b] = known(L, t, t.style(), Map.of(), ax + a, az + b, k);
        return () -> {
            Layout[][] plans = new Layout[nx][nz];
            for (int a = 0; a < nx; a++) for (int b = 0; b < nz; b++) {
                Known q = all[a][b];
                if (q.planned && q.built && q.note != null) plans[a][b] = plan(seed, q.style, ax + a, az + b, k, q.y, q.note);
            }
            return (x, z, r, cx, cz) -> {
                int a = Math.floorDiv(x, TILE) - ax, b = Math.floorDiv(z, TILE) - az, p = Math.floorMod(x, TILE), o = Math.floorMod(z, TILE);
                Layout M = a < 0 || b < 0 || a >= nx || b >= nz ? null : plans[a][b];
                if (M == null || p < 2 || o < 2 || p >= TILE - 1 || o >= TILE - 1) return 0;                          // (the edges belong to whichever side was built last)
                int h = M.airTop[p][o];
                for (int[] v : new int[][]{M.stairUp, M.stairDown}) if (v != null) { int[] m = L0Build.rect(v, 2, BackroomsGenerator.STAIR_LEN + 2); if (p >= m[0] && p <= m[2] && o >= m[1] && o <= m[3]) return 0; }     // (steps, not floor)
                if (h != 0 && (h < 3 || M.rise[p][o] != 0 || M.noFloor[p][o])) return 0;
                boolean one = Real.solid(r.at(cx, y + 1, cz)), two = Real.solid(r.at(cx, y + 2, cz));
                return h == 0 ? one && two ? 1 : 2 : one && two ? 2 : 1;
            };
        };
    }
}
