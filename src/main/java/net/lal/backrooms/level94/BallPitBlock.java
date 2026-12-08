package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A ball pit: a full block of plastic balls you wade into (you sink to your knees and move slowly). */
public class BallPitBlock extends Block {
    private static final VoxelShape SHALLOW = Block.box(0, 0, 0, 16, 9, 16);

    public BallPitBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHALLOW;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return Shapes.block();
    }

    @Override
    protected void entityInside(BlockState s, net.minecraft.world.level.Level l, BlockPos p, Entity e, net.minecraft.world.entity.InsideBlockEffectApplier a, boolean b) {
        e.makeStuckInBlock(s, new Vec3(0.7, 0.9, 0.7));
    }
}
