package net.lal.backrooms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.potholes.PotholesData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * The blocks that take you from one level to another: crawl holes, sewer grates, manholes, and
 * generator blocks left standing. {@link #find} finds them for {@code /backrooms locate}: the
 * linked holes, grates and manholes the world keeps a record of (however far away, in the same
 * dimension), and anything else in the chunks loaded around you.
 */
public final class Teleporters {
    /** How far around the player (in chunks) the loaded world is searched block by block. */
    public static final int SCAN_CHUNKS = 16;

    /** The kinds, for the command's filter: kind name, then its blocks. */
    public static final Map<String, List<Block>> KINDS = new LinkedHashMap<>();

    static {
        KINDS.put("crawl_hole", List.of(BackroomsMod.CRAWL_HOLE, BackroomsMod.FISHER_MILL_CRAWL_HOLE, net.lal.backrooms.fisher_mill.TearBlocks.TORN_WALL));
        KINDS.put("torn_wall", List.of(net.lal.backrooms.fisher_mill.TearBlocks.TORN_WALL));
        KINDS.put("sewer_grate", List.of(BackroomsMod.SEWER_GRATE));
        KINDS.put("manhole", List.of(BackroomsMod.POTHOLES_MANHOLE));
        KINDS.put("door", List.of(net.lal.backrooms.level94.Level94Blocks.DOOR, net.lal.backrooms.level1.Level1Blocks.STAIR_DOOR));
        KINDS.put("generator", List.of(BackroomsMod.BACKROOMS_GENERATOR, BackroomsMod.FULL_BACKROOMS_GENERATOR, BackroomsMod.POOLROOMS_GENERATOR,
                BackroomsMod.FISHER_MILL_GENERATOR, BackroomsMod.POTHOLES_GENERATOR, net.lal.backrooms.level1.Level1Blocks.GENERATOR));
    }

    private Teleporters() {}

    /** One found: where, and what it is and where it goes, in words. */
    public record Found(BlockPos pos, Block block, String what) {}

    public static boolean isTeleporter(Block b) {
        for (List<Block> l : KINDS.values()) if (l.contains(b)) return true;
        return false;
    }

    /** What a teleporter block is, and where it takes you. */
    public static String describe(ServerLevel level, BlockPos pos, Block b) {
        if (b == net.lal.backrooms.fisher_mill.TearBlocks.TORN_WALL) return "a wall torn open, into the Fisher Mill";
        if (b == BackroomsMod.CRAWL_HOLE || b == BackroomsMod.FISHER_MILL_CRAWL_HOLE) {
            FisherMillPortal.Links links = FisherMillPortal.Links.get(level.getServer());
            if (links.outer(level.dimension(), pos) >= 0) return "a crawl hole into the Fisher Mill";
            int i = links.byInner(pos);
            if (level.dimension() == BackroomsDims.FISHER_MILL && i >= 0) return "the crawl hole out of the mill, back to " + BackroomsDims.name(links.outerDim(i));
            return b == BackroomsMod.FISHER_MILL_CRAWL_HOLE ? "the crawl hole out of the mill" : "a crawl hole into the Fisher Mill";
        }
        if (b == net.lal.backrooms.level94.Level94Blocks.DOOR)
            return level.dimension() == net.lal.backrooms.level94.Level94.KEY ? "the odd door, back out of Motion" : "an odd mint-green door, to Motion";
        if (b == BackroomsMod.SEWER_GRATE) return "a sewer grate, down to the Potholes";
        if (b == BackroomsMod.POTHOLES_MANHOLE)
            return level.dimension() == PotholesData.DIMENSION ? "the manhole out of the Potholes" : "a manhole down into the Potholes";
        if (b == net.lal.backrooms.level1.Level1Blocks.STAIR_DOOR)
            return level.dimension() == net.lal.backrooms.level1.Level1.KEY ? "a stairwell door (back up to Level 0)" : "a steel stairwell door (down to the Parking Lot)";
        if (b == net.lal.backrooms.level1.Level1Blocks.GENERATOR) return "a Parking Lot Generator (down to the Parking Lot)";
        if (b == BackroomsMod.BACKROOMS_GENERATOR) return "a Backrooms Generator (into Level 0)";
        if (b == BackroomsMod.FULL_BACKROOMS_GENERATOR) return "a Full Backrooms Generator (into Level 0)";
        if (b == BackroomsMod.POOLROOMS_GENERATOR) return "a Poolrooms Generator (down to the poolrooms)";
        if (b == BackroomsMod.FISHER_MILL_GENERATOR) return "a Fisher Mill Generator (opens a crawl hole into the mill)";
        if (b == BackroomsMod.POTHOLES_GENERATOR) return "a Potholes Generator (into the Potholes)";
        return b.getName().getString();
    }

    /**
     * The level teleporters in this level, nearest {@code from} first: the recorded ones anywhere
     * in it, and whatever is in the loaded chunks around. {@code only} limits it to those blocks (null: all).
     */
    public static List<Found> find(ServerLevel level, BlockPos from, List<Block> only) {
        Map<BlockPos, Block> hits = new LinkedHashMap<>();
        java.util.function.Predicate<Block> wanted = b -> only == null ? isTeleporter(b) : only.contains(b);

        // the records: linked crawl holes and their mills' sewer grates, the Potholes' manholes, the ways into the Potholes
        FisherMillPortal.Links links = FisherMillPortal.Links.get(level.getServer());
        List<BlockPos> recorded = new ArrayList<>();
        for (int i = 0; i < links.count(); i++) {
            if (links.outerDim(i) == level.dimension()) recorded.add(links.outerPos(i));
            if (level.dimension() == BackroomsDims.FISHER_MILL) {
                recorded.add(links.inner(i));
                if (links.grate(i) != null) recorded.add(links.grate(i));
            }
        }
        PotholesData data = PotholesData.get(level.getServer());
        if (level.dimension() == net.lal.backrooms.level94.Level94.KEY) {
            recorded.add(net.lal.backrooms.level94.MotionPlan.DOOR);
        }
        for (int i = 0; i < data.count(); i++) {
            if (level.dimension() == PotholesData.DIMENSION) recorded.add(net.lal.backrooms.potholes.Potholes.exitOf(level, i));
            if (data.entryDimension(i) == level.dimension()) recorded.add(data.entry(i));
        }
        for (BlockPos p : recorded) {
            Block b = level.getBlockState(p).getBlock();                // loads the chunk if it has to: there are only a few
            if (wanted.test(b)) hits.put(p.immutable(), b);
            else if (only == null || only.contains(BackroomsMod.POTHOLES_MANHOLE)) {
                // a Potholes manhole sits a step off its recorded spot in some layouts: look just around it
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1)))
                    if (wanted.test(level.getBlockState(q).getBlock())) { hits.put(q.immutable(), level.getBlockState(q).getBlock()); break; }
            }
        }

        // the loaded chunks around: block by block, skipping sections that can't hold one
        int cx = SectionPos.blockToSectionCoord(from.getX()), cz = SectionPos.blockToSectionCoord(from.getZ());
        for (int dx = -SCAN_CHUNKS; dx <= SCAN_CHUNKS; dx++)
            for (int dz = -SCAN_CHUNKS; dz <= SCAN_CHUNKS; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection s = sections[si];
                    if (s == null || s.hasOnlyAir() || !s.maybeHas(st -> wanted.test(st.getBlock()))) continue;
                    int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(si));
                    for (int y = 0; y < 16; y++)
                        for (int z = 0; z < 16; z++)
                            for (int x = 0; x < 16; x++) {
                                net.minecraft.world.level.block.state.BlockState st = s.getBlockState(x, y, z);
                                Block b = st.getBlock();
                                if (b == net.lal.backrooms.fisher_mill.TearBlocks.TORN_WALL && (st.getValue(net.lal.backrooms.fisher_mill.TearBlocks.PART) != 0 || st.getValue(net.lal.backrooms.fisher_mill.TearBlocks.WALL) == net.lal.backrooms.fisher_mill.TearBlocks.INNER)) continue;       // (once for each, not eleven times)
                                if (wanted.test(b)) hits.put(new BlockPos(chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z), b);
                            }
                }
            }

        List<Found> out = new ArrayList<>();
        for (var e : hits.entrySet()) out.add(new Found(e.getKey(), e.getValue(), describe(level, e.getKey(), e.getValue())));
        out.sort(Comparator.comparingDouble(f -> f.pos().distSqr(from)));
        return out;
    }
}
