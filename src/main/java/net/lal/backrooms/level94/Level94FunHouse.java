package net.lal.backrooms.level94;

import static net.lal.backrooms.level94.Level94Blocks.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The castle's inside: a bright fun-house in the hollow of the mountain, two floors of nine rooms (a 3 x 3 grid, rooms 9 across, walls
 * between them with a doorway in the middle of each). Ball pits, crawl tunnels, a climbing frame, giant toys, an animation studio with a
 * miniature of Motion, rooms inside rooms, a long hall of arches; stairs up in one corner, and the rope ladder in the middle room
 * (built by the castle) goes on up to the throne room.
 *
 * <p>It is underground, entered by a ladder shaft in the mountain's hollow. Floor 1 is at {@code GROUND - 22} (you stand there), its ceiling is the layer at 8 above; the layer 9 above
 * is floor 2's floor; floor 2's ceiling is the layer 18 above.
 */
final class Level94FunHouse {
    private static final int FLAGS = Block.UPDATE_CLIENTS;
    private final ServerLevel level;
    private final int cx, cz;
    /** Where you stand on the ground floor: well under the ground. */
    private final int g = Level94Town.GROUND - 22;

    Level94FunHouse(ServerLevel level, int cx, int cz) {
        this.level = level;
        this.cx = cx;
        this.cz = cz;
    }

    private void set(int x, int y, int z, Block b) {
        level.setBlock(new BlockPos(x, y, z), b.defaultBlockState(), FLAGS);
    }

    private void set(int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, FLAGS);
    }

    private void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(x, y, z, b);
    }

    private static final Block[] WALLS = {SIDING_PINK, SIDING_BLUE, SIDING_YELLOW, SIDING_GREEN, SIDING_CREAM, SIDING_WHITE};

    /** Both floors. */
    void build() {
        for (int f = 0; f < 2; f++) {
            int y0 = g + f * 10;                                                // where you stand on this floor
            // the shell: floor layer, ceiling layer, outer walls and the walls between rooms
            for (int x = cx - 15; x <= cx + 15; x++)
                for (int z = cz - 15; z <= cz + 15; z++) {
                    boolean wallLine = Math.floorMod(x - cx + 15, 10) == 0 || Math.floorMod(z - cz + 15, 10) == 0;
                    set(x, y0 - 1, z, (x + z & 1) == 0 ? TILE_BLUE : TILE_YELLOW);
                    set(x, y0 + 8, z, SIDING_WHITE);
                    for (int y = y0; y <= y0 + 7; y++) {
                        if (wallLine) set(x, y, z, WALLS[Math.floorMod((x - cx + 15) / 10 + (z - cz + 15) / 10 * 2 + f, WALLS.length)]);
                        else air(x, y, z);
                    }
                }
            // a doorway (3 wide, 3 high) in the middle of every wall between rooms, and a lamp in every room
            for (int a = 0; a < 3; a++)
                for (int b = 0; b < 3; b++) {
                    int mx = cx - 10 + 10 * a, mz = cz - 10 + 10 * b;           // the room's middle
                    if (a < 2) for (int dz = -1; dz <= 1; dz++) for (int y = y0; y <= y0 + 2; y++) air(mx + 5, y, mz + dz);
                    if (b < 2) for (int dx = -1; dx <= 1; dx++) for (int y = y0; y <= y0 + 2; y++) air(mx + dx, y, mz + 5);
                    set(mx, y0 + 7, mz, CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
                    set(mx + 3, y0 + 7, mz + 3, CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
                    set(mx - 3, y0 + 7, mz - 3, CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
                    room(f, a, b, mx, y0, mz);
                }
        }
        entrance();
        stairs();
    }

    private void room(int f, int a, int b, int mx, int y, int mz) {
        switch (f * 9 + b * 3 + a) {
            case 0 -> ballPit(mx, y, mz, 0);
            case 1 -> studio(mx, y, mz);
            case 2 -> crawl(mx, y, mz, false);
            case 3 -> jungleGym(mx, y, mz);
            case 4 -> hub(mx, y, mz);
            case 5 -> giantToys(mx, y, mz);
            case 6 -> roomsWithin(mx, y, mz);
            case 7 -> foyer(mx, y, mz);
            case 9 -> ballPit(mx, y, mz, 1);
            case 10 -> longHall(mx, y, mz);
            case 11 -> roomsWithin(mx, y, mz);
            case 12 -> stage(mx, y, mz);
            case 13 -> hub(mx, y, mz);
            case 14 -> giantToys(mx, y, mz);
            case 15 -> crawl(mx, y, mz, true);
            case 16 -> longHall(mx, y, mz);
            default -> { }
        }
    }

    /** A ball pit filling most of the room, with a foam rim; the second one has an island in it. */
    private void ballPit(int mx, int y, int mz, int variant) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                if (Math.abs(dx) <= 1 && Math.abs(dz) == 3 || Math.abs(dz) <= 1 && Math.abs(dx) == 3) { set(mx + dx, y, mz + dz, BALL_PIT); continue; }   // a way in at each side
                set(mx + dx, y, mz + dz, rim ? FOAMS.get(Math.floorMod(dx + dz, 4)) : BALL_PIT);
            }
        if (variant == 1) { fill(mx - 1, y, mz - 1, mx + 1, y + 1, mz + 1, FOAM_YELLOW); set(mx, y + 2, mz, CANDY_PILLAR); }
    }

    /** The animation studio: a table with a miniature of Motion on it (a hill, a cross of road, little houses, a fountain). */
    private void studio(int mx, int y, int mz) {
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) set(mx + dx, y, mz + dz, WORKBENCH.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                boolean road = dx == 0 || dz == 0;
                set(mx + dx, y, mz + dz, road ? ROAD : GRASS);
                if (!road && Math.abs(dx) + Math.abs(dz) >= 5) set(mx + dx, y + 1, mz + dz, GRASS_SLAB);
            }
        for (int[] h : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {3, 3}}) {
            set(mx + h[0], y + 1, mz + h[1], SIDING_CREAM);
            set(mx + h[0], y + 2, mz + h[1], ROOF_RED_SLAB);
        }
        set(mx, y + 1, mz, FOUNTAIN_STONE);
        set(mx, y + 2, mz, ALMOND_WATER);
        place(mx + 4, y + 1, mz, LANTERN);
        place(mx - 4, y + 1, mz, LANTERN);
    }

    /** Foam, with tunnels one block high to crawl through. */
    private void crawl(int mx, int y, int mz, boolean second) {
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = 0; dy <= 3; dy++) set(mx + dx, y + dy, mz + dz, FOAMS.get(Math.floorMod(dx / 2 + dz / 2 + dy, 4)));
        // doorways stay open (the cells beside the walls' middle gaps)
        for (int dy = 0; dy <= 2; dy++) for (int d = -1; d <= 1; d++) { air(mx + 4, y + dy, mz + d); air(mx - 4, y + dy, mz + d); air(mx + d, y + dy, mz + 4); air(mx + d, y + dy, mz - 4); }
        int s = second ? -1 : 1;
        for (int dx = -4; dx <= 4; dx++) air(mx + dx, y, mz);                                       // the long crawl
        for (int dz = 0; dz <= 4; dz++) air(mx + 3 * s, y, mz + dz * s);                           // a way out to the side
        for (int dz = -4; dz <= 0; dz++) air(mx - 2 * s, y, mz + dz);                              // a branch
        for (int dx = 0; dx <= 2; dx++) air(mx - 2 + dx, y, mz - 3);
        air(mx + 3 * s, y + 1, mz + 2 * s);                                                          // a place to sit up
    }

    /** A climbing frame: a platform up on four poles, reached by ladders. */
    private void jungleGym(int mx, int y, int mz) {
        for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) for (int dy = 0; dy <= 4; dy++) set(mx + p[0], y + dy, mz + p[1], CANDY_PILLAR);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) set(mx + dx, y + 4, mz + dz, FOAMS.get(Math.floorMod(dx + dz, 4)));
        for (int dy = 0; dy <= 4; dy++) {
            set(mx, y + dy, mz + 3, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
            set(mx, y + dy, mz + 2 + (dy == 4 ? 0 : 0), dy == 4 ? Blocks.AIR.defaultBlockState() : FOAM_RED.defaultBlockState());
        }
        for (int dx = -3; dx <= 3; dx++) set(mx + dx, y, mz - 3, FOAM_GREEN);                      // steps to climb on
        set(mx, y + 4, mz + 2, FOAM_BLUE);
        for (int dx = -1; dx <= 1; dx++) set(mx + dx, y, mz - 2, FOAM_YELLOW);
    }

    /** The middle room: the rope ladder's room. A star in the floor, striped pillars. */
    private void hub(int mx, int y, int mz) {
        for (int[] p : new int[][]{{-3, -3}, {3, -3}, {-3, 3}}) for (int dy = 0; dy <= 7; dy++) set(mx + p[0], y + dy, mz + p[1], CANDY_PILLAR);
        set(mx - 1, y, mz - 1, STAR_RUG.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
    }

    /** Oversized toys: stacked letter blocks, a big foam pyramid, a row of xylophone bars. */
    private void giantToys(int mx, int y, int mz) {
        fill(mx - 3, y, mz - 3, mx - 1, y + 2, mz - 1, FOAM_RED);
        fill(mx - 3, y + 3, mz - 3, mx - 2, y + 4, mz - 2, FOAM_YELLOW);
        for (int k = 0; k < 4; k++) fill(mx + 1 + k / 2, y + k, mz - 3 + k / 2, mx + 3 - k / 2, y + k, mz - 1 - k / 2, FOAM_BLUE);
        for (int i = 0; i < 7; i++) fill(mx - 3 + i, y, mz + 3, mx - 3 + i, y + (i % 4), mz + 3, FOAMS.get(i % 4));
        set(mx, y, mz, STAR_RUG.defaultBlockState());
    }

    /** A room inside the room, and a smaller one inside that (each with a doorway). */
    private void roomsWithin(int mx, int y, int mz) {
        for (int r = 3; r >= 1; r -= 2)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    boolean door = dz == r && Math.abs(dx) <= (r == 3 ? 1 : 0);
                    for (int dy = 0; dy <= 3; dy++) if (!door || dy >= 3 - (r == 3 ? 0 : 1)) set(mx + dx, y + dy, mz + dz, r == 3 ? FOAM_GREEN : FOAM_YELLOW);
                    set(mx + dx, y + 4, mz + dz, SIDING_WHITE);
                }
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (Math.max(Math.abs(dx), Math.abs(dz)) <= 3) set(mx + dx, y + 4, mz + dz, SIDING_WHITE);
        set(mx, y, mz, STAR_RUG.defaultBlockState());
        set(mx, y + 3, mz, CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
    }

    /** The way in: a star on the floor, benches, tapestries. */
    private void foyer(int mx, int y, int mz) {
        set(mx - 1, y, mz - 1, STAR_RUG.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        for (int dx : new int[]{-3, 3}) { place(mx + dx, y, mz - 3, SOFA); place(mx + dx, y, mz + 1, ARMCHAIR); }
        for (int dx = -2; dx <= 2; dx += 2) wall(mx + dx, y + 4, mz - 5 + 1, TAPESTRY);
    }

    /** A long hall of arches, over and over. */
    private void longHall(int mx, int y, int mz) {
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz += 2) {
                boolean arch = Math.abs(dx) == 3;
                if (arch) for (int dy = 0; dy <= 5; dy++) set(mx + dx, y + dy, mz + dz, CANDY_PILLAR);
                if (Math.abs(dx) <= 3) set(mx + dx, y + 5, mz + dz, FOAMS.get(Math.floorMod(dz / 2, 4)));
            }
    }

    /** A stage: a raised platform with curtains of tapestry and a throne-sized chair. */
    private void stage(int mx, int y, int mz) {
        fill(mx - 4, y, mz - 4, mx + 4, y, mz - 1, FOAM_RED);
        for (int dx = -4; dx <= 4; dx += 2) wall(mx + dx, y + 3, mz - 5 + 1, TAPESTRY);
        place(mx, y + 1, mz - 3, THRONE);
        for (int dx = -3; dx <= 3; dx += 3) place(mx + dx, y + 1, mz - 2, CANDELABRA);
    }

    /** Stairs up in the south-east room: from the ground floor to the first floor, along the room's east side (x = 10). */
    private void stairs() {
        int x = cx + 10;
        for (int z = cz + 6; z <= cz + 14; z++) for (int dx = -1; dx <= 1; dx++) for (int y = g + 8; y <= g + 9; y++) air(x + dx, y, z);          // headroom through the ceiling layer
        for (int dx = -1; dx <= 1; dx++) for (int y = g + 10; y <= g + 12; y++) air(x + dx, y, cz + 5);                                            // the doorway at the top
        for (int i = 0; i <= 9; i++) {
            int z = cz + 14 - i, yy = g + i;
            for (int dx = -1; dx <= 1; dx++) {
                set(x + dx, yy, z, ROOF_RED_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
                for (int u = 0; u < i; u++) set(x + dx, g + u, z, FOAM_RED);
            }
        }
    }

    /**
     * The way down: a ladder shaft in the mountain's hollow (a low rim round the hole in the floor), a short passage at the bottom, and
     * a doorway through the fun-house's south wall into the foyer.
     */
    private void entrance() {
        int sx = cx + 3, sz = cz + 19, top = Level94Town.GROUND - 1;
        // the passage from the shaft to the foyer door: z = cz + 15 .. 18
        for (int z = cz + 15; z <= cz + 18; z++) {
            for (int x = cx + 1; x <= cx + 5; x++) {
                set(x, g - 1, z, x == cx + 1 || x == cx + 5 ? TRIM : TILE_YELLOW);
                set(x, g + 3, z, TRIM);
                for (int y = g; y <= g + 2; y++) set(x, y, z, x == cx + 1 || x == cx + 5 ? TRIM : Blocks.AIR);
            }
            set(cx + 3, g + 2, z, CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
        }
        // the shaft itself: walls all round, the ladder up the middle
        for (int y = g - 1; y <= top + 1; y++)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    boolean mid = dx == 0 && dz == 0;
                    if (y == g - 1) { set(sx + dx, y, sz + dz, TILE_BLUE); continue; }
                    if (mid) { set(sx, y, sz, y > top ? Blocks.AIR.defaultBlockState() : Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH)); continue; }
                    if (y > top + 1) continue;
                    set(sx + dx, y, sz + dz, y > top ? FOAM_RED : TRIM);
                }
        for (int y = g; y <= g + 2; y++) air(sx, y, sz - 1);                                        // out of the shaft, north, at the bottom
        for (int dx = 2; dx <= 4; dx++) for (int y = g; y <= g + 2; y++) air(cx + dx, y, cz + 15);   // and through the fun-house's south wall
        set(sx, g + 2, sz, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
    }

    private void place(int x, int y, int z, Block b) {
        if (level.getBlockState(new BlockPos(x, y, z)).isAir()) set(x, y, z, b.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
    }

    private void wall(int x, int y, int z, Block b) {
        if (level.getBlockState(new BlockPos(x, y, z)).isAir()) set(x, y, z, b.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
    }
}
