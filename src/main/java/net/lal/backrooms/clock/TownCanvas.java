package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.dreamworld.DreamCanvas;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What the town's chunks are drawn on. A building is drawn by its {@link Frame} (its own directions) and furnished room by room
 * ({@link Room}). Everything a building does follows from its seed alone, never from what is already there, so that every chunk it touches
 * draws the same one; and with {@link #marks} set, nothing is drawn at all but every bed, seat, workplace and door is written down
 * ({@link TownPlaces}).
 */
final class TownCanvas extends DreamCanvas {
    TownPlan plan;
    /** Where people sleep, sit, work; null while drawing. */
    List<Mark> marks;
    /** Whose building is being drawn: what sticks out of it (awnings, eaves, hedges) never goes into somebody else's walls. */
    TownPlan.Lot own;

    static final int BED = 0, SEAT = 1, WORK = 2, SERVE = 3, DOOR = 4, STAND = 5, STAIR = 6, KEEP = 7;

    /** A place somebody can be: which building's, what for, the block their feet are in and the way they look. */
    record Mark(int kind, String tag, BlockPos at, Direction face, int floor) {}

    TownCanvas() {}

    /** What the building being drawn has solid, all of it, also what lies in other chunks; and this chunk's windows with the wall they were cut in. */
    private final java.util.BitSet solid = new java.util.BitSet();
    private final java.util.List<Object[]> cut = new java.util.ArrayList<>();
    private static final int TALL = 96;

    private int cell(int x, int y, int z) {
        if (own == null) return -1;
        int a = x - own.x0() + 1, b = z - own.z0() + 1, w = own.x1() - own.x0() + 3, l = own.z1() - own.z0() + 3, h = y - own.y() + 8;
        return a < 0 || b < 0 || h < 0 || a >= w || b >= l || h >= TALL ? -1 : (a * l + b) * TALL + h;
    }

    void begin(TownPlan.Lot l) {
        own = l;
        solid.clear();
        cut.clear();
    }

    /** Ends a building: a window that turned out to have stairs, a floor or a partition right behind it is walled up again. */
    void finish() {
        for (Object[] o : cut) {
            BlockPos p = (BlockPos) o[0];
            BlockState now = get(p.getX(), p.getY(), p.getZ());
            if (!window(now)) continue;
            Direction f = now.getValue(BlockStateProperties.HORIZONTAL_FACING);
            boolean pair = now.getBlock() instanceof net.lal.backrooms.level94.MotionBlocks.Window;
            int other = pair ? now.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER ? 1 : -1 : 0;
            if (!shut(p, f) && !(pair && shut(p.above(other), f))) continue;
            put(p.getX(), p.getY(), p.getZ(), (BlockState) o[1]);
            BlockPos in = p.relative(f, -1);
            if (in(in.getX(), in.getZ()) && get(in.getX(), in.getY(), in.getZ()).getBlock() instanceof TownBlocks.Curtain) put(in.getX(), in.getY(), in.getZ(), Blocks.AIR.defaultBlockState());
        }
        own = null;
    }

    /** Whether there's nothing to be seen through it; a slab or a tree still lets you look out. */
    static boolean blocks(BlockState s) { return s.canOcclude() && !(s.getBlock() instanceof SlabBlock) && !(s.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) && !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("leaves"); }

    static boolean window(BlockState s) {
        return s.getBlock() == TownBlocks.get("steel_window") || s.getBlock() == TownBlocks.get("shop_window") || s.getBlock() == TownBlocks.get("sash_window");
    }

    private boolean shut(BlockPos p, Direction f) {
        for (int k = -1; k <= 1; k += 2) {
            int a = p.getX() + f.getStepX() * k, b = p.getZ() + f.getStepZ() * k, i = cell(a, p.getY(), b);
            if ((a < own.x0() || a > own.x1() || b < own.z0() || b > own.z1()) && plan != null && own.id() >= 0 && plan.ground(a, b) == TownPlan.HOUSE) return true;       // next door's wall
            if (i >= 0 && solid.get(i)) return true;
            if (k > 0 && plan != null && own.id() >= 0) { int e = a + f.getStepX(), g = b + f.getStepZ(); if ((e < own.x0() || e > own.x1() || g < own.z0() || g > own.z1()) && plan.ground(e, g) == TownPlan.HOUSE) return true; }  // or its eaves, a step away
        }
        return false;
    }

    private boolean theirs(int x, int z) {
        if (own == null || x >= own.x0() && x <= own.x1() && z >= own.z0() && z <= own.z1()) return false;
        return own.id() >= 0 && plan.ground(x, z) == TownPlan.HOUSE;
    }

    @Override
    public boolean in(int x, int z) { return marks == null && super.in(x, z); }

    static BlockState B(String n) { return TownBlocks.get(n).defaultBlockState(); }

    static BlockState slab(String n, boolean top) { return TownBlocks.get(n + "_slab").defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }

    Frame frame(int x, int y, int z, Direction face) { return new Frame(x, y, z, face); }

    /** Local directions: north is the front; {@code u} runs to its east (a viewer's left, facing the house), {@code v} into it. */
    final class Frame {
        final int x, y, z;
        final Direction face;

        Frame(int x, int y, int z, Direction face) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.face = face;
        }

        Direction dir(Direction d) {
            if (d.getAxis().isVertical()) return d;
            for (Direction k = Direction.NORTH; k != face; k = k.getClockWise()) d = d.getClockWise();
            return d;
        }

        int wx(int u, int v) {
            Direction e = face.getClockWise(), s = face.getOpposite();
            return x + e.getStepX() * u + s.getStepX() * v;
        }

        int wz(int u, int v) {
            Direction e = face.getClockWise(), s = face.getOpposite();
            return z + e.getStepZ() * u + s.getStepZ() * v;
        }

        void set(int u, int dy, int v, BlockState s) {
            int a = wx(u, v), b = wz(u, v);
            if (own != null && marks == null) {
                int i = cell(a, y + dy, b);
                if (i >= 0) solid.set(i, blocks(s));
                if (window(s) && in(a, b) && !window(get(a, y + dy, b))) cut.add(new Object[]{new BlockPos(a, y + dy, b), get(a, y + dy, b)});
            }
            if (in(a, b) && !theirs(a, b)) put(a, y + dy, b, s);
        }

        void set(int u, int dy, int v, String b) { set(u, dy, v, B(b)); }

        void air(int u, int dy, int v) { set(u, dy, v, Blocks.AIR.defaultBlockState()); }

        void box(int u0, int y0, int v0, int u1, int y1, int v1, BlockState s) {
            if (marks != null) return;
            int ax = wx(u0, v0), az = wz(u0, v0), bx = wx(u1, v1), bz = wz(u1, v1);
            if (own != null) {
                int lo = Math.max(own.y() - 8, y + Math.min(y0, y1)), hi = Math.min(own.y() - 9 + TALL, y + Math.max(y0, y1));
                if (hi >= lo) for (int a = Math.min(ax, bx); a <= Math.max(ax, bx); a++) for (int b = Math.min(az, bz); b <= Math.max(az, bz); b++) {
                    int i = cell(a, lo, b);
                    if (i >= 0) solid.set(i, i + hi - lo + 1, blocks(s));
                }
            }
            TownCanvas.this.box(Math.min(ax, bx), y + y0, Math.min(az, bz), Math.max(ax, bx), y + y1, Math.max(az, bz), s);
        }

        void box(int u0, int y0, int v0, int u1, int y1, int v1, String b) { box(u0, y0, v0, u1, y1, v1, B(b)); }

        void clear(int u0, int y0, int v0, int u1, int y1, int v1) { box(u0, y0, v0, u1, y1, v1, Blocks.AIR.defaultBlockState()); }

        void walls(int u0, int y0, int v0, int u1, int y1, int v1, BlockState b) {
            box(u0, y0, v0, u1, y1, v0, b);
            box(u0, y0, v1, u1, y1, v1, b);
            box(u0, y0, v0, u0, y1, v1, b);
            box(u1, y0, v0, u1, y1, v1, b);
        }

        /** Something of the mod's (or the game's) that faces a way, all its parts. */
        void prop(String n, int u, int dy, int v, Direction f) {
            Block b = TownBlocks.any(n);
            Direction d = dir(f);
            BlockState s = b.defaultBlockState();
            if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, d);
            if (b instanceof StudioProps.Big big) {
                int x = wx(u, v), z = wz(u, v);
                for (int k = 0; k < big.spec.parts().size(); k++) {
                    BlockPos o = StudioProps.offset(big.spec.parts().get(k), d);
                    put(x + o.getX(), y + dy + o.getY(), z + o.getZ(), s.setValue(StudioProps.Big.PART, k));
                }
            } else set(u, dy, v, s);
        }

        void town(String n, int u, int dy, int v, Direction f) { set(u, dy, v, B(n).setValue(BlockStateProperties.HORIZONTAL_FACING, dir(f))); }

        void stairs(int u, int dy, int v, String b, Direction up, boolean top) { set(u, dy, v, DreamCanvas.stairs(TownBlocks.get(b + "_stairs"), dir(up), top)); }

        /** A tall door; {@code in} is the way you look going through it. */
        void door(int u, int dy, int v, String b, Direction in, boolean left, boolean locked) {
            BlockState s = B("door_" + b).setValue(TownBlocks.Door.FACING, dir(in)).setValue(TownBlocks.Door.HINGE, left ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT).setValue(TownBlocks.Door.LOCKED, locked);
            for (int k = 0; k < 3; k++) set(u, dy + k, v, s.setValue(TownBlocks.Door.THIRD, k));
        }

        void sign(int u, int dy, int v, int kind, Direction f) {
            Direction along = f.getCounterClockWise();                                 // the reader's left to right
            for (int k = 0; k < 3; k++) {
                int o = k - 1;
                set(u + along.getStepX() * o, dy, v + along.getStepZ() * o, TownBlocks.SIGN.defaultBlockState().setValue(TownBlocks.Sign.FACING, dir(f)).setValue(TownBlocks.Sign.KIND, kind).setValue(TownBlocks.Sign.PART, k));
            }
        }

        void ceilingLamp(int u, int dy, int v) { set(u, dy, v, TownBlocks.CEILING_LAMP.defaultBlockState()); }

        void wallLamp(int u, int dy, int v, Direction f) { town("wall_lamp", u, dy, v, f); }

        void column(int u, int y0, int v, int y1) {
            for (int k = y0; k <= y1; k++) set(u, k, v, TownBlocks.COLUMN.defaultBlockState().setValue(TownBlocks.Column.PART, k == y0 ? 0 : k == y1 ? 2 : 1));
        }

        void mark(int kind, String tag, int u, int dy, int v, Direction f) {
            if (marks != null) marks.add(new Mark(kind, tag, new BlockPos(wx(u, v), y + dy, wz(u, v)), dir(f), Math.floorDiv(dy, 5)));
        }

        /**
         * A flight up one storey (five blocks), beginning at (u, v) and going {@code up}; the hole in the floor above with it. The cell past
         * its end is the landing.
         */
        void flight(int u, int dy, int v, Direction up, String b, int wide) {
            Direction side = up.getClockWise();
            for (int s = 0; s < wide; s++)
                for (int k = 0; k < 5; k++) {
                    int a = u + up.getStepX() * k + side.getStepX() * s, c = v + up.getStepZ() * k + side.getStepZ() * s;
                    if (k > 0 && k < 4) air(a, dy + 4, c);
                    stairs(a, dy + k, c, b, up, false);
                }
            mark(STAIR, "", u - up.getStepX(), dy, v - up.getStepZ(), up);
            mark(STAIR, "", u + up.getStepX() * 5, dy + 5, v + up.getStepZ() * 5, up);
        }

        Room room(int u0, int v0, int u1, int v1, int dy, Random r) { return new Room(this, u0, v0, u1, v1, dy, r); }
    }

    private static final Direction N = Direction.NORTH, E = Direction.EAST, S = Direction.SOUTH, W = Direction.WEST;
    private static final Direction[] FOUR = {N, E, S, W};

    /**
     * The inside of one room: its cells, which of them are taken and which must stay free. Things go against its walls with a free cell in
     * front of each, so there is always a way round.
     */
    static final class Room {
        final Frame f;
        final int u0, v0, u1, v1, y;
        final Random r;
        private final boolean[][] busy, keep, glass;

        Room(Frame f, int u0, int v0, int u1, int v1, int y, Random r) {
            this.f = f;
            this.u0 = Math.min(u0, u1);
            this.v0 = Math.min(v0, v1);
            this.u1 = Math.max(u0, u1);
            this.v1 = Math.max(v0, v1);
            this.y = y;
            this.r = r;
            int w = this.u1 - this.u0 + 1, d = this.v1 - this.v0 + 1;
            busy = new boolean[w][d];
            keep = new boolean[w][d];
            glass = new boolean[w][d];
        }

        int w() { return u1 - u0 + 1; }

        int d() { return v1 - v0 + 1; }

        boolean has(int u, int v) { return u >= u0 && u <= u1 && v >= v0 && v <= v1; }

        boolean free(int u, int v) { return has(u, v) && !busy[u - u0][v - v0] && !keep[u - u0][v - v0]; }

        boolean open(int u, int v) { return has(u, v) && !busy[u - u0][v - v0]; }

        Room take(int u, int v) {
            if (has(u, v)) busy[u - u0][v - v0] = true;
            return this;
        }

        Room keep(int u, int v) {
            if (has(u, v)) keep[u - u0][v - v0] = true;
            return this;
        }

        Room keep(int a0, int b0, int a1, int b1) {
            for (int u = Math.min(a0, a1); u <= Math.max(a0, a1); u++) for (int v = Math.min(b0, b1); v <= Math.max(b0, b1); v++) keep(u, v);
            return this;
        }

        /** A doorway in the wall beside (u, v), a cell of this room: kept clear, two cells in. */
        Room way(int u, int v, Direction in) {
            keep(u, v);
            return keep(u + in.getStepX(), v + in.getStepZ());
        }

        Room pane(int u, int v) {
            if (has(u, v)) glass[u - u0][v - v0] = true;
            return this;
        }

        Room floor(String b) {
            f.box(u0, y - 1, v0, u1, y - 1, v1, B(b));
            return this;
        }

        /** Paint on this room's walls is the walls' own block; a panelled foot goes on with this. */
        Room lamps() {
            int n = Math.max(1, Math.round(w() / 5f)), m = Math.max(1, Math.round(d() / 5f));
            for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) f.ceilingLamp(u0 + (2 * i + 1) * w() / (2 * n), y + 3, v0 + (2 * j + 1) * d() / (2 * m));
            return this;
        }

        /** How big a thing is: along the wall, out from it, and high. */
        static int[] size(String n) {
            Block b = TownBlocks.any(n);
            if (n.equals("l94_bed")) return new int[]{1, 2, 1};                              // one block, two long
            if (!(b instanceof StudioProps.Prop p)) return new int[]{1, 1, n.startsWith("l94_bookshelf") || n.startsWith("l94_dresser") || n.startsWith("home_wardrobe") || n.startsWith("home_bookshelf") ? 2 : 1};
            int a = 0, c = 0, e = 0;
            for (StudioProps.Part q : p.spec.parts()) {
                a = Math.max(a, q.x());
                e = Math.max(e, q.y());
                c = Math.max(c, q.z());
            }
            return new int[]{a + 1, c + 1, e + 1};
        }

        /** Something against a wall. Returns the cell in front of it and the way it looks, or null when there was no room for it. */
        int[] wall(String n, boolean front) {
            int[] q = size(n);
            int len = 2 * (w() + d()), from = r.nextInt(len);
            for (int k = 0; k < len; k++) {
                int i = (from + k) % len;
                Direction look;
                int u, v;                                                               // the cell in front of the first part, then along
                if (i < w()) { look = S; u = u0 + i; v = v0; }                             // on the north wall, looking south
                else if (i < 2 * w()) { look = N; u = u0 + i - w(); v = v1; }
                else if (i < 2 * w() + d()) { look = E; u = u0; v = v0 + i - 2 * w(); }
                else { look = W; u = u1; v = v0 + i - 2 * w() - d(); }
                int[] a = at(n, q, u, v, look, front, true);
                if (a != null) return a;
            }
            return null;
        }

        /**
         * With its back at (u, v): the cells it covers run out from the wall. {@code u, v} is the wall cell of the part that comes first
         * along the wall; the root of a thing is its front one.
         */
        private int[] at(String n, int[] q, int u, int v, Direction look, boolean front, boolean fit) {
            Direction along = look == N ? E : look == S ? W : look == E ? S : N;            // the way a thing's own x runs
            int ru = u + look.getStepX() * (q[1] - 1), rv = v + look.getStepZ() * (q[1] - 1);
            for (int a = 0; a < q[0] && fit; a++)
                for (int b = 0; b < q[1]; b++) {
                    int cu = ru + along.getStepX() * a - look.getStepX() * b, cv = rv + along.getStepZ() * a - look.getStepZ() * b;
                    if (!free(cu, cv) || q[2] > 1 && glass[cu - u0][cv - v0]) return null;
                }
            int fu = ru + look.getStepX(), fv = rv + look.getStepZ();
            for (int a = 0; a < q[0] && front && fit; a++) if (!open(fu + along.getStepX() * a, fv + along.getStepZ() * a)) return null;
            if (fit && front && !roomy(ru, rv, look, along, q)) return null;
            for (int a = 0; a < q[0]; a++)
                for (int b = -1; b < q[1]; b++) {
                    int cu = ru + along.getStepX() * a - look.getStepX() * b, cv = rv + along.getStepZ() * a - look.getStepZ() * b;
                    if (b >= 0) take(cu, cv);
                    else if (front) keep(cu, cv);
                }
            f.prop(n, ru, y, rv, look);
            return new int[]{fu, fv, look.ordinal(), ru, rv, along.ordinal()};
        }

        /** Whether everything that has to be got to can still be got to with this thing there too. */
        private boolean roomy(int ru, int rv, Direction look, Direction along, int[] q) {
            int before = parts();
            boolean[][] was = new boolean[w()][], kept = new boolean[w()][];
            for (int i = 0; i < w(); i++) { was[i] = busy[i].clone(); kept[i] = keep[i].clone(); }
            for (int a = 0; a < q[0]; a++) for (int b = -1; b < q[1]; b++) {
                int cu = ru + along.getStepX() * a - look.getStepX() * b, cv = rv + along.getStepZ() * a - look.getStepZ() * b;
                if (b >= 0) take(cu, cv); else keep(cu, cv);
            }
            boolean ok = parts() <= Math.max(1, before);
            for (int i = 0; i < w(); i++) { busy[i] = was[i]; keep[i] = kept[i]; }
            return ok;
        }

        /** How many pieces the open floor is in, of those with something on them that must be got to. */
        private int parts() {
            int n = 0, W = w(), D = d();
            boolean[] seen = new boolean[W * D];
            int[] line = new int[W * D];
            for (int s = 0; s < W * D; s++) {
                if (seen[s] || busy[s / D][s % D] || !keep[s / D][s % D]) continue;
                n++;
                int h = 0, t = 0;
                line[t++] = s;
                seen[s] = true;
                while (h < t) {
                    int c = line[h++], i = c / D, j = c % D;
                    for (Direction o : FOUR) {
                        int a = i + o.getStepX(), b = j + o.getStepZ();
                        if (a < 0 || b < 0 || a >= W || b >= D || seen[a * D + b] || busy[a][b]) continue;
                        seen[a * D + b] = true;
                        line[t++] = a * D + b;
                    }
                }
            }
            return n;
        }

        /** A thing somewhere in the open, with a free cell all round. */
        int[] middle(String n, Direction look, int ring) {
            int[] q = size(n);
            boolean turned = look.getAxis() == Direction.Axis.X;
            int a = turned ? q[1] : q[0], b = turned ? q[0] : q[1];
            for (int go = 0; go < 30; go++) {
                if (w() < a + 2 || d() < b + 2) return null;
                int u = u0 + 1 + (go == 0 ? (w() - 2 - a) / 2 : r.nextInt(w() - 1 - a)), v = v0 + 1 + (go == 0 ? (d() - 2 - b) / 2 : r.nextInt(d() - 1 - b));
                boolean ok = true;
                for (int i = -ring; i < a + ring && ok; i++) for (int j = -ring; j < b + ring && ok; j++) ok = i >= 0 && j >= 0 && i < a && j < b ? free(u + i, v + j) : open(u + i, v + j) || !has(u + i, v + j);
                if (!ok) continue;
                for (int i = -ring; i < a + ring; i++) for (int j = -ring; j < b + ring; j++) if (i >= 0 && j >= 0 && i < a && j < b) take(u + i, v + j); else keep(u + i, v + j);
                int ru = look == S || look == W ? u + a - 1 : u, rv = look == S || look == W ? v + b - 1 : v;
                if (look == S) rv = v + b - 1;
                if (look == W) { ru = u; rv = v + b - 1; }
                if (look == E) { ru = u + a - 1; rv = v; }
                f.prop(n, ru, y, rv, look);
                return new int[]{u, v, u + a - 1, v + b - 1};
            }
            return null;
        }

        void chair(String c, int u, int v, Direction look) {
            if (!open(u, v)) return;
            take(u, v);
            f.prop(c, u, y, v, look);
            f.mark(SEAT, "", u, y, v, look);
        }

        /** A table with chairs at two or four sides. */
        boolean table(String t, String c, int seats) {
            int[] q = size(t);
            for (int go = 0; go < 24; go++) {
                boolean turned = go % 2 == 1;
                int a = turned ? q[1] : q[0], b = turned ? q[0] : q[1];
                int gu = 1, gv = seats > 2 * a ? 1 : 0;                                     // chairs on the north and south, then on the east and west too
                int nu = w() - a - 2 * gv, nv = d() - b - 2;
                if (nu < 0 || nv < 0) continue;
                int u = u0 + gv + (nu == 0 ? 0 : r.nextInt(nu + 1)), v = v0 + 1 + (nv == 0 ? 0 : r.nextInt(nv + 1));
                boolean ok = true;
                for (int i = -gv; i < a + gv && ok; i++) for (int j = -1; j <= b && ok; j++) ok = free(u + i, v + j);
                ok = ok && (free(u - 1, v - 1) || free(u + a, v - 1)) && (free(u - 1, v + b) || free(u + a, v + b));      // nobody shut in behind it
                if (!ok) continue;
                for (int i = 0; i < a; i++) for (int j = 0; j < b; j++) take(u + i, v + j);
                f.prop(t, turned ? u + a - 1 : u, y, v, turned ? E : N);
                int k = 0;
                for (int i = 0; i < a && k < seats; i++, k++) chair(c, u + i, v - 1, S);
                for (int i = 0; i < a && k < seats; i++, k++) chair(c, u + i, v + b, N);
                for (int j = 0; j < b && k < seats; j++, k++) chair(c, u - 1, v + j, E);
                for (int j = 0; j < b && k < seats; j++, k++) chair(c, u + a, v + j, W);
                for (int i = -gv - 1; i < a + gv + 1; i++) for (int j = -2; j <= b + 1; j++) if (open(u + i, v + j)) keep(u + i, v + j);
                return true;
            }
            return false;
        }

        /** Hung on a wall, over whatever low thing is there; never over a window. */
        boolean hang(String n, int dy) {
            int[] q = size(n);
            int len = 2 * (w() + d()), from = r.nextInt(len);
            for (int k = 0; k < len; k++) {
                int i = (from + k) % len, u, v;
                Direction look;
                if (i < w()) { look = S; u = u0 + i; v = v0; }
                else if (i < 2 * w()) { look = N; u = u0 + i - w(); v = v1; }
                else if (i < 2 * w() + d()) { look = E; u = u0; v = v0 + i - 2 * w(); }
                else { look = W; u = u1; v = v0 + i - 2 * w() - d(); }
                Direction along = look == N ? E : look == S ? W : look == E ? S : N;
                boolean ok = true;
                for (int a = 0; a < q[0] && ok; a++) {
                    int cu = u + along.getStepX() * a, cv = v + along.getStepZ() * a;
                    ok = free(cu, cv) && !glass[cu - u0][cv - v0];
                }
                if (!ok) continue;
                for (int a = 0; a < q[0]; a++) {
                    int cu = u + along.getStepX() * a, cv = v + along.getStepZ() * a;
                    glass[cu - u0][cv - v0] = true;                                          // nothing tall in front of it afterwards
                }
                f.prop(n, u, y + dy, v, look);
                return true;
            }
            return false;
        }

        /** A line of counter across the room, somebody behind it (the far side, v up) and customers before it; one end stays open. */
        int counter(String n, String on, int v, String job, int people) {
            int gap = r.nextBoolean() ? u0 : u1, m = 0;
            for (int u = u0; u <= u1; u++) {
                keep(u, v + 1).keep(u, v - 1);
                if (u == gap || !open(u, v)) { keep(u, v); continue; }
                take(u, v);
                f.prop(n, u, y, v, N);
            }
            for (int k = 0; k < people; k++) {
                int u = u0 + 1 + (2 * k + 1) * (w() - 2) / (2 * people);
                if (u == gap || !has(u, v)) continue;
                if (on != null) f.prop(on, u, y + 1, v, S);
                f.mark(WORK, job, u, y, v + 1, N);
                f.mark(SERVE, job, u, y, v - 1, S);
                m++;
            }
            return m;
        }

        /** Rows of something, looking the same way, with an aisle every so many. */
        void rows(String n, String seat, Direction look, int su, int sv, int from, int to, String tag) {
            int[] q = size(n);
            for (int v = from; v + q[1] - 1 <= to; v += sv)
                for (int u = u0 + 1; u + q[0] - 1 <= u1 - 1; u += su) {
                    boolean ok = true;
                    for (int a = 0; a < q[0] && ok; a++) for (int b = 0; b < q[1] && ok; b++) ok = free(u + a, v + b);
                    int sit = look == N ? v + q[1] : v - 1;
                    if (seat != null && !free(u, sit)) ok = false;
                    if (!ok) continue;
                    for (int a = 0; a < q[0]; a++) for (int b = 0; b < q[1]; b++) take(u + a, v + b);
                    f.prop(n, look == S ? u + q[0] - 1 : u, y, look == S ? v + q[1] - 1 : v, look);
                    if (seat != null) {
                        take(u, sit);
                        f.prop(seat, u, y, sit, look);
                        f.mark(tag == null ? SEAT : WORK, tag == null ? "" : tag, u, y, sit, look);
                    } else if (tag != null) f.mark(tag.equals("seat") ? SEAT : STAND, tag, u, y, v, look);
                }
        }

        /**
         * Furnishes the room from a list. Each word is a thing: {@code w:} against a wall, {@code h:} hung on one, {@code m:} out in the
         * middle, {@code b:} a bed, {@code s:} a seat at the wall, {@code j:job:} something somebody works at, {@code t:table:chair:n} a
         * table and its chairs, {@code d:desk:chair:job} a desk out from the wall with somebody behind it, {@code f:} the floor,
         * {@code o:} a clock. A number after {@code *} repeats it; {@code ?} makes it a toss-up.
         */
        void furnish(String list) {
            for (String word : list.split(" ")) {
                if (word.isEmpty()) continue;
                boolean maybe = word.endsWith("?");
                if (maybe) word = word.substring(0, word.length() - 1);
                int n = 1, star = word.lastIndexOf('*');
                if (star > 0) { n = Integer.parseInt(word.substring(star + 1)); word = word.substring(0, star); }
                String[] a = word.split(":");
                for (int k = 0; k < n; k++) {
                    if (maybe && r.nextBoolean()) continue;
                    String x = one(a[1]);
                    switch (a[0]) {
                        case "f" -> floor(x);
                        case "w" -> wall(x, true);
                        case "h" -> hang(x, 1);
                        case "o" -> hang("town_clock", 2);
                        case "m" -> middle(x, FOUR[r.nextInt(4)], 1);
                        case "b" -> {
                            int[] q = wall(x, true);
                            if (q != null) {
                                // you lie on it with your head at the wall; a double takes two
                                Direction look = Direction.values()[q[2]], along = Direction.values()[q[5]];
                                for (int s = 0; s < size(x)[0]; s++) f.mark(BED, x, q[3] + along.getStepX() * s, y, q[4] + along.getStepZ() * s, look);
                            }
                        }
                        case "s" -> {
                            int[] q = wall(x, true);
                            if (q != null) {
                                Direction along = Direction.values()[q[5]];
                                for (int s = 0; s < size(x)[0]; s++) f.mark(SEAT, x, q[3] + along.getStepX() * s, y, q[4] + along.getStepZ() * s, Direction.values()[q[2]]);
                            }
                        }
                        case "j" -> {
                            int[] q = wall(one(a[2]), true);
                            if (q != null) f.mark(WORK, a[1], q[0], y, q[1], Direction.values()[q[2]].getOpposite());
                        }
                        case "t" -> table(x, one(a[2]), Integer.parseInt(a[3]));
                        case "d" -> desk(x, one(a[2]), a.length > 3 ? a[3] : null);
                        default -> throw new IllegalArgumentException(word);
                    }
                }
            }
        }

        private String one(String s) {
            String[] a = s.split("\\|");
            return a.length == 1 ? s : a[r.nextInt(a.length)];
        }

        /** A desk standing out in the room, its worker's back to the wall. */
        void desk(String t, String c, String job) {
            int[] q = size(t);
            for (int go = 0; go < 40; go++) {
                Direction look = FOUR[r.nextInt(4)];
                boolean ns = look.getAxis() == Direction.Axis.Z;
                int a = ns ? q[0] : q[1], b = ns ? q[1] : q[0];
                if (w() < a + (ns ? 0 : 3) || d() < b + (ns ? 3 : 0)) continue;
                // the desk's block nearest its worker is two out from the wall they sit at
                int u = ns ? u0 + r.nextInt(w() - a + 1) : look == E ? u0 + 1 : u1 - 1 - (a - 1), v = ns ? look == S ? v0 + 1 : v1 - 1 - (b - 1) : v0 + r.nextInt(d() - b + 1);
                int cu = ns ? u + r.nextInt(a) : look == E ? u0 : u1, cv = ns ? look == S ? v0 : v1 : v + r.nextInt(b);
                boolean ok = free(cu, cv);
                for (int i = 0; i < a && ok; i++) for (int j = 0; j < b && ok; j++) ok = free(u + i, v + j);
                // a way round one end of it
                int e1u = ns ? u - 1 : cu, e1v = ns ? cv : v - 1, e2u = ns ? u + a : cu, e2v = ns ? cv : v + b;
                int d1u = ns ? u - 1 : u, d1v = ns ? v : v - 1, d2u = ns ? u + a : u, d2v = ns ? v : v + b;
                boolean one = open(e1u, e1v) && open(d1u, d1v), two = open(e2u, e2v) && open(d2u, d2v);
                if (!ok || !one && !two) continue;
                for (int i = 0; i < a; i++) for (int j = 0; j < b; j++) take(u + i, v + j);
                Direction back = look.getOpposite();                                        // a desk's drawers are its worker's
                int ru = back == S ? u + a - 1 : back == E ? u + a - 1 : u, rv = back == S ? v + b - 1 : back == W ? v + b - 1 : v;
                f.prop(t, ru, y, rv, back);
                take(cu, cv);
                f.prop(c, cu, y, cv, look);
                f.mark(job == null ? SEAT : WORK, job == null ? "" : job, cu, y, cv, look);
                if (one) keep(e1u, e1v).keep(d1u, d1v);
                else keep(e2u, e2v).keep(d2u, d2v);
                for (int i = 0; i < a; i++) for (int j = 0; j < b; j++) keep(u + i + look.getStepX(), v + j + look.getStepZ());
                return;
            }
        }
    }
}
