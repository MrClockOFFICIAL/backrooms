package net.lal.backrooms.dreamworld;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** A dreamwood sapling: now and then it grows into the dream tree (when there is room). */
public class DreamSapling extends DreamPlant {
    public DreamSapling(BlockBehaviour.Properties props) {
        super(props.randomTicks(), 14);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(7) != 0) return;
        for (int y = 1; y <= 10; y++) if (!level.getBlockState(pos.above(y)).isAir() && y > 1) return;
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        DreamCanvas c = new DreamCanvas(level);
        c.unbounded();
        DreamTree.draw(c, pos.getX(), pos.getY() - 1, pos.getZ(), random.nextLong());
    }
}
