package net.lal.backrooms.fun;

import static net.lal.backrooms.fun.FunPlan.C;
import static net.lal.backrooms.fun.FunPlan.DX;
import static net.lal.backrooms.fun.FunPlan.DZ;
import static net.lal.backrooms.fun.FunPlan.N;
import static net.lal.backrooms.fun.FunPlan.S;

import java.util.Random;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.lal.backrooms.fun.FunPlan.Way;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Turns an area of Level Fun into blocks. The ground is solid to begin with: rooms are cut out of it. Heights count from the floor. */
final class FunRender {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final Direction[] FACES = FunRooms.FACES;

    private final ServerLevel L;
    private final FunPlan p, west, north;
    private final int ox, oz;
    private final Random r;
    private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

    private FunRender(ServerLevel L, int i, int j) {
        this.L = L;
        p = FunPlan.of(L.getSeed(), i, j);
        west = FunPlan.of(L.getSeed(), i - 1, j);
        north = FunPlan.of(L.getSeed(), i, j - 1);
        ox = i * S;
        oz = j * S;
        r = new Random(FunPlan.mix(L.getSeed(), i, j, 0xB10C));
    }

    static void build(ServerLevel L, int i, int j) { new FunRender(L, i, j).all(); }

    void set(int x, int y, int z, BlockState s) { L.setBlock(m.set(ox + x, Fun.FLOOR + y, oz + z), s, FLAGS); }

    // ------------------------------------------------------------------ what places are made of

    /** How worn a place is: 0 bright, 1 faded, 2 dull. The same all through a room; in a hall it changes a node at a time. */
    static int wear(FunPlan q, int x, int z) {
        Room a = q.at(x, z);
        int step = a != null ? a.step : FunPlan.step(q.i * S + x, q.j * S + z), d = FunPlan.dice(10, q.seed, q.i, q.j, a != null ? a.a0 * 99 + a.b0 : x / 8, a != null ? 7 : z / 8, 0x3EA);
        return switch (step) { case 1 -> 0; case 2 -> d == 0 ? 1 : 0; case 3 -> d < 2 ? 0 : 1; case 4 -> d < 5 ? 1 : 2; default -> d < 1 ? 1 : 2; };
    }

    private static int style(FunPlan q, int x, int z) {
        int a = q.i * N + Math.floorDiv(x, C), b = q.j * N + Math.floorDiv(z, C);                       // each stretch of hall has a colour of its own
        return FunPlan.dice(120, q.seed, Math.floorDiv(a + Math.floorMod(b, 3), 4), Math.floorDiv(b + Math.floorMod(a, 2), 4), 0x57E);
    }

    static int finish(FunPlan q, int x, int z) {
        Room a = q.at(x, z);
        int n = a == null ? style(q, x, z) : (int) (a.roll >>> 16 & 0xFF);
        if (a == null) return n < 30 ? FunBlocks.ORANGE_RED : n < 50 ? FunBlocks.YELLOW_RED : n < 64 ? FunBlocks.ORANGE : n < 74 ? FunBlocks.YELLOW : n < 82 ? FunBlocks.STRIPES : n < 88 ? FunBlocks.PAPER : n < 95 ? FunBlocks.PEACH : n < 101 ? FunBlocks.BLUE : n < 107 ? FunBlocks.GREEN
                : n < 112 ? FunBlocks.PINK : n < 116 ? FunBlocks.FOAMED : FunBlocks.NEON;
        return switch (a.kind) {
            case PARTY -> n < 90 ? FunBlocks.ORANGE_RED : n < 140 ? FunBlocks.ORANGE : n < 180 ? FunBlocks.YELLOW_RED : n < 215 ? FunBlocks.PAPER : FunBlocks.STRIPES;
            case LONG, ENTRANCE -> FunBlocks.ORANGE_RED;
            case FOYER -> FunBlocks.YELLOW_RED;
            case LONELY -> FunBlocks.ORANGE;
            case DARK -> n < 100 ? FunBlocks.BLUE : n < 180 ? FunBlocks.ORANGE : FunBlocks.PINK;
            case MURAL -> n < 150 ? FunBlocks.YELLOW : n < 200 ? FunBlocks.BLUE : FunBlocks.PEACH;
            case MUSIC -> FunBlocks.MUSIC;
            case KITCHEN -> FunBlocks.TILED;
            case PLAY -> FunBlocks.PADS;
            case BLACKLIGHT -> FunBlocks.NEON;
            case SEALED -> FunBlocks.PAPER;
            default -> FunBlocks.ORANGE;
        };
    }

    private BlockState worn(Block b, int wear) { return b.defaultBlockState().setValue(FunBlocks.WEAR, wear); }

    private BlockState hued(Block b, int hue, int wear) { return worn(b, wear).setValue(FunBlocks.HUE, Math.floorMod(hue, 6)); }

    private BlockState floor(int x, int z) {
        Room a = p.at(x, z);
        int w = wear(p, x, z), n = a == null ? style(p, x, z) : (int) (a.roll >>> 8 & 0xFF);
        if (a == null) return n < 38 ? worn(FunBlocks.ARCADE, w) : n < 62 ? worn(FunBlocks.LOUD, w) : n < 84 ? hued(FunBlocks.SQUARES, (int) FunPlan.mix(p.seed, ox + x >> 1, oz + z >> 1, 5) >>> 4, w) : n < 95 ? worn(FunBlocks.CARPET_ORANGE, w) : n < 104 ? worn(FunBlocks.CARPET_BLUE, w)
                : n < 112 ? worn(FunBlocks.CARPET_GREEN, w) : n < 116 ? hued(FunBlocks.FOAM, (x + 2 * z) % 4, w) : worn(FunBlocks.ARCADE, w);
        return switch (a.kind) {
            case PARTY, SEALED -> n < 80 ? worn(FunBlocks.LOUD, w) : n < 150 ? worn(FunBlocks.ARCADE, w) : n < 215 ? hued(FunBlocks.SQUARES, (x / 2 + z / 2) % 2 == 0 ? n % 6 : (n / 6 + 1 + n) % 6, w) : worn(FunBlocks.CARPET_ORANGE, w);
            case LONG -> worn(FunBlocks.CARPET_GREEN, w);
            case LONELY -> worn(FunBlocks.ARCADE, 2);
            case CAMP -> worn(FunBlocks.CARPET_ORANGE, w);
            case DARK -> worn(FunBlocks.ROAD, w).setValue(FunBlocks.Road.TILE, Math.floorMod(oz + z, 4) * 4 + Math.floorMod(ox + x, 4));
            case MURAL, ENTRANCE -> worn(FunBlocks.LOUD, w);
            case MUSIC -> worn(FunBlocks.CARPET_BLUE, w);
            case KITCHEN -> worn(FunBlocks.KITCHEN_TILE, w);
            default -> worn(FunBlocks.ARCADE, w);
        };
    }

    private int high(int x, int z) { Room a = p.at(x, z); return a == null ? 4 : a.high; }

    private boolean solid(int x, int z) {
        if (x >= 0 && z >= 0 && x < S && z < S) return p.wall[x][z];
        if (x >= S || z >= S || x < 0 && z < 0) return true;                                // (the far walls are the neighbours', and see to themselves)
        return (x < 0 ? west : north).wall[Math.floorMod(x, S)][Math.floorMod(z, S)];
    }

    private int finishAt(int x, int z) { FunPlan q = x < 0 ? west : z < 0 ? north : p; return finish(q, Math.floorMod(x, S), Math.floorMod(z, S)); }

    private int highAt(int x, int z) { FunPlan q = x < 0 ? west : z < 0 ? north : p; Room a = q.at(x, z); return a == null ? 4 : a.high; }

    // ------------------------------------------------------------------ building

    private void all() {
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) if (p.wall[x][z]) wall(x, z); else open(x, z);
        for (FunPlan.Door d : p.doors) door(d);
        for (FunPlan.Exit e : p.exits) exit(e);
        FunRooms rooms = new FunRooms(p);
        lights();
        for (Room a : p.rooms) if (a.kind == Kind.ENTRANCE) hang(FunBlocks.DOOR_PAINTED, 32, a.z1, Direction.NORTH, DoorHingeSide.LEFT);
        for (var b : rooms.bits) set(b.x(), b.y(), b.z(), b.s());
        for (var t : rooms.things) {
            var parts = FunProps.spec(t.name()).parts();
            for (int q = 0; q < parts.size(); q++) { BlockPos o = StudioProps.offset(parts.get(q), FACES[t.f()]); set(t.x() + o.getX(), t.y() + o.getY(), t.z() + o.getZ(), FunProps.state(t.name(), FACES[t.f()], q)); }
        }
        int[] crack = FunSmoke.source(p);
        if (crack != null) set(crack[0], 4, crack[1], FunProps.state("smoke_crack", Direction.NORTH, 0));
        FunSmoke.fill(p, this::set, (y, q) -> L.getBlockState(m.set(ox + q[0], Fun.FLOOR + y, oz + q[1])).isAir());
        for (var s : rooms.signs) set(s.x(), s.y(), s.z(), s.text() >= 0 ? FunBlocks.WRITING.defaultBlockState().setValue(FunBlocks.Writing.FACING, FACES[s.f()]).setValue(FunBlocks.Writing.TEXT, s.text())
                : FunBlocks.MURAL.defaultBlockState().setValue(FunBlocks.Mural.FACING, FACES[s.f()]).setValue(FunBlocks.Mural.PIC, s.pic()).setValue(FunBlocks.WEAR, wear(p, s.x(), s.z())));
    }

    private void open(int x, int z) {
        int h = high(x, z);
        set(x, 0, z, floor(x, z));
        for (int y = 1; y <= h; y++) set(x, y, z, AIR);
        set(x, h + 1, z, ceiling(x, z));
    }

    private BlockState ceiling(int x, int z) {
        Room a = p.at(x, z);
        return worn(a == null ? FunBlocks.CEILING_TILE : switch (a.kind) { case BLACKLIGHT, PLAY -> FunBlocks.CEILING_DARK; case LONG, KITCHEN, FOYER -> FunBlocks.CEILING_TILE; default -> FunBlocks.CEILING; }, wear(p, x, z));
    }

    private void wall(int x, int z) {
        int high = 0;
        boolean ns = false, ew = false;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if ((a != 0 || b != 0) && !solid(x + a, z + b)) { high = Math.max(high, highAt(x + a, z + b)); if (a == 0) ns = true; if (b == 0) ew = true; }
        if (high > 0) wall(x, z, 1, high, ns || !ew);
    }

    private void wall(int x, int z, int from, int to, boolean ns) {
        boolean one = !solid(ns ? x : x - 1, ns ? z - 1 : z), two = !solid(ns ? x : x + 1, ns ? z + 1 : z);
        int a = one ? finishAt(ns ? x : x - 1, ns ? z - 1 : z) : -1, b = two ? finishAt(ns ? x : x + 1, ns ? z + 1 : z) : -1;
        if (a < 0 && b < 0) { a = 0; for (int f = 0; f < 4; f++) if (!solid(x + DX[f], z + DZ[f])) a = finishAt(x + DX[f], z + DZ[f]); }
        if (a < 0) a = b;
        if (b < 0) b = a;
        BlockState s = worn(FunBlocks.WALL, wear(p, x, z)).setValue(FunBlocks.Wall.AXIS, ns ? Direction.Axis.Z : Direction.Axis.X).setValue(FunBlocks.Wall.A, a).setValue(FunBlocks.Wall.B, b);
        for (int y = from; y <= to; y++) set(x, y, z, s.setValue(FunBlocks.Wall.ROW, (a == FunBlocks.PADS || b == FunBlocks.PADS) && y > 4 ? (y - 1) / 4 % 4 : Math.min(3, y - 1)));
    }

    private void door(FunPlan.Door d) {
        Room a = p.at(d.x(), d.z());
        Room b = d.ns() ? d.z() > 0 ? p.at(d.x(), d.z() - 1) : null : d.x() > 0 ? p.at(d.x() - 1, d.z()) : null;
        int high = Math.max(a == null ? 4 : a.high, b == null ? 4 : b.high), ax = d.ns() ? 1 : 0, az = d.ns() ? 0 : 1;
        int from = d.way() == Way.OPEN || d.way() == Way.BLOCKED || d.way() == Way.DOUBLE ? -1 : 0, to = d.way() == Way.DOUBLE ? 0 : -from;
        int top = switch (d.way()) { case OPEN, NARROW -> a == null && b == null ? high : 3; case BLOCKED -> 4; case DOOR, DOUBLE -> 2; case CRAWL -> 1; case GAP -> 2; };
        int least = Math.min(a == null ? 4 : a.high, b == null ? 4 : b.high);
        top = Math.min(top, least);
        for (int q = from; q <= to; q++) {
            int x = d.x() + q * ax, z = d.z() + q * az;
            set(x, 0, z, floor(x, z));
            for (int y = 1; y <= top; y++) set(x, y, z, AIR);
            if (d.way() == Way.GAP) { wall(x, z, 1, 1, d.ns()); set(x, 2, z, Blocks.BARRIER.defaultBlockState()); }
            if (top < high) wall(x, z, top + 1, high, d.ns()); else set(x, high + 1, z, worn(FunBlocks.CEILING_TILE, wear(p, x, z)));
        }
        int hue = FunPlan.dice(4, p.seed, p.i, p.j, d.x(), d.z(), 0xD1);
        if (d.way() == Way.DOOR) hang(a != null && a.kind == Kind.KITCHEN || b != null && b.kind == Kind.KITCHEN ? FunBlocks.DOOR_STEEL : FunBlocks.DOORS[hue], d.x(), d.z(), d.ns() ? Direction.NORTH : Direction.WEST, DoorHingeSide.LEFT);
        if (d.way() == Way.DOUBLE) { hang(FunBlocks.DOOR_GRAND, d.x() - 1, d.z(), Direction.NORTH, DoorHingeSide.LEFT); hang(FunBlocks.DOOR_GRAND, d.x(), d.z(), Direction.NORTH, DoorHingeSide.RIGHT); }
    }

    private void hang(Block b, int x, int z, Direction f, DoorHingeSide h) {
        BlockState s = b.defaultBlockState().setValue(DoorBlock.FACING, f).setValue(DoorBlock.HINGE, h);
        set(x, 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, 2, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** A door that says EXIT, set in the wall. Every one looks the same; what stands near it doesn't. */
    private void exit(FunPlan.Exit e) {
        hang(FunBlocks.DOOR_EXIT, e.x(), e.z(), FACES[e.f()], DoorHingeSide.LEFT);
        int x = e.x() - DX[e.f()], z = e.z() - DZ[e.f()];
        set(x, 3, z, FunProps.state("exit_sign", FACES[(e.f() + 2) & 3], 0));
        int bait = e.real() ? 0 : 1 + FunPlan.dice(7, p.seed, p.i, p.j, e.x(), e.z(), 0xBA17);           // a fake has at least one of: balloons, light it shouldn't have, a mess left on the way in
        for (int q = -1; q <= 1; q += 2) if ((bait & (q < 0 ? 1 : 4)) != 0) { int a = x + q * Math.abs(DZ[e.f()]), b = z + q * Math.abs(DX[e.f()]); if (!solid(a, b)) set(a, 1, b, FunProps.state(q < 0 ? "balloon_yellow" : "party_hats", FACES[0], 0)); }
        if ((bait & 2) != 0) set(x, 4, z, FunProps.state("string_lights", FACES[e.f()], 0));
    }

    // ------------------------------------------------------------------ light

    private BlockState lamp(int style, int step, long key) {
        int out = new int[]{0, 170, 330, 500, 660}[step - 1], d = FunPlan.dice(1000, p.seed, p.i, p.j, key, 0x119);
        if (d < out / 2) return FunBlocks.LIGHT.defaultBlockState().setValue(LightPanelBlock.STYLE, style).setValue(LightPanelBlock.LIT, false).setValue(LightPanelBlock.SWITCHED_OFF, true);
        return (d < out ? FunBlocks.LIGHT_FLICKER : FunBlocks.LIGHT).defaultBlockState().setValue(LightPanelBlock.STYLE, style);
    }

    private void lights() {
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (p.node[a][b] == -1 && (a + b) % 2 == 0) {
            int x = a * C + 2, z = b * C + 2;
            light(x, 5, z, lamp(0, FunPlan.step(ox + x, oz + z), a * 100 + b));
        }
        for (Room q : p.rooms) {
            int cx = (q.x0 + q.x1) / 2, cz = (q.z0 + q.z1) / 2, y = q.high + 1;
            BlockState lit = FunBlocks.LIGHT.defaultBlockState();
            switch (q.kind) {
                case LONELY, SEALED, CAMP -> { if (q.kind != Kind.CAMP) light(cx, y, cz, lit.setValue(LightPanelBlock.STYLE, 1)); }
                case DARK -> light(cx, y, cz, FunBlocks.LIGHT_FLICKER.defaultBlockState().setValue(LightPanelBlock.STYLE, 1));
                case PLAY -> new FunPlay(p, q, this::block, q.step >= 4 ? 2 : q.step == 3 ? 1 : 0).build();
                default -> {
                    int style = switch (q.kind) { case BLACKLIGHT -> 3; case KITCHEN -> 2; case LONG, FOYER -> 0; default -> 1; };
                    // from the fifth step a room has one strip lit in it, or none
                    boolean one = q.step == 5 && q.kind != Kind.KITCHEN && q.kind != Kind.BLACKLIGHT;
                    for (int x = q.x0 + 3; x < q.x1 - 1; x += 5) for (int z = q.z0 + 3; z < q.z1 - 1; z += 5) if (!one) light(x, y, z, q.kind == Kind.BLACKLIGHT ? lit.setValue(LightPanelBlock.STYLE, 3) : lamp(style, q.step, x * 100 + z));
                    if (one) light(cx, y, cz, (q.roll & 3) == 0 ? FunBlocks.LIGHT_FLICKER.defaultBlockState().setValue(LightPanelBlock.STYLE, 2) : lit.setValue(LightPanelBlock.STYLE, 2));
                }
            }
        }
    }

    private void block(int x, int y, int z, BlockState s) {
        set(x, y, z, s);
        if (s.getBlock() instanceof FlickeringLightBlock) L.scheduleTick(new BlockPos(ox + x, Fun.FLOOR + y, oz + z), s.getBlock(), 20 + r.nextInt(80));
    }

    private void light(int x, int y, int z, BlockState s) {
        if (p.wall[x][z]) return;
        set(x, y, z, s);
        if (s.getBlock() instanceof FlickeringLightBlock) L.scheduleTick(new BlockPos(ox + x, Fun.FLOOR + y, oz + z), s.getBlock(), 20 + r.nextInt(80));
    }
}
