package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A cell of the opening in a big frame, filled with panel or not. They can't be mined: they come down when the frame's broken. */
public class FrameBlock extends Block implements EntityBlock, Opener.Part, Tough.Shuts {
    public static final IntegerProperty U = IntegerProperty.create("u", 0, 15), V = IntegerProperty.create("v", 0, 11);
    /** The panels' thickness, front to back. */
    public static final double Z0 = 3 / 16.0, Z1 = 13 / 16.0;

    public FrameBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(U, 0).setValue(V, 0).setValue(BlockStateProperties.OPEN, false)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING, U, V, BlockStateProperties.OPEN); }

    static Direction facing(BlockState s) { return s.getValue(BlockStateProperties.HORIZONTAL_FACING); }
    public static BlockPos cell(BlockPos main, Direction f, int u, int v) { return main.relative(DoorBlock.right(f), u).above(v); }
    static BlockPos main(BlockPos p, BlockState s) { return p.relative(DoorBlock.right(facing(s)), -s.getValue(U)).below(s.getValue(V)); }
    public static FrameEntity of(BlockGetter l, BlockPos p, BlockState s) { return s.getBlock() instanceof FrameBlock && l.getBlockEntity(main(p, s)) instanceof FrameEntity e ? e : null; }

    @Override public Opener opener(BlockGetter l, BlockPos p, BlockState s) { return of(l, p, s); }
    @Override public boolean shut(Level level, BlockPos at, BlockState s) { return of(level, at, s) instanceof FrameEntity e ? e.sealed() : !s.getValue(BlockStateProperties.OPEN); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        FrameEntity e = of(l, p, s);
        if (e == null) return s.getValue(BlockStateProperties.OPEN) ? Shapes.empty() : part(facing(s), 0, 0, 1, 1);
        int u = s.getValue(U), v = s.getValue(V);
        VoxelShape o = Shapes.empty();
        for (double[] q : e.solid(e.motion().at)) {
            double x0 = Math.max(0, q[0] - u), y0 = Math.max(0, q[1] - v), x1 = Math.min(1, q[2] - u), y1 = Math.min(1, q[3] - v);
            if (x1 - x0 > 1e-3 && y1 - y0 > 1e-3) o = o.isEmpty() ? part(facing(s), x0, y0, x1, y1) : Shapes.or(o, part(facing(s), x0, y0, x1, y1));
        }
        return o;
    }

    private static VoxelShape part(Direction f, double x0, double y0, double x1, double y1) {
        double[] a = DoorBlock.turn(x0, Z0, f), b = DoorBlock.turn(x1, Z1, f);
        return Shapes.box(Math.min(a[0], b[0]), y0, Math.min(a[1], b[1]), Math.max(a[0], b[0]), y1, Math.max(a[1], b[1]));
    }

    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return s.getValue(BlockStateProperties.OPEN); }
    @Override protected boolean propagatesSkylightDown(BlockState s) { return s.getValue(BlockStateProperties.OPEN); }
    @Override protected int getLightDampening(BlockState s) { return s.getValue(BlockStateProperties.OPEN) ? 0 : 13; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(U) == 0 && s.getValue(V) == 0 ? new FrameEntity(p, s) : null; }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return (lv, p, st, e) -> { if (e instanceof FrameEntity b) b.tick(); }; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        FrameEntity e = of(l, p, s);
        if (e == null) return InteractionResult.PASS;
        if (l instanceof ServerLevel) {
            if (e.isDoor(s.getValue(U), s.getValue(V)) && e.motion().at <= 0 && !by.isShiftKeyDown()) e.step(by, e.front(by.position()));
            else e.from(e.front(by.position()), by, Opener.By.HAND);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) { if (from != this && l instanceof ServerLevel && of(l, p, s) instanceof FrameEntity e) e.power(); }

    @Override protected float getDestroyProgress(BlockState s, Player by, BlockGetter l, BlockPos p) { return 0; }

    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
        if (!l.isClientSide() && of(l, p, s) instanceof FrameEntity e) e.forget();
        return super.playerWillDestroy(l, p, s, by);
    }

    private static boolean going;

    @Override
    protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) {
        super.affectNeighborsAfterRemoval(s, l, p, moved);
        if (going) return;
        going = true;
        try {
            BlockPos m = main(p, s);
            for (int v = 0; v < 12; v++) for (int u = 0; u < 16; u++) {
                BlockPos q = cell(m, facing(s), u, v);
                BlockState b = l.getBlockState(q);
                if (b.is(this) && facing(b) == facing(s) && b.getValue(U) == u && b.getValue(V) == v) l.removeBlock(q, false);
            }
        } finally { going = false; }
    }

    @Override protected ItemStack getCloneItemStack(LevelReader l, BlockPos p, BlockState s, boolean data) { return new ItemStack(Facility.FRAME_CONTROL); }
}
