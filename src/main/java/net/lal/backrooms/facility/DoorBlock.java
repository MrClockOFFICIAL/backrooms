package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.lal.backrooms.BackroomsDims;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One cell of an industrial door, frame and all. Each knows its place in the door: {@link #U} from the left side of the frame (0) to the right, as
 * somebody in front of it sees it, and {@link #V} up. The cell at the bottom left of the opening (1, 0) has the door's mind ({@link DoorEntity}).
 */
public class DoorBlock extends Block implements EntityBlock, Tough.Shuts, Opener.Part {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty U = IntegerProperty.create("u", 0, 5), V = IntegerProperty.create("v", 0, 4);
    /** Whether there's any way through (from the moment it cracks open until it's shut again): what light, creatures finding their way and sealed rooms go by. */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public DoorBlock(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(U, 1).setValue(V, 0).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, U, V, OPEN); }

    // ---- where things are ---------------------------------------------------------------------------------------------------------

    /** To the right, as somebody in front of it sees it. */
    public static Direction right(Direction facing) { return facing.getCounterClockWise(); }

    public static BlockPos cell(BlockPos main, Direction facing, int u, int v) { return main.relative(right(facing), u - 1).above(v); }

    /** The cell with the door's mind, from any of its cells. */
    public static BlockPos main(BlockPos p, BlockState s) { return p.relative(right(s.getValue(FACING)), 1 - s.getValue(U)).below(s.getValue(V)); }

    public static DoorEntity door(BlockGetter l, BlockPos p, BlockState s) {
        return s.getBlock() instanceof DoorBlock && l.getBlockEntity(main(p, s)) instanceof DoorEntity d ? d : null;
    }

    public static DoorEntity door(BlockGetter l, BlockPos p) { return door(l, p, l.getBlockState(p)); }

    /** All the cells of a door, its frame's too. */
    public static List<BlockPos> cells(BlockPos main, Direction facing, DoorKind k) {
        List<BlockPos> l = new ArrayList<>();
        for (int v = 0; v <= k.h(); v++) for (int u = 0; u <= k.w() + 1; u++) l.add(cell(main, facing, u, v));
        return l;
    }

    public static boolean frame(DoorKind k, int u, int v) { return u == 0 || u == k.w() + 1 || v == k.h(); }

    // ---- what's solid ---------------------------------------------------------------------------------------------------------------

    private static final VoxelShape FRAME_X = box(0, 0, 1, 16, 16, 15), FRAME_Z = box(1, 0, 0, 15, 16, 16);

    private record Key(DoorKind k, boolean lift, int at, int u, int v, Direction f) {}

    private static final Map<Key, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    /** The part of a door {@code at} of the way open that's in one cell. */
    public static VoxelShape shape(DoorKind k, boolean lift, double at, int u, int v, Direction f) {
        if (frame(k, u, v)) return f.getAxis() == Direction.Axis.Z ? FRAME_X : FRAME_Z;
        if (SHAPES.size() > 20000) SHAPES.clear();
        return SHAPES.computeIfAbsent(new Key(k, lift, (int) Math.round(at * 512), u, v, f), q -> {
            VoxelShape s = Shapes.empty();
            List<double[]> l = k.covered(lift, q.at / 512.0);
            for (double[] r : l) s = Shapes.or(s, part(r, k.style().z0, k.style().z1, u, v, f));
            for (double[] r : k.fixed()) s = Shapes.or(s, part(r, 1 / 16.0, 15 / 16.0, u, v, f));
            return s.optimize();
        });
    }

    private static VoxelShape part(double[] r, double z0, double z1, int u, int v, Direction f) {
        double x0 = Math.clamp(r[0] - (u - 1), 0, 1), x1 = Math.clamp(r[2] - (u - 1), 0, 1), y0 = Math.clamp(r[1] - v, 0, 1), y1 = Math.clamp(r[3] - v, 0, 1);
        if (x1 - x0 < 1e-4 || y1 - y0 < 1e-4) return Shapes.empty();
        double[] a = turn(x0, z0, f), b = turn(x1, z1, f);
        return Shapes.create(new AABB(a[0], y0, a[1], b[0], y1, b[1]));
    }

    /** From "right, towards the front" to x and z, about the middle of a cell. */
    public static double[] turn(double x, double z, Direction f) {
        return switch (f) {
            case WEST -> new double[]{1 - z, x};
            case NORTH -> new double[]{1 - x, 1 - z};
            case EAST -> new double[]{z, 1 - x};
            default -> new double[]{x, z};
        };
    }

    @Override
    public Opener opener(BlockGetter l, BlockPos p, BlockState s) { return door(l, p, s); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        DoorEntity d = door(l, p, s);
        if (d == null) return s.getValue(OPEN) ? Shapes.empty() : FRAME_X;
        return shape(d.kind(), d.lift(), d.motion().at, s.getValue(U), s.getValue(V), s.getValue(FACING));
    }

    @Override
    protected int getLightDampening(BlockState s) { return s.getValue(OPEN) ? 0 : 15; }

    @Override
    protected boolean propagatesSkylightDown(BlockState s) { return s.getValue(OPEN); }

    @Override
    protected boolean isPathfindable(BlockState s, PathComputationType t) { return s.getValue(OPEN); }

    @Override
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }

    @Override
    public boolean shut(Level level, BlockPos at, BlockState s) { return !s.getValue(OPEN); }

    // ---- its mind -------------------------------------------------------------------------------------------------------------------

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(U) == 1 && s.getValue(V) == 0 ? new DoorEntity(p, s) : null; }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return t == Facility.DOOR_TYPE ? (BlockEntityTicker<T>) (BlockEntityTicker<DoorEntity>) (lv, p, st, d) -> d.tick() : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        DoorEntity d = door(l, p, s);
        if (d == null) return InteractionResult.PASS;
        if (l instanceof ServerLevel) d.used(by, hit);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) {
        if (from != this && l instanceof ServerLevel && door(l, p, s) instanceof DoorEntity d) d.power();
    }

    // ---- taking it down ------------------------------------------------------------------------------------------------------------

    private static boolean going;

    @Override
    protected float getDestroyProgress(BlockState s, Player by, BlockGetter l, BlockPos p) {
        DoorConfig c = DoorConfig.get();
        if (!c.breakableInBackrooms && BackroomsDims.isBackrooms(by.level())) return 0;
        if (door(l, p, s) instanceof DoorEntity d && !d.mayBreak(by)) return 0;
        return (float) (super.getDestroyProgress(s, by, l, p) * 100 / Math.max(.1, c.hardness));
    }

    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
        if (!l.isClientSide() && !by.isCreative() && by.hasCorrectToolForDrops(s) && door(l, p, s) instanceof DoorEntity d) popResource(l, p, d.asItem());
        return super.playerWillDestroy(l, p, s, by);
    }

    /** With one cell gone, the whole door goes. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) {
        super.affectNeighborsAfterRemoval(s, l, p, moved);
        if (going) return;
        going = true;
        try {
            BlockPos m = main(p, s);
            for (int v = 0; v <= 4; v++) for (int u = 0; u <= 5; u++) {
                BlockPos q = cell(m, s.getValue(FACING), u, v);
                BlockState b = l.getBlockState(q);
                if (b.is(this) && b.getValue(FACING) == s.getValue(FACING) && b.getValue(U) == u && b.getValue(V) == v) l.removeBlock(q, false);
            }
        } finally { going = false; }
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader l, BlockPos p, BlockState s, boolean data) {
        return door(l, p, s) instanceof DoorEntity d ? d.asItem() : new ItemStack(Facility.door(DoorKind.of("bolted_2x2")));
    }
}
