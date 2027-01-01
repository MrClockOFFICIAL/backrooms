package net.lal.backrooms.lattice;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.mojang.serialization.MapCodec;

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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** The Lattice, a chunk at a time: {@link LatticePlan}'s beams, with a {@link Wreck} or the {@link Lair} in place of them where there is one, and plates and papers on top. */
public final class LatticeGen extends ChunkGenerator {
    public static final MapCodec<LatticeGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(LatticeGen::new, g -> g.biomeSource);
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** The blocks of LatticePlan's numbers. */
    private static final class Of {
        static final BlockState[] BLOCK = new BlockState[LatticePlan.STAIR + 12];
        static {
            var b = new net.minecraft.world.level.block.Block[]{Blocks.AIR, LatticeBlocks.BLACK, LatticeBlocks.WHITE, LatticeBlocks.GRAY, LatticeBlocks.WHITE_SHADE, LatticeBlocks.GRAY_SHADE, LatticeBlocks.SLAT};
            for (int i = 0; i < b.length; i++) BLOCK[i] = b[i].defaultBlockState();
            var s = new net.minecraft.world.level.block.Block[]{LatticeBlocks.WHITE_STAIRS, LatticeBlocks.GRAY_STAIRS, LatticeBlocks.BLACK_STAIRS};
            var d = new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
            for (int i = 0; i < 12; i++) BLOCK[LatticePlan.STAIR + i] = s[i / 4].defaultBlockState().setValue(StairBlock.FACING, d[i % 4]);
        }
    }

    public LatticeGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> set) {
        int cx = c.getPos().x(), cz = c.getPos().z();
        BlockState[] d = states(region.getSeed(), cx, cz);
        for (int s = 0; s < c.getSections().length; s++) {
            LevelChunkSection q = c.getSections()[s];
            q.acquire();
            try {
                for (int i = 0, k = s * 4096; i < 4096; i++) if (d[k + i] != AIR) q.setBlockState(i & 15, i >> 8, i >> 4 & 15, d[k + i], false);
            } finally {
                q.release();
            }
        }
        Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(c);
    }

    /** One column's blocks: x + 16 z + 256 (y - the bottom). */
    static BlockState[] states(long seed, int cx, int cz) {
        byte[] p = LatticePlan.column(cx, cz);
        BlockState[] d = new BlockState[p.length];
        for (int i = 0; i < p.length; i++) d[i] = Of.BLOCK[p[i]];
        int x0 = cx * 16, z0 = cz * 16;
        Wreck.Spot w = Wreck.nearest(seed, x0 + 8, z0 + 8);
        if (Math.abs(w.x() - x0 - 8) < 8 + Wreck.R + 1 && Math.abs(w.z() - z0 - 8) < 8 + Wreck.R + 1)
            for (int y = -3; y <= Wreck.UP; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState s = Wreck.state(w, x0 + x - w.x(), y, z0 + z - w.z());
                if (s != null) d[x + 16 * z + 256 * (w.y() + y - Lattice.MIN_Y)] = s;
            }
        int[] o = OosnaDen.origin(seed);
        if (x0 + 15 >= o[0] - Lair.M && x0 < o[0] + Lair.W + Lair.M && z0 + 15 >= o[2] - Lair.M && z0 < o[2] + Lair.W + Lair.M) {
            for (int y = -Lair.M; y < Lair.H + Lair.M; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState s = Lair.state(x0 + x - o[0], y, z0 + z - o[2]);
                if (s != null) d[x + 16 * z + 256 * (o[1] + y - Lattice.MIN_Y)] = s;
            }
            for (int[] g : Lair.GAPS) for (int z = Math.max(z0, o[2] + g[1]); z <= Math.min(z0 + 15, o[2] + g[3]); z++) for (int x = Math.max(x0, o[0] + g[0]); x <= Math.min(x0 + 15, o[0] + g[2]); x++)
                for (int y = Lattice.MIN_Y; y < o[1]; y++) d[x - x0 + 16 * (z - z0) + 256 * (y - Lattice.MIN_Y)] = AIR;   // fall through the lair's floor and you fall right through
        }
        left(d, seed, cx, cz);
        return d;
    }

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(long seed, int cx, int cz) {
        BlockState[] d = states(seed, cx, cz);
        return (x, y, z) -> { int i = x + 16 * z + 256 * (y - Lattice.MIN_Y); return i < 0 || i >= d.length ? AIR : d[i]; };
    }

    /** What's lying on the beams: numbered plates, and, a little more rarely, loose sheets. As many to a floor as there were. */
    private static void left(BlockState[] d, long seed, int cx, int cz) {
        for (int f = 0; f * Lattice.PERIOD + 12 < Lattice.MAX_Y - 2; f++) for (int kind = 0; kind < 2; kind++) {
            long h = LatticePlan.mix(cx, f, cz, seed ^ 9090 + kind);
            if (Math.floorMod(h, kind == 0 ? 18L : 27L) != 0) continue;
            int x = (int) Math.floorMod(h >> 8, 16L), z = (int) Math.floorMod(h >> 16, 16L), i = x + 16 * z + 256 * (f * Lattice.PERIOD + 12 - Lattice.MIN_Y);
            for (int k = 0; k < 256 && !(solid(d[i - 256]) && d[i] == AIR && d[i + 256] == AIR); k++) i = (i & ~255) | (i + 37 & 255);
            if (solid(d[i - 256]) && d[i] == AIR) d[i] = kind == 0 ? LatticeBlocks.PLATE.defaultBlockState().setValue(LatticeBlocks.PlateBlock.NUMBER, (int) Math.floorMod(h >> 24, 10L)) : LatticeBlocks.PAPER.defaultBlockState();
        }
    }

    private static boolean solid(BlockState s) { return s == Of.BLOCK[1] || s == Of.BLOCK[2] || s == Of.BLOCK[3] || s == Of.BLOCK[4] || s == Of.BLOCK[5]; }

    // ------------------------------------------------------------------ the rest of it

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return LatticePlan.HIGH; }

    @Override
    public int getSeaLevel() { return LatticePlan.LOW; }

    @Override
    public int getMinY() { return LatticePlan.LOW; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) { return Lattice.PERIOD * 2 + 12; }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        byte[] p = LatticePlan.column(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
        BlockState[] s = new BlockState[LatticePlan.HIGH];
        for (int y = 0; y < s.length; y++) s[y] = Of.BLOCK[p[Math.floorMod(x, 16) + 16 * Math.floorMod(z, 16) + 256 * y]];
        return new NoiseColumn(LatticePlan.LOW, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
