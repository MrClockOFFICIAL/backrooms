package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A ward candle: a fat, yellowed candle in an iron dish, scratched with marks nobody
 * remembers the meaning of. Rare. Wherever one burns, Momo won't come: she never appears
 * within {@link #RADIUS} blocks of it, and if she comes that close she's simply gone.
 */
public class WardCandleBlock extends Block {
    public static final int RADIUS = 10;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(4, 0, 4, 12, 1, 12), Block.box(6, 1, 6, 10, 9, 10));

    public WardCandleBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.68, z = pos.getZ() + 0.5;
        level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0, 0, 0);
        if (r.nextInt(4) == 0) level.addParticle(ParticleTypes.SMOKE, x, y + 0.1, z, 0, 0.01, 0);
    }

    /** Whether a ward candle burns within {@link #RADIUS} blocks of {@code at}. */
    public static boolean wardNear(Level level, BlockPos at) {
        if (!(level instanceof ServerLevel)) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -RADIUS; dx <= RADIUS; dx++)
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
                for (int dy = -6; dy <= 6; dy++)
                    if (level.getBlockState(p.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz)).is(BackroomsMod.WARD_CANDLE)) return true;
            }
        return false;
    }
}
