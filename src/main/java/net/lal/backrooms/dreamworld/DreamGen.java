package net.lal.backrooms.dreamworld;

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

/** The Dreamworld, straight out of the ground: a chunk at a time, off the server's own thread, as far as you can see. */
public final class DreamGen extends ChunkGenerator {
    public static final MapCodec<DreamGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(DreamGen::new, g -> g.biomeSource);
    private static final ThreadLocal<DreamCanvas> CANVAS = ThreadLocal.withInitial(DreamCanvas::new);

    public DreamGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> set) {
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ();
        DreamCanvas d = draw(region.getSeed(), x0, z0);
        for (int s = 0; s < c.getSections().length; s++) {
            LevelChunkSection q = c.getSections()[s];
            q.acquire();
            try {
                d.into(q, s * 16);
            } finally {
                q.release();
            }
        }
        Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(c);
    }

    private static DreamCanvas draw(long seed, int x0, int z0) {
        DreamCanvas d = CANVAS.get();
        d.chunk(x0, z0);
        if (DreamLayout.pocket(x0 + 8)) DreamIndoors.draw(d);
        else DreamOutdoors.draw(d);
        paper(d, x0, z0, seed);
        d.connect();
        return d;
    }

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(long seed, int cx, int cz) {
        int x0 = cx * 16, z0 = cz * 16;
        DreamCanvas d = draw(seed, x0, z0);
        return (x, y, z) -> d.get(x0 + x, y, z0 + z);
    }

    /** A sheet of paper, now and then, on the first firm ground its spot has. [DEFAULT] odds. */
    private static void paper(DreamCanvas d, int x0, int z0, long seed) {
        if (DreamLayout.unit(x0, z0, seed ^ 111) * Math.max(1, DreamConfig.get().paperOdds) >= 1) return;
        int x = x0 + (int) (DreamLayout.unit(x0, z0, 112) * 16), z = z0 + (int) (DreamLayout.unit(x0, z0, 113) * 16);
        int from = DreamLayout.pocket(x) ? switch (DreamLayout.pocketArea(x)) {
            case DreamLayout.SKY, DreamLayout.SKYHALL -> DreamLayout.SKY_FLOOR;
            case DreamLayout.FLOAT -> DreamPockets.ISLAND;
            case DreamLayout.MOON -> DreamPockets.GARDEN;
            default -> DreamLayout.GROUND;
        } : DreamLayout.ground(x, z);
        if (from < 10) return;
        BlockState up = d.get(x, from + 1, z);
        if ((up.isAir() || up.getBlock() instanceof DreamPlant) && d.get(x, from, z).isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                && d.get(x, from, z).getBlock() != DreamBlocks.CLOUD) d.put(x, from + 1, z, DreamBlocks.PAPER);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return DreamCanvas.HIGH; }

    @Override
    public int getSeaLevel() { return 0; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) {
        return DreamLayout.pocket(x) ? DreamLayout.GROUND + 1 : Math.max(0, DreamLayout.ground(x, z)) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] s = new BlockState[DreamCanvas.HIGH];
        java.util.Arrays.fill(s, Blocks.AIR.defaultBlockState());
        java.util.Arrays.fill(s, 0, getBaseHeight(x, z, null, h, r), DreamBlocks.STONE.defaultBlockState());
        return new NoiseColumn(0, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
