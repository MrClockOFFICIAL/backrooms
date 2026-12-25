package net.lal.backrooms.home;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.home.HomePlan.Area;
import net.lal.backrooms.home.HomePlan.Kind;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** What is in the rooms of one section's floor. Things against walls only go where the wall is a wall, and nothing on the floor ever cuts a room in two. */
public final class HomeRooms {
    private static final int S = HomePlan.S;
    public static final Direction[] FACES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    /** An object's first block (y counted from the floor's own), the way it faces, and what it is. */
    public record Thing(String name, int x, int y, int z, int f) {}

    /** A window: the wall cell and the way its glass looks. */
    record Pane(int x, int z, int f, int kind) {}

    final HomePlan p;
    public final List<Thing> things = new ArrayList<>();
    final List<Pane> panes = new ArrayList<>();
    /** Light switches: the cell and the way they face. */
    final List<int[]> switches = new ArrayList<>();
    /** Doors that open on a wall: the wall cell, the way it faces, and which door. */
    final List<int[]> nothing = new ArrayList<>();
    /** The glowing door here (wall cell, the way it faces), or null; and the front door. */
    int[] glow, front;
    /** The door of a house front inside a room (wall cell, the way it faces), or null. */
    public int[] house;
    /** Where a ceiling that is too low is lower still. */
    final List<int[]> low = new ArrayList<>();
    /** Fences in the front gardens: x, z, and 0 white pickets, 1 red boards. */
    final List<int[]> fences = new ArrayList<>();
    private final boolean[][][] used = new boolean[S][5][S];
    private final boolean[][] wallUsed = new boolean[S][S];
    private Random r;

    public HomeRooms(HomePlan p) {
        this.p = p;
        for (var d : p.doors) for (int a = -4; a <= 4; a++) { int u = d.ns() ? d.x() + a : d.x(), v = d.ns() ? d.z() : d.z() + a; if (HomePlan.in(u, v) && Math.abs(a) <= (d.type() == 4 ? 4 : d.type() == 2 ? 2 : 1)) wallUsed[u][v] = true; }
        r = new Random(HomePlan.mix(p.seed, p.k, p.i, p.j, 0xD002L));
        for (int[] d : p.fronts) {                                                         // a front door that doesn't open, and a window each side of it
            if (!wall(d[0], d[1])) continue;
            wallUsed[d[0]][d[1]] = true;
            nothing.add(new int[]{d[0], d[1], d[2], 3});
            for (int o = -2; o <= 2; o += 4) {
                int x = d[0] + (d[2] % 2 == 0 ? o : 0), z = d[1] + (d[2] % 2 == 0 ? 0 : o);
                if (!wall(x, z) || wallUsed[x][z] || !free(x + HomePlan.DX[d[2]], z + HomePlan.DZ[d[2]])) continue;
                wallUsed[x][z] = true;
                panes.add(new Pane(x, z, d[2], 0));
            }
        }
        if (p.sub > 0) facades();
        for (Area a : p.areas) if (HomePlan.houseFront(a) >= 0) houseFront(a);
        doors();
        for (Area a : p.areas) { r = new Random(a.roll); room(a); }
    }

    // ------------------------------------------------------------------ where things can go

    boolean free(int x, int z) { return HomePlan.in(x, z) && p.cell[x][z] == HomePlan.FREE; }

    private boolean wall(int x, int z) { return HomePlan.in(x, z) && p.cell[x][z] == HomePlan.WALL; }

    private boolean fits(Area a, String n, int x, int y, int z, int f, boolean against) {
        Direction d = FACES[f];
        for (var q : HomeProps.spec(n).parts()) {
            BlockPos o = StudioProps.offset(q, d);
            int u = x + o.getX(), v = z + o.getZ(), h = y + o.getY();
            if (u <= a.x0 || v <= a.z0 || u >= a.x1 || v >= a.z1 || !free(u, v) || h < 1 || h > 3 || used[u][h][v]) return false;
            if (y == 1 && HomeProps.spec(n).solid() && p.keep[u][v]) return false;
            if (against && q.z() == 0 && HomeProps.spec(n).parts().stream().noneMatch(e -> e.x() == q.x() && e.z() > 0)) {
                int bx = u - d.getStepX(), bz = v - d.getStepZ();
                if (!wall(bx, bz) || y > 1 && wallUsed[bx][bz]) return false;
            }
        }
        return true;
    }

    private boolean put(Area a, String n, int x, int y, int z, int f, boolean against) {
        if (!fits(a, n, x, y, z, f, against)) return false;
        var spec = HomeProps.spec(n);
        int before = spec.solid() && y == 1 ? pieces(a) : 0;
        for (var q : spec.parts()) { BlockPos o = StudioProps.offset(q, FACES[f]); used[x + o.getX()][y + o.getY()][z + o.getZ()] = true; }
        if (spec.solid() && y == 1 && pieces(a) > before) {
            for (var q : spec.parts()) { BlockPos o = StudioProps.offset(q, FACES[f]); used[x + o.getX()][y + o.getY()][z + o.getZ()] = false; }
            return false;
        }
        things.add(new Thing(n, x, y, z, f));
        return true;
    }

    /** Into how many pieces the walkable floor of a room is cut. */
    private int pieces(Area a) {
        boolean[][] seen = new boolean[S][S];
        int n = 0;
        ArrayDeque<int[]> open = new ArrayDeque<>();
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) {
            if (seen[x][z] || !HomePlan.stand(p.cell[x][z]) || used[x][1][z]) continue;
            n++;
            open.add(new int[]{x, z});
            seen[x][z] = true;
            while (!open.isEmpty()) {
                int[] c = open.poll();
                for (int f = 0; f < 4; f++) {
                    int u = c[0] + HomePlan.DX[f], v = c[1] + HomePlan.DZ[f];
                    if (u <= a.x0 || v <= a.z0 || u >= Math.min(S, a.x1) || v >= Math.min(S, a.z1) || seen[u][v] || !HomePlan.stand(p.cell[u][v]) || used[u][1][v]) continue;
                    seen[u][v] = true;
                    open.add(new int[]{u, v});
                }
            }
        }
        return n;
    }

    /** Every cell of a room with the way it'd face with a wall behind it, shuffled. */
    private List<int[]> spots(Area a) {
        List<int[]> out = new ArrayList<>();
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) if (free(x, z)) for (int f = 0; f < 4; f++) if (wall(x - HomePlan.DX[f], z - HomePlan.DZ[f])) out.add(new int[]{x, z, f});
        Collections.shuffle(out, r);
        return out;
    }

    /** Puts something against a wall somewhere; what it's put at, or null. */
    private int[] against(Area a, String n) {
        for (int[] s : spots(a)) if (put(a, n, s[0], 1, s[1], s[2], true)) return s;
        return null;
    }

    /** Hangs something on a wall, at a height. */
    private int[] hang(Area a, String n, int y) {
        for (int[] s : spots(a)) if (put(a, n, s[0], y, s[1], s[2], true)) return s;
        return null;
    }

    /** Stands something out in the room, near the middle if it can. */
    private int[] middle(Area a, String n) {
        List<int[]> c = new ArrayList<>();
        double cx = (a.x0 + a.x1) / 2., cz = (a.z0 + a.z1) / 2.;
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) for (int f = 0; f < 4; f++) c.add(new int[]{x, z, f});
        Collections.shuffle(c, r);
        c.sort(java.util.Comparator.comparingDouble(q -> Math.round(Math.hypot(q[0] - cx, q[1] - cz))));
        for (int[] s : c) if (put(a, n, s[0], 1, s[1], s[2], false)) return s;
        return null;
    }

    private int[] anywhere(Area a, String n) {
        for (int t = 0; t < 30; t++) { int x = a.x0 + 1 + r.nextInt(Math.max(1, a.w())), z = a.z0 + 1 + r.nextInt(Math.max(1, a.d())), f = r.nextInt(4); if (put(a, n, x, 1, z, f, false)) return new int[]{x, z, f}; }
        return null;
    }

    private void maybe(int percent, Runnable what) { if (r.nextInt(100) < percent) what.run(); }

    private String pick(String... of) { return of[r.nextInt(of.length)]; }

    private void pictures(Area a, int n) { for (int q = 0; q < n; q++) hang(a, pick("picture_1", "picture_2", "picture_3", "picture_1", "picture_2", "picture_family"), 2); }

    /** A window in a wall where there's nothing against it. */
    private void window(Area a, int kind, int n) {
        for (int[] s : spots(a)) {
            int wx = s[0] - HomePlan.DX[s[2]], wz = s[1] - HomePlan.DZ[s[2]];
            if (n <= 0) return;
            if (wallUsed[wx][wz] || used[s[0]][2][s[1]] || wx == 0 && wz == 0) continue;
            wallUsed[wx][wz] = true;
            panes.add(new Pane(wx, wz, s[2], kind));
            n--;
        }
    }

    /** A length of kitchen along a wall: counters with a sink, a stove, a fridge at one end, cupboards over them. */
    private void kitchen(Area a, String c, boolean broken) {
        int best = 0, bf = 0, bx = 0, bz = 0;
        for (int f = 0; f < 4; f++) for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) {
            int n = 0;
            while (n < 7) {
                int u = x + ((f & 1) == 0 ? n : 0), v = z + ((f & 1) == 0 ? 0 : n);
                if (u >= a.x1 || v >= a.z1 || !fits(a, "counter_white", u, 1, v, f, true)) break;
                n++;
            }
            if (n > best || n == best && r.nextInt(3) == 0) { best = n; bf = f; bx = x; bz = z; }
        }
        if (best < 2) return;
        String[] row = new String[best];
        Arrays.fill(row, "counter_" + c);
        row[best / 2] = "sink_" + c;
        if (best > 2) row[r.nextBoolean() ? 0 : best - 1] = "fridge";
        if (best > 3) row[best / 2 == 1 ? 2 : 1] = "stove";
        if (best > 4) row[best / 2 + 1] = "microwave";
        for (int n = 0; n < best; n++) {
            if (broken && r.nextInt(3) == 0) continue;
            int u = bx + ((bf & 1) == 0 ? n : 0), v = bz + ((bf & 1) == 0 ? 0 : n);
            if (put(a, row[n], u, 1, v, bf, true) && !row[n].equals("fridge") && !(broken && r.nextBoolean())) put(a, "cupboard_" + c, u, 3, v, bf, true);
        }
    }

    /** A table with chairs drawn up to it. */
    private void table(Area a, String n) {
        int[] t = middle(a, n);
        if (t == null) return;
        BlockPos.MutableBlockPos lo = new BlockPos.MutableBlockPos(99, 0, 99), hi = new BlockPos.MutableBlockPos(-99, 0, -99);
        for (var q : HomeProps.spec(n).parts()) { BlockPos o = StudioProps.offset(q, FACES[t[2]]); lo.set(Math.min(lo.getX(), t[0] + o.getX()), 0, Math.min(lo.getZ(), t[1] + o.getZ())); hi.set(Math.max(hi.getX(), t[0] + o.getX()), 0, Math.max(hi.getZ(), t[1] + o.getZ())); }
        for (int x = lo.getX(); x <= hi.getX(); x++) { maybe(85, chair(a, x, lo.getZ() - 1, 2)); maybe(85, chair(a, x, hi.getZ() + 1, 0)); }
        if (r.nextBoolean()) for (int z = lo.getZ(); z <= hi.getZ(); z++) { maybe(60, chair(a, lo.getX() - 1, z, 1)); maybe(60, chair(a, hi.getX() + 1, z, 3)); }
        put(a, "chandelier", lo.getX(), 3, lo.getZ(), 0, false);
    }

    private Runnable chair(Area a, int x, int z, int f) { return () -> put(a, "chair", x, 1, z, f, false); }

    // ------------------------------------------------------------------ doors that go nowhere, and the two that do

    private void doors() {
        boolean back = HomePlan.wayBack(p.seed, p.k, p.i, p.j), out = HomePlan.frontDoor(p.seed, p.k, p.i, p.j);
        List<Area> all = new ArrayList<>(p.areas);
        Collections.shuffle(all, r);
        for (Area a : p.areas) if (a.kind == Kind.NOOK && a.fixed) glow = door(a, 4);
        for (Area a : p.areas) if (a.kind == Kind.DEEP_DOOR && glow == null) glow = door(a, 4);
        for (Area a : all) {
            if (a.kind == Kind.BLACK || a.kind == Kind.STREET || a.kind.big() || a.w() < 3 || a.d() < 3) continue;
            if (back && glow == null) { glow = door(a, 4); continue; }
            if (out && front == null && (a.kind == Kind.HALL || a.kind == Kind.LIVING || a.kind == Kind.GREAT)) { front = door(a, 5); continue; }
            if (r.nextInt(100) < (a.kind == Kind.HALL ? 45 : a.kind == Kind.ODD ? 30 : 6)) { int[] d = door(a, r.nextInt(5) == 0 ? 3 : r.nextInt(3)); if (d != null) nothing.add(d); }
        }
        if (out && front == null) for (Area a : all) if (front == null && a.kind != Kind.BLACK && a.kind != Kind.STREET && !a.kind.big()) front = door(a, 5);
        for (Area a : p.areas) if (a.kind == Kind.STREET && p.street > 0 && p.street < 3) for (int x = 3; x < S - 2; x += 5) for (int z : new int[]{11, 28}) {      // the house fronts' own doors
            int f = z == 11 ? 2 : 0, iz = z == 11 ? 12 : 27;
            if (!wall(x, z) || wallUsed[x][z] || wallUsed[x - 1][z] || wallUsed[x + 1][z] || !free(x, iz)) continue;
            wallUsed[x][z] = true;
            nothing.add(new int[]{x, z, f, 3});
        }
    }

    /** Room for a door in a wall of a room: the wall cell, the way it faces, and which. */
    private int[] door(Area a, int which) {
        for (int[] s : spots(a)) {
            int wx = s[0] - HomePlan.DX[s[2]], wz = s[1] - HomePlan.DZ[s[2]], sx = HomePlan.DZ[s[2]], sz = HomePlan.DX[s[2]];
            if (wallUsed[wx][wz] || !wall(wx + sx, wz + sz) || !wall(wx - sx, wz - sz) || wallUsed[wx + sx][wz + sz] || wallUsed[wx - sx][wz - sz] || wx < 1 || wz < 1) continue;
            wallUsed[wx][wz] = true;
            p.keep[s[0]][s[1]] = true;
            return new int[]{wx, wz, s[2], which};
        }
        return null;
    }

    // ------------------------------------------------------------------ the rooms

    private void room(Area a) {
        boolean bare = r.nextInt(100) < 24;                                                // carpet, a light, and nothing else
        int n = a.w() * a.d();
        switch (a.kind) {
            case HALL, REPEAT -> {
                if (a.kind == Kind.REPEAT) { repeat(a); break; }
                pictures(a, r.nextInt(3) + n / 30);
                maybe(35, () -> hang(a, "sconce", 2));
                maybe(18, () -> against(a, "side_lamp"));
                maybe(8, () -> hang(a, "mirror", 1));
                maybe(12, () -> hang(a, "thermostat", 2));
            }
            case LIVING, TREE -> living(a, bare && a.kind != Kind.TREE);
            case NORMAL -> {
                living(a, false);
                against(a, "bookcase");
                against(a, "plant");
                against(a, "rocker");
                hang(a, "fish", 2);
                pictures(a, 2);
            }
            case GREAT -> {
                against(a, r.nextBoolean() ? "fireplace" : "fireplace_cold");
                maybe(60, () -> anywhere(a, "sofa_" + pick("brown", "grey", "green")));
                maybe(50, () -> against(a, "plant"));
                pictures(a, 2);
                window(a, 0, 3);
            }
            case KITCHEN -> {
                String c = r.nextBoolean() ? "white" : "oak";
                kitchen(a, c, false);
                if (n >= 34) maybe(55, () -> middle(a, "island_" + c));
                else maybe(30, () -> table(a, "table"));
                maybe(30, () -> hang(a, "phone", 2));
                maybe(35, () -> hang(a, "clock", 2));
                maybe(50, () -> window(a, r.nextInt(3) == 0 ? 1 : 0, 1));
            }
            case DINING -> {
                if (!bare) table(a, r.nextInt(3) == 0 ? "table_set" : "table");
                maybe(45, () -> against(a, "china_cabinet"));
                maybe(35, () -> against(a, "sliding_door"));
                pictures(a, 1 + r.nextInt(2));
                window(a, r.nextInt(2), r.nextInt(2));
            }
            case BED -> {
                if (!bare) against(a, r.nextBoolean() ? "bed_pink" : "bed_blue");
                against(a, r.nextInt(4) == 0 ? "side_lamp_off" : "side_lamp");
                maybe(55, () -> against(a, "dresser"));
                maybe(30, () -> against(a, "wardrobe"));
                maybe(7, () -> against(a, "crib"));
                maybe(25, () -> fan(a));
                pictures(a, r.nextInt(2));
                window(a, r.nextInt(4) == 0 ? 1 : 0, 1);
            }
            case BATH -> { against(a, "vanity"); against(a, "toilet"); maybe(70, () -> against(a, "bathtub")); hang(a, "towels", 2); }
            case BASEMENT -> {
                window(a, 3, p.k < 5 ? 0 : r.nextInt(2));
                maybe(16, () -> against(a, "coffee_table"));
                maybe(14, () -> against(a, r.nextInt(3) == 0 ? "tv_old_on" : "tv_old"));
                maybe(16, () -> against(a, "chair_carved"));
                maybe(14, () -> against(a, "boxes"));
                maybe(12, () -> against(a, "side_lamp"));
                maybe(8, () -> against(a, "sofa_brown"));
                maybe(8, () -> against(a, "water_heater"));
                maybe(10, () -> pictures(a, 1));
            }
            case LAUNDRY -> { against(a, "washer"); against(a, "dryer"); maybe(60, () -> against(a, "laundry_sink")); maybe(50, () -> against(a, "basket")); maybe(35, () -> against(a, "water_heater")); maybe(35, () -> against(a, "furnace")); }
            case CLOSET -> { maybe(35, () -> against(a, "boxes")); maybe(12, () -> against(a, "basket")); }
            case SUNROOM -> { against(a, "sliding_door"); against(a, "sliding_door"); for (int q = 0; q < 2; q++) against(a, "chair_wicker"); for (int q = 0; q < 3; q++) against(a, pick("plant", "fern")); maybe(40, () -> against(a, "fireplace_cold")); fan(a); }
            case THEATRE -> theatre(a);
            case ATTIC -> {
                maybe(45, () -> against(a, "mattress"));
                maybe(50, () -> window(a, r.nextBoolean() ? 1 : 0, 1));
                maybe(30, () -> against(a, "boxes"));
                maybe(30, () -> against(a, "side_lamp"));
                maybe(15, () -> against(a, "chair_carved"));
                maybe(8, () -> against(a, "crib"));
            }
            case GARAGE -> { against(a, "shelf_tools"); against(a, "workbench"); garageDoor(a); maybe(50, () -> against(a, "boxes")); }
            case NOOK -> { against(a, "side_lamp"); hang(a, "clock", 2); }                            // (its desk is the offices' own: HomeRender)
            case RENOVATION -> { kitchen(a, "oak", true); maybe(60, () -> anywhere(a, "boxes")); maybe(40, () -> anywhere(a, "boxes")); }
            case DUNES -> { maybe(50, () -> against(a, "chair_carved")); maybe(30, () -> against(a, "tv_old")); }
            case ODD -> odd(a);
            case STAIRWELL -> pictures(a, 1);
            case STREET -> street(a);
            case UPSIDE -> upside(a);
            case BIRTHDAY -> {
                table(a, "cake_table");
                for (int q = 0; q < 4; q++) against(a, "balloons");
                hang(a, "banner", 3);
                against(a, "presents");
                hang(a, "banner", 3);
            }
            case MODEL -> {
                against(a, "sofa_grey"); against(a, "bookcase"); against(a, "floor_lamp"); against(a, "plant"); against(a, "china_cabinet");
                table(a, "table_set");
                for (int q = 0; q < 4; q++) anywhere(a, q < 3 ? "rope" : "card");
                for (int q = 0; q < 6; q++) anywhere(a, "price_tag");
                anywhere(a, "fruit_bowl");
                pictures(a, 2);
                window(a, 2, 2);
            }
            case YOURS -> { against(a, "bed_blue"); against(a, "side_lamp"); against(a, "dresser"); hang(a, "poster", 2); against(a, "bookcase"); window(a, 1, 1); plate(a); }
            case SQUASH -> squash(a);
            case DOORS -> { for (int[] s : spots(a)) { int wx = s[0] - HomePlan.DX[s[2]], wz = s[1] - HomePlan.DZ[s[2]]; if (wx > 0 && wz > 0 && !wallUsed[wx][wz] && !used[s[0]][1][s[1]]) { wallUsed[wx][wz] = true; nothing.add(new int[]{wx, wz, s[2], r.nextInt(3)}); } } }
            case SINKS -> {                                                                     // every wall of it, and rows down the middle if there is room
                for (int[] s : spots(a)) put(a, "vanity", s[0], 1, s[1], s[2], true);
                for (int x = a.x0 + 3; x < a.x1 - 2; x += 3) for (int z = a.z0 + 3; z < a.z1 - 2; z++) put(a, "vanity", x, 1, z, 3, false);
            }
            case BEDS -> {                                                                      // wall to wall: only what it takes to walk through is left
                String of = r.nextBoolean() ? "bed_pink" : "bed_blue";
                int f = r.nextInt(4);
                for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) put(a, of, x, 1, z, f, false);
            }
            case SETS -> sets(a);
            case DEEP_DOOR, BLACK, GIANT, TAPER, COPIES, YARD, FLIGHTS, NEST, CELLAR -> {}
        }
        if (!a.kind.big() && a.kind != Kind.BLACK && a.kind != Kind.STREET && a.kind != Kind.STAIRWELL) lightSwitch(a);
    }

    /** A kitchen with its ceiling just over your head, and in the parts nobody has to walk through, lower. */
    private void squash(Area a) {
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) used[x][3][z] = true;
        kitchen(a, r.nextBoolean() ? "white" : "oak", false);
        table(a, "table");
        hang(a, "clock", 2);
        // the ways between its doorways stay as they are
        boolean[][] way = new boolean[S][S];
        List<int[]> ends = new ArrayList<>();
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) if (p.cell[x][z] != HomePlan.FREE || p.keep[x][z] || !wall(a, x, z)) { way[x][z] = true; if (HomePlan.stand(p.cell[x][z])) ends.add(new int[]{x, z}); }
        for (int q = 1; q < ends.size(); q++) {
            int[][] from = new int[S * S][];
            ArrayDeque<int[]> open = new ArrayDeque<>(List.of(ends.get(0)));
            from[ends.get(0)[0] * S + ends.get(0)[1]] = ends.get(0);
            while (!open.isEmpty()) {
                int[] c = open.poll();
                for (int f = 0; f < 4; f++) {
                    int u = c[0] + HomePlan.DX[f], v = c[1] + HomePlan.DZ[f];
                    if (u <= a.x0 || v <= a.z0 || u >= Math.min(S, a.x1) || v >= Math.min(S, a.z1) || from[u * S + v] != null || !HomePlan.stand(p.cell[u][v]) || used[u][1][v]) continue;
                    from[u * S + v] = c;
                    open.add(new int[]{u, v});
                }
            }
            for (int[] c = ends.get(q); from[c[0] * S + c[1]] != null && !way(way, c, ends.get(0)); c = from[c[0] * S + c[1]]) way[c[0]][c[1]] = true;
        }
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) if (!way[x][z] && free(x, z) && !used[x][2][z]) { low.add(new int[]{x, z}); used[x][2][z] = true; }
    }

    private static boolean way(boolean[][] way, int[] c, int[] end) { way[c[0]][c[1]] = true; return Arrays.equals(c, end); }

    /** Whether there's wall, or more of the room, all round a cell. */
    private boolean wall(Area a, int x, int z) {
        for (int f = 0; f < 4; f++) { int u = x + HomePlan.DX[f], v = z + HomePlan.DZ[f]; if ((u <= a.x0 || v <= a.z0 || u >= a.x1 || v >= a.z1) && !(u >= S || v >= S) && !wall(u, v)) return false; }
        return true;
    }

    /** A whole wall of televisions, floor to ceiling, all of them on, and one chair. */
    private void sets(Area a) {
        int[] n = new int[4];
        for (int[] s : spots(a)) if (fits(a, "tv_cube", s[0], 1, s[1], s[2], true)) n[s[2]]++;
        int f = 0;
        for (int q = 1; q < 4; q++) if (n[q] > n[f]) f = q;
        for (int[] s : spots(a)) if (s[2] == f && put(a, "tv_cube", s[0], 1, s[1], f, true)) for (int y = 2; y < 4; y++) put(a, "tv_cube", s[0], y, s[1], f, false);
        middle(a, "chair");
    }

    /** Over the door of Your Room, on the outside: whose it is. */
    private void plate(Area a) {
        for (HomePlan.Door d : p.doors) for (int f = 0; f < 4; f++) {
            int ix = d.x() - HomePlan.DX[f], iz = d.z() - HomePlan.DZ[f], ox = d.x() + HomePlan.DX[f], oz = d.z() + HomePlan.DZ[f];
            if (ix <= a.x0 || iz <= a.z0 || ix >= a.x1 || iz >= a.z1 || ox < 1 || oz < 1 || ox > S - 2 || oz > S - 2) continue;
            things.add(new Thing("name_plate", ox, 3, oz, f));
            return;
        }
    }

    private void living(Area a, boolean bare) {
        if (a.kind == Kind.TREE) { against(a, "xmas_tree"); against(a, "presents"); against(a, "presents"); }
        if (!bare) {
            String sofa = "sofa_" + pick("brown", "grey", "green");
            int[] tv = against(a, r.nextInt(4) == 0 ? "tv_old_on" : r.nextInt(3) == 0 ? pick("tv_stand_on", "tv_stand_on", "tv_stand_snow", "tv_stand_menu") : "tv_stand");
            boolean set = false;
            if (tv != null) for (int d = 5; d >= 3 && !set; d--) {                                // a couch across from the TV, and a table between
                int x = tv[0] + HomePlan.DX[tv[2]] * d, z = tv[1] + HomePlan.DZ[tv[2]] * d, f = (tv[2] + 2) & 3, along = (tv[2] & 1) == 0 ? 1 : 0;
                for (int o = 0; o < 2 && !set; o++) set = put(a, sofa, x + o * along, 1, z + o * (1 - along), f, false);
                if (set) for (int o = 0; o < 2; o++) if (put(a, "coffee_table", tv[0] + HomePlan.DX[tv[2]] * (d - 2) + o * along, 1, tv[1] + HomePlan.DZ[tv[2]] * (d - 2) + o * (1 - along), f, false)) break;
            }
            if (!set) { against(a, sofa); maybe(50, () -> middle(a, "coffee_table")); }
            maybe(60, () -> against(a, "armchair_" + sofa.substring(5)));
            maybe(25, () -> against(a, "recliner"));
        } else maybe(30, () -> anywhere(a, "armchair_grey"));
        maybe(60, () -> against(a, r.nextBoolean() ? "floor_lamp" : "side_lamp"));
        maybe(35, () -> against(a, "bookcase"));
        maybe(30, () -> against(a, "plant"));
        maybe(20, () -> against(a, r.nextBoolean() ? "fireplace" : "fireplace_cold"));
        maybe(18, () -> against(a, "speaker"));
        maybe(a.kind == Kind.NORMAL ? 90 : 35, () -> fan(a));
        pictures(a, r.nextInt(3));
        window(a, r.nextInt(4) == 0 ? 1 : 0, 1 + r.nextInt(2));
    }

    private void fan(Area a) { put(a, r.nextInt(5) == 0 ? "fan_hub_off" : "fan_hub", (a.x0 + a.x1) / 2, 3, (a.z0 + a.z1) / 2, 0, false); }

    private void theatre(Area a) {
        int[] s = hang(a, "screen", 1);
        if (s == null) { against(a, "tv_stand_on"); s = new int[]{(a.x0 + a.x1) / 2, (a.z0 + a.z1) / 2, 0}; }
        int f = s[2], back = (f + 2) & 3;
        for (int d = 4; d < 14; d += 3) for (int o = -2; o <= 3; o += 2)
            put(a, "recliner", s[0] + HomePlan.DX[f] * d + ((f & 1) == 0 ? o : 0), 1, s[1] + HomePlan.DZ[f] * d + ((f & 1) == 0 ? 0 : o), back, false);
        against(a, "speaker");
        against(a, "speaker");
        put(a, "projector", s[0] + HomePlan.DX[f] * 4, 3, s[1] + HomePlan.DZ[f] * 4, back, false);
    }

    private void garageDoor(Area a) {
        for (int[] s : spots(a)) {
            int ax = (s[2] & 1) == 0 ? 1 : 0, az = 1 - ax;
            boolean ok = true;
            for (int q = 0; q < 4 && ok; q++) for (int y = 1; y < 4 && ok; y++) ok = fits(a, "garage_door", s[0] + ax * q, y, s[1] + az * q, s[2], true);
            if (!ok) continue;
            for (int q = 0; q < 4; q++) for (int y = 1; y < 4; y++) put(a, "garage_door", s[0] + ax * q, y, s[1] + az * q, s[2], true);
            return;
        }
    }

    /** Things where they don't belong. */
    private void odd(Area a) {
        switch (r.nextInt(9)) {
            case 0 -> { for (int q = 0; q < 5; q++) against(a, "chair"); }
            case 1 -> { int[] s = spots(a).stream().findFirst().orElse(null); if (s != null) put(a, "sofa_brown", s[0], 1, s[1], (s[2] + 2) & 3, false); }      // a couch facing the wall
            case 2 -> { middle(a, "bed_pink"); against(a, "stove"); }
            case 3 -> middle(a, "fridge");
            case 4 -> middle(a, "bathtub");
            case 5 -> { middle(a, "tv_old_on"); }
            case 6 -> { for (int q = 0; q < 4; q++) hang(a, "picture_same", 2); }
            case 7 -> { for (int q = 0; q < 6; q++) anywhere(a, "floor_lamp"); }
            default -> { for (int q = 0; q < 3; q++) { int[] d = door(a, r.nextInt(3)); if (d != null) nothing.add(d); } middle(a, "toilet"); }
        }
    }

    /** The same few steps of hallway, five times. */
    private void repeat(Area a) {
        boolean x = a.w() > a.d();
        for (int q = 0; q < 8; q++) {
            int at = (x ? a.x0 : a.z0) + 3 + q * 4, u = x ? at : a.x0 + 1, v = x ? a.z0 + 1 : at;
            if (at >= (x ? a.x1 : a.z1) || !HomePlan.in(u, v)) break;
            put(a, "picture_same", u, 2, v, x ? 2 : 1, true);
            int u2 = x ? at + 1 : a.x0 + 1, v2 = x ? a.z0 + 1 : at + 1;
            if (HomePlan.in(u2, v2)) put(a, "sconce", u2, 2, v2, x ? 2 : 1, true);
        }
    }

    private void upside(Area a) {
        for (String n : new String[]{"up_table", "up_sofa", "up_chair", "up_chair", "up_chair", "up_lamp"}) for (int t = 0; t < 40; t++) {
            int h = 1;
            for (var q : HomeProps.spec(n).parts()) h = Math.max(h, q.y() + 1);
            if (put(a, n, a.x0 + 1 + r.nextInt(a.w()), 4 - h, a.z0 + 1 + r.nextInt(a.d()), r.nextInt(4), false)) break;
        }
        middle(a, "up_dome");
    }

    /** The front of a house along a wall of a room: a front door that only looks like one, wall lamps by it, lit windows, a light hung over the step, and a mirror across from it. */
    private void houseFront(Area a) {
        r = new Random(a.roll ^ 0xF207L);
        boolean along = HomePlan.houseFront(a) == 0;
        int f = along ? 2 : 1, w = along ? a.z0 : a.x0, lo = (along ? a.x0 : a.z0) + 2, hi = Math.min(S - 1, along ? a.x1 : a.z1) - 2, door = p.frontDoorAt(a);
        if (door < 0) return;
        house = new int[]{along ? door : w, along ? w : door, f};
        for (int c = lo; c <= hi; c++) {
            int x = along ? c : w, z = along ? w : c, ix = x + HomePlan.DX[f], iz = z + HomePlan.DZ[f], d = Math.abs(c - door);
            if (!front(along, c, w)) continue;
            if (d == 0) { wallUsed[x][z] = true; p.keep[ix][iz] = true; nothing.add(new int[]{x, z, f, 3}); }
            else if (d == 1) { put(a, "sconce", ix, 2, iz, f, true); wallUsed[x][z] = true; }
            else if (d % 2 == 1) { wallUsed[x][z] = true; panes.add(new Pane(x, z, f, 1)); if (d == 3) put(a, "plant", ix, 1, iz, f, true); }
        }
        put(a, "chandelier", along ? door : w + 2, 3, along ? w + 2 : door, 0, false);
        hang(a, "mirror", 1);
    }

    private boolean front(boolean along, int c, int w) {
        int x = along ? c : w, z = along ? w : c;
        return wall(x, z) && !wallUsed[x][z] && free(along ? x : x + 1, along ? z + 1 : z);
    }

    /** The windows of a street's houses, seen from outside: most of them with a lamp on behind them. */
    private void facades() {
        int f = p.side == 0 ? 2 : 0;
        for (int x : p.sub == 1 ? new int[]{3, 5, 15, 17} : new int[]{3, 5, 10, 15, 17}) facade(x, 20, f);
        for (int z : new int[]{3, 16}) { if (Math.floorMod(p.i, 4) != 0) facade(0, p.side * 20 + z, 3); facade(20, p.side * 20 + z, 1); }
    }

    private void facade(int x, int z, int f) {
        int u = x + HomePlan.DX[f], v = z + HomePlan.DZ[f];
        if (!wall(x, z) || wallUsed[x][z] || HomePlan.in(u, v) && (p.area[u][v] != 0 || p.cell[u][v] != HomePlan.FREE && p.cell[u][v] != HomePlan.VOID)) return;
        wallUsed[x][z] = true;
        panes.add(new Pane(x, z, f, HomePlan.dice(100, p.seed, p.k, p.i, p.j, x, z, 0x3A9) < 64 ? 1 : 0));
    }

    /** What's in front of a street's house: its garage doors, a fence, a mailbox, shrubs under the windows, lamps along the pavement. */
    private void gardens(Area a) {
        boolean south = p.side == 0;
        int f = south ? 2 : 0, one = south ? 1 : -1, n = HomePlan.garageOf(p.seed, p.k, p.i, p.j), by = 20 + one;
        for (int c = 0; n > 0 && c < (n > 8 ? 2 : 1); c++) for (int q = 0; q < 4; q++) for (int y = 1; y < 4; y++) put(a, y == 3 ? "garage_glass" : "garage_door", 22 + c * 6 + q, y, by, f, true);
        put(a, "sconce", 8, 2, by, f, true);
        put(a, "sconce", 12, 2, by, f, true);
        put(a, "doorbell", 11, 2, by, f, true);
        if (n > 0) put(a, "sconce", n > 8 ? 27 : 21, 2, by, f, true);
        for (int x : new int[]{2, 4, 6, 14, 16, 18}) maybe(55, () -> put(a, "shrub", x, 1, by, f, false));
        put(a, "mailbox", 13, 1, 20 + one * 10, f, false);
        int fence = r.nextInt(10);
        if (fence < 7) for (int x = 1; x < S; x++) {
            int z = 20 + one * 9;
            if (x >= 9 && x <= 11 || n > 0 && x > 20 && x < 20 + n || x > 35 || used[x][1][z] || !free(x, z)) continue;
            used[x][1][z] = true;
            fences.add(new int[]{x, z, fence < 5 ? 0 : 1});
        }
        for (int x = south ? 6 : 16; x < S; x += 20) put(a, "street_lamp", x, 1, 20 + one * 11, 0, false);
        if (Math.floorMod(p.i, 4) == (south ? 3 : 0)) put(a, "stop_sign", south ? 36 : 3, 1, 20 + one * 12, south ? 3 : 1, false);
        if (r.nextInt(3) == 0) put(a, "basket", 30 + r.nextInt(6), 1, 20 + one * (3 + r.nextInt(4)), f, false);
    }

    private void street(Area a) {
        if (p.sub > 0) { if (p.sub == 1) gardens(a); return; }
        if (p.street > 2) return;
        for (int[] d : nothing) if (d[1] == 11 || d[1] == 28) {
            int iz = d[1] == 11 ? 12 : 27;
            put(a, "sconce", d[0] + 1, 2, iz, d[2], true);
            if (r.nextInt(3) == 0) put(a, "doorbell", d[0] - 1, 2, iz, d[2], true);
        }
        for (int x = 1; x < S; x++) for (int z : new int[]{11, 28}) if (wall(x, z) && !wallUsed[x][z] && x % 5 == 0) {
            int iz = z == 11 ? 12 : 27;
            if (used[x][2][iz]) continue;
            wallUsed[x][z] = true;
            panes.add(new Pane(x, z, z == 11 ? 2 : 0, r.nextInt(4) == 0 ? 0 : 1));
            if (r.nextInt(3) > 0) put(a, "plant", x, 1, iz, z == 11 ? 2 : 0, true);
        }
        if (p.street == 1) for (int x = 4; x < S; x += 9) for (int z : new int[]{17, 22}) put(a, "street_lamp", x, 1, z, 0, false);
    }

    /** A switch by a doorway of the room, at the height of a hand. */
    private void lightSwitch(Area a) {
        for (var d : p.doors) for (int side = -1; side <= 1; side += 2) for (int o = -1; o <= 1; o += 2) {
            int x = d.ns() ? d.x() + o * (d.type() == 2 ? 2 : 1) : d.x() + side, z = d.ns() ? d.z() + side : d.z() + o * (d.type() == 2 ? 2 : 1);
            int f = d.ns() ? side < 0 ? 0 : 2 : side < 0 ? 3 : 1;
            if (!free(x, z) || p.area[x][z] < 0 || p.areas.get(p.area[x][z]) != a || !wall(x - HomePlan.DX[f], z - HomePlan.DZ[f]) || used[x][2][z]) continue;
            used[x][2][z] = true;
            switches.add(new int[]{x, z, f});
            return;
        }
    }
}
