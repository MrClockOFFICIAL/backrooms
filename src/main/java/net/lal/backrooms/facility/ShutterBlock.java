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

/** A cell of a roller shutter: V 0 is the box it rolls up into, 1 to 4 the rows of the opening under it, going down; U goes to the right as somebody in front sees it. The mind's in 0, 0. */
public class ShutterBlock extends Block implements EntityBlock, Opener.Part, Tough.Shuts {
    public static final IntegerProperty U = IntegerProperty.create("u", 0, 5), V = IntegerProperty.create("v", 0, 4);

    public ShutterBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(U, 0).setValue(V, 0).setValue(BlockStateProperties.OPEN, false)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING, U, V, BlockStateProperties.OPEN); }

    static Direction facing(BlockState s) { return s.getValue(BlockStateProperties.HORIZONTAL_FACING); }
    public static BlockPos cell(BlockPos main, Direction f, int u, int v) { return main.relative(DoorBlock.right(f), u).below(v); }
    static BlockPos main(BlockPos p, BlockState s) { return p.relative(DoorBlock.right(facing(s)), -s.getValue(U)).above(s.getValue(V)); }
    public static ShutterEntity of(BlockGetter l, BlockPos p, BlockState s) { return s.getBlock() instanceof ShutterBlock && l.getBlockEntity(main(p, s)) instanceof ShutterEntity e ? e : null; }

    @Override public Opener opener(BlockGetter l, BlockPos p, BlockState s) { return of(l, p, s); }
    @Override public boolean shut(Level level, BlockPos at, BlockState s) { return s.getValue(V) == 0 || !s.getValue(BlockStateProperties.OPEN); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        int v = s.getValue(V);
        if (v == 0) return part(facing(s), 0, 1, 2 / 16.0, 14 / 16.0);
        ShutterEntity e = of(l, p, s);
        if (e == null) return s.getValue(BlockStateProperties.OPEN) ? Shapes.empty() : part(facing(s), 0, 1, 7 / 16.0, 9 / 16.0);
        double foot = Math.clamp(e.motion().at * e.h() - (e.h() - v), 0, 1);                                      // (how much of this row it has cleared)
        return foot > .999 ? Shapes.empty() : part(facing(s), foot, 1, 7 / 16.0, 9 / 16.0);
    }

    private static VoxelShape part(Direction f, double y0, double y1, double z0, double z1) {
        double[] a = DoorBlock.turn(0, z0, f), b = DoorBlock.turn(1, z1, f);
        return Shapes.box(Math.min(a[0], b[0]), y0, Math.min(a[1], b[1]), Math.max(a[0], b[0]), y1, Math.max(a[1], b[1]));
    }

    @Override protected RenderShape getRenderShape(BlockState s) { return s.getValue(V) == 0 ? RenderShape.MODEL : RenderShape.INVISIBLE; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return s.getValue(V) > 0 && s.getValue(BlockStateProperties.OPEN); }
    @Override protected boolean propagatesSkylightDown(BlockState s) { return s.getValue(BlockStateProperties.OPEN); }
    @Override protected int getLightDampening(BlockState s) { return s.getValue(V) == 0 ? 1 : s.getValue(BlockStateProperties.OPEN) ? 0 : 12; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(U) == 0 && s.getValue(V) == 0 ? new ShutterEntity(p, s) : null; }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return (lv, p, st, e) -> { if (e instanceof ShutterEntity b) b.tick(); }; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        ShutterEntity e = of(l, p, s);
        if (e == null) return InteractionResult.PASS;
        if (l instanceof ServerLevel) e.from(e.front(by.position()), by, Opener.By.HAND);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) { if (from != this && l instanceof ServerLevel && of(l, p, s) instanceof ShutterEntity e) e.power(); }

    @Override
    protected float getDestroyProgress(BlockState s, Player by, BlockGetter l, BlockPos p) { return of(l, p, s) instanceof ShutterEntity e && !e.mayBreak(by) ? 0 : super.getDestroyProgress(s, by, l, p); }

    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
        if (!l.isClientSide() && !by.isCreative() && by.hasCorrectToolForDrops(s) && of(l, p, s) instanceof ShutterEntity e) popResource(l, p, new ItemStack(Facility.SHUTTER_ITEM, e.w()));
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
            for (int v = 0; v <= 4; v++) for (int u = 0; u <= 5; u++) {
                BlockPos q = cell(m, facing(s), u, v);
                BlockState b = l.getBlockState(q);
                if (b.is(this) && facing(b) == facing(s) && b.getValue(U) == u && b.getValue(V) == v) l.removeBlock(q, false);
            }
        } finally { going = false; }
    }

    @Override protected ItemStack getCloneItemStack(LevelReader l, BlockPos p, BlockState s, boolean data) { return new ItemStack(Facility.SHUTTER_ITEM); }
}
