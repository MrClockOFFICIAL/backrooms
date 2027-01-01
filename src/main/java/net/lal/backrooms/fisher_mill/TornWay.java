package net.lal.backrooms.fisher_mill;

import static net.lal.backrooms.fisher_mill.TearBlocks.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeBlocks;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.pipes.PipeNet;
import net.lal.backrooms.pipes.Rooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The way into the Fisher Mill: a wall ripped open, and a gap between walls behind it that bends twice and slowly turns into the mill. Somewhere between the
 * bends you are moved to the mill's own copy of it, which is the same block for block as far as can be seen from there; and round the bend behind you it has
 * all come down. It never leads back.
 *
 * <p>Everything here is in the passage's own blocks: {@code u} east, {@code v} south, {@code ly} up from its floor. The hole is at v 0, u 0 to 2, in a wall that
 * faces north. It goes south (A), east from u 3 (B), south again from v 7 (C), and, in the mill's copy only, east through the mill's own wall (D).
 */
public final class TornWay {
    public static final net.lal.backrooms.LevelLinks.Link TORN = net.lal.backrooms.LevelLinks.way("torn_wall", "level0", "fisher_mill", "A wall torn open", "about 1 section in 14", false);
    public static final net.lal.backrooms.LevelLinks.Link PIPE_WALL = net.lal.backrooms.LevelLinks.way("pipes_torn_wall", "pipe_dreams", "fisher_mill", "A wall torn open", "about 1 stretch in 100", false);

    private TornWay() {}

    /** The room it takes where you come in: from u -1 to 12, v 0 to 10. */
    public static final int WIDE = 14, DEEP = 11;
    /** Where the mill's wall is (its x 1, and the middle of it), in the mill's copy. */
    static final int MILL_U = 15, MILL_V = 13;
    /** How far along B you're moved. The copies are the same from v 3 to v 9: all that can be seen from here. */
    static final double THERE = 6;
    /** A mill is built when somebody's this near. */
    static final int NEAR = 48;

    private static final int MILL = -1;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    // ------------------------------------------------------------------ what it's made of

    private static double unit(int u, int v, int ly, int salt) { return Maze.unit(0x7EA4L, u, v, ly, salt); }

    private static int dice(int n, int u, int v, int ly, int salt) { return (int) (unit(u, v, ly, salt) * n); }

    private static boolean open(int u, int v, boolean mill) {
        return u >= 0 && u <= 2 && v >= 1 && v <= 6 || u >= 3 && u <= 8 && (v == 5 || v == 6) || u >= 9 && u <= 11 && v >= 5 && v <= (mill ? 14 : 9) || mill && u >= 12 && u <= 14 && v >= 12 && v <= 14;
    }

    /** How far along you are, to that spot. */
    private static int along(int u, int v) { return u <= 3 && v <= 4 ? v : u <= 8 ? 6 + Math.max(0, u - 2) : u <= 12 && v < 12 ? 9 + v : 24; }

    private static int high(int u, int v) { return u >= 3 && u <= 8 ? 3 : v <= 2 || u >= 12 ? 4 : 3 + dice(2, u, v, 0, 1); }

    /** What's at a place of it where you come in from Level 0 or Pipe Dreams, or null outside it. {@code wall}: as {@link TearBlocks#WALL}. */
    public static BlockState at(int wall, int u, int v, int ly) { return at(wall, u, v, ly, false); }

    private static BlockState at(int wall, int u, int v, int ly, boolean mill) {
        if (ly < -1 || ly > 4 || u < -1 || v < 0 || u > (mill ? 14 : 12) || v > (mill ? 15 : 10)) return null;
        if (v <= 2 && wall == MILL) return u > 3 ? null : CAVE.defaultBlockState().setValue(V, dice(3, u, v, ly, 2));
        if (v == 0) {
            if (u > 3 || ly > 3) return null;
            if (ly < 0) return u >= 0 && u <= 2 ? floor(wall, u, v) : null;
            int k = part(u, ly);
            return k < 0 ? AIR : TORN_WALL.defaultBlockState().setValue(PART, k).setValue(WALL, wall).setValue(ALT, 0);
        }
        if (v == 1 && ly >= 0 && ly <= 3 && u >= -1 && u <= 3 && part(u, ly) >= 0) return TORN_WALL.defaultBlockState().setValue(PART, part(u, ly)).setValue(WALL, INNER).setValue(ALT, 1);
        if (!open(u, v, mill)) {
            boolean beside = false;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) beside |= open(u + a, v + b, mill);
            return beside ? solid(wall, u, v, ly) : null;
        }
        int h = high(u, v);
        if (ly == -1) return floor(wall, u, v);
        return ly >= h ? solid(wall, u, v, ly) : inside(wall, u, v, ly, h);
    }

    /** Which bit of a torn edge is there, or -1 in the hole. */
    private static int part(int u, int ly) { return u == -1 ? ly : u == 3 ? 7 + ly : ly == 3 ? 4 + u : -1; }

    private static BlockState solid(int wall, int u, int v, int ly) {
        int s = along(u, v);
        if (v <= 2 && wall >= 16) return Rooms.brick(u, ly, v);
        double brick = Math.clamp((s - 4) / 9., 0, 1);
        if (unit(u >> 1, v >> 1, ly >> 1, 3) * .7 + unit(u, v, ly, 4) * .3 < brick) return Rooms.brick(u, ly, v);
        return (unit(u >> 1, v >> 1, 0, 5) < .45 ? LATH : PLASTER).defaultBlockState().setValue(V, dice(3, u, v, ly, 6));
    }

    private static BlockState floor(int wall, int u, int v) {
        return (along(u, v) <= 7 + dice(4, u, v, 0, 7) && !(wall >= 16 && v <= 2) ? BackroomsMod.FISHER_MILL_PLANKS : BackroomsMod.FISHER_MILL_CONCRETE).defaultBlockState();
    }

    private static BlockState bit(int kind, Direction f) { return BIT.defaultBlockState().setValue(KIND, kind).setValue(FACING, f); }

    private static BlockState light(int n) { return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, n); }

    private static BlockState inside(int wall, int u, int v, int ly, int h) {
        int s = along(u, v);
        // the light there is, the same in every copy: more than comes in at the hole, so nothing changes when you're moved
        if (u == 1 && v == 3 && ly == 2) return light(10);
        if (u == 8 && v == 6 && ly == 2) return light(6);
        if (u == 10 && v == 9 && ly == 2) return light(5);
        if (u == 12 && v == 13 && ly == 2) return light(6);
        Direction turn = Direction.from2DDataValue(dice(4, u, v, ly, 8));
        if (u == 0 && v == 2 && ly == 0) return bit(STUD, Direction.NORTH);
        if (u == 2 && v == 4 && ly == 0) return bit(STUD, Direction.EAST);
        if (u == 2 && v == 3 && ly == 1 || u == 11 && v == 7 && ly == 2) return bit(PIPE, Direction.NORTH);
        if (u == 0 && v == 4 && ly == 0 || u == 5 && v == 5 && ly == 0) return bit(HEAP, turn);
        if (ly == h - 1 && s < 16 && unit(u, v, ly, 9) < (s < 10 ? .22 : .1)) return bit(STUD_ABOVE, turn);
        if (ly != 0) return AIR;
        double d = unit(u, v, ly, 10);
        if (s >= 10 && d < .62) return PipeBlocks.FLOUR.defaultBlockState();
        if (s < 14 && d > (s < 9 ? .3 : .72)) return bit(s < 5 ? dice(2, u, v, 0, 11) : dice(3, u, v, 0, 11), turn);
        return AIR;
    }

    /** What's come out of it onto the floor in front ({@code v} -1 to -3), or null for nothing. */
    public static BlockState front(int wall, int u, int v) {
        if (u < -2 || u > 4 || v < -3 || v > -1) return null;
        if (wall == 0 && u == 3 && v == -1) return bit(BOARD, Direction.EAST);
        double d = unit(u, v, 0, 12);
        if (d > (v == -1 ? .8 : v == -2 ? .5 : .22)) return null;
        Direction turn = Direction.from2DDataValue(dice(4, u, v, 0, 13));
        if (v == -1 && (u == -1 || u == 3)) return bit(HEAP, turn);
        return bit(wall == 0 ? dice(4, u, v, 0, 14) : wall == 18 ? BRICK_BITS : dice(2, u, v, 0, 14), turn);
    }

    // ------------------------------------------------------------------ the two ends of it

    /** Into a section of Level 0 that kept room for it. {@code o}: where u, v and ly are 0. */
    public static void level0(ServerLevel L, BlockPos o) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, wall = 0;
        for (BlockPos q : new BlockPos[]{o.offset(-1, 1, 0), o.offset(3, 1, 0), o.offset(1, 1, 0), o.offset(-1, 0, 0), o.offset(-1, 3, 0)}) {
            Block b = L.getBlockState(q).getBlock();
            int i = Math.max(BackroomsMod.WALLPAPERS.indexOf(b), Math.max(BackroomsMod.BASEBOARDS.indexOf(b), BackroomsMod.CROWNS.indexOf(b)));
            if (i >= 0) { wall = i; break; }
        }
        for (int u = -1; u <= 12; u++) for (int v = 0; v <= 10; v++) for (int ly = -1; ly <= 4; ly++) {
            BlockState s = at(wall, u, v, ly);
            if (s != null) L.setBlock(o.offset(u, ly, v), s, flags);
        }
        for (int u = -2; u <= 4; u++) for (int v = -3; v < 0; v++) {
            BlockPos q = o.offset(u, 0, v);
            BlockState s = front(wall, u, v);
            if (s != null && L.getBlockState(q).isAir() && L.getBlockState(q.below()).isFaceSturdy(L, q.below(), Direction.UP)) L.setBlock(q, s, flags);
        }
        Landmarks.add(L, "torn_wall", o);
    }

    /** The mill's copy, outside its west wall, and the way through that. */
    static void mill(FisherMillGenerator g) {
        int x0 = 1 - MILL_U, z0 = FisherMillGenerator.D / 2 - MILL_V;
        for (int u = -1; u <= 14; u++) for (int v = 0; v <= 15; v++) for (int ly = -1; ly <= 4; ly++) {
            BlockState s = at(MILL, u, v, ly, true);
            if (s != null) g.set(x0 + u, 1 + ly, z0 + v, s);
        }
        for (int k = -1; k <= 3; k++) for (int ly = 0; ly <= 3; ly++) {
            int p = part(k, ly);
            g.set(1, 1 + ly, z0 + 12 + k, p < 0 ? AIR : MILL_TORN_WALL.defaultBlockState().setValue(FACING, Direction.EAST).setValue(PART, p));
        }
        for (int u = -2; u <= 4; u++) for (int v = -3; v < 0; v++) {                                    // (turned: out of the hole is east here)
            BlockState s = front(17, u, v);
            if (s != null) g.set(1 - v, 1, z0 + 12 + u, s);
        }
    }

    /** Where the mill's copy starts, of a mill whose inner hole is there. */
    static BlockPos start(BlockPos inner) { return inner.offset(-MILL_U, 0, -MILL_V); }

    // ------------------------------------------------------------------ going in

    /** The torn wall somebody's near: where it starts, and the mill behind it (-1: not built yet). */
    private static final class Near { BlockPos at; int mill = -1, wait; }

    private static final Map<UUID, Near> NEARBY = new HashMap<>();
    /** Pipe Dreams' ones: which of the world's mills each leads to, while the game runs. */
    private static final Map<BlockPos, Integer> PIPES = new HashMap<>();
    private record Fall(ServerLevel in, BlockPos at, long when) {}
    private static final java.util.ArrayList<Fall> FALLS = new java.util.ArrayList<>();
    /** Test hook: how often somebody has been moved. */
    public static int moved;

    public static void clear() { NEARBY.clear(); PIPES.clear(); FALLS.clear(); }

    public static void init() {
        TearBlocks.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(TornWay::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> clear());
    }

    private static void tick(MinecraftServer server) {
        ServerLevel mills = FisherMillPortal.millLevel(server);
        if (mills == null) return;
        for (int k = FALLS.size() - 1; k >= 0; k--) {
            Fall f = FALLS.get(k);
            if (f.in.getGameTime() < f.when) continue;
            FALLS.remove(k);
            // the rest of it coming down, round the bend: the weight of it, what falls after, and the dust
            sound(f, "ambient.backrooms.basement.thud", 2, .7f);
            sound(f, "ambient.backrooms.lodger.debris", 2, .6f);
            sound(f, "block.backrooms.mill.flour_blast", 1, .7f);
        }
        ServerLevel L0 = net.lal.backrooms.Level0Dimension.level(server), pipes = PipeDreams.level(server);
        for (ServerLevel L : new ServerLevel[]{L0, pipes}) if (L != null) for (ServerPlayer p : List.copyOf(L.players())) tick(p, L, mills, L == pipes);
    }

    private static void sound(Fall f, String id, float loud, float pitch) {
        net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id)).ifPresent(e -> f.in.playSound(null, f.at, e, SoundSource.BLOCKS, loud, pitch));
    }

    private static void tick(ServerPlayer p, ServerLevel L, ServerLevel mills, boolean pipes) {
        Near n = NEARBY.get(p.getUUID());
        if (L.getGameTime() % 10 == 0 || n != null && n.at.distSqr(p.blockPosition()) > 4 * NEAR * NEAR) {
            BlockPos at = p.isSpectator() || p.isPassenger() ? null : pipes ? inPipes(L, p.blockPosition()) : inLevel0(L, p.blockPosition());
            if (at == null) { NEARBY.remove(p.getUUID()); return; }
            if (n == null || !n.at.equals(at)) NEARBY.put(p.getUUID(), n = new Near());
            n.at = at;
            if (n.mill < 0) n.mill = mill(L, mills, at, pipes);
        }
        if (n == null || n.mill < 0) return;
        BlockPos to = start(FisherMillPortal.Links.get(L.getServer()).inner(n.mill));
        boolean ready = Ahead.ready(mills, Ahead.Area.around(to.getX() + 10, to.getZ() + 8, 40));
        double u = p.getX() - n.at.getX(), v = p.getZ() - n.at.getZ(), y = p.getY() - n.at.getY();
        if (!ready || u < THERE || u > 12 || v < 5 || v > 10 || y < -.6 || y > 2.5) { n.wait = 0; return; }
        if (n.wait++ == 0) { ServerPlayNetworking.send(p, new PipeNet.Hold()); return; }
        if (n.wait < 4) return;                                                       // (their game keeps what it sees now on the screen until it's done)
        NEARBY.remove(p.getUUID());
        Vec3 going = p.getDeltaMovement();
        BlockPos d = to.subtract(n.at);
        net.lal.backrooms.LevelLinks.by(p, pipes ? PIPE_WALL : TORN);
        p.teleportTo(mills, p.getX() + d.getX(), p.getY() + d.getY(), p.getZ() + d.getZ(), java.util.Set.of(), p.getYRot(), p.getXRot(), false);
        p.setDeltaMovement(going);
        p.resetFallDistance();
        moved++;
        if (!pipes) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.NOCLIPPED, p, "wall");
        FALLS.add(new Fall(mills, to.offset(1, 1, 3), mills.getGameTime() + 35));
    }

    private static BlockPos inLevel0(ServerLevel L, BlockPos from) {
        BlockPos best = null;
        String dim = L.dimension().identifier().toString();
        for (Landmarks.At a : Landmarks.get(L.getServer()).all("torn_wall"))
            if (a.dimension().equals(dim) && Math.abs(a.pos().getY() - from.getY()) < 8 && a.pos().distSqr(from) < NEAR * NEAR && (best == null || a.pos().distSqr(from) < best.distSqr(from))) best = a.pos();
        return best;
    }

    private static BlockPos inPipes(ServerLevel L, BlockPos from) {
        BlockPos best = null;
        int d = Maze.depthAt(from.getY());
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            BlockPos a = Rooms.torn(Maze.of(L.getSeed(), Math.floorDiv(from.getX(), Maze.S) + i, Math.floorDiv(from.getZ(), Maze.S) + j, d));
            if (a == null || a.distSqr(from) >= NEAR * NEAR || best != null && a.distSqr(from) >= best.distSqr(from)) continue;
            if (L.isLoaded(a) && L.getBlockState(a.offset(-1, 1, 0)).is(TORN_WALL)) best = a;         // (a stretch built before there were any has a crawl hole there instead)
        }
        return best;
    }

    /** The mill a torn wall leads to: its own, from Level 0; from Pipe Dreams one of those there are. Built if need be, once its ground is loaded; -1 until then. */
    private static int mill(ServerLevel L, ServerLevel mills, BlockPos at, boolean pipes) {
        FisherMillPortal.Links links = FisherMillPortal.Links.get(L.getServer());
        int i = links.outer(L.dimension(), at);
        if (i >= 0) return i;
        if (pipes) {
            Integer was = PIPES.get(at);
            if (was != null) return was;
            List<Integer> all = links.torn();
            if (!all.isEmpty()) {
                i = all.get(Maze.dice(all.size(), L.getSeed(), at.asLong(), 110));
                PIPES.put(at, i);
                return i;
            }
        }
        if (!Ahead.ready(mills, new Ahead.Area(links.count() * FisherMillPortal.SPACING - 100, -80, links.count() * FisherMillPortal.SPACING + 90, 80))) return -1;
        return FisherMillPortal.torn(L, at, L.getRandom()) ? links.outer(L.dimension(), at) : -1;
    }

    /** Whether a level is one these are in, for the commands. */
    public static boolean in(ServerLevel L) { return L.dimension() == BackroomsDims.LEVEL0 || PipeDreams.in(L); }
}
