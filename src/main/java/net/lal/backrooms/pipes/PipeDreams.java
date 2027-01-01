package net.lal.backrooms.pipes;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Level 2, "Pipe Dreams": old maintenance tunnels without an end, six depths of them. Laid out by {@link Maze}, turned into blocks here. */
public final class PipeDreams {
    public static final String NAME = "Pipe Dreams";
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "pipe_dreams"));
    public static final int MIN_Y = 0, HIGH = 96;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState(), ROCK = PipeBlocks.CONCRETE.defaultBlockState();

    private PipeDreams() {}

    public static void init() {
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "pipe_dreams"), PipeGen.CODEC);
        PipeBlocks.init();
        PipeNet.init();
        PipeSounds.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(PipeArea::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_LEVEL_TICK.register(L -> { if (in(L)) { Dangers.tick(L); PipeLife.tick(L); PipeNet.tick(L); } });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> clear());
    }

    /** Forgets everything worked out for a world. */
    public static void clear() { Maze.clear(); PipeArea.clear(); Dangers.clear(); Rooms.clear(); PipeLife.clear(); PipeNet.clear(); }

    public static boolean in(Level l) { return l.dimension() == KEY; }

    public static ServerLevel level(MinecraftServer s) { return s.getLevel(KEY); }

    /** The block at a place; {@code p} is the plan of its stretch and depth. */
    public static BlockState at(Maze.Plan p, int x, int y, int z) {
        if (y <= MIN_Y || y >= MIN_Y + HIGH - 1) return Blocks.BEDROCK.defaultBlockState();
        int ly = y - Maze.floorY(p.d);
        BlockState w = shaft(p.down, x, y, z);
        if (w == null) w = shaft(p.up, x, y, z);
        if (w != null) return w;
        if (p.special != null && (w = Places.at(p, x, z, ly)) != null) return w;
        if (!p.rooms.isEmpty() && (w = Rooms.at(p, x, z, ly)) != null) return w;
        int c = p.at(x, z);
        if (c != 0) return ly >= 0 && ly < p.highOf(c) ? Dress.open(p, c, x, z, ly) : ly < -1 ? ROCK : Dress.flat(p, c, x, z, ly);
        c = p.wall(x, z);
        return c == 0 || ly < -1 || ly > p.highOf(c) ? ROCK : Dress.wall(p, c, x, z, ly);
    }

    private static final int[][] ROUND = {{1, 0}, {1, 1}, {1, 2}, {0, 2}, {-1, 2}, {-1, 1}, {-1, 0}, {0, 0}};

    /** A way down's shaft, or null outside it: a ladder, or stairs winding round a post. Never where a tunnel runs. */
    private static BlockState shaft(Maze.Way w, int x, int y, int z) {
        if (w == null) return null;
        int u = w.u(x), v = w.v(z), h = y - Maze.floorY(w.d() + 1), top = Maze.PITCH;                         // h: above the lower floor
        if (u == 9 || v < -2 || v > 2 || h < 0 || h > top + 2) return null;
        if (v < 0) return h < 3 || h >= top ? AIR : null;                                                        // the way in, at both ends
        if (!w.stairs()) {
            if (u != 0 || v > 1) return null;
            if (v == 0) return h < 3 || h >= top ? AIR : null;
            return h < top ? Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, w.side() > 0 ? Direction.NORTH : Direction.SOUTH) : AIR;
        }
        if (u == 0 && v == 1) return null;
        int n = 0;
        while (ROUND[n][0] != u || ROUND[n][1] != v) n++;
        if (v == 0 && u == 1 && h == top) return PipeBlocks.CONCRETE.defaultBlockState();                    // so nobody walks straight in off the tunnel
        if (n >= 6 && h == top - 1) return null;                                                                 // the floor you come out on
        for (int k = n; k < 14; k += 8) if (h == k) return Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, going(k % 8, w.side()));
        return AIR;
    }

    /** Which way the stairs climb on a step of the way round. */
    private static Direction going(int n, int side) {
        return switch (n) {
            case 0 -> Direction.EAST;
            case 1, 2 -> side > 0 ? Direction.SOUTH : Direction.NORTH;
            case 3, 4 -> Direction.WEST;
            case 5, 6 -> side > 0 ? Direction.NORTH : Direction.SOUTH;
            default -> Direction.EAST;
        };
    }

    // ------------------------------------------------------------------ coming in

    /** Somewhere to stand on the top depth, in the middle of a tunnel near the start. */
    public static BlockPos start(ServerLevel L) {
        Maze.Plan p = Maze.of(L.getSeed(), 0, 0, 0);
        Maze.Node n = p.nodes.getFirst();
        return new BlockPos(n.x, Maze.floorY(0), n.z);
    }

    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        BlockPos at = start(L);
        Ahead.when(p, L, Ahead.Area.around(at.getX(), at.getZ(), 47), () -> BackroomsDims.send(p, L, at.getX() + .5, at.getY(), at.getZ() + .5, 90));    // [links: the caller says]
        return true;
    }
}
