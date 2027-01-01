package net.lal.backrooms.fisher_mill;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A rusted steel chest. Pry it open (once) and whatever's inside tumbles out: old bread,
 * canned peaches, medicine, a dust respirator, odds and ends, and, rarely, a ward candle.
 */
public class RustedChestBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** One of the better ones, from the old end of the tower. */
    public static final BooleanProperty RICH = BooleanProperty.create("rich");
    private static final VoxelShape SHAPE = Block.box(1, 0, 2, 15, 13, 14);

    public RustedChestBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(RICH, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, RICH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return MachineBlock.rotated(new double[]{1, 0, 2, 15, 13, 14}, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (state.getValue(OPEN)) {
            player.sendOverlayMessage(Component.literal("Empty, apart from flakes of rust."));
            return InteractionResult.SUCCESS;
        }
        server.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
        MillSounds.at(server, pos, MillSounds.CHEST, 0.9f);
        Direction front = state.getValue(FACING);
        Vec3 out = Vec3.atCenterOf(pos).add(front.getStepX() * 0.7, 0.2, front.getStepZ() * 0.7);
        List<ItemStack> loot = new ArrayList<>(roll(server.getRandom(), state.getValue(RICH)));
        if (MillSearch.last(server, pos)) { loot.add(new ItemStack(FisherMillItems.MILL_WHISTLE)); net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, player, "hidden_chest"); }
        for (ItemStack stack : loot) {
            ItemEntity e = new ItemEntity(server, out.x, out.y, out.z, stack);
            e.setDefaultPickUpDelay();
            e.setDeltaMovement(front.getStepX() * 0.1 + (server.getRandom().nextDouble() - 0.5) * 0.06, 0.15,
                    front.getStepZ() * 0.1 + (server.getRandom().nextDouble() - 0.5) * 0.06);
            server.addFreshEntity(e);
        }
        player.sendOverlayMessage(Component.literal(loot.stream().anyMatch(s -> s.is(net.lal.backrooms.BackroomsMod.WARD_CANDLE.asItem()))
                ? "The lid screeches open. Something inside is wrapped in cloth, very carefully..."
                : "The lid screeches open."));
        return InteractionResult.SUCCESS;
    }

    /** What's inside: one to three things, mostly food and odds and ends; a ward candle about one chest in twenty. */
    public static List<ItemStack> roll(RandomSource r) {
        return roll(r, false);
    }

    /** {@code rich}: a better one, with two to four things and twice the medicine, masks, lanterns, batteries and candles. */
    public static List<ItemStack> roll(RandomSource r, boolean rich) {
        List<ItemStack> out = new ArrayList<>();
        int n = (rich ? 2 : 1) + r.nextInt(3);
        for (int i = 0; i < n; i++) {
            int t = r.nextInt(100);
            if (rich && r.nextBoolean()) {
                int k = r.nextInt(100);                                         // the good half
                out.add(k < 34 ? new ItemStack(FisherMillItems.OLD_MEDICINE) : k < 58 ? new ItemStack(FisherMillItems.RESPIRATOR) : k < 66 ? new ItemStack(net.lal.backrooms.BackroomsMod.WARD_CANDLE)
                        : k < 82 ? new ItemStack(net.lal.backrooms.lights.Lights.LANTERN) : new ItemStack(net.lal.backrooms.lights.Lights.BATTERY));
                continue;
            }
            if (t < 26) out.add(new ItemStack(FisherMillItems.OLD_BREAD, 1 + r.nextInt(3)));
            else if (t < 42) out.add(new ItemStack(FisherMillItems.CANNED_PEACHES, 1 + r.nextInt(2)));
            else if (t < 53) out.add(new ItemStack(FisherMillItems.OLD_MEDICINE));
            else if (t < 61) out.add(new ItemStack(FisherMillItems.RESPIRATOR));
            else if (t < 63) out.add(new ItemStack(net.lal.backrooms.BackroomsMod.WARD_CANDLE));
            else if (t < 67) out.add(new ItemStack(Items.TORCH, 2 + r.nextInt(4)));
            else if (t < 73) out.add(new ItemStack(net.lal.backrooms.lights.Lights.LANTERN));
            else if (t < 83) out.add(new ItemStack(Items.IRON_NUGGET, 2 + r.nextInt(5)));
            else if (t < 87) out.add(new ItemStack(Items.STRING, 1 + r.nextInt(3)));
            else if (t < 90) out.add(new ItemStack(net.lal.backrooms.lights.Lights.BATTERY));
            else out.add(new ItemStack(Items.PAPER, 1 + r.nextInt(4)));
        }
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.MILL, r, out);   // and now and then, a paper                    // now and then, a cassette
        return out;
    }

    /** Too much in the way to walk through: whoever's after you goes round it. */
    @Override
    protected boolean isPathfindable(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) {
        return MillBlocks.passable(s);
    }
}
