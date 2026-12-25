package net.lal.backrooms.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.level0.L0Config;
import net.lal.backrooms.level0.L0Tower;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The End Is Near: a bookshop that has closed down, in very few sections of Level 0 (docs/plans/the-end-is-near.md). Level 0 is divided into squares of sections
 * and each square has exactly one, somewhere in its middle part, so that two are never near each other. All of it is worked out from the world's seed.
 *
 * <p>Inside, {@code u} counts to the right and {@code v} away from you as you come in at the front; {@code dy} is blocks above the carpet's own.
 */
public final class EndShop {
    private EndShop() {}

    public static final String NAME = "the_end_is_near", TITLE = "The End Is Near";
    /** How wide and how deep it is (its outermost blocks are Level 0's own wallpaper), and the ceiling's height: the shop's, and under the soffits. */
    public static final int W = 84, D = 64, H = 6, LOW = 4;
    /** The back wall of the shop, and the stockroom behind it. */
    public static final int BACK = 54, STOCK0 = 13, STOCK1 = 46;
    /** The STAFF ONLY door, the desk, and where the changing sign hangs. */
    public static final int DOOR_U = 18, DESK_U = 15, DESK_V = 22, SIGN_U = 61, SIGN_V = 26;
    /** Test hook: every section that can have one has one. */
    public static volatile boolean force;

    public record Shop(int tx, int tz, int x0, int z0, Direction look, long seed) {
        public Direction right() { return look.getClockWise(); }

        public int w() { return look.getAxis() == Direction.Axis.Z ? W : D; }

        public int d() { return look.getAxis() == Direction.Axis.Z ? D : W; }

        /** A column of the section. */
        public int x(int u, int v) { return x0 + switch (look) { case SOUTH -> W - 1 - u; case NORTH -> u; case EAST -> v; default -> D - 1 - v; }; }

        public int z(int u, int v) { return z0 + switch (look) { case SOUTH -> v; case NORTH -> D - 1 - v; case EAST -> u; default -> W - 1 - u; }; }

        public BlockPos at(int y0, int u, int dy, int v) { return new BlockPos(tx * BackroomsGenerator.TILE + x(u, v), y0 + dy, tz * BackroomsGenerator.TILE + z(u, v)); }

        /** {u, v} of a place in the world (outside 0..W-1, 0..D-1: not in it). */
        public int[] uv(int wx, int wz) {
            int a = wx - tx * BackroomsGenerator.TILE - x0, b = wz - tz * BackroomsGenerator.TILE - z0;
            return switch (look) { case SOUTH -> new int[]{W - 1 - a, b}; case NORTH -> new int[]{a, D - 1 - b}; case EAST -> new int[]{b, a}; default -> new int[]{W - 1 - b, D - 1 - a}; };
        }

        public boolean has(int wx, int wz) { int[] q = uv(wx, wz); return q[0] > 0 && q[1] > 0 && q[0] < W - 1 && q[1] < D - 1; }

        /** What's rolled once for the whole shop. */
        public boolean one(int salt, int in) { return in > 0 && Math.floorMod(L0Tower.hash(seed, tx, tz, 70100 + salt), (long) in) == 0; }

        public boolean glass() { return Math.floorMod(L0Tower.hash(seed, tx, tz, 70001), 1000L) < L0Config.get().endGlassDoors * 1000; }

        public boolean exit() { return one(2, L0Config.get().endExit); }

        /** Its ways in: {u, v} of the middle one of each opening's blocks, the way out of it (0 front, 1 right, 2 left), and how wide. */
        public List<int[]> ways() {
            List<int[]> out = new ArrayList<>(List.of(new int[]{25, 0, 0, glass() ? 2 : 4}, new int[]{W - 1, 9, 1, 3}));
            if (one(3, 2)) out.add(new int[]{0, 48, 2, 3});
            return out;
        }
    }

    // ------------------------------------------------------------------ which sections

    private static int gap() { return Math.max(1, (int) Math.ceil(L0Config.get().endSpacing / (double) BackroomsGenerator.TILE) + 1); }

    /** How many sections wide a square with one shop is: 17 by default, so 1 section in 289 (the closest a square comes to 300). */
    public static int square() { return Math.max(gap() + 3, (int) Math.round(Math.sqrt(Math.max(1, L0Config.get().theEndIsNear)))); }

    /** The section, of the square (i, j), that has its shop; null if it's turned off. */
    public static int[] section(long seed, int i, int j) {
        if (L0Config.get().theEndIsNear <= 0) return null;
        int n = square(), room = n - gap() + 1;
        long h = L0Tower.hash(seed, i, j, 70500);
        int from = (int) Math.floorMod(h, (long) room * room), step = 1;
        while (gcd(step = step + 2 + (int) Math.floorMod(h >>> 20, 5L), room * room) != 1) {}
        for (int k = 0; k < room * room; k++) {                                                             // (never where a stairwell to the Studio could come down through it, nor The Photo)
            int q = (int) ((from + (long) k * step) % (room * room)), tx = i * n + q % room, tz = j * n + q / room;
            if (can(seed, tx, tz)) return new int[]{tx, tz};
        }
        return null;
    }

    private static int gcd(int a, int b) { return b == 0 ? a : gcd(b, a % b); }

    private static boolean can(long seed, int tx, int tz) {
        return !net.lal.backrooms.studio.StudioLinks.hasLevel0Stair(seed, tx, tz) && !net.lal.backrooms.level0.ThePhoto.here(seed, tx, tz);
    }

    /** This section's shop, or null. */
    public static Shop of(long seed, int tx, int tz) {
        int n = square();
        if (force ? !can(seed, tx, tz) : !java.util.Arrays.equals(section(seed, Math.floorDiv(tx, n), Math.floorDiv(tz, n)), new int[]{tx, tz})) return null;
        Random r = new Random(L0Tower.hash(seed, tx, tz, 70600));
        Direction look = Direction.from2DDataValue(r.nextInt(4));
        boolean ns = look.getAxis() == Direction.Axis.Z;
        int m = 28, s = BackroomsGenerator.TILE;
        return new Shop(tx, tz, m + r.nextInt(s - (ns ? W : D) - 2 * m), m + r.nextInt(s - (ns ? D : W) - 2 * m), look, seed);
    }

    // ------------------------------------------------------------------ its plan

    /** The soffits' line: from this v on, the ceiling is the low one. */
    static int edge(int u) {
        if (u <= 33) return 44;
        if (u <= 38) return 77 - u;
        if (u <= 45) return 18;
        if (u <= 53) return u - 27;
        if (u <= 68) return 27;
        return u <= 77 ? 95 - u : 17;
    }

    /** Which way it runs there: 0 not a soffit, 1 straight, 2 slantwise with the low side to the right and back, 3 slantwise with it to the left and back. */
    static int soffit(int u, int v) {
        int e = edge(u);
        if (u == 39 && v >= 18 && v <= 39) return 1;
        if (v != e) return 0;
        return u >= 34 && u <= 38 || u >= 69 && u <= 77 ? 2 : u >= 46 && u <= 53 ? 3 : 1;
    }

    static boolean low(int u, int v) { return v > edge(u) && soffit(u, v) == 0; }

    private static final int[][] GREEN = {{27, 28}, {6, 31}, {10, 12}, {34, 11}, {56, 12}, {74, 8}, {60, 44}, {30, 44}}, LAVENDER = {{68, 27}, {45, 18}, {24, 44}, {76, 40}, {50, 40}};

    /** Everything about one shop while it's being put up. */
    private static final class Put {
        final ServerLevel L;
        final Shop s;
        final int y0, flags;
        final Random r;
        final Direction F, B, R, Lf;
        final java.util.Set<Long> taken = new java.util.HashSet<>();
        final BlockState air = Blocks.AIR.defaultBlockState();

        Put(ServerLevel L, Shop s, int y0, int flags) {
            this.L = L; this.s = s; this.y0 = y0; this.flags = flags;
            r = new Random(L0Tower.hash(s.seed, s.tx, s.tz, 70700));
            B = s.look; F = B.getOpposite(); R = s.right(); Lf = R.getOpposite();
        }

        void set(int u, int dy, int v, BlockState b) { L.setBlock(s.at(y0, u, dy, v), b, flags); }

        void set(int u, int dy, int v, Block b) { set(u, dy, v, b.defaultBlockState()); }

        /** An object with the near left corner of the ground it covers at (u, v). */
        BlockPos prop(String n, int u, int dy, int v, Direction f) {
            BlockPos root = s.at(y0, u, dy, v);
            var parts = EndProps.spec(n).parts();
            int mu = 99, mv = 99;
            for (var q : parts) {
                BlockPos o = StudioProps.offset(q, f);
                mu = Math.min(mu, o.getX() * R.getStepX() + o.getZ() * R.getStepZ());
                mv = Math.min(mv, o.getX() * B.getStepX() + o.getZ() * B.getStepZ());
            }
            root = root.relative(R, -mu).relative(B, -mv);
            for (int k = 0; k < parts.size(); k++) L.setBlock(root.offset(StudioProps.offset(parts.get(k), f)), EndProps.state(n, f, k), flags);
            return root;
        }

        void run(int a, int b, int v, String usual, String odd) {
            for (int u = a; u <= b; u++) prop(odd != null && r.nextInt(4) == 0 ? odd : usual, u, 1, v, F);
        }

        void shelves(int a, int b, int v) {
            run(a, b, v, "shelf_run", "shelf_run_b");
            prop("shelf_end", a - 1, 1, v, Lf);
            prop("shelf_end", b + 1, 1, v, R);
        }

        boolean clear(int u, int v) { return L.getBlockState(s.at(y0, u, 1, v)).isAir(); }

        void lights(int u0, int u1, int v0, int v1, boolean low, int du, int dv) {
            Direction along = R.getAxis() == Direction.Axis.Z ? Direction.NORTH : Direction.EAST;
            for (int v = v0; v <= v1; v += dv) for (int u = u0; u < u1; u += du) {
                if (low(u, v) != low || low(u + 1, v) != low || soffit(u, v) != 0 || soffit(u + 1, v) != 0) continue;
                boolean first = along == Direction.EAST ? s.x(u, v) < s.x(u + 1, v) : s.z(u, v) < s.z(u + 1, v);
                for (int k = 0; k < 2; k++)
                    set(u + k, low ? LOW + 1 : H + 1, v, EndBlocks.TROFFER.defaultBlockState().setValue(EndBlocks.Troffer.FACING, along)
                            .setValue(EndBlocks.Troffer.PART, (k == 0) == (first == (along == Direction.NORTH)) ? 0 : 1));
                set(first == (along == Direction.NORTH) ? u : u + 1, GLOW, v, Blocks.LIGHT);
            }
        }
    }

    /** The lights are six blocks up and a shop is bright all the way down: under each there's a bit of light in the air, that goes with it. */
    private static final int GLOW = 3;

    /** One light panel, on or off. */
    static void lamp(ServerLevel L, BlockPos q, int y0, boolean on) {
        BlockState b = L.getBlockState(q);
        if (!b.is(EndBlocks.TROFFER)) return;
        int f = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        L.setBlock(q, b.setValue(EndBlocks.Troffer.LIT, on), f);
        if (b.getValue(EndBlocks.Troffer.PART) != 0) return;
        BlockPos g = q.atY(y0 + GLOW);
        if (on ? L.getBlockState(g).isAir() : L.getBlockState(g).is(Blocks.LIGHT)) L.setBlock(g, (on ? Blocks.LIGHT : Blocks.AIR).defaultBlockState(), f);
    }

    private static Direction corner(Direction a, Direction b, Direction[] order) {
        // the quarter between a and b: south-east, south-west, north-west, north-east
        boolean south = a == Direction.SOUTH || b == Direction.SOUTH, east = a == Direction.EAST || b == Direction.EAST;
        return order[south ? east ? 0 : 1 : east ? 3 : 2];
    }

    private static final Direction[] SOFFIT_TURN = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}, CARPET_TURN = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    /** Puts it up, over the solid block the planner left for it. */
    public static void build(ServerLevel L, Shop s, int y0, int flags) {
        Put p = new Put(L, s, y0, flags);
        Random r = p.r;
        for (int u = 1; u < W - 1; u++) for (int v = 1; v < D - 1; v++) shell(p, u, v);
        // the ways in: through Level 0's wall, and the shop's own behind it
        for (int[] w : s.ways()) for (int k = 0; k < (w[2] == 0 ? 4 : w[3]); k++) {
            int u = w[2] == 0 ? 24 + k : w[2] == 1 ? W - 2 : 1, v = w[2] == 0 ? 1 : w[1] - 1 + k;
            for (int dy = 1; dy <= 3; dy++) p.set(u, dy, v, p.air);
        }
        if (s.glass()) for (int k = 0; k < 2; k++) for (int dy = 1; dy <= 2; dy++)
            p.set(25 + k, dy, 0, EndBlocks.GLASS_DOOR.defaultBlockState().setValue(DoorBlock.FACING, p.B).setValue(DoorBlock.HINGE, k == 0 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT)
                    .setValue(DoorBlock.HALF, dy == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        if (s.glass()) p.prop("paper_closing", 27, 2, -1, p.F);
        // pillars, with their notices at the join
        for (int k = 0; k < 2; k++) for (int[] q : k == 0 ? GREEN : LAVENDER) {
            int top = low(q[0], q[1]) || soffit(q[0], q[1]) != 0 ? LOW : H;
            for (int dy = 1; dy <= top; dy++) p.set(q[0], dy, q[1], dy <= (top == H ? 3 : 2) ? EndBlocks.SLATWALL : k == 0 ? EndBlocks.PILLAR_GREEN : EndBlocks.PILLAR_LAVENDER);
            int side = r.nextInt(3);
            p.prop("paper_sale", q[0], 3, q[1] - 1, p.F);
            p.prop(NOTES[r.nextInt(NOTES.length)], q[0], 2, q[1] - 1, p.F);
            if (side > 0) p.prop("paper_sale", q[0] + 1, 3, q[1], p.R);
            if (side > 1) p.prop(NOTES[r.nextInt(NOTES.length)], q[0] - 1, 2, q[1], p.Lf);
        }
        signs(p);
        front(p);
        kids(p);
        end(p);
        stock(p);
        // whatever hangs from the ceiling, and lies about
        for (int u = 5; u < W - 4; u += 9) for (int v = 5; v < BACK - 1; v += 8) {
            int top = low(u, v) ? LOW : H;
            if (soffit(u, v) != 0 || !L.getBlockState(s.at(y0, u, top, v)).isAir() || !L.getBlockState(s.at(y0, u, top + 1, v)).is(EndBlocks.CEILING)) continue;
            p.prop(new String[]{"camera", "speaker", "sprinkler", "speaker", "sprinkler"}[(u / 9 + v / 8 * 2) % 5], u, top, v, p.F);
        }
        for (int u = 9; u < W - 6; u += 18) for (int v = 8; v < BACK - 2; v += 12) {
            int top = low(u, v) ? LOW : H;
            boolean ok = low(u, v) == low(u + 1, v) && soffit(u, v) == 0 && soffit(u + 1, v) == 0;
            for (int k = 0; k < 2 && ok; k++) ok = L.getBlockState(s.at(y0, u + k, top, v)).isAir() && L.getBlockState(s.at(y0, u + k, top + 1, v)).is(EndBlocks.CEILING);
            if (ok) p.prop("vent", u, top, v, p.F);
        }
        String[] lost = {"book", "tape_roll", "cable", "price_gun", "bracket", "cable"};
        for (int k = 0; k < 14; k++) {
            int u = 3 + r.nextInt(W - 6), v = 6 + r.nextInt(BACK - 8);
            if (p.clear(u, v) && L.getBlockState(s.at(y0, u, 0, v)).isSolidRender()) p.prop(lost[k % lost.length], u, 1, v, Direction.from2DDataValue(r.nextInt(4)));
        }
    }

    private static final String[] NOTES = {"paper_go", "paper_returns", "paper_last", "paper_final", "paper_years", "paper_go", "tags"};

    /** Floor, walls and ceiling of one column. */
    private static void shell(Put p, int u, int v) {
        Random r = p.r;
        boolean side = u == 1 || u == W - 2 || v == 1;
        if (v > BACK) {                                                                                    // the stockroom, the manager's office, and nothing to the right of them
            boolean room = u >= 2 && u <= STOCK1 && v <= D - 3 && u != STOCK0 - 1;
            for (int dy = 0; dy <= H + 1; dy++) p.set(u, dy, v, dy == 0 ? EndBlocks.CONCRETE : room && dy <= LOW ? Blocks.AIR : dy > LOW ? EndBlocks.CEILING : EndBlocks.BREEZE);
            return;
        }
        int e = edge(u), d = v - e, slant = soffit(u, v);
        // the carpet: the children's follows the soffit's line, with its teal strip
        boolean kids = u >= 39 && v < 44;
        BlockState floor = (v >= 44 ? EndBlocks.CARPET_BACK : kids && d >= 0 ? EndBlocks.CARPET_KIDS : EndBlocks.CARPET).defaultBlockState();
        if (kids && d >= 0 && (d == 0 && slant == 1 || u == 39 || v == 43)) floor = EndBlocks.CARPET_TRIM.defaultBlockState();
        boolean slope = u >= 46 && u <= 53 || u >= 69 && u <= 77;
        if (kids && slope && (d == 0 || d == 1))
            floor = EndBlocks.CARPET_SLANT.defaultBlockState().setValue(EndBlocks.Slant.KIND, d == 0 ? 1 : 0).setValue(EndBlocks.Slant.FACING, corner(p.B, u <= 53 ? p.Lf : p.R, CARPET_TURN));
        if (floor.is(EndBlocks.CARPET) && (u >= 23 && u <= 28 && v < 21 && r.nextInt(4) != 0 || v >= 8 && v <= 10 && u > 60 && r.nextInt(3) == 0)) floor = EndBlocks.CARPET_WORN.defaultBlockState();
        p.set(u, 0, v, floor);
        boolean low = low(u, v) || v == BACK;
        if (side || v == BACK) {
            int top = low ? LOW : H;
            for (int dy = 1; dy <= H + 1; dy++) {
                Block b = dy > top ? EndBlocks.CEILING : dy == top || top == H && dy == H - 1 ? Math.floorMod(L0Tower.hash(p.s.seed, (u + v) / 7, side ? u == 1 ? 1 : 2 : 3, 70800 + (top == LOW ? 0 : dy == top || u % 7 < 4 ? 1 : 2)), 4L) == 0 ? EndBlocks.BAND_PATCH : EndBlocks.BAND
                        : v == BACK && u < 40 ? r.nextInt(3) != 0 ? EndBlocks.WALL_MARKS : EndBlocks.WALL : r.nextInt(7) == 0 ? EndBlocks.WALL_MARKS : EndBlocks.WALL;
                p.set(u, dy, v, b);
            }
            return;
        }
        for (int dy = 1; dy <= H; dy++) p.set(u, dy, v, p.air);
        p.set(u, H + 1, v, EndBlocks.CEILING);
        if (slant == 1) for (int dy = LOW + 1; dy <= H; dy++) p.set(u, dy, v, v == 44 && u >= 13 && u <= 24 ? EndBlocks.SOFFIT_END : EndBlocks.SOFFIT);
        else if (slant > 1) for (int dy = LOW + 1; dy <= H; dy++)
            p.set(u, dy, v, EndBlocks.SOFFIT_SLANT.defaultBlockState().setValue(EndBlocks.SlantSoffit.LOW, dy == LOW + 1).setValue(EndBlocks.SlantSoffit.FACING, corner(p.B, slant == 2 ? p.R : p.Lf, SOFFIT_TURN)));
        else if (low) for (int dy = LOW + 1; dy <= H; dy++) p.set(u, dy, v, EndBlocks.CEILING);
    }

    private static void signs(Put p) {
        String end = "THE END";
        for (int k = 0; k < end.length(); k++) if (end.charAt(k) != ' ') p.set(15 + k, H, 43, EndBlocks.Letter.of(end.charAt(k), p.F, 4));
        p.set(SIGN_U, H, SIGN_V, EndBlocks.SIGN.defaultBlockState().setValue(EndBlocks.Sign.FACING, p.F));
        for (int[] q : new int[][]{{8, 16}, {31, 12}, {74, 13}}) p.prop("sign_hanging", q[0], H, q[1], p.F);
        // the lights, row by row
        p.lights(4, W - 3, 3, 42, false, 5, 3);
        p.lights(4, W - 3, 21, BACK - 1, true, 5, 3);
        Direction along = p.R.getAxis() == Direction.Axis.Z ? Direction.NORTH : Direction.EAST;
        for (int[] q : new int[][]{{6, 58}, {18, 58}, {26, 58}, {34, 58}, {42, 58}}) for (int k = 0; k < 2; k++) {
            boolean first = along == Direction.EAST ? p.s.x(q[0], q[1]) < p.s.x(q[0] + 1, q[1]) : p.s.z(q[0], q[1]) < p.s.z(q[0] + 1, q[1]);
            p.set(q[0] + k, LOW + 1, q[1], EndBlocks.TROFFER.defaultBlockState().setValue(EndBlocks.Troffer.FACING, along).setValue(EndBlocks.Troffer.PART, (k == 0) == (first == (along == Direction.NORTH)) ? 0 : 1));
            if ((k == 0) == (first == (along == Direction.NORTH))) p.set(q[0] + k, GLOW, q[1], Blocks.LIGHT);
        }
    }

    /** The sales floor: tills by the doors, the desk, shelves, displays. */
    private static void front(Put p) {
        for (int u = 9; u <= 18; u += 3) {
            p.prop("counter", u, 1, 5, p.R);
            p.prop(u == 12 ? "till_open" : "till", u, 2, 5, p.R);
            if (u != 15) p.prop("bags", u, 2, 6, p.R);
        }
        for (int u = 9; u <= 19; u++) p.prop(u % 2 == 0 ? "queue_belt" : u == 9 || u == 19 ? "queue_end" : "queue_post", u, 1, 9, u == 19 ? p.B : p.F);
        for (int k = 0; k < 4; k++) p.prop("desk_" + k, DESK_U + 6 - 2 * k, 1, DESK_V, p.F);
        p.prop("crt", DESK_U, 2, DESK_V, p.F);
        p.prop("phone", DESK_U + 1, 2, DESK_V, p.F);
        p.prop("printer", DESK_U + 2, 2, DESK_V, p.F);
        p.prop("cable", DESK_U - 1, 1, DESK_V - 2, p.F);
        for (int[] q : new int[][]{{4, 9, 17}, {4, 9, 23}, {3, 9, 28}, {3, 8, 36}, {30, 36, 15}, {30, 36, 21}, {30, 36, 33}, {40, 46, 6}, {40, 46, 11}, {62, 68, 6}, {62, 68, 13}, {51, 56, 17}, {74, 79, 5}}) p.shelves(q[0], q[1], q[2]);
        for (int[] q : new int[][]{{12, 30}, {12, 36}, {29, 25}, {60, 20}, {70, 9}}) p.prop("display_end", q[0], 1, q[1], p.F);
        for (int[] q : new int[][]{{20, 36}, {48, 9}, {24, 34}}) p.prop("display_dark", q[0], 1, q[1], p.F);
        for (int[] q : new int[][]{{50, 5}, {59, 9}, {30, 5}}) p.prop("display_tower", q[0], 1, q[1], p.F);
        for (int[] q : new int[][]{{53, 8}, {31, 27}, {15, 14}}) p.prop("table_books", q[0], 1, q[1], p.F);
        p.prop("rack_magazine", 30, 1, 2, p.B);
        p.prop("rack_magazine", 33, 1, 2, p.B);
        p.prop("sign_stand", 22, 1, 13, p.F);
        p.prop("basket", 21, 1, 6, p.R);
        for (int v = 13; v <= 41; v++) if (v % 9 != 0) p.prop(p.r.nextInt(5) == 0 ? "shelf_wall_b" : "shelf_wall", 2, 1, v, p.R);
        for (int v = 19; v <= 42; v++) if (v % 9 != 4) p.prop(p.r.nextInt(5) == 0 ? "shelf_wall_b" : "shelf_wall", W - 3, 1, v, p.Lf);
        for (int u = 38; u <= W - 8; u++) if (u % 11 != 0) p.prop(p.r.nextInt(5) == 0 ? "shelf_wall_b" : "shelf_wall", u, 1, 2, p.B);
        for (int u = 42; u <= W - 5; u++) if (u % 9 != 0) p.prop(p.r.nextInt(5) == 0 ? "shelf_wall_b" : "shelf_wall", u, 1, BACK - 1, p.F);
    }

    private static void kids(Put p) {
        for (int[] q : new int[][]{{58, 63, 31}, {54, 59, 36}, {41, 45, 25}, {41, 45, 32}, {70, 75, 31}}) {
            p.run(q[0], q[1], q[2], "shelf_low", null);
            p.prop("display_dark", q[1] + 1, 1, q[2], p.R);
        }
        p.prop("rug", 64, 1, 37, p.F);
        p.prop("table_low", 72, 1, 37, p.F);
        p.prop("chair_red", 71, 1, 37, p.Lf);
        p.prop("chair_blue", 73, 1, 37, p.R);
        p.prop("chair_yellow", 72, 1, 38, p.B);
        p.prop("beanbag", 68, 1, 40, p.F);
        p.prop("beanbag", 47, 1, 30, p.F);
        p.prop("chair_red", 62, 1, 40, p.R);
        p.prop("tree", 69, 1, 35, p.F);
        p.prop("tree", 49, 1, 36, p.F);
        p.prop("display_end", 78, 1, 27, p.F);
    }

    /** The back of the shop, half taken apart. */
    private static void end(Put p) {
        for (int u = 5; u <= 9; u++) p.prop(u == 7 ? "shelf_run_gone" : "shelf_bare", u, 1, 47, p.F);
        int wrong = 25 + (int) Math.floorMod(L0Tower.hash(p.s.seed, p.s.tx, p.s.tz, 70110), 4L), odds = net.lal.backrooms.longstair.StairConfig.get().shelf;
        if (odds <= 0 || Math.floorMod(L0Tower.hash(p.s.seed, p.s.tx, p.s.tz, 70111), (long) odds) != 0) wrong = -1;                                                          // one of the empty ones isn't quite there
        for (int u = 25; u <= 31; u++) p.prop(u == wrong ? "shelf_wrong" : u > 28 ? "shelf_bare" : "shelf_run_gone", u, 1, 49, p.F);
        for (int u : new int[]{6, 11, 26, 33, 36}) p.prop("boards", u, 1, BACK - 1, p.F);
        for (int[] q : new int[][]{{12, 50}, {34, 48}}) p.prop("boards_pile", q[0], 1, q[1], p.F);
        for (int u : new int[]{8, 9, 23, 24, 30}) p.prop("slat_panel", u, 1, BACK - 1, p.F);
        p.prop("slat_loose", 13, 1, BACK - 1, p.F);
        p.prop("display_dark", 22, 1, 47, p.F);
        p.prop("display_end", 11, 1, 47, p.F);
        for (int[] q : new int[][]{{15, 51}, {20, 49}, {28, 52}, {10, 45}}) p.prop("cable", q[0], 1, q[1], q[0] % 2 == 0 ? p.F : p.R);
        for (int[] q : new int[][]{{46, 52, 48}, {58, 64, 48}, {69, 75, 48}}) p.shelves(q[0], q[1], q[2]);
        door(p.L, p.s, p.y0, false, p.flags);
    }

    /** The STAFF ONLY door: shut, or standing open. */
    public static void door(ServerLevel L, Shop s, int y0, boolean open, int flags) {
        Direction f = s.look.getOpposite();
        String n = open ? "door_open" : "door";
        for (int k = 0; k < 2; k++) L.setBlock(s.at(y0, DOOR_U, 1 + k, BACK), EndProps.state(n, f, k), flags);
    }

    private static void stock(Put p) {
        for (int dy = 1; dy <= 2; dy++) p.set(STOCK0 - 1, dy, 57, p.air);                                    // through to the manager's office
        for (int[] q : new int[][]{{22, 61}, {25, 61}, {28, 61}, {31, 61}, {34, 61}, {24, 57}, {27, 57}, {36, 57}}) p.prop("rack", q[0], 1, q[1], p.F);
        p.prop("rack_last", 30, 1, 57, p.F);
        for (int[] q : new int[][]{{14, 60}, {44, 55}, {40, 60}}) p.prop("boxes_flat", q[0], 1, q[1], p.F);
        for (int[] q : new int[][]{{17, 61}, {43, 57}, {21, 56}, {33, 58}}) p.prop("box", q[0], 1, q[1], p.F);
        p.prop("pallet_jack", 41, 1, 56, p.F);
        p.prop("time_clock", 13, 2, 59, p.R);
        p.prop("card_rack", 13, 2, 60, p.R);
        p.prop("noticeboard", 14, 2, 55, p.B);
        p.prop("switch", 20, 2, 55, p.B);
        p.prop("desk_manager", 5, 1, 60, p.F);
        p.prop("chair_manager", 6, 1, 61, p.F);
        p.prop("switch", STOCK0 - 2, 2, 56, p.Lf);
        p.prop("paper_years", 4, 2, 55, p.B);
        p.prop("boxes_flat", 2, 1, 56, p.F);
        if (p.s.exit()) net.lal.backrooms.level0.ExitDoors.place(p.L, p.s.at(p.y0, 44, 1, D - 2), p.F, true, p.flags);
    }

    /** The desk's screen, and the sign, of a shop. */
    public static BlockPos screen(Shop s, int y0) { return s.at(y0, DESK_U, 2, DESK_V); }

    public static BlockPos sign(Shop s, int y0) { return s.at(y0, SIGN_U, H, SIGN_V); }

    /** Every ceiling light of the shop in rows, front to back (the stockroom's aren't among them). */
    public static List<List<BlockPos>> rows(ServerLevel L, Shop s, int y0) {
        List<List<BlockPos>> out = new ArrayList<>();
        for (int v = 2; v < BACK; v++) {
            List<BlockPos> row = new ArrayList<>();
            for (int u = 2; u < W - 2; u++) for (int dy : new int[]{LOW + 1, H + 1}) {
                BlockPos q = s.at(y0, u, dy, v);
                if (L.getBlockState(q).is(EndBlocks.TROFFER)) row.add(q);
            }
            if (!row.isEmpty()) out.add(row);
        }
        return out;
    }

    /** Where {@code go} puts you: just inside the front, looking in. */
    public static BlockPos arrive(Shop s, int y0) { return s.at(y0, 25, 1, 3); }

    /** The shop a place is inside of (built or not), or null. */
    public static Shop at(ServerLevel L, BlockPos pos) {
        Shop s = of(L.getSeed(), Math.floorDiv(pos.getX(), BackroomsGenerator.TILE), Math.floorDiv(pos.getZ(), BackroomsGenerator.TILE));
        return s != null && s.has(pos.getX(), pos.getZ()) ? s : null;
    }

}
