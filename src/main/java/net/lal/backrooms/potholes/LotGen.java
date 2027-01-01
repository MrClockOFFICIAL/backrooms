package net.lal.backrooms.potholes;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.mojang.serialization.MapCodec;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.potholes.plan.LMat;
import net.lal.backrooms.potholes.plan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Writes the Potholes down, a chunk at a time, as {@link Lot} works them out, and what's inside the hollow obelisks ({@link ObeliskRooms}). */
public final class LotGen extends ChunkGenerator {
    public static final MapCodec<LotGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(LotGen::new, g -> g.biomeSource);
    private static final Direction[] D = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static volatile Lot lot;
    private static volatile BlockState[] states;

    public LotGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    public static Lot of(long seed) {
        Lot l = lot;
        if (l == null || l.seed != seed) lot = l = new Lot(seed);
        return l;
    }

    public static void forget() { lot = null; ObeliskRooms.forget(); }

    public static BlockState state(int code) {
        BlockState[] s = states;
        if (s == null) {
            s = new BlockState[LMat.ALL.length << 8];
            for (LMat m : LMat.ALL) for (int d = 0; d < 256; d++) s[m.ordinal() << 8 | d] = make(m, d);
            states = s;
        }
        return s[code];
    }

    private static BlockState make(LMat m, int d) {
        Block b = switch (m) {
            case AIR -> Blocks.AIR;
            case EARTH -> LotBlocks.EARTH;
            case ASPHALT -> BackroomsMod.POTHOLES_ASPHALT;
            case CRACKED -> BackroomsMod.POTHOLES_ASPHALT_CRACKED;
            case GATOR -> BackroomsMod.POTHOLES_ASPHALT_GATOR;
            case PATCHED -> BackroomsMod.POTHOLES_ASPHALT_PATCHED;
            case WORN -> BackroomsMod.POTHOLES_ASPHALT_WORN;
            case LINE -> BackroomsMod.POTHOLES_ASPHALT_LINE;
            case SLAB -> BackroomsMod.POTHOLES_CONCRETE;
            case SLAB_CRACKED -> BackroomsMod.POTHOLES_CONCRETE_CRACKED;
            case SLAB_STAINED -> BackroomsMod.POTHOLES_CONCRETE_STAINED;
            case GRAVEL -> BackroomsMod.POTHOLES_GRAVEL;
            case SUBBASE -> BackroomsMod.POTHOLES_SUBBASE;
            case RUBBLE -> BackroomsMod.POTHOLES_RUBBLE;
            case PILLAR -> BackroomsMod.POTHOLES_PILLAR;
            case ROOF -> BackroomsMod.POTHOLES_ROOF;
            case OBELISK -> BackroomsMod.POTHOLES_OBELISK;
            case LAMP -> BackroomsMod.POTHOLES_LAMP;
            case WATER -> Blocks.WATER;
            case WET_ROAD -> LotBlocks.WET_ROAD;
            case DRAIN_WALL -> LotBlocks.DRAIN_WALL;
            case DRAIN_FLOOR -> LotBlocks.DRAIN_FLOOR;
            case CAVE -> LotBlocks.CAVE;
            case OLD_ROAD -> LotBlocks.OLD_ROAD;
            case OLD_LINE -> LotBlocks.OLD_LINE;
            case OLD_WALL -> LotBlocks.OLD_PAVEMENT;
            case LADDER -> BackroomsMod.POTHOLES_LADDER;
            case COVER -> LotBlocks.COVER;
            case WAY_OUT -> BackroomsMod.POTHOLES_MANHOLE;
            case POST -> LotBlocks.POST;
            case POST_LAMP -> LotBlocks.POST_LAMP;
            case OLD_POST -> LotBlocks.OLD_POST;
            case OLD_LAMP -> LotBlocks.OLD_LAMP;
            case GLOW -> Blocks.LIGHT;
            case BRICK -> LotBlocks.BRICK;
            case BOARD -> LotBlocks.BOARD;
            case THING -> Blocks.AIR;
            case SHAFT -> net.lal.backrooms.collective.CollectiveBlocks.SHAFT;
            case SHAFT_WALL -> net.lal.backrooms.collective.CollectiveBlocks.CONCRETE_BOARD;
            case SHAFT_BULB -> net.lal.backrooms.collective.CollectiveBlocks.BULB;
        };
        BlockState s = b.defaultBlockState();
        return switch (m) {
            case WET_ROAD -> s.setValue(BlockStateProperties.WATERLOGGED, true);
            case LADDER -> s.setValue(HorizontalDirectionalBlock.FACING, D[d & 3]);
            case POST, OLD_POST -> s.setValue(LotBlocks.FOOT, (d & 1) != 0);
            case POST_LAMP -> s.setValue(HorizontalDirectionalBlock.FACING, D[d & 3]).setValue(LotBlocks.LIT, (d & 4) == 0);
            case GLOW -> s.setValue(LightBlock.LEVEL, d & 15);
            default -> s;
        };
    }

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(long seed, int cx, int cz) {
        int x0 = cx * 16, z0 = cz * 16;
        Lot.Piece p = of(seed).piece(x0, z0, 16, 16);
        Map<Long, BlockState> more = more(of(seed), p, x0, z0);
        return (x, y, z) -> {
            if (y < 0 || y >= Lot.H) return state(0);
            BlockState m = more.get(BlockPos.asLong(x0 + x, y, z0 + z));
            return m != null ? m : state(p.get(x0 + x, y, z0 + z));
        };
    }

    /** What the numbers don't say: the rooms in the obelisks, and the things that fell in. */
    private static Map<Long, BlockState> more(Lot L, Lot.Piece p, int x0, int z0) {
        Map<Long, BlockState> more = ObeliskRooms.in(L, x0, z0);
        for (Lot.Thing t : L.things(x0, z0, x0 + 15, z0 + 15)) for (int[] q : Lot.cells(t)) {
            if (!p.has(q[0], q[1], q[2]) || q[0] < x0 || q[0] > x0 + 15 || q[2] < z0 || q[2] > z0 + 15 || LMat.of(p.get(q[0], q[1], q[2])) != LMat.THING) continue;
            BlockState is = piece(t, q[3]);
            if (is != null) more.put(BlockPos.asLong(q[0], q[1], q[2]), is);
        }
        return more;
    }

    /** One block of a thing, or null if none of it is there. */
    public static BlockState piece(Lot.Thing t, int part) {
        Direction f = D[t.dir()];
        return switch (t.what()) {
            case WRECK -> LotBlocks.WRECKS.get(t.pose() >> 2).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, f).setValue(LotBlocks.Wreck.PART, part).setValue(LotBlocks.Wreck.POSE, LotBlocks.Wreck.Pose.values()[t.pose() & 3]);
            case POST -> LotBlocks.POST_DOWN.defaultBlockState().setValue(LotBlocks.Down.FACING, f).setValue(LotBlocks.Down.PIECE, part == 0 ? t.pose() == 1 ? 2 : 3 : part == 7 ? 1 : 0);
            default -> { LotBlocks.Big b = LotBlocks.THINGS.get(t.what()); yield b.has(part) ? b.of(f, part) : null; }
        };
    }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> seen) {
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(), low = c.getMinY();
        Lot L = of(region.getSeed());
        Lot.Piece p = L.piece(x0, z0, 16, 16);
        Map<Long, BlockState> more = more(L, p, x0, z0);
        for (int s = 0; s < c.getSections().length; s++) {
            int y0 = low + s * 16;
            if (y0 < 0 || y0 >= Lot.H) continue;
            LevelChunkSection q = c.getSections()[s];
            q.acquire();
            try {
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 16; y++) {
                    int code = p.get(x0 + x, y0 + y, z0 + z);
                    if (code != 0) q.setBlockState(x, y, z, state(code), false);
                }
                more.forEach((at, state) -> {
                    int y = BlockPos.getY(at) - y0;
                    if (y >= 0 && y < 16) q.setBlockState(BlockPos.getX(at) & 15, y, BlockPos.getZ(at) & 15, state, false);
                });
            } finally {
                q.release();
            }
        }
        Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(c);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return Lot.H; }

    @Override
    public int getSeaLevel() { return 0; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) { return Lot.ROAD + 1; }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] s = new BlockState[Lot.H];
        java.util.Arrays.fill(s, Blocks.AIR.defaultBlockState());
        java.util.Arrays.fill(s, 0, Lot.ROAD + 1, LotBlocks.EARTH.defaultBlockState());
        return new NoiseColumn(0, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
