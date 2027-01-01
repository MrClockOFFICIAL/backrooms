package net.lal.backrooms;

import java.util.EnumSet;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * What keeps the rain off. The game goes by a list of blocks (the tag blocks_motion) and by a map of how high the highest of them is; ours are on the list
 * (tools/make_rain_tag.py). Ground saved before they were still has the old map, so it's measured again as it loads.
 */
public final class SkyCover {
    private SkyCover() {}

    private static final EnumSet<Heightmap.Types> MAPS = EnumSet.of(Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);

    private static boolean ours(BlockState s) {
        return s.is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP) && BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals(BackroomsMod.MOD_ID);
    }

    static void init() {
        ServerChunkEvents.CHUNK_LOAD.register((L, c, fresh) -> { if (!fresh) measure(L, c); });
    }

    /** Measures it again, if it can rain there and any of our blocks are in it. True if it did. */
    public static boolean measure(Level L, ChunkAccess c) {
        if (!L.canHaveWeather()) return false;
        for (var q : c.getSections()) if (!q.hasOnlyAir() && q.maybeHas(SkyCover::ours)) { Heightmap.primeHeightmaps(c, MAPS); return true; }
        return false;
    }
}
