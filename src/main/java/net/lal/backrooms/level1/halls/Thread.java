package net.lal.backrooms.level1.halls;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Yarn along a floor, joined to whatever yarn is next to it. */
public final class Thread extends Block {
    private static final BooleanProperty[] TO = {HallBlocks.SOUTH, HallBlocks.WEST, HallBlocks.NORTH, HallBlocks.EAST};        // (in the order of the directions' own numbers)
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, .5, 16);

    public Thread(BlockBehaviour.Properties p) {
        super(p);
        BlockState s = stateDefinition.any();
        for (BooleanProperty b : TO) s = s.setValue(b, false);
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TO); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    /** As it lies in a place. */
    public static BlockState at(LevelReader l, BlockPos p) {
        BlockState s = HallBlocks.THREAD.defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(TO[d.get2DDataValue()], l.getBlockState(p.relative(d)).is(HallBlocks.THREAD));
        return s;
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return !l.getBlockState(p.below()).getCollisionShape(l, p.below()).isEmpty(); }

    @Override
    protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos q, BlockState o, RandomSource r) {
        if (d == Direction.DOWN && !canSurvive(s, l, p)) return Blocks.AIR.defaultBlockState();
        return d.getAxis().isHorizontal() ? s.setValue(TO[d.get2DDataValue()], o.is(this)) : s;
    }
}
