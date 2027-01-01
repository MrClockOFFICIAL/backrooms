package net.lal.backrooms.pipes;

import static net.lal.backrooms.pipes.PipeBlocks.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.Level1Decor;
import net.lal.backrooms.pipes.Maze.Kind;
import net.lal.backrooms.pipes.Maze.Plan;
import net.lal.backrooms.pipes.Maze.Seg;
import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.fisher_mill.TornWay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The small rooms behind steel doors: what the pipes are joined to, and what somebody left. Five blocks along the tunnel, four away from it. */
public final class Rooms {
    private Rooms() {}

    public enum What { BOILER, PUMP, VALVES, METERS, STORE, BREAK, BARE, MILL }

    /** {@code x}: the door, along the tunnel. {@code wall}: the wall it's in. {@code side}: which way the room goes from there, along z. */
    public record Room(What what, Seg off, int x, int wall, int side, long id) {
        /** Along the room, 0 to 4 (the door is at 2). */
        int u(int wx) { return wx - x + 2; }

        /** Into the room, 0 to 3 (-1 the door's wall, 4 the back wall). */
        int v(int wz) { return (wz - wall) * side - 1; }

        public BlockPos middle(int d) { return new BlockPos(x, Maze.floorY(d), wall + side * 2); }
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Worked out once the tunnels are: about one in every two stretches. */
    static List<Room> find(Plan p) {
        List<Room> out = new ArrayList<>();
        double share = PipeConfig.get().rooms;
        int one = PipeConfig.get().fisherMill;
        if (one > 0 && p.special == null && (p.i != 0 || p.j != 0) && Maze.unit(p.seed, p.i, p.j, p.d, 109) < SPARE / one) {          // (SPARE: for the stretches with no room for it)
            // the rare one, wherever in the stretch there's room for it
            for (Seg s : p.segs) {
                if (!out.isEmpty() || !s.alongX() || s.kind().special() || s.kind() == Maze.Kind.SQUEEZE || s.to() - s.from() < 12 || p.wayOff(s) != null) continue;
                for (int k = 0, n = s.to() - s.from() - 9; k < n && out.isEmpty(); k++) {
                    Room r = new Room(What.MILL, s, s.from() + 5 + k, s.line() + s.kind().half + 1, 1, s.id());
                    if (tears(p, r)) out.add(r);
                }
            }
        }
        for (Seg s : p.segs) {
            if (!s.alongX() || s.kind().special() || s.to() - s.from() < 12 || p.wayOff(s) != null || Maze.unit(p.seed, s.id(), 100) >= share || !out.isEmpty() && out.getFirst().off == s) continue;
            int first = Maze.dice(2, s.id(), 101) * 2 - 1, x = (s.from() + s.to()) / 2;
            for (int side = first, k = 0; k < 2; k++, side = -side) {
                Room r = new Room(What.values()[Maze.dice(7, s.id(), 102)], s, x, s.line() + side * (s.kind().half + 1), side, s.id());
                if (fits(p, r, out)) { out.add(r); break; }
            }
        }
        return out;
    }

    static final double SPARE = 3.6;

    /** Whether there's room for a torn wall there: solid ground for all of the passage behind it, and tunnel in front. {@code r.x} is the middle of the hole. */
    private static boolean tears(Plan p, Room r) {
        int i0 = p.i * Maze.S, j0 = p.j * Maze.S;
        for (int u = -1; u <= TornWay.WIDE - 2; u++) for (int v = 0; v < TornWay.DEEP; v++) {
            int x = r.x - 1 + u, z = r.wall + v;
            if (x < i0 || z < j0 || x >= i0 + Maze.S || z >= j0 + Maze.S || p.at(x, z) != 0 || v > 0 && p.wall(x, z) != 0) return false;
            for (Maze.Way w : new Maze.Way[]{p.down, p.up}) if (w != null && Math.abs(x - w.x()) <= 2 && w.v(z) >= -2 && w.v(z) <= 3) return false;
        }
        for (int u = -2; u <= 4; u++) if (p.at(r.x - 1 + u, r.wall - 1) == 0) return false;
        return true;
    }

    /** Where a stretch's torn wall into the Fisher Mill starts, or null. */
    public static BlockPos torn(Plan p) {
        for (Room r : p.rooms) if (r.what == What.MILL) return new BlockPos(r.x - 1, Maze.floorY(p.d), r.wall);
        return null;
    }

    private static boolean fits(Plan p, Room r, List<Room> others) {
        int i0 = p.i * Maze.S, j0 = p.j * Maze.S;
        for (int v = -1; v <= 5; v++) for (int x = r.x - 4; x <= r.x + 4; x++) {
            int z = r.wall + r.side * (v + 1);
            if (x < i0 || z < j0 || x >= i0 + Maze.S || z >= j0 + Maze.S || p.at(x, z) != 0 || v >= 0 && p.wall(x, z) != 0) return false;
            for (Maze.Way w : new Maze.Way[]{p.down, p.up}) if (w != null && Math.abs(x - w.x()) <= 2 && w.v(z) >= -2 && w.v(z) <= 3) return false;
        }
        for (Room o : others) if (o.what == What.MILL ? r.x + 4 >= o.x - 3 && r.x - 4 <= o.x + 13 && Math.max(r.wall, r.wall + r.side * 6) >= o.wall - 1 && Math.min(r.wall, r.wall + r.side * 6) <= o.wall + 12 : Math.abs(o.x - r.x) < 9 && Math.abs(o.wall + o.side * 3 - r.wall - r.side * 3) < 9) return false;
        return true;
    }

    /** What's there, or null outside every room. */
    static BlockState at(Plan p, int x, int z, int ly) {
        for (Room r : p.rooms) {
            if (r.what == What.MILL) {
                int kind = switch (r.off.kind()) { case WARM -> 19; case DARK -> 18; default -> 16; };
                BlockState t = z < r.wall ? ly == 0 && z > r.wall - 4 ? TornWay.front(kind, x - r.x + 1, z - r.wall) : null : TornWay.at(kind, x - r.x + 1, z - r.wall, ly);
                if (t != null) return t;
                continue;
            }
            int u = r.u(x), v = r.v(z);
            if (u < -1 || u > 5 || v < -1 || v > 4 || ly < -1 || ly > 3) continue;
            if (v == -1) return u == 2 && (ly == 0 || ly == 1) ? DOOR.defaultBlockState().setValue(DoorBlock.FACING, r.side > 0 ? Direction.SOUTH : Direction.NORTH).setValue(DoorBlock.HALF, ly == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER) : null;
            Block skin = switch (r.what) { case BREAK, STORE -> PipeBlocks.WARM; case BOILER, PUMP -> BRICK; default -> BLOCKWALL; };
            if (u < 0 || u > 4 || v > 3) return Dress.mural(ly < 0 || ly > 2 ? CONCRETE : skin, r.id, u < 0 || u > 4 ? z : x, ly);
            if (ly == -1) return Dress.mural(FLOOR, r.id, x, z);
            if (ly == 3) return Dress.mural(CONCRETE, r.id, x, z);
            return furnish(r).getOrDefault(u + 5 * v + 20 * ly, AIR);
        }
        return null;
    }

    public static BlockState brick(int x, int y, int z) { return (Maze.unit(x, y, z, 112) < .25 ? net.lal.backrooms.BackroomsMod.FISHER_MILL_MOSSY_BRICK : net.lal.backrooms.BackroomsMod.FISHER_MILL_BRICK).defaultBlockState(); }

    // ------------------------------------------------------------------ what's in them

    private static final Map<Long, Map<Integer, BlockState>> IN = new java.util.concurrent.ConcurrentHashMap<>();

    static void clear() { IN.clear(); }

    private static Map<Integer, BlockState> furnish(Room r) {
        if (IN.size() > 500) IN.clear();
        return IN.computeIfAbsent(r.id, k -> {
            Map<Integer, BlockState> m = new HashMap<>();
            Direction out = r.side > 0 ? Direction.NORTH : Direction.SOUTH;                                   // towards the door
            Direction east = Direction.EAST, west = Direction.WEST;
            boolean lit = r.what == What.BOILER || r.what == What.PUMP || Maze.unit(r.id, 103) < .8;
            set(m, 2, 1, 2, r.what == What.BREAK || r.what == What.STORE ? BULB.defaultBlockState().setValue(LIT, lit) : STRIP.defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(LIT, lit));
            set(m, 0, 0, 1, FUSE_BOX.defaultBlockState().setValue(FACING, out.getOpposite()));               // beside the door
            switch (r.what) {
                case BOILER -> {
                    prop(m, r, "of_boiler", 1, 2, out);
                    prop(m, r, "of_gauges", 0, 2, east);
                    pipes(m, r, 3, out);
                }
                case PUMP -> { prop(m, r, "of_pump", 1, 3, out); prop(m, r, "of_pump", 3, 3, out); pipes(m, r, 2, out); prop(m, r, "of_gauges", 4, 2, west); }
                case VALVES -> { for (int u = 0; u < 5; u++) { set(m, u, 3, 2, WALL_PIPES.defaultBlockState().setValue(FACING, out).setValue(BAND, u == 2)); set(m, u, 3, 0, LOW_PIPES.defaultBlockState().setValue(FACING, out).setValue(TWO, false).setValue(HALF, 0).setValue(BAND, u % 2 == 0));
                    if (u % 2 == 0) set(m, u, 3, 1, VALVE.defaultBlockState().setValue(FACING, out).setValue(OPEN, Maze.unit(r.id, u, 104) < .7)); } }
                case METERS -> { prop(m, r, "of_gauges", 1, 3, out); prop(m, r, "of_gauges", 3, 3, out); set(m, 2, 3, 1, Level1Decor.BREAKER_BOX.defaultBlockState().setValue(DecorBlock.FACING, out)); prop(m, r, "lf_chair_fold", 4, 2, west); }
                case STORE -> {
                    prop(m, r, "of_shelf_supply", 0, 3, out); prop(m, r, "of_shelf_2", 1, 3, out);
                    set(m, 3, 3, 0, Level1Blocks.LOCKER.defaultBlockState().setValue(DecorBlock.FACING, out));
                    prop(m, r, "po_mop_bucket", 4, 2, west); left(m, r, 4, 1);
                }
                case BREAK -> {
                    prop(m, r, "lf_table_fold", 1, 2, out); prop(m, r, "lf_chair_fold", 1, 3, out); prop(m, r, "lf_chair_fold", 3, 2, west);
                    set(m, 1, 2, 1, THERMOS.defaultBlockState().setValue(FACING, out)); prop(m, r, "po_radio", 4, 3, out); left(m, r, 4, 1);
                    if (Maze.unit(r.id, 105) < .35) set(m, 0, 3, 0, Level1Blocks.LOCKER.defaultBlockState().setValue(DecorBlock.FACING, out));
                }
                default -> left(m, r, Maze.dice(5, r.id, 106), 3);
            }
            return m;
        });
    }

    private static void set(Map<Integer, BlockState> m, int u, int v, int ly, BlockState s) { if (u >= 0 && u < 5 && v >= 0 && v < 4 && ly >= 0 && ly < 3) m.put(u + 5 * v + 20 * ly, s); }

    private static void left(Map<Integer, BlockState> m, Room r, int u, int v) { set(m, u, v, 0, LEFT.defaultBlockState().setValue(FACING, Direction.from2DDataValue(Maze.dice(4, r.id, 107))).setValue(LOOK3, Maze.dice(3, r.id, 108))); }

    /** Pipes from the machinery up through the ceiling. */
    private static void pipes(Map<Integer, BlockState> m, Room r, int u, Direction out) { for (int ly = 0; ly < 3; ly++) if (!m.containsKey(u + 15 + 20 * ly)) set(m, u, 3, ly, UPRIGHT.defaultBlockState().setValue(LOOK3, ly == 0 ? 2 : ly == 1 ? 1 : 0)); }

    /** One of the objects the other levels have. (u, v) is its first block; it reaches the way it does when placed by hand. */
    private static void prop(Map<Integer, BlockState> m, Room r, String n, int u, int v, Direction f) {
        String name = n.substring(3);                                                                         // (they are looked up without their prefix)
        StudioProps.Spec s = n.startsWith("of_") ? net.lal.backrooms.offices.OfficeProps.spec(name) : n.startsWith("po_") ? net.lal.backrooms.pools.PoolProps.spec(name) : net.lal.backrooms.fun.FunProps.spec(name);
        for (int turn = 0; turn < 2; turn++) {                                                                // (two wide, and turned round, it reaches the other way)
            boolean fits = true;
            for (var q : s.parts()) { BlockPos o = StudioProps.offset(q, f); int a = u + o.getX(), b = v + o.getZ() * r.side; if (a < 0 || a > 4 || b < 0 || b > 3 || o.getY() < 3 && m.containsKey(a + 5 * b + 20 * o.getY())) fits = false; }
            if (fits) break;
            if (turn == 1) return;
            u++;
        }
        for (int k = 0; k < s.parts().size(); k++) {
            BlockPos o = StudioProps.offset(s.parts().get(k), f);
            BlockState b = n.startsWith("of_") ? net.lal.backrooms.offices.OfficeProps.state(name, f, k) : n.startsWith("po_") ? net.lal.backrooms.pools.PoolProps.state(name, f, k, false) : net.lal.backrooms.fun.FunProps.state(name, f, k);
            set(m, u + o.getX(), v + o.getZ() * r.side, o.getY(), b);
        }
    }

    /** How near one of a kind of room a place is, 0 to 1 (it's felt for about 14 blocks). */
    static float near(ServerLevel L, BlockPos at, What w) {
        int d = Maze.depthAt(at.getY());
        Plan p = Maze.at(L.getSeed(), at.getX(), at.getZ(), d);
        double best = 0;
        for (Room r : p.rooms) if (r.what == w) best = Math.max(best, 1 - Math.sqrt(r.middle(d).distSqr(at)) / 14);
        return (float) best;
    }
}
