package net.lal.backrooms.offices;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.Strata;
import net.lal.backrooms.offices.OfficeBlocks.Carpet;
import net.lal.backrooms.offices.OfficeBlocks.Paint;
import net.lal.backrooms.offices.OfficePlan.Area;
import net.lal.backrooms.offices.OfficePlan.Kind;
import net.lal.backrooms.studio.StudioBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Turns a section's plan into blocks. Counted up from a floor's own y: the floor, a room three high (four in some), the ceiling's tiles, the plenum over them, and the slab under
 * the next floor. The stairs are a core's own, half a flight each way round a post, and come out level with the next floor's.
 */
final class OfficeRender {
    private static final int S = OfficePlan.S, P = Strata.OFFICE_PITCH, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    static final Direction[] FACES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final ServerLevel L;
    private final OfficePlan p;
    private final int ox, oz, F;
    private final Random r;
    private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

    private OfficeRender(ServerLevel L, OfficePlan p) {
        this.L = L;
        this.p = p;
        ox = p.i * S;
        oz = p.j * S;
        F = Offices.y(p.floor);
        r = new Random(OfficePlan.mix(L.getSeed(), p.floor, p.i, p.j, 0xB10C5L));
    }

    static void build(ServerLevel L, OfficePlan p) {
        new OfficeRender(L, p).all();
    }

    private void set(int x, int y, int z, BlockState s) {
        L.setBlock(m.set(ox + x, F + y, oz + z), s, FLAGS);
    }

    /** The floor of a newer area, or null: one of the carpets. */
    private BlockState ground(Area a, int x, int z) {
        if (a.rare != null) switch (a.rare) {
            case "lawn" -> { return net.lal.backrooms.home.HomeBlocks.GRASS.defaultBlockState(); }
            case "flooded" -> { return OfficeProps.WET.defaultBlockState(); }
            case "seventies" -> { return OfficeProps.CARPET_ORANGE.defaultBlockState(); }
            default -> {}
        }
        boolean along = a.w() >= a.d();
        int u = along ? x - a.x0 - 1 : z - a.z0 - 1, v = along ? z - a.z0 - 1 : x - a.x0 - 1, len = Math.max(a.w(), a.d()), deep = Math.min(a.w(), a.d());
        return switch (a.kind) {
            case CAFETERIA -> (u < 6 ? OfficeProps.QUARRY : OfficeProps.LINO).defaultBlockState();
            case NURSE -> OfficeProps.LINO.defaultBlockState();
            case GYM -> OfficeProps.RUBBER.defaultBlockState();
            case BOILER, AIR, PRINT, SUPPLY -> OfficeBlocks.SLAB.defaultBlockState();
            case LOADING -> (v == deep - 4 ? OfficeProps.HAZARD : OfficeProps.GARAGE).defaultBlockState();
            case PARKING -> u % 4 == 0 && u > 0 && u < len - 1 && (v < 6 || v >= deep - 6) ? OfficeProps.LINE.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, along ? Direction.Axis.Z : Direction.Axis.X) : OfficeProps.GARAGE.defaultBlockState();
            case ATRIUM -> OfficeProps.TERRAZZO.defaultBlockState();
            default -> null;
        };
    }

    static Carpet carpet(Area a) {
        int n = (int) (a.roll >>> 8 & 0xFF);
        return switch (a.kind) {
            case VACANT -> n < 200 ? OfficeBlocks.BLUE : OfficeBlocks.SPECKLED;
            case CUBES, FILING, GLASS, MEETING -> n < 90 ? OfficeBlocks.BLUE : n < 180 ? OfficeBlocks.SPECKLED : OfficeBlocks.CHARCOAL;
            case SERVICE, SERVER, BREAK, COPY, MAIL -> OfficeBlocks.TILES;
            case EXECUTIVE -> OfficeBlocks.BLUE;
            case ODD -> OfficeBlocks.BEIGE;
            case PILLARS, DARK -> OfficeBlocks.BLACK;
            case INTERIOR, DECAY -> OfficeBlocks.CHARCOAL;
            case CORE, PHONES, SECURITY, GALLERY, SHRINK -> OfficeBlocks.TILES;
            case BOARDROOM, AUDITORIUM -> OfficeBlocks.BLACK;
            case MOTHERS -> OfficeBlocks.BEIGE;
            default -> n < 128 ? OfficeBlocks.CHARCOAL : OfficeBlocks.SPECKLED;
        };
    }

    private static final Paint BARE = new Paint(OfficeBlocks.CONCRETE, OfficeBlocks.CONCRETE, OfficeBlocks.CONCRETE, OfficeBlocks.CONCRETE, OfficeBlocks.CONCRETE),
            SEVENTIES = new Paint(OfficeProps.WALL_STRIPES, OfficeProps.WALL_SEVENTIES, OfficeProps.WALL_STRIPES, OfficeProps.WALL_STRIPES, OfficeProps.WALL_SEVENTIES);

    static Paint paint(Area a) {
        if ("seventies".equals(a.rare)) return SEVENTIES;
        int n = (int) (a.roll >>> 16 & 0xFF);
        return switch (a.kind) {
            case ODD -> OfficeBlocks.PALE;
            case SERVICE, FILING, SUNKEN -> OfficeBlocks.CREAM;
            case BOILER, AIR, LOADING, PARKING, SUPPLY -> BARE;
            case MOTHERS -> OfficeBlocks.PALE;
            case EXECUTIVE, BOARDROOM, AUDITORIUM -> new Paint(OfficeBlocks.PANEL, OfficeBlocks.PANEL_BASE, OfficeBlocks.PANEL, OfficeBlocks.PANEL, OfficeBlocks.PANEL_BASE);
            case CUBES, DOORS, MEETING, DECAY -> n < 110 ? OfficeBlocks.CREAM : OfficeBlocks.WHITE;
            default -> OfficeBlocks.WHITE;
        };
    }

    private void all() {
        List<BlockPos> thin = new ArrayList<>();
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                Area a = p.areas.get(p.area[x][z]);
                byte c = p.cell[x][z];
                if (p.floor == 0) for (int y = -4; y < 0; y++) set(x, y, z, OfficeBlocks.CONCRETE.defaultBlockState());
                if (p.floor == Strata.OFFICE_COUNT - 1) for (int y = P; y < P + 3; y++) set(x, y, z, OfficeBlocks.CONCRETE.defaultBlockState());
                if (c == OfficePlan.STAIR) { stair(x, z); continue; }
                if (c == OfficePlan.SHAFT) {
                    for (int y = p.floor == 0 ? 1 : 0; y < P; y++) set(x, y, z, AIR);
                    if (p.floor == 0) set(x, 0, z, OfficeBlocks.CONCRETE.defaultBlockState());
                    continue;
                }
                column(x, z, a, c, thin);
            }
        lifts();
        things();
        air();
        for (BlockPos q : thin) {
            BlockState s = L.getBlockState(q);
            L.setBlock(q, Block.updateFromNeighbourShapes(s, L, q), FLAGS);
        }
        if (p.core != null) net.lal.backrooms.Landmarks.add(L, "of:core", new BlockPos(ox + p.core[0] + 3, F + 1, oz + p.core[1] + 11));
    }

    private void column(int x, int z, Area a, byte c, List<BlockPos> thin) {
        OfficeHalls.Hall h = p.hall;
        boolean in = h != null && x > h.x() && z > h.z() && x < h.x() + h.w() && z < h.z() + h.d(), rim = h != null && !in && x >= h.x() && z >= h.z() && x <= h.x() + h.w() && z <= h.z() + h.d();
        int[] o = in ? h.own(x, z) : null;
        int q0 = in ? p.floor - h.lo() : 0;
        if (c == OfficePlan.HALL) {
            for (int y = 0; y < P; y++) {
                BlockState s = OfficeHalls.block(h, o[0], o[1], q0 * P + y);
                set(x, y, z, s == null ? AIR : s);
                if (s != null && s.is(OfficeProps.BALUSTRADE)) thin.add(new BlockPos(ox + x, F + y, oz + z));
            }
            return;
        }
        floor(x, z, a, c, thin);
        if (rim) {                                                                       // its walls go all the way up, with nothing showing between the floors
            BlockState w = paint(p.areas.get(p.areas.size() - 1)).plain().defaultBlockState();
            for (int y = c == OfficePlan.WALL && p.door[x][z] == 0 ? 1 : 4; y < P; y++) if (y >= 4 || !isWindow(x, y, z)) set(x, y, z, w);
            if (c == OfficePlan.WALL) set(x, 0, z, w);
        } else if (in && OfficeHalls.over(h, q0, o[0], o[1])) for (int y = 4; y < P; y++) set(x, y, z, AIR);
    }

    private boolean isWindow(int x, int y, int z) { return !L.getBlockState(m.set(ox + x, F + y, oz + z)).isSolidRender(); }

    private void floor(int x, int z, Area a, byte c, List<BlockPos> thin) {
        int up = a.kind == Kind.SHRINK ? OfficePlan.ceiling(a, x, z) : a.tall ? 5 : 4;                                                         // the ceiling's tiles
        boolean solid = c == OfficePlan.WALL || c == OfficePlan.SOLID;
        Carpet k = carpet(a);
        BlockState ground = "no_carpet".equals(a.rare) ? OfficeBlocks.SLAB.defaultBlockState() : a.kind == Kind.SUNKEN ? OfficeProps.SUNK.defaultBlockState().setValue(OfficeProps.Sunk.DEPTH, sunk(a, x, z))
                : (a.decayed && r.nextInt(3) > 0 ? k.dirty() : k.clean()).defaultBlockState();
        BlockState newer = ground(a, x, z);
        set(x, 0, z, newer != null ? newer : ground);
        set(x, P - 1, z, OfficeBlocks.CONCRETE.defaultBlockState());
        if (solid) {
            Paint w = paint(a);
            for (int f = 0; f < 4 && w != SEVENTIES; f++) {                              // (a wall two areas share: the seventies win it)
                int u = x + FACES[f].getStepX(), v = z + FACES[f].getStepZ();
                if (p.in(u, v) && p.cell[u][v] != OfficePlan.WALL && "seventies".equals(p.areas.get(p.area[u][v]).rare)) w = SEVENTIES;
            }
            int look = p.window(x, z);
            Direction out = look < 0 ? null : FACES[look];
            for (int y = 1; y < P - 1; y++) {
                BlockState s;
                if (out != null && (y == 2 || y == 3) && "window".equals(a.rare)) s = OfficeProps.VIEW.defaultBlockState().setValue(OfficeProps.View.FACING, out).setValue(OfficeProps.View.HIGH, y == 3).setValue(OfficeProps.View.VARIANT, view(a, x, z, out));
                else if (out != null && (y == 2 || y == 3)) s = (a.decayed || a.kind == Kind.PILLARS ? OfficeBlocks.WINDOW_FROST : OfficeBlocks.WINDOW).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, out).setValue(OfficeBlocks.Window.SILL, y == 2);
                else if (y == 1) s = (a.decayed && r.nextInt(2) == 0 ? w.dirtyBase() : w.base()).defaultBlockState();
                else s = (a.decayed && r.nextInt(3) == 0 ? r.nextInt(3) == 0 ? w.stained() : w.peeling() : w.plain()).defaultBlockState();
                set(x, y, z, s);
            }
            if (p.door[x][z] > 0) hang(x, z);
            return;
        }
        for (int y = 1; y < P - 1; y++) set(x, y, z, AIR);
        for (int[] h : p.under) if (x >= h[0] && x <= h[0] + 1 && z >= h[1] && z <= h[1] + 1) {                         // the floor above has come down here
            set(x, up, z, AIR);
            set(x, P - 1, z, AIR);
            return;
        }
        if (c == OfficePlan.HOLE) { set(x, 0, z, AIR); return; }
        // two lights in a row make one: every eight blocks along and six across, on the world's own grid so they run on through the sections
        int wx = ox + x, wz = oz + z;
        boolean light = Math.floorMod(wz, 6) == 3 && Math.floorMod(wx, 8) >= 2 && Math.floorMod(wx, 8) <= 3;
        BlockState top = null;
        if (light) {
            Random q = new Random(OfficePlan.mix(L.getSeed(), p.floor, Math.floorDiv(wx, 8), wz, 0x116117L));             // (both halves alike)
            double on = a.kind == Kind.CORE ? a.dark ? .6 : 1 : a.dark ? .13 : a.decayed ? .7 : .97;
            boolean lit = q.nextDouble() < on, flicker = lit && q.nextInt(a.decayed ? 7 : 60) == 0;
            int style = q.nextInt(a.decayed ? 6 : 40) == 0 ? 3 : a.kind == Kind.SERVICE || a.kind == Kind.ODD ? 0 : a.kind == Kind.CUBES || a.kind == Kind.FILING ? 1 : (int) (a.roll >>> 24 & 0xFF) % 3;
            top = flicker ? OfficeBlocks.TROFFER_FLICKER.defaultBlockState().setValue(LightPanelBlock.STYLE, style)
                    : OfficeBlocks.TROFFER.defaultBlockState().setValue(LightPanelBlock.STYLE, style).setValue(LightPanelBlock.LIT, lit).setValue(LightPanelBlock.SWITCHED_OFF, !lit);
        } else if (a.decayed && r.nextInt(100) < 5) top = AIR;                           // a tile gone, and the dark over it
        if (top == null) top = (r.nextInt(a.decayed ? 6 : 220) == 0 ? OfficeBlocks.CEILING_STAINED : OfficeBlocks.CEILING).defaultBlockState();
        set(x, up, z, top);
        switch (c) {
            case OfficePlan.PILLAR -> {
                Paint w = a.kind == Kind.LOADING || a.kind == Kind.PARKING ? BARE : paint(a);
                if ((a.roll >>> 50 & 3) == 0 && x > 0 && z > 0 && x < OfficePlan.S - 1 && z < OfficePlan.S - 1 && p.cell[x - 1][z] != OfficePlan.PILLAR && p.cell[x + 1][z] != OfficePlan.PILLAR && p.cell[x][z - 1] != OfficePlan.PILLAR && p.cell[x][z + 1] != OfficePlan.PILLAR) {
                    for (int y = 1; y < up; y++) set(x, y, z, OfficeBlocks.PILLAR_ROUND.defaultBlockState());
                    return;
                }
                for (int y = 1; y < P - 1; y++) set(x, y, z, (y == 1 ? w.base() : w.plain()).defaultBlockState());
            }
            case OfficePlan.GLASS -> {
                if (a.kind == Kind.SUPPLY) {                                             // the cage
                    for (int y = 1; y < up; y++) { set(x, y, z, net.lal.backrooms.studio.StudioProps.MESH.defaultBlockState()); thin.add(new BlockPos(ox + x, F + y, oz + z)); }
                    return;
                }
                if (a.kind == Kind.CAFETERIA) {                                          // where the food came over, with its shutter up
                    Direction f = a.w() >= a.d() ? Direction.EAST : Direction.SOUTH;
                    set(x, 1, z, OfficeProps.state((x + z) % 3 == 0 ? "serving" : "serving_glass", f, 0));
                    if ((x + z) % 3 != 0) set(x, 2, z, OfficeProps.state("serving_glass", f, 1));
                    for (int y = 4; y < up; y++) set(x, y, z, paint(a).plain().defaultBlockState());
                    return;
                }
                set(x, 1, z, paint(a).base().defaultBlockState());
                for (int y = 2; y < up; y++) set(x, y, z, StudioBlocks.GLASS_CONTROL.defaultBlockState());
            }
            case OfficePlan.LOW, OfficePlan.HIGH -> {
                boolean cream = a.decayed || (a.roll >>> 40 & 3) == 0;
                set(x, 1, z, (cream ? OfficeProps.PARTITION_CREAM : OfficeProps.PARTITION).defaultBlockState());
                thin.add(new BlockPos(ox + x, F + 1, oz + z));
                set(x, 2, z, (c == OfficePlan.HIGH ? cream ? OfficeProps.PARTITION_CREAM : OfficeProps.PARTITION : cream ? OfficeProps.PARTITION_CREAM_TOP : OfficeProps.PARTITION_TOP).defaultBlockState());
                thin.add(new BlockPos(ox + x, F + 2, oz + z));
            }
            case OfficePlan.FILES -> {
                Direction f = p.area[x][Math.max(1, z - 1)] == p.area[x][z] && p.cell[x][Math.max(1, z - 1)] == OfficePlan.FREE ? Direction.NORTH : p.cell[Math.max(1, x - 1)][z] == OfficePlan.FREE ? Direction.WEST : Direction.SOUTH;
                set(x, 1, z, OfficeProps.state("files_" + "abcd".charAt(r.nextInt(20) == 0 ? 3 : r.nextInt(3)), f, 0));
                set(x, 2, z, L.getBlockState(m.set(ox + x, F + 1, oz + z)).setValue(net.lal.backrooms.studio.StudioProps.Big.PART, 1));
            }
            default -> {}
        }
        if (p.door[x][z] > 0) hang(x, z);
    }

    /** Which strip of the view across the way a pane shows: the view goes on from pane to pane, and the lit window is in the middle ones. */
    private static int view(Area a, int x, int z, Direction out) {
        boolean ew = out.getAxis() == Direction.Axis.Z;                                    // the wall runs west to east
        int t = ew ? x : z, mid = ew ? (a.x0 + a.x1) / 2 : (a.z0 + a.z1) / 2;
        int d = (out == Direction.NORTH || out == Direction.EAST) ? mid - t : t - mid;      // (seen from inside, left to right)
        return Math.floorMod(d + 4, 8);
    }

    /** How far the carpet of the sunken room has gone down in a cell: three or four soft hollows in it, deepest in the middle. */
    static int sunk(Area a, int x, int z) {
        double d = 0;
        java.util.Random q = new java.util.Random(a.roll ^ 0x50F7);
        for (int n = 0; n < 4; n++) {
            double cx = a.x0 + 3 + q.nextDouble() * (a.w() - 4), cz = a.z0 + 3 + q.nextDouble() * (a.d() - 4), w = 3.6 + q.nextDouble() * 2.6;
            double t = Math.hypot(x - cx, z - cz) / w;
            if (t < 1) d = Math.max(d, .5 + .5 * Math.cos(Math.PI * t));
        }
        if (x <= a.x0 + 1 || z <= a.z0 + 1 || x >= a.x1 - 1 || z >= a.z1 - 1) return 0;
        return (int) Math.round(d * 7);
    }

    /** A front door off a house, white, lit from behind, with a mat in front of it. */
    private void glowing(int x, int z) {
        for (int[] g : p.glowing) if (g[0] == x && g[1] == z) {
            Direction out = net.lal.backrooms.home.HomeRooms.FACES[g[2]];
            BlockState s = net.lal.backrooms.home.HomeBlocks.DOOR_GLOW.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, out.getOpposite());
            set(x, 1, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
            set(x, 2, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            for (int y = 3; y < P - 1; y++) set(x, y, z, paint(p.areas.get(p.area[x][z])).plain().defaultBlockState());
            set(x + out.getStepX(), 1, z + out.getStepZ(), net.lal.backrooms.home.HomeProps.state("doormat", out, 0));
            net.lal.backrooms.Landmarks.add(L, "of:liminal_home_door", new BlockPos(ox + x + out.getStepX(), F + 1, oz + z + out.getStepZ()));
        }
    }

    /** A door in a doorway (or in a wall, one that doesn't open), with wall over it. */
    private void hang(int x, int z) {
        int d = p.door[x][z], kind = d % 10;
        if (kind == 9) { glowing(x, z); return; }
        boolean shut = d / 10 == 1, open = d / 10 == 2;
        Area a = p.areas.get(p.area[x][z]);
        boolean along = p.cell[x][Math.max(0, z - 1)] == OfficePlan.FREE || p.cell[x][Math.min(S - 1, z + 1)] == OfficePlan.FREE || p.cell[x][Math.max(0, z - 1)] == OfficePlan.STAIR;   // the way through runs north to south
        Block b = switch (kind) { case 1 -> shut ? OfficeProps.SHUT_WOOD : OfficeProps.DOOR_WOOD; case 2 -> shut ? OfficeProps.SHUT_RED : OfficeProps.DOOR_RED; case 3 -> shut ? OfficeProps.SHUT_GLASS : OfficeProps.DOOR_GLASS; default -> shut ? OfficeProps.SHUT_FIRE : OfficeProps.DOOR_FIRE; };
        BlockState s = b.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, along ? r.nextBoolean() ? Direction.NORTH : Direction.SOUTH : r.nextBoolean() ? Direction.EAST : Direction.WEST)
                .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, open).setValue(net.minecraft.world.level.block.DoorBlock.HINGE, r.nextBoolean() ? net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT : net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT);
        set(x, 1, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        set(x, 2, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        for (int y = 3; y < P - 1; y++) set(x, y, z, paint(a).plain().defaultBlockState());
    }

    /** The lift doors in the lobby's wall, the buttons by them, the ladder in a shaft that's jammed; and on the top floor, rarely, the door out. */
    private void lifts() {
        for (int[] h : p.holes) {
            Strata.Chutes.get(L).add(ox + h[0], oz + h[1], 1);
            net.lal.backrooms.Landmarks.add(L, "of:hole", new BlockPos(ox + h[0] - 1, F + 1, oz + h[1]));
        }
        if (p.core == null) return;
        int cx = p.core[0], cz = p.core[1];
        for (int n = 0; n < 3; n++) {
            int x = cx + 8 + 4 * n, kind = OfficePlan.shaft(L.getSeed(), p.i, p.j, n);
            boolean ajar = kind == OfficePlan.JAMMED && OfficePlan.ajar(L.getSeed(), p.i, p.j, n, p.floor);
            for (int a = -1; a <= 1; a++) for (int q = 0; q < 2; q++) set(x + a, 1 + q, cz + 4, OfficeProps.liftDoor(a, q == 1).setValue(OfficeProps.LiftDoor.OPEN, ajar && a == 0));
            set(x, 3, cz + 5, OfficeProps.state(kind == OfficePlan.MOVES ? "indicator" : "indicator_dead", Direction.SOUTH, 0));
            if (n < 2) set(x + 2, 2, cz + 5, OfficeProps.state("call", Direction.SOUTH, 0));
            if (kind == OfficePlan.JAMMED) for (int y = p.floor == 0 ? 1 : 0; y < (p.floor == Strata.OFFICE_COUNT - 1 ? 3 : P); y++) set(x, y, cz + 3, net.lal.backrooms.studio.StudioRender.LADDER.setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
        }
        if (p.floor == Strata.OFFICE_COUNT - 1 && OfficePlan.roofDoor(L.getSeed(), p.i, p.j)) {
            for (int q = 0; q < 2; q++) set(cx + 2, 1 + q, cz, OfficeProps.DOOR_ROOF.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.NORTH)
                    .setValue(net.minecraft.world.level.block.DoorBlock.HALF, q == 0 ? net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER : net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            net.lal.backrooms.Landmarks.add(L, "of:roof_door", new BlockPos(ox + cx + 2, F + 1, oz + cz + 1));
        }
    }

    private void things() {
        List<OfficePlan.Thing> switches = new java.util.ArrayList<>();
        for (OfficePlan.Thing t : p.things) {
            Direction f = FACES[t.f()];
            if (t.name().equals("light_switch") || t.name().equals("outlet") || t.name().equals("ladder")) { switches.add(t); continue; }
            var parts = OfficeHalls.spec(t.name()).parts();
            int y = t.y() >= 90 ? (p.areas.get(p.area[t.x()][t.z()]).tall ? 4 : 3) : t.y();          // 90: hung from the ceiling
            for (int k = 0; k < parts.size(); k++) {
                BlockPos o = net.lal.backrooms.studio.StudioProps.offset(parts.get(k), f);
                set(t.x() + o.getX(), y + o.getY(), t.z() + o.getZ(), OfficeHalls.prop(t.name(), t.f(), k));
            }
        }
        for (OfficePlan.Thing t : switches) {
            BlockPos q = new BlockPos(ox + t.x(), F + t.y(), oz + t.z());
            if (t.name().equals("ladder")) {                                                  // up through a tile that's been taken out, to the pipes
                for (int y = 1; y < P - 1; y++) set(t.x(), y, t.z(), net.lal.backrooms.studio.StudioRender.LADDER.setValue(net.minecraft.world.level.block.LadderBlock.FACING, FACES[t.f()]));
                continue;
            }
            if (t.name().equals("outlet")) {
                if (L.getBlockState(q).isAir()) set(t.x(), t.y(), t.z(), net.lal.backrooms.BackroomsMod.WALL_OUTLET.defaultBlockState().setValue(net.lal.backrooms.WallFixtureBlock.FACING, FACES[t.f()]));
                continue;
            }
            if (L.getBlockState(q).isAir()) set(t.x(), t.y(), t.z(), net.lal.backrooms.BackroomsMod.LIGHT_SWITCH.defaultBlockState().setValue(net.lal.backrooms.LightSwitchBlock.FACING, FACES[t.f()]));
        }
    }

    /** The light of the floor: bright where it's lit and dim where it isn't, as biomes, in cells of four blocks. */
    private void air() {
        var reg = L.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        var bright = reg.get(key("offices"));
        var dim = reg.get(key("offices_dark"));
        if (bright.isEmpty() || dim.isEmpty()) return;
        int lo = p.floor == 0 ? Strata.OFFICES_FROM : F - 1, hi = p.floor == Strata.OFFICE_COUNT - 1 ? 384 : F + P - 1;
        var done = new ArrayList<net.minecraft.world.level.chunk.ChunkAccess>();
        for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) {
            var ch = L.getChunk(p.i * 4 + a, p.j * 4 + b);
            net.minecraft.world.level.biome.BiomeResolver air = (qx, qy, qz) -> {   // (these count in fours of blocks)
                int x = qx << 2, y = qy << 2, z = qz << 2;
                if (y + 2 < lo || y + 2 >= hi) return ch.getNoiseBiome(qx, qy, qz);
                Area q = p.areas.get(p.area[Math.floorMod(x + 2, S)][Math.floorMod(z + 2, S)]);
                return q.dark ? dim.get() : bright.get();
            };
            for (int sy = lo >> 4; sy <= hi - 1 >> 4; sy++) ch.getSection(ch.getSectionIndexFromSectionY(sy)).fillBiomesFromNoise(air, ch.getPos().getMinBlockX() >> 2, sy << 2, ch.getPos().getMinBlockZ() >> 2);
            ch.markUnsaved();
            done.add(ch);
        }
        L.getChunkSource().chunkMap.resendBiomesForChunks(done);
    }

    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> key(String n) {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n));
    }

    /**
     * A stairwell's cell. Counted inside it, u 0..4 across (from the core's outer wall) and v 0..7 from the back: up from v = 4 to 2 on the outer side, a landing across the back three
     * up, then v = 2 to 5 on the inner side, and out on the next floor's landing at v = 6, 7. A post of wall between the two.
     */
    private void stair(int x, int z) {
        int cx = x - p.core[0], v = z - p.core[1] - 1, u = cx < 6 ? cx - 1 : 23 - cx;
        boolean first = p.floor == 0, last = p.floor == Strata.OFFICE_COUNT - 1;
        BlockState c = OfficeBlocks.CONCRETE.defaultBlockState();
        boolean out = u <= 1, in = u >= 3, post = u == 2 && v >= 2 && v <= 5;
        // the floor: whole at the bottom, and open over the flight that comes up through it
        BlockState f = c;
        if (!first) {
            if (in && v == 5) f = step(Direction.SOUTH);
            else if (in && v >= 2 && v < 5) f = AIR;
            else if (v < 2 && !last) f = AIR;
        }
        set(x, 0, z, f);
        for (int y = 1; y < P; y++) set(x, y, z, post && (!last || y == 1) ? c : AIR);
        if (last) {
            set(x, P - 1, z, c);
            if (v < 2 && u == 2) set(x, 4, z, lamp());
            return;
        }
        if (out && v >= 2 && v <= 4) {
            int h = 5 - v;
            for (int y = 1; y < h; y++) set(x, y, z, c);
            set(x, h, z, step(Direction.NORTH));
        } else if (v < 2) set(x, 3, z, c);
        else if (in && v <= 5) {
            int h = v + 2;
            if (h < P) set(x, h, z, step(Direction.SOUTH));                              // (the last is level with the next floor, and is that floor's own; put here too, for whichever is first)
            else set(x, P, z, step(Direction.SOUTH));
        }
        if (post && v == 4) set(x, 3, z, lamp());
    }

    private static BlockState step(Direction d) {
        return BackroomsMod.FISHER_MILL_CONCRETE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d);
    }

    private static BlockState lamp() {
        return StudioBlocks.LIGHT.defaultBlockState();
    }
}
