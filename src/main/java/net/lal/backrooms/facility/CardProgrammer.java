package net.lal.backrooms.facility;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Where keycards are written: hold one, and use it. */
public class CardProgrammer extends Block {
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 9, 15);

    public CardProgrammer(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection().getOpposite()); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (!(by instanceof ServerPlayer q)) return InteractionResult.SUCCESS;
        ItemStack in = q.getMainHandItem();
        if (!(in.getItem() instanceof Keycard k)) { q.sendOverlayMessage(Component.translatable("door.backrooms.card_hold")); return InteractionResult.SUCCESS; }
        if (Keycard.of(in) != null && !Keycard.of(in).equals(q.getUUID())) { q.sendOverlayMessage(Component.translatable("door.backrooms.card_theirs")); return InteractionResult.SUCCESS; }
        ServerPlayNetworking.send(q, new BoxNet.Card(p, Math.max(1, k.level), in.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? in.getHoverName().getString() : "", Keycard.base(in)));
        return InteractionResult.SUCCESS;
    }
}
