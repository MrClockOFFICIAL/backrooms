package net.lal.backrooms.studio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level0.ExitBlocks;
import net.lal.backrooms.level0.ExitDoor;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.lal.backrooms.studio.StudioMaze.Space;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * A region of the redesigned Studio in blocks, from its plan ({@link StudioMaze}): worked out in memory, 128 x 128 x 16, with no world, so it is the same however it is built;
 * {@link StudioRegions} copies it into the world a 32-block cell at a time. Heights here are from the Studio's floor blocks (0 is the floor block, 1 the air you stand in).
 */
public final class StudioRender {
    public static final int S = StudioMaze.REGION, LOW = -2, HIGH = 13, H = HIGH - LOW + 1;
    /** The Rigging: the floor over the rooms, what the catwalks are at, and the roof. */
    public static final int LOFT_FLOOR = HIGH, WALK = 17, LOFT = 25;
    public static final BlockState LADDER = net.lal.backrooms.level0.HomeBlocks.METAL_LADDER.defaultBlockState();
    private static final int NONE = -1, HALL = -2, OPENING = -4;

    /** An object that was put somewhere: its first block. {@code room}: the room's id, or -1 in a corridor. */
    public record Put(String name, int x, int y, int z, Direction f, int room) {}

    /** A way through a wall: the middle of it, which way it leads (0 -x .. 3 +z, from {@code from}), how wide, and what is on each side (a room's id, or -1). */
    public record Gap(int x, int z, int side, int half, byte how, int from, int to) {}

    /** What is special about one room. */
    public static final class Room {
        public final Space s;
        public final int x0, z0, w, d;
        public int h, base;
        public final List<Gap> gaps = new ArrayList<>();
        /** The cells that must stay free: the last step before every way out. */
        final List<int[]> doors = new ArrayList<>();
        public final List<int[]> speakers = new ArrayList<>();
        /** What it has, for tests and for the sound: "stage", "well", "gallery", "mirror", "wrecked"... */
        public final List<String> features = new ArrayList<>();
        public BlockPos featureAt;

        Room(Space s) {
            this.s = s;
            x0 = s.a * 4 + 1;
            z0 = s.b * 4 + 1;
            w = s.wide();
            d = s.deep();
        }

        boolean in(int x, int z) {
            return x >= x0 && x < x0 + w && z >= z0 && z < z0 + d;
        }

        public int area() {
            return w * d;
        }
    }

    public final StudioMaze maze;
    private final BlockState[] b = new BlockState[S * S * H];
    /** What each column is: a room's id, a corridor, a way through, or nothing. */
    private final int[] kind = new int[S * S];
    private final int[] top = new int[S * S];
    /** Something stands there that you cannot walk through; and cells that nothing solid may stand on. */
    private final boolean[] solid = new boolean[S * S], keep = new boolean[S * S];
    public final List<Room> rooms = new ArrayList<>();
    public final List<Put> puts = new ArrayList<>();
    /** Doors that lead somewhere else: {x, z, kind} (0 stage, 1 the Suburb, 2 the Street), and which way they face. */
    public record Special(int x, int z, int kind, Direction f) {}
    public final List<Special> specials = new ArrayList<>();
    private final StudioConfig cfg;
    private final Random r;

    /** The space over a stretch of rooms: its walls (x0..x1, z0..z1), its catwalks, the rooms whose ceilings are open under it, and where its two ladders are (null: none). */
    public static final class Rig {
        public int x0, z0, x1, z1;
        public final List<int[]> walk = new ArrayList<>();
        public final List<Room> under = new ArrayList<>();
        public BlockPos up, on;

        public boolean in(int x, int z) {
            return x > x0 && x < x1 && z > z0 && z < z1;
        }

        /** On the catwalk, over a room. */
        public BlockPos stand() {
            int[] c = walk.get(walk.size() / 2);
            return new BlockPos(c[0], WALK + 1, c[1]);
        }
    }

    public Rig rig;
    private BlockState[] loft;
    public final int level;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public StudioRender(StudioMaze maze, StudioConfig cfg) {
        this.maze = maze;
        this.cfg = cfg;
        level = maze.params.level;
        r = new Random(StudioMaze.mix(maze.seed, maze.rx, maze.rz, 0xB10CL));
        Arrays.fill(b, StudioBlocks.WALL.defaultBlockState());
        Arrays.fill(kind, NONE);
        for (Space s : maze.spaces) rooms.add(new Room(s));
        shape();
        halls();
        for (Room q : rooms) shell(q);
        openings();
        ends();
        seams();
        trims();
        for (Room q : rooms) if (q.s.kind == Kind.COPY) glass(q);
        for (Room q : rooms) if (q.s.kind == Kind.CONTROL) control(q);           // (their windows have to be in the walls before the rooms beyond are furnished)
        for (Room q : rooms) furnish(q);
        hallDecor();
        if (level == StudioLevels.TOP) kept();
        if (level == StudioLevels.BOTTOM) broken();
        if (maze.params.rig) rigging();
        joinUp();
    }

    // ------------------------------------------------------------------------------------------------ the buffer

    private static int at(int x, int z) {
        return x * S + z;
    }

    private static boolean in(int x, int z) {
        return x >= 0 && z >= 0 && x < S && z < S;
    }

    public interface Out {
        void set(int x, int y, int z, BlockState s);
    }

    /** What there is over the rooms in part of the region: nothing, where the Rigging isn't. */
    void loft(int x0, int z0, int x1, int z1, Out out) {
        if (loft != null) for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) for (int y = HIGH + 1; y <= LOFT; y++) {
            BlockState s = loft[at(x, z) * (LOFT - HIGH) + y - HIGH - 1];
            if (s != null) out.set(x, y, z, s);
        }
    }

    public BlockState get(int x, int y, int z) {
        if (loft != null && in(x, z) && y > HIGH && y <= LOFT) {
            BlockState s = loft[at(x, z) * (LOFT - HIGH) + y - HIGH - 1];
            return s == null ? StudioBlocks.WALL.defaultBlockState() : s;
        }
        return in(x, z) && y >= LOW && y <= HIGH ? b[at(x, z) * H + y - LOW] : StudioBlocks.WALL.defaultBlockState();
    }

    private void set(int x, int y, int z, BlockState s) {
        if (in(x, z) && y >= LOW && y <= HIGH) b[at(x, z) * H + y - LOW] = s;
        else if (loft != null && in(x, z) && y > HIGH && y <= LOFT) loft[at(x, z) * (LOFT - HIGH) + y - HIGH - 1] = s;
    }

    private void set(int x, int y, int z, Block s) {
        set(x, y, z, s.defaultBlockState());
    }

    /** The room a column belongs to, or null. */
    public Room room(int x, int z) {
        int k = in(x, z) ? kind[at(x, z)] : NONE;
        return k >= 0 ? rooms.get(k) : null;
    }

    public boolean hall(int x, int z) {
        return in(x, z) && kind[at(x, z)] == HALL;
    }

    public boolean open(int x, int z) {
        return in(x, z) && kind[at(x, z)] != NONE;
    }

    private static BlockState face(Block k, Direction f) {
        return k.defaultBlockState().setValue(StudioBlocks.Facing.FACING, f);
    }

    private static Direction dir(int side) {
        return switch (side) { case 0 -> Direction.WEST; case 1 -> Direction.EAST; case 2 -> Direction.NORTH; default -> Direction.SOUTH; };
    }

    private static boolean wall(BlockState s) {
        return s.is(StudioBlocks.WALL) || s.is(StudioBlocks.WALL_PLAIN) || s.is(StudioBlocks.WALL_BASE) || s.is(StudioBlocks.WALL_RAIL) || s.is(StudioBlocks.WALL_CORNICE);
    }

    private static BlockState stair(Direction up) {
        return BackroomsMod.FISHER_MILL_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
    }

    // ------------------------------------------------------------------------------------------------ spaces

    /** How tall each room is, and which stand a step up or down. */
    private void shape() {
        for (Room q : rooms) {
            Random t = new Random(q.s.salt);
            q.h = switch (q.s.kind) {
                case SPEAKER -> 8 + t.nextInt(3);
                case STAIR -> 8;
                case LONG, VHS -> 7;
                case ANTENNA -> 8;
                case CARPET -> 4;
                case DRUM, STORE, AIRCON, CHAIRS, FOLEY, MASTER, DUPE, LAMPS -> 5;
                case DOCK -> 8;
                case LOT -> 12;
                case PIANO -> 6;
                case ECHO -> 7;
                case SET, THEATRE, LONE -> 9;
                case ORCHESTRA -> 10;
                default -> 4;
            };
            if ((q.s.kind == Kind.SPEAKER || q.s.kind == Kind.CARPET) && t.nextInt(7) == 0) q.base = t.nextBoolean() ? 1 : -1;
            if (q.base == 1 && q.s.kind == Kind.SPEAKER) q.h = Math.min(q.h, 9);
        }
    }

    /** A column of open space: floor at {@code base}, {@code h} of air, a ceiling. */
    private void column(int x, int z, int base, int h, Block floor, BlockState ceiling, int k) {
        if (!in(x, z)) return;
        for (int y = LOW; y < base; y++) set(x, y, z, StudioBlocks.WALL);
        set(x, base, z, floor);
        for (int y = base + 1; y <= base + h; y++) set(x, y, z, AIR);
        set(x, base + h + 1, z, ceiling);
        kind[at(x, z)] = k;
        top[at(x, z)] = base + h;
    }

    private void halls() {
        BlockState tile = StudioBlocks.CEILING.defaultBlockState();
        for (int a = 0; a < StudioMaze.N; a++) for (int c = 0; c < StudioMaze.N; c++) {
            if (maze.owner[a][c] != StudioMaze.HALL) continue;
            boolean back = maze.back[a][c], dark = maze.dark[a][c];
            int h = back ? 3 : 4;
            for (int i = back ? 2 : 1; i <= 3; i++) for (int j = back ? 2 : 1; j <= 3; j++) column(a * 4 + i, c * 4 + j, 0, h, StudioBlocks.FLOOR, tile, HALL);
            if ((!dark || level == StudioLevels.TOP) && (a + c) % 2 == 0) set(a * 4 + 2, h + 1, c * 4 + 2, back ? StudioBlocks.LIGHT_DIM : StudioBlocks.LIGHT);
            if (back) for (int side = 0; side <= 2; side += 2) if (maze.get(a, c, side) != StudioMaze.WALL)              // the narrow part goes on as far as the wall
                for (int j = 2; j <= 3; j++) column(a * 4 + (side == 0 ? 1 : j), c * 4 + (side == 0 ? j : 1), 0, h, StudioBlocks.FLOOR, tile, HALL);
        }
    }

    private void shell(Room q) {
        Block floor = switch (q.s.kind) {
            case CARPET, BOOTH, CONTROL, COPY, CLOCKS, CHAIRS, MASTER, RADIO -> StudioBlocks.CARPET;
            case VHS, ECHO, AIRCON, LONE, DUPE -> StudioBlocks.FLOOR_PALE;
            case LONG, ANTENNA, PIANO, ORCHESTRA, THEATRE, FOLEY -> StudioBlocks.FLOOR_WARM;
            case DOCK -> Blocks.CONCRETE.gray();
            case LOT -> Blocks.CONCRETE.black();
            default -> StudioBlocks.FLOOR;
        };
        BlockState ceil = (q.s.kind == Kind.CARPET ? StudioBlocks.TILE_WHITE : StudioBlocks.CEILING).defaultBlockState();
        for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) column(x, z, q.base, q.h, floor, ceil, q.s.id);
    }

    // ------------------------------------------------------------------------------------------------ ways through

    private int id(int a, int c) {
        if (a < 0 || c < 0 || a >= StudioMaze.N || c >= StudioMaze.N) return HALL;
        return maze.owner[a][c];
    }

    private void openings() {
        for (int a = 0; a <= StudioMaze.N; a++) for (int c = 0; c <= StudioMaze.N; c++) for (int side = 0; side <= 2; side += 2) {
            if (side == 0 ? c >= StudioMaze.N : a >= StudioMaze.N) continue;
            byte how = side == 0 ? maze.west[a][c] : maze.north[a][c];
            if (how == StudioMaze.WALL) continue;
            int here = id(a, c), there = side == 0 ? id(a - 1, c) : id(a, c - 1);
            if (side == 0 ? a == StudioMaze.N : c == StudioMaze.N) {                     // the next region's wall: only the room's side of it matters here
                note(a * 4 + (side == 0 ? 0 : 2), c * 4 + (side == 0 ? 2 : 0), side, how, NONE, there);
                continue;
            }
            boolean narrow = back(a, c) || back(side == 0 ? a - 1 : a, side == 0 ? c : c - 1);
            int x = a * 4 + (side == 0 ? 0 : 2), z = c * 4 + (side == 0 ? 2 : 0);
            BlockState ceil = StudioBlocks.CEILING.defaultBlockState();
            Room R = here >= 0 ? rooms.get(here) : null, T = there >= 0 ? rooms.get(there) : null;
            int tall = how == StudioMaze.DOOR ? 2 : how == StudioMaze.DOORWAY ? 3 : narrow ? 3 : 4;
            for (int k = how == StudioMaze.OPEN ? (narrow ? 0 : -1) : 0; k <= (how == StudioMaze.OPEN ? 1 : 0); k++) {
                int px = x + (side == 0 ? 0 : k), pz = z + (side == 0 ? k : 0);
                for (int y = 1; y <= tall; y++) set(px, y, pz, AIR);
                set(px, 0, pz, StudioBlocks.FLOOR);
                if (how == StudioMaze.OPEN) set(px, tall + 1, pz, R == null && T == null ? ceil : StudioBlocks.WALL.defaultBlockState());
                kind[at(px, pz)] = OPENING;
                top[at(px, pz)] = tall;
            }
            if (how == StudioMaze.DOOR) door(x, z, side == 0 ? Direction.WEST : Direction.NORTH, StudioProps.DOOR, r.nextBoolean());
            note(x, z, side, how, here, there);
        }
    }

    private boolean back(int a, int c) {
        return a >= 0 && c >= 0 && a < StudioMaze.N && c < StudioMaze.N && maze.back[a][c];
    }

    private void door(int x, int z, Direction f, Block k, boolean right) {
        BlockState s = k.defaultBlockState().setValue(DoorBlock.FACING, f).setValue(DoorBlock.HINGE, right ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
        set(x, 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, 2, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Remembers a way out for the rooms on both sides of it: nothing may be put in front of it, and a room that stands higher or lower gets its step there. */
    private void note(int x, int z, int side, byte how, int here, int there) {
        Gap g = new Gap(x, z, side, how == StudioMaze.OPEN ? 1 : 0, how, Math.max(here, -1), Math.max(there, -1));
        for (int t = 0; t < 2; t++) {
            int q = t == 0 ? here : there;
            Direction in = t == 0 ? dir(side ^ 1) : dir(side);
            for (int k = -1; k <= 1; k++) for (int n = 1; n <= 2; n++) {
                int px = x + in.getStepX() * n + (side == 0 ? 0 : k), pz = z + in.getStepZ() * n + (side == 0 ? k : 0);
                if (in(px, pz)) keep[at(px, pz)] = true;
            }
            if (q < 0) continue;
            Room R = rooms.get(q);
            R.gaps.add(g);
            for (int k = -g.half; k <= g.half; k++) {
                int px = x + in.getStepX() + (side == 0 ? 0 : k), pz = z + in.getStepZ() + (side == 0 ? k : 0);
                if (R.base == 1) {                                                                    // one step further in: a lintel two high leaves no room to climb right under it
                    set(px, 1, pz, AIR);
                    set(px, 0, pz, R.s.kind == Kind.CARPET ? StudioBlocks.CARPET : StudioBlocks.FLOOR);
                    set(px + in.getStepX(), 1, pz + in.getStepZ(), stair(in));
                }
                if (R.base == -1) set(px, 0, pz, stair(in.getOpposite()));
            }
            R.doors.add(new int[]{x + in.getStepX(), z + in.getStepZ()});
        }
    }

    /** What the passages that go nowhere end in. */
    private void ends() {
        for (StudioMaze.End e : maze.ends) {
            if (e.kind() == StudioMaze.END_WALL) continue;
            Direction back = dir(e.back()), far = back.getOpposite();
            boolean narrow = maze.back[e.a()][e.b()];
            int cx = e.a() * 4 + 2, cz = e.b() * 4 + 2;
            int step = 1;
            if (narrow && (far == Direction.WEST || far == Direction.NORTH)) step = 0;       // (a narrow passage has no low row: its far row is the middle one)
            int x = cx + far.getStepX() * step, z = cz + far.getStepZ() * step;
            for (int k = -1; k <= 1; k++) for (int y = 0; y <= 5; y++) {
                int px = x + (far.getStepX() == 0 ? k : 0), pz = z + (far.getStepZ() == 0 ? k : 0);
                set(px, y, pz, StudioBlocks.WALL);
                kind[at(px, pz)] = NONE;
            }
            int ix = x + back.getStepX(), iz = z + back.getStepZ();
            for (int n = 0; n < 2; n++) if (in(ix + back.getStepX() * n, iz + back.getStepZ() * n)) keep[at(ix + back.getStepX() * n, iz + back.getStepZ() * n)] = true;
            if (e.kind() >= StudioMaze.END_STAGE) {
                boolean stage = e.kind() == StudioMaze.END_STAGE;
                for (int part = 0; part < (stage ? 3 : 2); part++) set(x, 1 + part, z, ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, back).setValue(ExitDoor.PART, part));
                specials.add(new Special(x, z, stage ? 0 : e.kind() == StudioMaze.END_SUBURB ? 1 : 2, back));
            } else {
                door(x, z, back, e.kind() == StudioMaze.END_FIRE ? StudioProps.DOOR_FIRE : StudioProps.DOOR_LOCKED, r.nextBoolean());
                if (e.kind() == StudioMaze.END_FIRE) object("exit_sign", ix, 3, iz, back, -1);
            }
        }
    }

    /** Where this region's ground meets a cell from before the redesign on its east or south: that cell has no wall to spare, so ours gets one, with a door at the old corridor's mouth. */
    private void seams() {
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            if (maze.owner[i * 8][j * 8] == StudioMaze.OLD) continue;
            for (int t = 0; t < 2; t++) {
                int ni = i + (t == 0 ? 1 : 0), nj = j + (t == 0 ? 0 : 1);
                if (!maze.oldCell(ni, nj)) continue;
                int e = (t == 0 ? i : j) * 32 + 31, o = (t == 0 ? j : i) * 32;
                byte mouth = t == 0 ? maze.west[(i + 1) * 8][j * 8 + 3] : maze.north[i * 8 + 3][(j + 1) * 8];
                for (int k = 0; k < 32; k++) for (int y = LOW; y <= HIGH; y++) set(t == 0 ? e : o + k, y, t == 0 ? o + k : e, StudioBlocks.WALL);
                for (int k = 0; k < 32; k++) kind[at(t == 0 ? e : o + k, t == 0 ? o + k : e)] = NONE;
                if (mouth == StudioMaze.WALL) continue;
                int x = t == 0 ? e : o + 14, z = t == 0 ? o + 14 : e;
                set(x, 0, z, StudioBlocks.FLOOR);
                door(x, z, t == 0 ? Direction.WEST : Direction.NORTH, StudioProps.DOOR, false);
                kind[at(x, z)] = OPENING;
                top[at(x, z)] = 2;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ walls

    /** The baseboard, the rail and the cornice, or the plain grey wall: what a wall has depends on what is beside it (the plainest wins). */
    private void trims() {
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) {
            if (kind[at(x, z)] != NONE && kind[at(x, z)] != OPENING) continue;
            int rank = -1, h = 4;
            Room by = null;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (!in(x + dx, z + dz)) continue;
                int k = kind[at(x + dx, z + dz)];
                if (k == NONE || k == OPENING) continue;
                Room q = k >= 0 ? rooms.get(k) : null;
                int n = q == null ? (maze.back[(x + dx) >> 2][(z + dz) >> 2] ? 3 : 0) : switch (q.s.kind) {
                    case SPEAKER, STAIR, JUNCTION, DRUM, PIANO -> 1;
                    case ORCHESTRA, THEATRE -> 7;                                              // (a hall's walls are its own, whatever is behind them)
                    case SET, ECHO, LONE, DOCK, LOT -> 6;
                    case LONG, ANTENNA -> 4;
                    case VHS -> 2;
                    default -> 5;
                };
                if (n > rank) { rank = n; by = q; }
            }
            if (rank < 0 && (x == 0 || z == 0)) rank = 0;                                       // (the next region's corridors look at this side)
            if (rank < 0) continue;
            if (by != null) h = by.base + by.h;
            for (int y = LOW; y <= HIGH; y++) {
                if (!wall(get(x, y, z))) continue;
                Block w = StudioBlocks.WALL;
                if (rank == 5 || rank == 3) w = y <= 5 ? StudioBlocks.WALL_PLAIN : StudioBlocks.WALL;
                else if (rank < 4 || rank == 7) {
                    int base = by == null ? 0 : by.base;
                    if (y == base + 1) w = StudioBlocks.WALL_BASE;
                    else if (y == base + 3 && (rank < 2 || rank == 7)) w = StudioBlocks.WALL_RAIL;
                    else if (y == h && by != null && by.h > 5) w = StudioBlocks.WALL_CORNICE;
                }
                set(x, y, z, w);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ putting things down

    /**
     * Puts an object down if it fits: every part in open air inside the same room, a wall behind it if it hangs or leans on one, floor under it if it stands, nothing in front of a
     * way out, and, for something solid, every way out still reachable from every other.
     */
    boolean object(String name, int x, int y, int z, Direction f, int room) {
        StudioProps.Spec s = StudioProps.spec(name);
        boolean wallThing = s.group().equals("wall") || s.group().equals("wall0"), ceiling = s.group().equals("ceiling") || s.group().equals("turning");
        Room q = room >= 0 ? rooms.get(room) : null;
        int base = q == null ? 0 : q.base;
        for (StudioProps.Part p : s.parts()) {
            BlockPos o = StudioProps.offset(p, f);
            int px = x + o.getX(), py = y + o.getY(), pz = z + o.getZ();
            if (!in(px, pz) || !get(px, py, pz).isAir()) return false;
            int k = kind[at(px, pz)];
            if (room >= 0 ? k != room : k != HALL) return false;
            if (s.solid() && keep[at(px, pz)]) return false;
            if (wallThing && !wall(get(px - f.getStepX(), py, pz - f.getStepZ()))) return false;
            if (!wallThing && !ceiling && p.y() == 0 && (get(px, py - 1, pz).isAir() || !floor(get(px, py - 1, pz)))) return false;
            if (ceiling && get(px, py + 1, pz).isAir()) return false;
        }
        if (s.solid()) {
            List<int[]> did = new ArrayList<>();
            for (StudioProps.Part p : s.parts()) {
                BlockPos o = StudioProps.offset(p, f);
                int c = at(x + o.getX(), z + o.getZ());
                if (y + o.getY() <= base + 2 && !solid[c]) { solid[c] = true; did.add(new int[]{c}); }
            }
            if (q != null && !whole(q)) {
                for (int[] c : did) solid[c[0]] = false;
                return false;
            }
        }
        for (int k = 0; k < s.parts().size(); k++) {
            BlockPos o = StudioProps.offset(s.parts().get(k), f);
            set(x + o.getX(), y + o.getY(), z + o.getZ(), StudioProps.state(name, f, k));
        }
        puts.add(new Put(name, x, y, z, f, room));
        return true;
    }

    private static boolean floor(BlockState s) {
        return s.is(Blocks.CONCRETE.gray()) || s.is(Blocks.CONCRETE.black()) || s.is(Blocks.SMOOTH_STONE) || s.is(StudioBlocks.FLOOR) || s.is(StudioBlocks.FLOOR_WARM) || s.is(StudioBlocks.FLOOR_PALE) || s.is(StudioBlocks.CARPET);
    }

    private int height(int x, int z, int from) {
        for (int y = from + 1; y >= from - 1; y--) {
            BlockState s = get(x, y - 1, z);
            if (!s.isAir() && get(x, y, z).getBlock() != BackroomsMod.FISHER_MILL_STAIRS && (floor(s) || s.is(BackroomsMod.FISHER_MILL_STAIRS))) return y;
        }
        return Integer.MIN_VALUE;
    }

    private final int[] seen = new int[S * S];
    private int mark;

    /** Whether you can still walk between all of a room's ways out (and to all of its open floor, if {@code all}). */
    private boolean whole(Room q) {
        return whole(q, false);
    }

    private boolean whole(Room q, boolean all) {
        int want = 0, sx = -1, sz = -1;
        for (int[] d : q.doors) if (q.in(d[0], d[1])) { want++; sx = d[0]; sz = d[1]; }
        if (want == 0) return true;
        mark++;
        ArrayDeque<Integer> list = new ArrayDeque<>();
        list.add(at(sx, sz));
        seen[at(sx, sz)] = mark;
        int n = 1;
        while (!list.isEmpty()) {
            int c = list.poll(), x = c / S, z = c % S;
            for (int k = 0; k < 4; k++) {
                int px = x + StudioMaze.DX[k], pz = z + StudioMaze.DZ[k];
                if (!q.in(px, pz) || solid[at(px, pz)] || seen[at(px, pz)] == mark) continue;
                seen[at(px, pz)] = mark;
                n++;
                list.add(at(px, pz));
            }
        }
        for (int[] d : q.doors) if (q.in(d[0], d[1]) && seen[at(d[0], d[1])] != mark) return false;
        if (all) {
            int free = 0;
            for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) if (!solid[at(x, z)]) free++;
            return n == free;
        }
        return true;
    }

    /** The cells along a room's walls that have a whole wall behind them: {x, z, facing (into the room)}. Shuffled. */
    private List<int[]> edge(Room q) {
        List<int[]> out = new ArrayList<>();
        for (Direction f : Direction.Plane.HORIZONTAL) out.addAll(edge(q, f));
        Collections.shuffle(out, r);
        return out;
    }

    /** The same along one wall, in order: {@code f} is the way a thing on it faces. */
    private List<int[]> edge(Room q, Direction f) {
        List<int[]> out = new ArrayList<>();
        boolean alongX = f.getAxis() == Direction.Axis.Z;
        for (int k = 0; k < (alongX ? q.w : q.d); k++) {
            int x = alongX ? q.x0 + k : f == Direction.EAST ? q.x0 : q.x0 + q.w - 1, z = alongX ? (f == Direction.SOUTH ? q.z0 : q.z0 + q.d - 1) : q.z0 + k;
            if (wall(get(x - f.getStepX(), q.base + 1, z - f.getStepZ())) && wall(get(x - f.getStepX(), q.base + 2, z - f.getStepZ()))) out.add(new int[]{x, z, f.get2DDataValue()});
        }
        return out;
    }

    /** Puts one of these somewhere along the walls. */
    private boolean along(Room q, String name, int y) {
        for (int[] c : edge(q)) if (object(name, c[0], q.base + y, c[1], Direction.from2DDataValue(c[2]), q.s.id)) return true;
        return false;
    }

    private boolean chance(double p) {
        return r.nextDouble() < p;
    }

    private String pick(String... of) {
        return of[r.nextInt(of.length)];
    }

    private static final String[] BOARDS = {"whiteboard_blank", "whiteboard_list", "whiteboard_numbers", "whiteboard_word"};

    /** The chance of a tape in a place where one could lie. */
    private double tape() {
        return cfg.tapeOdds <= 0 ? 0 : 1.0 / cfg.tapeOdds;
    }

    private void floorTape(Room q, double p) {
        if (!chance(p)) return;
        int free = 0;                                                                                 // a small booth can be full already: always leave somewhere to stand
        for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) if (floor(get(x, q.base, z)) && get(x, q.base + 1, z).isAir() && get(x, q.base + 2, z).isAir()) free++;
        if (free < 3) return;
        for (int t = 0; t < 12; t++) if (object("tape", q.x0 + r.nextInt(q.w), q.base + 1, q.z0 + r.nextInt(q.d), Direction.from2DDataValue(r.nextInt(4)), q.s.id)) return;
    }

    private void lamp(Room q, int x, int z, Block k) {
        set(x, q.base + q.h + 1, z, k);
    }

    // ------------------------------------------------------------------------------------------------ the rooms

    private void furnish(Room q) {
        switch (q.s.kind) {
            case CARPET -> carpet(q);
            case SPEAKER -> speakerRoom(q);
            case STAIR -> stairHall(q);
            case LONG -> longHall(q);
            case ANTENNA -> antennaHall(q);
            case VHS -> tapeRoom(q);
            case JUNCTION -> lamp(q, q.x0 + 3, q.z0 + 3, StudioBlocks.LIGHT);
            case CLOSET -> closet(q);
            case BOOTH -> booth(q);
            case GREEN -> greenRoom(q);
            case CAGE -> cage(q);
            case CONTROL -> controlDecor(q);
            case DRUM -> drums(q);
            case PIANO -> piano(q);
            case ECHO -> echo(q);
            case ARCHIVE -> archive(q);
            case STORE -> store(q);
            case REPAIR -> repair(q);
            case ORCHESTRA -> orchestra(q);
            case SET -> televisionSet(q);
            case THEATRE -> theatre(q);
            case AIRCON -> airCon(q);
            case COPY -> beforeTheGlass(q);
            case CLOCKS -> clocks(q);
            case LONE -> lone(q);
            case CHAIRS -> chairs(q);
            case FOLEY -> foley(q);
            case MASTER -> mastering(q);
            case DUPE -> duplication(q);
            case RADIO -> radio(q);
            case LAMPS -> lampStore(q);
            case DOCK -> dock(q);
            case LOT -> backlot(q);
            case HATCH -> hatch(q);
        }
        doorside(q);
        if (q.s.kind == Kind.COPY) copy(q);
        if (q.s.kind.strange() || q.s.kind == Kind.ECHO || q.s.kind == Kind.MASTER || q.s.kind == Kind.LOT || q.s.kind == Kind.DOCK) return;
        if (q.s.kind != Kind.JUNCTION && q.s.kind != Kind.BOOTH && !q.features.contains("empty")) decor(q);
    }

    /** Beside the ways in: a switch inside, and outside a number, or a light over the door. */
    private void doorside(Room q) {
        boolean one = q.s.kind == Kind.CARPET;
        int got = 0;
        for (Gap g : q.gaps) {
            Direction in = g.from == q.s.id ? dir(g.side ^ 1) : dir(g.side);
            Direction side = in.getClockWise();
            int first = r.nextBoolean() ? 1 : -1;
            for (int t = 0; t < 4 && (got == 0 || !one); t++) {
                int k = (t % 2 == 0 ? first : -first) * (g.half + 1 + t / 2);
                int x = g.x + in.getStepX() + side.getStepX() * k, z = g.z + in.getStepZ() + side.getStepZ() * k;
                if (!q.in(x, z) || !get(x, q.base + 2, z).isAir() || !wall(get(x - in.getStepX(), q.base + 2, z - in.getStepZ()))) continue;
                set(x, q.base + 2, z, face(StudioProps.SWITCH, in));
                puts.add(new Put("switch", x, q.base + 2, z, in, q.s.id));
                got++;
                break;
            }
            int ox = g.x - in.getStepX(), oz = g.z - in.getStepZ();                                  // the corridor's side of it
            if (!in(ox, oz) || kind[at(ox, oz)] != HALL || g.how != StudioMaze.DOOR) continue;
            Direction out = in.getOpposite();
            if ((q.s.kind == Kind.SPEAKER || q.s.kind == Kind.CONTROL || q.s.kind == Kind.BOOTH || q.s.kind == Kind.DRUM || q.s.kind == Kind.PIANO || q.s.kind.hall()) && chance(0.35 * maze.params.decor))
                object(r.nextInt(Math.max(1, cfg.onAirLit)) == 0 ? "on_air_lit" : "on_air", ox, 3, oz, out, -1);
            if (chance(0.5 * maze.params.decor)) {
                int k = r.nextBoolean() ? 1 : -1;
                object("door_plate_" + (1 + r.nextInt(4)), ox + side.getStepX() * k, 2, oz + side.getStepZ() * k, out, -1);
            }
        }
        if (got == 0 && !q.gaps.isEmpty())                                                            // no wall beside any door: wherever there is one
            for (int[] c : edge(q)) {
                Direction f = Direction.from2DDataValue(c[2]);
                if (!get(c[0], q.base + 2, c[1]).isAir()) continue;
                set(c[0], q.base + 2, c[1], face(StudioProps.SWITCH, f));
                puts.add(new Put("switch", c[0], q.base + 2, c[1], f, q.s.id));
                break;
            }
    }

    private String poster() {
        if (maze.params.gen >= 2 && cfg.ovalPoster > 0 && r.nextInt(cfg.ovalPoster) == 0) return "poster_oval";
        if (maze.params.gen >= 2) return r.nextInt(Math.max(1, cfg.sunPoster)) == 0 ? "poster_sun" : pick(POSTERS);
        return r.nextInt(Math.max(1, cfg.sunPoster)) == 0 ? "poster_sun" : pick("poster_gig", "poster_patience", "poster_blank");
    }

    /** What else hangs on walls [23 Dec]: posters of one block, bigger ones, what is in a room's walls, and what is in a corridor's. */
    private static final String[] POSTERS = {"poster_gig", "poster_patience", "poster_blank", "poster_air", "poster_dates", "poster_jazz", "poster_opera", "poster_moon", "poster_stairs", "poster_loud", "poster_lift", "poster_testcard", "poster_heard",
            "poster_torn", "poster_hands", "poster_sale", "poster_eye", "poster_howto"},
            BIG = {"poster_big", "poster_tower", "poster_wide", "poster_sea", "album_wall", "wave_picture", "lyrics", "tapestry"},
            HUNG = {"album_one", "photo_band", "photo_one", "calendar", "diffuser", "diffuser", "sign_quiet", "wall_phone", "key_rack", "guitar", "guitar", "neon_note_off", "neon_note", "shelf_trophies", "wall_fan", "ac_window", "ac_split", "dartboard", "patch_bay", "light_box"},
            ALONG = {"sign_studio_a", "sign_studio_b", "sign_studio_c", "sign_quiet", "sign_smoke", "wall_phone", "photo_band", "photo_one", "album_one", "calendar", "ac_window", "wall_fan", "key_rack"};

    private void hung(Room q, double k) {
        if (q.s.kind.small()) {
            if (chance(0.5 * k)) along(q, r.nextBoolean() ? poster() : pick(HUNG), 2);
            return;
        }
        int walls = 2 * (q.w + q.d);
        for (int n = (int) Math.round(walls / 24.0 * k); n > 0; n--) along(q, pick(HUNG), 2);
        for (int n = (int) Math.round(walls / 34.0 * k); n > 0; n--) along(q, pick(BIG), 2);
        for (int n = (int) Math.round(walls / 40.0 * k); n > 0; n--) along(q, poster(), 2);
        if (chance(0.3 * k)) along(q, "ac_split", 4);
    }

    /** What walls have on them: sockets low down every few blocks, things by some doors, pictures at eye height, a smoke detector. */
    private void decor(Room q) {
        double k = maze.params.decor;
        if (q.s.kind == Kind.CARPET) {                                                               // nearly nothing: that is the point of them
            for (int n = 1 + r.nextInt(2); n > 0; n--) if (chance(k)) along(q, "outlet", 1);
            if (chance(0.22 * k)) along(q, poster(), 2);
            if (maze.params.gen >= 2 && chance(0.25 * k)) along(q, r.nextInt(3) == 0 ? pick(BIG) : pick(HUNG), 2);
            return;
        }
        if (maze.params.gen >= 2) hung(q, k);
        int walls = 2 * (q.w + q.d);
        for (int n = (int) Math.round(walls / 9.0 * k); n > 0; n--) along(q, r.nextInt(6) == 0 ? "outlet_plug" : pick("outlet", "outlet", "outlet_single"), 1);
        if (chance(0.5 * k)) along(q, "thermostat", 2);
        if (chance(0.4 * k)) along(q, "fire_alarm", 2);
        if (chance(0.25 * k)) along(q, "phone_jack", 1);
        if (chance(0.25 * k)) along(q, "intercom", 2);
        if (!q.s.kind.small()) {
            for (int n = (int) Math.round(walls / 26.0 * k); n > 0; n--) along(q, r.nextInt(5) == 0 ? pick("record_gold", "record_platinum") : r.nextInt(4) == 0 ? "corkboard" : poster(), 2);
            if (chance(0.4 * k)) along(q, "clock", 3);
            if (chance(0.2 * k)) along(q, "tv", 3);
        }
        for (int[] s : q.speakers) if (chance(0.5 * k))                                              // the sockets their cables would go to
            for (int[] c : edge(q)) if (Math.abs(c[0] - s[0]) + Math.abs(c[1] - s[1]) <= 4 && object("xlr", c[0], q.base + 1, c[1], Direction.from2DDataValue(c[2]), q.s.id)) break;
        for (int n = Math.max(1, q.area() / 150); n > 0; n--) if (chance(0.7 * k)) object("smoke_detector", q.x0 + r.nextInt(q.w), q.base + q.h, q.z0 + r.nextInt(q.d), Direction.NORTH, q.s.id);
    }

    // ---- 01

    private void carpet(Room q) {
        for (int x = q.x0 + 1; x < q.x0 + q.w; x += 3) for (int z = q.z0 + 1; z < q.z0 + q.d; z += 3) set(x, q.base + q.h, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
        for (int n = 1 + r.nextInt(3); n > 0; n--) lamp(q, q.x0 + r.nextInt(q.w), q.z0 + r.nextInt(q.d), StudioBlocks.TILE_MISSING);
        int t = r.nextInt(12);
        if (t == 0) along(q, "chair", 1);
        else if (t == 1) along(q, "box", 1);
        floorTape(q, tape() / 8);
        if (t == 2) object("paper", q.x0 + r.nextInt(q.w), q.base + 1, q.z0 + r.nextInt(q.d), Direction.NORTH, q.s.id);
    }

    // ---- 03

    private void panels(Room q, int step, Block lamp) {
        for (int x = q.x0 + 2; x < q.x0 + q.w - 1; x += step) for (int z = q.z0 + 2; z < q.z0 + q.d - 1; z += step) lamp(q, x, z, lamp);
    }

    /** Something heavy along the walls: a double cabinet, the board, the chairs. */
    private void gear(Room q, int cabinets) {
        for (int n = cabinets; n > 0; n--) cabinet(q);
        if (chance(0.6)) for (int[] c : edge(q)) {                                                    // the board stands a step out from the wall
            Direction f = Direction.from2DDataValue(c[2]);
            if (object(pick(BOARDS), c[0] + f.getStepX(), q.base + 1, c[1] + f.getStepZ(), f, q.s.id)) break;
        }
        if (chance(0.6)) for (int n = 1 + r.nextInt(3); n > 0; n--) along(q, "chair_leaning", 1);
        if (chance(0.25)) along(q, "chairs_stacked", 1);
        if (chance(0.3)) along(q, pick("flight_case", "flight_cases", "box"), 1);
    }

    private boolean cabinet(Room q) {
        for (int[] c : edge(q)) {
            Direction f = Direction.from2DDataValue(c[2]), side = f.getClockWise();
            int x2 = c[0] + side.getStepX(), z2 = c[1] + side.getStepZ();
            if (!q.in(x2, z2) || !free(q, c[0], c[1]) || !free(q, x2, z2) || !wall(get(x2 - f.getStepX(), q.base + 1, z2 - f.getStepZ()))) continue;
            solid[at(c[0], c[1])] = solid[at(x2, z2)] = true;
            if (!whole(q)) { solid[at(c[0], c[1])] = solid[at(x2, z2)] = false; continue; }
            for (int y = 1; y <= 2; y++) { set(c[0], q.base + y, c[1], face(StudioBlocks.CABINET, f)); set(x2, q.base + y, z2, face(StudioBlocks.CABINET, f)); }
            puts.add(new Put("cabinet", c[0], q.base + 1, c[1], f, q.s.id));
            return true;
        }
        return false;
    }

    private boolean free(Room q, int x, int z) {
        return q.in(x, z) && !keep[at(x, z)] && !solid[at(x, z)] && get(x, q.base + 1, z).isAir() && get(x, q.base + 2, z).isAir() && floor(get(x, q.base, z));
    }

    /** Panes two wide and four high along a wall, as far as the wall goes unbroken. {@code wrecked}: most of them gone, dull black behind. */
    private int mirror(Room q, Direction f, boolean wrecked) {
        int n = 0;
        Direction right = f.getCounterClockWise();
        List<int[]> e = edge(q, f);
        if (right == Direction.WEST || right == Direction.NORTH) Collections.reverse(e);              // from the viewer's left
        for (int k = 0; k + 1 < e.size(); k++) {
            int[] c = e.get(k), d = e.get(k + 1);
            if (Math.abs(c[0] - d[0]) + Math.abs(c[1] - d[1]) != 1) continue;
            boolean ok = true;
            for (int[] p : new int[][]{c, d}) for (int y = 1; y <= 4; y++) ok &= wall(get(p[0] - f.getStepX(), q.base + y, p[1] - f.getStepZ()));
            if (!ok) continue;
            boolean gone = wrecked && r.nextInt(5) < 3;
            for (int half = 0; half < 2; half++) for (int y = 1; y <= 4; y++) {
                int[] p = half == 0 ? c : d;
                set(p[0] - f.getStepX(), q.base + y, p[1] - f.getStepZ(), gone ? Blocks.CONCRETE.black().defaultBlockState()
                        : face(StudioProps.MIRROR, f).setValue(StudioProps.Mirror.ROW, 4 - y).setValue(StudioProps.Mirror.SECOND, half == 1));
            }
            n += 2;
            k++;
        }
        if (n > 0) q.features.add(wrecked ? "wrecked" : "mirror");
        return n;
    }

    private void niche(Room q) {
        for (int[] c : edge(q)) {
            Direction f = Direction.from2DDataValue(c[2]);
            int x = c[0] - f.getStepX(), z = c[1] - f.getStepZ(), bx = x - f.getStepX(), bz = z - f.getStepZ();
            if (!in(x, z) || !in(bx, bz) || kind[at(bx, bz)] != NONE || !wall(get(x, q.base + 3, z)) || !get(c[0], q.base + 2, c[1]).isAir()) continue;
            set(x, q.base + 2, z, face(StudioBlocks.NICHE, f));
            set(x, q.base + 3, z, face(StudioBlocks.NICHE_TOP, f));
            q.features.add("niche");
            return;
        }
    }

    /** The vents up high and the pipe under them, along one wall. */
    private void pipes(Room q, Direction f) {
        List<int[]> e = edge(q, f);
        int y = q.base + q.h - 3;
        int[] vents = {q.w / 4, q.w * 3 / 4};
        for (int k = 0; k < e.size(); k++) {
            int[] c = e.get(k);
            boolean vent = k == vents[0] || k == vents[1];
            if (vent && get(c[0], y + 1, c[1]).isAir() && wall(get(c[0] - f.getStepX(), y + 1, c[1] - f.getStepZ()))) { set(c[0], y + 1, c[1], face(StudioBlocks.VENT, f)); puts.add(new Put("vent", c[0], y + 1, c[1], f, q.s.id)); }
            if (get(c[0], y, c[1]).isAir() && wall(get(c[0] - f.getStepX(), y, c[1] - f.getStepZ())))
                set(c[0], y, c[1], face(StudioBlocks.CONDUIT, f).setValue(StudioShapes.Conduit.RUN, StudioShapes.Run.HORIZONTAL));
        }
    }

    private boolean speaker(Room q, String name, int x, int z, Direction f) {
        if (!object(name, x, q.base + 1, z, f, q.s.id)) return false;
        if (!name.equals("amp")) q.speakers.add(new int[]{x, z});
        return true;
    }

    private static final String[] SPEAKERS = {"speaker_pole", "speaker_pole", "speaker_stack", "speaker_column", "speaker_column", "speaker_low", "speaker_stand", "speaker_monitor", "speaker_open"};

    /** Speakers a step or two out from the walls and here and there on the floor, facing the middle, and the cables between them. */
    private void speakers(Room q, int n) {
        for (int t = 0; t < 60 && n > 0; t++) {
            List<int[]> e = edge(q);
            if (e.isEmpty()) break;
            int[] c = e.get(0);
            Direction f = Direction.from2DDataValue(c[2]);
            int out = r.nextInt(4) == 0 ? 3 + r.nextInt(3) : r.nextInt(3);
            if (speaker(q, SPEAKERS[r.nextInt(SPEAKERS.length)], c[0] + f.getStepX() * out, c[1] + f.getStepZ() * out, f)) n--;
        }
        if (chance(0.5) && !q.speakers.isEmpty()) {
            int[] s = q.speakers.get(r.nextInt(q.speakers.size()));
            for (int k = 0; k < 4; k++) if (speaker(q, "amp", s[0] + StudioMaze.DX[k], s[1] + StudioMaze.DZ[k], facing(q, s[0], s[1]))) break;
        }
        cables(q, false);
    }

    private Direction facing(Room q, int x, int z) {
        double dx = q.x0 + q.w / 2.0 - x, dz = q.z0 + q.d / 2.0 - z;
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void speakerRoom(Room q) {
        panels(q, 4, StudioBlocks.LIGHT);
        level(q);
        List<Direction> sides = new ArrayList<>(List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST));
        Collections.shuffle(sides, r);
        if (chance(0.55)) mirror(q, sides.get(0), false);
        if (chance(0.15)) mirror(q, sides.get(1), true);
        if (chance(0.7)) niche(q);
        pipes(q, sides.get(2));
        if (q.features.stream().noneMatch(s -> s.equals("gallery"))) {
            int cx = q.x0 + q.w / 2, cz = q.z0 + q.d / 2;
            lamp(q, cx, cz, StudioBlocks.CEILING);
            object("fan_big", cx, q.base + q.h, cz, Direction.NORTH, q.s.id);
        }
        if (chance(0.25)) desk(q);
        speakers(q, 5 + r.nextInt(4) + q.area() / 90);
        gear(q, 1 + r.nextInt(2));
        if (chance(0.12)) along(q, pick("rack", "rack_full"), 1);
    }

    /** The desk in the open floor, facing a wall. */
    private boolean desk(Room q) {
        for (int t = 0; t < 12; t++) {
            Direction f = Direction.from2DDataValue(r.nextInt(4)), side = f.getClockWise();
            int x = q.x0 + 3 + r.nextInt(Math.max(1, q.w - 6)), z = q.z0 + 3 + r.nextInt(Math.max(1, q.d - 6));
            if (desk(q, x, z, f, side, 3)) return true;
        }
        return false;
    }

    private boolean desk(Room q, int x, int z, Direction f, Direction side, int n) {
        int from = -(n / 2);
        for (int k = 0; k < n; k++) if (!free(q, x + side.getStepX() * (from + k), z + side.getStepZ() * (from + k))) return false;
        for (int k = 0; k < n; k++) solid[at(x + side.getStepX() * (from + k), z + side.getStepZ() * (from + k))] = true;
        if (!whole(q)) {
            for (int k = 0; k < n; k++) solid[at(x + side.getStepX() * (from + k), z + side.getStepZ() * (from + k))] = false;
            return false;
        }
        for (int k = 0; k < n; k++)
            set(x + side.getStepX() * (from + k), q.base + 1, z + side.getStepZ() * (from + k), face(StudioBlocks.DESK, f).setValue(StudioBlocks.Desk.LEFT, k == n - 1).setValue(StudioBlocks.Desk.RIGHT, k == 0));
        puts.add(new Put("desk", x, q.base + 1, z, f, q.s.id));
        if (chance(tape())) {                                                                         // a cassette left on it
            set(x, q.base + 2, z, StudioProps.state("tape_desk", f, 0));
            puts.add(new Put("tape_desk", x, q.base + 2, z, f, q.s.id));
        }
        return true;
    }

    // ---- stages, wells and galleries

    /** A length of wall nothing opens in, seen as a rectangle of floor: u along it, v out from it. */
    private final class Side {
        final Room q;
        final Direction f, u;
        final int len, ox, oz;

        Side(Room q, Direction f) {
            this.q = q;
            this.f = f;
            u = f.getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
            len = u == Direction.EAST ? q.w : q.d;
            ox = f == Direction.WEST ? q.x0 + q.w - 1 : q.x0;
            oz = f == Direction.NORTH ? q.z0 + q.d - 1 : q.z0;
        }

        int x(int i, int v) {
            return ox + u.getStepX() * i + f.getStepX() * v;
        }

        int z(int i, int v) {
            return oz + u.getStepZ() * i + f.getStepZ() * v;
        }

        boolean clear(int i0, int i1, int v0, int v1) {
            for (int i = i0; i <= i1; i++) for (int v = v0; v <= v1; v++) {
                int x = x(i, v), z = z(i, v);
                if (!q.in(x, z) || keep[at(x, z)] || solid[at(x, z)] || !get(x, q.base + 1, z).isAir()) return false;
            }
            return true;
        }
    }

    private void level(Room q) {
        int t = r.nextInt(100);
        List<Direction> sides = new ArrayList<>(List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST));
        Collections.shuffle(sides, r);
        for (Direction f : sides) {
            Side s = new Side(q, f);
            if (t < 16) { if (stage(s)) return; }
            else if (t < 30) { if (well(s)) return; }
            else if (t < 44) { if (q.base <= 0 && q.h + q.base >= 9 && gallery(s)) return; }
            else return;
        }
    }

    /** Where along its wall the last stage made begins and ends. */
    private int stageA, stageZ;

    /** A raised stage along a wall: two up, three wide stairs. */
    private boolean stage(Side s) {
        int deep = 4, a = 0, z = s.len - 1;
        while (a < z && !s.clear(a, a, 0, deep + 2)) a++;
        while (z > a && !s.clear(z, z, 0, deep + 2)) z--;
        if (z - a < 6 || !s.clear(a, z, 0, deep + 2)) return false;
        Room q = s.q;
        for (int i = a; i <= z; i++) for (int v = 0; v < deep; v++) for (int y = 1; y <= 2; y++) set(s.x(i, v), q.base + y, s.z(i, v), StudioBlocks.FLOOR);
        for (int i = a; i <= z; i++) for (int v = 0; v < deep; v++) solid[at(s.x(i, v), s.z(i, v))] = true;
        int mid = (a + z) / 2;
        for (int i = mid - 1; i <= mid + 1; i++) {
            set(s.x(i, deep), q.base + 1, s.z(i, deep), StudioBlocks.FLOOR);
            set(s.x(i, deep), q.base + 2, s.z(i, deep), stair(s.f.getOpposite()));
            set(s.x(i, deep + 1), q.base + 1, s.z(i, deep + 1), stair(s.f.getOpposite()));
            solid[at(s.x(i, deep), s.z(i, deep))] = solid[at(s.x(i, deep + 1), s.z(i, deep + 1))] = true;
        }
        if (!whole(q)) throw new IllegalStateException("a stage in the way");
        if (q.s.kind != Kind.THEATRE) mic(q, s.x(mid, 1), q.base + 3, s.z(mid, 1), s.f);
        stageA = a;
        stageZ = z;
        q.features.add("stage");
        q.featureAt = new BlockPos(s.x(mid, deep + 2), q.base + 1, s.z(mid, deep + 2));
        return true;
    }

    private void mic(Room q, int x, int y, int z, Direction f) {
        object("mic", x, y, z, f, q.s.id);
    }

    /** A sunken square, two down, with steps into it. (Not in a room that is already a step down: there is only so much under the floor.) */
    private boolean well(Side s) {
        Room q = s.q;
        if (q.base < 0) return false;
        int w = 6 + r.nextInt(2), i0 = (s.len - w) / 2, v0 = 3;
        if (!s.clear(i0 - 1, i0 + w, v0 - 1, v0 + 6)) return false;
        int b0 = q.base;
        for (int i = i0; i < i0 + w; i++) for (int v = v0; v < v0 + 6; v++) {
            int x = s.x(i, v), z = s.z(i, v);
            set(x, b0 - 2, z, StudioBlocks.FLOOR);
            set(x, b0 - 1, z, AIR);
            set(x, b0, z, AIR);
        }
        for (int i = i0 - 1; i <= i0 + w; i++) for (int v = v0 - 1; v <= v0 + 6; v++) {
            boolean in = i >= i0 && i < i0 + w && v >= v0 && v < v0 + 6;
            if (!in) for (int y = -2; y < 0; y++) set(s.x(i, v), b0 + y, s.z(i, v), StudioBlocks.FLOOR);
            keep[at(s.x(i, v), s.z(i, v))] = true;                                                  // nothing stands on the edge or down there
        }
        int mid = i0 + w / 2;
        Direction up = s.f;                                                                          // the steps are on the side away from the wall: climbing them you walk out into the room
        for (int i = mid - 1; i <= mid + 1; i++) {
            set(s.x(i, v0 + 5), b0, s.z(i, v0 + 5), stair(up));
            set(s.x(i, v0 + 5), b0 - 1, s.z(i, v0 + 5), StudioBlocks.FLOOR);
            set(s.x(i, v0 + 4), b0 - 1, s.z(i, v0 + 4), stair(up));
        }
        q.features.add("well");
        q.featureAt = new BlockPos(s.x(mid, v0 + 6), b0 + 1, s.z(mid, v0 + 6));
        return true;
    }

    /** A gallery along a wall, five up, with a stair to it along the same wall and a rail. */
    private boolean gallery(Side s) {
        if (s.len < 14) return false;
        Room q = s.q;
        boolean flip = r.nextBoolean();
        for (int t = 0; t < 2; t++, flip = !flip) {
            boolean fl = flip;
            java.util.function.IntUnaryOperator I = i -> fl ? s.len - 1 - i : i;
            if (!s.clear(Math.min(I.applyAsInt(0), I.applyAsInt(6)), Math.max(I.applyAsInt(0), I.applyAsInt(6)), 0, 2)) continue;
            Direction up = fl ? s.u.getOpposite() : s.u;
            for (int k = 0; k < 5; k++) for (int v = 0; v < 3; v++) {
                int x = s.x(I.applyAsInt(k + 1), v), z = s.z(I.applyAsInt(k + 1), v);
                for (int y = 1; y <= k; y++) set(x, q.base + y, z, StudioBlocks.FLOOR);
                set(x, q.base + 1 + k, z, stair(up));
                solid[at(x, z)] = true;
            }
            for (int v = 0; v < 3; v++) keep[at(s.x(I.applyAsInt(0), v), s.z(I.applyAsInt(0), v))] = true;
            for (int i = 6; i < s.len; i++) for (int v = 0; v < 3; v++) {
                int x = s.x(I.applyAsInt(i), v), z = s.z(I.applyAsInt(i), v);
                set(x, q.base + 5, z, v == 1 && i % 4 == 0 ? StudioBlocks.LIGHT : StudioBlocks.FLOOR);
                if (v == 2) set(x, q.base + 6, z, Blocks.IRON_BARS);
            }
            if (!whole(q)) throw new IllegalStateException("a gallery stair in the way");
            q.features.add("gallery");
            q.featureAt = new BlockPos(s.x(I.applyAsInt(0), 1), q.base + 1, s.z(I.applyAsInt(0), 1));
            return true;
        }
        return false;
    }

    private void stairHall(Room q) {
        panels(q, 4, StudioBlocks.LIGHT);
        int cx = q.x0 + q.w / 2, cz = q.z0 + q.d / 2;                                                 // the stairwell stands in the middle of it, and opens on any side
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = cz - 5; z <= cz + 5; z++) if (q.in(x, z)) keep[at(x, z)] = true;
        pipes(q, Direction.from2DDataValue(r.nextInt(4)));
        speakers(q, 2 + r.nextInt(3));
        gear(q, 1);
    }

    // ---- 04

    private void longHall(Room q) {
        boolean ax = q.s.alongX, dark = q.s.darkHigh;
        int len = ax ? q.w : q.d, across = ax ? q.d : q.w;
        // i runs from the lit end to the dark one, j across
        java.util.function.IntBinaryOperator X = (i, j) -> ax ? (dark ? q.x0 + i : q.x0 + len - 1 - i) : q.x0 + j, Z = (i, j) -> ax ? q.z0 + j : dark ? q.z0 + i : q.z0 + len - 1 - i;
        for (int i = 6, n = 0; i < len - 16; i += 12, n++) for (int j : new int[]{across / 3, across - 1 - across / 3})
            lamp(q, X.applyAsInt(i, j), Z.applyAsInt(i, j), n > 0 && r.nextInt(4) == 0 ? StudioBlocks.LIGHT_OFF : StudioBlocks.LIGHT_DIM);
        for (int i = len - 14; i < len - 4; i += 6) lamp(q, X.applyAsInt(i, across / 2), Z.applyAsInt(i, across / 2), StudioBlocks.LIGHT_OFF);
        for (int i = 12; i < len - 3; i += 12) object("fan", X.applyAsInt(i, across / 2), q.base + q.h, Z.applyAsInt(i, across / 2), Direction.NORTH, q.s.id);
        Direction low = ax ? Direction.SOUTH : Direction.EAST, high = low.getOpposite();
        boolean mirrorLow = r.nextBoolean();
        Direction shine = mirrorLow ? low : high, racks = shine.getOpposite();
        mirror(q, shine, false);
        int rackJ = racks == low ? 0 : across - 1, pillarJ = racks == low ? 2 : across - 3;
        for (int i = 9; i < len - 6; i += 12) {                                                       // white pillars down the racks' side
            int x = X.applyAsInt(i, pillarJ), z = Z.applyAsInt(i, pillarJ);
            if (!free(q, x, z)) continue;
            solid[at(x, z)] = true;
            if (!whole(q)) { solid[at(x, z)] = false; continue; }
            for (int y = 1; y <= q.h; y++) set(x, q.base + y, z, StudioBlocks.WALL_PLAIN);
            q.features.add("pillar");
        }
        for (int i = 3 + r.nextInt(3); i < len - 5; i += 4 + r.nextInt(4)) {
            int x = X.applyAsInt(i, rackJ), z = Z.applyAsInt(i, rackJ);
            object(r.nextInt(5) < 3 ? "rack_full" : r.nextInt(3) == 0 ? "flight_cases" : "rack", x, q.base + 1, z, racks, q.s.id);
        }
        for (int t = 0; t < 20; t++)                                                                  // the desk, near the end you can see
            if (desk(q, X.applyAsInt(4 + r.nextInt(10), 3 + r.nextInt(across - 6)), Z.applyAsInt(4 + r.nextInt(10), 3 + r.nextInt(across - 6)), dir(ax ? (dark ? 1 : 0) : dark ? 3 : 2).getOpposite(),
                    (ax ? Direction.SOUTH : Direction.EAST), 3)) break;
        speakers(q, 4 + len / 16);
        cabinet(q);
        cabinet(q);
    }

    // ---- 02

    private void antennaHall(Room q) {
        // an inner wall down one short side (red windows in it) and one long side (dim ones), so there is something behind the glass that is not the next room
        Direction red = q.w < q.d ? (r.nextBoolean() ? Direction.SOUTH : Direction.NORTH) : r.nextBoolean() ? Direction.EAST : Direction.WEST;
        Direction dim = red.getAxis() == Direction.Axis.Z ? (r.nextBoolean() ? Direction.EAST : Direction.WEST) : r.nextBoolean() ? Direction.SOUTH : Direction.NORTH;
        windows(q, red, StudioBlocks.WINDOW_RED, 2, 4, 2);
        windows(q, dim, StudioBlocks.WINDOW_DIM, 2, 6, 3);
        for (Direction f : new Direction[]{red, dim}) {                                               // a beam stepping down along them
            Side s = new Side(q, f);
            for (int i = 0; i < s.len; i++) for (int y = q.h - 1; y <= q.h; y++) set(s.x(i, 1), q.base + y, s.z(i, 1), StudioBlocks.WALL);
        }
        // the partitions: runs off the walls and off each other, never closing anything in
        int want = q.area() / 22, runs = 0;
        for (int t = 0; t < 300 && want > 0; t++) {
            boolean ax = r.nextBoolean();
            int x = q.x0 + 2 + r.nextInt((q.w - 3) / 3) * 3, z = q.z0 + 2 + r.nextInt((q.d - 3) / 3) * 3, len = 3 + r.nextInt(3) * 3 + 1;
            if (r.nextBoolean()) { if (ax) x -= x - q.x0 < 4 ? x - q.x0 : 0; else z -= z - q.z0 < 4 ? z - q.z0 : 0; }
            List<int[]> did = new ArrayList<>();
            boolean ok = true;
            for (int k = 0; k < len && ok; k++) {
                int px = x + (ax ? k : 0), pz = z + (ax ? 0 : k);
                if (!q.in(px, pz) || keep[at(px, pz)] || kind[at(px, pz)] == NONE) { ok = k >= 3; break; }
                if (solid[at(px, pz)]) continue;
                if (!get(px, q.base + 1, pz).isAir() || !get(px, q.base + 2, pz).isAir() || !get(px, q.base + 3, pz).isAir()) { ok = false; break; }
                solid[at(px, pz)] = true;
                did.add(new int[]{px, pz});
            }
            if (did.size() < 3 || !ok || !whole(q, true)) {
                for (int[] c : did) solid[at(c[0], c[1])] = false;
                continue;
            }
            for (int[] c : did) {
                for (int y = 1; y <= 2; y++) set(c[0], q.base + y, c[1], StudioBlocks.PARTITION);
                set(c[0], q.base + 3, c[1], StudioBlocks.PARTITION_CAP);
            }
            want -= did.size() / 2;
            runs++;
            if (r.nextInt(5) < 3) {                                                                  // an antenna stands up from behind it
                int[] c = did.get(r.nextInt(did.size()));
                int s = r.nextBoolean() ? 1 : -1;
                Direction f = Direction.from2DDataValue(r.nextInt(4));
                object(pick("antenna", "antenna_bent"), c[0] + (ax ? 0 : s), q.base + 1, c[1] + (ax ? s : 0), f, q.s.id);
            }
        }
        for (int k = 0; k < runs; k++) q.features.add("partition");
        for (int n = Math.max(2, q.area() / 90), t = 0; n > 0 && t < 60; t++) if (object("placard", q.x0 + 2 + r.nextInt(q.w - 4), q.base + q.h, q.z0 + 2 + r.nextInt(q.d - 4), Direction.NORTH, q.s.id)) n--;
        speakers(q, 2 + r.nextInt(2));
    }

    private void windows(Room q, Direction f, Block glass, int y0, int n, int m) {
        Side s = new Side(q, f);
        boolean[] gap = new boolean[s.len];
        for (int i = 0; i < s.len; i++) gap[i] = keep[at(s.x(i, 0), s.z(i, 0))];
        for (int i = 0; i < s.len; i++) {
            int x = s.x(i, 0), z = s.z(i, 0);
            if (gap[i]) {                                                                             // the way in goes through it
                for (int y = 5; y <= q.h; y++) set(x, q.base + y, z, StudioBlocks.WALL);
                continue;
            }
            for (int y = 1; y <= q.h; y++) set(x, q.base + y, z, StudioBlocks.WALL);
            solid[at(x, z)] = true;
            kind[at(x, z)] = NONE;
        }
        boolean any = false;
        for (; n >= 1 && !any; n = maze.params.gen >= 2 ? n - 1 : 0) for (int i = 1; i + n < s.len; ) {        // (a narrower one, on a wall that is mostly ways in)
            boolean ok = true;
            for (int k = -1; k <= n && ok; k++) ok = i + k < s.len && !gap[i + k];
            if (!ok) { i++; continue; }
            for (int k = 0; k < n; k++) for (int y = 0; y < m; y++) set(s.x(i + k, 0), q.base + y0 + y, s.z(i + k, 0), face(glass, f));
            q.features.add(glass == StudioBlocks.WINDOW_RED ? "red window" : "dim window");
            any = true;
            i += n + 2;
        }
    }

    // ---- 05

    private void tapeRoom(Room q) {
        panels(q, 4, StudioBlocks.LIGHT);
        double cx = q.x0 + (q.w - 1) / 2.0, cz = q.z0 + (q.d - 1) / 2.0;
        int n = 7 + r.nextInt(3);
        double turn = r.nextDouble() * Math.PI;
        for (int k = 0; k < n; k++) for (int t = 0; t < 5; t++) {
            double a = turn + k * Math.PI * 2 / n + (r.nextDouble() - 0.5) * 0.25, rad = 4.3 + r.nextDouble() * 0.9 - t * 0.2;
            int x = (int) Math.round(cx + Math.cos(a) * rad), z = (int) Math.round(cz + Math.sin(a) * rad);
            if (speaker(q, r.nextInt(3) == 0 ? "speaker_column" : "speaker_stand", x, z, facing(q, x, z))) break;
        }
        cables(q, true);
        q.features.add("ring");
    }

    // ---- the small ones

    private Gap way(Room q) {
        return q.gaps.isEmpty() ? null : q.gaps.get(0);
    }

    private void closet(Room q) {
        lamp(q, q.x0 + 1, q.z0 + 1, StudioBlocks.LIGHT_DIM);
        if (chance(0.25)) {                                                                          // some have nothing in them at all
            q.features.add("empty");
            return;
        }
        along(q, "rack_full", 1);
        if (chance(0.5)) along(q, "speaker_open", 1);
        if (chance(0.7)) along(q, "cable_coil", 2);
        if (chance(0.4)) along(q, "cable_coil", 2);
        if (chance(0.3)) along(q, "box", 1);
    }

    /** A dark little room with a desk against a window, and a bright one on the other side of it. */
    private void control(Room q) {
        for (Direction f : Direction.Plane.HORIZONTAL.stream().sorted((p, t) -> (t.getAxis() == Direction.Axis.Z ? q.w : q.d) - (p.getAxis() == Direction.Axis.Z ? q.w : q.d)).toList()) {
            Side s = new Side(q, f);
            List<Integer> good = new ArrayList<>();
            for (int i = 0; i < s.len; i++) {
                Room o = room(s.x(i, -2), s.z(i, -2));
                if (o != null && o != q && o.s.kind == Kind.SPEAKER && wall(get(s.x(i, -1), 2, s.z(i, -1))) && wall(get(s.x(i, -1), 3, s.z(i, -1)))) good.add(i);
            }
            if (good.size() < 3) continue;
            for (int i : good) for (int y = 2; y <= 3; y++) set(s.x(i, -1), y, s.z(i, -1), StudioBlocks.GLASS_CONTROL);
            q.features.add("window");
            int mid = good.get(good.size() / 2);
            Direction side = f.getClockWise();
            for (int n = 3; n >= 1; n--) if (desk(q, s.x(mid, 0), s.z(mid, 0), f, side, n)) break;
            return;
        }
        desk(q, q.x0 + q.w / 2, q.z0 + q.d / 2, q.w > q.d ? Direction.SOUTH : Direction.EAST, q.w > q.d ? Direction.WEST : Direction.SOUTH, 1);
    }

    private void controlDecor(Room q) {
        if (!q.features.contains("window")) lamp(q, q.x0 + 1, q.z0 + 1, StudioBlocks.LIGHT_DIM);       // (with no bright room beside it, it needs a lamp)
        along(q, "chair", 1);
        along(q, "speaker_monitor", 1);
        along(q, "xlr", 1);
        if (chance(0.5)) along(q, "headphones", 2);
        floorTape(q, tape());
        for (int n = 4 + r.nextInt(5); n > 0; n--) along(q, "foam", 2 + r.nextInt(2));
    }

    private void booth(Room q) {
        lamp(q, q.x0 + 1, q.z0 + 1, StudioBlocks.LIGHT_DIM);
        object("mic", q.x0 + 1, q.base + 1, q.z0 + 1, q.gaps.isEmpty() ? Direction.NORTH : inward(q, way(q)).getOpposite(), q.s.id);
        along(q, "headphones", 2);
        floorTape(q, tape());
        for (int y = 1; y <= 3; y++) for (Direction f : Direction.Plane.HORIZONTAL) for (int[] c : edge(q, f)) {
            boolean switchHere = y == 2 && keep[at(c[0], c[1])] && q.gaps.stream().anyMatch(g -> Math.abs(g.x - c[0]) + Math.abs(g.z - c[1]) == 2 && inward(q, g) == f);
            if (!switchHere) object("foam", c[0], q.base + y, c[1], f, q.s.id);
        }
    }

    private Direction inward(Room q, Gap g) {
        return g.from == q.s.id ? dir(g.side ^ 1) : dir(g.side);
    }

    private void greenRoom(Room q) {
        for (int x = q.x0 + 1; x < q.x0 + q.w; x += 4) for (int z = q.z0 + 1; z < q.z0 + q.d; z += 4) lamp(q, x, z, StudioBlocks.LIGHT_DIM);
        along(q, "sofa", 1);
        along(q, "mirror_bulbs", 2);
        along(q, "clothes_rail", 1);
        for (int t = 0; t < 8; t++) if (object("bottle", q.x0 + r.nextInt(q.w), q.base + 1, q.z0 + r.nextInt(q.d), Direction.NORTH, q.s.id)) break;
        if (chance(0.6)) along(q, poster(), 2);
        if (chance(0.3)) along(q, "tv", 2);
    }

    private void cage(Room q) {
        lamp(q, q.x0 + 2, q.z0 + 2, StudioBlocks.LIGHT_DIM);
        lamp(q, q.x0 + q.w - 3, q.z0 + q.d - 3, StudioBlocks.LIGHT_DIM);
        for (Direction f : Direction.Plane.HORIZONTAL) {
            Side s = new Side(q, f);
            boolean ok = true;
            for (int i = 0; i < s.len && ok; i++) for (int v = 0; v <= 3; v++) ok &= !keep[at(s.x(i, v), s.z(i, v))];
            if (!ok) continue;
            int gate = 1 + r.nextInt(s.len - 2);
            for (int i = 0; i < s.len; i++) {
                solid[at(s.x(i, 3), s.z(i, 3))] = true;
                if (i != gate) for (int y = 1; y <= q.h; y++) set(s.x(i, 3), q.base + y, s.z(i, 3), StudioProps.MESH);
            }
            for (int y = 3; y <= q.h; y++) set(s.x(gate, 3), q.base + y, s.z(gate, 3), StudioProps.MESH);
            solid[at(s.x(gate, 3), s.z(gate, 3))] = false;
            object("cage_gate", s.x(gate, 3), q.base + 1, s.z(gate, 3), f, q.s.id);
            for (int n = 12; n > 0; n--) { int i = r.nextInt(s.len), v = r.nextInt(3); object(pick("flight_cases", "flight_case", "box"), s.x(i, v), q.base + 1, s.z(i, v), f, q.s.id); }
            q.features.add("cage");
            return;
        }
        for (int n = 4; n > 0; n--) along(q, pick("flight_cases", "flight_case"), 1);
    }

    // ------------------------------------------------------------------------------------------------ [23 Dec] rooms people worked in

    /** Somewhere in the open floor, facing some way: up to {@code tries} goes. */
    private boolean about(Room q, String name, int margin, int tries) {
        for (int t = 0; t < tries; t++)
            if (object(name, q.x0 + margin + r.nextInt(Math.max(1, q.w - 2 * margin)), q.base + 1, q.z0 + margin + r.nextInt(Math.max(1, q.d - 2 * margin)), Direction.from2DDataValue(r.nextInt(4)), q.s.id)) return true;
        return false;
    }

    /** One of these a step or two from a place, turned to face it. */
    private boolean beside(Room q, String name, int x, int z, int near, int far) {
        for (int t = 0; t < 24; t++) {
            int px = x + r.nextInt(2 * far + 1) - far, pz = z + r.nextInt(2 * far + 1) - far, d = Math.max(Math.abs(px - x), Math.abs(pz - z));
            if (d >= near && object(name, px, q.base + 1, pz, towards(px, pz, x, z), q.s.id)) return true;
        }
        return false;
    }

    private static Direction towards(int x, int z, double tx, double tz) {
        double dx = tx - x, dz = tz - z;
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void drums(Room q) {
        panels(q, 4, StudioBlocks.LIGHT);
        int cx = q.x0 + q.w / 2, cz = q.z0 + q.d / 2;
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) if (floor(get(x, q.base, z))) set(x, q.base, z, StudioBlocks.CARPET);
        List<Direction> ways = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        Collections.shuffle(ways, r);
        outer:
        for (int t = 0; t < 9; t++) for (Direction f : ways) if (object("drum_kit", cx + t % 3 - 1, q.base + 1, cz + t / 3 - 1, f, q.s.id)) { q.features.add("drums"); break outer; }
        for (int n = 3; n > 0; n--) beside(q, "mic", cx, cz, 2, 3);
        for (int n = 1 + r.nextInt(2); n > 0; n--) along(q, "gobo", 1);
        along(q, "headphones", 2);
        along(q, "cable_coil", 2);
        if (chance(0.6)) along(q, "speaker_monitor", 1);
        if (chance(0.5)) along(q, "xlr", 1);
        floorTape(q, tape());
        for (int n = 8 + r.nextInt(8); n > 0; n--) along(q, r.nextInt(3) == 0 ? "diffuser" : "foam", 2 + r.nextInt(3));
    }

    private void piano(Room q) {
        lamp(q, q.x0 + 2, q.z0 + 2, StudioBlocks.LIGHT);
        lamp(q, q.x0 + q.w - 3, q.z0 + q.d - 3, StudioBlocks.LIGHT);
        lamp(q, q.x0 + q.w / 2, q.z0 + q.d / 2, StudioBlocks.LIGHT_DIM);
        if (chance(0.5)) mirror(q, Direction.from2DDataValue(r.nextInt(4)), false);
        for (int t = 0; t < 40; t++) {
            Direction f = Direction.from2DDataValue(r.nextInt(4));
            int x = q.x0 + 3 + r.nextInt(q.w - 6), z = q.z0 + 3 + r.nextInt(q.d - 6);
            if (!object("grand_piano", x, q.base + 1, z, f, q.s.id)) continue;
            q.features.add("piano");
            object("piano_bench", x + f.getStepX(), q.base + 1, z + f.getStepZ(), f.getOpposite(), q.s.id);
            object("piano_bench", x + f.getStepX(), q.base + 1, z + f.getStepZ(), f, q.s.id);
            beside(q, "mic", x, z, 2, 3);
            beside(q, "floor_lamp", x, z, 2, 4);
            break;
        }
        if (chance(0.6)) along(q, "armchair", 1);
        if (chance(0.5)) along(q, "music_stand", 1);
        if (chance(0.4)) along(q, "cello_case", 1);
        floorTape(q, tape());
    }

    /** Nothing in it but a loudspeaker at one end and a microphone at the other. */
    private void echo(Room q) {
        boolean ax = q.w > q.d;
        lamp(q, q.x0 + q.w / 2, q.z0 + q.d / 2, StudioBlocks.LIGHT_DIM);
        boolean flip = r.nextBoolean();
        for (int side = 0; side < 2; side++) for (int t = 0; t < 14; t++) {
            int i = (side == 0) != flip ? 1 + t / 7 : (ax ? q.w : q.d) - 2 - t / 7, j = 1 + r.nextInt((ax ? q.d : q.w) - 2);
            int x = q.x0 + (ax ? i : j), z = q.z0 + (ax ? j : i);
            Direction f = ax ? (i < 5 ? Direction.EAST : Direction.WEST) : i < 5 ? Direction.SOUTH : Direction.NORTH;
            if (side == 0 ? speaker(q, "speaker_stand", x, z, f) : object("mic", x, q.base + 1, z, f, q.s.id)) break;
        }
        q.features.add("echo");
    }

    private void archive(Room q) {
        boolean ax = q.w >= q.d;                                                                      // the rows run the long way
        int len = ax ? q.w : q.d, across = ax ? q.d : q.w, gap = len / 2, n = 0;
        for (int i = 2; i < len; i += 5) for (int j = 2; j < across; j += 3) lamp(q, q.x0 + (ax ? i : j), q.z0 + (ax ? j : i), r.nextInt(5) == 0 ? StudioBlocks.LIGHT_OFF : StudioBlocks.LIGHT_DIM);
        Direction f = ax ? Direction.SOUTH : Direction.EAST;
        for (int j = 0; j < across; j += 3) {
            boolean alike = r.nextInt(4) == 0;
            for (int i = 0; i < len; i++) {
                if (i == gap || i == 1 && j % 2 == 0 && j > 0) continue;
                if (object(r.nextInt(14) == 0 ? "tape_shelf_empty" : alike ? "tape_shelf_2" : "tape_shelf_1", q.x0 + (ax ? i : j), q.base + 1, q.z0 + (ax ? j : i), f, q.s.id)) n++;
            }
        }
        if (n > 0) q.features.add("shelves");
        about(q, "tape_machine", 0, 20);
        about(q, "box", 0, 10);
        about(q, "paper", 0, 10);
        floorTape(q, tape() * 2);
    }

    private void store(Room q) {
        panels(q, 5, StudioBlocks.LIGHT_DIM);
        for (int n = 3; n > 0; n--) along(q, r.nextInt(3) == 0 ? "rack" : "rack_full", 1);
        for (int n = 5 + r.nextInt(4); n > 0; n--) along(q, pick("flight_cases", "flight_case", "box", "amp", "speaker_monitor", "bass_drum", "cello_case", "chairs_stacked", "tv_camera", "studio_light_off", "ac_outdoor", "timpani", "gobo"), 1);
        for (int n = 3; n > 0; n--) about(q, pick("flight_cases", "music_stand_empty", "mic", "box", "speaker_open"), 1, 8);
        for (int n = 4; n > 0; n--) along(q, "cable_coil", 2);
        q.features.add("store");
    }

    private void repair(Room q) {
        panels(q, 4, StudioBlocks.LIGHT);
        for (int n = 1 + r.nextInt(2), t = 0; n > 0 && t < 3; t++)
            for (int[] c : edge(q)) {
                Direction f = Direction.from2DDataValue(c[2]);
                if (!object("workbench", c[0], q.base + 1, c[1], f, q.s.id)) continue;
                object("pegboard", c[0], q.base + 3, c[1], f, q.s.id);
                q.features.add("bench");
                n--;
                break;
            }
        for (String s : new String[]{"speaker_open", "tape_machine", "rack_full", "old_tv", "amp"}) if (chance(0.7)) along(q, s, 1);
        if (chance(0.6)) about(q, pick("speaker_open", "old_tv", "chair", "fan"), 1, 8);
        if (chance(0.5)) along(q, "key_rack", 2);
        along(q, "cable_coil", 2);
        floorTape(q, tape());
    }

    // ---- the big halls

    /** The wall with the most room before it, nothing opening in it if there is one like that. */
    private Side front(Room q) {
        Side best = null;
        int most = -1;
        for (Direction f : Direction.Plane.HORIZONTAL) {
            Side s = new Side(q, f);
            int n = r.nextInt(4);
            for (int i = 0; i < s.len; i++) if (s.clear(i, i, 0, 5)) n += 4;
            if (n > most) { most = n; best = s; }
        }
        return best;
    }

    /** Chairs in arcs about the conductor, a stand before nearly every one, and nobody. */
    private void orchestra(Room q) {
        panels(q, 5, StudioBlocks.LIGHT);
        Side s = front(q);
        int mid = s.len / 2, px = s.x(mid, 3), pz = s.z(mid, 3);
        object("podium", px, q.base + 1, pz, s.f, q.s.id);
        int depth = q.area() / s.len, chairs = 0;
        for (double rad = 4.2; rad < depth - 5; rad += 2.6) {
            int n = (int) (rad * Math.PI * 0.80 / 1.75);
            for (int k = 0; k <= n; k++) {
                double a = Math.PI * (0.10 + 0.80 * k / n);
                int i = (int) Math.round(mid + Math.cos(a) * rad), v = (int) Math.round(3 + Math.sin(a) * rad);
                if (i < 1 || i > s.len - 2 || v > depth - 3) continue;
                int x = s.x(i, v), z = s.z(i, v);
                Direction f = towards(x, z, px, pz);
                if (!object("chair", x, q.base + 1, z, f, q.s.id)) continue;
                chairs++;
                object(r.nextInt(6) == 0 ? "music_stand_empty" : "music_stand", x + f.getStepX(), q.base + 1, z + f.getStepZ(), f.getOpposite(), q.s.id);
            }
        }
        for (int k = 0; k < 4; k++) for (int t = 0; t < 6; t++) if (object(k < 3 ? "timpani" : "bass_drum", s.x(mid - 3 + 2 * k, depth - 2 - t % 2), q.base + 1, s.z(mid - 3 + 2 * k, depth - 2 - t % 2), s.f.getOpposite(), q.s.id)) break;
        for (int n = 6; n > 0; n--) object("microphone_hanging", q.x0 + 4 + r.nextInt(q.w - 8), q.base + q.h, q.z0 + 4 + r.nextInt(q.d - 8), Direction.NORTH, q.s.id);
        for (int n = 3; n > 0; n--) along(q, "cello_case", 1);
        for (int t = 0; t < 30; t++) if (object("grand_piano", q.x0 + 1 + r.nextInt(q.w - 2), q.base + 1, q.z0 + 1 + r.nextInt(q.d - 2), Direction.from2DDataValue(r.nextInt(4)), q.s.id)) break;
        speaker(q, "speaker_pole", s.x(1, 1), s.z(1, 1), s.f);
        speaker(q, "speaker_pole", s.x(s.len - 2, 1), s.z(s.len - 2, 1), s.f);
        if (chairs > 12) q.features.add("orchestra");
    }

    /** Three walls of a living room, from the front, and from the back what they are. */
    private void televisionSet(Room q) {
        for (int x = q.x0 + 3; x < q.x0 + q.w - 1; x += 6) for (int z = q.z0 + 3; z < q.z0 + q.d - 1; z += 6) lamp(q, x, z, StudioBlocks.LIGHT_DIM);
        Side s = null;
        int i0 = 0;
        List<Direction> ways = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        Collections.shuffle(ways, r);
        outer:
        for (Direction f : ways) {
            Side t = new Side(q, f);
            for (int o = 0; o < 4; o++) for (int sg = -1; sg <= 1; sg += 2) if (t.clear((t.len - 9) / 2 + sg * o, (t.len - 9) / 2 + sg * o + 8, 2, 8)) { s = t; i0 = (t.len - 9) / 2 + sg * o; break outer; }
        }
        if (s == null) { s = new Side(q, ways.get(0)); i0 = (s.len - 9) / 2; }
        Direction back = s.f.getOpposite(), in = s.u;
        int flats = 0;
        for (int i = 1; i <= 7; i++) if (object(i == 3 || i == 5 ? "set_window" : "set_paper", s.x(i0 + i, 2), q.base + 1, s.z(i0 + i, 2), s.f, q.s.id)) flats++;
        for (int v = 3; v <= 6; v++) {
            if (object("set_paper", s.x(i0, v), q.base + 1, s.z(i0, v), in, q.s.id)) flats++;
            if (v != 5 && object("set_paper", s.x(i0 + 8, v), q.base + 1, s.z(i0 + 8, v), in.getOpposite(), q.s.id)) flats++;
        }
        for (int i = 1; i <= 7; i++) for (int v = 3; v <= 7; v++) if (floor(get(s.x(i0 + i, v), q.base, s.z(i0 + i, v)))) set(s.x(i0 + i, v), q.base, s.z(i0 + i, v), StudioBlocks.CARPET);
        for (int i : new int[]{3, 4, 5}) if (object("sofa", s.x(i0 + i, 3), q.base + 1, s.z(i0 + i, 3), s.f, q.s.id)) break;
        for (int i : new int[]{3, 4, 5}) if (object("coffee_table", s.x(i0 + i, 5), q.base + 1, s.z(i0 + i, 5), s.f, q.s.id)) break;
        object("floor_lamp", s.x(i0 + 1, 3), q.base + 1, s.z(i0 + 1, 3), s.f, q.s.id);
        object("armchair", s.x(i0 + 1, 5), q.base + 1, s.z(i0 + 1, 5), in, q.s.id);
        object(r.nextInt(3) == 0 ? "old_tv_on" : "old_tv", s.x(i0 + 7, 6), q.base + 1, s.z(i0 + 7, 6), in.getOpposite(), q.s.id);
        if (flats >= 10) q.features.add("set");
        int on = r.nextInt(5);
        for (int k = 0; k < 3; k++) for (int t = 0; t < 6; t++) if (object(k == on ? "tv_camera_on" : "tv_camera", s.x(i0 + 1 + 3 * k + t % 2, 10 + t / 2), q.base + 1, s.z(i0 + 1 + 3 * k + t % 2, 10 + t / 2), back, q.s.id)) { q.features.add("camera"); break; }
        for (int i : new int[]{0, 8, 4}) for (int t = 0; t < 4; t++) if (object(i == 4 ? "studio_light_off" : "studio_light", s.x(i0 + i, 8 + t), q.base + 1, s.z(i0 + i, 8 + t), back, q.s.id)) break;
        for (int i = 1; i <= 7; i += 3) object("ceiling_light", s.x(i0 + i, 8), q.base + q.h, s.z(i0 + i, 8), back, q.s.id);
        for (int n = 4; n > 0; n--) along(q, pick("chair_leaning", "flight_case", "rack", "clothes_rail", "whiteboard_word", "mirror_bulbs"), 1);
        beside(q, "chair", s.x(i0 + 4, 11), s.z(i0 + 4, 11), 1, 3);
        speakers(q, 2);
    }

    private void theatre(Room q) {
        for (int x = q.x0 + 2; x < q.x0 + q.w - 1; x += 6) for (int z = q.z0 + 2; z < q.z0 + q.d - 1; z += 6) lamp(q, x, z, StudioBlocks.LIGHT_DIM);
        Side s = null;
        List<Direction> ways = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        Collections.shuffle(ways, r);
        for (Direction f : ways) if (stage(new Side(q, f))) { s = new Side(q, f); break; }
        int first = 8;
        if (s != null) {
            for (int i = stageA; i <= stageZ; i++) for (int y = 3; y <= q.h; y++)                      // the curtain across the back, and gathered at both ends of the front
                for (int v : i <= stageA + 1 || i >= stageZ - 1 ? new int[]{0, 3} : new int[]{0})
                    if (get(s.x(i, v), q.base + y, s.z(i, v)).isAir()) set(s.x(i, v), q.base + y, s.z(i, v), StudioProps.state(y == 3 ? "curtain_hem" : "curtain", s.f, 0));
            q.features.add("curtain");
            int mid = (stageA + stageZ) / 2;
            object(pick("chair", "mic", "floor_lamp", "grand_piano"), s.x(mid, 2), q.base + 3, s.z(mid, 2), s.f, q.s.id);
            for (int i = stageA + 2; i <= stageZ - 2; i += 3) object("ceiling_light", s.x(i, 5), q.base + q.h, s.z(i, 5), s.f.getOpposite(), q.s.id);
        } else { s = front(q); first = 4; }
        int depth = q.area() / s.len, mid = s.len / 2, seats = 0;
        for (int v = first; v < depth - 1; v += 2) for (int i = 1; i < s.len - 1; i++) {
            if (Math.abs(i - mid) <= 1) continue;
            if (object(r.nextInt(7) == 0 ? "theatre_seat" : "theatre_seat_up", s.x(i, v), q.base + 1, s.z(i, v), s.f.getOpposite(), q.s.id)) seats++;
        }
        if (seats > 20) q.features.add("seats");
        for (int k = 0; k < 2; k++) speaker(q, "speaker_column", s.x(k == 0 ? 0 : s.len - 1, 5), s.z(k == 0 ? 0 : s.len - 1, 5), s.f);
    }

    // ---- the strange ones

    /** Every kind there is, all of them running. */
    private void airCon(Room q) {
        panels(q, 5, StudioBlocks.LIGHT);
        int cx = q.x0 + q.w / 2, cz = q.z0 + q.d / 2, n = 0;
        object("chair", cx, q.base + 1, cz, Direction.from2DDataValue(r.nextInt(4)), q.s.id);
        for (int x = q.x0 + 1; x < q.x0 + q.w - 1; x += 2) for (int z = q.z0 + 1; z < q.z0 + q.d - 1; z += 2) {
            if (Math.max(Math.abs(x - cx), Math.abs(z - cz)) < 2) continue;
            if (object(r.nextInt(3) == 0 ? "ac_outdoor" : "ac_tower", x, q.base + 1, z, towards(x, z, cx, cz), q.s.id)) n++;
        }
        along(q, "poster_air", 2);
        for (int y = 4; y >= 2; y -= 2) for (int[] c : edge(q)) if (object(y == 4 ? "ac_split" : "ac_window", c[0], q.base + y, c[1], Direction.from2DDataValue(c[2]), q.s.id)) n++;
        if (n > 20) q.features.add("aircon");
    }

    /** The pane down the middle of the room with a copy of itself, before any other room is furnished: and the copy's own door, in the same place as yours but the other way round. */
    private void glass(Room q) {
        int across = q.s.alongX ? q.d : q.w;
        for (int j = 0; j < across; j++) {
            int x = q.x0 + (q.s.alongX ? 7 : j), z = q.z0 + (q.s.alongX ? j : 7);
            for (int y = 1; y <= q.h; y++) set(x, y, z, j > 0 && j < across - 1 && (y == 2 || y == 3) ? StudioBlocks.GLASS_CONTROL : StudioBlocks.WALL_PLAIN);
            kind[at(x, z)] = NONE;
            solid[at(x, z)] = true;
        }
        for (int i = 0; i < 7; i++) for (int j = 0; j < across; j++) {                                 // the copy's ground is nobody's: nothing is put there but by copying
            int[] c = other(q, i, j);
            kind[at(c[0], c[1])] = NONE;
            solid[at(c[0], c[1])] = true;
        }
        for (Gap g : q.gaps) {
            int x = 2 * q.x0 + q.w - 1 - g.x, z = 2 * q.z0 + q.d - 1 - g.z;
            if (!in(x, z) || g.x >= S || g.z >= S || !wall(get(x, 1, z)) || !wall(get(x, 2, z))) continue;
            Direction out = g.from == q.s.id ? dir(g.side ^ 1) : dir(g.side);                          // (the way into yours is the way out of that one)
            int ox = x + out.getStepX(), oz = z + out.getStepZ();
            if (in(ox, oz) && kind[at(ox, oz)] == HALL) keep[at(ox, oz)] = true;
            door(x, z, out, StudioProps.DOOR_LOCKED, false);
        }
    }

    /** A cell of the copy: {@code i} steps from the far wall of your half (0 the furthest from the pane), {@code j} across. */
    private static int[] other(Room q, int i, int j) {
        int k = q.s.darkHigh ? 14 - i : i;
        return new int[]{q.x0 + (q.s.alongX ? k : j), q.z0 + (q.s.alongX ? j : k)};
    }

    private void beforeTheGlass(Room q) {
        int across = q.s.alongX ? q.d : q.w, k = q.s.darkHigh ? 6 : 8;
        Direction f = q.s.alongX ? (q.s.darkHigh ? Direction.WEST : Direction.EAST) : q.s.darkHigh ? Direction.NORTH : Direction.SOUTH;
        desk(q, q.x0 + (q.s.alongX ? k : across / 2), q.z0 + (q.s.alongX ? across / 2 : k), f, f.getClockWise(), 3);
        int lx = q.s.darkHigh ? 3 : 11;
        lamp(q, q.x0 + (q.s.alongX ? lx : across / 2), q.z0 + (q.s.alongX ? across / 2 : lx), StudioBlocks.LIGHT_DIM);
        object("chair", q.x0 + (q.s.alongX ? k + f.getStepX() * 2 : across / 2), q.base + 1, q.z0 + (q.s.alongX ? across / 2 : k + f.getStepZ() * 2), f.getOpposite(), q.s.id);
        for (String s : new String[]{"speaker_monitor", "tape_machine", "sofa"}) along(q, s, 1);
        for (String s : new String[]{"headphones", "clock", "poster_eye", "photo_one", "guitar"}) along(q, s, 2);
        along(q, "xlr", 1);
        for (int n = 8; n > 0; n--) along(q, "foam", 2 + r.nextInt(2));
    }

    /** What you have on your side, on the other: turned half round about the middle of the pane. */
    private void copy(Room q) {
        int across = q.s.alongX ? q.d : q.w;
        for (int i = 0; i < 7; i++) for (int j = 0; j < across; j++) {
            int[] to = other(q, i, j);
            int x = 2 * q.x0 + q.w - 1 - to[0], z = 2 * q.z0 + q.d - 1 - to[1];
            for (int y = q.base; y <= q.base + q.h + 1; y++) set(to[0], y, to[1], about(get(x, y, z)));
        }
        q.features.add("copy");
    }

    private static BlockState about(BlockState s) {
        return s.hasProperty(StudioBlocks.Facing.FACING) ? s.setValue(StudioBlocks.Facing.FACING, s.getValue(StudioBlocks.Facing.FACING).getOpposite()) : s;
    }

    private void clocks(Room q) {
        lamp(q, q.x0 + q.w / 2, q.z0 + q.d / 2, StudioBlocks.LIGHT);
        int n = 0;
        for (int y = 1; y <= q.h; y++) for (int[] c : edge(q)) if (r.nextInt(8) > 0 && object("clock", c[0], q.base + y, c[1], Direction.from2DDataValue(c[2]), q.s.id)) n++;
        object("chair", q.x0 + q.w / 2, q.base + 1, q.z0 + q.d / 2, Direction.from2DDataValue(r.nextInt(4)), q.s.id);
        if (n > 30) q.features.add("clocks");
    }

    /** A great empty room with one lamp, and one microphone under it. */
    private void lone(Room q) {
        int cx = q.x0 + q.w / 2, cz = q.z0 + q.d / 2;
        lamp(q, cx, cz, StudioBlocks.LIGHT);
        if (object("mic", cx, q.base + 1, cz, Direction.from2DDataValue(r.nextInt(4)), q.s.id)) q.features.add("lone");
    }

    /** Rows of chairs before a television that is on. One of them is the wrong way round. */
    private void chairs(Room q) {
        lamp(q, q.x0 + q.w / 2, q.z0 + q.d / 2, StudioBlocks.LIGHT_DIM);
        Side s = front(q);
        int mid = s.len / 2, wrong = r.nextInt(20) + 6, n = 0;
        object("old_tv_on", s.x(mid, 1), q.base + 1, s.z(mid, 1), s.f, q.s.id);
        for (int v = 4; v < q.area() / s.len; v += 2) for (int i = 1; i < s.len - 1; i += 2)
            if (object("chair", s.x(i, v), q.base + 1, s.z(i, v), n == wrong ? s.f : s.f.getOpposite(), q.s.id)) n++;
        if (n > 20) q.features.add("chairs");
    }

    // ------------------------------------------------------------------------------------------------ cables

    /** Cables from speaker to speaker over the floor: each is the cheapest way over ground of random cost, so it wanders. {@code round}: the last joins the first. */
    private void cables(Room q, boolean round) {
        List<int[]> s = q.speakers;
        if (s.size() < 2) return;
        double[] cost = new double[q.w * q.d];
        for (int k = 0; k < cost.length; k++) cost[k] = 1 + 6 * r.nextDouble() * r.nextDouble();
        for (int k = 0; k + 1 < s.size() + (round ? 1 : 0); k++) {
            int[] from = s.get(k), to = s.get((k + 1) % s.size());
            if (!round && k > 0) {                                                                    // from the nearest one already joined up
                to = s.get(k + 1);
                for (int t = 0; t <= k; t++) if (dist(s.get(t), to) < dist(from, to)) from = s.get(t);
            }
            cable(q, from, to, cost);
        }
    }

    private static int dist(int[] p, int[] t) {
        return Math.abs(p[0] - t[0]) + Math.abs(p[1] - t[1]);
    }

    private void cable(Room q, int[] from, int[] to, double[] cost) {
        int n = q.w * q.d, start = (from[0] - q.x0) * q.d + from[1] - q.z0, goal = (to[0] - q.x0) * q.d + to[1] - q.z0;
        double[] best = new double[n];
        int[] prev = new int[n];
        Arrays.fill(best, 1e9);
        Arrays.fill(prev, -1);
        PriorityQueue<double[]> pq = new PriorityQueue<>((p, t) -> Double.compare(p[0], t[0]));
        best[start] = 0;
        pq.add(new double[]{0, start});
        while (!pq.isEmpty()) {
            double[] c = pq.poll();
            int i = (int) c[1];
            if (i == goal) break;
            if (c[0] > best[i]) continue;
            int x = q.x0 + i / q.d, z = q.z0 + i % q.d;
            for (int k = 0; k < 4; k++) {
                int px = x + StudioMaze.DX[k], pz = z + StudioMaze.DZ[k];
                if (!q.in(px, pz)) continue;
                int j = (px - q.x0) * q.d + pz - q.z0;
                if (j != goal) {
                    BlockState o = get(px, q.base + 1, pz);
                    if (!(o.isAir() || o.is(StudioProps.CABLE)) || !floor(get(px, q.base, pz)) || !get(px, q.base + 2, pz).isAir()) continue;
                }
                double t = c[0] + cost[j];
                if (t < best[j]) { best[j] = t; prev[j] = i; pq.add(new double[]{t, j}); }
            }
        }
        if (prev[goal] < 0) return;
        for (int i = goal; i != start; i = prev[i]) {
            int j = prev[i], x = q.x0 + i / q.d, z = q.z0 + i % q.d, px = q.x0 + j / q.d, pz = q.z0 + j % q.d;
            Direction d = px > x ? Direction.EAST : px < x ? Direction.WEST : pz > z ? Direction.SOUTH : Direction.NORTH;
            if (i != goal) wire(q, x, z, d);
            if (j != start) wire(q, px, pz, d.getOpposite());
        }
    }

    private void wire(Room q, int x, int z, Direction d) {
        BlockState s = get(x, q.base + 1, z);
        if (!s.is(StudioProps.CABLE)) s = StudioProps.CABLE.defaultBlockState();
        set(x, q.base + 1, z, s.setValue(StudioProps.Cable.side(d), true));
    }

    // ------------------------------------------------------------------------------------------------ corridors

    private void hallDecor() {
        double k = maze.params.decor;
        for (int a = 0; a < StudioMaze.N; a++) for (int c = 0; c < StudioMaze.N; c++) {
            if (maze.owner[a][c] != StudioMaze.HALL) continue;
            boolean back = maze.back[a][c];
            int x = a * 4 + 2, z = c * 4 + 2, h = back ? 3 : 4;
            for (int side = 0; side < 4; side++) {
                if (maze.get(a, c, side) != StudioMaze.WALL) continue;
                Direction f = dir(side ^ 1), u = f.getClockWise();
                int reach = back && (side == 0 || side == 2) ? 0 : 1;
                int px = x - f.getStepX() * reach, pz = z - f.getStepZ() * reach, wx = px - f.getStepX(), wz = pz - f.getStepZ();
                if (!in(px, pz) || kind[at(px, pz)] != HALL) continue;
                int na = a + StudioMaze.DX[side], nc = c + StudioMaze.DZ[side];
                boolean inside = na >= 0 && nc >= 0 && na < StudioMaze.N && nc < StudioMaze.N;
                if (inside && !back && maze.owner[na][nc] != StudioMaze.OLD && !maze.back[na][nc] && floor(get(wx - f.getStepX(), 0, wz - f.getStepZ())) && !keep[at(wx - f.getStepX(), wz - f.getStepZ())]
                        && get(px, 1, pz).isAir() && get(px, 2, pz).isAir() && get(wx - f.getStepX(), 1, wz - f.getStepZ()).isAir() && get(wx - f.getStepX(), 2, wz - f.getStepZ()).isAir()
                        && wall(get(wx, 1, wz)) && wall(get(wx, 2, wz)) && r.nextInt(120) == 0) {                            // doors along the corridor that don't open
                    door(wx, wz, f, StudioProps.DOOR_LOCKED, r.nextBoolean());
                    puts.add(new Put("locked", wx, 1, wz, f, -1));
                    keep[at(px, pz)] = true;
                    if (chance(0.5 * k)) object("door_plate_" + (1 + r.nextInt(4)), px + u.getStepX(), 2, pz + u.getStepZ(), f, -1);
                    continue;
                }
                if (back) {
                    for (int t = -1; t <= 1; t++) {
                        int qx = px + u.getStepX() * t, qz = pz + u.getStepZ() * t;
                        if (kind(qx, qz) == HALL && get(qx, 3, qz).isAir() && wall(get(qx - f.getStepX(), 3, qz - f.getStepZ())))
                            set(qx, 3, qz, face(StudioBlocks.CONDUIT, f).setValue(StudioShapes.Conduit.RUN, StudioShapes.Run.HORIZONTAL));
                    }
                    if (chance(0.3 * k)) object(pick("extinguisher", "breaker_box", "breaker_box", "junction_box"), px, 2, pz, f, -1);
                    continue;
                }
                int off = r.nextInt(3) - 1, qx = px + u.getStepX() * off, qz = pz + u.getStepZ() * off;
                if (chance(0.22 * k)) object(r.nextInt(4) == 0 ? "outlet_single" : "outlet", qx, 1, qz, f, -1);
                off = r.nextInt(3) - 1;
                qx = px + u.getStepX() * off;
                qz = pz + u.getStepZ() * off;
                if (chance(0.13 * k)) object(r.nextInt(6) == 0 ? pick("record_gold", "record_platinum") : poster(), qx, 2, qz, f, -1);
                else if (maze.params.gen >= 2 && chance(0.16 * k)) object(r.nextInt(3) == 0 ? pick(BIG) : r.nextInt(3) == 0 ? poster() : pick(ALONG), qx, 2, qz, f, -1);
                else if (chance(0.10 * k)) object(pick("fire_alarm", "thermostat", "extinguisher", "intercom", "clock", "corkboard"), qx, 2, qz, f, -1);
            }
            if (chance(0.10 * k)) object("smoke_detector", x + 1, h, z, Direction.NORTH, -1);
        }
        for (StudioMaze.End e : maze.ends) if (e.kind() == StudioMaze.END_WALL && r.nextBoolean())            // sometimes one thing, at the end of nowhere
            object(pick("chair", "box", "speaker_low", "paper", "flight_case", "mic"), e.a() * 4 + 2, 1, e.b() * 4 + 2, dir(e.back()), -1);
    }

    private int kind(int x, int z) {
        return in(x, z) ? kind[at(x, z)] : NONE;
    }

    // ------------------------------------------------------------------------------------------------ joins

    /** Partitions, mesh and rails look at what is beside them; here nothing in the world tells them, so it is done at the end. */
    private void joinUp() {
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) for (int y = LOW; y <= HIGH; y++) {
            BlockState s = get(x, y, z);
            boolean part = s.getBlock() instanceof StudioShapes.Partition, bars = s.getBlock() instanceof IronBarsBlock;
            if (!part && !bars) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState o = get(x + d.getStepX(), y, z + d.getStepZ());
                boolean on = part ? o.getBlock() instanceof StudioShapes.Partition || wall(o) : o.getBlock() instanceof IronBarsBlock || wall(o) || o.is(StudioProps.get("cage_gate"));
                s = s.setValue(StudioProps.Cable.side(d), on);
            }
            set(x, y, z, s);
        }
    }

    // ------------------------------------------------------------------------------------------------ for the world, and for tests

    /** Where in a room you could be put down: floor, with room for you, as near its middle as there is. Null if there is none. */
    public BlockPos stand(Room q) {
        BlockPos p = stand(q, false);
        return p != null ? p : stand(q, true);
    }

    /** The free cell nearest a room's middle; {@code tight}: or one with only something flat in it (foam on its wall, a cable). */
    private BlockPos stand(Room q, boolean tight) {
        BlockPos best = null;
        double bd = 1e9;
        for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) {
            if (kind[at(x, z)] != q.s.id || !floor(get(x, q.base, z)) || (tight ? solid[at(x, z)] : !get(x, q.base + 1, z).isAir() || !get(x, q.base + 2, z).isAir())) continue;
            double d = Math.hypot(x - q.x0 - q.w / 2.0, z - q.z0 - q.d / 2.0);
            if (d < bd) { bd = d; best = new BlockPos(x, q.base + 1, z); }
        }
        return best;
    }

    public boolean darkAt(int x, int z) {
        int a = x >> 2, c = z >> 2;
        int o = maze.owner[a][c];
        if (o >= 0) { Kind k = rooms.get(o).s.kind; return k == Kind.LONG || k == Kind.ANTENNA; }
        return maze.dark[a][c];
    }

    // ------------------------------------------------------------------------------------------------ [23 Dec] more rooms, and two more great halls

    /** Trays to walk in, a row of odd shoes, and a door in a frame that leads nowhere. */
    private void foley(Room q) {
        panels(q, 4, StudioBlocks.LIGHT);
        List<String> trays = new ArrayList<>(List.of("tray_gravel", "tray_gravel", "tray_sand", "tray_planks", "tray_leaves"));
        Collections.shuffle(trays.subList(2, 5), r);
        int n = 0;
        for (String t : trays) if (about(q, t, 1, 30)) n++;
        for (int[] c : edge(q)) {                                                                       // the shoes in one row
            Direction f = Direction.from2DDataValue(c[2]), u = f.getClockWise();
            int got = 0;
            for (int k = 0; k < 4; k++) if (object("shoes_" + (1 + r.nextInt(3)), c[0] + u.getStepX() * k, q.base + 1, c[1] + u.getStepZ() * k, f, q.s.id)) got++; else break;
            if (got < 2) continue;
            q.features.add("shoes");
            break;
        }
        if (about(q, "foley_door", 2, 60)) q.features.add("nowhere");
        for (int k = 2; k > 0; k--) about(q, "mic", 1, 12);
        along(q, "workbench", 1);
        along(q, "cable_coil", 2);
        if (chance(0.6)) along(q, "speaker_monitor", 1);
        for (int k = 6; k > 0; k--) along(q, "foam", 2 + r.nextInt(3));
        floorTape(q, tape());
        if (n > 2) q.features.add("trays");
    }

    /** One chair in the exact centre, and two huge loudspeakers facing it. */
    private void mastering(Room q) {
        for (int k = -3; k <= 3; k += 6) { lamp(q, q.x0 + q.w / 2 + k, q.z0 + q.d / 2 - 3, StudioBlocks.LIGHT_DIM); lamp(q, q.x0 + q.w / 2 + k, q.z0 + q.d / 2 + 3, StudioBlocks.LIGHT_DIM); }
        int cx = q.x0 + q.w / 2, cz = q.z0 + q.d / 2;
        List<Direction> ways = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        Collections.shuffle(ways, r);
        for (int hard = 0; hard < 2 && !q.features.contains("monitors"); hard++) for (Direction f : ways) {
            Side s = new Side(q, f);
            int mid = s.len / 2, v = hard;
            if (!s.clear(mid - 4, mid - 3, v, v) || !s.clear(mid + 3, mid + 4, v, v)) continue;
            Direction u = f.getClockWise();                                                              // (an object's second block is to its left as it faces you)
            int a = u == s.u ? mid - 4 : mid - 3, b = u == s.u ? mid + 3 : mid + 4;
            if (!speaker(q, "monitor_huge", s.x(a, v), s.z(a, v), f)) continue;
            if (!speaker(q, "monitor_huge", s.x(b, v), s.z(b, v), f)) continue;
            q.features.add("monitors");
            object("mastering_chair", cx, q.base + 1, cz, f.getOpposite(), q.s.id);
            break;
        }
        if (get(cx, q.base + 1, cz).isAir()) object("mastering_chair", cx, q.base + 1, cz, ways.get(0), q.s.id);
        for (int k = 30; k > 0; k--) along(q, r.nextInt(3) == 0 ? "diffuser" : "foam", 2 + r.nextInt(3));
    }

    /** Walls of cassette decks, all copying the same tape. */
    private void duplication(Room q) {
        panels(q, 4, StudioBlocks.LIGHT_DIM);
        int n = 0;
        for (int[] c : edge(q)) if (r.nextInt(12) != 0 && object(r.nextInt(5) == 0 ? "deck_wall_2" : "deck_wall_1", c[0], q.base + 1, c[1], Direction.from2DDataValue(c[2]), q.s.id)) n++;
        boolean ax = q.w >= q.d;
        for (int i = 3; i < (ax ? q.w : q.d) - 3; i++) for (int side = 0; side < 2; side++) {             // and a double row of them down the middle
            int j = (ax ? q.d : q.w) / 2 + side;
            Direction f = ax ? side == 0 ? Direction.NORTH : Direction.SOUTH : side == 0 ? Direction.WEST : Direction.EAST;
            if (object("deck_wall_1", q.x0 + (ax ? i : j), q.base + 1, q.z0 + (ax ? j : i), f, q.s.id)) n++;
        }
        if (n > 12) q.features.add("decks");
        about(q, "box", 1, 10);
        about(q, "tape_machine", 1, 14);
        for (int k = 2; k > 0; k--) floorTape(q, tape() * 2);
    }

    /** A table, a live microphone, and the sign that says so. */
    private void radio(Room q) {
        lamp(q, q.x0 + 2, q.z0 + 2, StudioBlocks.LIGHT_DIM);
        lamp(q, q.x0 + q.w - 3, q.z0 + q.d - 3, StudioBlocks.LIGHT_DIM);
        int cx = q.x0 + q.w / 2, cz = q.z0 + q.d / 2;
        outer:
        for (int t = 0; t < 9; t++) for (Direction f : q.w > q.d ? new Direction[]{Direction.NORTH, Direction.SOUTH} : new Direction[]{Direction.EAST, Direction.WEST})
            if (object("radio_desk", cx + t % 3 - 1, q.base + 1, cz + t / 3 - 1, f, q.s.id)) {
                q.features.add("live");
                beside(q, "mastering_chair", cx + t % 3 - 1, cz + t / 3 - 1, 1, 2);
                break outer;
            }
        for (int k = 0; k < 2; k++) if (along(q, "on_air", 3)) q.features.add("sign");
        for (int k = 2; k > 0; k--) along(q, "speaker_monitor", 1);
        along(q, "rack_full", 1);
        for (int k = 12; k > 0; k--) along(q, "foam", 2 + r.nextInt(3));
        floorTape(q, tape());
    }

    /** Racks of stage lamps, off, but for a few, which point at the door. */
    private void lampStore(Room q) {
        lamp(q, q.x0 + q.w / 2, q.z0 + q.d / 2, StudioBlocks.LIGHT_DIM);
        Gap g = q.gaps.isEmpty() ? null : q.gaps.get(r.nextInt(q.gaps.size()));
        int gx = g == null ? q.x0 : g.x, gz = g == null ? q.z0 : g.z, on = 0;
        for (int k = 2 + r.nextInt(3), t = 0; k > 0 && t < 50; t++) {
            int x = q.x0 + 1 + r.nextInt(q.w - 2), z = q.z0 + 1 + r.nextInt(q.d - 2);
            double far = Math.hypot(x - gx, z - gz);
            if (far < 4.5 || far > 11 || !object("stage_lamp_on", x, q.base + 1, z, towards(x, z, gx, gz), q.s.id)) continue;
            k--;
            on++;
        }
        for (int[] c : edge(q)) if (r.nextInt(4) != 0) object("lamp_rack", c[0], q.base + 1, c[1], Direction.from2DDataValue(c[2]), q.s.id);
        for (int k = 5 + r.nextInt(4); k > 0; k--) about(q, r.nextInt(4) == 0 ? "studio_light_off" : "stage_lamp", 1, 10);
        for (int k = 3; k > 0; k--) along(q, "cable_coil", 2);
        if (on > 1) q.features.add("pointing");
    }

    /** The room a ladder from the Rigging under it comes up in. */
    private void hatch(Room q) {
        lamp(q, q.x0 + 2, q.z0 + 2, StudioBlocks.LIGHT);
        lamp(q, q.x0 + 4, q.z0 + 4, StudioBlocks.LIGHT);
        int cx = q.x0 + 3, cz = q.z0 + 3;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) keep[at(cx + dx, cz + dz)] = true;
        for (int y = LOW; y <= 0; y++) set(cx, y, cz, LADDER);
        for (int y = LOW; y < 0; y++) for (int[] o : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) set(cx + o[0], y, cz + o[1], StudioBlocks.WALL_PLAIN);
        solid[at(cx, cz)] = true;
        for (int k = 3; k > 0; k--) along(q, pick("flight_case", "flight_cases", "cable_coil", "box"), 1);
        q.features.add("hatch");
    }

    /** One of a Loading Dock's shutters: the middle of its bay, which way it faces, and what is behind (0 nothing: it won't move; 1 bricks; 2 somewhere else). */
    public record Bay(int x, int z, Direction f, int what) {}

    public final List<Bay> bays = new ArrayList<>();

    /** Flight cases in rows between two walls of shutters. */
    private void dock(Room q) {
        panels(q, 6, StudioBlocks.LIGHT_DIM);
        for (Direction f : Direction.Plane.HORIZONTAL) {
            Side s = new Side(q, f);
            if ((f.getAxis() == Direction.Axis.Z ? q.w : q.d) < 28) continue;                              // the two long walls
            for (int i = 0; i < s.len; i++) if (s.clear(i, i, 0, 2)) for (int v = 0; v < 4; v++) wallUp(q, s.x(i, v), s.z(i, v));
            for (int i = 2; i + 2 < s.len; i++) {
                boolean ok = true;
                for (int k = -2; k <= 2 && ok; k++) for (int v = 0; v < 4; v++) ok &= get(s.x(i + k, v), q.base + 1, s.z(i + k, v)).is(StudioBlocks.WALL_PLAIN);
                if (!ok) continue;
                int first = f.getClockWise() == s.u ? i - 1 : i + 1;                                     // (the first of its blocks is at one end)
                for (int k = -1; k <= 1; k++) for (int v = 0; v < 4; v++) for (int y = 1; y <= 3; y++) set(s.x(i + k, v), q.base + y, s.z(i + k, v), AIR);
                int roll = r.nextInt(Math.max(12, cfg.oddShutter)), what = cfg.oddShutter > 0 && r.nextInt(cfg.oddShutter) == 0 ? 2 : roll % 12 < 4 ? 1 : 0;
                if (what == 1) for (int k = -1; k <= 1; k++) for (int y = 1; y <= 3; y++) for (int v = 0; v < 3; v++) set(s.x(i + k, v), q.base + y, s.z(i + k, v), Blocks.BRICKS);
                for (int k = 0; k < 9; k++) {
                    BlockPos o = StudioProps.offset(StudioProps.spec("shutter").parts().get(k), f);
                    set(s.x(first, 3) + o.getX(), q.base + 1 + o.getY(), s.z(first, 3) + o.getZ(), StudioProps.state("shutter", f, k));
                }
                puts.add(new Put("shutter", s.x(first, 3), q.base + 1, s.z(first, 3), f, q.s.id));
                bays.add(new Bay(s.x(i, 1), s.z(i, 1), f, what));
                for (int k = -1; k <= 1; k++) keep[at(s.x(i + k, 4), s.z(i + k, 4))] = true;
                object("bay_number_" + (1 + r.nextInt(4)), s.x(i, 4), q.base + 4, s.z(i, 4), f, q.s.id);
                i += 4;
            }
        }
        boolean ax = q.w > q.d;
        for (int j = 7; j < (ax ? q.d : q.w) - 7; j += 3) for (int i = 2; i < (ax ? q.w : q.d) - 2; i++) {          // the rows, with ways through them
            if (i % 9 > 6 || r.nextInt(6) == 0) continue;
            object(pick("flight_cases", "flight_cases", "flight_case", "flight_tall"), q.x0 + (ax ? i : j), q.base + 1, q.z0 + (ax ? j : i), ax ? Direction.NORTH : Direction.EAST, q.s.id);
        }
        for (int k = 3; k > 0; k--) about(q, pick("box", "dolly", "chair"), 2, 12);
        if (bays.size() > 5) q.features.add("shutters");
    }

    private void wallUp(Room q, int x, int z) {
        for (int y = 1; y <= q.h; y++) set(x, q.base + y, z, y > 5 ? StudioBlocks.WALL : StudioBlocks.WALL_PLAIN);
        solid[at(x, z)] = true;
    }

    /** A street indoors: house fronts down both sides, held up from behind, and a sky painted at both ends. */
    private void backlot(Room q) {
        boolean ax = q.w > q.d;
        int len = ax ? q.w : q.d, across = ax ? q.d : q.w, mid = across / 2;
        for (int i = 3; i < len; i += 6) for (int j = 3; j < across; j += 5) lamp(q, q.x0 + (ax ? i : j), q.z0 + (ax ? j : i), StudioBlocks.LIGHT);
        for (int i = 0; i < len; i++) for (int j = 0; j < across; j++) {                                  // road, line, pavements, and the studio floor behind the fronts
            int o = Math.abs(j - mid), x = q.x0 + (ax ? i : j), z = q.z0 + (ax ? j : i);
            set(x, q.base, z, o <= 3 ? o == 0 && i % 4 < 2 ? Blocks.CONCRETE.white() : Blocks.CONCRETE.black() : o <= 6 ? Blocks.SMOOTH_STONE : StudioBlocks.FLOOR);
        }
        int fronts = 0;
        for (int side = 0; side < 2; side++) {
            Direction f = ax ? side == 0 ? Direction.SOUTH : Direction.NORTH : side == 0 ? Direction.EAST : Direction.WEST, u = f.getClockWise();
            int j = side == 0 ? mid - 7 : mid + 7;
            boolean up = (ax ? u.getStepX() : u.getStepZ()) > 0;
            int last = -1;
            for (int i = 2; i + 8 <= len - 2; ) {
                int kind = r.nextInt(4);
                if (kind == last) kind = (kind + 1) % 4;
                boolean all = true;
                List<Put> before = new ArrayList<>(puts);
                for (int k = 0; k < 4; k++) {                                                             // a house is four pieces, each two wide and six high
                    int at = up ? i + 2 * k : i + 7 - 2 * k, x = q.x0 + (ax ? at : j), z = q.z0 + (ax ? j : at);
                    all &= object("house_" + "abcd".charAt(kind) + "_" + k, x, q.base + 1, z, f, q.s.id);
                }
                if (puts.size() > before.size()) { fronts++; last = kind; }
                i += all && r.nextInt(3) != 0 ? 8 : 9;
            }
            for (int i = 5; i < len - 3; i += 11) object("street_lamp", q.x0 + (ax ? i : side == 0 ? mid - 4 : mid + 4), q.base + 1, q.z0 + (ax ? side == 0 ? mid - 4 : mid + 4 : i), f, q.s.id);
            for (int n = 4; n > 0; n--) {
                int i = 3 + r.nextInt(len - 6), o = side == 0 ? mid - 5 : mid + 5;
                object(pick("fake_tree", "fake_tree", "letter_box", "dustbin"), q.x0 + (ax ? i : o), q.base + 1, q.z0 + (ax ? o : i), f, q.s.id);
            }
        }
        for (int n = 3; n > 0; n--) about(q, pick("studio_light", "tv_camera", "flight_case"), 2, 20);
        if (fronts > 5) q.features.add("street");
        for (Direction f : ax ? new Direction[]{Direction.EAST, Direction.WEST} : new Direction[]{Direction.SOUTH, Direction.NORTH}) {
            Side s = new Side(q, f);
            for (int i = 0; i < s.len; i++) for (int y = 1; y <= q.h; y++)
                if (wall(get(s.x(i, 0) - f.getStepX(), q.base + y, s.z(i, 0) - f.getStepZ()))) set(s.x(i, 0) - f.getStepX(), q.base + y, s.z(i, 0) - f.getStepZ(), face(StudioProps.get("sky_" + Math.min(5, (y - 1) / 2) + (y > 4 && r.nextInt(9) == 0 ? "c" : "")), f));
        }
    }

    // ------------------------------------------------------------------------------------------------ the levels' looks

    /** The top level: every lamp works, no tile is missing, nothing lies about. */
    private void kept() {
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) for (int y = 3; y <= HIGH; y++) {
            BlockState s = get(x, y, z);
            if (s.is(StudioBlocks.LIGHT_DIM) && room(x, z) != null && room(x, z).s.kind == Kind.MASTER) continue;
            if (s.is(StudioBlocks.LIGHT_DIM) || s.is(StudioBlocks.LIGHT_OFF)) set(x, y, z, StudioBlocks.LIGHT);
            else if (s.is(StudioBlocks.TILE_MISSING)) set(x, y, z, room(x, z) != null && room(x, z).s.kind == Kind.CARPET ? StudioBlocks.TILE_WHITE : StudioBlocks.CEILING);
        }
        for (Put p : new ArrayList<>(puts)) if (p.name.equals("paper") || p.name.equals("box")) { set(p.x, p.y, p.z, AIR); puts.remove(p); solid[at(p.x, p.z)] = false; }
    }

    /** The bottom one: most lamps dead (some rooms have none left), tiles down on the floor, cables hanging, doors off. */
    private void broken() {
        double d = Math.clamp(cfg.deadLamps, 0, 1), whole = d * 0.6, some = (d - whole) / Math.max(0.05, 1 - whole);
        boolean[] dead = new boolean[rooms.size()];
        for (int k = 0; k < dead.length; k++) dead[k] = chance(whole);
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) {
            int k = kind[at(x, z)];
            if (k == NONE || k == OPENING) continue;
            for (int y = 3; y <= HIGH; y++) {
                BlockState s = get(x, y, z);
                boolean light = s.is(Blocks.LIGHT);
                if (!light && !s.is(StudioBlocks.LIGHT) && !s.is(StudioBlocks.LIGHT_DIM)) continue;
                if (k >= 0 ? dead[k] || !light && chance(some) : chance(d)) set(x, y, z, light ? AIR : StudioBlocks.LIGHT_OFF.defaultBlockState());
            }
        }
        for (Room q : rooms) {
            if (q.s.kind == Kind.COPY || q.s.kind == Kind.LOT) continue;                                   // (the pane has a room behind it that must match)
            for (int n = 1 + q.area() / 40; n > 0; n--) {
                int x = q.x0 + r.nextInt(q.w), z = q.z0 + r.nextInt(q.d), t = q.base + q.h + 1;
                if (room(x, z) != q || !get(x, t, z).is(StudioBlocks.CEILING) && !get(x, t, z).is(StudioBlocks.TILE_WHITE)) continue;
                set(x, t, z, StudioBlocks.TILE_MISSING);
                object(pick("tile_fallen", "tile_fallen", "tiles_heap"), x, q.base + 1, z, Direction.from2DDataValue(r.nextInt(4)), q.s.id);
                if (chance(0.35)) object("cable_hanging", q.x0 + r.nextInt(q.w), q.base + q.h, q.z0 + r.nextInt(q.d), Direction.from2DDataValue(r.nextInt(4)), q.s.id);
            }
            if (chance(0.4)) about(q, "chair_fallen", 0, 10);
            if (chance(0.3)) about(q, "paper", 0, 10);
        }
        for (int a = 0; a < StudioMaze.N; a++) for (int c = 0; c < StudioMaze.N; c++) if (maze.owner[a][c] == StudioMaze.HALL) {
            int x = a * 4 + 2 + r.nextInt(2), z = c * 4 + 2 + r.nextInt(2), t = maze.back[a][c] ? 4 : 5;
            if (chance(0.10) && get(x, t, z).is(StudioBlocks.CEILING)) {
                set(x, t, z, StudioBlocks.TILE_MISSING);
                object("tile_fallen", x, 1, z, Direction.from2DDataValue(r.nextInt(4)), -1);
            }
            if (chance(0.06)) object("cable_hanging", x, t - 1, z, Direction.from2DDataValue(r.nextInt(4)), -1);
        }
        for (Room q : rooms) for (Gap g : q.gaps)                                                          // a door in four is gone
            if (g.how == StudioMaze.DOOR && in(g.x, g.z) && get(g.x, 1, g.z).is(StudioProps.DOOR) && q.s.kind != Kind.MASTER && q.s.kind != Kind.COPY && chance(0.25)) for (int y = 1; y <= 2; y++) set(g.x, y, g.z, AIR);
    }

    // ------------------------------------------------------------------------------------------------ the Rigging

    /** Whether the catwalk can be over this block: well inside the walls, and clear of a stairwell going up through. */
    private boolean walkable(int x, int z) {
        if (x < rig.x0 + 2 || z < rig.z0 + 2 || x > rig.x1 - 2 || z > rig.z1 - 2) return false;
        for (Room q : rooms) if (q.s.kind == Kind.STAIR && Math.abs(x - q.x0 - q.w / 2) <= 4 && Math.abs(z - q.z0 - q.d / 2) <= 4) return false;
        for (int[] p : maze.params.pipes) if (x >= p[0] * 4 - 1 && x <= (p[0] + p[2]) * 4 + 1 && z >= p[1] * 4 - 1 && z <= (p[1] + p[3]) * 4 + 1) return false;
        return true;
    }

    private void rigging() {
        int lc = maze.params.ladder, lx = lc < 0 ? -1 : lc / 4 * 32 + 16, lz = lc < 0 ? -1 : lc % 4 * 32 + 16, most = -1;
        Rig best = null;
        for (int t = 0; t < 120; t++) {
            int w = 11 + r.nextInt(5), d = 9 + r.nextInt(4);
            if (r.nextBoolean()) { int k = w; w = d; d = k; }
            Rig g = new Rig();
            g.x0 = r.nextInt(StudioMaze.N - w) * 4;
            g.z0 = r.nextInt(StudioMaze.N - d) * 4;
            g.x1 = g.x0 + w * 4;
            g.z1 = g.z0 + d * 4;
            if (lc >= 0 && (lx < g.x0 + 8 || lx > g.x1 - 8 || lz < g.z0 + 8 || lz > g.z1 - 8)) continue;
            int n = 0;
            for (Room q : rooms) if (opens(q)) {
                int a = Math.min(q.x0 + q.w, g.x1) - Math.max(q.x0, g.x0 + 1), c = Math.min(q.z0 + q.d, g.z1) - Math.max(q.z0, g.z0 + 1);
                if (a >= 5 && c >= 5) { g.under.add(q); n += 20 + Math.min(200, a * c); }                 // (all of a room, or enough of it to look down into)
            }
            for (Room q : rooms) if (q.s.kind == Kind.STAIR && q.x0 + q.w > g.x0 && q.x0 < g.x1 && q.z0 + q.d > g.z0 && q.z0 < g.z1) n -= 150;
            if (!g.under.isEmpty() && n > most) { most = n; best = g; }
        }
        if (best == null) return;
        rig = best;
        loft = new BlockState[S * S * (LOFT - HIGH)];
        for (int x = rig.x0; x <= rig.x1; x++) for (int z = rig.z0; z <= rig.z1; z++) for (int y = HIGH + 1; y <= LOFT; y++)
            set(x, y, z, rig.in(x, z) && y < LOFT ? AIR : StudioBlocks.WALL.defaultBlockState());
        for (int x = rig.x0 + 1; x < rig.x1; x++) for (int z = rig.z0 + 1; z < rig.z1; z++) if (get(x, LOFT_FLOOR, z).is(StudioBlocks.WALL)) set(x, LOFT_FLOOR, z, Blocks.CONCRETE.gray());
        for (int x = rig.x0 + 6; x < rig.x1; x += 12) for (int z = rig.z0 + 6; z < rig.z1; z += 12) if (level != StudioLevels.BOTTOM || chance(0.3)) set(x, LOFT, z, StudioBlocks.LIGHT_DIM);
        for (Room q : rig.under) well(q);
        // where the walk goes: over the middles of the rooms, to its ladder up, and to the ladder it is reached by
        List<int[]> stops = new ArrayList<>();
        for (Room q : rig.under) stops.add(new int[]{Math.clamp(q.x0 + q.w / 2, rig.x0 + 3, rig.x1 - 4), Math.clamp(q.z0 + q.d / 2, rig.z0 + 3, rig.z1 - 4)});
        int[] from = null;
        List<Room> ways = new ArrayList<>(rig.under);
        Collections.shuffle(ways, r);
        for (Room q : ways) if ((from = climb(q)) != null) break;
        if (from == null) { loft = null; rig = null; return; }                                            // (no wall in any of them for a ladder: cannot be got into, so it isn't there)
        stops.sort(java.util.Comparator.comparingInt(c -> c[0] + c[1]));
        if (stops.size() > 7) stops = new ArrayList<>(stops.subList(0, 7));
        if (lc >= 0) stops.add(0, new int[]{lx + 1, lz - 1});
        if (lc >= 0) {                                                                                     // (it is there first, so that the walk goes round it; it faces north, its back to a post)
            for (int y = HIGH + 1; y < LOFT; y++) { set(lx, y, lz, LADDER); set(lx, y, lz + 1, StudioBlocks.WALL); }
            set(lx, LOFT, lz, LADDER);
            rig.on = new BlockPos(lx, WALK + 1, lz);
        }
        boolean[] on = new boolean[S * S];
        List<int[]> did = new ArrayList<>(List.of(from));
        lay(on, from[0], from[1]);
        for (int[] c : stops) {
            int[] near = did.get(0);
            for (int[] o : did) if (Math.abs(o[0] - c[0]) + Math.abs(o[1] - c[1]) < Math.abs(near[0] - c[0]) + Math.abs(near[1] - c[1])) near = o;
            if (walk(on, near, c)) did.add(c);
        }
        for (int x = rig.x0; x <= rig.x1; x++) for (int z = rig.z0; z <= rig.z1; z++) {
            if (!on[at(x, z)] || !get(x, WALK, z).isAir()) continue;
            set(x, WALK, z, StudioProps.state("catwalk", Direction.NORTH, 0));
            rig.walk.add(new int[]{x, z});
        }
        for (int[] c : rig.walk) {
            List<Direction> edge = new ArrayList<>();
            for (Direction f : Direction.Plane.HORIZONTAL) {
                int x = c[0] + f.getStepX(), z = c[1] + f.getStepZ();
                if (!on[at(x, z)] && !get(x, WALK, z).is(LADDER.getBlock())) edge.add(f);
            }
            if (edge.isEmpty() || !get(c[0], WALK + 1, c[1]).isAir()) continue;
            boolean corner = edge.size() > 1 && edge.get(0) != edge.get(1).getOpposite();
            Direction f = edge.get(0);
            if (corner && edge.size() > 1 && edge.get(1) == f.getCounterClockWise()) f = edge.get(1);          // (a corner has its second rail to the right of its first)
            set(c[0], WALK + 1, c[1], StudioProps.state(corner ? "catwalk_corner" : "catwalk_rail", f, 0));
            if ((c[0] * 3 + c[1] * 5) % 11 == 0 && corner | (c[0] + c[1]) % 2 == 0) for (int y = WALK + 2; y < LOFT; y++) set(c[0], y, c[1], StudioProps.state("catwalk_rod", f, 0));
        }
        for (Room q : rig.under) for (int n = 1 + r.nextInt(2); n > 0; n--) {                              // lamps slung under it, over the rooms
            int[] c = rig.walk.get(r.nextInt(rig.walk.size()));
            if (get(c[0], WALK - 1, c[1]).isAir()) set(c[0], WALK - 1, c[1], StudioProps.state("ceiling_light", Direction.from2DDataValue(r.nextInt(4)), 0));
        }
    }

    private static boolean opens(Room q) {
        return switch (q.s.kind) { case STAIR, HATCH, COPY, CLOSET, LONE, MASTER, CLOCKS, CHAIRS, AIRCON, JUNCTION -> false; default -> true; };
    }

    /** Takes a room's ceiling out, but for the lines its lamps and whatever hangs from it are on. */
    private void well(Room q) {
        int c = q.base + q.h + 1;
        boolean[] line = new boolean[q.w], row = new boolean[q.d];
        for (int x = 0; x < q.w; x++) for (int z = 0; z < q.d; z++) {
            BlockState s = get(q.x0 + x, c, q.z0 + z), u = get(q.x0 + x, c - 1, q.z0 + z);
            if (s.is(StudioBlocks.LIGHT) || s.is(StudioBlocks.LIGHT_DIM) || s.is(StudioBlocks.LIGHT_OFF) || !u.isAir() && !u.is(Blocks.LIGHT)) { line[x] = true; row[z] = true; }
        }
        int a = 0, b = 0;
        for (boolean k : line) if (k) a++;
        for (boolean k : row) if (k) b++;
        boolean byX = a * q.d <= b * q.w;                                                                  // (whichever way leaves more of it open)
        for (int x = 1; x < q.w - 1; x++) for (int z = 1; z < q.d - 1; z++) {
            int px = q.x0 + x, pz = q.z0 + z;
            if (!rig.in(px, pz) || room(px, pz) != q || (byX ? line[x] : row[z]) || !get(px, c - 1, pz).isAir() && !get(px, c - 1, pz).is(Blocks.LIGHT)) continue;
            for (int y = c; y <= LOFT_FLOOR; y++) set(px, y, pz, AIR);
        }
        for (int x = 0; x < q.w; x++) for (int z = 0; z < q.d; z++) if ((byX ? line[x] : row[z]) || x == 0 || z == 0 || x == q.w - 1 || z == q.d - 1) continue;
        else for (int y = c + 1; y <= LOFT_FLOOR; y++) if (rig.in(q.x0 + x, q.z0 + z)) set(q.x0 + x, y, q.z0 + z, AIR);
        for (int x = 1; x < q.w - 1; x++) for (int z = 1; z < q.d - 1; z++) if (byX ? line[x] : row[z])      // over the beams it is as open as beside them
            for (int y = c + 1; y <= LOFT_FLOOR; y++) if (rig.in(q.x0 + x, q.z0 + z) && room(q.x0 + x, q.z0 + z) == q) set(q.x0 + x, y, q.z0 + z, AIR);
    }

    /** A ladder up a room's wall and on to the walk. Where the walk begins, or null. */
    private int[] climb(Room q) {
        for (int[] c : edge(q)) {
            Direction f = Direction.from2DDataValue(c[2]);
            int x = c[0], z = c[1], bx = x - f.getStepX(), bz = z - f.getStepZ(), wx = x + f.getStepX(), wz = z + f.getStepZ();
            if (!free(q, x, z) || !rig.in(bx, bz) || !walkable(wx, wz) || !walkable(wx + f.getStepX(), wz + f.getStepZ())) continue;
            boolean ok = true;
            for (int y = 1; y <= q.h; y++) ok &= get(x, q.base + y, z).isAir() && wall(get(bx, q.base + y, bz));
            if (!ok) continue;
            for (int y = q.base + 1; y <= WALK; y++) {
                set(x, y, z, LADDER.setValue(net.minecraft.world.level.block.LadderBlock.FACING, f));
                if (y > q.base + q.h) set(bx, y, bz, StudioBlocks.WALL);
            }
            keep[at(x, z)] = true;
            rig.up = new BlockPos(x, q.base + 1, z);
            return new int[]{wx, wz};
        }
        return null;
    }

    private void lay(boolean[] on, int x, int z) {
        on[at(x, z)] = true;
        for (int[] o : new int[][]{{1, 0}, {0, 1}, {1, 1}}) if (walkable(x + o[0], z + o[1]) && get(x + o[0], WALK, z + o[1]).isAir()) on[at(x + o[0], z + o[1])] = true;
    }

    /** The straightest way for the walk between two places, along what there already is of it where it can. */
    private boolean walk(boolean[] on, int[] from, int[] to) {
        if (!walkable(to[0], to[1])) return false;
        int n = S * S * 4;
        double[] cost = new double[n];
        int[] back = new int[n];
        Arrays.fill(cost, 1e9);
        PriorityQueue<double[]> list = new PriorityQueue<>(java.util.Comparator.comparingDouble(k -> k[0]));
        for (int d = 0; d < 4; d++) { int k = at(from[0], from[1]) * 4 + d; cost[k] = 0; back[k] = -1; list.add(new double[]{0, k}); }
        int end = -1;
        while (!list.isEmpty()) {
            double[] c = list.poll();
            int k = (int) c[1], cell = k >> 2, x = cell / S, z = cell % S;
            if (c[0] > cost[k]) continue;
            if (x == to[0] && z == to[1]) { end = k; break; }
            for (int d = 0; d < 4; d++) {
                int px = x + StudioMaze.DX[d], pz = z + StudioMaze.DZ[d];
                if (!walkable(px, pz) || !get(px, WALK, pz).isAir()) continue;
                double to2 = c[0] + (on[at(px, pz)] ? 0.3 : 1) + (d == (k & 3) ? 0 : 4);
                int o = at(px, pz) * 4 + d;
                if (to2 < cost[o]) { cost[o] = to2; back[o] = k; list.add(new double[]{to2, o}); }
            }
        }
        if (end < 0) return false;
        for (int k = end; k >= 0; k = back[k]) lay(on, (k >> 2) / S, (k >> 2) % S);
        return true;
    }
}
