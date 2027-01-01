package net.lal.backrooms.level94;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Motion, straight out of the ground a chunk at a time: the land and the roads here, what stands on them in {@link MotionTown} and {@link MotionCastle}. */
public final class MotionGen extends ChunkGenerator {
    public static final MapCodec<MotionGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(MotionGen::new, g -> g.biomeSource);
    private static final ThreadLocal<MotionCanvas> CANVAS = ThreadLocal.withInitial(MotionCanvas::new);
    private static final BlockState DIRT = Level94Blocks.DIRT.defaultBlockState();

    public MotionGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> set) {
        MotionCanvas d = CANVAS.get();
        draw(d, MotionPlan.of(region.getSeed()), c.getPos().getMinBlockX(), c.getPos().getMinBlockZ());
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

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(long seed, int cx, int cz) {
        MotionCanvas d = CANVAS.get();
        int x0 = cx * 16, z0 = cz * 16;
        draw(d, MotionPlan.of(seed), x0, z0);
        return (x, y, z) -> d.get(x0 + x, y, z0 + z);
    }

    static void draw(MotionCanvas d, MotionPlan plan, int x0, int z0) {
        d.chunk(x0, z0);
        d.near = plan.near(x0 - 1, z0 - 1, x0 + 17, z0 + 17);
        land(d, plan);
        MotionTown.draw(d, plan);
        MotionCastle.draw(d, plan);
        d.connect();
    }

    // ------------------------------------------------------------------ the land

    private static double wave(MotionPlan p, double x, double z, double s, int salt) {
        double fx = x / s, fz = z / s;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double u = MotionPlan.smooth(fx - ix), v = MotionPlan.smooth(fz - iz);
        double a = p.unit(ix, iz, salt), b = p.unit(ix + 1, iz, salt), c = p.unit(ix, iz + 1, salt), e = p.unit(ix + 1, iz + 1, salt);
        return (a + (b - a) * u) * (1 - v) + (c + (e - c) * u) * v;
    }

    /** How dry the grass is, 0 (deep green) to 5 (gold): greener low down, bands of gold round the hills, as in the picture. */
    static int tone(MotionPlan p, double x, double z, double h) {
        double up = h - MotionPlan.GROUND;
        double t = .9 + Math.min(1.6, up / 16) + (wave(p, x, z, 38, 80) - .5) * 2.6 + (wave(p, x, z, 11, 81) - .5) * 1.4;
        t += up > 6 ? 1.1 * Math.max(0, Math.sin(up * .52 + wave(p, x, z, 30, 82) * 5) - .45) * 2 : 0;
        t += (p.unit((long) x, (long) z, 83) - .5) * .9;                                   // so that one tone runs into the next
        return (int) Math.max(0, Math.min(5, Math.floor(t)));
    }

    private static void land(MotionCanvas d, MotionPlan p) {
        double[][] h = new double[20][20];
        for (int i = 0; i < 20; i++) for (int j = 0; j < 20; j++) h[i][j] = d.near.height(d.minX - 1 + i + .5, d.minZ - 1 + j + .5);
        for (int x = d.minX; x <= d.maxX; x++)
            for (int z = d.minZ; z <= d.maxZ; z++) {
                int i = x - d.minX + 1, j = z - d.minZ + 1;
                double here = h[i][j], rd = p.road(x + .5, z + .5);
                int full = (int) Math.floor(here), part = (int) Math.round((here - full) * 8);
                int low = (int) Math.floor(Math.min(Math.min(h[i - 1][j], h[i + 1][j]), Math.min(h[i][j - 1], h[i][j + 1])));
                BlockState under = MotionBlocks.TURF.defaultBlockState().setValue(MotionBlocks.Turf.TONE, tone(p, x, z, here));
                for (int y = 0; y < Math.min(low - 2, full - 2); y++) d.put(x, y, z, DIRT);
                for (int y = Math.max(0, Math.min(low - 2, full - 2)); y < full; y++) d.put(x, y, z, under);
                boolean square = Math.abs(x + .5) < MotionPlan.SQ_X + .6 && Math.abs(z + .5) < MotionPlan.SQ_Z + .6;
                Block top = null;
                boolean raised = false;
                if (square) { top = MotionBlocks.PAVING; raised = Math.abs(x + .5) > MotionPlan.SQ_X - .5 || Math.abs(z + .5) > MotionPlan.SQ_Z - .5; if (raised) top = MotionBlocks.KERB; }
                else if (rd <= MotionPlan.ROAD) top = MotionBlocks.ROAD;
                else if (rd <= MotionPlan.KERB) { top = MotionBlocks.KERB; raised = true; }
                else if (d.near.path(x + .5, z + .5)) top = MotionBlocks.PATH;
                else if (Math.abs(x) < 39 && Math.abs(z) < 33 && rd < 9) top = MotionBlocks.PAVING;     // the pavement in front of the shops
                BlockState cap = top == null ? under : top.defaultBlockState();
                if (top != null) d.put(x, full - 1, z, cap);
                if (raised) part = Math.max(part, 1);
                if (part > 0) d.put(x, full, z, cap.setValue(MotionBlocks.Layer.LAYERS, part));
                if (top == null) plants(d, p, x, z, part > 0 ? full + 1 : full, part, under.getValue(MotionBlocks.Turf.TONE), rd);
            }
    }

    private static void plants(MotionCanvas d, MotionPlan p, int x, int z, int y, int part, int tone, double rd) {
        double u = p.unit(x, z, 84), n = wave(p, x, z, 14, 85);
        if (rd < 8 && u > .1) return;                                                       // mown along the roads
        Block b = u < .05 + .16 * n * n ? tone >= 3 ? MotionBlocks.DRY_TUFT : MotionBlocks.TUFT : u > .985 && tone < 3 ? MotionBlocks.DAISIES : null;
        if (b != null) d.put(x, y, z, b.defaultBlockState().setValue(MotionBlocks.Tuft.SINK, part == 0 ? 0 : 8 - part));
    }

    // ------------------------------------------------------------------ the rest of it

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return MotionCanvas.HIGH; }

    @Override
    public int getSeaLevel() { return 0; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) { return MotionPlan.GROUND; }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] s = new BlockState[MotionCanvas.HIGH];
        java.util.Arrays.fill(s, Blocks.AIR.defaultBlockState());
        java.util.Arrays.fill(s, 0, MotionPlan.GROUND, DIRT);
        return new NoiseColumn(0, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
