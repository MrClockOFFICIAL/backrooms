package net.lal.backrooms.pipes;

import static net.lal.backrooms.pipes.PipeBlocks.*;

import net.lal.backrooms.pipes.Maze.Kind;
import net.lal.backrooms.pipes.Maze.Plan;
import net.lal.backrooms.pipes.Maze.Seg;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The two big places: the dig, and the flooded garage with the one under it. Both run along x, in the middle of their stretch. */
final class Places {
    private Places() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), WATER = Blocks.WATER.defaultBlockState();

    static Seg seg(Plan p) { return p.segs.stream().filter(s -> s.kind() == p.special).findFirst().orElseThrow(); }

    /** What's there, or null where the place isn't (the tunnels that open into it are the maze's). */
    static BlockState at(Plan p, int x, int z, int ly) {
        Seg s = seg(p);
        int lane = z - s.line(), t = x - s.from(), end = s.to() - s.from();
        return p.special == Kind.DIG ? dig(p, s, x, z, lane, t, end, ly) : garage(p, s, x, z, lane, t, end, ly);
    }

    /** Whether a tunnel opens onto the place at this x, on one side of it (or within {@code by} of there). */
    private static boolean opens(Plan p, Seg s, int x, int sign, int by) {
        for (int a = Math.max(x - by, s.from()); a <= Math.min(x + by, s.to()); a++) if (p.at(a, s.line() + sign * (s.kind().half + 1)) != 0) return true;
        return false;
    }

    // ------------------------------------------------------------------ the dig

    private static BlockState dig(Plan p, Seg s, int x, int z, int lane, int t, int end, int ly) {
        int side = Maze.dice(2, p.seed, s.id(), 90) * 2 - 1, q = lane * side;                                  // q: -4 at the block wall, 4 among the posts
        long salt = s.id();
        if (Math.abs(lane) > 4 || t < 0 || t > end) {
            if (Math.abs(lane) > 5 || t < -1 || t > end + 1 || p.at(x, z) != 0 || ly < 0 || ly > 6) return null;
            boolean across = Math.abs(lane) <= 4;
            return Dress.mural(q == -5 ? BLOCKWALL : DIRT, salt, across ? z : x, ly);
        }
        if (ly == -1) return Dress.mural(MUD, salt, x, z);
        if (ly == 7) return Dress.mural(CONCRETE, salt, x, z);
        if (ly < 0 || ly > 7) return null;
        Direction.Axis X = Direction.Axis.X;
        if (ly == 6) return Math.floorMod(t, 5) == 2 ? GIRDER.defaultBlockState().setValue(AXIS, X) : AIR;
        if (q == 4) {
            boolean clear = opens(p, s, x, side, 0);
            int m = Math.floorMod(t, 4);
            if (ly == 4) return GIRDER.defaultBlockState().setValue(AXIS, Direction.Axis.Z);
            if (clear || ly > 4) return AIR;
            return m == 0 || ly < 2 ? Dress.mural(SPRAY, salt, x, ly) : AIR;
        }
        if (ly == 5 && q == 2 || ly == 4 && q == 3) return BIG_PIPE.defaultBlockState().setValue(AXIS, X);
        if (ly == 5 && lane == 0 && Math.floorMod(t, 10) == 5) return WORK_LIGHT.defaultBlockState().setValue(LIT, Maze.unit(salt, t, 91) < .8);
        if (ly == 0) {
            int from = q < 0 ? q + 4 : 3 - q;                                                                 // heaps along both sides, lower towards the middle
            double h = (q < 0 ? 7.5 : 4.5) - from * 2.6 + 1.7 * (Maze.unit(salt, t, q, 92) + Maze.unit(salt, t / 5, 98) - 1);
            if (opens(p, s, x, q < 0 ? -side : side, 2) || t < 3 || t > end - 3) h = Math.min(h, 1.4);
            if (h >= 1 && (q <= -2 || q >= 2)) return HEAP.defaultBlockState().setValue(BlockStateProperties.LAYERS, Math.min(8, (int) h));
            int machine = end * 2 / 3;
            if (lane == 0 && t == machine) return MACHINE.defaultBlockState().setValue(FACING, Direction.WEST);
            if (q == -1 && (t == 6 || t == 8 || t == machine + 5)) return MARKER.defaultBlockState().setValue(FACING, t == 6 ? Direction.EAST : Direction.SOUTH).setValue(HALF_LOOK, t == 6 ? 1 : 0);
        }
        return AIR;
    }

    // ------------------------------------------------------------------ the flooded garage

    /** Where the water comes up: the corner of a 2 x 2 hole in the garage's floor. */
    static int[] well(Plan p) {
        Seg s = seg(p);
        return new int[]{(s.from() + s.to()) / 2 - 4 + Maze.dice(8, s.id(), 93), s.line() - 1};
    }

    private static BlockState garage(Plan p, Seg s, int x, int z, int lane, int t, int end, int ly) {
        long salt = s.id();
        int out = Math.abs(lane), sign = lane > 0 ? 1 : -1;
        int[] w = well(p);
        boolean hole = (x == w[0] || x == w[0] + 1) && (z == w[1] || z == w[1] + 1);
        if (ly <= -2) {                                                                                         // the garage below: water up to its ceiling, and only the one way in
            if (ly < -6) return null;
            boolean in = out <= 4 && t >= 3 && t <= end - 3;
            if (ly == -2) return hole ? WATER : in || out <= 9 ? Dress.mural(FLOOR, salt, x, z) : null;
            if (out > 5 || t < 2 || t > end - 2) return null;
            if (ly == -6) return Dress.mural(FLOOR, salt + 1, x, z);
            if (!in) return out == 5 && Math.floorMod(t, 5) != 0 && t > 2 && t < end - 2 ? Dress.mural(PipeBlocks.GARAGE, salt + 2, x, ly + 6) : Dress.mural(CONCRETE, salt, out == 5 ? x : z, ly);
            return Math.floorMod(t, 5) == 0 && out == 4 ? Dress.mural(CONCRETE, salt, x, ly) : WATER;
        }
        if (ly > 4 || out > 9 || t < -1 || t > end + 1) return null;
        int bay = Math.floorDiv(t, 5), r = Math.floorMod(t, 5);
        boolean ends = t < 0 || t > end;
        if (out > 5) {                                                                                          // behind the doors
            if (ends || !openBay(p, s, bay, sign, end)) return null;
            if (r == 0 || out == 9) return ly == 4 ? null : Dress.mural(CONCRETE, salt, out == 9 ? x : z, ly);
            if (ly == 4) return Dress.mural(PAINT, salt, x, z);
            if (ly == -1) return WATER;
            if (ly == 0 && out == 8 && Maze.unit(salt, t, sign, 94) < .4) return CARTON.defaultBlockState().setValue(FACING, sign > 0 ? Direction.NORTH : Direction.SOUTH).setValue(HALF_LOOK, 0);
            return AIR;
        }
        if (ends) return p.at(x, z) != 0 ? null : ly == 4 ? null : Dress.mural(WARM, salt, z, ly);
        if (ly == 4) return Dress.mural(PAINT, salt, x, z);
        if (out == 5) {                                                                                         // the row of doors
            if (opens(p, s, x, sign, 0)) return ly == -1 ? Dress.mural(FLOOR, salt, x, z) : AIR;
            if (r == 0 || t == end) return Dress.mural(WARM, salt, x, ly);
            if (!openBay(p, s, bay, sign, end)) return Dress.mural(PipeBlocks.GARAGE, salt + bay * 7L, x, ly + 1);
            if (ly == -1) return WATER;
            if (Maze.unit(salt, bay, sign, 95) < .5 && r <= 2 && ly >= 1) return ly == 3 ? AIR : CLOTH.defaultBlockState().setValue(FACING, sign > 0 ? Direction.NORTH : Direction.SOUTH).setValue(HALF, ly == 2 ? 1 : 0);
            return AIR;
        }
        if (ly == -1) return WATER;
        if (ly == 3) {
            if (Math.floorMod(t, 6) == 3 && lane == 0) return STRIP.defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(LIT, Maze.unit(salt, t, 96) < .85);
            if (Math.floorMod(t, 6) == 0) return BEAM.defaultBlockState().setValue(AXIS, Direction.Axis.X);
            return lane == 3 || lane == -2 ? OVERHEAD.defaultBlockState().setValue(ALONG_X, lane == 3 ? 7 : 6).setValue(HUNG, Math.floorMod(t, 4) == 1) : AIR;
        }
        if (ly == 2 && t == end && lane == -3 && p.at(x + 1, z) == 0) return RED_LAMP.defaultBlockState().setValue(FACING, Direction.WEST);
        if (ly == 0 && x == w[0] && z == w[1]) return UPWELLING.defaultBlockState();
        if (ly == 0 && lane == 0 && Math.floorMod(t, 6) == 3 && Maze.unit(salt, t, 96) < .85) return GLINT.defaultBlockState().setValue(AXIS, Direction.Axis.X);
        return AIR;
    }

    /** One bay in three stands open. Never where a tunnel comes in, nor next to one. */
    private static boolean openBay(Plan p, Seg s, int bay, int sign, int end) {
        int a = s.from() + bay * 5;
        if (bay < 0 || bay * 5 + 5 > end || Maze.unit(s.id(), bay, sign, 97) > .4) return false;
        for (int x = a; x <= a + 5; x++) if (opens(p, s, x, sign, 1)) return false;
        return true;
    }
}
