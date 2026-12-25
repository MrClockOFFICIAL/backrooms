package net.lal.backrooms.home;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.home.HomePlan.Area;
import net.lal.backrooms.home.HomePlan.Kind;
import net.lal.backrooms.offices.OfficeProps;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/** Turns a section's floor into blocks. Five blocks a floor, counted from its own y: the floor, three of room, and the ceiling. */
final class HomeRender {
    private static final int S = HomePlan.S, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final Direction[] FACES = HomeRooms.FACES;

    private final ServerLevel L;
    private final HomePlan p, up, west, north;
    private final int ox, oz, F;
    private final Random r;
    private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
    private final List<BlockPos> rails = new ArrayList<>();
    private HomeBig big;

    private HomeRender(ServerLevel L, int k, int i, int j) {
        this.L = L;
        long s = L.getSeed();
        p = HomePlan.of(s, k, i, j);
        up = k + 1 < HomePlan.FLOORS ? HomePlan.get(s, k + 1, i, j) : null;
        west = HomePlan.get(s, k, i - 1, j);
        north = HomePlan.get(s, k, i, j - 1);
        ox = i * S;
        oz = j * S;
        F = Home.y(k);
        r = new Random(HomePlan.mix(s, k, i, j, 0xB10C5L));
    }

    static void build(ServerLevel L, int k, int i, int j) { new HomeRender(L, k, i, j).all(); }

    private void set(int x, int y, int z, BlockState s) { L.setBlock(m.set(ox + x, F + y, oz + z), s, FLAGS); }

    // ------------------------------------------------------------------ what rooms are made of

    static int finish(Area a, int k) {
        int n = (int) (a.roll >>> 16 & 0xFF);
        if (HomePlan.houseFront(a) >= 0) return HomeBlocks.DAMASK;
        return switch (a.kind) {
            case NORMAL, TREE -> n < 110 ? HomeBlocks.TERRACOTTA : n < 180 ? HomeBlocks.BLUE : HomeBlocks.DAMASK;
            case KITCHEN -> n < 100 ? HomeBlocks.BLUE : n < 180 ? HomeBlocks.CREAM : HomeBlocks.WHITE;
            case BASEMENT -> n < 110 ? HomeBlocks.DINGY : n < 200 ? HomeBlocks.CREAM : HomeBlocks.WHITE;
            case GARAGE -> HomeBlocks.CONCRETE_WALL;
            case THEATRE, UPSIDE, NOOK, DUNES, GREAT -> HomeBlocks.CREAM;
            case SUNROOM -> HomeBlocks.STONE;
            case ATTIC -> n < 170 ? HomeBlocks.DAMASK : HomeBlocks.PANEL;
            case BATH, LAUNDRY, RENOVATION, MODEL -> HomeBlocks.WHITE;
            case SINKS -> HomeBlocks.WHITE;
            case SQUASH -> HomeBlocks.BLUE;
            case SETS -> HomeBlocks.PANEL;
            case DOORS, GIANT, TAPER, YARD, NEST, FLIGHTS, COPIES, CELLAR -> HomeBlocks.CREAM;
            case BEDS -> HomeBlocks.ROSE;
            case BED, BIRTHDAY -> n < 90 ? HomeBlocks.ROSE : n < 160 ? HomeBlocks.BLUE : HomeBlocks.CREAM;
            case YOURS -> HomeBlocks.BLUE;
            case STREET -> HomeBlocks.SIDING;
            case BLACK -> HomeBlocks.BLACK;
            case STAIRWELL -> HomeBlocks.ROSE;
            case DINING -> n < 120 ? HomeBlocks.ROSE : n < 170 ? HomeBlocks.PANEL : HomeBlocks.CREAM;
            default -> n < 150 ? HomeBlocks.CREAM : n < 210 ? HomeBlocks.WHITE : k < HomePlan.GROUND ? HomeBlocks.DINGY : HomeBlocks.ROSE;
        };
    }

    static Block floor(Area a, int k) {
        int n = (int) (a.roll >>> 8 & 0xFF);
        return switch (a.kind) {
            case NORMAL, TREE -> HomeBlocks.WOOD_LIGHT;
            case KITCHEN -> n < 90 ? HomeBlocks.WOOD_LIGHT : n < 200 ? HomeBlocks.VINYL : HomeBlocks.PALE;
            case SUNROOM -> HomeBlocks.VINYL;
            case BATH, SINKS -> HomeBlocks.BATH;
            case SQUASH -> HomeBlocks.VINYL;
            case LAUNDRY -> n < 128 ? HomeBlocks.VINYL : HomeBlocks.BATH;
            case GARAGE -> HomeBlocks.CONCRETE;
            case ATTIC -> n < 150 ? HomeBlocks.WOOD_DARK : HomeBlocks.OLIVE;
            case RENOVATION -> HomeBlocks.SUBFLOOR;
            case STAIRWELL, STREET -> n < 200 || a.kind == Kind.STAIRWELL ? HomeBlocks.RED : HomeBlocks.BEIGE;
            case BLACK -> HomeBlocks.VOID;
            case DINING -> n < 100 ? HomeBlocks.WOOD_DARK : HomeBlocks.BEIGE;
            case BASEMENT -> n < 110 ? HomeBlocks.BEIGE : n < 180 ? HomeBlocks.PALE : HomeBlocks.OLIVE;
            case HALL, REPEAT -> n < 60 ? HomeBlocks.WOOD_LIGHT : n < 100 ? HomeBlocks.RED : HomeBlocks.BEIGE;
            case DUNES, NOOK, UPSIDE -> HomeBlocks.BEIGE;
            default -> n < 150 ? HomeBlocks.BEIGE : HomeBlocks.PALE;
        };
    }

    private BlockState ceiling(Area a) {
        return (switch (a.kind) {
            case NOOK, STREET, STAIRWELL -> r.nextInt(60) == 0 ? HomeBlocks.CEILING_STAINED : HomeBlocks.CEILING_DROP;
            case BASEMENT, THEATRE -> (a.roll >>> 30 & 3) < 2 ? r.nextInt(14) == 0 ? HomeBlocks.CEILING_STAINED : HomeBlocks.CEILING_DROP : HomeBlocks.CEILING;
            case SUNROOM, ATTIC -> HomeBlocks.CEILING_BEAM;
            case GARAGE, RENOVATION -> r.nextInt(5) == 0 ? HomeBlocks.BEAM : HomeBlocks.CEILING;
            case BLACK -> HomeBlocks.VOID;
            default -> HomeBlocks.CEILING;
        }).defaultBlockState();
    }

    static int light(Area a) {
        return switch (a.kind) { case KITCHEN, GREAT, THEATRE -> 0; case NOOK, STREET, STAIRWELL -> 2; case LAUNDRY, GARAGE -> 3; default -> (a.roll >>> 44 & 7) == 0 ? 0 : 1; };
    }

    private int finishAt(int x, int z) {
        HomePlan q = x < 0 ? west : z < 0 ? north : p;
        int u = Math.floorMod(x, S), v = Math.floorMod(z, S);
        return finish(q.areas.get(Math.max(0, q.area[u][v])), p.k);
    }

    /** The same for a wall on one side of the room it is seen from (0 north, 1 east, 2 south, 3 west). */
    private int finishAt(int x, int z, int side) {
        HomePlan q = x < 0 ? west : z < 0 ? north : p;
        Area a = q.areas.get(Math.max(0, q.area[Math.floorMod(x, S)][Math.floorMod(z, S)]));
        if (a.kind == Kind.STREET && q.sub > 0) return outside(x + 2 * HomePlan.DX[side], z + 2 * HomePlan.DZ[side]);
        if (a.kind == Kind.COPIES) return HomeBig.finish(a, Math.floorMod(x, S), Math.floorMod(z, S));
        return HomePlan.houseFront(a) == side ? HomeBlocks.SIDING : finish(a, p.k);
    }

    private byte cell(int x, int z) {
        if (x >= S || z >= S) return HomePlan.WALL;
        return x < 0 ? z < 0 ? HomePlan.WALL : west.cell[S + x][z] : z < 0 ? north.cell[x][S + z] : p.cell[x][z];
    }

    // ------------------------------------------------------------------ building

    private void all() {
        HomeRooms rooms = new HomeRooms(p);
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) column(x, z);
        lights();
        over();
        doorways();
        for (var w : rooms.panes) {
            BlockState s = HomeBlocks.WINDOW.defaultBlockState().setValue(HomeBlocks.Window.FACING, FACES[w.f()]).setValue(HomeBlocks.Window.KIND, w.kind()).setValue(HomeBlocks.Window.BACK, finishAt(w.x() - HomePlan.DX[w.f()], w.z() - HomePlan.DZ[w.f()], w.f()));
            set(w.x(), 2, w.z(), s);
            set(w.x(), 3, w.z(), s.setValue(HomeBlocks.Window.HIGH, true));
        }
        for (Area a : p.areas) if (a.kind == Kind.SQUASH) for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) if (p.cell[x][z] == HomePlan.FREE) {
            BlockState up = L.getBlockState(m.set(ox + x, F + 4, oz + z));
            set(x, 3, z, up.getBlock() instanceof LightPanelBlock || up.getBlock() instanceof FlickeringLightBlock ? up : HomeBlocks.CEILING.defaultBlockState());
        }
        for (int[] c : rooms.low) set(c[0], 2, c[1], HomeBlocks.CEILING_LOW.defaultBlockState());
        things(rooms);
        for (int[] d : rooms.nothing) for (int y = 1; y < 3; y++) set(d[0], y, d[1], HomeBlocks.FALSE.defaultBlockState().setValue(HomeBlocks.False.FACING, FACES[d[2]]).setValue(HomeBlocks.False.KIND, d[3])
                .setValue(HomeBlocks.False.HIGH, y == 2).setValue(HomeBlocks.False.BACK, finishAt(d[0] - HomePlan.DX[d[2]], d[1] - HomePlan.DZ[d[2]], d[2])));
        if (rooms.glow != null) { door(HomeBlocks.DOOR_GLOW, rooms.glow); if (HomePlan.wayBack(p.seed, p.k, p.i, p.j) || HomePlan.nook(p.k, p.i, p.j)) Landmarks.add(L, "lh:way_back", beside(rooms.glow)); }
        if (rooms.front != null) { door(HomeBlocks.DOOR_WAY_OUT, rooms.front); Landmarks.add(L, "lh:front_door", beside(rooms.front)); }
        for (int[] s : rooms.switches) set(s[0], 2, s[1], BackroomsMod.LIGHT_SWITCH.defaultBlockState().setValue(net.lal.backrooms.LightSwitchBlock.FACING, FACES[s[2]]));
        for (int[] q : rooms.fences) { set(q[0], 1, q[1], (q[2] == 0 ? HomeBlocks.FENCE_WHITE : HomeBlocks.FENCE_RED).defaultBlockState()); rails.add(new BlockPos(ox + q[0], F + 1, oz + q[1])); }
        for (BlockPos q : rails) L.setBlock(q, Block.updateFromNeighbourShapes(L.getBlockState(q), L, q), FLAGS);
    }

    private BlockPos beside(int[] d) { return new BlockPos(ox + d[0] + HomePlan.DX[d[2]], F + 1, oz + d[1] + HomePlan.DZ[d[2]]); }

    private void column(int x, int z) {
        Area a = p.areas.get(Math.max(0, p.area[x][z]));
        byte c = p.cell[x][z];
        byte over = up == null ? HomePlan.WALL : up.cell[x][z];
        if (c == HomePlan.ROOF) { roof(x, z); return; }
        if (p.big > 0 && x > 0 && z > 0) {
            if (big == null) big = HomeBig.get(p.seed, p.k - p.big % 10 + 1, p.i, p.j);
            for (int y = 0; y < 5; y++) {
                BlockState s = big.at(x, p.big % 10 * 5 - 5 + y, z);
                set(x, y, z, s);
                if (s.getBlock() instanceof net.lal.backrooms.studio.StudioShapes.Partition) rails.add(new BlockPos(ox + x, F + y, oz + z));
            }
            if (p.k == 0) set(x, -1, z, HomeBlocks.BEAM.defaultBlockState());
            return;
        }
        boolean open = over == HomePlan.VOID || over == HomePlan.HOLE || over == HomePlan.STACK || p.street > 0 && p.street < 3 && a.kind == Kind.STREET && over == HomePlan.TOP;
        BlockState ground = floor(a, p.k).defaultBlockState();
        set(x, 0, z, c == HomePlan.VOID || c == HomePlan.HOLE ? AIR : c == HomePlan.TOP || c == HomePlan.STACK && p.step[x][z] == 4 ? step(a, p.dir[x][z]) : c == HomePlan.STACK && p.step[x][z] > 0 ? AIR : p.sub == 1 && a.kind == Kind.STREET ? street(x, z) : ground);
        if (p.k == 0) set(x, -1, z, HomeBlocks.BEAM.defaultBlockState());
        set(x, 4, z, open ? AIR : c == HomePlan.WALL || c == HomePlan.SOLID ? HomeBlocks.CEILING.defaultBlockState() : ceiling(a));
        if (c == HomePlan.WALL || c == HomePlan.SOLID) {
            for (int y = 1; y < 4; y++) set(x, y, z, wall(x, z, a, y));
            int look = hall(x, z);                                                                       // (1 a house's, 2 the hall's own)
            if (look > 0) {
                HomePlan q = x == 0 && west.sub > 0 ? west : z == 0 && north.sub > 0 ? north : p;
                if (q.sub > 1) set(x, 0, z, wall(x, z, a, 2));
                if (look == 2 && q.sub < 4) set(x, 4, z, wall(x, z, a, 2));
            }
            return;
        }
        for (int y = 1; y < 4; y++) set(x, y, z, AIR);
        switch (c) {
            case HomePlan.STEP -> {
                int s = p.step[x][z];
                for (int y = 1; y <= Math.min(3, s); y++) set(x, y, z, wall(x, z, a, y));
                if (s < 3) set(x, 1 + s, z, step(a, p.dir[x][z]));
                else set(x, 1 + s, z, step(a, p.dir[x][z]));                                       // (3: in the ceiling; 4: the next floor's own, put there now too)
            }
            case HomePlan.STACK -> set(x, 1 + p.step[x][z], z, step(a, p.dir[x][z]));                    // (nothing under it: the flight from below comes up there)
            case HomePlan.HALF -> {
                int s = p.step[x][z];
                for (int y = 1; y <= Math.min(3, s); y++) set(x, y, z, wall(x, z, a, y));
                if (s < 3) rail(x, 1 + s, z, a);
            }
            case HomePlan.LEDGE -> rail(x, 1, z, a);
            default -> {}
        }
        if (a.kind == Kind.DUNES && c == HomePlan.FREE) dune(a, x, z);
        // an attic's roof comes down to its long walls
        if (a.kind == Kind.ATTIC && c == HomePlan.FREE && !open && over != HomePlan.TOP) {
            boolean x0 = a.w() < a.d();
            int side = x0 ? x == a.x0 + 1 ? 3 : x == a.x1 - 1 ? 1 : -1 : z == a.z0 + 1 ? 0 : z == a.z1 - 1 ? 2 : -1;
            if (side >= 0 && !p.keep[x][z]) set(x, 3, z, HomeBlocks.STAIRS_DARK.defaultBlockState().setValue(StairBlock.FACING, FACES[side]).setValue(StairBlock.HALF, Half.TOP));
        }
    }

    /** What a street's ground is, from the houses to the middle of the road. */
    private BlockState street(int x, int z) {
        int d = p.side == 0 ? z - 20 : 20 - z, n = HomePlan.garageOf(p.seed, p.k, p.i, p.j);            // (blocks from the fronts of the houses)
        boolean south = p.side == 0;
        if (z == (south ? S - 1 : 0)) return HomeBlocks.ASPHALT_LINE.defaultBlockState().setValue(HomeBlocks.Line.FACING, south ? Direction.SOUTH : Direction.NORTH);
        if (d >= 13) return (x == 8 + Math.floorMod(p.i * 7, 24) && d == 16 && south ? HomeBlocks.MANHOLE : HomeBlocks.ASPHALT).defaultBlockState();
        if (d >= 10) return HomeBlocks.PAVEMENT.defaultBlockState();
        if (d > 0 && x >= 9 && x <= 11) return HomeBlocks.PAVEMENT.defaultBlockState();
        if (d > 0 && n > 0 && x > 21 && x < 19 + n) return HomeBlocks.CONCRETE.defaultBlockState();
        return HomeBlocks.GRASS.defaultBlockState();
    }

    /** A pitched roof, its ridge along the street, with siding in its gables. */
    private void roof(int x, int z) {
        boolean house = x <= 20 && HomePlan.quarter(p.seed, p.k, p.i, p.j, p.side * 2) == 3;
        int from = house ? p.side * 20 : p.side == 0 ? 8 : 20, deep = house ? 20 : 12, d = Math.min(z - from, from + deep - z), h = Math.min(house ? 10 : 7, d + 2);
        int end = house ? 20 : 20 + HomePlan.garageOf(p.seed, p.k, p.i, p.j);
        boolean gable = x == end || house && x == 0;
        for (int y = 0; y < 5; y++) set(x, y, z, y < h / 2 ? gable && y * 2 < h - 2 ? HomeBlocks.WALL.defaultBlockState().setValue(HomeBlocks.Wall.AXIS, Direction.Axis.X).setValue(HomeBlocks.Wall.A, siding()).setValue(HomeBlocks.Wall.B, siding()).setValue(HomeBlocks.Wall.ROW, 1)
                : HomeBlocks.SHINGLE.defaultBlockState() : y == h / 2 && h % 2 == 1 ? HomeBlocks.SHINGLE_SLAB.defaultBlockState() : AIR);
    }

    /** What this section's street house is clad in. */
    private int siding() { return new int[]{HomeBlocks.SIDING_BLUE, HomeBlocks.SIDING_RED, HomeBlocks.SIDING_GREY, HomeBlocks.SIDING, HomeBlocks.SIDING_BLUE}[Math.floorMod((int) (HomePlan.mix(p.seed, p.i, p.j, 0x51D1) >>> 9), 5)]; }

    /** The outside of a wall that looks on to a street, by what is behind it: a house's or its garage's siding, or the plain wall of the hall it all stands in. */
    private int outside(int x, int z) {
        return p.sub == 0 || !HomePlan.in(x, z) || p.area[x][z] <= 0 || p.areas.get(p.area[x][z]).kind == Kind.STREET ? HomeBlocks.YELLOW : siding();
    }

    /** Whether a wall can be seen from a street of houses: 0 not, 1 as a house's, 2 as the plain wall of the hall, which has no joins between its storeys. */
    private int hall(int x, int z) {
        int found = 0;
        for (int f = 0; f < 4; f++) {
            int u = x - HomePlan.DX[f], v = z - HomePlan.DZ[f];                                         // (the cell that has this wall on its side f)
            if (u >= S || v >= S || u < 0 && v < 0) continue;
            HomePlan q = u < 0 ? west : v < 0 ? north : p;
            byte c = cell(u, v);
            if (q.sub == 0 || c == HomePlan.WALL || c == HomePlan.SOLID || q.areas.get(Math.max(0, q.area[Math.floorMod(u, S)][Math.floorMod(v, S)])).kind != Kind.STREET) continue;
            if (finishAt(u, v, f) == HomeBlocks.YELLOW) return 2;
            found = 1;
        }
        return found;
    }

    /** What a street has over it and along it: eaves, light with nothing giving it, and slow fans a long way up. */
    private void over() {
        if (p.sub == 0) return;
        int out = p.side == 0 ? 21 : 19;
        for (int x = 0; x < S; x++) if (p.cell[x][20] == HomePlan.ROOF) set(x, 0, out, HomeBlocks.SHINGLE_SLAB.defaultBlockState());
        if (p.sub < 4) for (int x = 2; x < S; x += 4) for (int z = 2; z < S; z += 4) {
            byte c = p.cell[x][z];
            if ((c == HomePlan.VOID || c == HomePlan.FREE && p.sub == 1) && p.area[x][z] == 0 && L.getBlockState(m.set(ox + x, F + 4, oz + z)).isAir())
                set(x, 4, z, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, p.sub == 1 ? 14 : 11));
        }
        if (p.sub == 4 && p.side == 0) set(18, 3, 39, HomeProps.state("fan_hub_big", Direction.NORTH, 0));
    }

    private void rail(int x, int y, int z, Area a) {
        set(x, y, z, (a.kind == Kind.STAIRWELL ? HomeBlocks.RAIL_RED : HomeBlocks.RAIL).defaultBlockState());
        rails.add(new BlockPos(ox + x, F + y, oz + z));
    }

    private BlockState step(Area a, int d) {
        Block f = floor(a, p.k);
        Block b = f == HomeBlocks.RED ? HomeBlocks.STAIRS_RED : f == HomeBlocks.WOOD_LIGHT ? HomeBlocks.STAIRS_WOOD : HomeBlocks.isCarpet(f.defaultBlockState()) ? HomeBlocks.STAIRS_BEIGE : HomeBlocks.STAIRS_DARK;
        return b.defaultBlockState().setValue(StairBlock.FACING, FACES[d]);
    }

    /** A block of wall, each side with the finish of the room it looks into. */
    private BlockState wall(int x, int z, Area a, int y) {
        boolean ns = clear(cell(x, z - 1)) || clear(cell(x, z + 1));
        if (clear(cell(x - 1, z)) && clear(cell(x + 1, z))) ns = false;
        int n = ns ? clear(cell(x, z - 1)) ? finishAt(x, z - 1, 2) : -1 : clear(cell(x - 1, z)) ? finishAt(x - 1, z, 1) : -1;
        int s = ns ? clear(cell(x, z + 1)) ? finishAt(x, z + 1, 0) : -1 : clear(cell(x + 1, z)) ? finishAt(x + 1, z, 3) : -1;
        if (n < 0) n = s < 0 ? finish(a, p.k) : s;
        if (s < 0) s = n;
        return HomeBlocks.WALL.defaultBlockState().setValue(HomeBlocks.Wall.AXIS, ns ? Direction.Axis.Z : Direction.Axis.X).setValue(HomeBlocks.Wall.A, n).setValue(HomeBlocks.Wall.B, s).setValue(HomeBlocks.Wall.ROW, y == 1 ? 0 : 1);
    }

    private static boolean clear(byte c) { return c != HomePlan.WALL && c != HomePlan.SOLID; }

    /** Swells and hollows in the carpet, up to nearly two blocks, flat by the walls and the doorways. */
    private void dune(Area a, int x, int z) {
        double h = 0;
        Random q = new Random(a.roll ^ 0xD09EL);
        for (int n = 0; n < 5; n++) {
            double cx = a.x0 + 2 + q.nextDouble() * (a.w() - 2), cz = a.z0 + 2 + q.nextDouble() * (a.d() - 2), w = 2.4 + q.nextDouble() * 2.8, t = Math.hypot(x - cx, z - cz) / w;
            if (t < 1) h = Math.max(h, (.5 + .5 * Math.cos(Math.PI * t)) * (6 + q.nextInt(8)));
        }
        double edge = 9;
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) if (HomePlan.in(x + u, z + v) && (p.keep[x + u][z + v] || p.cell[x + u][z + v] != HomePlan.FREE && p.cell[x + u][z + v] != HomePlan.WALL)) edge = Math.min(edge, Math.hypot(u, v));
        int e = (int) Math.round(Math.min(h, edge * 3));
        if (e >= 8) set(x, 1, z, HomeBlocks.DUNE.defaultBlockState().setValue(HomeBlocks.Dune.LAYERS, 8));
        int y = e / 8 + 1, left = e % 8;
        if (left > 0) set(x, y, z, HomeBlocks.DUNE.defaultBlockState().setValue(HomeBlocks.Dune.LAYERS, left));
    }

    /** The lights in the ceilings: one in the middle of a room, more in a big one; more of them out the deeper you go. */
    private void lights() {
        for (Area a : p.areas) {
            if (a.kind.big()) continue;
            if (a.kind == Kind.BLACK || a.kind == Kind.STREET && (p.sub > 0 ? p.sub < 4 : p.street < 3)) continue;
            Random q = new Random(a.roll ^ 0x116117L);
            int st = light(a), gap = st == 2 ? 4 : st == 0 ? 4 : 6;
            double on = a.kind == Kind.THEATRE ? .35 : p.k >= HomePlan.GROUND ? .95 : .92 - (HomePlan.GROUND - p.k) * HomePlan.DARKER;
            boolean dark = q.nextDouble() > on, whole = a.kind == Kind.STREET || a.kind == Kind.STAIRWELL;
            boolean hall = a.kind == Kind.STREET && p.sub > 0;                                       // (big square panels, far up)
            if (hall) gap = 8;
            int nx = Math.max(1, (int) Math.round(a.w() / (double) gap)), nz = Math.max(1, (int) Math.round(a.d() / (double) gap));
            for (int u = 0; u < nx; u++) for (int v = 0; v < nz; v++) {
                int x = a.x0 + 1 + (int) ((u + .5) * a.w() / nx), z = a.z0 + 1 + (int) ((v + .5) * a.d() / nz);
                for (int t = 0; t < (hall ? 4 : 2); t++, x += hall && t == 2 ? -1 : 1, z += hall && t == 2 ? 1 : 0) {   // (a tray is two long)
                    if (t == 1 && st != 2 || !HomePlan.in(x, z)) break;
                    if (!clear(p.cell[x][z]) || L.getBlockState(m.set(ox + x, F + 4, oz + z)).isAir() || p.cell[x][z] == HomePlan.STEP) continue;
                    boolean lit = whole || !dark && q.nextInt(14) > 0;
                    if (lit && !whole && q.nextInt(40) == 0) set(x, 4, z, HomeBlocks.LIGHT_FLICKER.defaultBlockState().setValue(LightPanelBlock.STYLE, st));
                    else set(x, 4, z, HomeBlocks.LIGHT.defaultBlockState().setValue(LightPanelBlock.STYLE, st).setValue(LightPanelBlock.LIT, lit).setValue(LightPanelBlock.SWITCHED_OFF, !lit));
                }
            }
        }
    }

    private void doorways() {
        for (var d : p.doors) {
            int w = d.type() == 4 ? 3 : d.type() == 2 ? 1 : 0;
            Area a = p.areas.get(Math.max(0, p.area[d.x()][d.z()]));
            int fin = finishAt(d.ns() ? d.x() : d.x() - 1, d.ns() ? d.z() - 1 : d.z(), d.ns() ? 2 : 1), far = d.x() + (d.ns() ? 0 : 1) < S && d.z() + (d.ns() ? 1 : 0) < S ? finishAt(d.ns() ? d.x() : d.x() + 1, d.ns() ? d.z() + 1 : d.z(), d.ns() ? 0 : 3) : fin;
            for (int q = -w; q <= w; q++) {
                int x = d.ns() ? d.x() + q : d.x(), z = d.ns() ? d.z() : d.z() + q;
                set(x, 4, z, HomeBlocks.CEILING.defaultBlockState());
                if (d.type() == 4) continue;
                if (d.type() == 2 && q != 0) set(x, 3, z, HomeBlocks.ARCH.defaultBlockState().setValue(HomeBlocks.Arch.FACING, d.ns() ? q < 0 ? Direction.WEST : Direction.EAST : q < 0 ? Direction.NORTH : Direction.SOUTH).setValue(HomeBlocks.Arch.PAINT, fin));
                else if (d.type() != 2) set(x, 3, z, HomeBlocks.WALL.defaultBlockState().setValue(HomeBlocks.Wall.AXIS, d.ns() ? Direction.Axis.Z : Direction.Axis.X).setValue(HomeBlocks.Wall.A, fin).setValue(HomeBlocks.Wall.B, far).setValue(HomeBlocks.Wall.ROW, 1));
            }
            if (d.type() == 0 || d.type() == 3) {
                boolean small = a.w() * a.d() < 16;
                Block b = d.type() == 3 ? HomeBlocks.DOOR_FRONT : small && r.nextBoolean() ? HomeBlocks.DOOR_CLOSET : r.nextInt(5) == 0 ? HomeBlocks.DOOR_OAK : HomeBlocks.DOOR_WHITE;
                hang(b, d.x(), d.z(), d.ns() ? r.nextBoolean() ? Direction.NORTH : Direction.SOUTH : r.nextBoolean() ? Direction.EAST : Direction.WEST, r.nextInt(100) < 45);
            }
        }
    }

    private void hang(Block b, int x, int z, Direction f, boolean open) {
        BlockState s = b.defaultBlockState().setValue(DoorBlock.FACING, f).setValue(DoorBlock.OPEN, open).setValue(DoorBlock.HINGE, r.nextBoolean() ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
        set(x, 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, 2, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** The glowing door, or the way out, set in a wall. */
    private void door(Block b, int[] d) { hang(b, d[0], d[1], FACES[(d[2] + 2) & 3], false); }

    private void things(HomeRooms rooms) {
        for (var t : rooms.things) {
            var parts = HomeProps.spec(t.name()).parts();
            for (int q = 0; q < parts.size(); q++) {
                BlockPos o = StudioProps.offset(parts.get(q), FACES[t.f()]);
                set(t.x() + o.getX(), t.y() + o.getY(), t.z() + o.getZ(), HomeProps.state(t.name(), FACES[t.f()], q));
            }
        }
        for (Area a : p.areas) if (a.kind == Kind.NOOK) desk(a);
    }

    /** An office's own desk and chair, where there's no office. */
    private void desk(Area a) {
        String n = (a.roll & 1) == 0 ? "desk_crt_login" : "desk_crt_off";
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) for (int f = 0; f < 4; f++) {
            boolean ok = true;
            for (var q : OfficeProps.spec(n).parts()) {
                BlockPos o = StudioProps.offset(q, FACES[f]);
                int u = x + o.getX(), v = z + o.getZ();
                ok &= u > a.x0 && v > a.z0 && u < Math.min(S, a.x1) && v < Math.min(S, a.z1) && p.cell[u][v] == HomePlan.FREE && !p.keep[u][v] && L.getBlockState(m.set(ox + u, F + 1 + o.getY(), oz + v)).isAir()
                        && !clear(cell(u - HomePlan.DX[f], v - HomePlan.DZ[f]));
            }
            if (!ok) continue;
            var parts = OfficeProps.spec(n).parts();
            for (int q = 0; q < parts.size(); q++) { BlockPos o = StudioProps.offset(parts.get(q), FACES[f]); set(x + o.getX(), 1 + o.getY(), z + o.getZ(), OfficeProps.state(n, FACES[f], q)); }
            int cx = x + HomePlan.DX[f], cz = z + HomePlan.DZ[f];
            if (HomePlan.in(cx, cz) && p.cell[cx][cz] == HomePlan.FREE && !p.keep[cx][cz] && L.getBlockState(m.set(ox + cx, F + 1, oz + cz)).isAir()) set(cx, 1, cz, OfficeProps.state("chair", FACES[(f + 2) & 3], 0));
            return;
        }
    }
}
