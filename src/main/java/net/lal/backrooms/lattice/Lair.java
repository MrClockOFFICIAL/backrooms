package net.lal.backrooms.lattice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The lair, block by block: a knot of beams 120 x 80 x 120 with rooms in it ([ANSWER 29 Dec]: "yes, but bigger"). The same in every world; where it stands is {@link OosnaDen}'s.
 * Places are (x, y, z) from its lowest north-west corner; its roof is level with the beams outside, so you walk on to it. The way through, from the top:
 *
 *   the drop           a hole in the roof over a pile of blocks
 *   the long passage   east and down, gaps in its floor
 *   the row            other cages, every size, all of them empty and open; off it, the room over the cage hall where the feeding shaft starts
 *   down and west      past the watching room (a slit on to the cage), the store (the chest) and the room that was his
 *   the warren         three floors of low passages that go nowhere much
 *   the cage hall      tall and bare, the cage by itself in the middle, a standing beam for its fourth side
 *
 * Drag marks run the whole way. The gaps go right through the bottom.
 */
public final class Lair {
    private Lair() {}

    public static final int W = 120, H = 80, M = 12;                                          // M: how far beams stick out of it
    static final int SX = W + 2 * M, SY = H + 2 * M;
    /** Nothing of the lair's here: whatever the Lattice has stays. */
    private static final short KEEP = 0;
    /** The cage's lowest corner (its floor level) and what's where in it: 7 x 7 and 5 high, a roof of bars. */
    public static final int CX = 56, CY = 10, CZ = 56;
    /** The chest with the Shielded Anomalous Alloy. */
    public static final int[] SPECIAL_CHEST = {41, 40, 91};

    private static final List<BlockState> PALETTE = new ArrayList<>();
    private static final Map<BlockState, Short> INDEX = new HashMap<>();
    private static short[] cells;
    /** What needs its neighbours, or keeps things in it: put down once the chunk is there. */
    private static final Map<Integer, BlockState> LATE = new HashMap<>();
    /** The gaps in the floors (x0, z0, x1, z1): open all the way down, out of the bottom of the Lattice. */
    public static final int[][] GAPS = {{44, 10, 47, 13}, {60, 12, 63, 15}, {77, 10, 80, 13}, {90, 107, 92, 110}, {72, 109, 75, 112}, {18, 107, 20, 110}};

    private static int at(int x, int y, int z) { return (x + M) + SX * ((z + M) + SX * (y + M)); }

    private static boolean in(int x, int y, int z) { return x >= -M && x < W + M && z >= -M && z < W + M && y >= -M && y < H + M; }

    private static short index(BlockState s) {
        return INDEX.computeIfAbsent(s, q -> { PALETTE.add(q); return (short) PALETTE.size(); });
    }

    /** What the lair has at a place: null is "not the lair's". */
    public static BlockState state(int x, int y, int z) {
        if (!in(x, y, z)) return null;
        short s = cells()[at(x, y, z)];
        return s == KEEP ? null : PALETTE.get(s - 1);
    }

    /** What's put down afterwards, by place ({@link #place}). */
    public static Map<Integer, BlockState> late() {
        cells();
        return LATE;
    }

    public static int[] place(int k) { return new int[]{k % SX - M, k / (SX * SX) - M, k / SX % SX - M}; }

    /** What should be at a place in the end, late things included. */
    public static BlockState wanted(int x, int y, int z) {
        BlockState l = late().get(at(x, y, z));
        return l != null ? l : state(x, y, z);
    }

    private static synchronized short[] cells() {
        if (cells == null) {
            short[] c = new short[SX * SX * SY];
            new Builder(c).build();
            cells = c;
        }
        return cells;
    }

    // ------------------------------------------------------------------ building it

    private static final class Builder {
        private final short[] c;
        private final List<int[]> rooms = new ArrayList<>();
        private final List<int[]> steps = new ArrayList<>();
        private final Random r = new Random(5150);
        private static final BlockState AIR = Blocks.AIR.defaultBlockState(), BLACK = LatticeBlocks.BLACK.defaultBlockState(), GRAY = LatticeBlocks.GRAY.defaultBlockState(), DARK = LatticeBlocks.GRAY_SHADE.defaultBlockState(),
                PALE = LatticeBlocks.WHITE_SHADE.defaultBlockState(), WHITE = LatticeBlocks.WHITE.defaultBlockState(), BARS = Blocks.IRON_BARS.defaultBlockState(), DRAG = Blocks.CONCRETE.pick(DyeColor.GRAY).defaultBlockState();

        Builder(short[] c) { this.c = c; }

        private void put(int x, int y, int z, BlockState s) {
            if (!in(x, y, z)) return;
            c[at(x, y, z)] = index(s);
            LATE.remove(at(x, y, z));
        }

        private void late(int x, int y, int z, BlockState s) {
            put(x, y, z, AIR);
            LATE.put(at(x, y, z), s);
        }

        private boolean air(int x, int y, int z) { return in(x, y, z) && c[at(x, y, z)] == index(AIR) && !LATE.containsKey(at(x, y, z)); }

        private void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) put(x, y, z, s);
        }

        /** A room: what's open in it. Three blocks of beam all round it come with it. */
        private void room(int x0, int y0, int z0, int x1, int y1, int z1) { rooms.add(new int[]{x0, y0, z0, x1, y1, z1}); }

        /** A passage along x (or z), from one floor level to another, wide from a to b, h high. */
        private void run(boolean alongX, int from, int to, int a, int b, int f0, int f1, int h) {
            int n = Math.abs(to - from), d = Integer.signum(to - from), last = f0;
            for (int i = 0; i <= n; i++) {
                int t = from + d * i, f = Math.round(f0 + (f1 - f0) * (float) i / n);
                if (alongX) room(t, f, a, t, f + h - 1, b); else room(a, f, t, b, f + h - 1, t);
                if (f != last) {                                                                 // a step: on the lower side, going up towards the higher
                    boolean down = f < last;
                    int at = down ? t : t - d;
                    Direction up = alongX ? (down == d > 0 ? Direction.WEST : Direction.EAST) : (down == d > 0 ? Direction.NORTH : Direction.SOUTH);
                    steps.add(new int[]{alongX ? 1 : 0, at, a, b, Math.min(f, last), up.ordinal()});
                }
                last = f;
            }
        }

        private static BlockState skin(int x, int y, int z) {
            long h = LatticePlan.mix(Math.floorDiv(y, 5), Math.floorDiv(z + Math.floorDiv(y, 5) * 3, 7), Math.floorDiv(x, 23), 512);
            int k = (int) Math.floorMod(h, 10L);
            return k < 6 ? BLACK : k < 9 ? DARK : PALE;
        }

        void build() {
            box(0, 0, 0, W - 1, H - 1, W - 1, AIR);
            crowd();
            plan();
            for (int[] q : rooms) for (int y = q[1] - 3; y <= q[4] + 3; y++) for (int z = q[2] - 3; z <= q[5] + 3; z++) for (int x = q[0] - 3; x <= q[3] + 3; x++) put(x, y, z, skin(x, y, z));
            for (int y = 22; y <= 40; y++) for (int z = 64; z <= 87; z++) for (int x = 9; x <= 42; x++) put(x, y, z, skin(x, y, z));     // (what the warren's cut out of)
            for (int[] q : rooms) box(q[0], q[1], q[2], q[3], q[4], q[5], AIR);
            for (int[] s : steps) for (int i = s[2]; i <= s[3]; i++) {
                BlockState st = LatticeBlocks.GRAY_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.values()[s[5]]);
                if (s[0] == 1) put(s[1], s[4], i, st); else put(i, s[4], s[1], st);
            }
            warren();
            drag();
            drop();
            row();
            feeding();
            watching();
            his();
            store();
            hall();
            for (int[] g : GAPS) gap(g);
        }

        /** The knot itself: beams crossing every way, close together, some of them sticking out of it. */
        private void crowd() {
            BlockState[] of = {BLACK, BLACK, BLACK, DARK, DARK, GRAY, WHITE};
            for (int i = 0; i < 230; i++) {
                int axis = r.nextInt(3), t = 3 + r.nextInt(7), len = 40 + r.nextInt(100), u = r.nextInt(W - t), v = r.nextInt((axis == 1 ? W : H) - t), from = r.nextInt(3) == 0 ? -M + r.nextInt(8) : r.nextInt(50);
                int lim = axis == 1 ? H + M - 4 - r.nextInt(14) : W + M - 1 - r.nextInt(8), to = Math.min(lim, from + len);
                if (axis == 1 && to >= H && u < 32 && v < 26) to = H - 1;                          // nothing stands up out of the roof by the way in
                BlockState s = of[r.nextInt(of.length)];
                if (axis == 0) box(from, v, u, to, v + t - 1, u + t - 1, s);
                else if (axis == 1) box(u, from, v, u + t - 1, to, v + t - 1, s);
                else box(u, v, from, u + t - 1, v + t - 1, to, s);
            }
            for (int k = 0; k <= 96; k += 48) {                                                     // the big lattice's own beams go on across the top of it: that's how you walk on
                box(-4, H - 9, k, W + 3, H - 1, k + 11, k == 48 ? DARK : BLACK);
                box(k, H - 9, -4, k + 11, H - 1, W + 3, k == 0 ? DARK : BLACK);
            }
            for (int i = 34; i < 86; i += 4) box(30, H - 5 - i % 3, i, 88, H - 1, i + 3, i % 12 == 2 ? DARK : i % 12 == 6 ? PALE : BLACK);
        }

        private void plan() {
            room(12, 70, 4, 25, 75, 17);                                                             // the drop
            run(true, 26, 88, 10, 15, 70, 58, 7);                                                    // the long passage
            room(88, 58, 10, 113, 71, 66);                                                           // the row
            run(true, 87, 62, 38, 42, 58, 60, 5);                                                    // to the feeding room
            room(57, 60, 38, 61, 64, 51);
            room(52, 60, 52, 67, 67, 67);                                                            // the feeding room
            run(false, 67, 106, 98, 103, 58, 50, 6);                                                 // down out of the row
            room(98, 50, 107, 103, 55, 112);
            run(true, 97, 60, 107, 112, 50, 44, 6);
            run(true, 59, 48, 107, 112, 44, 40, 6);
            room(8, 40, 107, 47, 45, 112);
            run(false, 106, 93, 58, 61, 44, 34, 5);                                                  // down to the watching room
            room(50, 34, 80, 69, 40, 92);
            room(33, 40, 104, 34, 42, 106);                                                          // the store
            room(30, 40, 90, 43, 45, 103);
            room(17, 40, 104, 18, 42, 106);                                                          // the room that was his
            room(12, 40, 89, 25, 44, 103);
            room(3, 40, 107, 7, 45, 112);
            run(false, 106, 62, 3, 7, 40, 18, 6);                                                    // down the west side
            room(3, 18, 57, 7, 23, 61);
            run(true, 8, 43, 57, 61, 18, 10, 6);                                                     // and in
            room(44, 10, 44, 75, 55, 75);                                                            // the cage hall
        }

        // ---------------------------------------------------------------- the rooms

        /** Scraps of paper, and how they lie. */
        private void litter(int x0, int y, int z0, int x1, int z1, int one) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (r.nextInt(one) == 0 && air(x, y, z) && !air(x, y - 1, z)) put(x, y, z, LatticeBlocks.PAPER.defaultBlockState());
        }

        /** Something heavy went this way, more than once. */
        private void drag() {
            for (int[] q : rooms) {
                boolean x = q[0] == q[3], z = q[2] == q[5];
                if (!x && !z) continue;
                int mid = x ? (q[2] + q[5]) / 2 : (q[0] + q[3]) / 2;
                if (q[1] >= 58 && q[2] >= 38 && q[2] < 67 && x) continue;                              // (not up to the feeding room)
                if (z && q[0] == 58) continue;
                for (int s = 0; s < 2; s++) {
                    int px = x ? q[0] : mid + s, pz = x ? mid + s : q[2];
                    if (r.nextInt(5) != 0 && air(px, q[1], pz)) put(px, q[1] - 1, pz, DRAG);
                }
            }
            for (int z = 14; z <= 66; z++) for (int s = 0; s < 2; s++) if (r.nextInt(5) != 0) put(100 + s, 57, z, DRAG);
            for (int x = 44; x <= 53; x++) for (int s = 0; s < 2; s++) if (r.nextInt(5) != 0) put(x, 9, 59 + s, DRAG);
        }

        private void drop() {
            box(17, 76, 6, 20, 92, 9, AIR);
            for (int x = 10; x <= 31; x++) for (int z = 0; z <= 21; z++) for (int y = H; y < H + M; y++) put(x, y, z, AIR);
            box(15, 70, 4, 22, 70, 11, DARK);
            box(16, 71, 5, 21, 71, 10, PALE);
            box(17, 72, 6, 20, 72, 9, DARK);
            box(18, 73, 7, 19, 73, 8, PALE);
            for (int i = 0; i < 9; i++) put(12 + r.nextInt(14), 70, 12 + r.nextInt(6), PALE);           // and what has rolled off it
            litter(12, 70, 4, 25, 17, 14);
            late(24, 70, 16, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            late(25, 70, 15, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        }

        /** Other cages: x, z, how wide, how deep, how high. All of them open. */
        private void row() {
            int y = 58;
            int[][] all = {{88, 12, 10, 10, 9}, {104, 11, 3, 3, 3}, {109, 11, 5, 5, 4}, {104, 17, 10, 13, 12}, {88, 24, 5, 5, 6}, {94, 24, 4, 4, 2}, {88, 31, 7, 5, 4}, {104, 32, 7, 7, 5}, {112, 32, 2, 2, 2},
                    {112, 36, 2, 2, 3}, {104, 41, 10, 5, 3}, {88, 46, 9, 9, 13}, {104, 48, 4, 4, 9}, {109, 48, 5, 5, 5}, {88, 57, 4, 9, 3}, {93, 57, 4, 4, 4}, {93, 62, 4, 4, 2}, {104, 54, 10, 12, 7}};
            for (int[] q : all) {
                int x0 = q[0], z0 = q[1], x1 = x0 + q[2] - 1, z1 = z0 + q[3] - 1;
                boolean west = x0 < 100;
                int dx = west ? x1 : x0, dz = (z0 + z1) / 2, high = Math.min(3, q[4] - 1);
                for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int h = 0; h < q[4]; h++) {
                    boolean side = x == x0 || x == x1 || z == z0 || z == z1, top = h == q[4] - 1;
                    if (!side && !top || x == dx && Math.abs(z - dz) < (q[3] > 6 ? 2 : 1) && h < high) continue;
                    late(x, y + h, z, BARS);
                }
                if (q[2] >= 7 && r.nextBoolean()) for (int i = 0; i < 6; i++) put(x0 + 1 + r.nextInt(q[2] - 2), y - 1, z0 + 1 + r.nextInt(q[3] - 2), PALE);
                if (q[2] >= 5 && r.nextInt(3) == 0) put(x0 + 1, y, z0 + 1, bowls(1));
            }
            litter(98, 58, 10, 103, 66, 40);
        }

        private BlockState bowls(int n) { return LatticeBlocks.BOWLS.defaultBlockState().setValue(LatticeBlocks.BowlsBlock.BOWLS, n); }

        /** Over the cage: the shaft his food went down, and all the bowls. */
        private void feeding() {
            box(58, 56, 58, 60, 59, 60, AIR);
            for (int x = 57; x <= 61; x++) for (int z = 57; z <= 61; z++) if (x == 57 || x == 61 || z == 57 || z == 61) put(x, 60, z, LatticeBlocks.GRAY_SHADE.defaultBlockState());
            box(58, 68, 58, 60, H - 1, 60, AIR);                                                          // it goes on up; there's a lid on it
            box(58, H - 2, 58, 60, H - 1, 60, GRAY);
            for (int x = 52; x <= 67; x++) for (int z = 52; z <= 67; z++) {                               // the heap, in the far corner
                double d = Math.hypot(x - 67, z - 67);
                int h = (int) Math.round(4.6 - d * .55 + r.nextDouble() * .8);
                for (int y = 60; y < 60 + h; y++) put(x, y, z, bowls(3));
                if (h <= 0 && d < 13 && r.nextInt(4) == 0) put(x, 60, z, bowls(1 + r.nextInt(3)));
            }
            table(53, 60, 55, 53, 58);
            put(53, 60, 60, Blocks.CAULDRON.defaultBlockState());
            put(53, 60, 62, Blocks.CAULDRON.defaultBlockState());
            litter(52, 60, 52, 67, 67, 40);
        }

        private void table(int x0, int y, int z0, int x1, int z1) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                boolean leg = (x == x0 || x == x1) && (z == z0 || z == z1);
                if (leg) late(x, y, z, Blocks.DIORITE_WALL.defaultBlockState());
                put(x, y + 1, z, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM));
            }
        }

        /** One chair, a slit, and a floor somebody has worn pale. */
        private void watching() {
            for (int i = 0; i < 4; i++) box(54, 34 - i, 79 - i, 65, 36, 79 - i, AIR);                       // cut down and away, so that you see the cage from the chair's side of it
            for (int x = 50; x <= 69; x++) for (int z = 80; z <= 92; z++) {
                double d = Math.hypot((x - 59.5) * .55, z - 81);
                if (d < 2.4 + r.nextDouble() * 1.6) put(x, 33, z, d < 1.7 ? WHITE : PALE);
            }
            put(59, 34, 83, turned("home_folding_chair", Direction.NORTH));
        }

        /** Who he was. */
        private void his() {
            for (int x = 12; x <= 25; x++) for (int z = 89; z <= 103; z++) put(x, 39, z, named("lh_wood_dark"));
            bed(13, 40, 91);
            tall("of_coat_stand", 24, 40, 90, Direction.SOUTH);
            put(16, 40, 90, turned("po_shoes", Direction.SOUTH));
            put(19, 40, 89, LatticeBlocks.MIRROR.defaultBlockState());                                     // its back to the room
            table(22, 40, 97, 25, 98);
            put(23, 40, 96, turned("home_dining_chair", Direction.SOUTH));
            put(23, 42, 97, LatticeBlocks.PAPER.defaultBlockState());
            for (int x = 15; x <= 21; x++) for (int z = 93; z <= 98; z++) if (r.nextInt(12) != 0) put(x, 40, z, Blocks.CARPET.pick(DyeColor.BROWN).defaultBlockState());
            late(12, 40, 100, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
        }

        private void bed(int x, int y, int z) {
            BlockState s = Blocks.BED.pick(DyeColor.GRAY).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            late(x, y, z + 1, s.setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
            late(x, y, z, s.setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        }

        private void store() {
            int[][] boxes = {{30, 91}, {30, 93}, {30, 96}, {31, 90}, {36, 90}, {43, 96}, {43, 99}, {30, 100}};
            for (int i = 0; i < boxes.length; i++) late(boxes[i][0], 40, boxes[i][1], i % 3 == 1 ? Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, boxes[i][0] == 30 ? Direction.EAST : boxes[i][0] == 43 ? Direction.WEST : Direction.SOUTH)
                    : Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
            late(SPECIAL_CHEST[0], SPECIAL_CHEST[1], SPECIAL_CHEST[2], Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
            for (int z = 93; z <= 100; z++) if (z % 4 != 0) for (int h = 0; h < 3; h++) put(36, 40 + h, z, h == 1 && r.nextBoolean() ? AIR : LatticeBlocks.SLAT.defaultBlockState());
            table(38, 40, 100, 40, 100);
            put(39, 41, 101, AIR);
            put(41, 40, 95, Blocks.BONE_BLOCK.defaultBlockState());
            put(42, 40, 95, Blocks.BONE_BLOCK.defaultBlockState());
            late(42, 41, 95, Blocks.SKELETON_SKULL.defaultBlockState());
            put(43, 45, 90, Blocks.COBWEB.defaultBlockState());
            put(30, 45, 103, Blocks.COBWEB.defaultBlockState());
            litter(30, 40, 90, 43, 103, 14);
        }

        private void hall() {
            box(CX + 7, 10, CZ, CX + 10, 55, CZ + 6, BLACK);                                               // the standing beam: the cage's fourth side
            for (int x = 44; x <= 75; x++) for (int z = 44; z <= 75; z++) if (c[at(x, 9, z)] != index(DRAG)) put(x, 9, z, (Math.floorDiv(x, 8) + Math.floorDiv(z, 8)) % 2 == 0 ? BLACK : DARK);
            for (int h = 0; h <= 5; h++) for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
                boolean shell = x == 0 || x == 6 || z == 0 || z == 6;
                int wx = CX + x, wy = CY + h, wz = CZ + z;
                if (h == 5) late(wx, wy, wz, BARS);
                else if (x == 6) put(wx, wy, wz, h >= 1 && h <= 2 && z >= 2 && z <= 4 ? LatticeBlocks.SCRATCHED.defaultBlockState().setValue(LatticeBlocks.ScratchedBlock.PART, (2 - h) * 3 + z - 2) : GRAY);
                else if (x == 0 && z == 3 && h < 2) late(wx, wy, wz, Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                        .setValue(DoorBlock.HALF, h == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
                else if (x == 0 && h <= 2 && z >= 2 && z <= 4) put(wx, wy, wz, GRAY);
                else if (shell) late(wx, wy, wz, BARS);
            }
            // the levers: on a post outside the door, and on one inside
            box(CX - 2, 10, CZ + 3, CX - 2, 11, CZ + 3, DRAG);
            box(CX + 1, 10, CZ + 4, CX + 1, 11, CZ + 4, DRAG);
            BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL);
            late(CX - 1, 11, CZ + 3, lever.setValue(LeverBlock.FACING, Direction.EAST));
            late(CX + 1, 11, CZ + 3, lever.setValue(LeverBlock.FACING, Direction.NORTH));
            box(CX + 3, 10, CZ + 4, CX + 5, 10, CZ + 5, Blocks.WOOL.pick(DyeColor.LIGHT_GRAY).defaultBlockState());
            put(CX + 3, 11, CZ + 4, Blocks.CARPET.pick(DyeColor.WHITE).defaultBlockState());
            put(CX + 5, 10, CZ + 1, bowls(2));
            put(CX + 4, 10, CZ + 1, bowls(1));
        }

        /** Three floors of low passages, off the way down the west side; one end of it looks out over the hall. */
        private void warren() {
            int nx = 6, nz = 4, x0 = 11, z0 = 66;
            boolean[] seen = new boolean[nx * nz * 3];
            java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
            q.push(0);
            seen[0] = true;
            for (int i = 0; i < seen.length; i++) {
                int x = x0 + i % nx * 5, z = z0 + i / nx % nz * 5, y = 25 + i / (nx * nz) * 5;
                box(x, y, z, x + 2, y + 2, z + 2, AIR);
            }
            while (!q.isEmpty()) {
                int i = q.peek(), x = i % nx, z = i / nx % nz, f = i / (nx * nz);
                List<int[]> to = new ArrayList<>();
                int[][] ways = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
                for (int[] w : ways) {
                    int a = x + w[0], b = z + w[1], d = f + w[2];
                    if (a >= 0 && a < nx && b >= 0 && b < nz && d >= 0 && d < 3 && !seen[a + nx * (b + nz * d)] ) to.add(w);
                }
                if (to.isEmpty()) { q.pop(); continue; }
                int[] w = to.get(r.nextInt(to.size()));
                if (w[2] != 0 && r.nextInt(3) != 0) w = to.get(r.nextInt(to.size()));                      // (up and down less often than along)
                link(x0 + x * 5, 25 + f * 5, z0 + z * 5, w);
                int n = x + w[0] + nx * (z + w[1] + nz * (f + w[2]));
                seen[n] = true;
                q.push(n);
            }
            for (int i = 0; i < 16; i++) {                                                                  // and enough loops that it isn't one way only
                int x = r.nextInt(nx - 1), z = r.nextInt(nz - 1), f = r.nextInt(3);
                link(x0 + x * 5, 25 + f * 5, z0 + z * 5, r.nextBoolean() ? new int[]{1, 0, 0} : new int[]{0, 1, 0});
            }
            box(8, 25, 76, 10, 27, 78, AIR);                                                                // the way in, from the west side
            box(39, 30, 67, 43, 31, 67, AIR);                                                                // and the one that looks out
            litter(x0, 25, z0, x0 + 29, z0 + 19, 25);
            litter(x0, 35, z0, x0 + 29, z0 + 19, 25);
            put(x0 + 26, 35, z0 + 16, bowls(1));
        }

        private void link(int x, int y, int z, int[] w) {
            if (w[0] != 0) { int a = w[0] > 0 ? x + 3 : x - 2; box(a, y, z, a + 1, y + 2, z + 2, AIR); }
            else if (w[1] != 0) { int a = w[1] > 0 ? z + 3 : z - 2; box(x + 1, y, a, x + 2, y + 2, a + 1, AIR); }                        // (the ladders stand in the corner this leaves)
            else {
                int b = w[2] > 0 ? y : y - 5;
                for (int h = 0; h < 5; h++) put(x, b + h, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
            }
        }

        private void gap(int[] g) {
            int f = -1;
            for (int y = H - 1; y > 0 && f < 0; y--) if (air(g[0], y, g[1]) && !air(g[0], y - 1, g[1]) && y < 74) f = y;
            box(g[0], -M, g[1], g[2], f, g[3], AIR);
        }

        // ---------------------------------------------------------------- other levels' things

        private static BlockState named(String id) { return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id)).defaultBlockState(); }

        private static BlockState turned(String id, Direction d) {
            BlockState s = named(id);
            return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, d) : s;
        }

        /** Something in two or three parts, one above another. */
        private void tall(String id, int x, int y, int z, Direction d) {
            BlockState s = turned(id, d);
            for (Property<?> p : s.getProperties()) if (p.getName().equals("part") && p instanceof net.minecraft.world.level.block.state.properties.IntegerProperty i) {
                for (int v : i.getPossibleValues()) put(x, y + v, z, s.setValue(i, v));
                return;
            }
            put(x, y, z, s);
        }
    }
}
