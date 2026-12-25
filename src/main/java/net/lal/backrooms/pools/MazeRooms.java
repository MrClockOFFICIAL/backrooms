package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.DeckLayout.Raw;
import net.lal.backrooms.pools.PoolMaze.Kind;
import net.lal.backrooms.pools.PoolMaze.Space;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import static net.lal.backrooms.pools.DeckLayout.D;

/**
 * One region of the Poolrooms' maze in columns, from its plan ({@link PoolMaze}). The architecture is the main floor's own: a room of a photo family is a window onto that
 * family's endless hall somewhere else ({@link Window}), walled in, with its floor level and dry along the walls and a way cut in from every doorway. Passages are three wide.
 */
final class MazeRooms {
    static final int R = DeckLayout.R, N = PoolMaze.N;

    /** Where in the family's own endless halls a room looks: its columns are the ones (ox, oz) away. While one is open, distances to a wall are to the room's walls. */
    record Window(int zone, int ox, int oz, int x0, int z0, int x1, int z1) {
        int edge(int x, int z) {
            int rx = x - ox, rz = z - oz;
            return 1 + Math.min(Math.min(rx - x0, x1 - rx), Math.min(rz - z0, z1 - rz));
        }
    }

    final PoolMaze maze;
    final DeckFloors.Plan plan;
    /** The region's own zone kind: what its passages are made of. */
    final int zone;
    final PoolBuilder b;
    final int x0, z0;
    final Window[] windows;
    /** How the region's objects are strewn: saved with it, so a changed config never leaves half an object at a cell's edge. */
    final double[] density;
    private final java.util.Map<Integer, MazeKinds.Grid> grids = new java.util.HashMap<>();
    private MazeThings things;
    /** Columns of a room that must be open deck: just inside its doorways, and from there in to its open floor. */
    final boolean[] way = new boolean[R * R];
    /** The side of a node (0 to 3) whose doorway has a screen wall behind it, plus 1. */
    final byte[][] screen = new byte[N][N];
    final int[][] end = new int[N][N];
    private final Raw[] done = new Raw[R * R];

    MazeRooms(PoolBuilder b, PoolMaze maze, DeckFloors.Plan plan, int zone, double[] density) {
        this.density = density;
        this.b = b;
        this.maze = maze;
        this.plan = plan;
        this.zone = zone;
        x0 = maze.rx * R;
        z0 = maze.rz * R;
        for (PoolMaze.End e : maze.ends) end[e.a()][e.b()] = e.kind() + 1;
        for (int a = 0; a < N; a++) for (int c = 0; c < N; c++) for (int side = 0; side < 4; side++) if (screen[a][c] == 0 && hosts(a, c, side)) screen[a][c] = (byte) (side + 1);
        windows = new Window[maze.spaces.size()];
        for (Space s : maze.spaces) windows[s.id] = window(s);
        for (Space s : maze.spaces) if (windows[s.id] != null) ways(s);
    }

    /** The room a column of the region is in, or null. */
    Space space(int x, int z) {
        int o = maze.owner[(x - x0) >> 2][(z - z0) >> 2];
        return o >= 0 ? maze.spaces.get(o) : null;
    }

    /** Whether a column is on the wall line round a node, and not inside a room. */
    boolean wallLine(int x, int z) {
        int lx = x - x0, lz = z - z0, a = lx >> 2, c = lz >> 2, o = maze.owner[a][c];
        boolean wx = (lx & 3) == 0, wz = (lz & 3) == 0;
        if (o < 0) return wx || wz;
        return wx && !(a > 0 && maze.owner[a - 1][c] == o) || wz && !(c > 0 && maze.owner[a][c - 1] == o);
    }

    /** What stands and hangs in the region. */
    MazeThings things() {
        if (things == null) things = new MazeThings(this);
        return things;
    }

    MazeKinds.Grid grid(Space s, int w, int d, double loose) {
        return grids.computeIfAbsent(s.id, k -> new MazeKinds.Grid(w, d, s.salt, loose));
    }

    // ------------------------------------------------------------------ what is where

    private int owner(int a, int c) {
        return a < 0 || c < 0 || a >= N || c >= N ? PoolMaze.HALL : maze.owner[a][c];
    }

    /** Whether the way through this side of a node has its screen in this node: a passage's, not a room's; if both are passages, the farther one's. */
    private boolean hosts(int a, int c, int side) {
        if (maze.owner[a][c] != PoolMaze.HALL || maze.get(a, c, side) != PoolMaze.DOOR) return false;
        int p = a + PoolMaze.DX[side], q = c + PoolMaze.DZ[side];
        if (p < 0 || q < 0) return true;
        if (p >= N || q >= N) return false;                                                 // (the next region's wall: the screen is on its side)
        return owner(p, q) != PoolMaze.HALL || (side & 1) == 0;
    }

    /** Which of the three columns a one-wide way through a wall is in: 0 or 2, never the middle (so a screen can never shut it). The wall is named by its low corner in the world. */
    private int offset(int wx, int wz, int axis) {
        return b.unit(wx, wz, 620 + axis) < 0.5 ? 0 : 2;
    }

    /** The column (in the region) of the region's cell (0 to 1, 0 to 1), or just outside: whether that cell was built before the maze. */
    private boolean oldCell(int lx, int lz) {
        return b.version(Math.floorDiv(x0 + lx, PoolBuilder.CELL), Math.floorDiv(z0 + lz, PoolBuilder.CELL)) < 3;
    }

    Raw raw(int x, int z) {
        int k = (x - x0) * R + z - z0;
        Raw r = done[k];
        if (r == null) done[k] = r = make(x, z, x - x0, z - z0);
        return r;
    }

    private Raw make(int x, int z, int lx, int lz) {
        Raw r = new Raw();
        r.zone = zone;
        int a = lx >> 2, c = lz >> 2, mx = lx & 3, mz = lz & 3;
        // the last column before a cell built before the maze is a wall of ours: theirs may be open there
        if ((lx & 63) == 63 && oldCell(lx + 1, lz) && !(mz != 0 && maze.owner[a][c] == PoolMaze.HALL && maze.get(a, c, 1) != PoolMaze.WALL)) return solid(r);
        if ((lz & 63) == 63 && oldCell(lx, lz + 1) && !(mx != 0 && maze.owner[a][c] == PoolMaze.HALL && maze.get(a, c, 3) != PoolMaze.WALL)) return solid(r);
        int o = maze.owner[a][c];
        if (o >= 0) {
            boolean in = (mx != 0 || a > 0 && maze.owner[a - 1][c] == o) && (mz != 0 || c > 0 && maze.owner[a][c - 1] == o);
            if (in) return room(maze.spaces.get(o), x, z, lx, lz, r);
        }
        if (mx == 0 && mz == 0) return solid(r);
        if (mx == 0 || mz == 0) {
            byte how = mx == 0 ? maze.west[a][c] : maze.north[a][c];
            int t = (mx == 0 ? mz : mx) - 1;
            boolean mouth = mx == 0 ? (lx & 63) == 0 && oldCell(lx - 1, lz) : (lz & 63) == 0 && oldCell(lx, lz - 1);
            if (how == PoolMaze.WALL) return wall(x, z, a, c, mx, t, r);
            if (how != PoolMaze.OPEN && !mouth && t != offset(x0 + a * 4, z0 + c * 4, mx == 0 ? 0 : 1)) return solid(r);
            if (how == PoolMaze.OPEN && owner(a, c) == PoolMaze.HALL && owner(mx == 0 ? a - 1 : a, mx == 0 ? c : c - 1) == PoolMaze.HALL) return passage(x, z, lx, lz, a, c, mx, mz, r);
            deck(r, D + 3);
            r.fm = PoolStyle.COPING.defaultBlockState();                                    // a sill
            return r;
        }
        if (o != PoolMaze.HALL) return solid(r);
        if (screen[a][c] > 0) {
            int s = screen[a][c] - 1, off = offset(x0 + (s == 1 ? a + 1 : a) * 4, z0 + (s == 3 ? c + 1 : c) * 4, s < 2 ? 0 : 1);
            int along = s < 2 ? mx : mz, across = (s < 2 ? mz : mx) - 1;
            if (along == 2 && (across == 1 || across == off)) return solid(r);
        }
        return passage(x, z, lx, lz, a, c, mx, mz, r);
    }

    static Raw solid(Raw r) {
        r.solid = true;
        return r;
    }

    static void deck(Raw r, int ceil) {
        r.solid = false;
        r.post = null;
        r.win = null;
        r.fin = null;
        r.floor = D - 1;
        r.ceil = ceil;
        r.water = Integer.MIN_VALUE;
        r.fm = null;
        r.cm = null;
        r.glow = 0;
        r.mid = PoolBuilder.Col.NO_MID;
    }

    // ------------------------------------------------------------------ passages

    static BlockState light(int kind) {
        return PoolStyle.SKY.get(kind).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
    }

    /** A wall beside a passage: with a lit porthole now and then, where the region's corridors are the light ones. */
    private Raw wall(int x, int z, int a, int c, int mx, int t, Raw r) {
        solid(r);
        if (zone == DeckLayout.LIGHT && t == 1 && b.unit(Math.floorDiv(x, 4), Math.floorDiv(z, 4), 621) < 0.35
                && (owner(a, c) == PoolMaze.HALL) != (owner(mx == 0 ? a - 1 : a, mx == 0 ? c : c - 1) == PoolMaze.HALL)) {
            r.win = PoolStyle.SKY.get(3).defaultBlockState().setValue(PoolStyle.FACE, Direction.NORTH);
            r.winLo = r.winHi = 2;
        }
        r.wm = passageTile();
        return r;
    }

    private BlockState passageTile() {
        return zone == DeckLayout.NARROW || zone == DeckLayout.BATH ? PoolStyle.CREAM.defaultBlockState() : null;
    }

    private Raw passage(int x, int z, int lx, int lz, int a, int c, int mx, int mz, Raw r) {
        deck(r, D + 3);
        r.wm = r.fm = r.cm = passageTile();
        if (end[a][c] - 1 == PoolMaze.END_POOL && mx != 0 && mz != 0) {                       // the passage ends in deep water
            r.floor = D - 4;
            r.water = D - 1;
            r.fm = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
            r.built = true;
            return r;
        }
        if (end[a][c] - 1 == PoolMaze.END_DRAIN && mx == 2 && mz == 2) r.fm = PoolBlocks.DRAIN.defaultBlockState();
        if (maze.run[a][c] > 0) {
            MazeKinds.run(maze.runs.get(maze.run[a][c] - 1), lx, lz, r);
            return r;
        }
        // what a stretch is like changes every few dozen blocks, across region borders too
        int px = Math.floorDiv(x + 7, 24), pz = Math.floorDiv(z + 13, 24);
        double u = b.unit(px, pz, 622);
        boolean alongX = maze.get(a, c, 0) != PoolMaze.WALL && maze.get(a, c, 1) != PoolMaze.WALL, alongZ = maze.get(a, c, 2) != PoolMaze.WALL && maze.get(a, c, 3) != PoolMaze.WALL;
        double shin = maze.params.wet, gutter = maze.params.halls >= 1 ? 0.30 : shin * 2 / 3;
        if (u < gutter) {                                                                      // a gutter down one side of a straight stretch
            if (alongX != alongZ && (alongX ? mz : mx) == 3 && screen[a][c] == 0) {
                r.floor = D - 2;
                r.water = D - 1;
                r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                r.built = true;
            }
        } else if (u < shin) {                                                               // shin-deep from wall to wall
            r.floor = D - 2;
            r.water = D - 1;
            r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
        } else if (u < shin + 0.15 && !gate(a, c) && inner(x + 7) && inner(z + 13) && plain(lx, lz)) {                                                // a step up, and a step down again farther on
            r.floor = D;
            r.ceil = D + 4;
        }
        boolean dim = b.unit(px, pz, 623) < 0.3;
        if (mx == 2 && mz == 2 && (dim ? (a * 3 + c) % 7 == 0 : (a + c) % 2 == 0)) {
            r.cm = light(3);
            r.glow = 1;
        }
        return r;
    }

    /** Not at the edge of a stretch: a raised floor never meets a sunk one, which would be a step of two. */
    private static boolean inner(int v) {
        int k = Math.floorMod(v, 24);
        return k > 0 && k < 23;
    }

    /** Whether nothing special is next to a column: no low place, no stair, no culvert. */
    private boolean plain(int lx, int lz) {
        for (int s = 0; s < 4; s++) {
            int p = lx + PoolMaze.DX[s], q = lz + PoolMaze.DZ[s];
            if (p >= 0 && q >= 0 && p < R && q < R && (maze.run[p >> 2][q >> 2] > 0 || end[p >> 2][q >> 2] - 1 == PoolMaze.END_POOL)) return false;
        }
        return true;
    }

    /** Whether a node opens onto another region or a cell built before: level ground there. */
    private boolean gate(int a, int c) {
        for (int s = 0; s < 4; s++) {
            int p = a + PoolMaze.DX[s], q = c + PoolMaze.DZ[s];
            if (p < 0 || q < 0 || p >= N || q >= N || maze.owner[p][q] == PoolMaze.OLD) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ rooms

    private Raw room(Space s, int x, int z, int lx, int lz, Raw r) {
        int ix = lx - s.a * 4 - 1, iz = lz - s.b * 4 - 1, w = s.wide(), d = s.deep(), e = 1 + Math.min(Math.min(ix, w - 1 - ix), Math.min(iz, d - 1 - iz));
        Window v = windows[s.id];
        if (v != null) {
            r.zone = v.zone;
            Window was = b.window;
            b.window = v;
            try {
                DeckLayout.natural(b, v.zone, x + v.ox, z + v.oz, r);
            } finally {
                b.window = was;
            }
            if (way[lx * R + lz] && (r.solid || e <= 2)) {
                int ceil = r.solid ? D + 4 : Math.max(D + 4, Math.min(r.ceil, D + 24));
                deck(r, ceil);
            } else if (e == 1 && !r.solid && v.zone == DeckLayout.HALL && r.floor < D - 1) {         // a ledge round a pool that would reach the wall
                r.floor = D - 1;
                r.water = Integer.MIN_VALUE;
                r.fm = PoolStyle.COPING.defaultBlockState();
            }
            return r;
        }
        boolean mid = ix == w / 2 && iz == d / 2;
        switch (s.kind) {
            case STACK -> deck(r, D + 4);                                                    // (what is really there: Stack)
            case WELL, LADDER, FALL, BASIN, EXIT -> {
                deck(r, D + 5);
                if (mid || s.kind == Kind.WELL && ix == w / 2 && iz == 0) {
                    r.cm = light(3);
                    r.glow = 2;
                }
                if (!DeckFloors.island(b, plan, x, z, r)) DeckFloors.upper(b, plan, x, z, r);
            }
            case JUNCTION -> {                                                              // the same from every side, and all of them alike
                deck(r, D + 4);
                if (e >= 3) {
                    r.floor = D - 2;
                    r.water = D - 1;
                    r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                }
                if (mid) {
                    r.cm = light(3);
                    r.glow = 2;
                }
            }
            case PLUNGE -> {                                                                // a small room almost filled by deep water
                deck(r, D + 4);
                if (e >= 2) {
                    r.floor = D - 6;
                    r.water = D - 1;
                    r.fm = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
                    r.built = true;
                    if (mid) r.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
                } else r.fm = PoolStyle.COPING.defaultBlockState();
                if (mid) {
                    r.cm = light(3);
                    r.glow = 2;
                }
            }
            case SHOWERS, LOCKERS, CUBICLES, STAIRWELL, PUMPS, LOCKER_LABYRINTH, SHOWER_HALL, PUMP_HEART, CISTERN, OVERFLOW, VIEWING_GALLERY, MIRROR_POOL, TUBE_MAZE, STEAM, LOST_PROPERTY, CLOCK_ROOM,
                    FLOODED_STAIR, TILE_STORE, QUIET_ROOM, ROPE_ROOM, DIVING_BELL, NURSERY, GUARD_OFFICE, DRAIN_CHAPEL, ENDLESS_BENCH ->
                    MazeKinds.room(this, s, s.alongX ? ix : iz, s.alongX ? iz : ix, s.alongX ? w : d, s.alongX ? d : w, r);
            default -> {
                deck(r, D + 3);
                r.wm = r.fm = passageTile();
                if (mid && b.unit(x, z, 624) < 0.7) {
                    r.cm = light(3);
                    r.glow = 1;
                }
            }
        }
        return r;
    }

    /** Which family's halls a room looks onto, and where: found by trying region after region until one has what the room is for. */
    private Window window(Space s) {
        int zone = switch (s.kind) {
            case START, POOL -> DeckLayout.HALL;
            case FLOOD -> DeckLayout.FLOOD;
            case COURT -> DeckLayout.COURT;
            case TUNNEL -> DeckLayout.TUNNEL;
            case VAULT -> DeckLayout.VAULT;
            case TERRACE -> DeckLayout.TERRACE;
            case MINT -> DeckLayout.MINT;
            case FOREST -> DeckLayout.FOREST;
            case BASINS -> DeckLayout.BASINS;
            case BATH -> DeckLayout.BATH;
            case HALL -> new int[]{DeckLayout.HALL, DeckLayout.FLOOD, DeckLayout.FOREST, DeckLayout.TERRACE}[(int) Math.floorMod(s.salt >> 8, 4)];
            case GREAT -> DeckLayout.GREAT + GreatHalls.style(Math.floorMod(s.salt >> 8, 1000) / 1000.0);
            default -> -1;
        };
        if (zone < 0) return null;
        int w = s.wide(), d = s.deep(), wx = x0 + s.a * 4 + 1, wz = z0 + s.b * 4 + 1;
        for (int t = 0; ; t++) {
            int rx = (int) Math.floorMod(s.salt + t * 7919L, 4001) - 2000, rz = (int) Math.floorMod((s.salt >> 20) + t * 104729L, 4001) - 2000;
            boolean any = t > 60;
            int cx = 64, cz = 64;                                                            // the middle of the room, in that region
            switch (zone) {
                case DeckLayout.HALL -> {
                    int S = 8 + 2 * (int) (b.unit(rx, rz, 340) * 3), B = 2 * S;
                    int bx = Math.floorDiv(rx * R + 64, B), bz = Math.floorDiv(rz * R + 64, B);
                    cx = bx * B + B / 2 - rx * R;
                    cz = bz * B + B / 2 - rz * R;
                    boolean pool = b.unit(bx, bz, 311) < PoolConfig.get().poolBay, deep = b.unit(bx, bz, 312) >= 0.25;
                    int high = 4 + (int) (b.unit(rx, rz, 341) * 9);
                    if (!any && (!pool && (s.kind == Kind.START || (s.salt & 7) != 0) || s.kind == Kind.START && !deep || s.kind != Kind.HALL && high > 7 || s.kind == Kind.HALL && high < 8)) continue;
                }
                case DeckLayout.COURT -> {
                    int bx = Math.floorDiv(rx * R + 64, 24), bz = Math.floorDiv(rz * R + 64, 24);
                    cx = bx * 24 + 12 - rx * R;
                    cz = bz * 24 + 12 - rz * R;
                    if (!any && b.unit(bx, bz, 330) > 0.8) continue;                          // (a plain bay)
                }
                case DeckLayout.TUNNEL, DeckLayout.VAULT, DeckLayout.MINT -> {
                    if (!any && b.unit(rx, rz, zone == DeckLayout.TUNNEL ? 360 : zone == DeckLayout.VAULT ? 370 : 390) < 0.5 != s.alongX) continue;
                    int across = zone == DeckLayout.MINT ? 77 : 78, along = zone == DeckLayout.MINT ? 66 + (s.alongX ? w : d) / 2 : 64;   // the middle of a tube, a vault or a row of rooms
                    cx = s.alongX ? along : across;
                    cz = s.alongX ? across : along;
                }
                case DeckLayout.BATH -> {
                    if (!any && b.unit(rx, rz, 490) < 0.34) continue;
                    cx = cz = 78;
                }
                case DeckLayout.TERRACE -> {
                    cx = 44 + (int) Math.floorMod(s.salt >> 4, 40);
                    cz = 44 + (int) Math.floorMod(s.salt >> 12, 40);
                }
                case DeckLayout.GREAT + GreatHalls.ARCHES -> {                             // two bays across, or three, with the arcades even on both sides
                    cx = Math.floorDiv(rx * R + 64, 20) * 20 + (w < 50 ? 1 : 11) - rx * R;
                    cz = Math.floorDiv(rz * R + 64, 20) * 20 + (d < 50 ? 1 : 11) - rz * R;
                }
                default -> {}
            }
            return new Window(zone, rx * R + cx - w / 2 - wx, rz * R + cz - d / 2 - wz, wx, wz, wx + w - 1, wz + d - 1);
        }
    }

    /** Marks the ways in: two columns inside every doorway, and from there straight in, then along the middle, to the family's own open floor. */
    private void ways(Space s) {
        Window v = windows[s.id];
        for (int a = s.a; a < s.a + s.w; a++)
            for (int c = s.b; c < s.b + s.d; c++)
                for (int side = 0; side < 4; side++) {
                    int p = a + PoolMaze.DX[side], q = c + PoolMaze.DZ[side];
                    if (owner(p, q) == s.id && p >= 0 && q >= 0 && p < N && q < N || maze.get(a, c, side) == PoolMaze.WALL) continue;
                    int x = side == 0 ? a * 4 + 1 : side == 1 ? a * 4 + 3 : a * 4 + 2, z = side == 2 ? c * 4 + 1 : side == 3 ? c * 4 + 3 : c * 4 + 2;
                    int dx = -PoolMaze.DX[side], dz = -PoolMaze.DZ[side], half = (dx != 0 ? s.wide() : s.deep()) / 2;
                    for (int k = 0; k <= half; k++, x += dx, z += dz) {
                        for (int t = -1; t <= 1; t++) way[(x + (dz != 0 ? t : 0)) * R + z + (dx != 0 ? t : 0)] = true;
                        if (k >= 1 && open(v, x, z, dx, dz)) break;
                        if (k == half) {                                                     // solid all the way: along the middle of the room
                            int mx = s.a * 4 + 1 + s.wide() / 2, mz = s.b * 4 + 1 + s.deep() / 2;
                            while ((x != mx || z != mz) && !open(v, x, z, 0, 0)) {
                                x += Integer.signum(mx - x);
                                z += Integer.signum(mz - z);
                                for (int t = -1; t <= 1; t++) way[(x + (dx != 0 ? t : 0)) * R + z + (dz != 0 ? t : 0)] = true;
                            }
                        }
                    }
                }
    }

    /** Whether the family's own floor is open here and one farther on. */
    private boolean open(Window v, int lx, int lz, int dx, int dz) {
        for (int k = 0; k <= 1; k++) {
            Raw r = new Raw();
            Window was = b.window;
            b.window = v;
            DeckLayout.natural(b, v.zone, x0 + lx + k * dx + v.ox, z0 + lz + k * dz + v.oz, r);
            b.window = was;
            if (r.solid || r.ceil - r.floor < 4) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ the plan, from the world

    /** The fixed rooms round a region's ways between floors. */
    static List<PoolMaze.Fixed> fixed(DeckFloors.Plan p, boolean start, PoolBuilder b) {
        List<PoolMaze.Fixed> out = new ArrayList<>();
        if (start) out.add(new PoolMaze.Fixed(Kind.START, 3, 3, 4, 4));
        int x = p.rx * R, z = p.rz * R;
        if (p.well != null) out.add(new PoolMaze.Fixed(Kind.WELL, (p.well[0] - x - 2) / 4, (p.well[1] - z - 2) / 4, 3, 3));
        if (p.ladder != null) out.add(new PoolMaze.Fixed(Kind.LADDER, (p.ladder[0] - x - 4) / 4, (p.ladder[1] - z - 2) / 4, 2, 2));
        if (p.fall != null) out.add(new PoolMaze.Fixed(Kind.FALL, (p.fall[0] - x - 3) / 4, (p.fall[1] - z - 3) / 4, 2, 2));
        if (p.hole != null) out.add(new PoolMaze.Fixed(Kind.BASIN, (p.hole[0] - x - 11) / 4, (p.hole[1] - z - 11) / 4, 6, 6));
        if (p.manhole) out.add(new PoolMaze.Fixed(Kind.EXIT, 0, 19, 2, 2));
        if (b.stack != null) for (Stack.Feature f : b.stack.of(p.rx, p.rz)) if (f.on(b.floor)) out.add(new PoolMaze.Fixed(Kind.STACK, f.a, f.b, f.w, f.d));
        return out;
    }

    private static Raw old(PoolBuilder b, int x, int z) {
        PoolBuilder.Col c = b.column(0, x, z);
        Raw r = new Raw();
        r.solid = c.kind != PoolBuilder.Col.OPEN;
        r.floor = c.floor;
        r.ceil = c.ceil;
        r.water = c.water;
        return r;
    }

    /** Where the cells built before the maze can be walked into from this region: up to two places on each side of a cell that meets one, on their level, dry or shin-deep floor. */
    static List<int[]> mouths(PoolBuilder b, int rx, int rz) {
        List<int[]> out = new ArrayList<>();
        if (b.kind != null && b.kind != Floors.Kind.MAIN) return out;                      // (ground from before is only beside the main floor)
        PoolBuilder was = b.stack == null ? b : Poolrooms.builder(b.level());
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
            if (b.version(rx * 2 + i, rz * 2 + j) < 3) continue;
            for (int side = 0; side < 4; side++) {
                int oi = rx * 2 + i + PoolMaze.DX[side], oj = rz * 2 + j + PoolMaze.DZ[side], v = b.real(oi, oj);
                if (b.version(oi, oj) >= 3) continue;
                int wx = side == 0 ? (oi + 1) * 64 - 1 : oi * 64, wz = side == 2 ? (oj + 1) * 64 - 1 : oj * 64, last = -9;
                for (int pass = 0; pass < 2 && last < 0; pass++)                              // three columns of good floor, or at least one
                    for (int n = 1, got = 0; n < 15 && got < 2; n++) {
                        int good = 0;
                        for (int t = 1; t <= 3; t++) {
                            int x = side < 2 ? wx : rx * R + i * 64 + n * 4 + t, z = side < 2 ? rz * R + j * 64 + n * 4 + t : wz;
                            Raw c = v >= 2 ? DeckLayout.raw(was, x, z) : old(was, x, z);          // (never column(): its stairs look at the ground next to it, which is this region)
                            if (!c.solid && c.ceil - c.floor >= 4 && (c.floor == D - 1 && c.water == Integer.MIN_VALUE || c.floor == D - 2 && c.water <= D - 1)) good++;
                        }
                        if (good < (pass == 0 ? 3 : 1) || last >= 0 && n - last < 6) continue;
                        last = n;
                        got++;
                        out.add(new int[]{side == 0 ? i * 16 : side == 1 ? i * 16 + 15 : i * 16 + n, side == 2 ? j * 16 : side == 3 ? j * 16 + 15 : j * 16 + n, side});
                    }
            }
        }
        return out;
    }

    /** Whether a region of a floor could have this one-of-a-kind area: from its saved plan, or the same dice as {@link #make}, without planning it. */
    static boolean mayHave(PoolBuilder b, int rx, int rz, Kind k) {
        String was = Poolrooms.Data.get(b.level()).find("m|" + b.tag + rx + "|" + rz + "|");
        if (was != null) { String[] q = was.split(";"); return q.length > 3 && q[3].equals(k.name()); }
        return b.kind == null || k == PoolConfig.get().maze.unique(b.unit(rx, rz, 640), b.unit(rx, rz, 641), true, b.kind);
    }

    static MazeRooms make(PoolBuilder b, int rx, int rz) {
        Poolrooms.Data d = Poolrooms.Data.get(b.level());
        String key = "m|" + b.tag + rx + "|" + rz + "|", was = d.find(key);
        DeckFloors.Plan p;
        PoolMaze.Params params;
        int zone;
        Kind unique = null;
        PoolConfig.Objects o = PoolConfig.get().objects;
        double[] density = {o.rooms, o.passages, o.bigHalls, o.scenes, o.wrongScenes};
        if (was != null) {
            String[] q = was.split(";");
            params = PoolMaze.Params.load(q[0]);
            zone = Integer.parseInt(q[1]);
            p = DeckFloors.mazePlan(b, rx, rz, zone, q[2]);
            unique = q[3].isEmpty() ? null : Kind.valueOf(q[3]);
            String[] t = q[4].split(",");
            for (int k = 0; k < density.length; k++) density[k] = Double.parseDouble(t[k]);
        } else {
            params = PoolConfig.get().maze.params();
            if (b.kind != null) {
                params.great *= Floors.LARGE[b.kind.ordinal()];
                params.hall *= Floors.LARGE[b.kind.ordinal()];
                params.halls = Math.clamp(params.halls + Floors.HALLS[b.kind.ordinal()] - 0.30, 0, 1);
                if (b.kind == Floors.Kind.UNDERCROFT) params.wet = 0.95;
            }
            zone = DeckLayout.zone(b, rx, rz);
            p = DeckFloors.mazePlan(b, rx, rz, zone, null);
        }
        boolean[][] old = null;
        for (int i = -1; i <= 4; i++) for (int j = -1; j <= 4; j++) {
            if (b.version(rx * 2 + Math.floorDiv(i, 2), rz * 2 + Math.floorDiv(j, 2)) >= 3) continue;
            if (old == null) old = new boolean[6][6];
            old[i + 1][j + 1] = true;
        }
        if (was == null) {
            unique = rx == 0 && rz == 0 || old != null ? null : PoolConfig.get().maze.unique(b.unit(rx, rz, 640), b.unit(rx, rz, 641), p.lower == DeckFloors.NONE && !p.glass && !p.basin, b.kind);
            StringBuilder t = new StringBuilder();
            for (double v : density) t.append(t.isEmpty() ? "" : ",").append(v);
            d.write(key + params.save() + ";" + zone + ";" + p.save() + ";" + (unique == null ? "" : unique.name()) + ";" + t);
        }
        Kind family = switch (zone) {
            case DeckLayout.FLOOD -> Kind.FLOOD;
            case DeckLayout.COURT -> Kind.COURT;
            case DeckLayout.TUNNEL, DeckLayout.LANE -> Kind.TUNNEL;
            case DeckLayout.VAULT, DeckLayout.NARROW -> Kind.VAULT;
            case DeckLayout.TERRACE -> Kind.TERRACE;
            case DeckLayout.MINT -> Kind.MINT;
            case DeckLayout.FOREST -> Kind.FOREST;
            case DeckLayout.BASINS, DeckLayout.CHANNELS -> Kind.BASINS;
            case DeckLayout.BATH -> Kind.BATH;
            default -> Kind.POOL;
        };
        List<int[]> mouths = old == null ? List.of() : mouths(b, rx, rz);
        PoolMaze m = new PoolMaze(b.seed(), rx, rz, params, family, unique, fixed(p, rx == 0 && rz == 0 && b.hasExit(), b), old, mouths, b::open);
        return new MazeRooms(b, m, p, zone, density);
    }
}
