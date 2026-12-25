package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.pools.PoolProps.Prop;
import net.lal.backrooms.pools.Stack.Feature;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What a {@link Feature} is made of, painted once and kept a while; each floor writes its own slice of it. u and v count columns inside the feature's walls, y is a height in the world.
 * What is not painted is solid, the tile of whatever floor it is on.
 */
public final class Canvas {
    static final BlockState AIR = Blocks.AIR.defaultBlockState(), WATER = Blocks.WATER.defaultBlockState();

    /** Which columns something takes in. */
    interface Area {
        boolean in(int u, int v);
    }

    final Feature f;
    /** Columns along (u, the longer side) and across (v), the lowest and highest block, and the top and bottom floors' walking heights. */
    int w, d;
    final int lo, hi, top, bottom;
    final Random r;
    private final BlockState[] a;
    /** Whether u runs along z: directions are then mirrored to match. */
    private boolean turned;

    Canvas(Feature f) {
        this.f = f;
        turned = f.deep > f.wide;
        w = turned ? f.deep : f.wide;
        d = turned ? f.wide : f.deep;
        top = f.hi;
        bottom = f.lo;
        lo = f.type.lowest(f);
        hi = f.type.highest(f);
        a = new BlockState[w * d * (hi - lo + 1)];
        r = new Random(f.salt);
        f.type.paint(this);
    }

    /** The block at a column of the feature as it lies in the world. */
    BlockState real(int x, int y, int z) {
        return turned ? get(z, y, x) : get(x, y, z);
    }

    /** A direction of the painting's, in the world: east is along u, south along v. */
    Direction dir(Direction q) {
        return !turned ? q : switch (q) {
            case EAST -> Direction.SOUTH;
            case SOUTH -> Direction.EAST;
            case WEST -> Direction.NORTH;
            case NORTH -> Direction.WEST;
            default -> q;
        };
    }

    boolean inside(int u, int y, int v) {
        return u >= 0 && v >= 0 && u < w && v < d && y >= lo && y <= hi;
    }

    BlockState get(int u, int y, int v) {
        return inside(u, y, v) ? a[((y - lo) * w + u) * d + v] : null;
    }

    void set(int u, int y, int v, BlockState s) {
        if (inside(u, y, v)) a[((y - lo) * w + u) * d + v] = s;
    }

    void set(int u, int y, int v, Block b) {
        set(u, y, v, b.defaultBlockState());
    }

    /** From one corner to the other, both taken in. */
    void fill(int u0, int y0, int v0, int u1, int y1, int v1, BlockState s) {
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) for (int y = y0; y <= y1; y++) set(u, y, v, s);
    }

    void fill(int u0, int y0, int v0, int u1, int y1, int v1, Block b) {
        fill(u0, y0, v0, u1, y1, v1, b.defaultBlockState());
    }

    void fill(Area in, int y0, int y1, BlockState s) {
        for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) if (in.in(u, v)) for (int y = y0; y <= y1; y++) set(u, y, v, s);
    }

    void fill(Area in, int y0, int y1, Block b) {
        fill(in, y0, y1, b.defaultBlockState());
    }

    boolean open(int u, int y, int v) {
        BlockState s = get(u, y, v);
        return s != null && (s.isAir() || s.is(PoolStyle.BEAM));
    }

    boolean wet(int u, int y, int v) {
        BlockState s = get(u, y, v);
        return s != null && !s.getFluidState().isEmpty();
    }

    boolean solid(int u, int y, int v) {
        if (!inside(u, y, v)) return true;
        BlockState s = get(u, y, v);
        return s == null || s.canOcclude();
    }

    // ------------------------------------------------------------------ rooms

    /** The columns within so many of the walls. */
    Area ring(int n) {
        return (u, v) -> Math.min(Math.min(u, w - 1 - u), Math.min(v, d - 1 - v)) < n;
    }

    Area all() {
        return (u, v) -> true;
    }

    static Area not(Area x) {
        return (u, v) -> !x.in(u, v);
    }

    static Area box(int u0, int v0, int u1, int v1) {
        return (u, v) -> u >= u0 && v >= v0 && u <= u1 && v <= v1;
    }

    /** A round or oval of columns: its middle, and its half widths. */
    static Area oval(double cu, double cv, double ru, double rv) {
        return (u, v) -> (u - cu) * (u - cu) / (ru * ru) + (v - cv) * (v - cv) / (rv * rv) <= 1;
    }

    Area disc(double r) {
        return oval((w - 1) / 2.0, (d - 1) / 2.0, r, r);
    }

    /** Air, from the walking height y up, with a ceiling lamp of this kind here and there. */
    void room(Area in, int y, int high, int lamp, int every) {
        fill(in, y, y + high - 1, AIR);
        if (lamp >= 0) lamps(in, y + high, lamp, every);
    }

    /** Lamps in the ceiling at a height, two by two, spread out from the middle. */
    void lamps(Area in, int y, int lamp, int every) {
        int cu = w / 2 % every, cv = d / 2 % every;
        for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) if (in.in(u, v) && Math.floorMod(u - cu, every) < 2 && Math.floorMod(v - cv, every) < 2 && get(u, y, v) == null) set(u, y, v, lamp(lamp, Direction.DOWN));
    }

    BlockState lamp(int kind, Direction face) {
        return PoolStyle.SKY.get(kind).defaultBlockState().setValue(PoolStyle.FACE, dir(face));
    }

    /** A pool: its water comes up to the deck's own top, one block under the walking height y; laid with this floor, in this rim. Never against the feature's walls. */
    void pool(Area in, int y, int depth, Block floor, Block rim) {
        for (int u = 0; u < w; u++)
            for (int v = 0; v < d; v++) {
                if (in.in(u, v)) {
                    fill(u, y - depth, v, u, y - 1, v, WATER);
                    if (floor != null) set(u, y - depth - 1, v, floor);
                } else if (rim != null) for (Direction q : Direction.Plane.HORIZONTAL)
                    if (in.in(u + q.getStepX(), v + q.getStepZ())) {
                        if (solid(u, y - 1, v)) set(u, y - 1, v, rim);
                        if (floor != null) for (int k = 2; k <= depth; k++) if (get(u, y - k, v) == null) set(u, y - k, v, floor);
                        break;
                    }
            }
    }

    /** Steps down into a pool from its edge at (u, v), going this way, as wide as told. */
    void steps(int u, int v, Direction into, int wide, int y, int depth) {
        Direction side = into.getClockWise();
        for (int k = 0; k < depth - 1; k++)
            for (int t = 0; t < wide; t++) {
                int a = u + into.getStepX() * k + side.getStepX() * t, b = v + into.getStepZ() * k + side.getStepZ() * t;
                if (!wet(a, y - 1, b)) continue;
                for (int q = y - 2 - k; wet(a, q, b); q--) set(a, q, b, PoolStyle.POOL_FLOOR);                 // (solid down to the bottom, however deep that is)
                if (y - 1 - k >= y - depth) set(a, y - 1 - k, b, PoolStyle.stairs(PoolStyle.POOL_FLOOR).defaultBlockState().setValue(StairBlock.FACING, dir(into.getOpposite())).setValue(BlockStateProperties.WATERLOGGED, true));
            }
    }

    BlockState stair(Block m, Direction up) {
        return FloorBlocks.stairs(m).defaultBlockState().setValue(StairBlock.FACING, dir(up));
    }

    static BlockState slab(Block m) {
        return FloorBlocks.slab(m).defaultBlockState();
    }

    static BlockState topSlab(Block m) {
        return slab(m).setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    /** Whether you can go straight on from a deck at y to this column: level with it, half a step up or down, or water up to the edge. */
    boolean level(int u, int y, int v) {
        BlockState at = get(u, y, v), under = get(u, y - 1, v);
        boolean half = at != null && at.getBlock() instanceof SlabBlock && at.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
        if (half) return open(u, y + 1, v);
        return open(u, y, v) && (under == null || !under.isAir() && !under.is(PoolStyle.BEAM) && !under.is(FloorBlocks.FALL));
    }

    /** A block along every column of the deck that has a drop beside it. */
    void parapet(Area deck, Area drop, int y, BlockState s) {
        List<int[]> at = new ArrayList<>();
        for (int u = 0; u < w; u++)
            for (int v = 0; v < d; v++) {
                if (!deck.in(u, v) || drop.in(u, v) || !open(u, y, v) || !solid(u, y - 1, v)) continue;
                boolean by = false, on = false;
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (inside(u + i, y, v + j) && drop.in(u + i, v + j)) {
                    if (level(u + i, y, v + j)) on |= i == 0 || j == 0;
                    else by = true;
                }
                if (by && !on) at.add(new int[]{u, v});
            }
        for (int[] q : at) set(q[0], y, q[1], s);
    }

    /** Which floors a feature is on, by their walking heights, the top one first. */
    int[] decks() {
        int[] y = new int[f.span()];
        for (int k = 0; k < y.length; k++) y[k] = f.stack.walk(f.top + k);
        return y;
    }

    /** A gallery round a void on every floor: the deck and its ceiling, and the void from the lowest floor up to {@code crown} over the top one. Its parapets come last ({@link #rails}). */
    void galleries(Area hole, int high, int crown) {
        fill(hole, bottom, top + crown - 1, AIR);
        for (int y : decks()) room(not(hole), y, high, 3, 7);
    }

    void rails(Area hole, BlockState s) {
        for (int y : decks()) if (y != bottom) {
            parapet(all(), hole, y, s);
            for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) if (!hole.in(u, v) && get(u, y - 3, v) == null)       // a band of blue round the edge of every gallery
                for (Direction q : Direction.Plane.HORIZONTAL) if (hole.in(u + q.getStepX(), v + q.getStepZ())) set(u, y - 3, v, FloorBlocks.MOSAIC);
        }
    }

    /** What is over a void: on the bright floors a skylight, or a painted sky; on the dark ones, a few lamps lost in the dark. */
    void crown(Area hole, int y) {
        boolean dark = f.stack.kinds[f.top].dark > 0, sky = !dark && r.nextInt(4) == 0;
        for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) if (hole.in(u, v)) {
            if (sky) set(u, y, v, FloorBlocks.SKY);
            else if (dark ? Math.floorMod(u, 9) == 4 && Math.floorMod(v, 9) == 4 : Math.floorMod(u - w / 2, 5) < 4 && Math.floorMod(v - d / 2, 5) < 4) set(u, y, v, lamp(dark ? 1 : 0, Direction.DOWN));
        }
    }

    /** A round stair climbing a turn for every sixteen blocks, about a core of three by three, its middle at (cu, cv). It passes every floor's deck. */
    void tower(int cu, int cv, int y0, int y1, boolean glass) {
        for (int x = 0; x < 7; x++)
            for (int z = 0; z < 7; z++) {
                int u = cu - 3 + x, v = cv - 3 + z;
                if (x >= 2 && x <= 4 && z >= 2 && z <= 4) {
                    fill(u, y0, v, u, y1 + 1, v, glass ? PoolStyle.GLASS : PoolStyle.TILE);
                    continue;
                }
                int s = RoundStair.step(x, z);
                for (int y = y0; y < y1; y++) {
                    int t = Math.floorMod(y - y0 - s, 16);
                    if (t == 0) set(u, y, v, RoundStair.tread(x, z, false));
                    else if (t == 15 && y > y0) set(u, y, v, PoolStyle.TILE);
                }
            }
        if (glass) {                                                                       // a column of still water inside it, lit
            fill(cu, y0, cv, cu, y1, cv, WATER);
            for (int y = y0 + 2; y < y1; y += 5) set(cu, y, cv, PoolProps.state("underwater_light", Direction.NORTH, 0, true));
        }
    }

    /** A straight bridge from column to column at a deck's height, with a low curb along both sides if it is wide enough. */
    void bridge(int u0, int v0, int u1, int v1, int y, boolean curbs) {
        fill(u0, y - 2, v0, u1, y - 1, v1, PoolStyle.TILE);
        if (!curbs) return;
        boolean along = u1 - u0 > v1 - v0;
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) if ((along ? v == v0 || v == v1 : u == u0 || u == u1) && open(u, y, v)) set(u, y, v, slab(PoolStyle.COPING));
    }

    /** A light hanging on its cable. */
    void hang(int u, int y, int v, int from) {
        if (!open(u, y, v)) return;
        set(u, y, v, PoolProps.state("globe", Direction.NORTH, 0, false));
        for (int q = y + 1; q < from && open(u, q, v); q++) set(u, q, v, PoolProps.state("cable", Direction.NORTH, 0, false));
    }

    /** A sheet of falling water in a column, from a height down to the pool under it, with foam at its foot. */
    void fall(int u, int from, int v) {
        for (int y = from; y >= lo && open(u, y, v); y--) set(u, y, v, FloorBlocks.fall(FloorBlocks.Fall.Part.COLUMN));
    }

    void foam(int u, int y, int v) {
        if (open(u, y, v) && wet(u, y - 1, v)) set(u, y, v, FloorBlocks.fall(FloorBlocks.Fall.Part.FOAM));
    }

    // ------------------------------------------------------------------ things

    /** An object of the poolrooms', facing this way, if there is room for all of it: on the floor, or on the wall behind it. */
    boolean prop(String name, int u, int y, int v, Direction face) {
        if (turned) {                                                                      // (its parts turn with it, but are never mirrored: put down as the world sees it)
            return prop(name, u, y, v, face, dir(face));
        }
        return prop(name, u, y, v, face, face);
    }

    private boolean prop(String name, int u, int y, int v, Direction face, Direction real) {
        StudioProps.Spec s = PoolProps.spec(name);
        boolean wall = s.group().startsWith("wall"), afloat = s.group().equals("float");
        for (StudioProps.Part q : s.parts()) {
            BlockPos o = StudioProps.offset(q, real);
            int a = u + (face == real ? o.getX() : o.getZ()), b = y + o.getY(), c = v + (face == real ? o.getZ() : o.getX());
            if (!inside(a, b, c) || !open(a, b, c) && !wet(a, b, c)) return false;
            if (wall && !solid(a - face.getStepX(), b, c - face.getStepZ())) return false;
            if (!wall && q.y() == 0 && !(afloat ? wet(a, b - 1, c) : solid(a, b - 1, c))) return false;
        }
        for (int k = 0; k < s.parts().size(); k++) {
            BlockPos o = StudioProps.offset(s.parts().get(k), real);
            int a = u + (face == real ? o.getX() : o.getZ()), b = y + o.getY(), c = v + (face == real ? o.getZ() : o.getX());
            set(a, b, c, PoolProps.state(name, real, k, wet(a, b, c)).setValue(Prop.ON, false));
        }
        return true;
    }

    /** A chrome ladder in a column, from one height up to another, on the block behind it; wet where there is water. */
    void ladder(int u, int y0, int y1, int v, Direction face) {
        for (int y = y0; y <= y1; y++) set(u, y, v, PoolBlocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, dir(face)).setValue(BlockStateProperties.WATERLOGGED, wet(u, y, v)));
    }

    /** A door, its two halves. */
    void door(Block k, int u, int y, int v, Direction face) {
        BlockState s = k.defaultBlockState().setValue(DoorBlock.FACING, dir(face));
        set(u, y, v, s);
        set(u, y + 1, v, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** One of a list, by the feature's own dice. */
    @SafeVarargs
    final <T> T pick(T... of) {
        return of[r.nextInt(of.length)];
    }

    Direction any() {
        return Direction.from2DDataValue(r.nextInt(4));
    }

    /** A light under water: in the side of a pool, looking into it. */
    void glow(int u, int y, int v, Direction out) {
        if (wet(u, y, v) && solid(u - out.getStepX(), y, v - out.getStepZ())) set(u, y, v, PoolProps.state("underwater_light", dir(out), 0, true));
    }

    /** Lights along a pool's sides, every so many blocks, at a depth. */
    void glows(int y, int every) {
        for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) if (wet(u, y, v)) for (Direction q : Direction.Plane.HORIZONTAL)
            if (inside(u + q.getStepX(), y, v + q.getStepZ()) && solid(u + q.getStepX(), y, v + q.getStepZ()) && Math.floorMod(q.getStepX() == 0 ? u : v, every) == every / 2) glow(u, y, v, q.getOpposite());
    }

    /** A way down (or up) that climbs evenly round and round: every column of the band is given how far along the turn it is, 0 to 1. */
    interface Turn {
        double at(int u, int v);
    }

    /** A ramp of half steps in a band, from y0 up to y1, once round for each {@code pitch} of height; with a curb on the columns of {@code curb}. */
    void helix(Area band, Area curb, Turn turn, int y0, int y1, int pitch, Block of) {
        for (int u = 0; u < w; u++)
            for (int v = 0; v < d; v++) {
                if (!band.in(u, v)) continue;
                double s = turn.at(u, v);
                for (int n = 0; y0 + n * pitch < y1; n++) {
                    int half = (int) Math.round((n + s) * pitch * 2), y = y0 + half / 2;             // the height of what you stand on
                    if (y > y1 || y == y1 && half % 2 != 0) continue;
                    if (y > y0 || half % 2 != 0) {
                        if (y - 2 >= y0) set(u, y - 2, v, (BlockState) null);
                        if (y - 1 >= y0) set(u, y - 1, v, of);
                    }
                    if (half % 2 != 0) set(u, y, v, slab(of));
                    if (curb.in(u, v) && y < y1 && y > y0) {
                        set(u, y, v, of);
                        set(u, y + 1, v, slab(of));
                    }
                }
            }
    }
}
