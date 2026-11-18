package net.lal.backrooms;

import java.util.Locale;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * A papered wall block that is part of a doorway's frame: white casing trim stands
 * proud of the wall on both faces, and the side facing into the doorway is lined in
 * white.
 * <ul>
 *   <li>{@code part=jamb}: beside the opening, {@code FACING} toward it; casing runs up the edge</li>
 *   <li>{@code part=head}: above the opening; casing along the bottom, white underneath</li>
 *   <li>{@code part=corner}: above a jamb, where the head casing meets the side casing</li>
 * </ul>
 * {@code trim} gives the block's own baseboard or crown molding where it meets the floor
 * or the ceiling.
 */
public class DoorFrameBlock extends HorizontalDirectionalBlock {
    public enum Part implements StringRepresentable {
        JAMB, HEAD, CORNER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Trim implements StringRepresentable {
        NONE, BASEBOARD, CROWN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final EnumProperty<Trim> TRIM = EnumProperty.create("trim", Trim.class);

    /** Index into BackroomsMod.WALLPAPERS. */
    public final int paper;

    public DoorFrameBlock(BlockBehaviour.Properties props, int paper) {
        super(props);
        this.paper = paper;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.EAST).setValue(PART, Part.JAMB).setValue(TRIM, Trim.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, TRIM);
    }

    /** Placed by hand: a jamb whose opening is to your right as you look at it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getClockWise());
    }

    /** The state for a frame block at height {@code dy} above the floor, in a wall {@code ceil} blocks high. */
    public BlockState frame(Part part, Direction facing, int dy, int ceil) {
        Trim trim = dy == 1 ? Trim.BASEBOARD : dy >= ceil ? Trim.CROWN : Trim.NONE;
        return defaultBlockState().setValue(PART, part).setValue(FACING, facing).setValue(TRIM, trim);
    }
}
