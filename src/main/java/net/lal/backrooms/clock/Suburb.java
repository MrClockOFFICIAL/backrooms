package net.lal.backrooms.clock;

import java.util.Map;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;

/**
 * The Clockwork Suburbs' town, built one 64 x 64 cell at a time round whoever is in the Clock Dimension (Beta 1.1, stage 2).
 * Roads and sidewalks run on the cell edges; inside a cell there is a town centre (the middle cells), a park, a block of four
 * suburban lots (two-storey, flat-roof, or a terrace; some with garages, trees, pools), or a gated estate. About 23 cells out (1500
 * blocks) the town stops. Everything is deterministic from the world seed. Vanilla blocks for now; the photo-style blocks come later.
 */
public final class Suburb {
    private Suburb() {}

    public static final int CELL = 64, GROUND = 63, RADIUS = 23;
    private static final Block[] WALLS = {ClockBlocks.STUCCO, ClockBlocks.SIDING, Blocks.SMOOTH_SANDSTONE, ClockBlocks.BRICK, ClockBlocks.STUCCO, ClockBlocks.SIDING, ClockBlocks.BRICK};
    private static final Block[] ROOFS = {Blocks.DEEPSLATE_TILES, Blocks.BLACKSTONE, Blocks.STONE_BRICKS, Blocks.COBBLED_DEEPSLATE};

    public static int cellOf(double v) {
        return Math.floorDiv((int) Math.floor(v), CELL);
    }

    /** 0 centre, 1 park, 2 houses, 3 estate, 4 base, 5 outside the town, 6 a cul-de-sac of small houses round a turning circle. */
    public static int kind(long seed, int i, int j) {
        int d = Math.max(Math.abs(i), Math.abs(j));
        if (d > RADIUS) return 5;
        if (d <= 1) return 0;
        Random r = new Random(seed * 31 + i * 7919L + j * 104729L);
        int roll = r.nextInt(100);
        if (d >= 4 && roll < 6) return 3;
        if (d >= 6 && roll < 12) return 4;
        if (roll < 22) return 1;
        if (d >= 3 && roll < 34) return 6;
        return 2;
    }

    public static void ensure(ServerLevel L, ServerPlayer p, int radius) {
        SuburbData data = SuburbData.get(L);
        int ci = cellOf(p.getX()), cj = cellOf(p.getZ());
        int bi = 0, bj = 0;
        double best = Double.MAX_VALUE;
        for (int i = ci - radius; i <= ci + radius; i++)
            for (int j = cj - radius; j <= cj + radius; j++) {
                if (data.has(i, j)) continue;
                double dx = (i + 0.5) * CELL - p.getX(), dz = (j + 0.5) * CELL - p.getZ(), d = dx * dx + dz * dz;
                if (d < best) { best = d; bi = i; bj = j; }
            }
        if (best == Double.MAX_VALUE) return;
        build(L, bi, bj);
        data.add(bi, bj);
    }

    // ------------------------------------------------------------------ a cell

    /** A square patch of the world that can be turned to face any way. */
    private static final class Pad {
        final ServerLevel L;
        final int x0, z0, size, face;

        Pad(ServerLevel L, int x0, int z0, int size, int face) {
            this.L = L; this.x0 = x0; this.z0 = z0; this.size = size; this.face = face;
        }

        BlockPos pos(int lx, int y, int lz) {
            int s = size - 1;
            return switch (face) {
                case 1 -> new BlockPos(x0 + s - lz, y + GROUND, z0 + lx);
                case 2 -> new BlockPos(x0 + s - lx, y + GROUND, z0 + s - lz);
                case 3 -> new BlockPos(x0 + lz, y + GROUND, z0 + s - lx);
                default -> new BlockPos(x0 + lx, y + GROUND, z0 + lz);
            };
        }

        Rotation rot() {
            return switch (face) { case 1 -> Rotation.CLOCKWISE_90; case 2 -> Rotation.CLOCKWISE_180; case 3 -> Rotation.COUNTERCLOCKWISE_90; default -> Rotation.NONE; };
        }

        void set(int lx, int y, int lz, BlockState s) {
            L.setBlock(pos(lx, y, lz), s.rotate(rot()), 2);
        }

        void set(int lx, int y, int lz, Block b) {
            set(lx, y, lz, b.defaultBlockState());
        }

        void box(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
            for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) set(x, y, z, b);
        }

        /** Walls only: the outline of a rectangle at each height. */
        void shell(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
            for (int y = y1; y <= y2; y++) {
                for (int x = x1; x <= x2; x++) { set(x, y, z1, b); set(x, y, z2, b); }
                for (int z = z1; z <= z2; z++) { set(x1, y, z, b); set(x2, y, z, b); }
            }
        }

        /** Solid blocks round a one-wide door at (lx, lz): a post each side and a lintel, so no gap is left beside or above it. */
        void frame(int lx, int lz) {
            for (int y = 1; y <= 3; y++) { set(lx - 1, y, lz, Blocks.STONE_BRICKS); set(lx + 1, y, lz, Blocks.STONE_BRICKS); }
            set(lx, 3, lz, Blocks.STONE_BRICKS);
        }

        /**
         * A doorway the clock guys (0.9 wide, 2.3 tall) can walk through: a double door two blocks wide, with a free block above it
         * (three high), a post each side and a lintel over it. Needs the wall to be at least four high.
         */
        void doorway(int lx, int lz) {
            for (int dx = 0; dx <= 1; dx++) for (int y = 1; y <= 3; y++) set(lx + dx, y, lz, Blocks.AIR);
            for (int y = 1; y <= 4; y++) { set(lx - 1, y, lz, Blocks.STONE_BRICKS); set(lx + 2, y, lz, Blocks.STONE_BRICKS); }
            set(lx, 4, lz, Blocks.STONE_BRICKS); set(lx + 1, 4, lz, Blocks.STONE_BRICKS);
            for (int dx = 0; dx <= 1; dx++) {
                BlockState d = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, dx == 0 ? net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT : net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT);
                set(lx + dx, 1, lz, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
                set(lx + dx, 2, lz, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            }
        }

        void door(int lx, int y, int lz, Block door, Direction local) {
            BlockState d = door.defaultBlockState().setValue(DoorBlock.FACING, local);
            set(lx, y, lz, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            set(lx, y + 1, lz, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    public static void build(ServerLevel L, int ci, int cj) {
        long seed = L.getSeed();
        int x0 = ci * CELL, z0 = cj * CELL, kind = kind(seed, ci, cj);
        for (int cx = 0; cx < CELL; cx += 16) for (int cz = 0; cz < CELL; cz += 16) L.getChunk((x0 + cx) >> 4, (z0 + cz) >> 4);
        Random r = new Random(seed ^ (ci * 341873128712L + cj * 132897987541L));
        // the ground: road at the edges, then sidewalk, then lawn (or paving in the centre)
        for (int lx = 0; lx < CELL; lx++)
            for (int lz = 0; lz < CELL; lz++) {
                int b = Math.min(Math.min(lx, CELL - 1 - lx), Math.min(lz, CELL - 1 - lz));
                BlockState top;
                if (kind == 5) top = ClockBlocks.SUBURB_GRASS.defaultBlockState();
                else if (b <= 2) top = (b == 0 && ((lx + lz) / 3) % 2 == 0 && (lx == 0 || lz == 0 || lx == CELL - 1 || lz == CELL - 1)) ? ClockBlocks.ROAD_LINE.defaultBlockState() : ClockBlocks.ASPHALT.defaultBlockState();
                else if (b <= 4) top = ClockBlocks.SIDEWALK.defaultBlockState();
                else top = kind == 0 ? Blocks.CONCRETE.pick(DyeColor.GRAY).defaultBlockState() : ClockBlocks.SUBURB_GRASS.defaultBlockState();
                L.setBlock(new BlockPos(x0 + lx, GROUND, z0 + lz), top, 2);
                for (int y = GROUND + 1; y < GROUND + 26; y++) if (!L.getBlockState(new BlockPos(x0 + lx, y, z0 + lz)).isAir()) L.setBlock(new BlockPos(x0 + lx, y, z0 + lz), Blocks.AIR.defaultBlockState(), 2);
            }
        if (kind == 5) return;
        streetlights(L, x0, z0, r);
        Tunnels.build(L, x0, z0, seed);
        switch (kind) {
            case 0 -> centre(L, x0, z0, r, ci, cj);
            case 1 -> park(L, x0, z0, r);
            case 3 -> { estate(L, x0, z0, r); Secret.estate(L, x0, z0); }
            case 4 -> { base(L, x0, z0, r); Secret.base(L, x0, z0); }
            case 6 -> culdesac(L, x0, z0, r);
            default -> {
                for (int a = 0; a < 2; a++)
                    for (int b = 0; b < 2; b++) lot(new Pad(L, x0 + 5 + a * 27, z0 + 5 + b * 27, 27, b == 0 ? (a == 0 ? 0 : 0) : 2), r, false);
            }
        }
        ClockPapers.scatter(L, x0, z0, new Random(seed ^ 0x70A9E5L ^ (ci * 31L + cj)));
    }

    /** Records a place residents can be sent to (the block in front of a door, at standing height). */
    private static void point(Pad p, String kind, int lx, int lz) {
        SuburbData.get(p.L).addPoint(kind, p.pos(lx, 1, lz));
    }

    private static void streetlights(ServerLevel L, int x0, int z0, Random r) {
        for (int k = 8; k < CELL - 8; k += 16) {
            lamp(L, x0 + k, z0 + 5);
            lamp(L, x0 + k + 8, z0 + CELL - 6);
            lamp(L, x0 + 5, z0 + k + 8);
            lamp(L, x0 + CELL - 6, z0 + k);
        }
    }

    private static void lamp(ServerLevel L, int x, int z) {
        for (int y = 1; y <= 6; y++) L.setBlock(new BlockPos(x, GROUND + y, z), ClockBlocks.LAMP_POLE.defaultBlockState(), 2);
        L.setBlock(new BlockPos(x, GROUND + 7, z), ClockBlocks.STREET_LAMP.defaultBlockState(), 2);
    }


    // ------------------------------------------------------------------ the cul-de-sac

    /** A cul-de-sac cell: a stub road from the north edge into a round turning circle (a lawn island and a tree in the middle), seven small houses round it. */
    private static void culdesac(ServerLevel L, int x0, int z0, Random r) {
        final int C = 32;
        for (int lx = 5; lx < CELL - 5; lx++)
            for (int lz = 5; lz < CELL - 5; lz++) {
                double d = Math.sqrt((lx - C + 0.5) * (lx - C + 0.5) + (lz - C + 0.5) * (lz - C + 0.5));
                BlockState s = null;
                if (d < 9) s = ClockBlocks.SUBURB_GRASS.defaultBlockState();
                else if (d < 15) s = ClockBlocks.ASPHALT.defaultBlockState();
                else if (d < 17) s = ClockBlocks.SIDEWALK.defaultBlockState();
                if (lx >= 29 && lx <= 34 && lz < C - 14) s = (lx == 29 || lx == 34) ? ClockBlocks.SIDEWALK.defaultBlockState() : ClockBlocks.ASPHALT.defaultBlockState();    // the stub road
                if (s != null) L.setBlock(new BlockPos(x0 + lx, GROUND, z0 + lz), s, 2);
            }
        Pad island = new Pad(L, x0 + C - 4, z0 + C - 4, 9, 0);
        tree(island, 4, 4);
        island.set(1, 1, 1, Blocks.FLOWERING_AZALEA);
        island.set(7, 1, 7, Blocks.FLOWERING_AZALEA);
        for (int k = 0; k < 8; k++) {
            if (k == 6) continue;                                                       // the stub road comes in from the north
            double a = k * Math.PI / 4;
            int hx = (int) Math.round(C + Math.cos(a) * 23), hz = (int) Math.round(C + Math.sin(a) * 23);
            int dx = hx - C, dz = hz - C;
            int face = Math.abs(dz) >= Math.abs(dx) ? (dz > 0 ? 0 : 2) : (dx > 0 ? 3 : 1);     // the front looks at the circle
            smallHouse(new Pad(L, x0 + hx - 6, z0 + hz - 6, 13, face), r);
        }
    }

    /** A 13 x 13 pad: a small house with its door on the low-z side, a lawn in front, a full-glass window each side, a flat roof. */
    private static void smallHouse(Pad p, Random r) {
        Block wall = WALLS[r.nextInt(WALLS.length)];
        p.box(5, 0, 0, 8, 0, 2, ClockBlocks.SIDEWALK);                                  // the path
        p.box(1, 0, 2, 11, 0, 11, Blocks.SMOOTH_STONE);
        p.shell(1, 1, 2, 11, 4, 11, wall);
        p.box(2, 0, 3, 10, 0, 10, Blocks.OAK_PLANKS);                              // the floor is level with the path: you walk straight in
        p.box(1, 5, 2, 11, 5, 11, Blocks.SMOOTH_STONE_SLAB);
        p.shell(1, 6, 2, 11, 6, 11, Blocks.STONE_BRICK_WALL);
        p.box(3, 2, 2, 4, 3, 2, Blocks.GLASS); p.box(8, 2, 2, 9, 3, 2, Blocks.GLASS);       // front windows, full glass
        p.box(1, 2, 5, 1, 3, 6, Blocks.GLASS); p.box(11, 2, 5, 11, 3, 6, Blocks.GLASS);
        p.box(5, 2, 11, 6, 3, 11, Blocks.GLASS);
        p.doorway(6, 2);
        p.set(8, 3, 1, Blocks.LANTERN);
        p.box(8, 1, 9, 10, 1, 10, Blocks.WOOL.pick(DyeColor.RED));                      // a bed
        p.set(2, 1, 9, Blocks.CRAFTING_TABLE); p.set(2, 1, 8, Blocks.CHEST); p.set(3, 1, 9, Blocks.BOOKSHELF);
        p.box(4, 1, 5, 6, 1, 6, Blocks.CARPET.pick(DyeColor.LIGHT_GRAY));
        point(p, "home", 6, 5);
        BlockPos c1 = p.pos(2, 1, 3), c2 = p.pos(10, 5, 10);                             // the house's walls, for break-in checks
        SuburbData.get(p.L).addPoint("hbox:" + Math.max(c1.getX(), c2.getX()) + ":" + Math.max(c1.getY(), c2.getY()) + ":" + Math.max(c1.getZ(), c2.getZ()),
                new BlockPos(Math.min(c1.getX(), c2.getX()), Math.min(c1.getY(), c2.getY()), Math.min(c1.getZ(), c2.getZ())));
        tree(p, 1 + r.nextInt(2) * 10, 0);
    }

    // ------------------------------------------------------------------ lots and houses

    /** A 27 x 27 lot facing the road on its low-z side: lawn, driveway, a house, trees, sometimes a pool. */
    private static void lot(Pad p, Random r, boolean luxury) {
        int style = r.nextInt(3);
        Block wall = WALLS[r.nextInt(WALLS.length)], roof = ROOFS[r.nextInt(ROOFS.length)];
        int hx1 = 7, hx2 = luxury ? 22 : 19, hz1 = 8, hz2 = luxury ? 22 : 19;
        // driveway and front path
        p.box(1, 0, 0, 4, 0, 10, Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY));
        p.box(12, 0, 0, 14, 0, 7, Blocks.STONE_BRICKS);
        // house
        p.box(hx1, 0, hz1, hx2, 0, hz2, Blocks.SMOOTH_STONE);
        int floors = style == 1 ? 2 : (style == 2 ? 1 : 2);
        int top = floors * 4 + (floors - 1), mx = (hx1 + hx2) / 2;
        p.shell(hx1, 1, hz1, hx2, top, hz2, wall);
        p.shell(hx1, 1, hz1, hx2, 1, hz2, Blocks.STONE_BRICKS);                 // a stone base course
        for (int f = 0; f < floors; f++) {
            int y = f == 0 ? 0 : 1 + f * 4;                                   // the ground floor is level with the path outside
            int wy = Math.max(y, 1);
            for (int x = hx1 + 2; x < hx2 - 1; x += 3) { p.box(x, wy + 1, hz1, x + 1, wy + 2, hz1, Blocks.GLASS); p.box(x, wy + 1, hz2, x + 1, wy + 2, hz2, Blocks.GLASS); }
            for (int z = hz1 + 2; z < hz2 - 1; z += 3) { p.box(hx1, wy + 1, z, hx1, wy + 2, z + 1, Blocks.GLASS); p.box(hx2, wy + 1, z, hx2, wy + 2, z + 1, Blocks.GLASS); }
            if (f > 0) p.box(hx1 + 1, y - 1, hz1 + 1, hx2 - 1, y - 1, hz2 - 1, Blocks.SPRUCE_PLANKS);
            p.box(hx1 + 1, y, hz1 + 1, hx2 - 1, y, hz2 - 1, f == 0 ? Blocks.OAK_PLANKS : Blocks.SPRUCE_PLANKS);
            // inner walls: a hall and rooms
            int mz = (hz1 + hz2) / 2;
            p.box(mx, y + 1, hz1 + 1, mx, y + 3, hz2 - 1, Blocks.CONCRETE.pick(DyeColor.WHITE));
            p.box(hx1 + 1, y + 1, mz, mx, y + 3, mz, Blocks.CONCRETE.pick(DyeColor.WHITE));
            for (int h = 1; h <= 3; h++) {                                                   // doorways, three high: the residents are 2.3 tall
                p.set(mx, y + h, hz1 + 3, Blocks.AIR); p.set(mx, y + h, hz2 - 3, Blocks.AIR); p.set(hx1 + 3, y + h, mz, Blocks.AIR);
            }
            if (f == 0) for (int k = 1; k <= 2; k++) for (int h = 1; h <= 3; h++) p.set(mx, y + h, hz1 + k, Blocks.AIR);   // an entrance hall: the hall wall must not stand right behind the front door
            furnish(p, r, f, hx1, hx2, hz1, hz2, mx, mz, y);
        }
        p.box(hx1 + 1, top, hz1 + 1, hx2 - 1, top, hz2 - 1, Blocks.SMOOTH_STONE);
        // front door, with a lamp
        p.doorway(13, hz1);
        p.set(15, 3, hz1 - 1, Blocks.LANTERN);
        point(p, "home", 13, hz1 + 3);
        { BlockPos c1 = p.pos(hx1 + 1, 1, hz1 + 1), c2 = p.pos(hx2 - 1, top, hz2 - 1);           // the house's walls, for break-in checks
          SuburbData.get(p.L).addPoint("hbox:" + Math.max(c1.getX(), c2.getX()) + ":" + Math.max(c1.getY(), c2.getY()) + ":" + Math.max(c1.getZ(), c2.getZ()),
              new BlockPos(Math.min(c1.getX(), c2.getX()), Math.min(c1.getY(), c2.getY()), Math.min(c1.getZ(), c2.getZ()))); }
        if (floors == 2) {                                                                // a stair to the upper floor in the hall: five steps, level at both ends
            for (int k = 0; k < 5; k++) {
                int z = hz1 + 2 + k;
                for (int y = 2 + k; y <= top - 1; y++) p.set(mx - 1, y, z, Blocks.AIR);
                p.set(mx - 1, 1 + k, z, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            }
        }
        // roof
        if (style == 0) {
            int w = hx2 - hx1;
            for (int k = 0; k <= w / 2 + 1; k++) {
                int y = top + 1 + k;
                for (int z = hz1 - 1; z <= hz2 + 1; z++) {
                    p.set(hx1 - 1 + k, y, z, roof.equals(Blocks.DEEPSLATE_TILES) ? Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST) : Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                    p.set(hx2 + 1 - k, y, z, roof.equals(Blocks.DEEPSLATE_TILES) ? Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST) : Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
                }
            }
        } else {
            p.box(hx1 - 1, top + 1, hz1 - 1, hx2 + 1, top + 1, hz2 + 1, Blocks.SMOOTH_STONE_SLAB);   // a flat roof with an overhang
            p.shell(hx1 - 1, top + 2, hz1 - 1, hx2 + 1, top + 2, hz2 + 1, Blocks.STONE_BRICK_WALL);
        }
        if (style == 1) p.box(hx1 + 1, 1, hz1 - 2, hx1 + 5, 4, hz1 - 1, Blocks.SPRUCE_PLANKS);         // a timber-clad porch block
        // garage on the driveway side
        p.box(hx1 - 5, 0, hz1, hx1 - 1, 0, hz1 + 7, Blocks.SMOOTH_STONE);
        p.shell(hx1 - 5, 1, hz1, hx1 - 1, 4, hz1 + 7, wall);
        p.box(hx1 - 4, 1, hz1, hx1 - 2, 3, hz1, Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY));    // the garage door: solid panels, no gaps
        p.box(hx1 - 5, 5, hz1, hx1 - 1, 5, hz1 + 7, Blocks.SMOOTH_STONE_SLAB);
        p.box(hx1 - 4, 1, hz1 + 1, hx1 - 2, 1, hz1 + 6, Blocks.CONCRETE.pick(DyeColor.GRAY));
        // a car in it
        p.box(hx1 - 4, 1, hz1 + 2, hx1 - 2, 1, hz1 + 5, r.nextBoolean() ? Blocks.CONCRETE.pick(DyeColor.WHITE) : Blocks.CONCRETE.pick(DyeColor.BLUE));
        p.box(hx1 - 4, 2, hz1 + 3, hx1 - 2, 2, hz1 + 4, Blocks.GLASS);
        // yard: trees, a hedge, and now and then a pool at the back
        for (int k = 0; k < 3; k++) tree(p, 2 + r.nextInt(23), 1 + r.nextInt(6));
        if (hz2 + 3 < 25 || luxury) {
            if (r.nextInt(3) == 0 || luxury) {
                int px = 4 + r.nextInt(8), pz = Math.min(hz2 + 2, 22);
                if (pz + 3 < 26) { p.box(px, -2, pz, px + 8, 0, pz + 3, Blocks.AIR); p.box(px, -3, pz, px + 8, -3, pz + 3, Blocks.CONCRETE.pick(DyeColor.LIGHT_BLUE)); p.box(px, -2, pz, px + 8, -1, pz + 3, Blocks.WATER); p.box(px, 0, pz, px + 8, 0, pz + 3, Blocks.WATER); p.shell(px - 1, 0, pz - 1, px + 9, 0, pz + 4, Blocks.QUARTZ_SLAB); }
            }
        }
        for (int x = 0; x < 27; x++) p.set(x, 1, 26, Blocks.OAK_FENCE);                      // the back fence
    }

    private static void tree(Pad p, int lx, int lz) {
        for (int y = 1; y <= 4; y++) p.set(lx, y, lz, Blocks.OAK_LOG);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 4; dy <= 6; dy++) {
            if (Math.abs(dx) + Math.abs(dz) + (dy - 4) > 3) continue;
            if (dx == 0 && dz == 0 && dy < 6) continue;
            p.set(lx + dx, dy + 1, lz + dz, ClockBlocks.SUBURB_FOLIAGE);
        }
    }

    private static void furnish(Pad p, Random r, int floor, int x1, int x2, int z1, int z2, int mx, int mz, int y) {
        int fy = y + 1;
        if (floor == 0) {
            p.box(x1 + 1, fy, z2 - 2, x1 + 3, fy, z2 - 1, Blocks.WOOL.pick(DyeColor.WHITE));                                    // a sofa
            p.set(x1 + 2, fy, z2 - 4, Blocks.OAK_PRESSURE_PLATE);
            p.set(x1 + 1, fy, z1 + 5, Blocks.CRAFTING_TABLE); p.set(x1 + 1, fy, z1 + 6, Blocks.FURNACE); p.set(x1 + 1, fy, z1 + 7, Blocks.BARREL);
            p.set(x2 - 1, fy, z1 + 1, Blocks.BOOKSHELF); p.set(x2 - 1, fy + 1, z1 + 1, Blocks.BOOKSHELF);       // a study
            p.set(x2 - 2, fy, z1 + 1, Blocks.LECTERN); p.set(x2 - 3, fy, z2 - 2, Blocks.CHEST);
            p.set(x2 - 2, fy, z2 - 2, Blocks.OAK_FENCE); p.set(x2 - 2, fy + 1, z2 - 2, Blocks.OAK_PRESSURE_PLATE);
            p.set(x1 + 3, fy + 2, z2 - 3, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, false));
        } else {
            p.set(x1 + 1, fy, z1 + 1, Blocks.BED.pick(DyeColor.RED).defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD).setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.SOUTH));
            p.set(x1 + 1, fy, z1 + 2, Blocks.BED.pick(DyeColor.RED).defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT).setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.SOUTH));
            p.set(x2 - 1, fy, z2 - 1, Blocks.CHEST); p.set(x2 - 1, fy, z1 + 1, Blocks.BOOKSHELF);
            p.set(x1 + 1, fy, z2 - 1, Blocks.CAULDRON); p.set(x1 + 2, fy, z2 - 1, Blocks.QUARTZ_BLOCK);
        }
    }

    // ------------------------------------------------------------------ the other kinds of cell

    private static void centre(ServerLevel L, int x0, int z0, Random r, int ci, int cj) {
        for (int a = 0; a < 2; a++)
            for (int b = 0; b < 2; b++) {
                Pad p = new Pad(L, x0 + 6 + a * 26, z0 + 6 + b * 26, 26, 0);
                String civic = a == 0 && b == 0 ? CIVIC.get(ci + "," + cj) : null;
                if (ci == 0 && cj == 0 && a == 0 && b == 0) police(p);
                else if (civic != null) civic(p, civic);
                else shop(p, r);
            }
    }

    private static final Map<String, String> CIVIC = Map.of("1,0", "hospital", "-1,0", "school", "0,1", "firestation", "0,-1", "postoffice", "1,1", "library", "-1,-1", "townhall");

    /** Civic buildings of the town centre: hospital, school, fire station, post office, library, town hall. Each has a door, a sign colour and an interior to work in. */
    private static void civic(Pad p, String kind) {
        DyeColor c = switch (kind) { case "hospital" -> DyeColor.WHITE; case "school" -> DyeColor.YELLOW; case "firestation" -> DyeColor.RED;
            case "postoffice" -> DyeColor.LIGHT_BLUE; case "library" -> DyeColor.BROWN; default -> DyeColor.LIGHT_GRAY; };
        int h = 8;
        p.box(1, 0, 1, 24, 0, 24, Blocks.SMOOTH_STONE);
        p.shell(1, 1, 1, 24, h, 24, Blocks.CONCRETE.pick(c));
        p.box(1, h + 1, 1, 24, h + 1, 24, Blocks.SMOOTH_STONE_SLAB);
        for (int x = 3; x < 24; x += 3) for (int y = 3; y < h; y += 4) { p.box(x, y, 1, x + 1, y + 1, 1, Blocks.GLASS); p.box(x, y, 24, x + 1, y + 1, 24, Blocks.GLASS); }
        p.doorway(12, 1);
        p.box(10, 4, 0, 14, 4, 0, Blocks.CONCRETE.pick(DyeColor.BLACK));                           // a sign band over the door
        for (int x = 4; x < 22; x += 4) p.box(x, 1, 3, x, 3, 3, Blocks.POLISHED_ANDESITE);        // columns in the entrance hall
        switch (kind) {
            case "hospital" -> {
                p.box(3, 1, 6, 22, 1, 6, Blocks.SMOOTH_STONE_SLAB);                                 // the reception desk
                p.box(3, 1, 5, 22, 3, 5, Blocks.AIR); p.box(2, 1, 12, 23, 4, 12, Blocks.CONCRETE.pick(DyeColor.WHITE)); p.box(11, 1, 12, 13, 3, 12, Blocks.AIR);
                for (int k = 0; k < 8; k++) { p.set(3 + k * 3, 1, 16, Blocks.WOOL.pick(DyeColor.RED)); p.set(4 + k * 3, 1, 16, Blocks.WOOL.pick(DyeColor.WHITE)); p.set(3 + k * 3, 1, 22, Blocks.WOOL.pick(DyeColor.RED)); }   // beds
                p.box(2, 1, 2, 2, 1, 2, Blocks.AIR);
            }
            case "school" -> {
                for (int k = 0; k < 3; k++) { p.box(3 + k * 7, 1, 6, 8 + k * 7, 3, 6, Blocks.CONCRETE.pick(DyeColor.WHITE)); p.box(5 + k * 7, 1, 6, 6 + k * 7, 2, 6, Blocks.AIR); }
                for (int x = 4; x < 22; x += 4) for (int z = 10; z < 22; z += 3) { p.set(x, 1, z, Blocks.OAK_PRESSURE_PLATE); p.set(x, 0, z, Blocks.OAK_PLANKS); }   // desks
                p.box(3, 2, 22, 22, 3, 22, Blocks.CONCRETE.pick(DyeColor.GREEN));                          // the blackboards
            }
            case "firestation" -> {
                p.box(3, 1, 1, 9, 5, 1, Blocks.AIR); p.box(16, 1, 1, 22, 5, 1, Blocks.AIR);           // two engine bay doors
                p.box(3, 1, 8, 9, 3, 18, Blocks.CONCRETE.pick(DyeColor.RED)); p.box(16, 1, 8, 22, 3, 18, Blocks.CONCRETE.pick(DyeColor.RED));  // the engines
                p.set(12, 1, 20, Blocks.BARREL); p.set(13, 1, 20, Blocks.BARREL);
            }
            case "postoffice" -> {
                p.box(3, 1, 6, 22, 1, 6, Blocks.OAK_SLAB);
                for (int k = 0; k < 12; k++) p.set(3 + k * 2, 1, 22, Blocks.BARREL);                  // parcel shelves
                for (int k = 0; k < 4; k++) p.set(4 + k * 4, 1, 16, Blocks.CHEST);
            }
            case "library" -> {
                for (int z = 6; z < 22; z += 4) for (int x = 3; x < 23; x += 1) { if (x % 6 == 0) continue; p.box(x, 1, z, x, 3, z, Blocks.BOOKSHELF); }
                p.set(12, 1, 3, Blocks.LECTERN);
            }
            default -> {                                                                              // town hall: a council room with a long table and a clock tower
                p.box(6, 1, 10, 19, 1, 14, Blocks.SPRUCE_PLANKS); p.box(6, 2, 10, 19, 2, 14, Blocks.AIR);
                p.box(11, h + 2, 11, 14, h + 8, 14, Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY));
                p.box(12, h + 6, 10, 13, h + 7, 10, Blocks.CONCRETE.pick(DyeColor.WHITE));
            }
        }
        upper(p, kind);
        point(p, kind, 12, 3);
    }

    /** A first floor reached by a stair along the east wall: wards, classrooms, offices, a mezzanine, bunks, sorting. */
    private static void upper(Pad p, String kind) {
        p.box(2, 5, 13, 22, 5, 23, Blocks.POLISHED_ANDESITE);                                         // the first floor
        p.box(23, 5, 19, 23, 5, 23, Blocks.POLISHED_ANDESITE);
        for (int k = 0; k < 5; k++) {                                                                  // the stair, climbing south
            p.box(23, 1, 14 + k, 23, k, 14 + k, Blocks.SPRUCE_PLANKS);
            p.set(23, 1 + k, 14 + k, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        }
        p.box(2, 6, 13, 22, 7, 23, Blocks.AIR);
        for (int x = 3; x < 22; x += 4) p.box(x, 6, 12, x, 7, 12, Blocks.AIR);
        switch (kind) {
            case "hospital" -> { for (int z = 15; z <= 21; z += 3) { p.box(2, 6, z, 21, 7, z, Blocks.CONCRETE.pick(DyeColor.WHITE)); for (int x = 4; x < 21; x += 6) p.box(x, 6, z, x, 7, z, Blocks.AIR); }   // ward partitions with doorways
                for (int z = 14; z <= 22; z += 3) for (int x = 3; x < 21; x += 6) { p.set(x, 6, z, Blocks.WOOL.pick(DyeColor.RED)); p.set(x + 1, 6, z, Blocks.WOOL.pick(DyeColor.WHITE)); } }
            case "school" -> { for (int z = 15; z <= 21; z += 3) for (int x = 4; x < 21; x += 3) p.set(x, 6, z, Blocks.OAK_PRESSURE_PLATE); p.box(3, 7, 23, 21, 7, 23, Blocks.CONCRETE.pick(DyeColor.GREEN)); }
            case "firestation" -> { for (int x = 3; x < 21; x += 3) { p.set(x, 6, 20, Blocks.WOOL.pick(DyeColor.RED)); p.set(x + 1, 6, 20, Blocks.WOOL.pick(DyeColor.WHITE)); } }   // bunks
            case "postoffice" -> { for (int x = 3; x < 21; x += 2) p.set(x, 6, 22, Blocks.BARREL); p.box(3, 6, 17, 21, 6, 17, Blocks.OAK_SLAB); }
            case "library" -> { for (int z = 15; z <= 21; z += 3) for (int x = 3; x < 21; x++) if (x % 5 != 0) p.box(x, 6, z, x, 7, z, Blocks.BOOKSHELF); }
            default -> { for (int x = 4; x < 21; x += 5) { p.box(x, 6, 14, x + 2, 7, 14, Blocks.CONCRETE.pick(DyeColor.WHITE)); p.set(x + 1, 6, 16, Blocks.CRAFTING_TABLE); } }   // council offices
        }
        for (int x = 4; x < 22; x += 6) p.set(x, 7, 18, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    private static void shop(Pad p, Random r) {
        int h = 6 + r.nextInt(3) * 4;
        Block wall = new Block[]{Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY), Blocks.TERRACOTTA, Blocks.BRICKS, Blocks.CONCRETE.pick(DyeColor.WHITE)}[r.nextInt(4)];
        p.box(1, 0, 1, 24, 0, 24, Blocks.SMOOTH_STONE);
        p.shell(1, 1, 1, 24, h, 24, wall);
        for (int x = 2; x < 24; x += 2) { p.box(x, 2, 1, x, 4, 1, Blocks.GLASS); p.box(x, 2, 24, x, 4, 24, Blocks.GLASS); }
        p.box(1, h + 1, 1, 24, h + 1, 24, Blocks.SMOOTH_STONE_SLAB);
        p.box(9, 4, 0, 15, 4, 0, Blocks.CONCRETE.pick(DyeColor.RED));                         // an awning
        p.box(2, 1, 4, 22, 1, 4, Blocks.OAK_SLAB);                                      // a counter
        for (int x = 3; x < 22; x += 4) p.box(x, 1, 8, x, 3, 18, Blocks.BARREL);          // shelving
        p.doorway(12, 1);
        point(p, "shop", 12, 3);
    }

    /** The police station: a lobby with a desk, offices, a row of holding cells, a back lot with cruisers. */
    private static void police(Pad p) {
        p.box(1, 0, 1, 24, 0, 24, Blocks.SMOOTH_STONE);
        p.shell(1, 1, 1, 24, 8, 24, Blocks.CONCRETE.pick(DyeColor.BLUE));
        p.box(1, 9, 1, 24, 9, 24, Blocks.SMOOTH_STONE_SLAB);
        p.box(1, 6, 1, 24, 6, 1, Blocks.CONCRETE.pick(DyeColor.WHITE));                      // a white band over the front
        for (int x = 3; x < 24; x += 3) { p.box(x, 2, 1, x + 1, 4, 1, Blocks.GLASS); p.box(x, 2, 24, x + 1, 4, 24, Blocks.GLASS); }
        p.doorway(12, 1);
        point(p, "police", 12, 3);
        p.box(5, 1, 6, 19, 1, 6, Blocks.SMOOTH_STONE_SLAB);                               // the front desk
        p.set(12, 1, 8, Blocks.OAK_STAIRS);
        p.box(2, 1, 10, 23, 4, 10, Blocks.CONCRETE.pick(DyeColor.WHITE));                    // a wall behind the desk
        p.box(11, 1, 10, 13, 3, 10, Blocks.AIR);
        for (int k = 0; k < 4; k++) {                                                       // four holding cells
            int cx = 3 + k * 5;
            p.shell(cx, 1, 18, cx + 3, 3, 23, Blocks.IRON_BARS);
            p.box(cx + 1, 1, 22, cx + 1, 1, 22, Blocks.WOOL.pick(DyeColor.GRAY));
            p.box(cx + 1, 1, 18, cx + 2, 2, 18, Blocks.AIR);
            point(p, "cell", cx + 1, 21);
        }
        for (int k = 0; k < 3; k++) { p.set(4 + k * 6, 1, 12, Blocks.CRAFTING_TABLE); p.set(4 + k * 6, 1, 13, Blocks.OAK_PRESSURE_PLATE); }   // offices
        for (int k = 0; k < 3; k++) p.box(2 + k * 7, 1, 25, 4 + k * 7, 1, 25, Blocks.CONCRETE.pick(DyeColor.BLUE));   // cruisers
    }

    private static void park(ServerLevel L, int x0, int z0, Random r) {
        Pad p = new Pad(L, x0 + 5, z0 + 5, 54, 0);
        point(p, "park", 27, 30);
        for (int k = 0; k < 22; k++) tree(p, 1 + r.nextInt(52), 1 + r.nextInt(52));
        p.box(18, -2, 18, 34, 0, 30, Blocks.AIR);
        p.box(18, -3, 18, 34, -3, 30, Blocks.CONCRETE.pick(DyeColor.LIGHT_BLUE));
        p.box(18, -2, 18, 34, 0, 30, Blocks.WATER);                                               // a pond
        p.box(0, 0, 26, 53, 0, 28, Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY));                                   // a path
        for (int k = 0; k < 5; k++) { p.set(2 + k * 2, 1, 40, Blocks.OAK_FENCE); p.set(2 + k * 2, 2, 40, Blocks.OAK_FENCE); }   // a playground frame
        p.box(2, 3, 40, 10, 3, 40, Blocks.OAK_PLANKS);
        for (int k = 0; k < 4; k++) p.set(30 + k, 1, 42, Blocks.OAK_SLAB);                           // benches
    }

    private static void estate(ServerLevel L, int x0, int z0, Random r) {
        Pad wall = new Pad(L, x0 + 5, z0 + 5, 54, 0);
        wall.shell(0, 1, 0, 53, 4, 53, Blocks.STONE_BRICK_WALL);                                   // the gate wall
        wall.box(24, 1, 0, 29, 4, 0, Blocks.AIR);
        wall.box(24, 1, 0, 24, 5, 0, Blocks.IRON_BARS); wall.box(29, 1, 0, 29, 5, 0, Blocks.IRON_BARS);
        point(wall, "gate", 26, -1);
        wall.box(1, 0, 1, 52, 0, 52, ClockBlocks.SUBURB_GRASS);
        lot(new Pad(L, x0 + 5 + 13, z0 + 5 + 5, 27, 0), r, true);
    }

    private static void base(ServerLevel L, int x0, int z0, Random r) {
        Pad p = new Pad(L, x0 + 5, z0 + 5, 54, 0);
        p.box(0, 0, 0, 53, 0, 53, Blocks.CONCRETE.pick(DyeColor.GRAY));
        p.shell(0, 1, 0, 53, 3, 53, Blocks.IRON_BARS);                                            // the perimeter fence
        p.box(24, 1, 0, 29, 3, 0, Blocks.AIR);
        p.shell(8, 1, 10, 22, 5, 20, Blocks.CONCRETE.pick(DyeColor.GREEN));                                      // a barracks
        p.box(8, 6, 10, 22, 6, 20, Blocks.SMOOTH_STONE_SLAB);
        p.shell(30, 1, 10, 46, 6, 24, Blocks.CONCRETE.pick(DyeColor.GRAY));                                      // a vehicle garage
        p.box(34, 1, 10, 42, 4, 10, Blocks.AIR);
        p.shell(8, 1, 32, 18, 4, 40, Blocks.CONCRETE.pick(DyeColor.BROWN));                                      // supply warehouse
        p.shell(24, 1, 3, 29, 4, 6, Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY));                                  // the guard post
        p.set(12, 1, 36, Blocks.CHEST);                                                             // the confiscation locker
        point(p, "locker", 12, 36);
        point(p, "base", 26, 8);
        point(p, "basegate", 26, -1);
    }
}
