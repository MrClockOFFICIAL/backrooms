package net.lal.backrooms.pipes;

import static net.lal.backrooms.pipes.PipeBlocks.*;

import net.lal.backrooms.pipes.Maze.Kind;
import net.lal.backrooms.pipes.Maze.Node;
import net.lal.backrooms.pipes.Maze.Plan;
import net.lal.backrooms.pipes.Maze.Seg;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What's in a tunnel, a block at a time. Everything goes by the line a tunnel runs on, so pipes keep their places through crossings and on into the next tunnel; where they can't
 * go on (another tunnel opens there), they go into a concrete pier. No pipe ends in the air.
 */
public final class Dress {
    private Dress() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    // ------------------------------------------------------------------ walls, floors and ceilings

    static BlockState mural(Block b, long salt, int along, int up) {
        return b.defaultBlockState().setValue(A, Math.floorMod(along, 4)).setValue(B, Math.floorMod(up, 4)).setValue(V, Maze.dice(2, salt, Math.floorDiv(along, 4), Math.floorDiv(up, 4)));
    }

    /** Below the feet (ly -1) and above the head. */
    static BlockState flat(Plan p, int c, int x, int z, int ly) {
        Kind k = p.kindOf(c);
        if (ly < 0) return mural(FLOOR, p.seed + p.d, x, z);
        return mural(k == Kind.SQUEEZE ? PAINT : k == Kind.WARM ? WARM : CONCRETE, p.seed - p.d, x, z);
    }

    static BlockState wall(Plan p, int c, int x, int z, int ly) {
        boolean along;
        Block b;
        if (c > 0) {
            Seg s = p.seg(c);
            along = s.alongX();
            if (!p.rooms.isEmpty() && p.rooms.getFirst().what() == Rooms.What.MILL && p.rooms.getFirst().off() == s) return Rooms.brick(x, ly, z);
            int across = (along ? z : x) - s.line();
            boolean big = across * p.side(s) > 0;
            if (Math.abs(across) <= s.kind().half) along = !along;                                             // (the wall a tunnel ends at)
            b = switch (s.kind()) {
                case STEAM -> big ? CONCRETE : PLASTER;
                case DARK -> big ? BRICK : PLASTER;
                case WARM -> WARM;
                case SQUEEZE -> big ? WARM : WHITE;
                case DIG, GARAGE -> CONCRETE;
            };
        } else {
            Node n = p.node(c);
            along = Math.abs(z - n.z) > n.half;
            b = switch (n.kind) { case STEAM -> PLASTER; case DARK -> BRICK; case WARM -> WARM; default -> WHITE; };
        }
        return mural(b, Maze.mix(p.seed, along ? z : x, p.d, along ? 1 : 0), along ? x : z, ly);
    }

    // ------------------------------------------------------------------ inside

    static BlockState open(Plan p, int c, int x, int z, int ly) {
        if (c > 0) {
            Seg s = p.seg(c);
            return s.kind().special() ? AIR : run(p, s, x, z, ly, false);
        }
        Node n = p.node(c);
        int dx = x - n.x, dz = z - n.z;
        // what runs along a side with no opening goes straight on through the crossing
        Seg on = goesOn(p, n, n.west, n.east, dz, dz > 0 ? n.south : n.north);
        if (on == null) on = goesOn(p, n, n.north, n.south, dx, dx > 0 ? n.east : n.west);
        if (on != null) return run(p, on, x, z, ly, true);
        if (ly == n.high - 1) {
            Seg a = best(n.west, n.east), b = best(n.north, n.south);
            int vx = a != null && a.kind().high == n.high && Math.abs(dz) <= a.kind().half ? pipes(p, a, dz, z) : 0, vz = b != null && b.kind().high == n.high && Math.abs(dx) <= b.kind().half ? pipes(p, b, dx, x) : 0;
            return over(vx, vz, Math.floorMod(vx > 0 ? x : z, 4) == 0);
        }
        if (n.kind == Kind.STEAM && dx == 0 && dz == 0 && ly == 2 && Maze.unit(p.seed, x, z, p.d, 71) < .5)
            return STRIP.defaultBlockState().setValue(AXIS, n.west != null || n.east != null ? Direction.Axis.X : Direction.Axis.Z).setValue(LIT, Maze.unit(p.seed, x, z, p.d, 72) > .25);
        return AIR;
    }

    private static Seg best(Seg a, Seg b) { return a == null ? b : b == null || a.kind().high >= b.kind().high ? a : b; }

    /** The tunnel whose side things pass a crossing here, or null: the same kind on both sides, nothing opening on this side of it. */
    private static Seg goesOn(Plan p, Node n, Seg a, Seg b, int across, Seg opening) {
        return a != null && b != null && opening == null && a.kind() == b.kind() && n.half == a.kind().half && n.high == a.kind().high && Math.abs(across) == n.half && p.side(a) == p.side(b) ? a : null;
    }

    /** Whether the side things of a tunnel stop at an end of it, on one side. */
    private static boolean stops(Plan p, Seg s, boolean atTo, int sign) {
        for (Node n : p.nodes) {
            if (s.alongX() ? n.z != s.line() || n.x != (atTo ? s.to() : s.from()) : n.x != s.line() || n.z != (atTo ? s.to() : s.from())) continue;
            return s.alongX() ? goesOn(p, n, n.west, n.east, sign * n.half, sign > 0 ? n.south : n.north) == null : goesOn(p, n, n.north, n.south, sign * n.half, sign > 0 ? n.east : n.west) == null;
        }
        return true;
    }

    private static int halfAt(Plan p, Seg s, boolean atTo) {
        for (Node n : p.nodes) if (s.alongX() ? n.z == s.line() && n.x == (atTo ? s.to() : s.from()) : n.x == s.line() && n.z == (atTo ? s.to() : s.from())) return n.half;
        return 1;
    }

    /** Which pipes hang in a lane of a ceiling: the same for as long as the line runs. */
    private static int pipes(Plan p, Seg s, int lane, int line) {
        return switch (s.kind()) {
            case STEAM -> 1 + Maze.dice(5, p.seed, line, p.d, s.alongX() ? 73 : 74);
            case DARK -> lane == 0 ? 6 : lane == -p.side(s) ? 8 : 0;
            case WARM -> lane == 0 ? 0 : 7;
            default -> 0;
        };
    }

    /** Whether there's a cracked joint there: about one in every fifty blocks of steam tunnel, with its valve three blocks on. */
    /** Whether there really is a joint there (something else may have taken its place). */
    private static boolean joint(Plan p, int x, int z) {
        Plan q = Math.floorDiv(x, Maze.S) == p.i && Math.floorDiv(z, Maze.S) == p.j ? p : Maze.at(p.seed, x, z, p.d);
        return PipeDreams.at(q, x, Maze.floorY(p.d) + 2, z).is(LEAK);
    }

    /** Room for a joint here and its valve three blocks on, both away from an opening. */
    private static boolean clear(Maze.Way way, int t) { return way == null || Math.abs(t - way.x()) >= 5 && Math.abs(t + 3 - way.x()) >= 5; }

    private static boolean leak(Plan p, Seg s, int beat, int t) { return Math.floorMod(beat, 17) == 8 && t > s.from() + 4 && t < s.to() - 8 && Maze.unit(p.seed, s.line(), t, p.d, 83) < .35; }

    /** A pipe along x for the Parking Lot's ceiling: always the same one on a line. */
    public static BlockState runOver(int z, boolean hung) { return over(1 + Maze.dice(8, z, 82), 0, hung); }

    private static BlockState over(int vx, int vz, boolean hung) { return vx + vz == 0 ? AIR : OVERHEAD.defaultBlockState().setValue(ALONG_X, vx).setValue(ALONG_Z, vz).setValue(HUNG, hung); }

    private static BlockState run(Plan p, Seg s, int x, int z, int ly, boolean through) {
        boolean ax = s.alongX();
        Kind k = s.kind();
        int t = ax ? x : z, line = ax ? z : x, lane = line - s.line(), side = p.side(s), sg = Integer.signum(lane);
        int beat = t + Maze.dice(1000, p.seed, s.line(), p.d, ax ? 75 : 76);                                      // (things come at their distances all along a line)
        Direction in = ax ? lane > 0 ? Direction.NORTH : Direction.SOUTH : lane > 0 ? Direction.WEST : Direction.EAST;
        Direction.Axis axis = ax ? Direction.Axis.X : Direction.Axis.Z;
        boolean edge = Math.abs(lane) == k.half, last = false;
        Maze.Way way = p.opening(s);
        if (edge && !through) {
            if (way != null && sg == way.side() && Math.abs(x - way.x()) <= 1) return ly == k.high - 1 ? k == Kind.SQUEEZE ? low(p, x, z) : over(ax ? pipes(p, s, lane, line) : 0, 0, false) : AIR;
            last = way != null && sg == way.side() && Math.abs(x - way.x()) == 2 || t == s.from() + halfAt(p, s, false) + 1 && stops(p, s, false, sg) || t == s.to() - halfAt(p, s, true) - 1 && stops(p, s, true, sg);
        }
        int v = pipes(p, s, lane, line);
        BlockState above = over(ax ? v : 0, ax ? 0 : v, Math.floorMod(t, 4) == 0);
        long salt = Maze.mix(p.seed, line, p.d);
        switch (k) {
            case STEAM -> {
                if (edge && last) return mural(CONCRETE, salt, t, ly);
                if (lane == 2 * side) return BANK.defaultBlockState().setValue(FACING, in).setValue(PART, ly).setValue(LOOK, Math.floorMod(beat, 12) == 0 ? 3 : Math.floorMod(beat, 3) == 0 ? 1 : Math.floorMod(beat, 5) == 2 ? 2 : 0);
                if (ly == 3) return above;
                if (edge && ly == 2 && clear(way, t) && leak(p, s, beat, t)) return LEAK.defaultBlockState().setValue(FACING, in).setValue(OPEN, true);
                if (edge && ly == 1 && clear(way, t - 3) && leak(p, s, beat - 3, t - 3) && joint(p, ax ? x - 3 : x, ax ? z : z - 3)) return VALVE.defaultBlockState().setValue(FACING, in).setValue(OPEN, true);
                if (edge && ly == 1 && Maze.unit(salt, t, 87) < .006) return LEFT.defaultBlockState().setValue(FACING, in).setValue(LOOK3, Maze.dice(3, salt, t, 88));
                if (edge) return ly == 0 ? mural(CONCRETE, salt, t, ly) : ly == 2 ? WALL_PIPES.defaultBlockState().setValue(FACING, in).setValue(BAND, Math.floorMod(beat, 4) == 0) : AIR;
                if (lane == 0 && ly == 2 && Math.floorMod(beat, 9) == 4) return STRIP.defaultBlockState().setValue(AXIS, axis).setValue(LIT, lit(p, s, t, .72));
                return AIR;
            }
            case DARK -> {
                if (!through && t == s.to() - halfAt(p, s, true) - 1 && Maze.unit(p.seed, s.id(), 77) < .7) return edge ? mural(BRICK, salt, t, ly) : ly == 2 ? BEAM.defaultBlockState().setValue(AXIS, axis) : AIR;
                if (lane == side && Maze.unit(p.seed, s.line(), p.d, 78) < .75) {
                    int from = in == Direction.NORTH || in == Direction.EAST ? t - s.from() - 2 : s.to() - 2 - t;
                    return BOARDS.defaultBlockState().setValue(FACING, in).setValue(STEP, through ? 0 : Math.clamp(ly + 3 - from, 0, 3));
                }
                return ly == 2 ? above : AIR;
            }
            case WARM -> {
                boolean beam = Math.floorMod(beat, 8) == 0;
                if (ly == 2 && beam) return BEAM.defaultBlockState().setValue(AXIS, axis);
                if (lane == side) {
                    if (ly == 0) return mural(CONCRETE, salt, t, ly);
                    if (Math.floorMod(beat, 7) == 2) return UPRIGHT.defaultBlockState().setValue(LOOK3, ly == 1 ? 2 : 1);
                } else if (edge) {
                    if (Math.floorMod(beat, 11) == 5) return UPRIGHT.defaultBlockState().setValue(LOOK3, ly == 0 ? 2 : ly == 1 ? 1 : 0);
                    if (ly == 0 && Math.floorMod(beat, 6) == 1) return STUB.defaultBlockState().setValue(FACING, in).setValue(LOOK3, Maze.dice(3, salt, t));
                } else if (ly == 2 && Math.floorMod(beat, 8) == 4) return BULB.defaultBlockState().setValue(LIT, lit(p, s, t, .8));
                return ly == 2 ? above : AIR;
            }
            case SQUEEZE -> {
                if (edge && last) return mural(CONCRETE, salt, t, ly);
                if (ly == 2) return lane == 0 && t == s.to() - 3 && Maze.unit(p.seed, s.id(), 79) < .7 ? BULB.defaultBlockState().setValue(LIT, true) : low(p, x, z);
                if (edge) return LOW_PIPES.defaultBlockState().setValue(FACING, in).setValue(TWO, lane == side).setValue(HALF, ly).setValue(BAND, Math.floorMod(beat, 5) == 0);
                return AIR;
            }
            default -> { return AIR; }
        }
    }

    private static BlockState low(Plan p, int x, int z) {
        BlockState m = mural(PAINT, p.seed - p.d, x, z);
        return LOW_CEILING.defaultBlockState().setValue(A, m.getValue(A)).setValue(B, m.getValue(B)).setValue(V, m.getValue(V));
    }

    /** Whether a lamp works. One tunnel in four has none that do, and more of them the deeper you are. */
    private static boolean lit(Plan p, Seg s, int t, double works) { return Maze.unit(p.seed, s.id(), 80) > .2 + .05 * p.d && Maze.unit(p.seed, s.id(), t, 81) < works; }
}
