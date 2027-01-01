package net.lal.backrooms.fisher_mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Minecraft's own skeletons, dead, in Momo's den, in the order tools/make_mill_bones.py has them. You walk through them, so they never shut a way off. */
public class MillBones extends net.lal.backrooms.pipes.PipeBlocks.Thing {
    /** 0 to 5 sit against the wall behind them, most with something missing; 6 and 7 lie where they crawled to; the rest are loose. */
    public static final int SITTING = 6, CRAWLING = 8, KINDS = 14;
    /** The game's pale bone, gone dark with age: what its picture is tinted with. */
    public static final int AGED = 0xFF8C7B5E;
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, KINDS - 1);

    public MillBones(BlockBehaviour.Properties p) { super(p, Shapes.block(), MillBlocks.FACING, KIND); }

    static BlockState of(int kind, Direction facing) { return MillBlocks.BONES.defaultBlockState().setValue(MillBlocks.FACING, facing).setValue(KIND, kind); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        int k = s.getValue(KIND);
        return MachineBlock.rotated(k < SITTING ? new double[]{2, 0, 1, 14, 16, 16} : new double[]{1, 0, 1, 15, k < CRAWLING ? 8 : 6, 15}, s.getValue(MillBlocks.FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
}
