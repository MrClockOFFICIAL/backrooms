package net.lal.backrooms.studio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The rooms of the redesigned Studio (22 Dec), as bare shells: walls, floor, ceiling, light and windows, each kind after its reference image. The interior is
 * w x d x h blocks from (x0, floor + 1, z0); the walls stand round it. What stands in the rooms comes later (step 4 and 5 of docs/plans/studio_redesign_prompt.md).
 */
public final class StudioRooms {
    public enum Kind { CARPET, ANTENNA, SPEAKER, LONG, VHS }

    private final ServerLevel L;
    private final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

    public StudioRooms(ServerLevel level) {
        L = level;
    }

    private void put(int x, int y, int z, BlockState s) {
        L.setBlock(mp.set(x, y, z), s, Block.UPDATE_CLIENTS);
    }

    private void put(int x, int y, int z, Block b) {
        put(x, y, z, b.defaultBlockState());
    }

    private static BlockState face(Block b, Direction f) {
        return b.defaultBlockState().setValue(StudioBlocks.Facing.FACING, f);
    }

    /**
     * The Studio's own air (white light and grey haze, where Level 0's are yellow), in the Studio's band of heights only: over the blocks x1..x2, z1..z2 (in steps of four), the
     * dim one if {@code dark}; the rest of those chunks gets the ordinary one. Atmosphere: no block changes.
     */
    public static void air(ServerLevel L, int x1, int z1, int x2, int z2, boolean dark) {
        var reg = L.registryAccess().lookupOrThrow(Registries.BIOME);
        var bright = reg.get(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "studio")));
        var dim = reg.get(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "studio_dark")));
        if (bright.isEmpty() || dim.isEmpty()) return;
        int lo = net.lal.backrooms.Strata.BASEMENT_TOP, hi = net.lal.backrooms.Strata.STUDIO_TOP;                     // (in blocks: the biome calls take block positions)
        var done = new java.util.ArrayList<net.minecraft.world.level.chunk.ChunkAccess>();
        for (int cx = x1 >> 4; cx <= x2 >> 4; cx++) for (int cz = z1 >> 4; cz <= z2 >> 4; cz++) {
            var ch = L.getChunk(cx, cz);
            ch.fillBiomesFromNoise((qx, qy, qz) -> {   // (these count in fours of blocks)
                int x = qx << 2, y = qy << 2, z = qz << 2;
                var was = ch.getNoiseBiome(qx, qy, qz);
                if (y < lo || y >= hi) return was;
                if (x + 3 >= x1 && x <= x2 && z + 3 >= z1 && z <= z2) return dark ? dim.get() : bright.get();
                return was.is(dim.get()) ? was : bright.get();
            });
            ch.markUnsaved();
            done.add(ch);
        }
        L.getChunkSource().chunkMap.resendBiomesForChunks(done);
    }

    /** A bare room of a kind. {@code fy} is the y of its floor blocks. */
    public void shell(Kind k, int x0, int fy, int z0, int w, int d, int h) {
        air(L, x0 - 1, z0 - 1, x0 + w, z0 + d, k == Kind.LONG || k == Kind.ANTENNA);
        Block floor = switch (k) {
            case CARPET -> StudioBlocks.CARPET;
            case SPEAKER -> StudioBlocks.FLOOR;
            case VHS -> StudioBlocks.FLOOR_PALE;
            default -> StudioBlocks.FLOOR_WARM;
        };
        Block wall = k == Kind.CARPET ? StudioBlocks.WALL_PLAIN : StudioBlocks.WALL, ceil = k == Kind.CARPET ? StudioBlocks.TILE_WHITE : StudioBlocks.CEILING;
        boolean trim = k == Kind.SPEAKER || k == Kind.VHS;
        for (int x = x0 - 1; x <= x0 + w; x++)
            for (int z = z0 - 1; z <= z0 + d; z++) {
                boolean in = x >= x0 && x < x0 + w && z >= z0 && z < z0 + d;
                put(x, fy, z, in ? floor : wall);
                put(x, fy + h + 1, z, in ? ceil : wall);
                for (int y = 1; y <= h; y++) put(x, fy + y, z, in ? Blocks.AIR : !trim ? wall : y == 1 ? StudioBlocks.WALL_BASE : y == h ? StudioBlocks.WALL_CORNICE : wall);
            }
        switch (k) {
            case CARPET -> {                                              // even light from nowhere, and two tiles gone
                for (int x = x0 + 1; x < x0 + w; x += 3) for (int z = z0 + 1; z < z0 + d; z += 3) put(x, fy + h, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
                put(x0 + 1, fy + h + 1, z0 + 1, StudioBlocks.TILE_MISSING);
                put(x0 + w - 1, fy + h + 1, z0 + 2, StudioBlocks.TILE_MISSING);
            }
            case SPEAKER, VHS -> {
                for (int x = x0 + 2; x < x0 + w - 1; x += 4) for (int z = z0 + 2; z < z0 + d - 1; z += 4) put(x, fy + h + 1, z, StudioBlocks.LIGHT);
                niche(x0 + w * 3 / 5, fy + 2, z0 - 1, Direction.SOUTH);
                put(x0 + w / 4, fy + h - 3, z0, face(StudioBlocks.VENT, Direction.SOUTH));
                put(x0 + w * 3 / 4, fy + h - 3, z0, face(StudioBlocks.VENT, Direction.SOUTH));
                for (int x = x0; x < x0 + w; x++) if (x != x0 + w / 4 && x != x0 + w * 3 / 4) conduit(x, fy + h - 4, z0, Direction.SOUTH, StudioShapes.Run.HORIZONTAL);
            }
            case LONG -> {                                                 // weak panels in pairs, far apart, and nothing at all for the last stretch
                for (int z = z0 + d - 8; z >= z0 + 14; z -= 12) for (int x : new int[]{x0 + w / 3, x0 + w - 1 - w / 3}) put(x, fy + h + 1, z, StudioBlocks.LIGHT_DIM);
            }
            case ANTENNA -> {                                              // no lamps: red windows at the back, dim ones down the right, a beam stepping down over them
                for (int x = x0; x < x0 + w; x++) for (int y = h - 1; y <= h; y++) put(x, fy + y, z0, StudioBlocks.WALL);
                for (int z = z0; z < z0 + d; z++) for (int y = h - 1; y <= h; y++) put(x0 + w - 1, fy + y, z, StudioBlocks.WALL);
                for (int g = 0; g < 2; g++) window(StudioBlocks.WINDOW_RED, x0 + w / 2 - 5 + g * 6, fy + 2, z0 - 1, 4, 2, Direction.SOUTH);
                for (int z = z0 + 4; z + 6 < z0 + d; z += 9) window(StudioBlocks.WINDOW_DIM, x0 + w, fy + 2, z, 6, 3, Direction.WEST);
            }
        }
    }

    /** A window n wide and m tall in a wall, from its lowest corner. */
    public void window(Block b, int x, int y, int z, int n, int m, Direction f) {
        boolean alongX = f.getAxis() == Direction.Axis.Z;
        for (int k = 0; k < n; k++) for (int j = 0; j < m; j++) put(x + (alongX ? k : 0), y + j, z + (alongX ? 0 : k), face(b, f));
    }

    public void niche(int x, int y, int z, Direction f) {
        put(x, y, z, face(StudioBlocks.NICHE, f));
        put(x, y + 1, z, face(StudioBlocks.NICHE_TOP, f));
    }

    public void conduit(int x, int y, int z, Direction f, StudioShapes.Run run) {
        put(x, y, z, face(StudioBlocks.CONDUIT, f).setValue(StudioShapes.Conduit.RUN, run));
    }

    /** A straight run of partition, {@code tall} whole blocks and the capped half on top, from (x, z) for n blocks. Joined up by {@link #join} once every run stands. */
    public void partition(int x, int fy, int z, int n, boolean alongX, int tall) {
        for (int k = 0; k < n; k++) {
            int px = x + (alongX ? k : 0), pz = z + (alongX ? 0 : k);
            for (int y = 1; y <= tall; y++) put(px, fy + y, pz, StudioBlocks.PARTITION);
            put(px, fy + tall + 1, pz, StudioBlocks.PARTITION_CAP);
        }
    }

    public void join(int x0, int fy, int z0, int w, int d) {
        for (int x = x0; x < x0 + w; x++) for (int z = z0; z < z0 + d; z++) for (int y = 1; y <= 4; y++) {
            BlockState s = L.getBlockState(mp.set(x, fy + y, z));
            if (s.getBlock() instanceof StudioShapes.Partition p) put(x, fy + y, z, p.joined(L, new BlockPos(x, fy + y, z)));
        }
    }
}
