package net.lal.backrooms;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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
 * A taped-up cardboard supply box, in Level 0's stockrooms. Open it (once) and whatever's in it
 * spills out: Almond Water mostly, crackers, sometimes a torch or two, chalk, paper.
 */
public class SupplyBoxBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    /** 28 Dec: how big a box is: its measures as you look at its face (sixteenths), how many blocks it fills across and up, and how much can be in it. */
    public enum Size {
        MEDIUM(1, 0, 1, 15, 12, 15, 1, 1, 1, 3), SMALL(3.6, 0, 4.2, 12.4, 7.4, 11.8, 1, 1, 1, 1), FLAT(1, 0, 2.2, 15, 6.4, 13.8, 1, 1, 1, 2),
        SLIM(4.2, 0, 4.4, 11.8, 29.6, 11.6, 1, 2, 1, 2), TALL(1.2, 0, 1.4, 14.8, 28.8, 14.6, 1, 2, 2, 4), LONG(1, 0, 1.8, 31, 12.2, 14.2, 2, 1, 2, 3), LARGE(.8, 0, .8, 31.2, 28, 15.2, 2, 2, 3, 5);

        public final double x0, y0, z0, x1, y1, z1;
        public final int wide, high, least, most;

        Size(double x0, double y0, double z0, double x1, double y1, double z1, int wide, int high, int least, int most) {
            this.x0 = x0; this.y0 = y0; this.z0 = z0; this.x1 = x1; this.y1 = y1; this.z1 = z1; this.wide = wide; this.high = high; this.least = least; this.most = most;
        }
    }

    public final Size size;

    public SupplyBoxBlock(BlockBehaviour.Properties props) { this(props, Size.MEDIUM); }

    public SupplyBoxBlock(BlockBehaviour.Properties props, Size size) {
        super(props);
        this.size = size;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return size == Size.MEDIUM ? SHAPE : shapeOf(state, 0);
    }

    /** The whole of the box, as it lies from one of its blocks. */
    protected VoxelShape shapeOf(BlockState state, int part) {
        double w = part % 2 * 16, u = part / 2 * 16, a = size.x0 - w, b = size.x1 - w, c = size.z0, d = size.z1;
        double[] q = switch (state.getValue(FACING)) {
            case EAST -> new double[]{16 - d, a, 16 - c, b};
            case SOUTH -> new double[]{16 - b, 16 - d, 16 - a, 16 - c};
            case WEST -> new double[]{c, 16 - b, d, 16 - a};
            default -> new double[]{a, c, b, d};
        };
        return net.minecraft.world.phys.shapes.Shapes.box(q[0] / 16, (size.y0 - u) / 16, q[1] / 16, q[2] / 16, (size.y1 - u) / 16, q[3] / 16);
    }

    /** The block of the box that everything about it is asked of: the lower one on the left. */
    protected BlockPos root(BlockState state, BlockPos pos) { return pos; }

    /** Tears it open: every block of it. */
    protected void tear(ServerLevel level, BlockState state, BlockPos root) { level.setBlock(root, state.setValue(OPEN, true), Block.UPDATE_ALL); }

    /** Puts a box down with its lower left block here, without telling the blocks round it. */
    public void put(Level level, BlockPos root, Direction facing, int flags) { level.setBlock(root, defaultBlockState().setValue(FACING, facing), flags); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (state.getValue(OPEN)) {
            player.sendOverlayMessage(Component.literal("Empty. Someone got here first, or you did."));
            return InteractionResult.SUCCESS;
        }
        tear(server, state, root(state, pos));
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) net.lal.backrooms.achieve.Sets.found(sp, "box_sizes", size.name());
        server.playSound(null, pos, LevelSounds.BOX_OPEN, SoundSource.BLOCKS, 1, 0.95f + server.getRandom().nextFloat() * 0.1f);
        Direction across = state.getValue(FACING).getClockWise();
        Vec3 out = Vec3.atBottomCenterOf(root(state, pos)).add(across.getStepX() * (size.wide - 1) * .5, size.y1 / 16 + .25, across.getStepZ() * (size.wide - 1) * .5);
        List<ItemStack> loot = roll(server.getRandom(), net.lal.backrooms.Strata.of(server, pos.getY()) == net.lal.backrooms.Strata.BASEMENT, size);
        for (ItemStack stack : loot) {
            ItemEntity e = new ItemEntity(server, out.x, out.y, out.z, stack);
            e.setDefaultPickUpDelay();
            e.setDeltaMovement((server.getRandom().nextDouble() - 0.5) * 0.12, 0.2, (server.getRandom().nextDouble() - 0.5) * 0.12);
            server.addFreshEntity(e);
        }
        player.sendOverlayMessage(Component.literal(loot.stream().anyMatch(s -> s.is(SanityItems.ALMOND_WATER))
                ? "The tape tears. Bottles, still sealed." : "The tape tears."));
        return InteractionResult.SUCCESS;
    }

    /** One box in this many has a Potholes Generator in it. */
    public static final int POTHOLES_ODDS = 500;

    /** What's in a box: one to three things, about half of them Almond Water (and, once in a blue moon, a Potholes Generator). */
    public static List<ItemStack> roll(RandomSource r) {
        return roll(r, false);
    }

    /** {@code basement}: the boxes down in the Basement give its own papers. */
    public static List<ItemStack> roll(RandomSource r, boolean basement) { return roll(r, basement, Size.MEDIUM); }

    public static List<ItemStack> roll(RandomSource r, boolean basement, Size size) {
        List<ItemStack> out = new ArrayList<>();
        int n = size.least + r.nextInt(size.most - size.least + 1);
        if (r.nextInt(POTHOLES_ODDS) == 0) out.add(new ItemStack(BackroomsMod.POTHOLES_GENERATOR));   // ultra rare
        for (int i = 0; i < n; i++) {
            int t = r.nextInt(100);
            if (t < 50) out.add(new ItemStack(SanityItems.ALMOND_WATER, 1 + r.nextInt(2)));
            else if (t < 72) out.add(new ItemStack(SanityItems.CRACKERS, 1 + r.nextInt(3)));
            else if (t < 78) out.add(new ItemStack(Items.TORCH, 2 + r.nextInt(4)));
            else if (t < 81) out.add(new ItemStack(net.lal.backrooms.lights.Lights.FLASHLIGHT));
            else if (t < 87) out.add(new ItemStack(net.lal.backrooms.lights.Lights.BATTERY, 1 + r.nextInt(2)));
            else if (t < 90) out.add(new ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.WALL_CHALK));
            else if (t < 95) out.add(new ItemStack(Items.PAPER, 1 + r.nextInt(4)));
            else out.add(new ItemStack(Items.STRING, 1 + r.nextInt(3)));
        }
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(basement ? net.lal.backrooms.rdd.Lore.BASEMENT : net.lal.backrooms.rdd.Lore.LEVEL0, r, out);   // and now and then, a paper                    // now and then, a cassette
        return out;
    }

    /** Out of ten boxes in Level 0: three of the old size, two small, one of each of the rest. A size that won't fit where it is gives way to a smaller one. */
    private static final Size[] MIX = {Size.MEDIUM, Size.MEDIUM, Size.MEDIUM, Size.SMALL, Size.SMALL, Size.FLAT, Size.SLIM, Size.TALL, Size.LONG, Size.LARGE};

    public static SupplyBoxBlock of(Size s) { return s == Size.MEDIUM ? (SupplyBoxBlock) BackroomsMod.SUPPLY_BOX : (SupplyBoxBlock) BackroomsMod.SUPPLY_BOXES.get(s.ordinal() - 1); }

    /** Any of the boxes, whatever its size. */
    public static boolean is(BlockState s) { return s.getBlock() instanceof SupplyBoxBlock; }

    /**
     * Turns the box standing here into one of some other size, if there is room. A box two blocks across only ever goes along a wall, with the
     * floor in front of it open, so that it can't shut off a way through.
     *
     * @param inside whether a place may be built on
     */
    public static void vary(Level level, BlockPos pos, long seed, java.util.function.Predicate<BlockPos> inside, int flags) {
        BlockState old = level.getBlockState(pos);
        if (!old.is(BackroomsMod.SUPPLY_BOX)) return;
        java.util.Random r = new java.util.Random((seed ^ pos.asLong() * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L);
        r.nextInt();
        Size s = MIX[r.nextInt(MIX.length)];
        Direction f = old.getValue(FACING);
        if (s.wide == 2) {
            boolean found = false;
            for (int k = 0, first = r.nextInt(4); k < 4 && !found; k++) {
                f = Direction.from2DDataValue(first + k);
                BlockPos b = pos.relative(f.getClockWise());
                found = inside.test(b) && free(level, b, s.high) && free(level, pos.above(), s.high - 1) && level.getBlockState(b.below()).isSolidRender();
                for (BlockPos q : new BlockPos[]{pos, b}) found = found && level.getBlockState(q.relative(f.getOpposite())).isSolidRender() && free(level, q.relative(f), 2) && free(level, q.relative(f, 2), 2);
                // and not up against a doorway at either end
                found = found && (level.getBlockState(b.relative(f.getClockWise())).isSolidRender() || free(level, b.relative(f.getClockWise()), 2) && free(level, b.relative(f.getClockWise()).relative(f), 2));
            }
            if (!found) { s = s == Size.LARGE ? Size.TALL : Size.FLAT; f = old.getValue(FACING); }
        }
        if (s.high == 2 && !free(level, pos.above(), 1)) s = Size.SMALL;
        if (s != Size.MEDIUM) of(s).put(level, pos, f, flags);
    }

    private static boolean free(Level level, BlockPos at, int high) {
        for (int k = 0; k < high; k++) if (!level.getBlockState(at.above(k)).isAir()) return false;
        return true;
    }

    /** A box that fills more than one block. Each knows which of them it is: 0 and 1 along the floor as you look at its face from behind it, 2 and 3 over them. */
    public static class Big extends SupplyBoxBlock {
        public static final net.minecraft.world.level.block.state.properties.IntegerProperty PART = net.minecraft.world.level.block.state.properties.IntegerProperty.create("part", 0, 3);

        public Big(BlockBehaviour.Properties props, Size size) {
            super(props, size);
            registerDefaultState(defaultBlockState().setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, OPEN, PART); }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return shapeOf(state, state.getValue(PART)); }

        private boolean has(int part) { return part % 2 < size.wide && part / 2 < size.high; }

        private static BlockPos at(BlockPos root, Direction facing, int part) { return root.relative(facing.getClockWise(), part % 2).above(part / 2); }

        @Override
        protected BlockPos root(BlockState state, BlockPos pos) { return pos.relative(state.getValue(FACING).getCounterClockWise(), state.getValue(PART) % 2).below(state.getValue(PART) / 2); }

        @Override
        protected void tear(ServerLevel level, BlockState state, BlockPos root) {
            for (int k = 0; k < 4; k++) if (has(k)) level.setBlock(at(root, state.getValue(FACING), k), state.setValue(PART, k).setValue(OPEN, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        @Override
        public void put(Level level, BlockPos root, Direction facing, int flags) {
            for (int k = 0; k < 4; k++) if (has(k)) level.setBlock(at(root, facing, k), defaultBlockState().setValue(FACING, facing).setValue(PART, k), flags | Block.UPDATE_KNOWN_SHAPE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockState s = super.getStateForPlacement(ctx);
            for (int k = 1; k < 4; k++) if (has(k) && !ctx.getLevel().getBlockState(at(ctx.getClickedPos(), s.getValue(FACING), k)).canBeReplaced()) return null;
            return s;
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity by, ItemStack stack) {
            if (!level.isClientSide()) put(level, pos, state.getValue(FACING), Block.UPDATE_ALL);
        }

        /** When one block of it goes, so does the rest. */
        @Override
        protected BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos beside, BlockState now, RandomSource random) {
            BlockPos root = root(state, pos);
            for (int k = 0; k < 4; k++)
                if (has(k) && at(root, state.getValue(FACING), k).equals(beside) && (!now.is(this) || now.getValue(PART) != k || now.getValue(FACING) != state.getValue(FACING))) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            return super.updateShape(state, level, ticks, pos, dir, beside, now, random);
        }
    }
}
