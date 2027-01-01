package net.lal.backrooms.pipes;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Pipe Dreams, straight out of the ground: a chunk at a time, off the server's own thread. */
public final class PipeGen extends ChunkGenerator {
    public static final MapCodec<PipeGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(PipeGen::new, g -> g.biomeSource);

    public PipeGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> set) {
        long seed = region.getSeed();
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ();
        for (int s = 0; s < c.getSections().length; s++) {
            LevelChunkSection q = c.getSections()[s];
            q.acquire();
            try {
                for (int y = 0; y < 16; y++) {
                    int Y = PipeDreams.MIN_Y + s * 16 + y;
                    Maze.Plan p = Maze.at(seed, x0, z0, Maze.depthAt(Y));
                    for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        BlockState b = PipeDreams.at(p, x0 + x, Y, z0 + z);
                        if (!b.isAir()) q.setBlockState(x, y, z, b, false);
                    }
                }
            } finally {
                q.release();
            }
        }
        Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(c);
    }

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(long seed, int cx, int cz) {
        int x0 = cx * 16, z0 = cz * 16;
        Maze.Plan[] p = new Maze.Plan[Maze.DEPTHS];
        return (x, y, z) -> { int d = Maze.depthAt(y); if (p[d] == null) p[d] = Maze.at(seed, x0, z0, d); return PipeDreams.at(p[d], x0 + x, y, z0 + z); };
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return PipeDreams.HIGH; }

    @Override
    public int getSeaLevel() { return PipeDreams.MIN_Y; }

    @Override
    public int getMinY() { return PipeDreams.MIN_Y; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) { return PipeDreams.MIN_Y + PipeDreams.HIGH; }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] s = new BlockState[PipeDreams.HIGH];
        java.util.Arrays.fill(s, Blocks.STONE.defaultBlockState());
        return new NoiseColumn(PipeDreams.MIN_Y, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
