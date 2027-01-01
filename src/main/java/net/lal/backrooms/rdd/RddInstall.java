package net.lal.backrooms.rdd;

import java.util.EnumMap;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The installation round a device: floor wiring that joins its parts, the two electromagnetic towers that hold its field, and
 * the research computer's monitor and keyboard (the computer interface part is the computer's tower).
 */
public final class RddInstall {
    private RddInstall() {}

    /** Anything a floor wire joins up to (as well as every part of a device). */
    public interface Wired {}

    static boolean wired(BlockState s) {
        return s.getBlock() instanceof Wired || s.getBlock() instanceof RddBlocks.PartOf;
    }

    static Block block(String id, java.util.function.Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties props, Rarity rarity) {
        Identifier rid = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id);
        ResourceKey<Block> bkey = ResourceKey.create(Registries.BLOCK, rid);
        Block b = Registry.register(BuiltInRegistries.BLOCK, bkey, make.apply(props.setId(bkey)));
        ResourceKey<Item> ikey = ResourceKey.create(Registries.ITEM, rid);
        Registry.register(BuiltInRegistries.ITEM, ikey, new BlockItem(b, Rdd.lore(new Item.Properties(), id).rarity(rarity).setId(ikey).useBlockDescriptionPrefix()));
        return b;
    }

    // ---------------------------------------------------------------- floor wiring

    /** A thick insulated cable lying on the floor, joining up with its neighbours and with whatever machinery it runs into. */
    public static class Wire extends Block implements Wired {
        public static final Map<Direction, BooleanProperty> SIDES = new EnumMap<>(Map.of(Direction.NORTH, BlockStateProperties.NORTH,
                Direction.SOUTH, BlockStateProperties.SOUTH, Direction.EAST, BlockStateProperties.EAST, Direction.WEST, BlockStateProperties.WEST));
        static final VoxelShape CORE = Block.box(5, 0, 5, 11, 3, 11);
        static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Map.of(
                Direction.NORTH, Block.box(5.5, 0, 0, 10.5, 2.5, 5), Direction.SOUTH, Block.box(5.5, 0, 11, 10.5, 2.5, 16),
                Direction.WEST, Block.box(0, 0, 5.5, 5, 2.5, 10.5), Direction.EAST, Block.box(11, 0, 5.5, 16, 2.5, 10.5)));

        public Wire(BlockBehaviour.Properties p) {
            super(p);
            BlockState s = stateDefinition.any();
            for (BooleanProperty b : SIDES.values()) s = s.setValue(b, false);
            registerDefaultState(s);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            for (BooleanProperty p : SIDES.values()) b.add(p);
        }

        BlockState connect(BlockState s, LevelReader l, BlockPos pos) {
            for (Direction d : SIDES.keySet()) s = s.setValue(SIDES.get(d), wired(l.getBlockState(pos.relative(d))));
            return s;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return connect(defaultBlockState(), ctx.getLevel(), ctx.getClickedPos());
        }

        /** Joined up with whatever's round it now (for building by hand, as the tests do). */
        public BlockState connectTest(LevelReader l, BlockPos p) {
            return connect(defaultBlockState(), l, p);
        }

        @Override
        protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
            return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP);
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            if (d == Direction.DOWN && !canSurvive(s, l, p)) return Blocks.AIR.defaultBlockState();
            if (SIDES.containsKey(d)) return s.setValue(SIDES.get(d), wired(ns));
            return s;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            VoxelShape v = CORE;
            for (Direction d : SIDES.keySet()) if (s.getValue(SIDES.get(d))) v = Shapes.or(v, ARMS.get(d));
            return v;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }
    }

    /** Three looks: black rubber, yellow-and-black hazard sleeve, grey braided armour. */
    public static final String[] WIRE_LOOKS = {"rdd_wire", "rdd_wire_hazard", "rdd_wire_braided"};
    public static final Block[] WIRE = new Block[3];
    static {
        for (int i = 0; i < 3; i++)
            WIRE[i] = block(WIRE_LOOKS[i], Wire::new, BlockBehaviour.Properties.of().mapColor(i == 1 ? MapColor.COLOR_YELLOW : i == 2 ? MapColor.COLOR_GRAY : MapColor.COLOR_BLACK)
                    .sound(SoundType.WOOL).strength(0.3f).noOcclusion().pushReaction(PushReaction.POPPED), Rarity.COMMON);
    }

    // ---------------------------------------------------------------- the electromagnetic towers

    /**
     * A field generator: four blocks tall (a steel base, two coil stacks, a crown with its warning lamps and emitter), placed and
     * broken as one. The base holds its state for drawing: how hard it's driven and how strong its field is.
     */
    public static class Tower extends BaseEntityBlock implements Wired {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        static final VoxelShape BASE = Block.box(1, 0, 1, 15, 16, 15), MAST = Block.box(3, 0, 3, 13, 16, 13), TOP = Block.box(2, 0, 2, 14, 12, 14);

        public Tower(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH));
        }


        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(PART, FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockPos p = ctx.getClickedPos();
            Level l = ctx.getLevel();
            for (int k = 1; k <= 3; k++) if (!l.getBlockState(p.above(k)).canBeReplaced(ctx)) return null;
            if (p.getY() + 3 >= l.getMaxY()) return null;
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack stack) {
            for (int k = 1; k <= 3; k++) l.setBlock(p.above(k), s.setValue(PART, k), Block.UPDATE_ALL);
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            int part = s.getValue(PART);
            if (d == Direction.UP && part < 3 && !(ns.is(this) && ns.getValue(PART) == part + 1)) return Blocks.AIR.defaultBlockState();
            if (d == Direction.DOWN && part > 0 && !(ns.is(this) && ns.getValue(PART) == part - 1)) return Blocks.AIR.defaultBlockState();
            return s;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return switch (s.getValue(PART)) {
                case 0 -> BASE;
                case 3 -> TOP;
                default -> MAST;
            };
        }

        @Override
        protected RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(PART) == 0 ? new TowerEntity(pos, state) : null;
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (s.getValue(PART) != 3 || !(l.getBlockEntity(p.below(3)) instanceof TowerEntity te) || te.power <= 0) return;
            if (r.nextInt(te.overload ? 2 : te.power > 66 ? 4 : 9) != 0) return;
            l.addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, p.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.7, p.getY() + 0.7 + r.nextDouble() * 0.4,
                    p.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.7, (r.nextDouble() - 0.5) * 0.2, 0.05, (r.nextDouble() - 0.5) * 0.2);
        }

        /** The tower's base, from any of its blocks. */
        public static BlockPos base(BlockState s, BlockPos p) {
            return p.below(s.getValue(PART));
        }
    }

    /** What a tower shows: off, or driven (power %, field %, the stage the machine's in), and which way its ring is. */
    public static class TowerEntity extends BlockEntity {
        public int power, field, stage;
        public boolean overload;
        /** The middle of the ring it holds, relative to the tower's base (0 when it isn't part of a machine). */
        public int rx, ry, rz;

        public TowerEntity(BlockPos pos, BlockState state) {
            super(TOWER_ENTITY, pos, state);
        }

        /** Set by the machine it's part of, about once a second, or when anything changes. */
        public void drive(int power, int field, int stage, boolean overload, BlockPos ringCentre) {
            int nx = ringCentre == null ? 0 : ringCentre.getX() - worldPosition.getX(), ny = ringCentre == null ? 0 : ringCentre.getY() - worldPosition.getY(),
                    nz = ringCentre == null ? 0 : ringCentre.getZ() - worldPosition.getZ();
            if (power == this.power && field == this.field && stage == this.stage && overload == this.overload && nx == rx && ny == ry && nz == rz) return;
            this.power = power;
            this.field = field;
            this.stage = stage;
            this.overload = overload;
            rx = nx;
            ry = ny;
            rz = nz;
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        public boolean linked() {
            return rx != 0 || ry != 0 || rz != 0;
        }

        @Override
        protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putInt("power", power);
            out.putInt("field", field);
            out.putInt("stage", stage);
            out.putBoolean("overload", overload);
            out.putInt("rx", rx);
            out.putInt("ry", ry);
            out.putInt("rz", rz);
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            power = in.getIntOr("power", 0);
            field = in.getIntOr("field", 0);
            stage = in.getIntOr("stage", 0);
            overload = in.getBooleanOr("overload", false);
            rx = in.getIntOr("rx", 0);
            ry = in.getIntOr("ry", 0);
            rz = in.getIntOr("rz", 0);
        }

        @Override
        public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }
    }

    public static final Block TOWER = block("rdd_magnet_tower", Tower::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL)
            .strength(5f, 8f).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
            .lightLevel(s -> s.getValue(Tower.PART) == 3 ? 6 : 0), Rarity.UNCOMMON);

    public static final BlockEntityType<TowerEntity> TOWER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rdd_magnet_tower"), new BlockEntityType<>(TowerEntity::new, java.util.Set.of(TOWER)));

    // ---------------------------------------------------------------- the ring's cradle

    /**
     * A piece of the cradle that holds a ring up: a steel girder bracket on the floor. Eight of them, in front of and behind the ring's
     * lower curve, and the cradle locks together (the blocks hide, and the machine draws the whole cradle, in its ring's build).
     */
    public static class RingFrame extends HorizontalDirectionalBlock {
        public RingFrame(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RddBlocks.FORMED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, RddBlocks.FORMED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected RenderShape getRenderShape(BlockState s) {
            return s.getValue(RddBlocks.FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);
    }

    public static final Block RING_FRAME = block("rdd_ring_frame", RingFrame::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL)
            .strength(4f, 6f).requiresCorrectToolForDrops().noOcclusion(), Rarity.COMMON);

    // ---------------------------------------------------------------- the research computer: monitor and keyboard

    /** The computer interface (the computer's tower) this monitor or keyboard sits by: within two blocks. */
    public static BlockPos computerNear(Level l, BlockPos p) {
        BlockPos best = null;
        double bd = 99;
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, -2, -2), p.offset(2, 2, 2)))
            if (l.getBlockEntity(q) instanceof RddController || l.getBlockEntity(q) instanceof net.lal.backrooms.gate.GateMachine) {
                double d = q.distSqr(p);
                if (d < bd) { bd = d; best = q.immutable(); }
            }
        return best;
    }

    /** A chunky beige CRT on a swivel foot; the keyboard is a slab of beige keys. Either one wakes the computer. */
    public static class Terminal extends HorizontalDirectionalBlock implements Wired {
        public static final BooleanProperty ON = BooleanProperty.create("on");
        final VoxelShape[] shapes;

        public Terminal(BlockBehaviour.Properties p, VoxelShape ns, VoxelShape ew) {
            super(p);
            shapes = new VoxelShape[]{ns, ew};
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false));
        }


        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, ON);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes[s.getValue(FACING).getAxis() == Direction.Axis.Z ? 0 : 1];
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player player, BlockHitResult hit) {
            if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
            BlockPos c = computerNear(l, p);
            if (c == null) {
                sp.sendOverlayMessage(Component.translatable("rdd.backrooms.terminal.no_computer"));
                return InteractionResult.SUCCESS;
            }
            RddController.Desk.open(sp, c);
            screens(l, c, true);
            return InteractionResult.SUCCESS;
        }
    }

    public static final Block MONITOR = block("rdd_monitor", p -> new Terminal(p, Block.box(2, 0, 2, 14, 13, 14), Block.box(2, 0, 2, 14, 13, 14)),
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.METAL).strength(2f).noOcclusion()
                    .lightLevel(s -> s.getValue(Terminal.ON) ? 7 : 0), Rarity.UNCOMMON);
    public static final Block KEYBOARD = block("rdd_keyboard", p -> new Terminal(p, Block.box(1, 0, 4, 15, 2, 12), Block.box(4, 0, 1, 12, 2, 15)),
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.STONE).strength(1f).noOcclusion(), Rarity.UNCOMMON);

    /** Switches the monitors near a computer on or off (when its screen is opened or closed, or it's powered down). */
    public static void screens(Level l, BlockPos computer, boolean on) {
        for (BlockPos q : BlockPos.betweenClosed(computer.offset(-2, -2, -2), computer.offset(2, 2, 2))) {
            BlockState s = l.getBlockState(q);
            if (s.is(MONITOR) && s.getValue(Terminal.ON) != on) l.setBlock(q, s.setValue(Terminal.ON, on), Block.UPDATE_CLIENTS);
        }
    }

    public static void init() {}
}
