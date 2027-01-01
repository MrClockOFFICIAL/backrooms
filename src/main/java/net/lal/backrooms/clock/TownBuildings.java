package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.clock.TownCanvas.Frame;
import net.lal.backrooms.clock.TownCanvas.Room;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.level94.MotionBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** One of the town's buildings, outside and in: walls, roof, storeys five blocks apart, stairs, rooms. All of it from the lot's own seed. */
final class TownBuildings {
    private static final Direction N = Direction.NORTH, E = Direction.EAST, S = Direction.SOUTH, W = Direction.WEST;
    /** A storey: four blocks of room and the floor above. */
    static final int STOREY = 5;

    private final TownCanvas c;
    private final Lot lot;
    private final Type t;
    private final Frame f;
    private final Random r;
    private final int hw, d;
    private String wall = "buff_brick", trim = "limestone", roof = "slate", door = "green", inner = "white";
    private int floors = 2;
    private boolean west, east, sash = true, home;
    private final List<Room> rooms = new ArrayList<>();
    private final List<String> kinds = new ArrayList<>();

    private TownBuildings(TownCanvas c, Lot l) {
        this.c = c;
        lot = l;
        t = l.type();
        hw = t.w / 2;
        d = t.d;
        r = new Random(l.seed());
        Direction in = l.front().getOpposite(), right = l.front().getClockWise();
        f = c.frame(l.doorX() + in.getStepX() - right.getStepX() * l.doorU(), l.y(), l.doorZ() + in.getStepZ() - right.getStepZ() * l.doorU(), l.front());
        west = t.side > 0 || bare(-hw - 1);
        east = t.side > 0 || bare(hw + 1);
    }

    /** Whether nobody has built against that side of a house in a row, nor right across from it: then it has windows. */
    private boolean bare(int u) {
        if (c.plan == null || lot.id() < 0) return true;
        for (int v = 0; v < d; v++) for (int k = 0; k < 2; k++) if (c.plan.ground(f.wx(u + (u < 0 ? -k : k), v), f.wz(u + (u < 0 ? -k : k), v)) == TownPlan.HOUSE) return false;
        return true;
    }

    static void draw(TownCanvas c, Lot l) {
        c.begin(l);
        try {
            new TownBuildings(c, l).all();
        } finally {
            c.finish();
        }
    }

    private static BlockState B(String n) { return TownCanvas.B(n); }

    private String pick(String... a) { return a[r.nextInt(a.length)]; }

    // ================================================================== the pieces

    /** The walls, floors and top ceiling of a building with so many storeys, from storey {@code from} up. */
    private void shell() {
        int top = floors * STOREY;
        f.box(-hw, -2, 0, hw, -1, d - 1, "concrete_floor");
        for (int s = 0; s < floors; s++) {
            int y = s * STOREY;
            side(N, y, y + 4);
            side(S, y, y + 4);
            side(W, y, y + 4);
            side(E, y, y + 4);
            f.box(-hw + 1, y + 4, 1, hw - 1, y + 4, d - 2, s == floors - 1 ? "ceiling" : "floorboards");
        }
        for (int u : new int[]{-hw, hw}) for (int v : new int[]{0, d - 1}) f.box(u, 0, v, u, top - 1, v, corner());
        f.mark(TownCanvas.DOOR, "", lot.doorU(), 0, 0, S);
    }

    private String corner() { return trim != null && !home ? trim : wall; }

    private void side(Direction out, int y0, int y1) {
        BlockState w = TownBlocks.wall(wall, "plaster_cream", f.dir(out));
        if (out == N) f.box(-hw + 1, y0, 0, hw - 1, y1, 0, w);
        else if (out == S) f.box(-hw + 1, y0, d - 1, hw - 1, y1, d - 1, w);
        else if (out == W) f.box(-hw, y0, 1, -hw, y1, d - 2, w);
        else f.box(hw, y0, 1, hw, y1, d - 2, w);
    }

    /** Indoors, one cell of wall: papered on this room's side if it's an outside wall, all through if it's between two rooms. */
    private void paper(int u, int dy, int v, String in) {
        boolean a = Math.abs(u) == hw, b = v == 0 || v == d - 1;
        if (a && b) return;
        if (a || b) f.set(u, dy, v, TownBlocks.wall(wall, TownBlocks.INSIDE.contains(in) ? in : "breeze", f.dir(b ? v == 0 ? N : S : u < 0 ? W : E)));
        else f.set(u, dy, v, in);
    }

    /** One room of the plan: its walls papered, its floor laid, windows where it meets the outside. Furnished later, in {@link #fit}. */
    private Room room(String kind, int u0, int v0, int u1, int v1, int s) {
        TownRooms.Kind k = TownRooms.of(kind);
        int y = s * STOREY;
        String in = pick(k.papers()), fl = pick(k.floors());
        if (c.marks == null) {
            for (int dy = 0; dy < 4; dy++) {
                String p = dy == 0 && (in.startsWith("paper") || in.equals("plaster_green") && !home) ? "wainscot" : in;
                for (int u = u0 - 1; u <= u1 + 1; u++) { paper(u, y + dy, v0 - 1, p); paper(u, y + dy, v1 + 1, p); }
                for (int v = v0; v <= v1; v++) { paper(u0 - 1, y + dy, v, p); paper(u1 + 1, y + dy, v, p); }
            }
            f.clear(u0, y, v0, u1, y + 3, v1);
        }
        Room q = f.room(u0, v0, u1, v1, y, new Random(r.nextLong()));
        q.floor(fl);
        q.lamps();
        if (v0 == 1) panes(q, N, u0, u1, 0, y);
        if (v1 == d - 2) panes(q, S, u0, u1, d - 1, y);
        if (west && u0 == -hw + 1) panes(q, W, v0, v1, -hw, y);
        if (east && u1 == hw - 1) panes(q, E, v0, v1, hw, y);
        rooms.add(q);
        kinds.add(kind);
        return q;
    }

    private boolean blind;

    private void panes(Room q, Direction out, int a0, int a1, int at, int y) {
        if (blind) return;
        int n = a1 - a0 + 1, wide = sash || n < 4 ? 1 : 2, step = wide + 2, m = Math.max(1, (n + 1) / step), len = m * step - 2, from = a0 + (n - len) / 2;
        for (int k = 0; k < m; k++)
            for (int j = 0; j < wide; j++) {
                int a = from + k * step + j;
                if (a < a0 || a > a1) continue;
                if (out == N && y == 0 && Math.abs(a - lot.doorU()) < 2) continue;
                boolean ns = out.getAxis() == Direction.Axis.Z;
                window(ns ? a : at, y + 1, ns ? at : a, out);
                q.pane(ns ? a : at - out.getStepX(), ns ? at - out.getStepZ() : a);
            }
    }

    private void window(int u, int dy, int v, Direction out) {
        if (sash) {
            BlockState w = TownBlocks.get("sash_window").defaultBlockState().setValue(DecorBlock.FACING, f.dir(out));
            f.set(u, dy, v, w);
            f.set(u, dy + 1, v, w.setValue(MotionBlocks.Window.HALF, DoubleBlockHalf.UPPER));
        } else for (int k = 0; k < 2; k++) f.town("steel_window", u, dy + k, v, out);
        if (home) for (int k = 0; k < 2; k++) f.town("curtain", u - out.getStepX(), dy + k, v - out.getStepZ(), out.getOpposite());
    }

    /** A door between two rooms, in the wall cell (u, v); {@code in} the way into {@code q}. */
    private void way(Room q, int u, int v, int y, Direction in, String style) {
        if (style == null) f.clear(u, y, v, u, y + 2, v);
        else f.door(u, y, v, style, in, r.nextBoolean(), false);
        f.set(u, y - 1, v, "floorboards");
        if (q != null) q.way(u + in.getStepX(), v + in.getStepZ(), in);
        for (Room o : rooms) if (o.y == y) o.way(u - in.getStepX(), v - in.getStepZ(), in.getOpposite());
    }

    private void frontDoor(String style, boolean pair) {
        int u = lot.doorU();
        f.door(u, 0, 0, style, S, true, false);
        if (pair) f.door(u - 1, 0, 0, style, S, false, false);
        for (int k = pair ? -1 : 0; k <= 0; k++) for (Room o : rooms) if (o.y == 0) o.way(u + k, 1, S);
        if (home) f.wallLamp(u + (u >= hw - 1 ? -1 : 1), 2, -1, N);
    }

    /** Hall rails round the hole a flight comes up through: on its {@code sides}, and across its foot when no other flight begins there. */
    private void rails(int u, int y, int v, Direction up, int wide, boolean left, boolean right, boolean top) {
        Direction side = up.getClockWise();
        for (int k = 1; k < 4; k++) {
            int a = u + up.getStepX() * k, b = v + up.getStepZ() * k;
            if (left) f.town("railing", a, y, b, side);
            if (right) f.town("railing", a + side.getStepX() * (wide - 1), y, b + side.getStepZ() * (wide - 1), side.getOpposite());
        }
        if (top) for (int s = 0; s < wide; s++) f.town("railing", u + side.getStepX() * s, y, v + side.getStepZ() * s, up.getOpposite());
    }

    private void fit() {
        for (int i = 0; i < rooms.size(); i++) if (!kinds.get(i).isEmpty()) rooms.get(i).furnish(TownRooms.of(kinds.get(i)).things());
    }

    // ------------------------------------------------------------------ plans

    private static String[] list(String s) { return s.isEmpty() ? new String[0] : s.split(" "); }

    /**
     * A hall from front to back with the stairs in it, and rooms on either side one behind the other ("a b" front to back). {@code h0..h1}
     * the hall's columns, {@code su} the stairs' own.
     */
    private void hall(int s, int h0, int h1, int su, String west, String east) {
        int y = s * STOREY, sv = 2;
        Room h = f.room(h0, 1, h1, d - 2, y, new Random(r.nextLong()));
        String in = pick("paper_stripe", "plaster_cream", "wainscot", "paper_clocks");
        for (int dy = 0; dy < 4; dy++) {
            for (int v = 1; v <= d - 2; v++) { paper(h0 - 1, y + dy, v, in); paper(h1 + 1, y + dy, v, in); }
            for (int u = h0; u <= h1; u++) { paper(u, y + dy, 0, in); paper(u, y + dy, d - 1, in); }
        }
        h.floor("floorboards");
        rooms.add(h);
        kinds.add("");
        for (int v = 4; v < d - 1; v += 6) f.ceilingLamp(su == h0 ? h1 : h0, y + 3, v == 4 ? Math.min(d - 2, 8) : v);
        if (s > 0) panes(h, N, su == h0 ? h0 + 1 : h0, su == h0 ? h1 : h1 - 1, 0, y);
        for (int k = 0; k < 2; k++) {
            String[] a = list(k == 0 ? west : east);
            if (a.length == 0) continue;
            int u0 = k == 0 ? -hw + 1 : h1 + 2, u1 = k == 0 ? h0 - 2 : hw - 1, n = d - 2 - (a.length - 1), v = 1;
            boolean by = su == (k == 0 ? h0 : h1);
            for (int i = 0; i < a.length; i++) {
                int len = n / a.length + (i < n % a.length ? 1 : 0);
                Room q = room(a[i], u0, v, u1, v + len - 1, s);
                int at = -1;
                for (int j = 0; j < len; j++) {
                    int w = v + (len / 2 + (j % 2 == 0 ? j / 2 : -(j + 1) / 2) + len) % len;
                    if (by && w >= sv && w <= sv + 4 && (floors > 1)) continue;
                    at = w;
                    break;
                }
                if (at > 0) way(q, k == 0 ? h0 - 1 : h1 + 1, at, y, k == 0 ? W : E, inner);
                v += len + 1;
            }
        }
        for (int j = 1; j <= d - 2; j++) h.keep(h0, j).keep(h1, j);
    }

    private void flights(int su, int sv, Direction up, int wide, boolean left, boolean right) {
        for (int s = 0; s + 1 < floors; s++) f.flight(su, s * STOREY, sv, up, "floorboards", wide);
        for (int s = 1; s < floors; s++) rails(su, s * STOREY, sv, up, wide, left, right, s == floors - 1);
    }

    /**
     * A corridor from side to side at {@code c0..c1}, rooms before and behind it ("a b" from the west), the front hall in the middle and the
     * stairs behind it.
     */
    private void cross(int s, int c0, int c1, int lobby, String fw, String fe, String bw, String be, String middle, boolean stairs) {
        int y = s * STOREY;
        String in = pick("wainscot", "plaster_cream", "plaster_green");
        Room h = room("hall", -hw + 1, c0, hw - 1, c1, s);
        String[][] a = {list(fw), list(fe), list(bw), list(be)};
        int bay = stairs ? 3 : -1;
        for (int k = 0; k < 4; k++) {
            boolean front = k < 2, west = k % 2 == 0;
            int half = front ? lobby : bay;
            int u0 = west ? -hw + 1 : half + 2, u1 = west ? -half - 2 : hw - 1, v0 = front ? 1 : c1 + 2, v1 = front ? c0 - 2 : d - 2;
            if (!front && !stairs) { u0 = west ? -hw + 1 : 1; u1 = west ? -1 : hw - 1; }
            if (a[k].length == 0 || v1 - v0 < 1) continue;
            int n = u1 - u0 + 1 - (a[k].length - 1), u = u0;
            for (int i = 0; i < a[k].length; i++) {
                int len = n / a[k].length + (i < n % a[k].length ? 1 : 0);
                Room q = room(a[k][i], u, v0, u + len - 1, v1, s);
                way(q, u + len / 2, front ? c0 - 1 : c1 + 1, y, front ? N : S, inner);
                u += len + 1;
            }
        }
        // the middle of the front: the hall you come into, open to the corridor; upstairs a room of its own
        if (s == 0) {
            Room q = room("lobby", -lobby, 1, lobby, c0 - 2, 0);
            f.clear(-lobby, 0, c0 - 1, lobby, 2, c0 - 1);
            f.box(-lobby, 3, c0 - 1, lobby, 3, c0 - 1, trim == null ? "limestone" : trim);
            f.box(-lobby, -1, c0 - 1, lobby, -1, c0 - 1, "marble");
            q.keep(-1, 1, 1, c0 - 2);
            q.keep(-lobby, c0 - 2, lobby, c0 - 2);
            h.keep(-lobby, c0, lobby, c0);
        } else if (middle != null) {
            Room q = room(middle, -lobby, 1, lobby, c0 - 2, s);
            way(q, 0, c0 - 1, y, N, inner);
        }
        if (stairs) {
            for (int dy = 0; dy < 4; dy++) {
                for (int v = c1 + 1; v <= d - 2; v++) { paper(-bay - 1, y + dy, v, in); paper(bay + 1, y + dy, v, in); }
                for (int u = -bay; u <= bay; u++) paper(u, y + dy, d - 1, in);
            }
            f.clear(-bay, y, c1 + 1, bay, y + 3, d - 2);
            f.box(-bay, y - 1, c1 + 1, bay, y - 1, d - 2, "marble");
            Room b = f.room(-bay, c1 + 1, bay, d - 2, y, r);
            if (!blind) panes(b, S, -bay, bay, d - 1, y);
            f.ceilingLamp(-bay + 1, y + 3, d - 3);
            f.ceilingLamp(bay - 1, y + 3, d - 3);
            h.keep(-bay, c1, bay, c1);
        }
        h.keep(-hw + 1, c0 + 1, hw - 1, c0 + 1);
    }

    private void crossFlights(int c1) { flights(1, c1 + 1, S, 2, true, true); }

    // ------------------------------------------------------------------ roofs and outside

    /** Eaves front and back, the ridge from side to side. */
    private void gableU() {
        int y = floors * STOREY, over = t.back > 0 ? 1 : 0;
        int half = (d - 1) / 2;
        for (int k = 0; k <= half; k++) {
            int v = k, b = d - 1 - k;
            for (int u : new int[]{-hw, hw}) { f.box(u, y, v, u, y + k - 1, v, wall); f.box(u, y, b, u, y + k - 1, b, wall); }
        }
        for (int k = -1; k <= half; k++) {
            int v = k, b = d - 1 - k;
            for (int u = -hw; u <= hw; u++) {
                if (v == b) { f.set(u, y + k, v, roof); f.set(u, y + k + 1, v, TownCanvas.slab(roof, false)); continue; }
                f.stairs(u, y + k, v, roof, S, false);
                if (k >= 0 || over > 0) f.stairs(u, y + k, b, roof, N, false);
            }
        }
        if (home) chimney(r.nextBoolean() ? hw - 1 : -hw + 1, half + (d > 9 ? 2 : 1), y + half - 1);
    }

    /** The ridge from front to back, a gable to the street. */
    private void gableV() {
        int y = floors * STOREY, over = t.side > 0 ? 1 : 0;
        for (int k = 0; k <= hw; k++) {
            f.box(-hw + k, y, 0, -hw + k, y + k - 1, 0, wall);
            f.box(hw - k, y, 0, hw - k, y + k - 1, 0, wall);
            f.box(-hw + k, y, d - 1, -hw + k, y + k - 1, d - 1, wall);
            f.box(hw - k, y, d - 1, hw - k, y + k - 1, d - 1, wall);
        }
        for (int k = -over; k <= hw; k++)
            for (int v = -1; v <= d - 1 + (t.back > 0 ? 1 : 0); v++) {
                if (k == hw) { f.set(0, y + k, v, roof); f.set(0, y + k + 1, v, TownCanvas.slab(roof, false)); continue; }
                f.stairs(-hw + k, y + k, v, roof, E, false);
                f.stairs(hw - k, y + k, v, roof, W, false);
            }
        if (hw > 3) f.town("clock", 0, y + 1, -1, N);
        if (home) chimney(hw - 2, d - 4, y + 2);
    }

    /** A flat roof behind a parapet. */
    private void flat() {
        int y = floors * STOREY;
        f.box(-hw, y, 0, hw, y, d - 1, "tar");
        f.walls(-hw, y, 0, hw, y + 1, d - 1, B(trim == null ? wall : trim));
        int over = t.side > 0 ? 1 : 0;
        BlockState s = TownCanvas.slab(trim == null || !TownBlocks.OUTSIDE.contains(trim) || !(trim.equals("limestone") || trim.equals("ashlar") || trim.equals("villa")) ? "limestone" : trim, true);
        f.box(-hw - over, y, -1, hw + over, y, -1, s);
        if (d > 14) for (int k = 0; k < 2; k++) {
            int u = r.nextInt(hw * 2 - 5) - hw + 3, v = 4 + r.nextInt(d - 8);
            if (r.nextBoolean()) f.prop("of_air_unit", u, y + 1, v, N);
            else { f.box(u, y + 1, v, u + 1, y + 2, v + 1, wall); f.set(u, y + 3, v, "basalt"); }
        }
    }

    /** Uphill from all four sides. */
    private void hip(String b, int u0, int v0, int u1, int v1, int y) {
        for (int k = 0; ; k++) {
            int a = u0 + k, e = u1 - k, g = v0 + k, h = v1 - k;
            if (a > e || g > h) return;
            if (a == e || g == h) { f.box(a, y + k, g, e, y + k, h, b); return; }
            for (int u = a; u <= e; u++) { f.stairs(u, y + k, g, b, S, false); f.stairs(u, y + k, h, b, N, false); }
            for (int v = g + 1; v < h; v++) { f.stairs(a, y + k, v, b, E, false); f.stairs(e, y + k, v, b, W, false); }
            corner(a, y + k, g, b, S, false);
            corner(e, y + k, g, b, W, false);
            corner(e, y + k, h, b, N, false);
            corner(a, y + k, h, b, E, false);
            if (k > 40) return;
        }
    }

    private void corner(int u, int dy, int v, String b, Direction up, boolean top) {
        f.set(u, dy, v, net.lal.backrooms.dreamworld.DreamCanvas.stairs(TownBlocks.get(b + "_stairs"), f.dir(up), top).setValue(BlockStateProperties.STAIRS_SHAPE, net.minecraft.world.level.block.state.properties.StairsShape.OUTER_LEFT));
    }

    private void chimney(int u, int v, int y) {
        f.box(u, y, v, u, y + 4, v, r.nextBoolean() ? "red_brick" : "soot_brick");
        f.set(u, y + 5, v, TownCanvas.slab("basalt", false));
    }

    /** A little square tower on the roof with a clock on every side. */
    private void turret(int u, int v, int y, int h) {
        f.box(u - 2, y, v - 2, u + 2, y + h, v + 2, trim == null ? "limestone" : trim);
        f.town("clock", u, y + h - 1, v - 3, N);
        f.town("clock", u, y + h - 1, v + 3, S);
        f.town("clock", u - 3, y + h - 1, v, W);
        f.town("clock", u + 3, y + h - 1, v, E);
        hip("copper", u - 3, v - 3, u + 3, v + 3, y + h + 1);
        f.set(u, y + h + 5, v, "brass");
    }

    /** Bands of stone between the storeys, and pilasters. */
    private void civic(int step) {
        int top = floors * STOREY;
        for (int s = 1; s <= floors; s++) {
            BlockState b = B(trim);
            f.box(-hw, s * STOREY - 1, 0, hw, s * STOREY - 1, 0, b);
            f.box(-hw, s * STOREY - 1, d - 1, hw, s * STOREY - 1, d - 1, b);
            f.box(-hw, s * STOREY - 1, 0, -hw, s * STOREY - 1, d - 1, b);
            f.box(hw, s * STOREY - 1, 0, hw, s * STOREY - 1, d - 1, b);
        }
    }

    /** A porch on columns before the door, {@code n} columns each side of it. */
    private void portico(int half, int h, boolean pediment) {
        for (int u = -half; u <= half; u += 3) if (Math.abs(u) > 1) f.column(u, 0, -3, h - 1);
        f.box(-half - 1, h, -3, half + 1, h + 1, -1, trim);
        f.box(-half - 1, -1, -3, half + 1, -1, -1, "marble");
        if (pediment) for (int k = 0; k <= half + 1; k++) {
            int y = h + 2 + k / 2;
            if (k % 2 == 0) f.box(-half - 1 + k, y, -3, half + 1 - k, y, -1, trim);
        }
        else f.box(-half - 1, h + 2, -3, half + 1, h + 2, -3, TownCanvas.slab("limestone", false));
    }

    private void sign(String text, int u, int y) { f.sign(u, y, -1, TownBlocks.SIGNS.indexOf(text), N); }

    /** Plate glass across a shop's front, its sign and its awning. */
    private void shopfront(Room q, int kind, String awning) {
        for (int u = -hw + 1; u <= hw - 1; u++) {
            if (Math.abs(u - lot.doorU()) < 2 && u != lot.doorU()) { f.box(u, 0, 0, u, 3, 0, "painted_boards"); continue; }
            if (u == lot.doorU()) continue;
            f.set(u, 0, 0, "wainscot");
            for (int dy = 1; dy < 3; dy++) f.town("shop_window", u, dy, 0, N);
            q.pane(u, 1);
        }
        f.box(-hw + 1, 3, 0, hw - 1, 3, 0, "painted_boards");
        for (int u = -hw; u <= hw; u++) f.town("awning_" + awning, u, 3, -1, N);
        f.sign(lot.doorU(), 4, -1, kind, N);
    }

    // ================================================================== which is which

    private void all() {
        String[] byHour = {"limestone", "red_brick", "brown_brick", "painted_boards", "soot_brick", "orange_brick", "crooked_boards", "daub", "painted_boards", "villa", "buff_brick", "painted_boards"};
        wall = byHour[lot.hour()];
        if (r.nextInt(3) == 0 && lot.hour() != TownPlan.LOW_TOWN) wall = pick("buff_brick", "red_brick", "villa", "brown_brick");
        roof = lot.hour() == TownPlan.LOW_TOWN || lot.hour() == TownPlan.PARKS ? "wood_shingle" : pick("slate", "slate", "clay_tile");
        door = pick("red", "green", "blue", "black", "oak");
        switch (t) {
            case TERRACE -> terrace();
            case COTTAGE, LODGE -> cottage();
            case CROOKED, CROOKED_LONG, CROOKED_WIDE -> crooked();
            case HOME -> house();
            case VILLA -> villa();
            case SHOP, CORNER_SHOP, BAKERY, PUB, DINER -> shop();
            case FLATS, HOTEL -> flats();
            case OFFICES, BANK, CLINIC -> offices();
            case TOWN_HALL -> townHall();
            case COURT -> court();
            case POLICE -> police();
            case SCHOOL_HOUSE -> school();
            case LIBRARY -> library();
            case HOSPITAL_HOUSE -> hospital();
            case POST -> post();
            case HEADQUARTERS -> headquarters();
            case BARRACKS -> barracks();
            default -> new TownHalls(c, lot, f, r).draw();
        }
    }

    /** One of a row: the hall and stairs down one side. */
    private void terrace() {
        home = true;
        floors = r.nextInt(5) == 0 ? 3 : 2;
        shell();
        int m = lot.doorU() > 0 ? 1 : -1, su = m * (hw - 1), h0 = Math.min(su, su - m), h1 = Math.max(su, su - m);
        boolean poor = lot.hour() == TownPlan.WORKSHOPS;
        String[] up = {"bedroom bath", "bedroom children", "single single", "children single"};
        for (int s = 0; s < floors; s++) {
            String q = s == 0 ? poor ? "poor kitchen" : "living kitchen" : s == 1 ? pick("bedroom children", "bedroom single", "bedroom bath", "single children") : pick("attic single", "children attic");
            hall(s, h0, h1, su, m > 0 ? q : "", m > 0 ? "" : q);
        }
        flights(su, 2, S, 1, m > 0, m < 0);
        frontDoor(door, false);
        f.set(lot.doorU(), 3, 0, "limestone");
        f.box(-hw, 5, 0, hw, 5, 0, home && wall.equals("limestone") ? "ashlar" : "limestone");
        fit();
        gableU();
    }

    private void cottage() {
        home = true;
        floors = t == Type.LODGE ? 1 + r.nextInt(2) : 2;
        if (t == Type.LODGE) { wall = "timber_post"; roof = "wood_shingle"; }
        shell();
        for (int s = 0; s < floors; s++) {
            String a = s == 0 ? "living" : pick("bedroom", "bedroom", "single single"), b = s == 0 ? floors == 1 ? "kitchen single" : "kitchen" : pick("children", "bath single", "single bath");
            hall(s, 0, 1, 1, a, b);
        }
        flights(1, 2, S, 1, true, false);
        frontDoor(door, false);
        fit();
        gableU();
        porch();
        garden();
    }

    private void porch() {
        int u = lot.doorU();
        for (int k = -1; k <= 1; k++) f.set(u + k, 4, -1, TownCanvas.slab(roof, false));
        f.prop("lh_doormat", u, 0, -1, N);
    }

    /** A hedge or a picket fence round the back and sides, and what's in the garden. */
    private void garden() {
        int m = t.side, b = t.back;
        boolean hedge = r.nextInt(3) > 0;
        for (int v = -1; v <= d - 1 + b; v++) for (int u : new int[]{-hw - m, hw + m}) fence(u, v, hedge, Direction.Axis.Z);
        for (int u = -hw - m; u <= hw + m; u++) fence(u, d - 1 + b, hedge, Direction.Axis.X);
        if (b < 4) return;
        String[] g = {"lh_lawn_chair", "lh_barbecue", "lh_swing_set", "lh_paddling_pool", "motion_bench"};
        String n = g[r.nextInt(g.length)];
        f.prop(n, -hw + 2 + r.nextInt(Math.max(1, t.w - 6)), 0, d + 1, S);
        for (int k = 0; k < 3; k++) f.set(-hw + r.nextInt(t.w), 0, d - 1 + b - 1, "field_flowers");
    }

    private void fence(int u, int v, boolean hedge, Direction.Axis a) {
        if (c.plan != null && lot.id() >= 0) {
            byte g = c.plan.ground(f.wx(u, v), f.wz(u, v));
            if (g != TownPlan.FREE && g != TownPlan.YARD) return;                         // never over a pavement or somebody's path
        }
        if (hedge) f.set(u, 0, v, "hedge");
        else {
            boolean turned = f.face.getAxis() == Direction.Axis.X;
            Direction.Axis w = turned ? a == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X : a;
            f.set(u, 0, v, TownBlocks.any("l94_picket_fence").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, w));
        }
    }

    /** The Low Town's: tall, thin, each storey of something else. */
    private void crooked() {
        home = true;
        floors = 2 + (r.nextInt(3) == 0 ? 1 : 0);
        door = "old";
        inner = "old";
        roof = "wood_shingle";
        String first = pick("crooked_boards", "soot_brick", "daub", "dark_boards"), then = pick("timber_post", "timber_cross", "crooked_boards", "dark_boards", "daub", "timber_rail");
        wall = first;
        shell();
        int m = lot.doorU() > 0 ? 1 : -1, su = m * (hw - 1), h0 = Math.min(su, su - m), h1 = Math.max(su, su - m);
        for (int s = 0; s < floors; s++) {
            if (s == 1) {
                wall = then;
                for (int k = 1; k < floors; k++) { side(N, k * STOREY, k * STOREY + 4); side(S, k * STOREY, k * STOREY + 4); side(W, k * STOREY, k * STOREY + 4); side(E, k * STOREY, k * STOREY + 4); }
                for (int u : new int[]{-hw, hw}) for (int v : new int[]{0, d - 1}) f.box(u, STOREY, v, u, floors * STOREY - 1, v, "dark_boards");
            }
            String q = d < 12 ? s == 0 ? "poor" : pick("attic", "single") : s == 0 ? "poor kitchen" : pick("attic single", "single attic", "bedsit single");
            hall(s, h0, h1, su, m > 0 ? q : "", m > 0 ? "" : q);
        }
        flights(su, 2, S, 1, m > 0, m < 0);
        frontDoor(door, false);
        fit();
        if (r.nextInt(3) > 0) gableV(); else gableU();
        if (r.nextBoolean()) f.town("wall_lamp", -m * 2, 6, -1, N);
    }

    private void house() {
        home = true;
        floors = 2;
        if (lot.hour() == TownPlan.SUBURBS) wall = pick("painted_boards", "buff_brick", "villa", "red_brick");
        shell();
        String east = r.nextBoolean() ? "dining kitchen" : "kitchen garage";
        hall(0, -1, 1, 1, pick("living study", "living music"), east);
        hall(1, -1, 1, 1, pick("bedroom bath", "bedroom children"), pick("children single", "single bath", "children bedroom"));
        flights(1, 2, S, 1, true, false);
        frontDoor(door, false);
        fit();
        gableU();
        porch();
        garden();
    }

    /** The Estate's own. */
    private void villa() {
        home = true;
        wall = "villa";
        trim = "limestone";
        door = "black";
        roof = "slate";
        floors = 3;
        shell();
        cross(0, 9, 11, 3, "living", "dining", "ballroom", "servants music", null, true);
        cross(1, 9, 11, 3, "bedroom bath", "study", "bedroom single", "bedroom bath", "living", true);
        cross(2, 9, 11, 3, "children bath", "single single", "attic attic", "children attic", "single", true);
        crossFlights(11);
        frontDoor(door, true);
        fit();
        hip("slate", -hw - 1, -1, hw + 1, d, floors * STOREY);
        chimney(-hw + 3, d / 2, floors * STOREY + 3);
        chimney(hw - 3, d / 2, floors * STOREY + 3);
        portico(5, 5, false);
        f.mark(TownCanvas.WORK, "butler", 2, 0, 3, N);
        f.mark(TownCanvas.WORK, "gardener", -hw - 2, 0, 4, W);
        f.mark(TownCanvas.WORK, "gardener", hw + 2, 0, d - 4, E);
        for (int u : new int[]{-hw - 3, hw + 3}) for (int v = 0; v < d; v += 4) f.set(u, 0, v, "hedge");
    }

    // ------------------------------------------------------------------ shops

    private void shop() {
        String[] mix = {"grocer", "hatter", "tailor", "books", "toys", "flowers", "sweets", "chemist", "barber", "second_hand"};
        String what = t == Type.BAKERY ? "bakery" : t == Type.PUB ? "pub" : t == Type.DINER ? "diner" : mix[(lot.kind() + lot.hour() * 3) % mix.length];
        int kind = what.equals("second_hand") ? 29 : java.util.Arrays.asList(TownRooms.SHOPS).indexOf(what);
        String job = switch (what) { case "bakery" -> "baker"; case "diner" -> "waiter"; case "pub" -> "barman"; case "barber" -> "barber"; default -> "cashier"; };
        floors = t == Type.CORNER_SHOP ? 2 : 2 + r.nextInt(2);
        if (t == Type.PUB && lot.hour() == TownPlan.LOW_TOWN) { wall = "timber_post"; door = "old"; } else door = "glass";
        home = true;
        shell();
        // the shop itself, the counter across it, and behind a wall the back room with the stairs
        int back = t == Type.CORNER_SHOP ? 7 : d - 7, deep = back - 2;
        boolean tiny = t == Type.CORNER_SHOP;
        int su = hw - 1;
        sash = false;
        Room q = room(what, -hw + 1, 1, tiny ? hw - 3 : hw - 1, tiny ? 7 : deep, 0);
        sash = true;
        if (tiny) {
            Room h = f.room(hw - 2, 1, hw - 1, 7, 0, r);
            for (int dy = 0; dy < 4; dy++) for (int v = 1; v <= 7; v++) f.set(hw - 2, dy, v, "plaster_cream");
            q.counter("of_counter", "es_till", 5, job, 1);
            shopfront(q, kind, pick("red", "green", "blue", "gold"));
            frontDoor(door, false);
            q.keep(0, 1, 0, 4);
            f.clear(hw - 1, 0, 1, hw - 1, 3, 7);
            f.box(hw - 1, -1, 1, hw - 1, -1, 7, "floorboards");
            way(null, hw - 2, 7, 0, E, inner);
            q.way(hw - 3, 7, W);
            Room k = room(pick("bedsit", "single"), -hw + 1, 1, hw - 3, 7, 1);
            for (int dy = 5; dy < 9; dy++) for (int v = 1; v <= 7; v++) paper(hw - 2, dy, v, "plaster_cream");
            f.clear(hw - 1, 5, 1, hw - 1, 8, 7);
            f.flight(su, 0, 6, N, "floorboards", 1);
            way(k, hw - 2, 1, 5, W, inner);
            f.ceilingLamp(hw - 1, 8, 1);
            fit();
            gableU();
            return;
        }
        q.keep(lot.doorU(), 1, lot.doorU(), deep - 3);
        q.counter("of_counter", "es_till", deep - 1, job, t.w > 13 ? 2 : 1);
        shopfront(q, kind, pick("red", "green", "blue", "gold"));
        // the back: kitchen, bakehouse or stock, and the stairs along the back wall
        int hv = d - 2;
        String behind = what.equals("bakery") ? "bakehouse" : what.equals("diner") ? "diner_kitchen" : what.equals("pub") ? "kitchen" : "shop_back";
        Room b = room(behind, -hw + 1, deep + 2, hw - 1, d - 2, 0);
        b.keep(-2, hv, 4, hv).keep(-2, hv - 1, 4, hv - 1);
        for (int k = 0; k < 5; k++) b.take(-1 + k, hv);
        way(b, -hw + 2, deep + 1, 0, S, inner);
        for (int s = 1; s < floors; s++) {
            int y = s * STOREY;
            Room k = room("empty", -hw + 1, d - 4, hw - 1, d - 2, s);
            kinds.set(kinds.size() - 1, "");
            boolean wide = t.w > 13;
            if (wide) {
                Room a = room(s == 1 ? "living" : "bedroom", -hw + 1, 1, -1, d - 6, s), e = room(s == 1 ? "kitchen" : pick("children", "single"), 1, 1, hw - 1, d - 6, s);
                way(a, -hw + 2, d - 5, y, N, inner);
                way(e, hw - 1, d - 5, y, N, inner);
            } else {
                Room a = room(s == 1 ? pick("bedsit", "living") : pick("bedroom", "children"), -hw + 1, 1, hw - 1, d - 6, s);
                way(a, -hw + 2, d - 5, y, N, inner);
            }
        }
        for (int s = 0; s + 1 < floors; s++) f.flight(-1, s * STOREY, hv, E, "floorboards", 1);
        for (int s = 1; s < floors; s++) rails(-1, s * STOREY, hv, E, 1, true, false, s == floors - 1);
        frontDoor(door, false);
        fit();
        if (d <= 15) gableU(); else flat();
    }

    // ------------------------------------------------------------------ flats, hotels, offices

    private void flats() {
        boolean hotel = t == Type.HOTEL;
        home = true;
        sash = !hotel;
        floors = 3 + r.nextInt(2);
        trim = "limestone";
        shell();
        String[] rooms = {"bedsit living", "living bedroom", "bedsit bedsit", "kitchen bedroom"};
        for (int s = 0; s < floors; s++) {
            String a = hotel ? s == 0 ? "waiting canteen" : "hotel_room hotel_room" : pick(rooms), b = hotel ? s == 0 ? "office kitchen" : "hotel_room hotel_room" : pick(rooms);
            hall(s, -1, 1, 1, a, b);
        }
        flights(1, 2, S, 1, true, false);
        frontDoor(hotel ? "oak" : door, hotel);
        if (hotel) f.mark(TownCanvas.WORK, "clerk", -1, 0, 4, N);
        fit();
        if (hotel) sign("HOTEL", 0, 4);
        flat();
        if (!hotel && r.nextBoolean()) f.town("clock", 0, 4, -1, N);
    }

    private void offices() {
        boolean bank = t == Type.BANK, clinic = t == Type.CLINIC;
        sash = false;
        floors = clinic ? 2 : 3;
        wall = bank ? "limestone" : clinic ? "glazed_brick" : pick("limestone", "buff_brick", "red_brick");
        door = "glass";
        trim = "limestone";
        shell();
        int c0 = 7, c1 = 9;
        for (int s = 0; s < floors; s++) {
            if (bank) cross(s, c0, c1, 2, s == 0 ? "bank" : "office", s == 0 ? "office" : "office", s == 0 ? "vault" : "records", s == 0 ? "vault" : "staff", "office", true);
            else if (clinic) cross(s, c0, c1, 2, s == 0 ? "waiting" : "exam", s == 0 ? "exam" : "dispensary", "exam", s == 0 ? "exam" : "staff", "office", true);
            else cross(s, c0, c1, 2, "office", s == 0 ? "waiting" : "office", s == 0 ? "records" : "office", s == 1 ? "staff" : "restroom", "office", true);
        }
        crossFlights(c1);
        frontDoor(door, false);
        if (bank) f.mark(TownCanvas.WORK, "banker", -4, 0, 3, N);
        fit();
        civic(4);
        sign(bank ? "BANK" : clinic ? "CLINIC" : "OFFICES", 0, 3);
        flat();
    }

    // ------------------------------------------------------------------ the great ones

    private void great(String w, int storeys) {
        wall = w;
        trim = "limestone";
        sash = false;
        door = "oak";
        inner = "oak";
        floors = storeys;
        shell();
    }

    private void townHall() {
        great("limestone", 3);
        trim = "ashlar";
        cross(0, 14, 16, 5, "office records", "office waiting", "staff restroom", "records office", null, true);
        cross(1, 14, 16, 5, "office office", "mayor", "council", "office office", "waiting", true);
        cross(2, 14, 16, 5, "records", "office office", "records records", "office staff", "study", true);
        crossFlights(16);
        frontDoor("oak", true);
        fit();
        civic(4);
        hip("copper", -hw, 0, hw, d - 1, floors * STOREY);
        portico(8, 10, true);
        turret(0, d / 2, floors * STOREY + 9, 14);
        sign("TOWN HALL", 0, 4);
    }

    private void court() {
        great("limestone", 2);
        cross(0, 9, 11, 4, "records", "waiting", "", "", null, false);
        cross(1, 9, 11, 4, "office", "jury", "", "", "office", false);
        // the courtroom, two storeys high, and the stairs up beside it
        int v0 = 13;
        String in = "wainscot";
        for (int dy = 0; dy < 9; dy++) {
            for (int u = -hw + 1; u <= hw - 1; u++) { paper(u, dy, 12, in); paper(u, dy, d - 1, in); }
            for (int v = v0; v < d - 1; v++) { paper(-hw, dy, v, in); paper(hw, dy, v, in); }
        }
        f.clear(-hw + 1, 0, v0, hw - 1, 8, d - 2);
        f.box(-hw + 1, -1, v0, hw - 1, -1, d - 2, "parquet");
        for (int dy = 0; dy < 9; dy++) for (int v = v0; v < d - 1; v++) f.set(hw - 4, dy, v, "plaster_cream");
        Room q = f.room(-hw + 1, v0, hw - 5, d - 2, 0, r);
        int mid = (-hw + 1 + hw - 5) / 2;
        q.keep(mid, v0, mid, d - 6);
        f.clear(mid, 0, 12, mid + 1, 2, 12);
        f.door(mid, 0, 12, "oak", S, true, false);
        f.door(mid - 1, 0, 12, "oak", S, false, false);
        for (int v = v0 + 2; v < v0 + 7; v += 2) for (int u = -hw + 3; u <= hw - 7; u++) if (Math.abs(u - mid) > 1) { f.prop("home_bench", u, 0, v, S); f.mark(TownCanvas.SEAT, "court", u, 0, v, S); q.take(u, v); }
        f.box(-hw + 3, 0, d - 5, hw - 7, 0, d - 2, TownCanvas.slab("floorboards", false));
        for (int u = mid - 3; u <= mid + 3; u++) f.set(u, 1, d - 4, "wainscot");
        f.prop("lh_chair_carved", mid, 1, d - 3, N);
        f.mark(TownCanvas.WORK, "judge", mid, 1, d - 3, N);
        f.town("clock", mid, 5, d - 2, N);
        for (int u = -hw + 4; u < hw - 5; u += 6) for (int v = v0 + 3; v < d - 2; v += 6) f.ceilingLamp(u, 8, v);
        way(null, hw - 2, 12, 0, S, "oak");
        way(null, hw - 2, 12, STOREY, S, "oak");
        f.flight(hw - 1, 0, 19, N, "floorboards", 1);
        f.box(hw - 3, 4, v0, hw - 1, 4, v0 + 1, "floorboards");
        f.box(hw - 3, 4, v0, hw - 3, 4, 20, "floorboards");
        frontDoor("oak", true);
        fit();
        civic(4);
        flat();
        portico(8, 9, true);
        sign("COURT HOUSE", 0, 4);
    }

    private void police() {
        great("buff_brick", 3);
        door = "blue";
        cross(0, 14, 16, 4, "squad", "waiting office", "holding holding holding", "holding holding holding", null, true);
        cross(1, 14, 16, 4, "lockers", "squad", "evidence restroom", "staff", "office", true);
        cross(2, 14, 16, 4, "office office", "squad", "records", "bunks", "office", true);
        crossFlights(16);
        frontDoor("blue", true);
        f.mark(TownCanvas.WORK, "police", 2, 0, 9, N);
        f.prop("of_reception", -3, 0, 10, N);
        fit();
        for (int i = 0; i < rooms.size(); i++) if (kinds.get(i).equals("holding")) { Room q = rooms.get(i); f.mark(TownCanvas.STAND, "cell", q.u0 + q.w() / 2, q.y, (q.v0 + q.v1) / 2, N); }
        civic(4);
        flat();
        sign("POLICE", 0, 4);
        for (int u : new int[]{-3, 3}) { f.set(u, 2, -1, TownBlocks.WALL_LAMP.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f.dir(N))); }
    }

    private void school() {
        great("brown_brick", 3);
        cross(0, 14, 16, 5, "class class", "class class", "canteen diner_kitchen", "gym restroom", null, true);
        cross(1, 14, 16, 5, "class class", "class class", "class nursery", "class class", "head", true);
        cross(2, 14, 16, 5, "class class", "class class", "class class", "staff restroom", "reading", true);
        crossFlights(16);
        frontDoor("oak", true);
        classes();
        fit();
        civic(4);
        flat();
        turret(0, 6, floors * STOREY + 1, 9);
        portico(5, 5, false);
        sign("SCHOOL", 0, 9);
    }

    /** Desks in rows before a board, in every classroom. */
    private void classes() {
        for (int i = 0; i < rooms.size(); i++) {
            if (!kinds.get(i).equals("class")) continue;
            Room q = rooms.get(i);
            int mid = (q.v0 + q.v1) / 2, x = q.u0 + q.w() / 2;
            // the board on the side wall away from the door, the class looking west at it
            for (int v = mid - 1; v <= mid + 1; v++) f.set(q.u0 - 1, q.y + 1, v, TownBlocks.any("dream_chalkboard").defaultBlockState());
            f.prop("dream_desk", q.u0 + 1, q.y, mid, W);
            q.take(q.u0 + 1, mid).keep(q.u0, mid - 1, q.u0, mid + 1);
            f.mark(TownCanvas.WORK, "teacher", q.u0, q.y, mid, E);
            for (int u = q.u0 + 4; u <= q.u1 - 1; u += 3)
                for (int v = q.v0 + 1; v <= q.v1 - 1; v += 2) {
                    if (!q.free(u, v) || !q.free(u + 1, v)) continue;
                    q.take(u, v).take(u + 1, v);
                    f.prop("dream_desk", u, q.y, v, E);
                    f.prop("dream_chair", u + 1, q.y, v, W);
                    f.mark(TownCanvas.SEAT, "pupil", u + 1, q.y, v, W);
                }
            f.town("clock", x, q.y + 3, q.v0 == 1 ? q.v1 : q.v0, q.v0 == 1 ? N : S);
        }
    }

    private void library() {
        great("brown_brick", 2);
        cross(0, 11, 13, 4, "reading", "reading", "reading", "print", null, true);
        cross(1, 11, 13, 4, "reading", "study reading", "records", "reading", "office", true);
        crossFlights(13);
        frontDoor("oak", true);
        f.prop("of_reception", -3, 0, 7, N);
        f.mark(TownCanvas.WORK, "librarian", 2, 0, 7, N);
        f.mark(TownCanvas.WORK, "librarian", -5, 0, 12, E);
        fit();
        civic(4);
        hip("slate", -hw, 0, hw, d - 1, floors * STOREY);
        portico(5, 6, true);
        sign("LIBRARY", 0, 4);
    }

    private void hospital() {
        great("glazed_brick", 4);
        door = "glass";
        inner = "white";
        cross(0, 17, 19, 5, "waiting exam", "exam dispensary", "cogs surgery", "canteen restroom", null, true);
        cross(1, 17, 19, 5, "ward ward", "ward ward", "surgery cogs", "ward staff", "office", true);
        cross(2, 17, 19, 5, "ward ward", "ward ward", "ward surgery", "ward records", "office", true);
        cross(3, 17, 19, 5, "nursery ward", "ward ward", "ward staff", "ward exam", "office", true);
        crossFlights(19);
        frontDoor("glass", true);
        f.prop("of_reception", -3, 0, 12, N);
        f.mark(TownCanvas.WORK, "medic", 2, 0, 12, N);
        fit();
        civic(4);
        flat();
        portico(5, 5, false);
        sign("HOSPITAL", 0, 9);
        f.town("clock", 0, 18, -1, N);
    }

    private void post() {
        great("orange_brick", 2);
        door = "red";
        cross(0, 9, 11, 3, "waiting", "post_sort", "post_sort", "exchange", null, true);
        cross(1, 9, 11, 3, "office", "records", "exchange", "staff", "office", true);
        crossFlights(11);
        frontDoor("red", true);
        f.mark(TownCanvas.WORK, "post", 2, 0, 6, N);
        fit();
        civic(4);
        flat();
        sign("POST OFFICE", 0, 4);
        f.prop("studio_letter_box", 4, 0, -1, N);
    }

    private void headquarters() {
        great("army_concrete", 2);
        trim = "army_concrete";
        door = "steel";
        inner = "steel";
        cross(0, 7, 9, 3, "ops", "ops", "armoury", "mess", null, true);
        cross(1, 7, 9, 3, "general", "ops", "bunks", "records", "office", true);
        crossFlights(9);
        frontDoor("steel", false);
        fit();
        flat();
        f.prop("studio_antenna", 4, floors * STOREY + 1, 5, N);
    }

    private void barracks() {
        wall = "army_concrete";
        trim = "army_concrete";
        door = "steel";
        inner = "steel";
        sash = false;
        floors = 1;
        shell();
        Room a = room("bunks", -hw + 1, 1, -3, d - 2, 0), b = room("bunks", 3, 1, hw - 1, d - 2, 0), m = room("lockers", -1, 1, 1, d - 2, 0);
        kinds.set(2, "");
        way(a, -2, 5, 0, W, "steel");
        way(b, 2, 5, 0, E, "steel");
        frontDoor("steel", false);
        fit();
        gableU();
    }
}
