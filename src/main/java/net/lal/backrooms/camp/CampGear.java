package net.lal.backrooms.camp;

import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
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

/**
 * A camp's things: the sleeping bag, the stash (a footlocker that really holds things), the lights (a battery
 * lantern, a candle in a jar, a tin-can stove, chem lights, a burning flare, fairy lights strung between
 * walls), the tripwire rope (and the rope that hangs down to climb), and a board of nails to step on.
 */
public final class CampGear {
    private CampGear() {}

    /** A block with no item of its own (it's put down by an item: a rope, a string of lights, a thrown flare). */
    public static Block bare(String name, java.util.function.Function<BlockBehaviour.Properties, Block> f, BlockBehaviour.Properties p) {
        net.minecraft.resources.ResourceKey<Block> key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.BLOCK, key, f.apply(p.setId(key)));
    }

    private static BlockBehaviour.Properties soft(MapColor c, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> s) {
        return BlockBehaviour.Properties.of().mapColor(c).sound(s).strength(0.4f, 1.0f).noOcclusion();
    }

    // ------------------------------------------------------------------ the sleeping bag

    /**
     * A sleeping bag, two blocks long. Lie down in it: it's where you wake up if you die, and resting in it
     * brings your sanity back. But you sleep; time passes; and you don't always wake up alone.
     */
    public static class SleepingBag extends AbstractBedBlock {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);

        public SleepingBag(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected EnvironmentAttribute<BedRule> getBedEnvironmentAttribute() {
            return EnvironmentAttributes.STRAW_BED_RULE;
        }

        /** In the backrooms there's no day or night: you can always lie down in it, and it always keeps your spawn. */
        private static final BedRule ANY_TIME = new BedRule(BedRule.Rule.ALWAYS, BedRule.Rule.ALWAYS, false, false, java.util.Optional.empty());

        @Override
        public BedRule getBedRule(Level level, BlockPos pos) {
            return ANY_TIME;
        }

        @Override
        protected InteractionResult destroyOnUse(BlockState s, Level l, BlockPos p, Player pl) {
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void destroyOnLeave(Level l, BlockPos p) {}

        @Override
        public java.util.OptionalDouble getSleepHeight(BlockState s, Level l, BlockPos p) {
            return java.util.OptionalDouble.of(0.15);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
            BlockPos head = state.getValue(PART) == BedPart.HEAD ? pos : pos.relative(state.getValue(FACING));
            Camps.lieDown(server, sp, head);
            return InteractionResult.SUCCESS;
        }
    }

    // ------------------------------------------------------------------ the stash

    /** A battered steel footlocker, strapped with rope and tape: 27 slots, and it keeps what you put in it. */
    public static class Stash extends BaseEntityBlock {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
        private static final java.util.Map<Direction, VoxelShape> SHAPES = CampBlocks.turned(new double[]{1, 0, 3, 15, 10, 13});

        public Stash(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, OPEN);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES.get(s.getValue(FACING));
        }

        @Override
        protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
            return s.setValue(FACING, r.rotate(s.getValue(FACING)));
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new StashEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server && server.getBlockEntity(pos) instanceof StashEntity be) {
                player.openMenu(be);
                if (!state.getValue(OPEN)) {
                    server.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_CLIENTS);
                    server.playSound(null, pos, CampSounds.STASH_OPEN, SoundSource.BLOCKS, 0.8f, 0.9f + server.getRandom().nextFloat() * 0.2f);
                }
                server.scheduleTick(pos, this, 10);
            }
            return InteractionResult.SUCCESS;
        }

        /** Shuts itself again once nobody's looking in it. */
        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
            if (!state.getValue(OPEN)) return;
            boolean someone = false;
            for (Player p : level.players())
                if (p.containerMenu instanceof ChestMenu m && m.getContainer() == level.getBlockEntity(pos)) someone = true;
            if (someone) level.scheduleTick(pos, this, 10);
            else {
                level.setBlock(pos, state.setValue(OPEN, false), Block.UPDATE_CLIENTS);
                level.playSound(null, pos, CampSounds.STASH_CLOSE, SoundSource.BLOCKS, 0.8f, 0.9f + r.nextFloat() * 0.2f);
            }
        }
    }

    public static class StashEntity extends RandomizableContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

        public StashEntity(BlockPos pos, BlockState state) {
            super(STASH_ENTITY, pos, state);
        }

        @Override
        protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            if (!trySaveLootTable(out)) ContainerHelper.saveAllItems(out, items);
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            if (!tryLoadLootTable(in)) ContainerHelper.loadAllItems(in, items);
        }

        @Override
        public int getContainerSize() {
            return 27;
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> list) {
            items = list;
        }

        @Override
        protected Component getDefaultName() {
            return Component.literal("Camp Stash");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return ChestMenu.threeRows(id, inv, this);
        }
    }

    // ------------------------------------------------------------------ lights

    /** Something small that sits on the floor and burns (a candle in a jar, a tin-can stove): flickers, smokes. */
    public static class Burner extends DecorBlock {
        private final boolean stove;

        public Burner(BlockBehaviour.Properties p, boolean stove, double w, double h) {
            super(p, 8 - w, 0, 8 - w, 8 + w, h, 8 + w);
            this.stove = stove;
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            double y = stove ? 0.55 : 0.5;
            if (r.nextInt(stove ? 1 : 3) == 0)
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * (stove ? 0.2 : 0.02), pos.getY() + y, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * (stove ? 0.2 : 0.02), 0, 0.01, 0);
            if (r.nextInt(5) == 0) level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + y + 0.3, pos.getZ() + 0.5, 0, 0.02, 0);
            if (stove && r.nextInt(30) == 0)
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, CampSounds.STOVE, SoundSource.BLOCKS, 0.5f, 0.9f + r.nextFloat() * 0.2f, false);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return stove ? super.getCollisionShape(s, l, p, c) : Shapes.empty();
        }
    }

    /** A chem light: a coloured stick cracked and dropped on the floor, or stuck to a wall or ceiling. Glows for good. */
    public static class ChemLight extends net.minecraft.world.level.block.DirectionalBlock {
        private static final java.util.Map<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(Direction.class);

        static {
            SHAPES.put(Direction.DOWN, Block.box(3, 0, 6, 13, 2, 10));
            SHAPES.put(Direction.UP, Block.box(3, 14, 6, 13, 16, 10));
            SHAPES.put(Direction.NORTH, Block.box(6, 3, 0, 10, 13, 2));
            SHAPES.put(Direction.SOUTH, Block.box(6, 3, 14, 10, 13, 16));
            SHAPES.put(Direction.WEST, Block.box(0, 3, 6, 2, 13, 10));
            SHAPES.put(Direction.EAST, Block.box(14, 3, 6, 16, 13, 10));
        }

        public ChemLight(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES.get(s.getValue(FACING));
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }
    }

    /** A road flare, burning where it landed: bright red, hissing, smoking, for a minute; then it's a dead stub. */
    public static class Flare extends DecorBlock.Ghost {
        public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 6);
        private static final DustParticleOptions RED = new DustParticleOptions(0xFF3020, 1.2f);

        public Flare(BlockBehaviour.Properties p) {
            super(p, 4, 0, 7, 12, 2, 9);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AGE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, AGE);
        }

        public static boolean burning(BlockState s) {
            return s.getValue(AGE) < 6;
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide() && burning(state) && !old.is(this)) level.scheduleTick(pos, this, 200);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
            if (!burning(state)) return;
            int a = state.getValue(AGE) + 1;
            level.setBlock(pos, state.setValue(AGE, a), Block.UPDATE_ALL);
            if (a < 6) {
                level.scheduleTick(pos, this, 200);
                level.playSound(null, pos, CampSounds.FLARE_HISS, SoundSource.BLOCKS, 0.6f, 0.9f + r.nextFloat() * 0.2f);
            } else level.playSound(null, pos, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.4f);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (!burning(s)) return;
            double x = pos.getX() + 0.5, y = pos.getY() + 0.12, z = pos.getZ() + 0.5;
            Direction f = s.getValue(FACING);
            x += f.getStepX() * 0.25;
            z += f.getStepZ() * 0.25;
            for (int i = 0; i < 3; i++) level.addParticle(RED, x + (r.nextDouble() - 0.5) * 0.15, y + r.nextDouble() * 0.2, z + (r.nextDouble() - 0.5) * 0.15, 0, 0.05, 0);
            if (r.nextInt(2) == 0) level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.2, z, 0, 0.04, 0);
            if (r.nextInt(4) == 0) level.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0);
        }
    }

    /** A string along x or z, wall to wall: fairy lights, or a tripwire. */
    public static class Line extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape X = Block.box(0, 6, 7, 16, 9, 9), Z = Block.box(7, 6, 0, 9, 9, 16);

        public Line(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? X : Z;
        }

        @Override
        protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
            return r == net.minecraft.world.level.block.Rotation.CLOCKWISE_90 || r == net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90
                    ? s.setValue(AXIS, s.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : s;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }
    }

    /**
     * A tripwire: rope pulled tight across a passage, ankle high. When something walks into it (anything but
     * you, sneaking over it), it twangs; with cans hung on it, they rattle, loud and far, and you're told what
     * it was. And it trips them: they stumble, and slow down for a moment.
     */
    public static class TripLine extends Line {
        public static final BooleanProperty CANS = BooleanProperty.create("cans");
        private static final VoxelShape LX = Block.box(0, 1, 7, 16, 4, 9), LZ = Block.box(7, 1, 0, 9, 4, 16);

        public TripLine(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(CANS, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS, CANS);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? LX : LZ;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier applier, boolean intersects) {
            if (level instanceof ServerLevel server && e instanceof LivingEntity le) Camps.tripped(server, pos, state, le);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(CampItems.EMPTY_CAN) || state.getValue(CANS)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel server) {
                server.setBlock(pos, state.setValue(CANS, true), Block.UPDATE_ALL);
                stack.consume(1, player);
                server.playSound(null, pos, CampSounds.CANS, SoundSource.BLOCKS, 0.4f, 1.3f);
                player.sendOverlayMessage(Component.literal("You hang the can on the tripwire. Now it'll rattle."));
            }
            return InteractionResult.SUCCESS;
        }
    }

    // ------------------------------------------------------------------ the rest

    /** Rope hanging straight down from where you tied it: climb it like a ladder. */
    public static class HangingRope extends DecorBlock.Ghost {
        public HangingRope(BlockBehaviour.Properties p) {
            super(p, 7, 0, 7, 9, 16, 9);
        }
    }

    /** A board studded with nails, points up. Step on it and you'll know (sneaking, you pick your way over). */
    public static class SpikeBoard extends DecorBlock.Ghost {
        public SpikeBoard(BlockBehaviour.Properties p) {
            super(p, 1, 0, 1, 15, 3, 15);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier applier, boolean intersects) {
            if (level instanceof ServerLevel server && e instanceof LivingEntity le) Camps.spiked(server, pos, le);
        }
    }

    public static final Block SLEEPING_BAG = register("sleeping_bag", SleepingBag::new,
            soft(MapColor.COLOR_GREEN, BlockSoundSets.WOOL).strength(0.3f));
    public static final Block STASH = register("camp_stash", Stash::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).sound(BlockSoundSets.METAL).strength(1.2f, 4f).noOcclusion());
    public static final BlockEntityType<StashEntity> STASH_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "camp_stash"), new BlockEntityType<>(StashEntity::new, Set.of(STASH)));

    public static final Block CAMP_LANTERN = register("camp_lantern", p -> new DecorBlock(p, 5, 0, 5, 11, 10, 11),
            soft(MapColor.COLOR_ORANGE, BlockSoundSets.LANTERN).lightLevel(s -> 14));
    public static final Block JAR_CANDLE = register("jar_candle", p -> new Burner(p, false, 2.5, 6),
            soft(MapColor.COLOR_YELLOW, BlockSoundSets.GLASS).lightLevel(s -> 12));
    public static final Block CAN_STOVE = register("can_stove", p -> new Burner(p, true, 4, 8),
            soft(MapColor.METAL, BlockSoundSets.METAL).lightLevel(s -> 13));
    public static final String[] CHEM_COLOURS = {"green", "blue", "orange", "pink", "yellow"};
    public static final List<Block> CHEM_LIGHTS = new ArrayList<>();

    static {
        for (String c : CHEM_COLOURS)
            CHEM_LIGHTS.add(register("chem_light_" + c, ChemLight::new, soft(MapColor.COLOR_LIGHT_GREEN, BlockSoundSets.GLASS).instabreak().lightLevel(s -> 10)));
    }

    public static final Block FLARE = bare("burning_flare", Flare::new,
            soft(MapColor.COLOR_RED, BlockSoundSets.STONE).instabreak().noLootTable().lightLevel(s -> Flare.burning(s) ? 15 : 0));
    public static final Block FAIRY_LIGHTS = bare("fairy_lights", Line::new, soft(MapColor.COLOR_YELLOW, BlockSoundSets.WOOL).instabreak().lightLevel(s -> 10));
    public static final Block TRIPWIRE = bare("tripwire_rope", TripLine::new, soft(MapColor.WOOD, BlockSoundSets.WOOL).instabreak());
    public static final Block HANGING_ROPE = bare("hanging_rope", HangingRope::new, soft(MapColor.WOOD, BlockSoundSets.WOOL).strength(0.2f));
    public static final Block SPIKE_BOARD = register("spike_board", SpikeBoard::new, soft(MapColor.WOOD, BlockSoundSets.WOOD).strength(0.6f));

    public static final List<Block> ALL = new ArrayList<>(List.of(SLEEPING_BAG, STASH, CAMP_LANTERN, JAR_CANDLE, CAN_STOVE, SPIKE_BOARD));

    static {
        ALL.addAll(CHEM_LIGHTS);
    }

    public static void init() {}
}
