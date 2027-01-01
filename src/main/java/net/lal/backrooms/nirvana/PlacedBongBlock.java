package net.lal.backrooms.nirvana;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bong standing on a surface (sneak-use the bong item on a block to set it down; mine it to take it back). Right-click it empty-handed to draw:
 * it takes a Weed from your inventory and gives the same Peace as the held bong. Potions poured into a placed bong are NOT built (the held bong takes them).
 */
public class PlacedBongBlock extends Block {
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 14, 12);

    public PlacedBongBlock(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState s, net.minecraft.world.level.LevelReader l, BlockPos p) {
        return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player p, net.minecraft.world.phys.BlockHitResult hit) {
        if (!(level instanceof ServerLevel L)) return InteractionResult.SUCCESS;
        net.minecraft.world.item.ItemStack weed = NirvanaItems.Smokable.findWeed(p);
        if (weed == null) {
            p.sendOverlayMessage(Component.translatable("message.backrooms.bong_empty"));
            return InteractionResult.SUCCESS;
        }
        if (!p.isCreative()) weed.shrink(1);
        int peace = Math.round(20 * 150 * Tolerance.hit(p, 2.2f));
        p.addEffect(new MobEffectInstance(NirvanaEffects.PEACE, peace, 0));
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, p, "bong");
        L.playSound(null, pos, NirvanaSounds.BONG, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1f);
        NirvanaItems.Vapor.exhale(L, p, 0xdfe6df, p.isShiftKeyDown());
        return InteractionResult.SUCCESS;
    }
}
