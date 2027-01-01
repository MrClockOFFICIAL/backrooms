package net.lal.backrooms.facility;

import net.lal.backrooms.level1.Level1Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The grate over a duct's end, on four screws. A crowbar takes them out one by one, from either side; with none left it swings aside. FACING is away from the duct. */
public class GrateBlock extends Block {
    public static final IntegerProperty SCREWS = IntegerProperty.create("screws", 0, 4);
    private static final VoxelShape[] SHUT = {box(0, 14, 0, 16, 16, 16), box(0, 0, 0, 16, 2, 16), box(0, 0, 14, 16, 16, 16), box(0, 0, 0, 16, 16, 2), box(14, 0, 0, 16, 16, 16), box(0, 0, 0, 2, 16, 16)};
    /** Hanging down from its lower edge, out of the way; a grate in a floor or a ceiling lies back against one side. */
    private static final VoxelShape[] AJAR = {box(0, 0, 0, 16, 16, 2), box(0, 0, 0, 16, 16, 2), box(0, 0, 0, 16, 2, 16), box(0, 0, 0, 16, 2, 16), box(0, 0, 0, 16, 2, 16), box(0, 0, 0, 16, 2, 16)};

    public GrateBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.SOUTH).setValue(SCREWS, 4).setValue(BlockStateProperties.OPEN, false)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.FACING, SCREWS, BlockStateProperties.OPEN); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.FACING, c.getClickedFace()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return (s.getValue(BlockStateProperties.OPEN) ? AJAR : SHUT)[s.getValue(BlockStateProperties.FACING).ordinal()]; }

    @Override
    protected InteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player by, InteractionHand h, BlockHitResult hit) {
        if (!st.is(Level1Items.CROWBAR)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (l.isClientSide()) return InteractionResult.SUCCESS;
        int n = s.getValue(SCREWS);
        if (s.getValue(BlockStateProperties.OPEN)) { l.setBlock(p, s.setValue(BlockStateProperties.OPEN, false), 3); Facility.sound(l, Vec3.atCenterOf(p), "grate_shut", 1); return InteractionResult.SUCCESS; }
        n += by.isShiftKeyDown() ? 1 : -1;                                                                         // sneaking puts them back
        if (n > 4 || n < 0) return InteractionResult.CONSUME;
        l.setBlock(p, s.setValue(SCREWS, n), 3);
        Facility.sound(l, hit.getLocation(), by.isShiftKeyDown() ? "screw_in" : "screw_out", 1);
        by.sendOverlayMessage(Component.translatable("door.backrooms.screws", n));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (l.isClientSide()) return InteractionResult.SUCCESS;
        if (s.getValue(SCREWS) > 0) { by.sendOverlayMessage(Component.translatable("door.backrooms.screwed", s.getValue(SCREWS))); return InteractionResult.SUCCESS; }
        boolean o = !s.getValue(BlockStateProperties.OPEN);
        l.setBlock(p, s.setValue(BlockStateProperties.OPEN, o), 3);
        Facility.sound(l, Vec3.atCenterOf(p), o ? "grate_open" : "grate_shut", 1);
        return InteractionResult.SUCCESS;
    }
}
