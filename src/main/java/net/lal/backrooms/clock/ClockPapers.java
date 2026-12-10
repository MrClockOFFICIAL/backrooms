package net.lal.backrooms.clock;

import net.lal.backrooms.rdd.Lore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The Clock Dimension's papers (tools/stories_clock.py, Lore place "clock"): a few loose sheets indoors in every built cell, one in a tunnel, and now and then one in an empty chest. */
final class ClockPapers {
    private ClockPapers() {}

    /** [DEFAULT] up to 3 sheets indoors, 1 in 3 cells a sheet in the tunnels, 1 chest in 3 holds a paper. */
    static void scatter(ServerLevel L, int x0, int z0, Random r) {
        int placed = 0;
        for (int t = 0; t < 60 && placed < 3; t++) {
            int x = x0 + 6 + r.nextInt(CELL - 12), z = z0 + 6 + r.nextInt(CELL - 12);
            BlockPos p = indoors(L, x, z);
            if (p != null) { L.setBlock(p, ClockBlocks.PAPER.defaultBlockState(), 2); placed++; }
        }
        if (r.nextInt(3) == 0) {
            List<SuburbData.Point> tp = SuburbData.get(L).near("tunnelpt", new BlockPos(x0 + 32, 0, z0 + 32), 40);
            if (!tp.isEmpty()) {
                BlockPos at = tp.get(r.nextInt(tp.size())).pos();
                if (L.getBlockState(at).isAir() && L.getBlockState(at.below()).isFaceSturdy(L, at.below(), net.minecraft.core.Direction.UP)) L.setBlock(at, ClockBlocks.PAPER.defaultBlockState(), 2);
            }
        }
        for (int cx = 0; cx < CELL; cx += 16)
            for (int cz = 0; cz < CELL; cz += 16) {
                var chunk = L.getChunk((x0 + cx) >> 4, (z0 + cz) >> 4);
                for (BlockPos bp : new ArrayList<>(chunk.getBlockEntitiesPos())) {
                    if (!L.getBlockState(bp).is(Blocks.CHEST) || !(L.getBlockEntity(bp) instanceof Container c) || !c.isEmpty()) continue;
                    if (!SuburbData.get(L).near("locker", bp, 2).isEmpty() || !SuburbData.get(L).near("milock", bp, 2).isEmpty()) continue;      // the confiscation lockers hold only what they took
                    if (r.nextInt(3) != 0) continue;
                    List<ItemStack> out = new ArrayList<>();
                    Lore.pick(Lore.CLOCK, L.getRandom(), out);
                    if (!out.isEmpty()) c.setItem(r.nextInt(c.getContainerSize()), out.get(0));
                }
            }
    }

    private static final int CELL = Suburb.CELL;

    /** A spot on a floor under a roof (a building's inside), or null. */
    private static BlockPos indoors(ServerLevel L, int x, int z) {
        for (int y = Suburb.GROUND + 1; y < Suburb.GROUND + 14; y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (!L.getBlockState(p).isAir() || !L.getBlockState(p.above()).isAir() || !L.getBlockState(p.below()).isFaceSturdy(L, p.below(), net.minecraft.core.Direction.UP)) continue;
            if (L.getBlockState(p.below()).is(ClockBlocks.SUBURB_GRASS) || L.getBlockState(p.below()).is(ClockBlocks.SIDEWALK)) continue;
            for (int u = 2; u < 6; u++) if (!L.getBlockState(p.above(u)).isAir()) return p;
        }
        return null;
    }
}
