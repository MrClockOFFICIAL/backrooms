package net.lal.backrooms.gate;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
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
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Reality Displacement Device's blocks: twelve parts in three tiers (tools/make_gate.py draws them), and the hole itself. */
public final class GateBlocks {
    private GateBlocks() {}

    public enum Kind { RING, MAGNET, CORE, LAMP, PUMP, GENERATOR, CONDUIT, COMPUTER, TOWER, FRAME, FOOT, RAMP }

    public enum Signal implements StringRepresentable {
        OFF, GREEN, AMBER, RED;

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final BooleanProperty FORMED = BooleanProperty.create("formed"), BURNT = BooleanProperty.create("burnt"), ON = BooleanProperty.create("on");
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Signal> SIGNAL = EnumProperty.create("signal", Signal.class);

    /** The first block of a machine two blocks wide (what's in it is kept there). */
    public static final BooleanProperty MAIN = BooleanProperty.create("main");
    /** What a bolted foot holds: a scaffolding column, or the ring. */
    public static final BooleanProperty ARM = BooleanProperty.create("arm");
    public static final BooleanProperty HIGH = BooleanProperty.create("high"), LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right");
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    /** What a cable does on one side. (The first two are named as they were when this was only yes or no, so that old worlds still load.) */
    public enum Join implements StringRepresentable {
        NONE("false"), CABLE("true"), PLUG("plug");

        private final String id;

        Join(String id) { this.id = id; }

        @Override
        public String getSerializedName() { return id; }
    }

    /** Any piece of a machine. Joined by conduit, or by touching, they're one machine. */
    public abstract static class Piece extends Block {
        public final Kind kind;
        public final int tier;

        Piece(BlockBehaviour.Properties p, Kind kind, int tier) {
            super(p);
            this.kind = kind;
            this.tier = tier;
        }
    }

    public static class Ring extends Piece {
        Ring(BlockBehaviour.Properties p, int tier) {
            super(p, Kind.RING, tier);
            registerDefaultState(stateDefinition.any().setValue(FORMED, false).setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FORMED, AXIS); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(AXIS, c.getHorizontalDirection().getClockWise().getAxis()); }
    }

    /** A magnet or the core: a failure burns it out, and it has to be mended before the machine will run again. */
    public static class Burns extends Piece {
        Burns(BlockBehaviour.Properties p, Kind kind, int tier) {
            super(p, kind, tier);
            registerDefaultState(stateDefinition.any().setValue(FORMED, false).setValue(BURNT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FORMED, BURNT); }

        /** What mends one, and how many of it. */
        public Item mendedWith() { return tier == 1 ? Items.COPPER_INGOT : tier == 2 ? Items.IRON_INGOT : Items.GOLD_INGOT; }

        public int mendCost() { return kind == Kind.CORE ? 6 : 3; }

        @Override
        protected InteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player by, InteractionHand h, BlockHitResult hit) {
            if (!s.getValue(BURNT)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!(l instanceof ServerLevel L)) return InteractionResult.SUCCESS;
            if (!st.is(mendedWith()) || st.getCount() < mendCost() && !by.isCreative()) {
                by.sendOverlayMessage(Component.translatable("gate.backrooms.mend", mendCost(), Component.translatable(mendedWith().getDescriptionId())));
                return InteractionResult.SUCCESS;
            }
            st.consume(mendCost(), by);
            L.setBlock(p, s.setValue(BURNT, false), 3);
            L.playSound(null, p, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .7f, 1.2f);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            if (!s.getValue(BURNT)) return InteractionResult.PASS;
            if (!l.isClientSide()) by.sendOverlayMessage(Component.translatable("gate.backrooms.mend", mendCost(), Component.translatable(mendedWith().getDescriptionId())));
            return InteractionResult.SUCCESS;
        }
    }

    public static class Lamp extends Piece {
        private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 14, 12);

        Lamp(BlockBehaviour.Properties p, int tier) {
            super(p, Kind.LAMP, tier);
            registerDefaultState(stateDefinition.any().setValue(SIGNAL, Signal.OFF));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SIGNAL); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    }

    /** The pump (water) or the generator (fuel): filled by hand, drawn on by the machine. Two blocks wide [ANSWER 31 Dec]; the other block is to its right as you look at its front. */
    public static class Tank extends Piece implements EntityBlock {
        Tank(BlockBehaviour.Properties p, Kind kind, int tier) {
            super(p, kind, tier);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false).setValue(MAIN, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ON, MAIN); }

        /** Where its other block is, from either. */
        public static BlockPos other(BlockState s, BlockPos p) { return p.relative(s.getValue(MAIN) ? s.getValue(FACING).getCounterClockWise() : s.getValue(FACING).getClockWise()); }

        /** Its first block, from either. */
        public static BlockPos main(BlockState s, BlockPos p) { return s.getValue(MAIN) ? p : other(s, p); }

        static boolean pair(BlockState s, BlockState o) { return o.is(s.getBlock()) && o.getValue(FACING) == s.getValue(FACING) && o.getValue(MAIN) != s.getValue(MAIN); }

        /** One from before they were two blocks wide grows its other block, if there's room. */
        static boolean grow(Level l, BlockPos p) {
            BlockState s = l.getBlockState(p);
            if (!(s.getBlock() instanceof Tank)) return false;
            BlockPos q = other(s, p);
            if (pair(s, l.getBlockState(q))) return true;
            if (!s.getValue(MAIN) || !l.getBlockState(q).canBeReplaced() || !l.getFluidState(q).isEmpty()) return false;
            l.setBlock(q, s.setValue(MAIN, false), 3);
            return true;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
            BlockPos q = other(s, c.getClickedPos());
            return c.getLevel().getBlockState(q).canBeReplaced(c) && c.getLevel().getWorldBorder().isWithinBounds(q) ? s : null;
        }

        @Override
        public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) {
            super.setPlacedBy(l, p, s, by, st);
            if (!l.isClientSide()) l.setBlock(other(s, p), s.setValue(MAIN, false), 3);
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            if (np.equals(other(s, p))) {
                if (!s.getValue(MAIN) && !pair(s, ns)) return Blocks.AIR.defaultBlockState();
                if (pair(s, ns) && ns.getValue(ON) != s.getValue(ON) && !s.getValue(MAIN)) return s.setValue(ON, ns.getValue(ON));
            }
            return s;
        }

        @Override
        public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
            BlockPos m = main(s, p);
            if (!l.isClientSide() && !s.getValue(MAIN) && pair(s, l.getBlockState(m))) l.destroyBlock(m, !by.isCreative() && by.hasCorrectToolForDrops(s), by);
            return super.playerWillDestroy(l, p, s, by);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(MAIN) ? new TankEntity(p, s) : null; }

        /** Seconds of running one of these is worth, or 0. */
        public int worth(ItemStack s) {
            if (kind == Kind.PUMP) return s.is(Items.WATER_BUCKET) ? 120 : s.is(SanityItems.ALMOND_WATER) ? 60 : 0;
            if (s.is(Items.COAL) || s.is(Items.CHARCOAL)) return 30;
            if (s.is(Items.COAL_BLOCK)) return 300;
            return s.is(Items.LAVA_BUCKET) ? 400 : 0;
        }

        public int capacity() { return new int[]{600, 1200, 2400}[tier - 1]; }

        @Override
        protected InteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player by, InteractionHand h, BlockHitResult hit) {
            int w = worth(st);
            if (w == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!(l instanceof ServerLevel L) || !(L.getBlockEntity(main(s, p)) instanceof TankEntity t)) return InteractionResult.SUCCESS;
            int room = capacity() - t.left, n = Math.min(st.getMaxStackSize() == 1 ? 1 : by.isShiftKeyDown() ? st.getCount() : 1, (room + w - 1) / w);
            if (room <= 0 || n <= 0) { t.say(by, "full"); return InteractionResult.SUCCESS; }
            ItemStack back = st.is(Items.WATER_BUCKET) || st.is(Items.LAVA_BUCKET) ? new ItemStack(Items.BUCKET) : st.is(SanityItems.ALMOND_WATER) ? new ItemStack(Items.GLASS_BOTTLE, n) : ItemStack.EMPTY;
            st.consume(n, by);
            if (!by.isCreative() && !back.isEmpty()) by.getInventory().placeItemBackInInventory(back, Prediction.SERVER_ONLY);
            t.fill(n * w);
            L.playSound(null, p, kind == Kind.PUMP ? SoundEvents.BUCKET_EMPTY : SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, .6f, .9f);
            t.say(by, "level");
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            if (l.getBlockEntity(main(s, p)) instanceof TankEntity t && !l.isClientSide()) t.say(by, "level");
            return InteractionResult.SUCCESS;
        }
    }

    public static class TankEntity extends BlockEntity {
        /** Seconds of running left in it. */
        public int left;
        /** What its second gauge shows, 0 to 100. */
        public int load;
        private int told = -1;
        /** On the client: how far round its wheels are, how fast they're going, and when that was worked out. */
        public double turned, rate, looked;

        public TankEntity(BlockPos p, BlockState s) { super(TANK, p, s); }

        public int capacity() { return getBlockState().getBlock() instanceof Tank t ? t.capacity() : 600; }

        public void fill(int n) { left = Math.min(capacity(), left + n); setChanged(); tell(load); }

        /** Its gauges follow what's in it: told to whoever can see, when it has changed enough to move a needle. */
        void tell(int now) {
            int k = left * 60 / Math.max(1, capacity()) * 1000 + now / 4;
            load = now;
            if (k == told || level == null || level.isClientSide()) return;
            told = k;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() { return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this); }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider r) { return saveCustomOnly(r); }

        public boolean draw() {
            if (left <= 0) return false;
            left--;
            setChanged();
            return true;
        }

        void say(Player p, String k) {
            String what = getBlockState().getBlock() instanceof Tank t && t.kind == Kind.PUMP ? "pump" : "generator";
            p.sendOverlayMessage(Component.translatable("gate.backrooms." + what + "." + k, left / 60, left % 60, capacity() / 60));
        }

        @Override
        protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putInt("left", left); o.putInt("load", load); }

        @Override
        protected void loadAdditional(ValueInput i) { super.loadAdditional(i); left = i.getIntOr("left", 0); load = i.getIntOr("load", 0); }
    }

    /** Cables along the floor, with a plug where one meets anything that isn't cable [ANSWER 31 Dec]. */
    public static class Conduit extends Piece {
        public static final Map<Direction, EnumProperty<Join>> SIDES = new EnumMap<>(Direction.class);
        public static final BooleanProperty UP = BlockStateProperties.UP, DOWN = BlockStateProperties.DOWN;
        private static final Map<Direction, VoxelShape> ARM_SHAPE = new EnumMap<>(Direction.class);
        static {
            for (Direction d : Direction.Plane.HORIZONTAL) SIDES.put(d, EnumProperty.create(d.getSerializedName(), Join.class));
            ARM_SHAPE.put(Direction.NORTH, Block.box(4, 0, 0, 12, 3, 4));
            ARM_SHAPE.put(Direction.SOUTH, Block.box(4, 0, 12, 12, 3, 16));
            ARM_SHAPE.put(Direction.WEST, Block.box(0, 0, 4, 4, 3, 12));
            ARM_SHAPE.put(Direction.EAST, Block.box(12, 0, 4, 16, 3, 12));
        }

        Conduit(BlockBehaviour.Properties p, int tier) {
            super(p, Kind.CONDUIT, tier);
            BlockState s = stateDefinition.any().setValue(UP, false).setValue(DOWN, false);
            for (EnumProperty<Join> e : SIDES.values()) s = s.setValue(e, Join.NONE);
            registerDefaultState(s);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(UP, DOWN);
            for (EnumProperty<Join> e : SIDES.values()) b.add(e);
        }

        private static BlockState with(BlockState s, Direction d, BlockState n) {
            boolean piece = n.getBlock() instanceof Piece;
            if (d == Direction.UP) return s.setValue(UP, piece);
            if (d == Direction.DOWN) return s.setValue(DOWN, piece);
            return s.setValue(SIDES.get(d), !piece || n.getBlock() instanceof Ramp ? Join.NONE : n.getBlock() instanceof Conduit ? Join.CABLE : Join.PLUG);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState();
            for (Direction d : Direction.values()) s = with(s, d, c.getLevel().getBlockState(c.getClickedPos().relative(d)));
            return s;
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) { return with(s, d, ns); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            VoxelShape v = Block.box(4, 0, 4, 12, s.getValue(UP) ? 16 : 3, 12);
            for (Direction d : Direction.Plane.HORIZONTAL) if (s.getValue(SIDES.get(d)) != Join.NONE) v = Shapes.or(v, ARM_SHAPE.get(d));
            return v;
        }
    }

    /** A coil tower, four blocks tall. The ring runs without them; with one standing each side, the field's easier to hold [ANSWER 31 Dec]. */
    public static class Tower extends Piece implements EntityBlock {
        private static final VoxelShape BASE = Block.box(1, 0, 1, 15, 16, 15), MAST = Block.box(2, 0, 2, 14, 16, 14), TOP = Block.box(2, 0, 2, 14, 14, 14);

        Tower(BlockBehaviour.Properties p, int tier) {
            super(p, Kind.TOWER, tier);
            registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(ON, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART, ON); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            for (int k = 1; k <= 3; k++) if (!c.getLevel().getBlockState(c.getClickedPos().above(k)).canBeReplaced(c)) return null;
            return c.getClickedPos().getY() + 3 > c.getLevel().getMaxY() ? null : defaultBlockState();
        }

        @Override
        public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) { if (!l.isClientSide()) stand(l, p, s); }

        /** The rest of it, on its base. */
        static void stand(Level l, BlockPos p, BlockState s) { for (int k = 1; k <= 3; k++) l.setBlock(p.above(k), s.setValue(PART, k), 3); }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            int k = s.getValue(PART);
            if (d == Direction.UP && k < 3 && !(ns.is(this) && ns.getValue(PART) == k + 1) || d == Direction.DOWN && k > 0 && !(ns.is(this) && ns.getValue(PART) == k - 1)) return Blocks.AIR.defaultBlockState();
            return s;
        }

        @Override
        public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
            BlockPos b = p.below(s.getValue(PART));
            if (!l.isClientSide() && s.getValue(PART) > 0 && l.getBlockState(b).is(this)) l.destroyBlock(b, !by.isCreative() && by.hasCorrectToolForDrops(s), by);
            return super.playerWillDestroy(l, p, s, by);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(PART) == 0 ? BASE : s.getValue(PART) == 3 ? TOP : MAST; }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(PART) == 0 ? new TowerEntity(p, s) : null; }
    }

    /** Only there to be drawn: its coils turn. */
    public static class TowerEntity extends BlockEntity {
        public double turned, rate, looked;

        public TowerEntity(BlockPos p, BlockState s) { super(TOWER_TYPE, p, s); }
    }

    /** One block of scaffolding. The ring won't start until a column of it stands each side, bolted down [ANSWER 31 Dec, not Rec.]. */
    public static class Frame extends Piece {
        Frame(BlockBehaviour.Properties p, int tier) { super(p, Kind.FRAME, tier); }
    }

    /** A foot bolted to the floor, against the ring or against a column of scaffolding: it faces what it holds. */
    public static class Foot extends Piece {
        private static final Map<Direction, VoxelShape> SHAPE = new EnumMap<>(Direction.class);
        static {
            SHAPE.put(Direction.NORTH, Shapes.or(Block.box(1, 0, 4, 15, 2, 16), Block.box(3, 2, 4, 13, 15, 8)));
            SHAPE.put(Direction.SOUTH, Shapes.or(Block.box(1, 0, 0, 15, 2, 12), Block.box(3, 2, 8, 13, 15, 12)));
            SHAPE.put(Direction.WEST, Shapes.or(Block.box(4, 0, 1, 16, 2, 15), Block.box(4, 2, 3, 8, 15, 13)));
            SHAPE.put(Direction.EAST, Shapes.or(Block.box(0, 0, 1, 12, 2, 15), Block.box(8, 2, 3, 12, 15, 13)));
        }

        Foot(BlockBehaviour.Properties p, int tier) {
            super(p, Kind.FOOT, tier);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ARM, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ARM); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f = c.getHorizontalDirection();
            for (Direction d : new Direction[]{f, f.getClockWise(), f.getCounterClockWise(), f.getOpposite()}) if (c.getLevel().getBlockState(c.getClickedPos().relative(d)).getBlock() instanceof Piece b && (b.kind == Kind.FRAME || b.kind.ordinal() <= Kind.CORE.ordinal())) { f = d; break; }
            return defaultBlockState().setValue(FACING, f).setValue(ARM, c.getLevel().getBlockState(c.getClickedPos().relative(f)).getBlock() instanceof Frame);
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) { return d == s.getValue(FACING) ? s.setValue(ARM, ns.getBlock() instanceof Frame) : s; }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE.get(s.getValue(FACING)); }
    }

    /** A ramp up to the opening: two blocks long, one high, with a rail along each open side. It isn't checked for: a ring's no less bolted down without one [DEFAULT]. */
    public static class Ramp extends Piece {
        private static final Map<Direction, VoxelShape[]> SHAPE = new EnumMap<>(Direction.class);
        static {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                VoxelShape low = Shapes.empty(), high = Shapes.empty();
                for (int k = 0; k < 8; k++) {                                          // (steps too small to feel, going up the way it faces)
                    low = Shapes.or(low, strip(d, k * 2, k + 1));
                    high = Shapes.or(high, strip(d, k * 2, k + 9));
                }
                SHAPE.put(d, new VoxelShape[]{low.optimize(), high.optimize(), side(d.getCounterClockWise()), side(d.getClockWise())});
            }
        }

        private static VoxelShape strip(Direction up, int from, int h) {
            return switch (up) {
                case NORTH -> Block.box(0, 0, 14 - from, 16, h, 16 - from);
                case SOUTH -> Block.box(0, 0, from, 16, h, from + 2);
                case WEST -> Block.box(14 - from, 0, 0, 16 - from, h, 16);
                default -> Block.box(from, 0, 0, from + 2, h, 16);
            };
        }

        private static VoxelShape side(Direction d) {
            return switch (d) {
                case NORTH -> Block.box(0, 0, 0, 16, 16, 1);
                case SOUTH -> Block.box(0, 0, 15, 16, 16, 16);
                case WEST -> Block.box(0, 0, 0, 1, 16, 16);
                default -> Block.box(15, 0, 0, 16, 16, 16);
            };
        }

        Ramp(BlockBehaviour.Properties p, int tier) {
            super(p, Kind.RAMP, tier);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HIGH, false).setValue(LEFT, true).setValue(RIGHT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HIGH, LEFT, RIGHT); }

        private static boolean along(BlockState s, BlockState n) { return n.getBlock() instanceof Ramp && n.getValue(FACING) == s.getValue(FACING); }

        private static BlockState with(BlockState s, Direction d, BlockState n) {
            Direction f = s.getValue(FACING);
            if (d == f.getOpposite()) return s.setValue(HIGH, along(s, n) && !n.getValue(HIGH));
            if (d == f.getCounterClockWise()) return s.setValue(LEFT, !along(s, n));
            return d == f.getClockWise() ? s.setValue(RIGHT, !along(s, n)) : s;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState().setValue(FACING, c.getHorizontalDirection());
            for (Direction d : Direction.Plane.HORIZONTAL) s = with(s, d, c.getLevel().getBlockState(c.getClickedPos().relative(d)));
            return s;
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) { return with(s, d, ns); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            VoxelShape[] v = SHAPE.get(s.getValue(FACING));
            VoxelShape o = v[s.getValue(HIGH) ? 1 : 0];
            if (s.getValue(LEFT)) o = Shapes.or(o, v[2]);
            return s.getValue(RIGHT) ? Shapes.or(o, v[3]) : o;
        }
    }

    public static class Computer extends Piece implements EntityBlock {
        Computer(BlockBehaviour.Properties p, int tier) {
            super(p, Kind.COMPUTER, tier);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new GateMachine(p, s); }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
            return l.isClientSide() || type != MACHINE ? null : (BlockEntityTicker<T>) (BlockEntityTicker<GateMachine>) GateMachine::tick;
        }

        @Override
        protected InteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player by, InteractionHand h, BlockHitResult hit) {
            if (net.lal.backrooms.cassette.Cassettes.isTape(st)) {
                if (!l.isClientSide() && l.getBlockEntity(p) instanceof GateMachine m && !m.drive().insert(st)) by.sendOverlayMessage(Component.translatable("cassette.backrooms.drive_full"));
                return InteractionResult.SUCCESS;
            }
            if (st.is(net.minecraft.world.item.Items.PAPER)) { if (by instanceof ServerPlayer q) net.lal.backrooms.rdd.CellReports.ask(q, p, st); return InteractionResult.SUCCESS; }
            if (!st.is(GateTravel.SAMPLES)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (by instanceof ServerPlayer q && GateTravel.sample(q, st)) l.playSound(null, p, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, .6f, 1.3f);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            if (by instanceof ServerPlayer q && l.getBlockEntity(p) instanceof GateMachine m) {
                if (q.isShiftKeyDown() && !m.drive().cassette().isEmpty()) m.drive().eject(q);          // sneaking: the tape out
                else m.show(q);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** The far end of a hole: nothing to touch, only something to see (and it's gone when the hole is). */
    public static class Far extends Block implements EntityBlock {
        public Far(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new FarEntity(p, s); }
    }

    public static class FarEntity extends BlockEntity {
        public FarEntity(BlockPos p, BlockState s) { super(FAR_TYPE, p, s); }
    }

    public static final Piece[][] ALL = new Piece[Kind.values().length][3];
    static {
        MapColor[] c = {MapColor.COLOR_ORANGE, MapColor.COLOR_GRAY, MapColor.COLOR_BLACK};
        for (int i = 0; i < 3; i++) {
            final int t = i + 1;
            java.util.function.Supplier<BlockBehaviour.Properties> m = () -> BlockBehaviour.Properties.of().mapColor(c[t - 1]).sound(t == 1 ? SoundType.COPPER : SoundType.METAL)
                    .strength(3f + t, 6f).requiresCorrectToolForDrops();
            put(Kind.RING, t, p -> new Ring(p, t), m.get().noOcclusion());
            put(Kind.MAGNET, t, p -> new Burns(p, Kind.MAGNET, t), m.get().noOcclusion());
            put(Kind.CORE, t, p -> new Burns(p, Kind.CORE, t), m.get().noOcclusion().lightLevel(s -> s.getValue(BURNT) ? 0 : 7));
            put(Kind.LAMP, t, p -> new Lamp(p, t), m.get().noOcclusion().lightLevel(s -> s.getValue(SIGNAL) == Signal.OFF ? 0 : 9));
            put(Kind.PUMP, t, p -> new Tank(p, Kind.PUMP, t), m.get().noOcclusion());
            put(Kind.GENERATOR, t, p -> new Tank(p, Kind.GENERATOR, t), m.get().noOcclusion().lightLevel(s -> s.getValue(ON) ? 11 : 0));
            put(Kind.CONDUIT, t, p -> new Conduit(p, t), m.get().strength(1f).noOcclusion());
            put(Kind.COMPUTER, t, p -> new Computer(p, t), m.get().noOcclusion().lightLevel(s -> 6));
            put(Kind.TOWER, t, p -> new Tower(p, t), m.get().noOcclusion().lightLevel(s -> s.getValue(ON) && s.getValue(PART) == 3 ? 9 : 0));
            put(Kind.FRAME, t, p -> new Frame(p, t), m.get().strength(1.5f, 6).noOcclusion());
            put(Kind.FOOT, t, p -> new Foot(p, t), m.get().strength(2f, 6).noOcclusion());
            put(Kind.RAMP, t, p -> new Ramp(p, t), m.get().strength(1.5f, 6).noOcclusion());
        }
    }

    private static void put(Kind k, int t, java.util.function.Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties p) {
        ALL[k.ordinal()][t - 1] = (Piece) BackroomsMod.register("gate_" + k.name().toLowerCase(java.util.Locale.ROOT) + "_" + t, make, p);
    }

    public static Piece of(Kind k, int tier) { return ALL[k.ordinal()][tier - 1]; }

    public static final Block FAR = BackroomsMod.register("gate_far", Far::new,
            BackroomsMod.indestructible(MapColor.COLOR_BLACK, SoundType.AMETHYST).noCollision().noOcclusion().replaceable());

    private static <T extends BlockEntity> BlockEntityType<T> type(String id, BlockEntityType.BlockEntitySupplier<T> make, Block... on) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id), new BlockEntityType<>(make, Set.of(on)));
    }

    public static final BlockEntityType<TankEntity> TANK = type("gate_tank", TankEntity::new, of(Kind.PUMP, 1), of(Kind.PUMP, 2), of(Kind.PUMP, 3), of(Kind.GENERATOR, 1), of(Kind.GENERATOR, 2), of(Kind.GENERATOR, 3));
    public static final BlockEntityType<GateMachine> MACHINE = type("gate_machine", GateMachine::new, ALL[Kind.COMPUTER.ordinal()]);
    public static final BlockEntityType<TowerEntity> TOWER_TYPE = type("gate_tower", TowerEntity::new, ALL[Kind.TOWER.ordinal()]);
    public static final BlockEntityType<FarEntity> FAR_TYPE = type("gate_far", FarEntity::new, FAR);

    public static void init() {}
}
