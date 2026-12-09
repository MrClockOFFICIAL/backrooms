package net.lal.backrooms.clock;

import java.util.Random;

import net.lal.backrooms.Landmarks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The Clockwork Suburbs' utility tunnels: a 3 x 3 passage under every street (y {@code GROUND-8} floor), lined with pipes, cable trays,
 * junction boxes, valves, vents, signs, hazard stripes, puddles, drains, rust and moss, with a few dead lamps; rooms off it (pump,
 * transformer, workshop, break, storage, and small hiding rooms), a side branch that ends in a junction chamber or a dead end, and
 * manholes up to the road. All from custom blocks (tools/make_suburb.py). Built per cell along its two low edges (x = cell x, z = cell z).
 */
final class Tunnels {
    private Tunnels() {}

    static final int FL = Suburb.GROUND - 8;

    /** A frame on one line: {@code line} 0 runs along z at the cell's x, 1 along x at its z; t is along it, d across it (positive to one side). */
    private static final class Ln {
        final ServerLevel L;
        final int x0, z0, line;

        Ln(ServerLevel L, int x0, int z0, int line) {
            this.L = L; this.x0 = x0; this.z0 = z0; this.line = line;
        }

        BlockPos at(int t, int d, int y) {
            return line == 0 ? new BlockPos(x0 + d, y, z0 + t) : new BlockPos(x0 + t, y, z0 + d);
        }

        void set(int t, int d, int y, BlockState s) {
            L.setBlock(at(t, d, y), s, 2);
        }

        void set(int t, int d, int y, Block b) {
            set(t, d, y, b.defaultBlockState());
        }

        void fill(int t1, int d1, int y1, int t2, int d2, int y2, Block b) {
            for (int t = t1; t <= t2; t++) for (int d = d1; d <= d2; d++) for (int y = y1; y <= y2; y++) set(t, d, y, b);
        }

        /** Looks along the tunnel. */
        Direction along() {
            return line == 0 ? Direction.SOUTH : Direction.EAST;
        }

        /** Faces across the tunnel (towards the positive side). */
        Direction across() {
            return line == 0 ? Direction.EAST : Direction.SOUTH;
        }

        Direction.Axis axisAlong() {
            return line == 0 ? Direction.Axis.Z : Direction.Axis.X;
        }
    }

    private static Block air() {
        return Blocks.AIR;
    }

    private static Block wall() {
        return ClockBlocks.TUNNEL_WALL;
    }

    static void build(ServerLevel L, int x0, int z0, long seed) {
        for (int line = 0; line < 2; line++) {
            Ln n = new Ln(L, x0, z0, line);
            Random r = new Random(seed * 7 + x0 * 31L + z0 * 17L + line);
            corridor(n, r);
            SuburbData.get(L).addPoint("tunnelpt", n.at(20, 0, FL + 1));
            SuburbData.get(L).addPoint("tunnelpt", n.at(54, 0, FL + 1));
            int ta = r.nextInt(6);
            room(n, r, 16, ta);
            room(n, r, 46, (ta + 1 + r.nextInt(5)) % 6);
            branch(n, r, 30, 8 + r.nextInt(7), r.nextBoolean());
        }
    }

    // ------------------------------------------------------------------ the corridor

    private static void corridor(Ln n, Random r) {
        boolean secondPipe = r.nextInt(3) != 0, tray = r.nextInt(3) != 0;
        for (int t = 0; t < Suburb.CELL; t++) {
            for (int d = -2; d <= 2; d++)
                for (int y = FL; y <= FL + 4; y++) {
                    boolean in = Math.abs(d) <= 1 && y > FL && y < FL + 4;
                    Block b;
                    if (in) b = air();
                    else if (y == FL && Math.abs(d) <= 1) b = floorBlock(r, t, d);
                    else if (Math.abs(d) == 2 && y > FL && y < FL + 4) b = wallBlock(r, t, d, y);
                    else b = wall();
                    n.set(t, d, y, b);
                }
            if (t % 8 == 4) n.set(t, 0, FL + 4, r.nextInt(7) == 0 ? ClockBlocks.tunnel("light_dead") : ClockBlocks.TUNNEL_LIGHT);
            // pipes along the wall at the ceiling; sometimes a second run on the other wall; a cable tray along the ceiling
            n.set(t, -1, FL + 3, ClockBlocks.TUNNEL_PIPE.defaultBlockState().setValue(ClockBlocks.PipeBlock.AXIS, n.axisAlong()));
            if (secondPipe) n.set(t, 1, FL + 3, ClockBlocks.TUNNEL_PIPE.defaultBlockState().setValue(ClockBlocks.PipeBlock.AXIS, n.axisAlong()));
            if (tray && t % 16 != 4) n.set(t, 0, FL + 3, ClockBlocks.TUNNEL_TRAY.defaultBlockState().setValue(ClockBlocks.PipeBlock.AXIS, n.axisAlong()));
            if (t % 5 == 2 && r.nextInt(3) == 0) n.set(t, r.nextBoolean() ? -1 : 1, FL + 1, ClockBlocks.tunnel("crate"));   // a crate left by the wall
            if (t % 32 == 10) manhole(n);
        }
    }

    private static Block floorBlock(Random r, int t, int d) {
        if (t < 3 || t > Suburb.CELL - 4) return ClockBlocks.tunnel("floor_hazard");     // the crossing
        if (t % 16 == 8 && d == 0) return ClockBlocks.tunnel("drain");
        if (r.nextInt(14) == 0) return ClockBlocks.tunnel("puddle");
        return ClockBlocks.TUNNEL_FLOOR;
    }

    private static Block wallBlock(Random r, int t, int d, int y) {
        if (t % 16 == 0 && y == FL + 2) return ClockBlocks.tunnel(d > 0 ? "wall_sign_a" : "wall_sign_b");
        if (t % 24 == 12 && y == FL + 2) return ClockBlocks.tunnel("wall_warning");
        int roll = r.nextInt(100);
        if (y == FL + 1 && roll < 8) return ClockBlocks.tunnel("wall_hazard");
        if (y == FL + 1 && roll < 16) return ClockBlocks.tunnel("wall_moss");
        if (y == FL + 2 && roll < 5) return ClockBlocks.tunnel("wall_panel");
        if (y == FL + 2 && roll < 8) return ClockBlocks.tunnel("valve");
        if (y == FL + 3 && roll < 5) return ClockBlocks.tunnel("vent");
        if (roll < 16) return ClockBlocks.tunnel("wall_rust");
        return wall();
    }

    private static void manhole(Ln n) {
        Direction face = n.line == 0 ? Direction.WEST : Direction.NORTH;
        int t = 10;
        for (int y = FL + 1; y < Suburb.GROUND; y++) {
            n.set(t, 2, y, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, face));
        }
        n.set(t, 2, Suburb.GROUND, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF, Half.TOP));
        if (n.line == 1) return;
    }

    // ------------------------------------------------------------------ rooms off the tunnel

    /** A room on the positive side: interior t+1..t+5, d 3..10, floor FL, 4 high; the door is in the tunnel wall at d = 2. */
    private static void room(Ln n, Random r, int t0, int type) {
        for (int t = t0; t <= t0 + 6; t++)
            for (int d = 2; d <= 11; d++)
                for (int y = FL; y <= FL + 5; y++) {
                    boolean inside = t > t0 && t < t0 + 6 && d >= 3 && d <= 10 && y > FL && y < FL + 5;
                    n.set(t, d, y, inside ? air() : (y == FL ? ClockBlocks.TUNNEL_FLOOR : wall()));
                }
        n.set(t0 + 3, 7, FL + 5, ClockBlocks.TUNNEL_LIGHT);
        // the door, with a lamp over it, and a hazard stripe on the floor outside
        n.set(t0 + 3, 2, FL + 1, air()); n.set(t0 + 3, 2, FL + 2, air());
        BlockState dr = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, n.line == 0 ? Direction.WEST : Direction.NORTH);
        n.set(t0 + 3, 2, FL + 1, dr.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        n.set(t0 + 3, 2, FL + 2, dr.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        n.set(t0 + 3, 1, FL, ClockBlocks.tunnel("floor_hazard"));
        for (int d = 3; d <= 10; d++) n.set(t0 + 2, d, FL, ClockBlocks.TUNNEL_FLOOR);
        Block crate = ClockBlocks.tunnel("crate"), panel = ClockBlocks.tunnel("wall_panel"), valve = ClockBlocks.tunnel("valve");
        switch (type) {
            case 0 -> {                                                                     // pump room: a basin, pumps, valves, a pipe across
                for (int t = t0 + 2; t <= t0 + 4; t++) for (int d = 8; d <= 10; d++) n.set(t, d, FL, Blocks.WATER);
                for (int t = t0 + 1; t <= t0 + 5; t++) n.set(t, 11, FL + 2, t % 2 == 0 ? valve : panel);
                n.fill(t0 + 2, 4, FL + 1, t0 + 2, 5, FL + 2, Blocks.IRON_BLOCK);
                n.fill(t0 + 4, 4, FL + 1, t0 + 4, 5, FL + 2, Blocks.IRON_BLOCK);
                n.fill(t0 + 1, 4, FL + 4, t0 + 5, 4, FL + 4, ClockBlocks.TUNNEL_PIPE);
                n.set(t0 + 3, 6, FL + 1, Blocks.CAULDRON);
            }
            case 1 -> {                                                                     // transformer room: iron and copper, panels, hazard floor
                n.fill(t0 + 2, 5, FL + 1, t0 + 4, 7, FL + 2, Blocks.IRON_BLOCK);
                n.set(t0 + 3, 6, FL + 3, Blocks.END_ROD);
                for (int t = t0 + 1; t <= t0 + 5; t++) { n.set(t, 11, FL + 2, panel); n.set(t, 11, FL + 3, panel); n.set(t, 4, FL, ClockBlocks.tunnel("floor_hazard")); }
            }
            case 2 -> {                                                                     // workshop: benches, an anvil, tools, crates
                n.set(t0 + 1, 5, FL + 1, Blocks.CRAFTING_TABLE); n.set(t0 + 1, 6, FL + 1, Blocks.ANVIL); n.set(t0 + 1, 7, FL + 1, Blocks.GRINDSTONE); n.set(t0 + 1, 8, FL + 1, Blocks.SMITHING_TABLE);
                n.fill(t0 + 5, 4, FL + 1, t0 + 5, 6, FL + 2, crate);
                n.set(t0 + 5, 9, FL + 1, Blocks.BARREL); n.set(t0 + 3, 11, FL + 2, panel);
            }
            case 3 -> {                                                                     // break room: a table, chairs, a couch, lockers, a notice board
                n.set(t0 + 3, 7, FL + 1, Blocks.OAK_FENCE); n.set(t0 + 3, 7, FL + 2, Blocks.OAK_PRESSURE_PLATE);
                n.set(t0 + 2, 7, FL + 1, Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, n.along().getOpposite()));
                n.set(t0 + 4, 7, FL + 1, Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, n.along()));
                n.fill(t0 + 1, 10, FL + 1, t0 + 5, 10, FL + 1, Blocks.WOOL.pick(DyeColor.GRAY));
                n.set(t0 + 5, 4, FL + 1, Blocks.BARREL); n.set(t0 + 5, 4, FL + 2, Blocks.BARREL); n.set(t0 + 5, 5, FL + 1, Blocks.BARREL); n.set(t0 + 5, 5, FL + 2, Blocks.BARREL);
                n.set(t0 + 1, 4, FL + 1, Blocks.CAULDRON); n.set(t0 + 1, 11, FL + 2, Blocks.LECTERN);
            }
            case 4 -> {                                                                     // storage: stacked crates and shelves
                for (int t = t0 + 1; t <= t0 + 5; t += 2) for (int d = 4; d <= 9; d += 2) n.fill(t, d, FL + 1, t, d, FL + 1 + r.nextInt(3), crate);
                n.fill(t0 + 1, 10, FL + 1, t0 + 5, 10, FL + 2, Blocks.BOOKSHELF);
            }
            default -> {                                                                    // a hiding room: lockers and crates to crouch behind, a vent
                n.fill(t0 + 1, 8, FL + 1, t0 + 2, 10, FL + 2, crate);
                n.fill(t0 + 4, 9, FL + 1, t0 + 5, 10, FL + 2, Blocks.BARREL);
                n.set(t0 + 3, 11, FL + 3, ClockBlocks.tunnel("vent"));
                Landmarks.add(n.L, "tunnel_hide", n.at(t0 + 3, 6, FL + 1));
                SuburbData.get(n.L).addPoint("hide", n.at(t0 + 3, 7, FL + 1));
            }
        }
    }

    // ------------------------------------------------------------------ a side branch

    /** A branch tunnel off the positive side at t0, {@code len} long: ends in a 7 x 7 junction chamber, or a dead end blocked by crates. */
    private static void branch(Ln n, Random r, int t0, int len, boolean chamber) {
        for (int d = 2; d <= 2 + len; d++)
            for (int t = t0 - 2; t <= t0 + 2; t++)
                for (int y = FL; y <= FL + 4; y++) {
                    boolean in = Math.abs(t - t0) <= 1 && y > FL && y < FL + 4;
                    n.set(t, d, y, in ? air() : (y == FL && Math.abs(t - t0) <= 1 ? ClockBlocks.TUNNEL_FLOOR : (r.nextInt(9) == 0 && y < FL + 4 ? ClockBlocks.tunnel("wall_rust") : wall())));
                }
        n.set(t0, 2, FL + 3, air());
        for (int d = 3; d <= 2 + len; d += 4) n.set(t0, d, FL + 4, ClockBlocks.TUNNEL_LIGHT);
        for (int d = 3; d <= 2 + len; d++) n.set(t0 - 1, d, FL + 3, ClockBlocks.TUNNEL_PIPE.defaultBlockState().setValue(ClockBlocks.PipeBlock.AXIS, n.line == 0 ? Direction.Axis.X : Direction.Axis.Z));
        if (chamber) {
            int d0 = 3 + len;
            for (int t = t0 - 4; t <= t0 + 4; t++)
                for (int d = d0; d <= d0 + 8; d++)
                    for (int y = FL; y <= FL + 6; y++) {
                        boolean in = Math.abs(t - t0) < 4 && d > d0 && d < d0 + 8 && y > FL && y < FL + 6;
                        n.set(t, d, y, in ? air() : (y == FL ? ClockBlocks.TUNNEL_FLOOR : wall()));
                    }
            n.fill(t0 - 3, d0 + 1, FL + 1, t0 - 3, d0 + 1, FL + 5, Blocks.IRON_BLOCK);      // four pillars
            n.fill(t0 + 3, d0 + 1, FL + 1, t0 + 3, d0 + 1, FL + 5, Blocks.IRON_BLOCK);
            n.fill(t0 - 3, d0 + 7, FL + 1, t0 - 3, d0 + 7, FL + 5, Blocks.IRON_BLOCK);
            n.fill(t0 + 3, d0 + 7, FL + 1, t0 + 3, d0 + 7, FL + 5, Blocks.IRON_BLOCK);
            n.set(t0, d0 + 4, FL + 6, ClockBlocks.TUNNEL_LIGHT);
            n.set(t0, d0 + 8, FL + 3, ClockBlocks.tunnel("wall_panel")); n.set(t0 - 2, d0 + 8, FL + 2, ClockBlocks.tunnel("valve")); n.set(t0 + 2, d0 + 8, FL + 2, ClockBlocks.tunnel("valve"));
            n.fill(t0 - 1, d0 + 4, FL + 1, t0 + 1, d0 + 4, FL, ClockBlocks.tunnel("drain"));
            n.set(t0, d0 + 1, FL, ClockBlocks.tunnel("floor_hazard"));
        } else {
            n.fill(t0 - 1, 1 + len, FL + 1, t0 + 1, 2 + len, FL + 2, ClockBlocks.tunnel("crate"));   // a dead end
            n.set(t0, len, FL + 3, ClockBlocks.tunnel("wall_warning"));
        }
    }
}
