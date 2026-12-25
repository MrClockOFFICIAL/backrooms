package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.level0.ExitBlocks;
import net.lal.backrooms.level0.ExitDoor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Builds the Abandoned Studio a 32-block cell at a time. Every cell has one big room (8 to 10 tall, 14 to 25 across) and plain white corridors
 * (4 tall, 3 wide) out of its sides: always east and west, north and south on a hashed pattern that keeps the whole grid connected (every
 * fourth column always joins). Rooms: white walls with a baseboard and a rail, glossy honey floors, grey drop ceilings with panel lights, a fan,
 * speakers (floor, stacked, on poles), metal cabinets, black cables, a mirror wall, sometimes a mixing desk, rarely a tall shelving tower.
 * A cell with no north corridor may have a short dead end instead, ending in a stage door (EXIT), or very rarely a plain door onto the Hollow
 * Suburb or the Red Street. The Suburb and the Street are single pieces built far out ({@link Studio#SUBURB_X}, {@link Studio#STREET_X}).
 */
public final class StudioBuilder {
    public static final int CELL = 32, FY = net.lal.backrooms.Strata.STUDIO_FLOOR;
    private static final int FLAGS = Block.UPDATE_CLIENTS;
    private final ServerLevel level;
    private final long seed;
    private final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
    /** What's been built, for tests. */
    public final List<BlockPos> platformSpots = new ArrayList<>(), pitSpots = new ArrayList<>(), mezzSpots = new ArrayList<>();
    public int basementDoors;
    public int platforms, pits, mezzanines, wrecked, niches, cells, rooms, speakers, cabinets, mirrors, desks, fans, stageDoors, suburbDoors, streetDoors, towers;
    public final List<BlockPos> stageDoorSpots = new ArrayList<>(), suburbDoorSpots = new ArrayList<>(), streetDoorSpots = new ArrayList<>();
    /** Test hook: every cell with no north corridor gets this dead end kind (0 stage, 1 suburb, 2 street; -1 by chance). */
    public static volatile int forceStub = -1;

    public StudioBuilder(ServerLevel level, long seed) {
        this.level = level;
        this.seed = seed;
    }

    public ServerLevel level() {
        return level;
    }

    private static long mix(long a, long b, long c, long d) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ d * 0x27D4EB2F165667C5L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    private double roll(int i, int j, int salt) {
        return (mix(seed, i, j, salt) >>> 11) / (double) (1L << 53);
    }

    public boolean southPattern(int i, int j) {
        return south(i, j);
    }

    /** What the plan of old put at a cell's north side when no corridor went there: 0 a stage door, 1 the Suburb's, 2 the Street's, -1 nothing. The maze has as many, elsewhere. */
    int stubKind(int i, int j) {
        if (south(i, j - 1)) return -1;
        double s = roll(i, j, 3);
        return forceStub >= 0 ? forceStub : s < 0.0066 ? 2 : s < 0.0266 ? 1 : s < 0.19 ? 0 : -1;
    }

    boolean south(int i, int j) {
        return roll(i, j, 7) < 0.5 || Math.floorMod(i, 4) == 0;
    }

    /** The room of a cell: {rx0, rz0, w, d, h} (the interior). */
    int[] room(int i, int j) {
        Random r = new Random(mix(seed, i, j, 1));
        int w = 14 + r.nextInt(12), d = 14 + r.nextInt(12), h = 8 + r.nextInt(3);
        int x0 = i * CELL, z0 = j * CELL;
        int rx0 = Math.max(x0 + 3, Math.min(x0 + 29 - w, x0 + 16 - w / 2 + r.nextInt(5) - 2));
        int rz0 = Math.max(z0 + 3, Math.min(z0 + 29 - d, z0 + 16 - d / 2 + r.nextInt(5) - 2));
        return new int[]{rx0, rz0, w, d, h};
    }

    private void put(int x, int y, int z, BlockState s) {
        level.setBlock(mp.set(x, y, z), s, FLAGS);
    }

    private void put(int x, int y, int z, Block b) {
        put(x, y, z, b.defaultBlockState());
    }

    private BlockState at(int x, int y, int z) {
        return level.getBlockState(mp.set(x, y, z));
    }

    // ------------------------------------------------------------------ a cell

    /** A cell the way the Studio was before the redesign of 22 December. Only tests build these now; the cells older worlds have stay as they are. */
    public void build(int i, int j) {
        int x0 = i * CELL, z0 = j * CELL;
        int[] R = room(i, j);
        int rx0 = R[0], rz0 = R[1], w = R[2], d = R[3], h = R[4];
        Random r = new Random(mix(seed, i, j, 2));
        boolean N = south(i, j - 1), S = south(i, j);
        for (int x = x0; x < x0 + CELL; x++) for (int z = z0; z < z0 + CELL; z++) for (int y = FY; y <= FY + 13; y++) put(x, y, z, StudioBlocks.WALL);
        // the room
        for (int x = rx0; x < rx0 + w; x++)
            for (int z = rz0; z < rz0 + d; z++) {
                put(x, FY, z, StudioBlocks.FLOOR);
                for (int y = FY + 1; y <= FY + h; y++) put(x, y, z, Blocks.AIR);
                put(x, FY + h + 1, z, StudioBlocks.CEILING);
            }
        splitLevels(R, i, j);
        // corridors: 3 wide on the cell's middle band
        corridor(x0, rx0 + w, x0 + CELL - 1, z0 + 15, true);                       // east
        corridor(x0, x0, rx0 - 1, z0 + 15, true);                                  // west
        if (S) corridor(z0, rz0 + d, z0 + CELL - 1, x0 + 15, false);
        if (N) corridor(z0, z0, rz0 - 1, x0 + 15, false);
        int stub = -1;
        if (!N) {                                                                  // a dead end, maybe, with a door
            double s = roll(i, j, 3);
            stub = forceStub >= 0 ? forceStub : s < 0.0066 ? 2 : s < 0.0266 ? 1 : s < 0.19 ? 0 : -1;       // (the Basement is reached by a real stairwell now, not a door)
            if (stub >= 0) stub(x0, z0, rz0, i, j, stub);
        }
        // lights
        for (int x = rx0 + 2; x < rx0 + w - 1; x += 5) for (int z = rz0 + 2; z < rz0 + d - 1; z += 5) put(x, FY + h + 1, z, StudioBlocks.LIGHT);
        for (int x = x0 + 4; x < x0 + CELL; x += 6) if (at(x, FY + 5, z0 + 16).is(StudioBlocks.CEILING) && !(x >= rx0 && x < rx0 + w)) put(x, FY + 5, z0 + 16, StudioBlocks.LIGHT);
        for (int z = z0 + 4; z < z0 + CELL; z += 6) if (at(x0 + 16, FY + 5, z).is(StudioBlocks.CEILING) && !(z >= rz0 && z < rz0 + d)) put(x0 + 16, FY + 5, z, StudioBlocks.LIGHT);
        dress(R, r, i, j);
        // the baseboard and the rail: the wall blocks beside open air, at 1 and 3 up
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                if (!at(x, FY + 1, z).is(StudioBlocks.WALL) && !at(x, FY + 3, z).is(StudioBlocks.WALL)) continue;
                boolean open = false;
                for (Direction dir : Direction.Plane.HORIZONTAL) if (at(x + dir.getStepX(), FY + 2, z + dir.getStepZ()).isAir()) open = true;
                if (!open) continue;
                if (at(x, FY + 1, z).is(StudioBlocks.WALL)) put(x, FY + 1, z, StudioBlocks.WALL_BASE);
                if (at(x, FY + 3, z).is(StudioBlocks.WALL)) put(x, FY + 3, z, StudioBlocks.WALL_RAIL);
            }
        cells++;
        rooms++;
        StudioLinks.afterCell(level, StudioLevels.MIDDLE, i, j);
    }


    /**
     * Some rooms are not flat: a raised stage (two blocks up, three wide stairs), a sunken well (two blocks down, stairs into it) or, in the tallest rooms,
     * a whole mezzanine floor with a stair up to it and rails round the hole. Chosen per cell, so already-built cells are unchanged.
     */
    private void splitLevels(int[] R, int i, int j) {
        Random sr = new Random(mix(seed, i, j, 7));
        int x0 = i * CELL, z0 = j * CELL;
        int rx0 = R[0], rz0 = R[1], w = R[2], d = R[3], h = R[4];
        double roll = sr.nextDouble();
        Block stairs = net.lal.backrooms.BackroomsMod.FISHER_MILL_STAIRS;
        BlockState north = stairs.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH);
        if (roll < 0.14 && h >= 9 && rz0 <= z0 + 9 && w >= 10) {                           // a mezzanine over the whole room
            int sx = rx0, sz = rz0;
            for (int x = rx0; x < rx0 + w; x++)
                for (int z = rz0; z < rz0 + d; z++) {
                    boolean hole = x <= sx + 4 && z <= sz + 2;
                    if (!hole) put(x, FY + 5, z, ((x - rx0) % 5 == 2 && (z - rz0) % 5 == 2) ? StudioBlocks.LIGHT.defaultBlockState() : StudioBlocks.FLOOR.defaultBlockState());
                }
            BlockState up = stairs.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.EAST);
            for (int k = 0; k <= 4; k++)
                for (int z = sz; z <= sz + 2; z++) {
                    for (int y = FY + 1; y < FY + 1 + k; y++) put(sx + k, y, z, StudioBlocks.FLOOR);
                    put(sx + k, FY + 1 + k, z, up);
                }
            for (int x = sx; x <= sx + 4; x++) put(x, FY + 6, sz + 3, Blocks.IRON_BARS);       // rail along the hole's open side
            mezzanines++;
            mezzSpots.add(new BlockPos(sx + 4, FY + 1, sz + 1));
        } else if (roll < 0.34) {                                                           // a raised stage in the north-west quarter
            int xa = rx0, xb = Math.min(rx0 + w - 1, x0 + 12), za = rz0, zb = Math.min(rz0 + d - 1, z0 + 12);
            if (xb - xa < 5 || zb - za < 5) return;
            for (int x = xa; x <= xb; x++)
                for (int z = za; z <= zb - 2; z++) { put(x, FY + 1, z, StudioBlocks.FLOOR); put(x, FY + 2, z, StudioBlocks.FLOOR); }
            int mid = (xa + xb) / 2;
            for (int x = mid - 1; x <= mid + 1; x++) {
                put(x, FY + 1, zb, north);
                put(x, FY + 1, zb - 1, StudioBlocks.FLOOR);
                put(x, FY + 2, zb - 1, north);
            }
            platforms++;
            platformSpots.add(new BlockPos(mid, FY + 1, zb));
        } else if (roll < 0.49) {                                                           // a sunken well in whichever quarter is big enough
            int[][] xs = {{rx0, Math.min(x0 + 12, rx0 + w - 1)}, {Math.max(x0 + 20, rx0), rx0 + w - 1}};
            int[][] zs = {{rz0, Math.min(z0 + 12, rz0 + d - 1)}, {Math.max(z0 + 20, rz0), rz0 + d - 1}};
            List<int[]> quads = new ArrayList<>();
            for (int[] a : xs) for (int[] b : zs) if (a[1] - a[0] >= 6 && b[1] - b[0] >= 6) quads.add(new int[]{a[0], a[1], b[0], b[1]});
            if (quads.isEmpty()) return;
            int[] q = quads.get(sr.nextInt(quads.size()));
            int xa = q[0], xb = q[1], za = q[2], zb = q[3];
            xa += 1; xb -= 1; za += 1; zb -= 1;                                            // a one-block rim
            for (int x = xa - 1; x <= xb + 1; x++)
                for (int z = za - 1; z <= zb + 1; z++) {
                    boolean in = x >= xa && x <= xb && z >= za && z <= zb;
                    if (in) { put(x, FY - 2, z, StudioBlocks.FLOOR); put(x, FY - 1, z, Blocks.AIR); put(x, FY, z, Blocks.AIR); }
                    else { put(x, FY - 1, z, StudioBlocks.FLOOR); put(x, FY - 2, z, StudioBlocks.FLOOR); }
                }
            int mid = (xa + xb) / 2;
            for (int x = mid - 1; x <= mid + 1; x++) {
                put(x, FY, za, north);                                                      // first step down
                put(x, FY - 1, za, StudioBlocks.FLOOR);
                put(x, FY - 2, za, StudioBlocks.FLOOR);
                put(x, FY - 1, za + 1, north);                                              // second
                put(x, FY - 2, za + 1, StudioBlocks.FLOOR);
            }
            pits++;
            pitSpots.add(new BlockPos(mid, FY + 1, za));
        }
    }

    /** A 3-wide, 4-high corridor from a to b along the band (on x if alongX), centred on {@code mid}. */
    private void corridor(int base, int a, int b, int mid, boolean alongX) {
        for (int t = a; t <= b; t++)
            for (int k = -1; k <= 1; k++) {
                int x = alongX ? t : mid + k, z = alongX ? mid + k : t;
                put(x, FY, z, StudioBlocks.FLOOR);
                for (int y = FY + 1; y <= FY + 4; y++) put(x, y, z, Blocks.AIR);
                put(x, FY + 5, z, StudioBlocks.CEILING);
            }
    }

    /** A dead end north of the room: a door at its end. kind 0 stage door (with the sign), 1 the Suburb, 2 the Street. */
    private void stub(int x0, int z0, int rz0, int i, int j, int kind) {
        int cx = x0 + 16;
        for (int z = z0 + 2; z < rz0; z++)
            for (int k = -1; k <= 1; k++) {
                put(cx + k, FY, z, StudioBlocks.FLOOR);
                for (int y = FY + 1; y <= FY + 4; y++) put(cx + k, y, z, Blocks.AIR);
                put(cx + k, FY + 5, z, StudioBlocks.CEILING);
            }
        if ((rz0 - z0 - 2) % 2 == 0) put(cx, FY + 5, z0 + 3, StudioBlocks.LIGHT);
        BlockPos door = new BlockPos(cx, FY + 1, z0 + 1);
        door(door, Direction.SOUTH, kind == 0);
        if (kind == 0) { stageDoors++; stageDoorSpots.add(door); }
        else {
            Studio.Data.get(level).addDoor(door, kind);
            if (kind == 4) basementDoors++;
            else if (kind == 1) { suburbDoors++; suburbDoorSpots.add(door); } else { streetDoors++; streetDoorSpots.add(door); }
        }
    }

    /** An Exit-style door in a wall: two blocks, and the green sign over it for a stage door. */
    void door(BlockPos low, Direction facing, boolean sign) {
        for (int part = 0; part < (sign ? 3 : 2); part++)
            put(low.getX(), low.getY() + part, low.getZ(), ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, facing).setValue(ExitDoor.PART, part));
    }

    // ------------------------------------------------------------------ what's in a room

    private boolean inBand(int x, int z, int x0, int z0) {
        return Math.abs(x - (x0 + 16)) <= 3 || Math.abs(z - (z0 + 16)) <= 3;
    }

    private void dress(int[] R, Random r, int i, int j) {
        int x0 = i * CELL, z0 = j * CELL;
        int rx0 = R[0], rz0 = R[1], w = R[2], d = R[3], h = R[4];
        // perimeter cells just inside the walls, with the way they face (into the room)
        List<int[]> per = new ArrayList<>();
        for (int x = rx0; x < rx0 + w; x++) {
            per.add(new int[]{x, rz0, Direction.SOUTH.get2DDataValue()});
            per.add(new int[]{x, rz0 + d - 1, Direction.NORTH.get2DDataValue()});
        }
        for (int z = rz0 + 1; z < rz0 + d - 1; z++) {
            per.add(new int[]{rx0, z, Direction.EAST.get2DDataValue()});
            per.add(new int[]{rx0 + w - 1, z, Direction.WEST.get2DDataValue()});
        }
        per.removeIf(c -> inBand(c[0], c[1], x0, z0));
        // the mirror wall
        if (r.nextDouble() < 0.55) {
            int side = r.nextInt(4);
            for (int[] c : per) {
                Direction f = Direction.from2DDataValue(c[2]);
                boolean on = (side == 0 && f == Direction.SOUTH) || (side == 1 && f == Direction.NORTH) || (side == 2 && f == Direction.EAST) || (side == 3 && f == Direction.WEST);
                if (!on) continue;
                int wx = c[0] - f.getStepX(), wz = c[1] - f.getStepZ();
                for (int y = FY + 1; y <= FY + 5; y++) if (at(wx, y, wz).is(StudioBlocks.WALL)) put(wx, y, wz, net.lal.backrooms.level94.Level94Blocks.MIRROR);
            }
            mirrors++;
        }
        // the mirror's wrecked copy: on another wall, the same mirror with most of its panels gone (dull black concrete behind)
        if (r.nextDouble() < 0.18) {
            Direction side = Direction.from2DDataValue(r.nextInt(4));
            for (int[] c : per) {
                Direction f = Direction.from2DDataValue(c[2]);
                if (f != side) continue;
                int wx = c[0] - f.getStepX(), wz = c[1] - f.getStepZ();
                for (int y = FY + 1; y <= FY + 5; y++)
                    if (at(wx, y, wz).is(StudioBlocks.WALL)) put(wx, y, wz, r.nextInt(5) < 2 ? net.lal.backrooms.level94.Level94Blocks.MIRROR : Blocks.CONCRETE.black());
            }
            wrecked++;
        }
        // a wall niche: a one-block recess, shoulder high, mostly empty (a lantern or a candle in a few) (only where the wall is thick enough)
        if (r.nextDouble() < 0.35 && !per.isEmpty()) {
            int[] c = per.get(r.nextInt(per.size()));
            Direction f = Direction.from2DDataValue(c[2]);
            int wx = c[0] - f.getStepX(), wz = c[1] - f.getStepZ(), bx = wx - f.getStepX(), bz = wz - f.getStepZ();
            if (at(wx, FY + 2, wz).is(StudioBlocks.WALL) && at(bx, FY + 2, bz).is(StudioBlocks.WALL) && at(wx, FY + 3, wz).is(StudioBlocks.WALL)) {
                put(wx, FY + 2, wz, Blocks.AIR);
                put(wx, FY + 3, wz, Blocks.AIR);
                if (r.nextInt(3) == 0) put(wx, FY + 2, wz, Blocks.LANTERN);       // mostly empty: one niche in three holds a lantern [ANSWER 16 Dec]
                else if (r.nextInt(4) == 0) put(wx, FY + 2, wz, Blocks.CANDLE);
                niches++;
            }
        }
        List<int[]> spk = new ArrayList<>();
        int n = 3 + r.nextInt(5);
        for (int k = 0; k < n && !per.isEmpty(); k++) {
            int[] c = per.get(r.nextInt(per.size()));
            Direction f = Direction.from2DDataValue(c[2]);
            BlockState sp = StudioBlocks.SPEAKER.defaultBlockState().setValue(StudioBlocks.Facing.FACING, f);
            int kind = r.nextInt(3);
            if (!at(c[0], FY + 1, c[1]).isAir()) continue;
            if (kind == 2) {
                put(c[0], FY + 1, c[1], Blocks.IRON_BARS);
                put(c[0], FY + 2, c[1], Blocks.IRON_BARS);
                put(c[0], FY + 3, c[1], sp);
            } else {
                put(c[0], FY + 1, c[1], sp);
                if (kind == 1) put(c[0], FY + 2, c[1], sp);
            }
            spk.add(c);
            speakers++;
        }
        int m = 1 + r.nextInt(3);
        for (int k = 0; k < m && !per.isEmpty(); k++) {
            int[] c = per.get(r.nextInt(per.size()));
            if (!at(c[0], FY + 1, c[1]).isAir()) continue;
            BlockState cab = StudioBlocks.CABINET.defaultBlockState().setValue(StudioBlocks.Facing.FACING, Direction.from2DDataValue(c[2]));
            put(c[0], FY + 1, c[1], cab);
            put(c[0], FY + 2, c[1], cab);
            cabinets++;
        }
        if (r.nextDouble() < 0.28) {                                               // a control room: the desk, facing a pair of speakers
            int cx = rx0 + w / 2, cz = rz0 + d / 2;
            for (int x = cx - 3; x <= cx + 3; x++) put(x, FY + 1, cz, StudioBlocks.DESK);
            put(cx - 4, FY + 1, cz + 1, Blocks.CONCRETE.black());
            desks++;
        }
        if (r.nextDouble() < 0.04) {                                               // a tall shelving tower crammed with old gear
            int[] c = per.isEmpty() ? null : per.get(r.nextInt(per.size()));
            if (c != null) {
                Direction f = Direction.from2DDataValue(c[2]);
                for (int y = FY + 1; y < FY + h; y++) for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
                    int x = c[0] + (f.getStepX() == 0 ? a : 0) + (f.getStepX() > 0 ? b : 0), z = c[1] + (f.getStepZ() == 0 ? b : 0) + (f.getStepZ() > 0 ? a : 0);
                    if (at(x, y, z).isAir()) put(x, y, z, y % 3 == 0 ? Blocks.BARREL : Blocks.BOOKSHELF);
                }
                towers++;
            }
        }
        // the ceiling fan: a hub, four blades
        int cx = rx0 + w / 2, cz = rz0 + d / 2, fy = FY + h;
        if (r.nextDouble() < 0.7) {
            put(cx, fy, cz, Blocks.CONCRETE.black());
            for (int t = 1; t <= 3; t++) {
                put(cx + t, fy, cz, Blocks.IRON_BARS);
                put(cx - t, fy, cz, Blocks.IRON_BARS);
                put(cx, fy, cz + t, Blocks.IRON_BARS);
                put(cx, fy, cz - t, Blocks.IRON_BARS);
            }
            put(cx, fy - 1, cz, Blocks.IRON_CHAIN);
            fans++;
        }
        // cables: black carpet wandering away from a speaker
        for (int[] c : spk) {
            int x = c[0], z = c[1];
            for (int s = 0, len = 8 + r.nextInt(14); s < len; s++) {
                Direction dir = Direction.from2DDataValue(r.nextInt(4));
                if (s % 4 == 0) dir = Direction.from2DDataValue(c[2]);
                x += dir.getStepX();
                z += dir.getStepZ();
                if (at(x, FY + 1, z).isAir() && at(x, FY, z).is(StudioBlocks.FLOOR)) put(x, FY + 1, z, Blocks.CARPET.black());
            }
        }
    }

    /** Somewhere to wake up in a cell's room (in the nearest bright speaker room, in the maze): floor, two air above. */
    public BlockPos arrival(int i, int j) {
        if (!Studio.Data.get(level).old(i, j)) return StudioRegions.arrival(level, i, j);
        int[] R = room(i, j);
        int cx = R[0] + R[2] / 2, cz = R[1] + R[3] / 2;
        for (int rad = 0; rad < 8; rad++)
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    int x = cx + dx, z = cz + dz;
                    if (at(x, FY, z).is(StudioBlocks.FLOOR) && at(x, FY + 1, z).isAir() && at(x, FY + 2, z).isAir()) return new BlockPos(x, FY + 1, z);
                }
        return new BlockPos(cx, FY + 1, cz);
    }

    // ------------------------------------------------------------------ the Hollow Suburb

    private static final int SW = 96, SH = 44;

    /** Builds the Hollow Suburb if it isn't built, and returns where you arrive: the mezzanine. */
    public BlockPos suburb() {
        Studio.Data data = Studio.Data.get(level);
        int ox = Studio.SUBURB_X, oz = 0;
        if (!data.hasKey("suburb")) {
            data.addKey("suburb");
            buildSuburb(ox, oz);
        }
        return new BlockPos(ox + 48, FY + 15, oz + 4);
    }

    /**
     * The way up from a stage door: a long, plain concrete stair (48 steps, three wide, Fisher Mill concrete stairs and walls, an industrial lamp every six) ending in a landing
     * where a spiral stairwell (a real one, see {@link net.lal.backrooms.layers.Shaft}) goes on up, a step at a time, into a floor of Level 0.
     */
    public BlockPos stair() {
        Studio.Data data = Studio.Data.get(level);
        int ox = Studio.STAIR_X, n = Studio.STAIR_LEN;
        if (!data.hasKey("stair2")) {
            data.addKey("stair2");
            Block wall = net.lal.backrooms.BackroomsMod.FISHER_MILL_CONCRETE, step = net.lal.backrooms.BackroomsMod.FISHER_MILL_CONCRETE_STAIRS;
            BlockState up = step.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.EAST);   // a stair faces the way you climb it
            for (int i = 0; i <= n + 6; i++) {
                int y = FY + Math.min(i, n);
                box(ox + i, FY - 1, -3, ox + i, y + 5, 3, Blocks.AIR);
                box(ox + i, FY - 1, -2, ox + i, y - 1, 2, wall);                               // the mass under the steps
                box(ox + i, y + 4, -2, ox + i, y + 4, 2, wall);                                // the ceiling
                box(ox + i, y, -3, ox + i, y + 4, -3, wall);
                box(ox + i, y, 3, ox + i, y + 4, 3, wall);
                if (i < n) for (int z = -1; z <= 1; z++) put(ox + i, y, z, up);
                else box(ox + i, y, -2, ox + i, y, 2, wall);
                if (i % 6 == 1 && i < n) put(ox + i, y + 3, 0, net.lal.backrooms.BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(net.lal.backrooms.fisher_mill.IndustrialLampBlock.LIT, true));
            }
            stairTower(ox + n + 4, 0, FY + n);                                            // and on up: a spiral stairwell the rest of the way to Level 0
        }
        return new BlockPos(ox, FY + 1, 0);
    }

    /** The stairwell from the stair's landing (floor block at fBot) up to the floor of the Level 0 section over it, which is built first if it is not there. */
    private void stairTower(int cx, int cz, int fBot) {
        int tx = Math.floorDiv(cx, net.lal.backrooms.BackroomsGenerator.TILE), tz = Math.floorDiv(cz, net.lal.backrooms.BackroomsGenerator.TILE);
        net.lal.backrooms.BackroomsTiles tiles = net.lal.backrooms.BackroomsTiles.get(level);
        if (!tiles.has(tx, tz)) net.lal.backrooms.BackroomsGenerator.generate(level, new BlockPos(cx, 65, cz), level.getRandom(), false);
        Integer f = tiles.floorY(tx, tz);
        int fTop = f == null ? 64 : f;
        net.lal.backrooms.layers.Shaft.place(level, cx, cz, fBot, fTop, fBot, fTop + 4);
        BlockPos hd = net.lal.backrooms.layers.Shaft.headDoor(cx, cz, fBot, fTop);
        net.lal.backrooms.layers.Shaft.open(level, hd, net.lal.backrooms.layers.Shaft.topOut(fBot, fTop), fTop, 3, net.lal.backrooms.BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 40);
    }

    private void box(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        BlockState s = b.defaultBlockState();
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) put(x, y, z, s);
    }

    private void buildSuburb(int ox, int oz) {
        box(ox, FY, oz, ox + SW - 1, FY, oz + SW - 1, StudioBlocks.SUB_GRASS);                // the lawn is the floor
        box(ox, FY + SH, oz, ox + SW - 1, FY + SH, oz + SW - 1, Blocks.CONCRETE.black());       // a ceiling far overhead
        box(ox, FY + 1, oz, ox + SW - 1, FY + SH - 1, oz, Blocks.CONCRETE.black());
        box(ox, FY + 1, oz + SW - 1, ox + SW - 1, FY + SH - 1, oz + SW - 1, Blocks.CONCRETE.black());
        box(ox, FY + 1, oz, ox, FY + SH - 1, oz + SW - 1, Blocks.CONCRETE.black());
        box(ox + SW - 1, FY + 1, oz, ox + SW - 1, FY + SH - 1, oz + SW - 1, Blocks.CONCRETE.black());
        for (int px = 12; px < SW; px += 24) for (int pz = 12; pz < SW; pz += 24) box(ox + px, FY + 1, oz + pz, ox + px + 2, FY + SH - 1, oz + pz + 2, Blocks.CONCRETE.black());
        // the road across, with its pavements
        box(ox + 1, FY, oz + 40, ox + SW - 2, FY, oz + 45, StudioBlocks.SUB_ROAD);
        box(ox + 1, FY, oz + 38, ox + SW - 2, FY, oz + 39, StudioBlocks.SUB_PAVEMENT);
        box(ox + 1, FY, oz + 46, ox + SW - 2, FY, oz + 47, StudioBlocks.SUB_PAVEMENT);
        for (int x = 1; x < SW - 1; x++) put(ox + x, FY, oz + 42, StudioBlocks.SUB_ROAD_LINE);
        // the mezzanine: green carpet up on a platform, a wooden balustrade, stairs down
        box(ox + 36, FY + 14, oz + 1, ox + 60, FY + 14, oz + 11, StudioBlocks.SUB_CARPET);
        box(ox + 36, FY + 15, oz + 1, ox + 60, FY + 15, oz + 1, Blocks.AIR);
        for (int x = 36; x <= 60; x++) if (x < 47 || x > 49) put(ox + x, FY + 15, oz + 11, Blocks.OAK_FENCE);
        for (int z = 1; z <= 11; z++) { put(ox + 36, FY + 15, oz + z, Blocks.OAK_FENCE); put(ox + 60, FY + 15, oz + z, Blocks.OAK_FENCE); }
        box(ox + 36, FY + 1, oz + 1, ox + 36, FY + 13, oz + 11, Blocks.DARK_OAK_PLANKS);
        box(ox + 60, FY + 1, oz + 1, ox + 60, FY + 13, oz + 11, Blocks.DARK_OAK_PLANKS);
        box(ox + 36, FY + 1, oz + 11, ox + 60, FY + 13, oz + 11, Blocks.DARK_OAK_PLANKS);
        for (int k = 0; k < 14; k++)
            for (int x = 47; x <= 49; x++) {
                put(ox + x, FY + 14 - k, oz + 12 + k, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
                if (FY + 13 - k > FY) box(ox + x, FY + 1, oz + 12 + k, ox + x, FY + 13 - k, oz + 12 + k, Blocks.DARK_OAK_PLANKS);
            }
        for (int z = 26; z <= 39; z++) for (int x = 47; x <= 49; x++) put(ox + x, FY, oz + z, StudioBlocks.SUB_PATH);
        BlockPos back = new BlockPos(ox + 48, FY + 15, oz + 1);
        for (int y = 0; y < 2; y++) put(back.getX(), back.getY() + y, back.getZ(), ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.SOUTH).setValue(ExitDoor.PART, y));
        Studio.Data.get(level).addDoor(back, 3);
        box(ox + 47, FY + 15, oz, ox + 49, FY + 17, oz, Blocks.CONCRETE.black());
        put(back.getX(), back.getY(), back.getZ(), ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.SOUTH).setValue(ExitDoor.PART, 0));
        put(back.getX(), back.getY() + 1, back.getZ(), ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.SOUTH).setValue(ExitDoor.PART, 1));
        // the houses, two rows of four, and a streetlight
        int[] hx = {8, 28, 60, 78};
        for (int k = 0; k < 4; k++) {
            house(ox + hx[k], oz + 27, Direction.SOUTH, StudioBlocks.SUB_WALL, StudioBlocks.SUB_ROOF, StudioBlocks.SUB_PATH, Blocks.OAK_DOOR, false);
            house(ox + hx[k], oz + 50, Direction.NORTH, StudioBlocks.SUB_WALL, StudioBlocks.SUB_ROOF, StudioBlocks.SUB_PATH, Blocks.OAK_DOOR, false);
        }
        for (int y = 1; y <= 5; y++) put(ox + 46, FY + y, oz + 40, Blocks.IRON_BARS);
        put(ox + 46, FY + 6, oz + 40, Blocks.SEA_LANTERN);
    }

    /** A house 11 wide and 9 deep, its front door on the {@code facing} side (the way it looks out), a garden in front, a gabled roof. */
    private void house(int hx, int hz, Direction facing, Block wall, Block roof, Block path, Block doorBlock, boolean litWindows) {
        // work in the house's own frame: u along the front wall, v out from the back wall to the front, rotated to the world
        int W = 11, D = 9;
        for (int u = -1; u <= W; u++)
            for (int v = -1; v <= D; v++) {
                int[] p = local(hx, hz, facing, u, v, W, D);
                boolean edge = u == -1 || v == -1 || u == W || v == D;
                if (edge) continue;
                put(p[0], FY, p[1], Blocks.SPRUCE_PLANKS);
                for (int y = FY + 1; y <= FY + 4; y++) put(p[0], y, p[1], Blocks.AIR);
            }
        for (int u = 0; u < W; u++)
            for (int v = 0; v < D; v++) {
                if (u > 0 && u < W - 1 && v > 0 && v < D - 1) continue;
                int[] p = local(hx, hz, facing, u, v, W, D);
                for (int y = FY + 1; y <= FY + 4; y++) put(p[0], y, p[1], wall);
                put(p[0], FY + 1, p[1], StudioBlocks.SUB_TRIM == wall ? wall : wall);
            }
        // roof: layers across the width (the ridge runs front to back)
        for (int t = 0; t < 6; t++)
            for (int u = t - 1; u <= W - t; u++) {
                if (u < -1 || u > W) continue;
                for (int v = -1; v <= D; v++) {
                    int[] p = local(hx, hz, facing, u, v, W, D);
                    boolean gable = (v == 0 || v == D - 1) && u > t - 1 && u < W - t;
                    put(p[0], FY + 5 + t, p[1], (u == t - 1 || u == W - t || t == 5) ? roof : (gable ? wall : Blocks.AIR));
                }
            }
        // windows: two at the front, one each side
        int[][] wins = {{2, D - 1}, {W - 3, D - 1}, {0, 4}, {W - 1, 4}, {5, 0}};
        for (int[] wv : wins) {
            int[] p = local(hx, hz, facing, wv[0], wv[1], W, D);
            put(p[0], FY + 2, p[1], Blocks.GLASS_PANE);
            put(p[0], FY + 3, p[1], Blocks.GLASS_PANE);
        }
        // the front door
        int[] dp = local(hx, hz, facing, 5, D - 1, W, D);
        Direction dd = facing;
        put(dp[0], FY + 1, dp[1], doorBlock.defaultBlockState().setValue(DoorBlock.FACING, dd).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(dp[0], FY + 2, dp[1], doorBlock.defaultBlockState().setValue(DoorBlock.FACING, dd).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // a path from the door out to the street, a picket fence round the garden
        for (int v = D; v < D + 8; v++) { int[] p = local(hx, hz, facing, 5, v, W, D); put(p[0], FY, p[1], path); }
        for (int u = -1; u <= W; u++) {
            int[] p = local(hx, hz, facing, u, D + 7, W, D);
            if (u != 5) put(p[0], FY + 1, p[1], Blocks.OAK_FENCE);
        }
        for (int v = D; v <= D + 7; v++) for (int u : new int[]{-1, W}) { int[] p = local(hx, hz, facing, u, v, W, D); put(p[0], FY + 1, p[1], Blocks.OAK_FENCE); }
        // furnished but empty, and dusty
        int[] t = local(hx, hz, facing, 5, 4, W, D);
        put(t[0], FY + 1, t[1], Blocks.OAK_FENCE);
        put(t[0], FY + 2, t[1], Blocks.OAK_PRESSURE_PLATE);
        int[] sh = local(hx, hz, facing, 1, 1, W, D);
        put(sh[0], FY + 1, sh[1], Blocks.BOOKSHELF);
        put(sh[0], FY + 2, sh[1], Blocks.BOOKSHELF);
        int[] cw = local(hx, hz, facing, W - 2, 1, W, D);
        put(cw[0], FY + 4, cw[1], Blocks.COBWEB);
        int[] ch = local(hx, hz, facing, 4, 4, W, D);
        put(ch[0], FY + 1, ch[1], Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing.getOpposite()));
    }

    /** House frame to world: u along the front wall, v from the back wall (0) toward the front (D-1) and beyond. */
    private static int[] local(int hx, int hz, Direction facing, int u, int v, int W, int D) {
        return switch (facing) {
            case SOUTH -> new int[]{hx + u, hz + v};                 // the front looks south: v grows with z
            case NORTH -> new int[]{hx + W - 1 - u, hz + D - 1 - v}; // the front looks north
            case EAST -> new int[]{hx + v, hz + W - 1 - u};
            default -> new int[]{hx + D - 1 - v, hz + u};
        };
    }

    // ------------------------------------------------------------------ the Red Street

    /** Builds the Red Street if it isn't built, remakes what changes with the loop, and returns the start of the street. */
    public BlockPos street(int loop) {
        Studio.Data data = Studio.Data.get(level);
        int ox = Studio.STREET_X, oz = 0;
        if (!data.hasKey("street")) {
            data.addKey("street");
            buildStreet(ox, oz);
        }
        varyStreet(ox, oz, loop);
        redden(ox, oz);
        return new BlockPos(ox + 4, FY + 1, oz);
    }

    /** The street's atmosphere: its chunks get the red_street biome (red fog and sky), so everything in it is seen through red; the blocks keep their own colours. */
    private void redden(int ox, int oz) {
        var biome = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
                        net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "red_street")));
        if (biome.isEmpty()) return;
        List<net.minecraft.world.level.chunk.ChunkAccess> done = new ArrayList<>();
        for (int cx = (ox - 16) >> 4; cx <= (ox + 120) >> 4; cx++)
            for (int cz = (oz - 48) >> 4; cz <= (oz + 48) >> 4; cz++) {
                net.minecraft.world.level.chunk.LevelChunk ch = level.getChunk(cx, cz);
                if (ch.getNoiseBiome(0, 0, 0).is(biome.get())) continue;                  // already red
                ch.fillBiomesFromNoise((x, y, z) -> biome.get());
                ch.markUnsaved();
                done.add(ch);
            }
        if (!done.isEmpty()) level.getChunkSource().chunkMap.resendBiomesForChunks(done);
    }

    private static final int[] HX = {14, 40, 66};

    private void buildStreet(int ox, int oz) {
        int L = 100;
        box(ox, FY, oz - 30, ox + L + 8, FY, oz + 30, StudioBlocks.STREET_GRASS);
        box(ox, FY + 40, oz - 30, ox + L + 8, FY + 40, oz + 30, Blocks.CONCRETE.black());          // the sky: a high black ceiling dotted with stars
        Random r = new Random(mix(seed, 5, 5, 5));
        for (int k = 0; k < 520; k++) put(ox + 1 + r.nextInt(L + 6), FY + 40, oz - 29 + r.nextInt(59), StudioBlocks.STREET_STAR);
        box(ox, FY + 1, oz - 30, ox + L + 8, FY + 39, oz - 30, Blocks.CONCRETE.black());
        box(ox, FY + 1, oz + 30, ox + L + 8, FY + 39, oz + 30, Blocks.CONCRETE.black());
        box(ox, FY + 1, oz - 30, ox, FY + 39, oz + 30, Blocks.CONCRETE.black());
        // the huge wall at the end, with the tunnel
        box(ox + 96, FY + 1, oz - 30, ox + 103, FY + 39, oz + 30, Blocks.CONCRETE.black());
        box(ox + 96, FY + 1, oz - 3, ox + 103, FY + 5, oz + 2, Blocks.AIR);
        box(ox + 102, FY + 1, oz - 3, ox + 103, FY + 5, oz + 2, Blocks.CONCRETE.black());      // the tunnel is a dead end the dark hides
        BlockState v = StudioBlocks.VOID.defaultBlockState().setValue(StudioBlocks.Void.KIND, 1);
        for (int z = -3; z <= 2; z++) for (int y = FY + 1; y <= FY + 5; y++) put(ox + 100, y, oz + z, v);
        box(ox + 96, FY, oz - 3, ox + 103, FY, oz + 2, StudioBlocks.STREET_ROAD);
        // road, pavements
        box(ox + 1, FY, oz - 4, ox + 95, FY, oz + 3, StudioBlocks.STREET_ROAD);
        box(ox + 1, FY, oz - 7, ox + 95, FY, oz - 5, StudioBlocks.STREET_PAVEMENT);
        box(ox + 1, FY, oz + 4, ox + 95, FY, oz + 6, StudioBlocks.STREET_PAVEMENT);
        for (int x = 1; x < 96; x++) { put(ox + x, FY, oz - 1, StudioBlocks.STREET_ROAD_LINE); put(ox + x, FY, oz, StudioBlocks.STREET_ROAD_LINE); }
        // the way back: a door in the west wall
        BlockPos back = new BlockPos(ox, FY + 1, oz - 1);
        for (int y = 0; y < 2; y++) put(back.getX(), back.getY() + y, back.getZ(), ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.EAST).setValue(ExitDoor.PART, y));
        Studio.Data.get(level).addDoor(back, 3);
        // fences, houses (three a side), a hydrant and mailboxes, glowing trees
        for (int x = 2; x < 95; x++) { put(ox + x, FY + 1, oz - 8, Blocks.OAK_FENCE); put(ox + x, FY + 1, oz + 7, Blocks.OAK_FENCE); }
        for (int k = 0; k < 3; k++) {
            house(ox + HX[k], oz - 23, Direction.SOUTH, StudioBlocks.STREET_WALL, StudioBlocks.STREET_ROAD, StudioBlocks.STREET_PATH, Blocks.IRON_DOOR, true);
            house(ox + HX[k], oz + 14, Direction.NORTH, StudioBlocks.STREET_WALL, StudioBlocks.STREET_ROAD, StudioBlocks.STREET_PATH, Blocks.IRON_DOOR, true);
            // the back door of every house: the stage door stair up to Level 0
            for (int s = 0; s < 2; s++) {
                int[] bd = local(ox + HX[k], k < 0 ? 0 : oz - 23, Direction.SOUTH, 5, 0, 11, 9);
                put(bd[0], FY + 1 + s, bd[1], ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.SOUTH).setValue(ExitDoor.PART, s));
            }
            put(ox + HX[k] + 5, FY + 3, oz - 23, ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.SOUTH).setValue(ExitDoor.PART, 2));
            for (int s = 0; s < 2; s++) {
                int[] bd = local(ox + HX[k], oz + 14, Direction.NORTH, 5, 0, 11, 9);
                put(bd[0], FY + 1 + s, bd[1], ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.NORTH).setValue(ExitDoor.PART, s));
            }
            put(ox + HX[k] + 5, FY + 3, oz + 22, ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.NORTH).setValue(ExitDoor.PART, 2));
            put(ox + HX[k] + 9, FY + 1, oz - 9, Blocks.CONCRETE.red());                      // mailbox
            put(ox + HX[k] + 9, FY + 1, oz + 8, Blocks.CONCRETE.red());
            tree(ox + HX[k] + 2, oz - 11);
            tree(ox + HX[k] + 8, oz + 11);
        }
        put(ox + 30, FY + 1, oz + 5, Blocks.CONCRETE.red());                                   // a fire hydrant
        put(ox + 30, FY + 2, oz + 5, Blocks.CONCRETE_POWDER.red());
        // unseen red-ish light, evenly
        BlockState lt = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 7);
        for (int x = 4; x < 100; x += 8) for (int z = -20; z <= 20; z += 8) put(ox + x, FY + 7, oz + z, lt);
    }

    private void tree(int x, int z) {
        for (int y = 1; y <= 4; y++) put(x, FY + y, z, Blocks.DARK_OAK_LOG);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 0; dy < 3; dy++)
            if (Math.abs(dx) + Math.abs(dz) + dy <= 3) put(x + dx, FY + 5 + dy, z + dz, StudioBlocks.STREET_LEAVES);
    }

    /** What changes each time through the tunnel: which house's door is open, which streetlights are out, which windows are lit, a figure, the gates. */
    private void varyStreet(int ox, int oz, int loop) {
        Random r = new Random(mix(seed, loop, 9, 9));
        int open = r.nextInt(6);
        for (int k = 0; k < 6; k++) {
            boolean north = k < 3;
            int hx = ox + HX[k % 3];
            Direction f = north ? Direction.SOUTH : Direction.NORTH;
            int[] dp = local(hx, north ? oz - 23 : oz + 14, f, 5, 8, 11, 9);
            BlockState door = (k == open ? Blocks.OAK_DOOR : Blocks.IRON_DOOR).defaultBlockState().setValue(DoorBlock.FACING, f);
            if (k == open) door = door.setValue(DoorBlock.OPEN, true);
            put(dp[0], FY + 1, dp[1], door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            put(dp[0], FY + 2, dp[1], door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            // a gate in the fence in front of every house, open now and then (always for the open house)
            int gz = north ? oz - 8 : oz + 7;
            put(hx + 5, FY + 1, gz, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, f).setValue(FenceGateBlock.OPEN, k == open || r.nextInt(5) == 0));
            // two windows lit now and then; with a figure standing in one, from the second time round
            for (int wv = 0; wv < 2; wv++) {
                int[] wp = local(hx, north ? oz - 23 : oz + 14, f, wv == 0 ? 2 : 8, 8, 11, 9);
                boolean lit = r.nextInt(3) == 0;
                put(wp[0], FY + 2, wp[1], lit ? Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true) : Blocks.GLASS_PANE.defaultBlockState());
                put(wp[0], FY + 3, wp[1], Blocks.GLASS_PANE);
                int[] fp = local(hx, north ? oz - 23 : oz + 14, f, wv == 0 ? 2 : 8, 7, 11, 9);
                boolean figure = lit && loop >= 1 && r.nextInt(2) == 0;
                put(fp[0], FY + 1, fp[1], figure ? Blocks.CONCRETE.black() : Blocks.AIR);
                put(fp[0], FY + 2, fp[1], figure ? Blocks.CONCRETE.black() : Blocks.AIR);
                put(fp[0], FY + 3, fp[1], figure ? Blocks.CONCRETE.black() : Blocks.AIR);
            }
        }
        // streetlights, on both pavements, more of them out each time
        double out = Math.min(0.7, 0.12 * loop);
        for (int x = 8; x < 95; x += 14)
            for (int side = 0; side < 2; side++) {
                int z = oz + (side == 0 ? -6 : 5);
                for (int y = 1; y <= 5; y++) put(ox + x, FY + y, z, Blocks.IRON_BARS);
                put(ox + x, FY + 6, z, r.nextDouble() < out ? Blocks.IRON_BARS.defaultBlockState() : StudioBlocks.STREET_STAR.defaultBlockState());
            }
    }
}
