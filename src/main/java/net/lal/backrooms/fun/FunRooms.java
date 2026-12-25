package net.lal.backrooms.fun;

import static net.lal.backrooms.fun.FunPlan.C;
import static net.lal.backrooms.fun.FunPlan.DX;
import static net.lal.backrooms.fun.FunPlan.DZ;
import static net.lal.backrooms.fun.FunPlan.N;
import static net.lal.backrooms.fun.FunPlan.S;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** What stands and hangs in an area of Level Fun, from its plan. Like the plan, it never touches the world. */
public final class FunRooms {
    static final Direction[] FACES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    /** An object: its first block, and which way its front looks (0 north, 1 east, 2 south, 3 west). */
    public record Thing(String name, int x, int y, int z, int f) {}

    /** A picture on a wall: the middle of it, the cell in front of the wall. {@code text} or {@code pic} is -1. */
    public record Sign(int x, int y, int z, int f, int text, int pic) {}

    public final List<Thing> things = new ArrayList<>();
    public final List<Sign> signs = new ArrayList<>();
    /** A stage's boards and a tunnel's walls: blocks, not objects. */
    public record Bit(int x, int y, int z, net.minecraft.world.level.block.state.BlockState s) {}
    public final List<Bit> bits = new ArrayList<>();
    private final FunPlan p;
    private final Random r;
    /** What is taken, by height. */
    private final boolean[][][] used = new boolean[S][S][6];

    public FunRooms(FunPlan p) {
        this.p = p;
        r = new Random(FunPlan.mix(p.seed, p.i, p.j, 0xF0BB));
        for (FunPlan.Door d : p.doors) if (d.way() == FunPlan.Way.BLOCKED) things.add(new Thing(FunPlan.dice(2, p.seed, p.i, p.j, d.x(), d.z(), 0xBA2) == 0 ? "barricade" : "barricade_b", d.ns() ? d.x() - 1 : d.x(), 1, d.ns() ? d.z() : d.z() + 1, d.ns() ? 0 : 3));
        for (FunPlan.Exit e : p.exits) for (int q = -1; q <= 1; q++) for (int y = 0; y < 6; y++) for (int s = 1; s < 3; s++) use(e.x() - DX[e.f()] * s + q * DZ[e.f()], y, e.z() - DZ[e.f()] * s + q * DX[e.f()]);
        for (Room m : p.rooms) room(m);
        halls();
    }

    private static boolean in(int x, int z) { return x >= 0 && z >= 0 && x < S && z < S; }

    private void use(int x, int y, int z) { if (in(x, z)) used[x][z][y] = true; }

    private boolean wall(int x, int z) { return !in(x, z) || p.wall[x][z]; }

    private boolean fits(String n, int x, int y, int z, int f) {
        Room m = p.at(x, z);
        boolean solid = FunProps.spec(n).solid();
        for (var q : FunProps.spec(n).parts()) {
            BlockPos o = StudioProps.offset(q, FACES[f]);
            int a = x + o.getX(), b = z + o.getZ(), h = y + o.getY();
            if (!in(a, b) || p.wall[a][b] || p.at(a, b) != m || h < 1 || h > (m == null ? 4 : m.high) || h < 6 && used[a][b][h] || p.keep[a][b] && (solid || h < 3)) return false;
        }
        return true;
    }

    private boolean put(String n, int x, int y, int z, int f) {
        if (!fits(n, x, y, z, f)) return false;
        for (var q : FunProps.spec(n).parts()) { BlockPos o = StudioProps.offset(q, FACES[f]); if (y + o.getY() < 6) use(x + o.getX(), y + o.getY(), z + o.getZ()); }
        things.add(new Thing(n, x, y, z, f));
        return true;
    }

    private String pick(String... of) { return of[r.nextInt(of.length)]; }

    /** The cells of a room with a wall at their back: {x, z, the way out from the wall}, shuffled. */
    private List<int[]> spots(Room m) {
        List<int[]> out = new ArrayList<>();
        for (int x = m.x0 + 1; x < m.x1; x++) for (int z = m.z0 + 1; z < m.z1; z++) for (int f = 0; f < 4; f++) if (!p.wall[x][z] && wall(x - DX[f], z - DZ[f])) out.add(new int[]{x, z, f});
        Collections.shuffle(out, r);
        return out;
    }

    private boolean against(Room m, String n) { return against(m, n, 1); }

    private boolean against(Room m, String n, int y) {
        for (int[] s : spots(m)) {
            boolean back = true;                                                          // all of what touches the wall has wall behind it
            for (var q : FunProps.spec(n).parts()) { BlockPos o = StudioProps.offset(q, FACES[s[2]]); int a = s[0] + o.getX(), b = s[1] + o.getZ(); if ((a - s[0]) * DX[s[2]] + (b - s[1]) * DZ[s[2]] <= 0) back &= wall(a - DX[s[2]], b - DZ[s[2]]); }
            if (back && put(n, s[0], y, s[1], s[2])) return true;
        }
        return false;
    }

    private boolean anywhere(Room m, String n) { return anywhere(m, n, 1); }

    private boolean anywhere(Room m, String n, int y) {
        for (int t = 0; t < 14; t++) if (put(n, m.x0 + 1 + r.nextInt(m.w()), y, m.z0 + 1 + r.nextInt(m.d()), r.nextInt(4))) return true;
        return false;
    }

    /** A picture or some writing on a wall, with wall all the way behind it and nothing in front. */
    private boolean sign(int x, int z, int f, int text, int pic) {
        int y = pic >= 0 ? 2 : 3, sx = DZ[f] != 0 ? 1 : 0, sz = DX[f] != 0 ? 1 : 0;
        for (int q = -1; q <= 1; q++) {
            int a = x + q * sx, b = z + q * sz;
            if (!in(a, b) || p.wall[a][b] || !wall(a - DX[f], b - DZ[f]) || p.at(a, b) != p.at(x, z)) return false;
            if (!in(a - DX[f], b - DZ[f])) return false;
            for (int h = y - 1; h <= y + 1; h++) if (used[a][b][h]) return false;
        }
        for (int q = -1; q <= 1; q++) for (int h = y - 1; h <= y + 1; h++) if (pic >= 0 || h > 1) use(x + q * sx, h, z + q * sz);
        signs.add(new Sign(x, y, z, f, text, pic));
        return true;
    }

    private void signs(Room m, int texts, int pics) {
        for (int[] s : spots(m)) {
            if (texts <= 0 && pics <= 0) return;
            if (pics > 0 ? sign(s[0], s[1], s[2], -1, r.nextInt(FunBlocks.PICTURES)) : sign(s[0], s[1], s[2], r.nextInt(FunBlocks.MESSAGES), -1)) { if (pics > 0) pics--; else texts--; }
        }
    }

    // ------------------------------------------------------------------ rooms

    private static final String[] TABLES = {"table_red", "table_blue", "table_orange", "table_green", "table_white", "table_spots", "table_bprint"}, CHAIRS = {"chair_red", "chair_blue", "chair_yellow", "chair_green", "chair_wood"};

    /** Rows of laid tables with a chair at every place, along the room. */
    private void tables(Room m, int gap, boolean picnic) {
        boolean ew = m.w() >= m.d();
        int len = ew ? m.w() : m.d(), wide = ew ? m.d() : m.w(), x0 = ew ? m.x0 : m.z0, z0 = ew ? m.z0 : m.x0;
        for (int v = z0 + 3; v < z0 + wide - 1; v += gap) for (int u = x0 + 2; u + 1 < x0 + len; ) {
            String t = picnic ? "picnic" : m.step >= 2 && r.nextInt(5) == 0 ? "table_food" : r.nextInt(m.step >= 4 ? 5 : 9) == 0 ? m.step >= 3 && r.nextBoolean() ? "table_stained" : r.nextInt(3) == 0 ? "table_cake_cut" : "table_cake" : m.step >= 4 && r.nextInt(6) == 0 ? "table_bare" : pick(TABLES);
            // (an object's first block is its west one when it looks north, its south one when it looks west)
            boolean ok = ew ? put(t, u, 1, v, 0) : put(t, v, 1, u + 1, 3);
            if (ok && !picnic) for (int q = 0; q < 2; q++) for (int s = -1; s <= 1; s += 2) {
                if (r.nextInt(m.step >= 4 ? 4 : 14) == 0) continue;
                if (ew) put(pick(CHAIRS), u + q, 1, v + s, s < 0 ? 2 : 0); else put(pick(CHAIRS), v + s, 1, u + q, s < 0 ? 1 : 3);
            }
            u += ok ? r.nextInt(3) == 0 ? 3 : 2 : 1;
        }
    }

    private void mess(Room m) {
        int n = m.w() * m.d() / 60;
        for (int q = 0; q < n; q++) {
            if (r.nextInt(2) == 0) anywhere(m, "confetti");
            if (r.nextInt(5) == 0) anywhere(m, pick("balloon_burst", "pizza_box", "goody_bag", "ball_red"));
            if (m.step >= 2 && r.nextInt(3) == 0) anywhere(m, pick("spill", "crumbs"));
            if (m.step >= 3 && r.nextInt(4) == 0) anywhere(m, pick("smear", "chair_down", "table_tipped"));
            if (m.step >= 4 && r.nextInt(4) == 0) against(m, pick("smear_wall", "hand_wall"), 1 + r.nextInt(2));
        }
    }

    private void party(Room m, int balloons) {
        if (r.nextInt(3) == 0) against(m, pick("schedule", "poster_a", "poster_b", "poster_c"), 2);
        for (int q = 0; q < balloons; q++) against(m, r.nextInt(3) == 0 ? "balloon_" + pick("red", "blue", "yellow") : pick("balloons_a", "balloons_b"));
        for (int q = 0; q < 1 + balloons / 2; q++) anywhere(m, pick("balloons_up", "streamers", "balloons_up", "string_lights"), m.high);
        for (int q = 0; q < 1 + m.w() / 6; q++) against(m, "bunting", m.high);
        if (r.nextInt(3) == 0) against(m, m.step >= 3 && r.nextBoolean() ? "odd" : "happy", 3);
        if (r.nextInt(6) == 0) anywhere(m, "pinata", m.high - 1);
    }

    /** Whether a strip along a wall, so many long and deep, can be built on: wall behind all of it (and one more each end), and nobody's way through. */
    private boolean free(int x, int z, int f, int len, int deep) {
        int sx = DZ[f] != 0 ? 1 : 0, sz = 1 - sx;
        for (int u = -1; u <= len; u++) {
            int a = x + u * sx, b = z + u * sz;
            if (!in(a, b) || p.wall[a][b] || !wall(a - DX[f], b - DZ[f])) return false;
            for (int d = 0; d <= deep; d++) { int i = a + d * DX[f], j = b + d * DZ[f]; if (!in(i, j) || p.wall[i][j] || p.keep[i][j] || used[i][j][1]) return false; }
        }
        for (FunPlan.Exit e : p.exits) if (Math.abs(e.x() - x) < len + 2 && Math.abs(e.z() - z) < len + 2) return false;
        return true;
    }

    /** The Music Room's stage: carpeted, two steps up, a striped awning over it and a band painted on the wall behind. */
    private void stage(Room m) {
        for (int len = 9; len >= 5; len -= 2) for (int[] c : spots(m)) {
            int x = c[0], z = c[1], f = c[2], sx = DZ[f] != 0 ? 1 : 0, sz = 1 - sx;
            if (!free(x, z, f, len, 3)) continue;
            var top = FunBlocks.CARPET_BLUE.defaultBlockState();
            for (int u = 0; u < len; u++) for (int d = 0; d < 3; d++) {
                int a = x + u * sx + d * DX[f], b = z + u * sz + d * DZ[f];
                if (d == 2 && Math.abs(u - len / 2) < 2) put("stage_step", a, 1, b, 0); else { bits.add(new Bit(a, 1, b, top)); use(a, 1, b); }
            }
            for (int u = 0; u < len; u++) put("awning", x + u * sx, m.high, z + u * sz, f);
            List<String> band = new ArrayList<>(List.of("sil_bass", "sil_horn", "sil_drums", "sil_singer"));
            Collections.shuffle(band, r);
            for (int u = 0; u < len && !band.isEmpty(); u++) if (put(band.get(0), x + u * sx, 2, z + u * sz, f)) { band.remove(0); u++; }
            int mid = len / 2;
            put("microphone", x + mid * sx + DX[f], 2, z + mid * sz + DZ[f], f);
            put("drum", x + (mid - 2) * sx + DX[f], 2, z + (mid - 2) * sz + DZ[f], f);
            put("music_stand", x + (mid + 1) * sx + DX[f], 2, z + (mid + 1) * sz + DZ[f], f);
            put("speaker", x + (len - 1) * sx + DX[f], 2, z + (len - 1) * sz + DZ[f], f);
            for (int u = 0; u < len; u++) use(x + u * sx + 3 * DX[f], 1, z + u * sz + 3 * DZ[f]);
            return;
        }
    }

    /** The Blacklight Tunnel: glowing vinyl, one wide and two high, back and forth across the room. In at one corner, out at the other. */
    private boolean tunnel(Room m) {
        int x0 = m.x0 + 3, z0 = m.z0 + 3, w = m.x1 - 3 - x0 + 1, d = m.z1 - 3 - z0 + 1;
        if (w % 2 == 0) w--;
        if (d % 2 == 0) d--;
        if (w < 5 || d < 5) return false;
        for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) if (p.wall[x0 + u][z0 + v] || p.keep[x0 + u][z0 + v] || used[x0 + u][z0 + v][1]) return false;
        boolean turned = r.nextBoolean();
        int len = turned ? d : w, rows = (turned ? w : d) / 2;
        for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) {
            int a = turned ? v : u, b = turned ? u : v, row = b / 2;                              // a: along, b: across
            boolean way = b % 2 == 1 && a > 0 && a < len - 1 || b % 2 == 0 && b > 0 && b < 2 * rows && a == ((row & 1) == 1 ? len - 2 : 1)
                    || b == 1 && a == 0 || b == 2 * rows - 1 && a == ((rows & 1) == 1 ? len - 1 : 0);
            for (int y = 1; y <= 3; y++) { use(x0 + u, y, z0 + v); if (!way || y == 3) bits.add(new Bit(x0 + u, y, z0 + v, FunBlocks.TUBE.defaultBlockState())); }
        }
        return true;
    }

    private void room(Room m) {
        switch (m.kind) {
            case PARTY -> {
                tables(m, m.w() * m.d() > 130 ? 5 : 4, r.nextInt(6) == 0);
                party(m, 3);
                against(m, pick("presents_a", "presents_b", "present_big"));
                if (r.nextInt(5) == 0) against(m, pick("jukebox", "speaker", "kazoo_box"));
                signs(m, 1 + (m.step >= 3 ? 1 : 0), r.nextInt(3) == 0 ? 1 : 0);
            }
            case LONG -> {
                tables(m, 4, false);
                for (int q = 0; q < 6; q++) against(m, "bunting", m.high - 1);
                party(m, 4);
                signs(m, 2, 1);
            }
            case LONELY -> {
                int x = (m.x0 + m.x1) / 2, z = (m.z0 + m.z1) / 2;                            // one folding table, two chairs, three red balloons, one light, and nothing else at all
                put("table_fold", x, 1, z, 0);
                put("chair_fold", x, 1, z - 1, 2);
                put("chair_fold", x + 1, 1, z + 1, 0);
                put("balloons_red", x + 1, m.high, z, 0);
                return;
            }
            case DARK -> {
                tables(m, 5, false);
                anywhere(m, "chair_down");
                for (int q = 0; q < 2; q++) anywhere(m, "balloon_floor");
                anywhere(m, "balloon_black"); anywhere(m, "ball_red");
                against(m, "odd", 3); against(m, "cloud", 2);
                signs(m, 1, r.nextInt(2));
                if (m.step >= 3) against(m, "smear_wall");
            }
            case MURAL -> { signs(m, 1, 5); against(m, "bench"); against(m, "balloons_a"); if (r.nextBoolean()) anywhere(m, "stool"); }
            case MUSIC -> {
                stage(m);
                against(m, "jukebox"); against(m, "speaker"); against(m, "speaker"); against(m, "microphone");
                for (int q = 0; q < 4; q++) anywhere(m, pick("drum", "music_stand", "chair_red", "stool"));
                anywhere(m, "disco", m.high);
                against(m, "kazoo_box");
                party(m, 2);
                signs(m, 1, 0);
            }
            case KITCHEN -> {
                int cx = (m.x0 + m.x1) / 2, cz = (m.z0 + m.z1) / 2;                          // two chairs with straps, under a light
                for (int q = -1; q <= 1; q += 2) { put("k_chair", cx + q, 1, cz, 0); put("smear", cx + q, 1, cz - 1, 0); put("smear", cx + q, 1, cz + 1, r.nextInt(4)); }
                put("smear", cx, 1, cz, 1); put("k_lamp", cx - 1, m.high, cz, 0); put("k_lamp", cx + 1, m.high, cz, 0);
                against(m, "k_pans", 2);
                for (int q = 0; q < 2; q++) { against(m, "k_oven"); against(m, "k_sink"); against(m, "k_rack"); against(m, "k_hooks", 2); against(m, "k_cuffs", 2); }
                against(m, "k_fridge");
                for (int z = m.z0 + 5; z < m.z1 - 3; z += 4) for (int x = m.x0 + 4; x < m.x1 - 4; x += 3) put(pick("k_cakes", "k_table", "k_table", "k_cupcakes"), x, 1, z, 0);
                for (int q = 0; q < 5; q++) anywhere(m, "smear");
                signs(m, 1, 0);
                return;
            }
            case BLACKLIGHT -> {
                for (int q = 0; q < 6; q++) against(m, r.nextInt(3) == 0 ? "arcade_off" : "arcade");
                against(m, "prizes");
                if ((m.roll >>> 9 & 1) == 0 && tunnel(m)) return;
                for (int x = m.x0 + 4; x < m.x1 - 3; x += 4) for (int z = m.z0 + 4; z < m.z1 - 3; z += 4) if (r.nextInt(3) == 0) { put("arcade", x, 1, z, 0); put("arcade", x + 1, 1, z, 0); } else put("laser_wall", x, 1, z, r.nextInt(4));
                return;
            }
            case SEALED -> { tables(m, 4, false); anywhere(m, "balloon_black"); against(m, "present_big"); signs(m, 1, 0); return; }
            case CAMP -> {
                if (!against(m, "sleeping_bag")) anywhere(m, "sleeping_bag");
                against(m, "crate"); against(m, "crate"); anywhere(m, "lantern"); against(m, "camp_map", 2);
                return;
            }
            case ENTRANCE -> entrance(m);
            case FOYER -> {
                party(m, 4);
                for (int q = 0; q < 2; q++) against(m, "bench");
                against(m, "prizes"); against(m, "presents_b"); against(m, "arcade");
                signs(m, 1, 2);
            }
            case PLAY -> { return; }
            default -> { }
        }
        mess(m);
    }

    /** The gold statue, a ticket machine on each side of the doors, a few chairs, and too many decorations. */
    private void entrance(Room m) {
        put("statue_a", 32, 1, 41, 2);                                                            // (two by two: turned round to face the painted door)
        for (var q : FunProps.spec("statue_a").parts()) for (int h = 1; h < 6; h++) use(32 - q.x(), h, 41 - q.z());
        things.add(new Thing("statue_b", 32, 3, 41, 2));
        put("ticket_machine", 28, 1, m.z0 + 1, 2);
        put("ticket_machine", 35, 1, m.z0 + 1, 2);
        for (int x : new int[]{29, 34}) for (int z = m.z0 + 3; z < m.z0 + 6; z += 2) put("rope_post", x, 1, z, 0);
        for (int x = 23; x < 27; x++) for (int z : new int[]{38, 40}) put(pick(CHAIRS), x, 1, z, 0);
        for (int x = 38; x < 42; x++) for (int z : new int[]{38, 40}) put(pick(CHAIRS), x, 1, z, 0);
        for (int x = 22; x < 26; x++) put("counter", x, 1, 44, 0);
        put("table_cake", 38, 1, 44, 0);
        for (int q = -1; q <= 1; q += 2) for (int[] s : new int[][]{{32 + q * 4, m.z1 - 1}, {32 + q * 9, m.z0 + 1}}) put(q < 0 ? "balloons_a" : "balloons_b", s[0], 1, s[1], 2);
        put("happy", 33, 4, m.z0 + 1, 2);
        party(m, 5);
        against(m, "presents_a"); against(m, "presents_b");
        against(m, "schedule", 2); against(m, "poster_a", 2);
        signs(m, 1, 2);
    }

    // ------------------------------------------------------------------ halls

    private boolean straight(int a, int b, boolean ns) { return a >= 0 && b >= 0 && a < N && b < N && p.node[a][b] == -1 && p.shut[a][b] == 0 && p.open[a][b] == (ns ? 5 : 10); }

    private void halls() {
        // arches one behind another, where a hall runs straight for a while
        if (r.nextInt(3) == 0) for (int t = 0; t < 60; t++) {
            int a = r.nextInt(N), b = r.nextInt(N);
            boolean ns = r.nextBoolean();
            int n = 0;
            while (n < 6 && straight(ns ? a : a + n, ns ? b + n : b, ns)) n++;
            if (n < 3) continue;
            for (int q = 0; q < n; q++) if (ns) arch(a * C + 1, (b + q) * C + 2, 0); else arch((a + q) * C + 2, b * C + 3, 3);
            break;
        }
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) {
            if (p.node[a][b] != -1) continue;
            int step = FunPlan.step((p.i * N + a) * C + 2., (p.j * N + b) * C + 2.), o = p.open[a][b];
            for (int f = 0; f < 4; f++) {                                                    // f: the way out from a wall
                int x = a * C + 2 - DX[f], z = b * C + 2 - DZ[f];
                if ((o >> (f ^ 2) & 1) != 0) continue;
                int q = r.nextInt(100);
                if (q < 7 + step) sign(x, z, f, r.nextInt(FunBlocks.MESSAGES), -1);
                else if (q < 14) sign(x, z, f, -1, r.nextInt(FunBlocks.PICTURES));
                else if (q < 26) put("bunting", x, 4, z, f);
                else if (q < 29) put(pick("poster_a", "poster_b", "poster_c"), x, 2, z, f);
                else if (step >= 2 && q < 30 + step / 2) put(pick("exit_sign_l", "exit_sign_r"), x, 3, z, f);      // (they point at nothing in particular)
                if (r.nextInt(100) < 9) put(pick("balloons_a", "balloons_b", "balloon_red", "balloon_yellow", "presents_a", "present_big", "stool", "chair_blue", "bench", "party_hats"), x, 1, z, f);
                if (step >= 4 && r.nextInt(14) == 0) put(pick("smear_wall", "hand_wall"), x, 1 + r.nextInt(2), z, f);
            }
            int x = a * C + 1 + r.nextInt(3), z = b * C + 1 + r.nextInt(3), q = r.nextInt(100);
            if (q < 8) put("confetti", x, 1, z, 0); else if (q < 8 + 2 * step) put(pick("spill", "crumbs"), x, 1, z, 0); else if (step >= 3 && q < 26) put("smear", x, 1, z, 0);
            else if (q < 36) put(pick("balloons_up", "streamers"), x, 4, z, 0);
            if (Integer.bitCount(o) == 1) put(pick("present_big", "balloon_black", "chair_red", "rocking_horse"), a * C + 2, 1, b * C + 2, r.nextInt(4));
        }
    }

    private void arch(int x, int z, int f) { put("arch", x, 1, z, f); }
}
