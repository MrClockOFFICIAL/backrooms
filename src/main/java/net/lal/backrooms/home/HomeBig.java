package net.lal.backrooms.home;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.home.HomePlan.Area;
import net.lal.backrooms.home.HomePlan.Kind;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The strange places of Liminal Home [ANSWER 24 Dec], each a section to itself and one to four floors high: a living room at twice the size, a hallway that narrows until you crawl, one bedroom sixteen times, a back
 * garden under a painted sky, a room of stairs, and a house in a house in a house. Painted whole, from the seed alone, and put in the world a storey at a time by {@link HomeRender}. The section's own west and
 * north walls and its neighbours' stand round it as they would round houses, with the doorways they'd have; it has a lining of its own inside those, open at each doorway.
 */
final class HomeBig {
    private static final int S = HomePlan.S;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final Direction[] FACES = HomeRooms.FACES;

    /** A doorway into it: its cell in the lining, the way you walk in, half its width, and its storey from 0. */
    private record Gate(int x, int z, int f, int w, int level) {}

    final Kind kind;
    private final int high;
    private final BlockState[][][] b;
    private final boolean[][] keep = new boolean[S][S];
    private final List<Gate> gates = new ArrayList<>();
    private final Random r;
    private final long roll;

    private static final Map<Long, HomeBig> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(16, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, HomeBig> e) { return size() > 10; }
    });

    static void forget() { CACHE.clear(); }

    /** The one whose lowest storey a section's floor is. */
    static HomeBig get(long seed, int k, int i, int j) {
        long key = HomePlan.mix(seed, k, i, j, 0xB163);
        HomeBig g = CACHE.get(key);
        if (g == null) CACHE.put(key, g = new HomeBig(seed, k, i, j));
        return g;
    }

    /** Inside one of its doorways: {x, z, yaw}; or null. */
    static int[] entry(long seed, int k, int i, int j) {
        if (get(seed, k, i, j).kind == Kind.CELLAR) return new int[]{21, 23, 180};                                // (in the room itself: it is a small one)
        for (Gate g : get(seed, k, i, j).gates) if (g.level == 0) return new int[]{g.x + HomePlan.DX[g.f], g.z + HomePlan.DZ[g.f], new int[]{180, 270, 0, 90}[g.f]};
        return null;
    }

    private HomeBig(long seed, int k, int i, int j) {
        int t = HomePlan.big(seed, k, i, j) / 10 - 1;
        kind = HomePlan.BIGS[t];
        high = HomePlan.HIGH_BIG[t];
        b = new BlockState[S][high * 5][S];
        r = new Random(HomePlan.mix(seed, k, i, j, 0xB164));
        roll = HomePlan.get(seed, k, i, j).areas.get(0).roll;
        for (int l = 0; l < high; l++) {
            for (int[] g : HomePlan.gates(seed, k + l, i, j, 0)) gate(g[0], 1, 2, g[1], l);
            for (int[] g : HomePlan.gates(seed, k + l, i, j + 1, 0)) gate(g[0], S - 1, 0, g[1], l);
            for (int[] g : HomePlan.gates(seed, k + l, i, j, 3)) gate(1, g[0], 1, g[1], l);
            for (int[] g : HomePlan.gates(seed, k + l, i + 1, j, 3)) gate(S - 1, g[0], 3, g[1], l);
        }
        switch (kind) {
            case GIANT -> giant();
            case TAPER -> taper();
            case COPIES -> copies();
            case YARD -> yard();
            case FLIGHTS -> flights();
            case CELLAR -> cellar();
            default -> nest();
        }
        if (kind != Kind.COPIES) for (Gate g : gates) for (int w = -g.w; w <= g.w; w++) for (int y = 1; y < (g.w > 0 ? 4 : 3); y++) set(g.x + along(g.f) * w, g.level * 5 + y, g.z + (1 - along(g.f)) * w, AIR);
    }

    private void gate(int x, int z, int f, int type, int level) {
        Gate g = new Gate(x, z, f, type == 4 ? 3 : type == 2 ? 1 : 0, level);
        gates.add(g);
        if (level == 0) for (int d = 0; d < 4; d++) for (int w = -g.w - 1; w <= g.w + 1; w++) { int u = x + HomePlan.DX[f] * d + along(f) * w, v = z + HomePlan.DZ[f] * d + (1 - along(f)) * w; if (HomePlan.in(u, v)) keep[u][v] = true; }
    }

    /** 1 if a wall you walk through that way runs east and west. */
    private static int along(int f) { return (f & 1) == 0 ? 1 : 0; }

    BlockState at(int x, int y, int z) { return b[x][y][z] == null ? AIR : b[x][y][z]; }

    // ------------------------------------------------------------------ painting

    private void set(int x, int y, int z, BlockState s) { if (x > 0 && z > 0 && x < S && z < S && y >= 0 && y < high * 5) b[x][y][z] = s; }

    private void set(int x, int y, int z, Block s) { set(x, y, z, s.defaultBlockState()); }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) { for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(x, y, z, s); }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block s) { fill(x0, y0, z0, x1, y1, z1, s.defaultBlockState()); }

    private boolean empty(int x, int y, int z) { return HomePlan.in(x, z) && x > 0 && z > 0 && y > 0 && y < high * 5 && (b[x][y][z] == null || b[x][y][z].isAir() || b[x][y][z].getBlock() instanceof LightBlock); }

    /** A wall seen from the north or west (n) and from the south or east (s). */
    private static BlockState wall(boolean ns, int n, int s, int y) {
        return HomeBlocks.WALL.defaultBlockState().setValue(HomeBlocks.Wall.AXIS, ns ? Direction.Axis.Z : Direction.Axis.X).setValue(HomeBlocks.Wall.A, n).setValue(HomeBlocks.Wall.B, s).setValue(HomeBlocks.Wall.ROW, y == 1 ? 0 : 1);
    }

    /** The lining: plain wall all round, with its skirting only at the bottom. */
    private void lining(int finish) {
        for (int c = 1; c < S; c++) for (int y = 0; y < high * 5; y++) {
            set(c, y, 1, wall(true, finish, finish, y)); set(c, y, S - 1, wall(true, finish, finish, y));
            if (c > 1 && c < S - 1) { set(1, y, c, wall(false, finish, finish, y)); set(S - 1, y, c, wall(false, finish, finish, y)); }
        }
    }

    private static BlockState lamp(int style, boolean lit) { return HomeBlocks.LIGHT.defaultBlockState().setValue(LightPanelBlock.STYLE, style).setValue(LightPanelBlock.LIT, lit).setValue(LightPanelBlock.SWITCHED_OFF, !lit); }

    private static BlockState glow(int level) { return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level); }

    /** An object by the lowest corner of the ground it takes up, if all of that is empty (and, on the floor, nobody's way in). */
    private boolean put(String n, int x, int y, int z, int f) {
        int lx = 99, lz = 99;
        var parts = HomeProps.spec(n).parts();
        for (var q : parts) { BlockPos o = StudioProps.offset(q, FACES[f]); lx = Math.min(lx, o.getX()); lz = Math.min(lz, o.getZ()); }
        for (var q : parts) { BlockPos o = StudioProps.offset(q, FACES[f]); int u = x + o.getX() - lx, v = z + o.getZ() - lz; if (!empty(u, y + o.getY(), v) || y < 3 && HomeProps.spec(n).solid() && keep[u][v]) return false; }
        for (int k = 0; k < parts.size(); k++) { BlockPos o = StudioProps.offset(parts.get(k), FACES[f]); set(x + o.getX() - lx, y + o.getY(), z + o.getZ() - lz, HomeProps.state(n, FACES[f], k)); }
        return true;
    }

    /** One of the enormous things that come in pieces: each piece's name and where it is in the whole, the whole's first corner at (x, z). */
    private boolean huge(int x, int z, int f, int w, int d, Object... pieces) {
        BlockPos far = StudioProps.offset(new StudioProps.Part(w - 1, 0, d - 1, new double[6]), FACES[f]);
        int ox = x - Math.min(0, far.getX()), oz = z - Math.min(0, far.getZ());
        for (int pass = 0; pass < 2; pass++) for (int n = 0; n < pieces.length; n += 4) {
            String name = (String) pieces[n];
            var parts = HomeProps.spec(name).parts();
            for (int k = 0; k < parts.size(); k++) {
                var q = parts.get(k);
                BlockPos o = StudioProps.offset(new StudioProps.Part(q.x() + (int) pieces[n + 1], q.y() + (int) pieces[n + 2], q.z() + (int) pieces[n + 3], q.box()), FACES[f]);
                if (pass == 1) set(ox + o.getX(), 1 + o.getY(), oz + o.getZ(), HomeProps.state(name, FACES[f], k));
                else if (!empty(ox + o.getX(), 1 + o.getY(), oz + o.getZ()) || keep[ox + o.getX()][oz + o.getZ()]) return false;
            }
        }
        return true;
    }

    private void anywhere(String n, int times, int from, int to) {
        for (int k = 0; k < times; k++) for (int t = 0; t < 20; t++) if (put(n, from + r.nextInt(to - from + 1), 1, from + r.nextInt(to - from + 1), r.nextInt(4))) break;
    }

    // ------------------------------------------------------------------ a living room at twice the size

    private void giant() {
        lining(HomeBlocks.CREAM);
        fill(1, 0, 1, S - 1, 0, S - 1, HomeBlocks.BEIGE);
        fill(2, 7, 2, S - 2, 7, S - 2, HomeBlocks.CEILING);
        for (int x = 7; x < S; x += 13) for (int z = 7; z < S; z += 13) for (int u = 0; u < 2; u++) for (int v = 0; v < 2; v++) set(x + u, 7, z + v, lamp(0, true));
        // four rooms of it, with doorways to match
        for (int c = 2; c < S - 1; c++) for (int y = 1; y < 7; y++) if (y > 5 || Math.abs(c - 10) > 1 && Math.abs(c - 30) > 1) { set(20, y, c, wall(false, HomeBlocks.CREAM, HomeBlocks.CREAM, y)); set(c, y, 20, wall(true, HomeBlocks.CREAM, HomeBlocks.CREAM, y)); }
        fill(21, 0, 2, S - 2, 0, 19, HomeBlocks.WOOD_LIGHT);
        fill(6, 0, 6, 15, 0, 16, HomeBlocks.RED);
        // the TV on one wall, a coffee table, and a couch across from it
        huge(9, 2, 2, 4, 2, "big_tv_a", 0, 0, 0, "big_tv_b", 2, 0, 0);
        huge(9, 8, 2, 4, 2, "big_coffee_table", 0, 0, 0);
        huge(9, 13, 0, 4, 2, "big_sofa_a", 0, 0, 0, "big_sofa_b", 2, 0, 0);
        huge(14, 13, 0, 2, 2, "big_lamp_a", 0, 0, 0, "big_lamp_b", 0, 2, 0);
        huge(4, 8, 1, 4, 2, "big_sofa_a", 0, 0, 0, "big_sofa_b", 2, 0, 0);
        // a table with its chairs
        huge(28, 9, 0, 4, 4, "big_table_a", 0, 0, 0, "big_table_b", 2, 0, 0, "big_table_c", 0, 0, 2, "big_table_d", 2, 0, 2);
        huge(29, 6, 2, 2, 2, "big_chair", 0, 0, 0);
        huge(29, 14, 0, 2, 2, "big_chair", 0, 0, 0);
        huge(25, 10, 1, 2, 2, "big_chair", 0, 0, 0);
        huge(33, 10, 3, 2, 2, "big_chair", 0, 0, 0);
        // another couch by its lamp; and in the last, one chair, facing the corner
        huge(9, 34, 0, 4, 2, "big_sofa_a", 0, 0, 0, "big_sofa_b", 2, 0, 0);
        huge(6, 34, 0, 2, 2, "big_lamp_a", 0, 0, 0, "big_lamp_b", 0, 2, 0);
        huge(9, 28, 2, 4, 2, "big_coffee_table", 0, 0, 0);
        huge(34, 33, 2, 2, 2, "big_chair", 0, 0, 0);
        for (int[] d : new int[][]{{2, 26, 1}, {38, 26, 3}, {26, 38, 0}, {2, 12, 1}, {38, 12, 3}}) put("big_door", d[0], 1, d[1], d[2]);
        for (int[] d : new int[][]{{14, 2, 2}, {30, 2, 2}, {10, 38, 0}, {24, 19, 0}, {5, 19, 0}, {19, 32, 3}, {21, 32, 1}, {33, 21, 2}}) put("big_picture", d[0], 4, d[1], d[2]);
    }

    // ------------------------------------------------------------------ a hallway that narrows until you crawl

    private void carve(int x0, int z0, int x1, int z1, int h) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { for (int y = 1; y < 5; y++) set(x, y, z, y <= h ? AIR : HomeBlocks.CEILING.defaultBlockState()); }
    }

    /** A hallway all the way round, so far in from the walls and so wide. */
    private void ring(int at, int wide, int north, int south) {
        int o = S - at;
        for (int z = at; z <= o; z++) { int h = z < 20 ? north : south; carve(at, z, at + wide - 1, z, h); carve(o - wide + 1, z, o, z, h); }
        carve(at, at, o, at + wide - 1, north);
        carve(at, o - wide + 1, o, o, south);
    }

    private void taper() {
        for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) { set(x, 0, z, HomeBlocks.BEIGE); for (int y = 1; y < 4; y++) set(x, y, z, wall((x + z & 1) == 0, HomeBlocks.CREAM, HomeBlocks.CREAM, y)); set(x, 4, z, HomeBlocks.CEILING); }
        ring(2, 3, 3, 3);
        carve(20, 5, 20, 5, 2);
        ring(6, 2, 3, 2);
        carve(20, 32, 20, 32, 2);
        ring(9, 1, 2, 2);
        for (int x = 9; x < 32; x++) for (int z = 9; z < 21; z++) if (empty(x, 1, z) && (x == 9 || x == 31 || z == 9)) set(x, 2, z, HomeBlocks.CEILING_LOW);
        carve(20, 10, 20, 15, 1);
        carve(16, 16, 24, 24, 3);
        // lights further and further apart
        for (int c = 5; c < S - 3; c += 7) { set(c, 4, 3, lamp(1, true)); set(c, 4, S - 3, lamp(1, true)); set(3, 4, c, lamp(1, true)); set(S - 3, 4, c, lamp(1, true)); }
        set(12, 4, 6, lamp(0, true)); set(28, 4, 6, lamp(0, true)); set(6, 4, 14, lamp(0, true)); set(34, 4, 14, lamp(0, true)); set(6, 3, 27, lamp(0, true)); set(34, 3, 27, lamp(0, true));
        set(20, 3, 31, lamp(0, true)); set(9, 3, 26, lamp(0, true)); set(31, 3, 26, lamp(0, true));
        for (int c = 7; c < S - 6; c += 6) { put("picture_same", c, 2, 4, 0); put("picture_same", c, 2, S - 4, 2); }
        // and somebody's room
        set(20, 4, 20, lamp(1, true));
        put("bed_blue", 16, 1, 23, 0);
        put("side_lamp", 18, 1, 24, 0);
        put("dresser", 24, 1, 19, 3);
        put("chair", 23, 1, 16, 2);
        put("clock", 20, 2, 24, 0);
        put("picture_same", 16, 2, 19, 1);
    }

    // ------------------------------------------------------------------ one bedroom, sixteen times

    /** How far along the sixteen a room of the four by four is: they go back and forth. */
    private static int stage(int a, int c) { return c * 4 + ((c & 1) == 0 ? a : 3 - a); }

    /** 0 emptier each time, 1 older each time, 2 small mistakes. */
    private static int theme(long roll) { return (int) Math.floorMod(roll >>> 11, 3L); }

    static int finish(Area a, int x, int z) { return theme(a.roll) == 1 ? old(stage(Math.min(3, x / 10), Math.min(3, z / 10))) : HomeBlocks.ROSE; }

    private static int old(int s) { return s < 3 ? HomeBlocks.ROSE : s < 6 ? HomeBlocks.CREAM : s < 9 ? HomeBlocks.DAMASK : s < 13 ? HomeBlocks.DINGY : HomeBlocks.CONCRETE_WALL; }

    private void copies() {
        int theme = theme(roll);
        for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) {
            int a = x / 10, c = z / 10, s = stage(a, c);
            Block ground = theme != 1 || s < 5 ? HomeBlocks.PALE : s < 9 ? HomeBlocks.BEIGE : s < 13 ? HomeBlocks.OLIVE : HomeBlocks.SUBFLOOR;
            set(x, 0, z, ground);
            set(x, 4, z, theme == 1 && r.nextInt(16) < s - 6 ? s > 12 && r.nextBoolean() ? HomeBlocks.BEAM : HomeBlocks.CEILING_STAINED : HomeBlocks.CEILING);
            boolean wx = x % 10 == 0, wz = z % 10 == 0;
            if (!wx && !wz) continue;
            boolean open = wx && !wz && z % 10 == 5 || wz && !wx && x % 10 == 5 && ((c & 1) == 0 ? a == 0 : a == 3);                   // (one room into the next, and round at the ends of the rows)
            int n = theme == 1 ? old(wx ? stage(a - 1, c) : stage(a, c - 1)) : HomeBlocks.ROSE, q = theme == 1 ? old(s) : HomeBlocks.ROSE;
            for (int y = 1; y < 4; y++) if (!open || y == 3) set(x, y, z, wall(wz, n, q, y));
        }
        for (int a = 0; a < 4; a++) for (int c = 0; c < 4; c++) bedroom(a * 10, c * 10, stage(a, c), theme);
    }

    private void bedroom(int x, int z, int s, int theme) {
        boolean wrong = theme == 2, aged = theme == 1;
        int gone = theme == 0 ? Math.min(9, s * 10 / 15) : aged ? s / 3 : 0;
        set(x + 5, 4, z + 5, aged && s > 12 ? lamp(1, false) : aged && s > 7 ? HomeBlocks.LIGHT_FLICKER.defaultBlockState().setValue(LightPanelBlock.STYLE, 1) : lamp(1, true));
        if (aged && s > 12) set(x + 5, 1, z + 5, glow(4));
        if (gone < 9) { if (wrong && s >= 9) put("bed_pink", x + 3, 1, z + 4, 1); else if (aged && s > 9) put("mattress", x + 2, 1, z + 1, 2); else if (!put("bed_pink", x + 2, 1, z + 1, 2) && !put("bed_pink", x + 6, 1, z + 1, 2) && !put("bed_pink", x + 6, 1, z + 6, 0)) put("bed_pink", x + 2, 1, z + 6, 0); }   // (a doorway in the way: along the wall)
        if (gone < 10) put(aged && s > 6 || wrong && s >= 11 ? "side_lamp_off" : "side_lamp", x + 1, 1, z + 1, 2);
        if (gone < 8) put("dresser", x + 1, 1, z + 7, 1);
        if (gone < 7) put("wardrobe", x + 7, 1, z + 1, wrong && s >= 5 ? 0 : 2);
        if (gone < 6) put("chair", x + 8, 1, z + 8, wrong && s >= 1 ? 1 : 0);
        if (gone < 5) put("bookcase", x + 1, 1, z + 3, 1);
        if (gone < 4) put("picture_1", x + 3, 2, z + 9, 0);
        if (gone < 3) put("clock", x + 6, 2, z + 1, 2);
        if (gone < 2) put("picture_family", x + 9, 2, z + 3, 3);
        if (gone < 1) put("plant", x + 9, 1, z + 9, 3);
        if (aged) { if (s > 5) put("boxes", x + 9, 1, z + 7, 3); if (s > 10) put("boxes", x + 7, 1, z + 9, 0); return; }
        if (!wrong) return;
        if (s >= 3) { put("picture_1", x + 2, 2, z + 9, 0); put("picture_1", x + 4, 2, z + 9, 0); put("picture_1", x + 7, 2, z + 9, 0); }
        if (s >= 7) for (int c : new int[]{4, 7}) { put("clock", x + 9, 2, z + c, 3); }
        if (s >= 12) put("toilet", x + 6, 1, z + 9, 0);
        if (s >= 13) put("up_chair", x + 7, 2, z + 6, 0);
        if (s >= 14) for (int c = 1; c < 10; c++) put("picture_family", x + 1, 2, z + c, 1);
        if (s >= 15) for (int c = 1; c < 10; c++) put("clock", x + 9, 2, z + c, 3);
    }

    // ------------------------------------------------------------------ the carpeted basement

    /** Air from the floor to the ceiling of a storey, with that floor under it. */
    private void room(int x0, int z0, int x1, int z1, int storey, Block floor, Block ceiling) {
        int y = storey * 5;
        fill(x0, y, z0, x1, y, z1, floor);
        fill(x0, y + 1, z0, x1, y + 3, z1, AIR);
        fill(x0, y + 4, z0, x1, y + 4, z1, ceiling);
    }

    /**
     * The author's photograph [ANSWER 24 Dec, evening], seen from (21, 24) looking north: bare carpet, a dark doorway and a louvred closet at the back on the left, carpeted stairs that turn away to the left behind an
     * oak post, and a double doorway open on a laundry room lit blue. A block is two thirds of one of its metres. The dark doorway goes on into the house, and so do the stairs, a floor up; a plain hallway all round
     * both floors joins them to the doorways.
     */
    private void cellar() {
        final int F = 17;                                                                          // the wall with the stairs and the double doorway in it
        final Block rug = HomeBlocks.CREAM_CARPET, top = HomeBlocks.CEILING;
        for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) for (int y = 0; y < 10; y++) set(x, y, z, warm(y));
        for (int l = 0; l < 2; l++) {
            room(2, 2, S - 2, 4, l, rug, top);
            room(2, S - 4, S - 2, S - 2, l, rug, top);
            room(2, 2, 4, S - 2, l, rug, top);
            room(S - 4, 2, S - 2, S - 2, l, rug, top);
            for (int c = 3; c < S - 2; c += 8) for (int[] q : new int[][]{{c, 3}, {c, S - 3}, {3, c}, {S - 3, c}}) if (l == 1 || q[0] + q[1] != 14) set(q[0], l * 5 + 4, q[1], lamp(1, true));     // (none by the ends of the dark hallway)
        }
        // the room
        final Block low = HomeBlocks.CEILING_LOW;                                                  // (half a block higher than the house's others)
        room(13, F + 1, 25, F + 8, 0, rug, low);
        room(13, F - 3, 19, F, 0, rug, low);
        // the wall that comes out to the stairs at an angle
        for (int y = 1; y < 5; y++) for (int n = 0; n < 3; n++) { set(17 + n, y, F - 3 + n, slant(y)); for (int z = F - 3; z < F - 3 + n; z++) set(17 + n, y, z, warm(y)); }
        // the dark doorway, its door standing open, and the unlit hallway behind: west, and north
        BlockState dark = wall(true, HomeBlocks.BLACK, HomeBlocks.BLACK, 2);
        fill(9, 1, F - 9, 15, 3, F - 5, dark);
        room(13, F - 7, 14, F - 5, 0, rug, HomeBlocks.VOID);
        room(5, F - 7, 12, F - 6, 0, rug, HomeBlocks.VOID);
        room(10, 5, 11, F - 8, 0, rug, HomeBlocks.VOID);
        fill(5, 4, F - 7, 8, 4, F - 6, top); fill(10, 4, 5, 11, 4, F - 10, top);
        room(14, F - 4, 14, F - 4, 0, rug, top);
        put("tall_casing", 14, 1, F - 4, 2);
        put("tall_leaf_right", 14, 1, F - 5, 0);
        fill(15, 1, F - 4, 15, 3, F - 4, AIR);
        put("tall_closet", 15, 1, F - 4, 2);
        // the stairs, a block and a half wide: three blocks up in low steps, round to the left up another, and one more to the floor above
        for (int n = 0; n < 3; n++) {
            fill(20, 0, F - n, 21, n, F - n, rug);
            fill(20, 1 + n, F - n, 20, n == 0 ? 4 : 8, F - n, HomeBlocks.WALL_HALF.defaultBlockState());
            set(20, 1 + n, F - n, HomeBlocks.STEPS_HALF.defaultBlockState().setValue(HomeBlocks.Half.ROW, n == 0 ? 0 : 1));
            set(21, 1 + n, F - n, HomeBlocks.STEPS.defaultBlockState().setValue(HomeBlocks.Steps.FACING, Direction.NORTH));
            fill(21, 2 + n, F - n, 21, n == 0 ? 4 : 8, F - n, AIR);
        }
        fill(20, 5, F, 21, 5, F, top);
        fill(20, 0, F - 4, 21, 3, F - 3, rug);
        for (int n = 0; n < 4; n++) set(20 + n % 2, 4, F - 3 - n / 2, HomeBlocks.WINDER.defaultBlockState().setValue(HomeBlocks.Winder.PART, n));
        fill(20, 5, F - 4, 21, 8, F - 3, AIR);
        fill(21, 5, F - 4, 21, 8, F - 4, slant(2));                                                // (the turn's far corner)
        fill(19, 5, F - 4, 19, 5, F - 3, HomeBlocks.STEPS.defaultBlockState().setValue(HomeBlocks.Steps.FACING, Direction.WEST));
        fill(19, 6, F - 4, 19, 8, F - 3, AIR);
        fill(19, 9, F - 4, 21, 9, F - 1, top);
        room(5, F - 4, 18, F - 3, 1, rug, top);
        put("newel", 20, 1, F + 1, 0);
        // the laundry room: in between two walls, and then out to the right
        for (int y = 1; y < 4; y++) {
            fill(22, y, 6, 31, y, F - 1, HomeBlocks.COLD_WALL.defaultBlockState());
            for (int z = 6; z < F; z++) set(22, y, z, cold(Direction.EAST, y));
            set(25, y, F, cold(Direction.NORTH, y));
        }
        room(25, 7, 30, F - 3, 0, HomeBlocks.COLD_FLOOR, HomeBlocks.COLD_CEILING);
        room(23, F - 5, 25, F - 1, 0, HomeBlocks.COLD_FLOOR, HomeBlocks.COLD_CEILING);
        room(23, F, 24, F, 0, HomeBlocks.COLD_FLOOR, top);
        put("tall_casing_wide", 23, 1, F, 2);
        put("tall_leaf_left", 23, 1, F - 1, 0);
        put("cold_cabinet", 26, 1, 7, 2);
        for (int z = 8; z < 11; z++) put("cold_washer", 25, 1, z, 1);
        put("cold_counter", 30, 1, 7, 2);
        put("cold_counter", 29, 1, 7, 2);
        set(25, 4, 11, lamp(1, false));
        // the light: dim and from nowhere in the room, colder and brighter through the double doorway, next to none up the stairs
        for (int x = 15; x < 26; x += 4) for (int z = F + 2; z < F + 8; z += 5) set(x, 3, z, glow(11));
        for (int[] q : new int[][]{{29, 9}, {28, 12}, {24, 13}}) set(q[0], 3, q[1], glow(15));
        set(15, 3, F - 1, glow(10));
        put("smoke_alarm", 15, 3, F + 1, 0);
        // the hallway round it: doors with nothing behind them, and hardly anything else
        for (int l = 0; l < 2; l++) for (int t = 0; t < 14; t++) {
            int c = 7 + r.nextInt(S - 14), f = r.nextInt(4), x = f == 1 ? S - 5 : f == 3 ? 5 : c, z = f == 0 ? 5 : f == 2 ? S - 5 : c, y = l * 5 + 1;
            boolean clear = true;
            for (int a = -2; a <= 2; a++) clear &= b[x + (f % 2 == 0 ? a : 0)][y][z + (f % 2 == 0 ? 0 : a)].is(HomeBlocks.WALL_WARM);
            int what = r.nextInt(2);
            if (clear) for (int h = 0; h < 2; h++) set(x, y + h, z, HomeBlocks.FALSE.defaultBlockState().setValue(HomeBlocks.False.FACING, FACES[f]).setValue(HomeBlocks.False.KIND, what).setValue(HomeBlocks.False.HIGH, h == 1).setValue(HomeBlocks.False.BACK, HomeBlocks.WHITE));
        }
    }

    private static BlockState slant(int y) { return HomeBlocks.WALL_SLANT.defaultBlockState().setValue(HomeBlocks.Slant.ROW, y == 1 ? 0 : y == 4 ? 2 : 1); }

    private static BlockState warm(int y) { return HomeBlocks.WALL_WARM.defaultBlockState().setValue(HomeBlocks.Cold.ROW, y % 5 == 1 ? 0 : 1); }

    private static BlockState cold(Direction f, int y) { return HomeBlocks.WALL_COLD.defaultBlockState().setValue(HomeBlocks.Cold.FACING, f).setValue(HomeBlocks.Cold.ROW, y == 1 ? 0 : 1); }

    // ------------------------------------------------------------------ a back garden

    private static BlockState sky(int row, int col) { return HomeBlocks.Sky.at(row, col); }

    private void yard() {
        for (int c = 1; c < S; c++) for (int y = 0; y < high * 5; y++) { set(c, y, 1, sky(7 - y, c)); set(c, y, S - 1, sky(7 - y, 7 - c)); set(1, y, c, sky(7 - y, 7 - c)); set(S - 1, y, c, sky(7 - y, c)); }
        fill(1, 0, 1, S - 1, 0, S - 1, HomeBlocks.GRASS);
        for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) set(x, 9, z, sky(7 - z, x));
        for (int x = 6; x < S; x += 9) for (int z = 5; z < S; z += 9) { set(x, 9, z, lamp(2, true)); set(x + 1, 9, z, lamp(2, true)); }
        for (int x = 5; x < S; x += 6) for (int z = 5; z < S; z += 6) set(x, 7, z, glow(14));
        // a fence along the painted walls, open where there's a door
        Block fence = (roll & 8) == 0 ? HomeBlocks.FENCE_WHITE : HomeBlocks.FENCE_RED;
        for (int c = 2; c < S - 1; c++) for (int[] q : new int[][]{{c, 2}, {c, S - 2}, {2, c}, {S - 2, c}}) if (!keep[q[0]][q[1]]) set(q[0], 1, q[1], fence);
        // the back of the house it belongs to, round one of the doors
        Gate g = gates.stream().filter(q -> q.level == 0).findFirst().orElse(null);
        if (g != null) {
            int ax = along(g.f), az = 1 - ax, dx = HomePlan.DX[g.f], dz = HomePlan.DZ[g.f];
            for (int c = -5; c <= 5; c++) {
                int u = g.x + ax * c, v = g.z + az * c;
                if (u < 2 || v < 2 || u > S - 2 || v > S - 2) if ((ax == 1 ? u : v) < 2 || (ax == 1 ? u : v) > S - 2) continue;
                for (int y = 1; y < 6; y++) set(u, y, v, wall(ax == 1, HomeBlocks.SIDING, HomeBlocks.SIDING, 2));
                set(u, 6, v, HomeBlocks.SHINGLE);
                set(u + dx, 6, v + dz, HomeBlocks.SHINGLE_SLAB);
                for (int d = 1; d < 6; d++) { set(u + dx * d, 0, v + dz * d, HomeBlocks.PAVEMENT); if (b[u + dx * d][1][v + dz * d] != null && b[u + dx * d][1][v + dz * d].is(fence)) set(u + dx * d, 1, v + dz * d, AIR); }
                if (Math.abs(c) == 3) for (int y = 2; y < 4; y++) set(u, y, v, HomeBlocks.WINDOW.defaultBlockState().setValue(HomeBlocks.Window.FACING, FACES[g.f]).setValue(HomeBlocks.Window.KIND, 1).setValue(HomeBlocks.Window.BACK, HomeBlocks.SIDING).setValue(HomeBlocks.Window.HIGH, y == 3));
            }
            for (int d = 6; d < 20; d += 2) if (HomePlan.in(g.x + dx * d, g.z + dz * d)) set(g.x + dx * d, 0, g.z + dz * d, HomeBlocks.PAVEMENT);
            put("sconce", g.x + dx + ax * 2, 2, g.z + dz + az * 2, g.f);
            put("barbecue", g.x + dx * 2 + ax * 4, 1, g.z + dz * 2 + az * 4, g.f);
            put("lawn_chair", g.x + dx * 4 - ax * 3, 1, g.z + dz * 4 - az * 3, g.f);
            put("lawn_chair", g.x + dx * 4 - ax * 5, 1, g.z + dz * 4 - az * 5, g.f);
        }
        put("swing_set", 10 + r.nextInt(3), 1, 11 + r.nextInt(3), r.nextBoolean() ? 0 : 2);
        put("paddling_pool", 23 + r.nextInt(3), 1, 20 + r.nextInt(3), 0);
        put("lawn_chair", 28, 1, 21, 3);
        put("sprinkler", 14, 1, 26, 0);
        for (int[] q : new int[][]{{6, 6}, {30, 6}, {6, 31}, {30, 33}, {18, 33}}) if (r.nextInt(5) > 0) put("tree_flat", q[0] + r.nextInt(3), 1, q[1] + r.nextInt(3), q[1] < 20 ? 2 : 0);
        anywhere("shrub", 7, 4, S - 4);
        anywhere("beach_ball", 1, 14, 30);
    }

    // ------------------------------------------------------------------ a house of stairs

    /** The middles of the landings, both ways. A landing is seven across, and the five between two of them is one flight. */
    private static final int[] AT = {8, 20, 32};

    private void flights() {
        lining(HomeBlocks.ROSE);
        fill(1, 0, 1, S - 1, 0, S - 1, HomeBlocks.RED);
        fill(2, high * 5 - 1, 2, S - 2, high * 5 - 1, S - 2, HomeBlocks.CEILING);
        // between two landings next to each other: a flight up one way, or the other, or a level walk, on some of the floors
        int[][] mode = new int[12][];                                                              // {what (0 up from the first, 1 up from the second, 2 level), which floors}
        boolean[][] on = null;
        for (int t = 0; t < 200; t++) {
            for (int e = 0; e < 12; e++) mode[e] = new int[]{r.nextInt(5) < 4 ? r.nextInt(2) : 2, 1 + r.nextInt(7)};
            on = reached(mode);
            if (on[1][0] && on[1][8] && on[2][2] && on[2][6] && on[3][0] && on[3][8]) break;
        }
        for (int l = 1; l < 4; l++) for (int n = 0; n < 9; n++) if (on[l][n]) landing(AT[n % 3], l * 5, AT[n / 3]);
        for (int l = 1; l < 4; l++) for (int q = 0; q < 4; q++) if (HomePlan.way(50 + l + 1, q)) gallery(l * 5, q % 2 == 1, q / 2 == 1);
        for (int e = 0; e < 12; e++) {
            int[] c = edge(e);
            boolean x = c[1] == c[0] + 1;
            for (int l = 0; l < 4; l++) {
                if (mode[e][0] == 2) { if (l > 0 && (mode[e][1] >> l - 1 & 1) != 0 && on[l][c[0]] && on[l][c[1]]) walk(c[0], x, l * 5); continue; }
                boolean top = l == 3, go = top ? on[l][mode[e][0] == 0 ? c[0] : c[1]] && r.nextInt(3) > 0 : (mode[e][1] >> l & 1) != 0 && on[l][mode[e][0] == 0 ? c[0] : c[1]] && on[l + 1][mode[e][0] == 0 ? c[1] : c[0]];
                if (go) flight(c[0], x, mode[e][0] == 1, l * 5);                                      // (from the topmost landings, into the ceiling)
            }
        }
        // doors at any height, over nothing
        for (int t = 0; t < 34; t++) {
            int f = r.nextInt(4), c = 3 + r.nextInt(S - 6), y = 2 + r.nextInt(high * 5 - 6), x = f == 1 ? 1 : f == 3 ? S - 1 : c, z = f == 2 ? 1 : f == 0 ? S - 1 : c;
            int u = x + HomePlan.DX[f], v = z + HomePlan.DZ[f];
            if (!empty(u, y, v) || !empty(u, y + 1, v) || !plain(x, y, z, f)) continue;
            int k = r.nextInt(3);
            for (int h = 0; h < 2; h++) set(x, y + h, z, HomeBlocks.FALSE.defaultBlockState().setValue(HomeBlocks.False.FACING, FACES[f]).setValue(HomeBlocks.False.KIND, k).setValue(HomeBlocks.False.HIGH, h == 1).setValue(HomeBlocks.False.BACK, HomeBlocks.ROSE));
        }
        for (int x = 5; x < S; x += 6) for (int z = 5; z < S; z += 6) { set(x, high * 5 - 1, z, lamp(1, true)); for (int y = 3; y < high * 5; y += 5) if (empty(x, y, z)) set(x, y, z, glow(11)); }
        for (int c = 6; c < S - 3; c += 9) for (int y = 2; y < high * 5; y += 5) { put("sconce", c, y, 2, 2); put("sconce", c, y, S - 2, 0); put("sconce", 2, y, c, 1); put("sconce", S - 2, y, c, 3); }
    }

    /** Whether there is only plain wall round a place for a door, and no doorway by it. */
    private boolean plain(int x, int y, int z, int f) {
        for (int a = -1; a <= 1; a++) for (int h = -1; h <= 2; h++) { int u = x + along(f) * a, v = z + (1 - along(f)) * a; if (b[u][y + h][v] == null || !b[u][y + h][v].is(HomeBlocks.WALL)) return false; }
        for (Gate g : gates) if (g.f == f && Math.abs(g.x - x) + Math.abs(g.z - z) < 4 + g.w && Math.abs(g.level * 5 + 1 - y) < 4) return false;
        return true;
    }

    /** The two landings a way between them joins. */
    private static int[] edge(int e) { return e < 6 ? new int[]{e / 2 * 3 + e % 2, e / 2 * 3 + e % 2 + 1} : new int[]{e - 6, e - 3}; }

    private static boolean[][] reached(int[][] mode) {
        boolean[][] on = new boolean[4][9];
        Arrays.fill(on[0], true);
        for (boolean more = true; more; ) {
            more = false;
            for (int e = 0; e < 12; e++) for (int l = 0; l < 4; l++) {
                int[] c = edge(e);
                int m = mode[e][0], la = l, lb = l;
                if (m == 2) { if (l == 0 || (mode[e][1] >> l - 1 & 1) == 0) continue; }
                else { if (l == 3 || (mode[e][1] >> l & 1) == 0) continue; if (m == 0) lb++; else la++; }
                if (on[la][c[0]] != on[lb][c[1]]) on[la][c[0]] = on[lb][c[1]] = more = true;
            }
        }
        return on;
    }

    /** A floor with a rail round it (which ways on to it take down again). */
    private void slab(int x0, int z0, int x1, int z1, int y, boolean railed) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            set(x, y, z, HomeBlocks.RED);
            if (b[x][y - 1][z] == null) set(x, y - 1, z, HomeBlocks.CEILING);
            if (railed && (x == x0 || x == x1 || z == z0 || z == z1) && b[x][y + 1][z] == null) set(x, y + 1, z, HomeBlocks.RAIL_RED);
        }
    }

    private void landing(int x, int y, int z) {
        slab(x - 3, z - 3, x + 3, z + 3, y, true);
        set(x, y - 1, z, lamp(1, true));
    }

    /** Along the two walls of a corner, from its doorways to its landing. */
    private void gallery(int y, boolean east, boolean south) {
        for (int c = 2; c <= 18; c++) for (int d = 2; d <= 4; d++) for (int t = 0; t < 2; t++) {
            int u = t == 0 ? c : d, v = t == 0 ? d : c, x = east ? S - u : u, z = south ? S - v : v;
            set(x, y, z, HomeBlocks.RED);
            set(x, y - 1, z, HomeBlocks.CEILING);
            boolean edge = (c == 18 || d == 4 && c > 4) && !(c > 5 && c < 11 && d == 4);
            if (edge) set(x, y + 1, z, HomeBlocks.RAIL_RED);
            else if (b[x][y + 1][z] != null && b[x][y + 1][z].is(HomeBlocks.RAIL_RED)) set(x, y + 1, z, AIR);
        }
        for (int c = 6; c < 11; c++) for (int t = 0; t < 2; t++) { int u = t == 0 ? c : 5, v = t == 0 ? 5 : c; set(east ? S - u : u, y + 1, south ? S - v : v, AIR); }                 // (the landing's rail, where they meet)
        set(east ? S - 5 : 5, y + 1, south ? S - 5 : 5, AIR);
        set(east ? S - 4 : 4, y + 1, south ? S - 4 : 4, AIR);
        set(east ? S - 5 : 5, y + 1, south ? S - 4 : 4, AIR);
        set(east ? S - 4 : 4, y + 1, south ? S - 5 : 5, AIR);
    }

    /** Opens the rails at one end of a way: the three cells at a landing's edge. */
    private void open(int n, boolean x, boolean far, int y) {
        int cx = AT[n % 3], cz = AT[n / 3];
        for (int a = -1; a <= 1; a++) set(x ? cx + (far ? 3 : -3) : cx + a, y + 1, x ? cz + a : cz + (far ? 3 : -3), AIR);
    }

    private void walk(int n, boolean x, int y) {
        int cx = AT[n % 3], cz = AT[n / 3];
        for (int t = 4; t < 9; t++) for (int a = -2; a <= 2; a++) {
            int u = x ? cx + t : cx + a, v = x ? cz + a : cz + t;
            set(u, y, v, HomeBlocks.RED);
            set(u, y - 1, v, HomeBlocks.CEILING);
            if (Math.abs(a) == 2) set(u, y + 1, v, HomeBlocks.RAIL_RED);
        }
        open(n, x, true, y);
        open(x ? n + 1 : n + 3, x, false, y);
    }

    /** Five steps from one landing to the next one up; from the second of the two to the first if back. */
    private void flight(int n, boolean x, boolean back, int y) {
        int cx = AT[n % 3], cz = AT[n / 3], other = x ? n + 1 : n + 3, f = x ? back ? 3 : 1 : back ? 0 : 2;
        for (int t = 0; t < 5; t++) for (int a = -2; a <= 2; a++) {
            int d = back ? 8 - t : 4 + t, u = x ? cx + d : cx + a, v = x ? cz + a : cz + d, h = y + 1 + t;
            if (h >= high * 5 - 1) continue;
            set(u, h, v, HomeBlocks.STAIRS_RED.defaultBlockState().setValue(StairBlock.FACING, FACES[f]));
            if (t > 0 && empty(u, h - 1, v)) set(u, h - 1, v, HomeBlocks.STAIRS_RED.defaultBlockState().setValue(StairBlock.FACING, FACES[f + 2 & 3]).setValue(StairBlock.HALF, Half.TOP));
            if (Math.abs(a) == 2 && h + 1 < high * 5 - 1) set(u, h + 1, v, HomeBlocks.RAIL_RED);
        }
        if (y > 0) open(back ? other : n, x, !back, y);
        if (y < 15) open(back ? n : other, x, back, y + 5);
    }

    // ------------------------------------------------------------------ a house in a house in a house

    private void nest() {
        fill(1, 0, 1, S - 1, high * 5 - 1, S - 1, HomeBlocks.VOID);
        fill(1, 0, 1, S - 1, 0, S - 1, HomeBlocks.OLIVE);
        fill(2, 1, 2, S - 2, high * 5 - 2, S - 2, AIR);
        int[] of = {HomeBlocks.SIDING_BLUE, HomeBlocks.SIDING_RED, HomeBlocks.SIDING_GREY, HomeBlocks.SIDING};
        int n = r.nextInt(4);
        // the one you can walk about in
        shell(12, 13, 28, 27, 7, of[n], HomeBlocks.DAMASK, HomeBlocks.WOOD_LIGHT);
        for (int x : new int[]{14, 16, 24, 26}) { pane(x, 2, 27, 2, HomeBlocks.DAMASK); pane(x, 2, 13, 0, HomeBlocks.DAMASK); }
        for (int z : new int[]{17, 23}) { pane(12, 2, z, 3, HomeBlocks.DAMASK); pane(28, 2, z, 1, HomeBlocks.DAMASK); }
        for (int y = 1; y < 3; y++) set(20, y, 27, HomeBlocks.DOOR_FRONT.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.OPEN, false).setValue(DoorBlock.HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        for (int x : new int[]{16, 24}) for (int z : new int[]{15, 24}) set(x, 7, z, lamp(1, true));
        put("sconce", 18, 2, 28, 2); put("sconce", 22, 2, 28, 2); put("doormat", 20, 1, 28, 2); put("mailbox", 23, 1, 33, 2);
        for (int x : new int[]{13, 15, 17, 23, 25, 27}) put("shrub", x, 1, 28, 2);
        for (int z = 28; z < 34; z++) set(20, 0, z, HomeBlocks.PAVEMENT);
        // the one you crawl into, in the middle of its living room
        for (int x = 15; x <= 24; x++) for (int z = 15; z <= 22; z++) set(x, 0, z, HomeBlocks.OLIVE);
        shell(16, 16, 23, 21, 3, of[(n + 1) % 4], HomeBlocks.CREAM, HomeBlocks.RED);
        set(20, 1, 21, AIR);
        for (int x : new int[]{17, 22}) { pane(x, 1, 21, 2, HomeBlocks.CREAM); pane(x, 1, 16, 0, HomeBlocks.CREAM); }
        pane(16, 1, 18, 3, HomeBlocks.CREAM); pane(23, 1, 18, 1, HomeBlocks.CREAM);
        set(18, 3, 19, lamp(0, true));
        // and the last
        put("doll_house", 19, 1, 17, 2);
        put("sofa_grey", 15, 1, 25, 0); put("side_lamp", 14, 1, 25, 0); put("armchair_grey", 25, 1, 25, 0); put("floor_lamp", 27, 1, 26, 0); put("bookcase", 27, 1, 20, 3); put("plant", 13, 1, 26, 0);
        put("picture_3", 13, 2, 20, 1); put("picture_3", 20, 2, 14, 2); put("tv_stand_on", 25, 1, 14, 2);
    }

    /** A house of one room: its walls (their outsides on these lines), its ceiling so high, and a pitched roof with its ridge east and west. */
    private void shell(int x0, int z0, int x1, int z1, int top, int out, int in, Block floor) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ez = z == z0 || z == z1, ex = x == x0 || x == x1;
            set(x, 0, z, floor);
            for (int y = 1; y <= top; y++) if (ez || ex) set(x, y, z, ez && ex ? wall(true, out, out, 2) : ez ? wall(true, z == z0 ? out : in, z == z0 ? in : out, 2) : wall(false, x == x0 ? out : in, x == x0 ? in : out, 2));
            if (!ez && !ex) set(x, top, z, HomeBlocks.CEILING);
        }
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            int h = Math.min(z - z0 + 1, z1 + 1 - z) + 1, full = h / 2;
            for (int y = 0; y < full; y++) if (y == full - 1) set(x, top + 1 + y, z, HomeBlocks.SHINGLE); else if (x == x0 || x == x1) set(x, top + 1 + y, z, wall(false, out, out, 2));
            if ((h & 1) == 1) { if (full > 0 && (x == x0 || x == x1)) set(x, top + full, z, wall(false, out, out, 2)); set(x, top + 1 + full, z, HomeBlocks.SHINGLE_SLAB); }
        }
    }

    private void pane(int x, int y, int z, int f, int back) {
        for (int h = 0; h < 2; h++) set(x, y + h, z, HomeBlocks.WINDOW.defaultBlockState().setValue(HomeBlocks.Window.FACING, FACES[f]).setValue(HomeBlocks.Window.KIND, 1).setValue(HomeBlocks.Window.BACK, back).setValue(HomeBlocks.Window.HIGH, h == 1));
    }
}
