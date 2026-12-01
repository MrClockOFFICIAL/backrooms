package net.lal.backrooms.fisher_mill;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One panel of a big corrugated-metal sliding door, hung from a rail in front of a
 * doorway. A door is 2 wide and 3 tall ({@link #PART}: column {@code part % 2}, row
 * {@code part / 2}); it sits against the wall face, {@code FACING} toward you. Right-click
 * it and the whole door grinds two blocks along its rail, off the doorway or back over it,
 * unless it's rusted onto the track ({@link #STUCK}). {@link #TAPED}: torn red warning tape
 * across it. {@link #VARIANT}: bare metal, or one of several coats of graffiti.
 */
public class SlidingDoorBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);
    public static final BooleanProperty STUCK = BooleanProperty.create("stuck");
    public static final BooleanProperty TAPED = BooleanProperty.create("taped");
    /** Which sheet: 0 is bare rusty metal, 1 to 3 are covered in different graffiti. */
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 4);
    public static final int WIDTH = 2, HEIGHT = 3, VARIANTS = 4;
    /** The sheet on Momo's den door, painted PLEASE NO DONT OPEN. */
    public static final int DEN_SHEET = 4;

    public SlidingDoorBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0)
                .setValue(STUCK, false).setValue(TAPED, false).setValue(VARIANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, STUCK, TAPED, VARIANT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return MachineBlock.rotated(new double[]{0, 0, 13.5, 16, 16, 16}, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            String msg = slide(server, pos);
            player.sendOverlayMessage(Component.literal(msg));
        }
        return InteractionResult.SUCCESS;
    }

    /** Every panel of the door this one belongs to. */
    public static List<BlockPos> door(Level level, BlockPos pos) {
        BlockState s0 = level.getBlockState(pos);
        if (!(s0.getBlock() instanceof SlidingDoorBlock)) return List.of();
        Direction facing = s0.getValue(FACING), along = facing.getClockWise();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        seen.add(pos);
        todo.add(pos);
        while (!todo.isEmpty() && seen.size() < WIDTH * HEIGHT) {
            BlockPos p = todo.poll();
            for (BlockPos n : new BlockPos[]{p.relative(along), p.relative(along.getOpposite()), p.above(), p.below()}) {
                BlockState s = level.getBlockState(n);
                if (s.getBlock() instanceof SlidingDoorBlock && s.getValue(FACING) == facing && seen.add(n.immutable())) todo.add(n.immutable());
            }
        }
        return new ArrayList<>(seen);
    }

    /** Whether the door is closed: over a doorway rather than in front of solid wall. */
    public static boolean closed(Level level, BlockPos pos) {
        Direction facing = level.getBlockState(pos).getValue(FACING);
        BlockPos behind = pos.relative(facing.getOpposite());
        return level.getBlockState(behind).getCollisionShape(level, behind).isEmpty();
    }

    /** Slides the door at {@code pos} open or shut, if it will move. Returns what happened. */
    public static String slide(ServerLevel level, BlockPos pos) {
        List<BlockPos> parts = door(level, pos);
        if (parts.isEmpty()) return "";
        BlockState first = level.getBlockState(parts.getFirst());
        if (first.getValue(STUCK)) {
            level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.5f);
            return "It's rusted onto its track. It won't budge.";
        }
        Direction facing = first.getValue(FACING);
        boolean wasClosed = parts.stream().anyMatch(p -> closed(level, p));
        int topY = parts.stream().mapToInt(BlockPos::getY).max().orElse(pos.getY());
        boolean railed = parts.stream().anyMatch(p -> p.getY() == topY && level.getBlockState(p.above()).getBlock() instanceof DoorRailBlock);
        for (Direction side : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            boolean ok = true;
            for (BlockPos p : parts) {
                BlockPos q = p.relative(side, WIDTH);
                if (parts.contains(q)) continue;
                BlockPos behind = q.relative(facing.getOpposite());
                boolean wallBehind = !level.getBlockState(behind).getCollisionShape(level, behind).isEmpty();
                if (!level.getBlockState(q).isAir() || wallBehind != wasClosed) { ok = false; break; }
                if (railed && p.getY() == topY && !(level.getBlockState(q.above()).getBlock() instanceof DoorRailBlock)) { ok = false; break; }   // only along its rail
            }
            if (!ok) continue;
            List<BlockState> states = parts.stream().map(level::getBlockState).toList();
            for (BlockPos p : parts) level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            for (int i = 0; i < parts.size(); i++) level.setBlock(parts.get(i).relative(side, WIDTH), states.get(i), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1f, 0.45f);
            level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6f, 0.5f);
            return wasClosed ? (first.getValue(TAPED) ? "The door grinds open. White dust drifts out of the dark..."
                    : "The door screeches along its rusted track.") : "You drag the door shut.";
        }
        return "Something's in the way.";
    }
}
