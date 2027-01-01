package net.lal.backrooms.longstair;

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

/** The staircase, the shaft and the Starting Room, straight out of the ground: a chunk at a time, off the server's own thread. */
public final class StairGen extends ChunkGenerator {
    public static final MapCodec<StairGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(StairGen::new, g -> g.biomeSource);

    public StairGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> set) {
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(), n = c.getSections().length;
        boolean room = x0 < LongStair.ROOM_END;
        int cz = room ? z0 : z0 - Math.floorDiv(z0 + LongStair.COLUMN_GAP / 2, LongStair.COLUMN_GAP) * LongStair.COLUMN_GAP, cx = room ? x0 : x0 - LongStair.COLUMNS_X;
        boolean shaft = cx >= -48 && cx < 48 && cz >= -48 && cz < 48;
        if (x0 >= Doors.X - 2048) {                                                      // behind the doors
            LevelChunkSection q = c.getSections()[(Doors.Y - 1 - LongStair.MIN_Y) >> 4];
            if (LongStair.at(x0, Doors.Y - 1, z0) != null) {
                q.acquire();
                try { for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) q.setBlockState(x, Doors.Y - 1 & 15, z, LongStair.at(x0 + x, Doors.Y - 1, z0 + z), false); } finally { q.release(); }
            }
        } else if (shaft || room) {
            for (int s = 0; s < n; s++) {
                int y0 = LongStair.MIN_Y + s * 16;
                if (!shaft && (y0 + 16 <= -3 || y0 > LongStair.ROOM_H + 1)) continue;
                LevelChunkSection q = c.getSections()[s];
                q.acquire();
                try {
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        BlockState b = LongStair.at(x0 + x, y0 + y, z0 + z);
                        if (b == null) continue;
                        q.setBlockState(x, y, z, b, false);
                        if (b.is(StairBlocks.LIFT_DISPLAY)) c.setBlockEntity(new StairBlocks.Shown(new BlockPos(x0 + x, y0 + y, z0 + z), b));
                    }
                } finally {
                    q.release();
                }
            }
        }
        Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(c);
    }

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(int cx, int cz) {
        int x0 = cx * 16, z0 = cz * 16;
        if (x0 >= Doors.X - 2048) return (x, y, z) -> { BlockState b = y == Doors.Y - 1 ? LongStair.at(x0 + x, y, z0 + z) : null; return b == null ? Blocks.AIR.defaultBlockState() : b; };
        boolean room = x0 < LongStair.ROOM_END;
        int c = room ? z0 : z0 - Math.floorDiv(z0 + LongStair.COLUMN_GAP / 2, LongStair.COLUMN_GAP) * LongStair.COLUMN_GAP, a = room ? x0 : x0 - LongStair.COLUMNS_X;
        boolean shaft = a >= -48 && a < 48 && c >= -48 && c < 48;
        return (x, y, z) -> {
            BlockState b = shaft || room && y > -20 && y < LongStair.ROOM_H + 17 ? LongStair.at(x0 + x, y, z0 + z) : null;
            return b == null ? Blocks.AIR.defaultBlockState() : b;
        };
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return LongStair.HIGH; }

    @Override
    public int getSeaLevel() { return LongStair.MIN_Y; }

    @Override
    public int getMinY() { return LongStair.MIN_Y; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) {
        for (int y = LongStair.MIN_Y + LongStair.HIGH - 1; y >= LongStair.MIN_Y; y--) if (LongStair.at(x, y, z) != null) return y + 1;
        return LongStair.MIN_Y;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] s = new BlockState[LongStair.HIGH];
        for (int y = 0; y < s.length; y++) { BlockState b = LongStair.at(x, y + LongStair.MIN_Y, z); s[y] = b == null ? Blocks.AIR.defaultBlockState() : b; }
        return new NoiseColumn(LongStair.MIN_Y, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
