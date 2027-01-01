package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The clock town's own blocks (tools/make_clock_town.py). All of them break, and nothing drops [BRIEF]. */
public final class TownBlocks {
    private TownBlocks() {}

    public static final List<Block> ALL = new ArrayList<>();
    private static final Map<String, Block> BY = new LinkedHashMap<>();

    private static BlockBehaviour.Properties soft(MapColor c, SoundType s) { return BlockBehaviour.Properties.of().mapColor(c).sound(s).strength(2f, 6f).noLootTable(); }

    private static <T extends Block> Block add(String n, Function<BlockBehaviour.Properties, T> f, BlockBehaviour.Properties p) {
        Block b = BackroomsMod.register("town_" + n, f::apply, p);
        BY.put(n, b);
        ALL.add(b);
        return b;
    }

    /** A block by its name, without the "town_". */
    public static Block get(String n) {
        Block b = BY.get(n);
        if (b == null) throw new IllegalArgumentException("no town block " + n);
        return b;
    }

    static {
        for (String n : "red_brick buff_brick brown_brick soot_brick orange_brick glazed_brick daub army_concrete breeze gear_plate enamel numeral dial_glass setts setts_dark cobbles kerb road road_line road_brass bed_stone white_tile lino_green check check_red ceiling plaster_cream plaster_green plaster_blue plaster_rose plaster_white paper_clocks paper_cogs paper_stripe paper_night".split(" "))
            add(n, Block::new, n.equals("dial_glass") ? soft(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 12) : soft(MapColor.STONE, SoundType.STONE));
        for (String n : "crooked_boards dark_boards painted_boards barn_boards timber_post timber_cross timber_rail wainscot parquet".split(" ")) add(n, Block::new, soft(MapColor.WOOD, SoundType.WOOD));
        for (String n : "carpet_red carpet_green carpet_blue".split(" ")) add(n, Block::new, soft(MapColor.COLOR_RED, SoundType.WOOL));
        for (String n : "path earth plough".split(" ")) add(n, Block::new, soft(MapColor.DIRT, SoundType.GRAVEL));
        add("brass_ladder", net.minecraft.world.level.block.LadderBlock::new, soft(MapColor.GOLD, SoundType.COPPER).noOcclusion());      // (tools/make_level0_ladder.py, by the metal one)
        add("hedge", Block::new, soft(MapColor.PLANT, SoundType.GRASS));
        add("corrugated", Block::new, soft(MapColor.METAL, SoundType.METAL));
        for (String n : "limestone ashlar basalt villa flags marble concrete_floor slate clay_tile wood_shingle tar".split(" ")) family(n, MapColor.STONE, SoundType.STONE);
        for (String n : "floorboards scaffold_boards".split(" ")) family(n, MapColor.WOOD, SoundType.WOOD);
        for (String n : "brass brass_dark iron copper".split(" ")) family(n, MapColor.GOLD, SoundType.COPPER);
        decor("steel_window", SoundType.GLASS, 0, 0, 7, 16, 16, 9);
        add("sash_window", net.lal.backrooms.level94.MotionBlocks.Window::new, soft(MapColor.SNOW, SoundType.GLASS).noOcclusion());
        decor("shop_window", SoundType.GLASS, 0, 0, 7, 16, 16, 9);
        decor("railing", SoundType.METAL, 0, 0, 14, 16, 16, 16);
        for (String n : "red green blue gold".split(" ")) ghost("awning_" + n, SoundType.WOOL, 0, 6, 0, 16, 13, 16);
        ghost("clock", SoundType.METAL, 1, 1, 14, 15, 15, 16);
        ghost("wall_gear", SoundType.METAL, 0, 0, 12, 16, 16, 16);
        add("catwalk", CatwalkBlock::new, soft(MapColor.METAL, SoundType.METAL).noOcclusion());
        for (String n : "barley wild_grass cabbage field_flowers".split(" ")) add(n, Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.GRASS).noCollision().instabreak().replaceable().noLootTable()
                .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
        for (String n : "red green blue black oak old glass white steel".split(" ")) add("door_" + n, Door::new, soft(MapColor.WOOD, n.equals("steel") ? SoundType.METAL : SoundType.WOOD).noOcclusion());
    }

    /** What the tunnels are made of and what is fixed to their walls (tools/make_tunnels.py). */
    static {
        for (String n : "stain crack band wet lime floor floor_wet damp worn patch patch_more deep_damp herring rib".split(" ")) add("duct_" + n, Block::new, soft(MapColor.STONE, SoundType.STONE));
        for (int i = 1; i <= 8; i++) add("duct_level_" + i, Block::new, soft(MapColor.STONE, SoundType.STONE));
        for (String n : "duct_grate duct_brass duct_brass_floor gate_steel gate_coil".split(" ")) add(n, Block::new, soft(MapColor.METAL, SoundType.COPPER));
        for (String n : "concrete brick deep".split(" ")) family("duct_" + n, MapColor.STONE, SoundType.STONE);
        for (String n : "pipe pipes brass_pipe brass_pipes".split(" "))
            add("duct_" + n, p -> new ClockBlocks.PipeBlock(p, Block.box(1, 3, 0, 15, 16, 16), Block.box(0, 3, 1, 16, 16, 15)), soft(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision());
        for (String n : "lamp gas".split(" ")) {
            add("duct_" + n, p -> new DecorBlock.Ghost(p, 3, 3, 9, 13, 13, 16), soft(MapColor.METAL, SoundType.LANTERN).noOcclusion().noCollision().lightLevel(s -> n.equals("gas") ? 13 : 14));
            ghost("duct_" + n + "_dead", SoundType.LANTERN, 3, 3, 9, 13, 13, 16);
        }
        for (String n : "valve valve_brass gauge box".split(" ")) ghost("duct_" + n, SoundType.METAL, 2, 0, 10, 14, 16, 16);
        add("duct_vent", TownBurrow.Vent::new, soft(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision());
        add("duct_gear", TownBurrow.Gear::new, soft(MapColor.GOLD, SoundType.COPPER).noOcclusion().noCollision());
    }

    /** Two-sided walls: this outside, that inside. */
    public static final List<String> OUTSIDE = List.of("red_brick buff_brick brown_brick soot_brick orange_brick glazed_brick limestone ashlar villa crooked_boards dark_boards timber_post timber_cross timber_rail daub painted_boards army_concrete corrugated barn_boards breeze".split(" ")),
            INSIDE = List.of("plaster_cream plaster_green plaster_blue plaster_rose plaster_white paper_clocks paper_cogs paper_stripe paper_night wainscot white_tile breeze".split(" "));
    static { for (String o : OUTSIDE) add("wall_" + o, Wall::new, soft(MapColor.STONE, o.contains("boards") || o.contains("timber") ? SoundType.WOOD : SoundType.STONE)); }

    /** A wall of this outside with that indoors; {@code out} is the way its outside looks. */
    public static BlockState wall(String outside, String inside, Direction out) {
        return get("wall_" + outside).defaultBlockState().setValue(Wall.FACING, out).setValue(Wall.IN, INSIDE.indexOf(inside));
    }

    public static class Wall extends HorizontalDirectionalBlock {
        public static final IntegerProperty IN = IntegerProperty.create("in", 0, 11);

        public Wall(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(IN, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, IN); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    }

    public static final Block COLUMN = add("column", Column::new, soft(MapColor.SNOW, SoundType.STONE).noOcclusion());
    public static final Block LAMP = add("lamp", Lamp::new, soft(MapColor.METAL, SoundType.LANTERN).noOcclusion().lightLevel(s -> s.getValue(Lamp.LIT) && s.getValue(Lamp.PART) == 2 ? 15 : 0));
    public static final Block CEILING_LAMP = add("ceiling_lamp", HouseLamp::new, soft(MapColor.GOLD, SoundType.LANTERN).noOcclusion().noCollision().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 14 : 0));
    public static final Block WALL_LAMP = add("wall_lamp", WallLamp::new, soft(MapColor.GOLD, SoundType.LANTERN).noOcclusion().noCollision().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0));
    public static final Block CURTAIN = add("curtain", Curtain::new, soft(MapColor.COLOR_RED, SoundType.WOOL).noOcclusion().noCollision());
    public static final Block GATE = add("portcullis", Gate::new, BackroomsMod.indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block SIGN = add("sign", Sign::new, soft(MapColor.WOOD, SoundType.WOOD).noOcclusion().noCollision());
    public static final Block NUMBER = add("number", Number::new, soft(MapColor.SNOW, SoundType.METAL).noOcclusion().noCollision());
    public static final Block CLOCK = get("clock");

    /** What the signs can say, in the order of tools/make_clock_town.py. */
    public static final List<String> SIGNS = List.of("BAKERY", "DINER", "GROCER", "HATTER", "TAILOR", "BOOKS", "TOYS", "FLOWERS", "SWEETS", "CHEMIST", "BARBER", "THE SLOW HAND", "BANK", "TOWN HALL", "COURT HOUSE", "POLICE",
            "SCHOOL", "LIBRARY", "HOSPITAL", "CLINIC", "FIRE STATION", "POST OFFICE", "BUS DEPOT", "CLOCK PARTS", "WAREHOUSE", "RAIL YARD", "FOUNDRY", "HOTEL", "THEATRE", "SECOND-HAND", "OFFICES", "BASE");

    private static void family(String n, MapColor c, SoundType s) {
        Block b = add(n, Block::new, soft(c, s));
        add(n + "_stairs", p -> new BackroomsMod.IndestructibleStairBlock(b.defaultBlockState(), p), soft(c, s));
        add(n + "_slab", SlabBlock::new, soft(c, s));
    }

    private static void decor(String n, SoundType s, double x0, double y0, double z0, double x1, double y1, double z1) { add(n, p -> new DecorBlock(p, x0, y0, z0, x1, y1, z1), soft(MapColor.METAL, s).noOcclusion()); }

    private static void ghost(String n, SoundType s, double x0, double y0, double z0, double x1, double y1, double z1) { add(n, p -> new DecorBlock.Ghost(p, x0, y0, z0, x1, y1, z1), soft(MapColor.METAL, s).noOcclusion().noCollision()); }

    public static class CatwalkBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 14, 0, 16, 16, 16);

        public CatwalkBlock(Properties p) { super(p); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    }

    /** A column: 0 its foot, 1 its shaft, 2 its head. */
    public static class Column extends Block {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

        public Column(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    }

    /** A street lamp: kind 0 plain, 1 civic, 2 the Low Town's, 3 the Base's; part 0 the foot, 1 the post, 2 the head. */
    public static class Lamp extends Block {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 3), PART = IntegerProperty.create("part", 0, 2);
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10), HEAD = Block.box(4, 0, 4, 12, 15, 12);

        public Lamp(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(KIND, 0).setValue(PART, 2).setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(KIND, PART, LIT); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(PART) == 2 ? HEAD : POST; }
    }

    public static class HouseLamp extends Block {
        private static final VoxelShape SHAPE = Block.box(4, 6, 4, 12, 16, 12);

        public HouseLamp(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.LIT); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) { return flick(s, l, p); }
    }

    public static class WallLamp extends DecorBlock.Ghost {
        public WallLamp(Properties p) {
            super(p, 5, 4, 8, 11, 14, 16);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, BlockStateProperties.LIT); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) { return flick(s, l, p); }
    }

    private static InteractionResult flick(BlockState s, Level l, BlockPos p) {
        if (!l.isClientSide()) {
            l.setBlock(p, s.cycle(BlockStateProperties.LIT), 3);
            l.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .4f, 1.4f);
        }
        return InteractionResult.SUCCESS;
    }

    public static class Curtain extends DecorBlock.Ghost {
        public static final BooleanProperty DRAWN = BooleanProperty.create("drawn");

        public Curtain(Properties p) {
            super(p, 0, 0, 14, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(DRAWN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, DRAWN); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            if (!l.isClientSide()) {
                l.setBlock(p, s.cycle(DRAWN), 3);
                l.playSound(null, p, SoundEvents.WOOL_STEP, SoundSource.BLOCKS, .7f, 1.2f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** The bars in the rim's four gates: there by night, gone by day. */
    public static class Gate extends Block {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape X = Block.box(0, 0, 6, 16, 16, 10), Z = Block.box(6, 0, 0, 10, 16, 16);

        public Gate(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(OPEN, true).setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OPEN, AXIS); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? Shapes.empty() : s.getValue(AXIS) == Direction.Axis.X ? X : Z; }

        @Override
        protected boolean isPathfindable(BlockState s, PathComputationType t) { return s.getValue(OPEN); }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, BlockPos p, net.minecraft.world.entity.player.Player by, net.minecraft.world.phys.BlockHitResult hit) {
            if (s.getValue(OPEN)) return net.minecraft.world.InteractionResult.PASS;
            if (l instanceof net.minecraft.server.level.ServerLevel L && by instanceof net.minecraft.server.level.ServerPlayer q) TownNight.knock(L, q, p);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    /** Three blocks wide; part 0 is the reader's left. */
    public static class Sign extends DecorBlock.Ghost {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 31), PART = IntegerProperty.create("part", 0, 2);

        public Sign(Properties p) {
            super(p, 0, 1, 14, 16, 15, 16);
            registerDefaultState(defaultBlockState().setValue(KIND, 0).setValue(PART, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, KIND, PART); }
    }

    public static class Number extends DecorBlock.Ghost {
        public static final IntegerProperty HOUR = IntegerProperty.create("hour", 0, 11);

        public Number(Properties p) {
            super(p, 0, 0, 15, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(HOUR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HOUR); }
    }

    /**
     * A door three blocks tall, for people with a bar on top. FACING is the way you look going in. Open, it gets in nobody's way.
     * The clock guys walk at a shut one as if it were open, and open it when they get there ({@link TownDoors}).
     */
    public static class Door extends HorizontalDirectionalBlock {
        public static final IntegerProperty THIRD = IntegerProperty.create("third", 0, 2);
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN, LOCKED = BlockStateProperties.LOCKED;
        public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
        private static final VoxelShape N = Block.box(0, 0, 13.5, 16, 16, 16), S = Block.box(0, 0, 0, 16, 16, 2.5), W = Block.box(13.5, 0, 0, 16, 16, 16), E = Block.box(0, 0, 0, 2.5, 16, 16);

        public Door(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(THIRD, 0).setValue(OPEN, false).setValue(LOCKED, false).setValue(HINGE, DoorHingeSide.LEFT));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, THIRD, OPEN, LOCKED, HINGE); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            Direction f = s.getValue(FACING);
            if (s.getValue(OPEN)) f = s.getValue(HINGE) == DoorHingeSide.LEFT ? f.getClockWise() : f.getCounterClockWise();
            return switch (f) { case NORTH -> N; case SOUTH -> S; case WEST -> W; default -> E; };
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? Shapes.empty() : getShape(s, l, p, c); }

        @Override
        protected boolean isPathfindable(BlockState s, PathComputationType t) { return true; }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            for (int k = 1; k < 3; k++) if (!c.getLevel().getBlockState(c.getClickedPos().above(k)).canBeReplaced(c)) return null;
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection());
        }

        @Override
        public void setPlacedBy(Level l, BlockPos p, BlockState s, net.minecraft.world.entity.LivingEntity by, net.minecraft.world.item.ItemStack st) {
            for (int k = 1; k < 3; k++) l.setBlock(p.above(k), s.setValue(THIRD, k), 3);
        }

        @Override
        public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
            for (int k = 0; k < 3; k++) {
                BlockPos q = p.above(k - s.getValue(THIRD));
                if (!q.equals(p) && l.getBlockState(q).is(this)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            }
            return super.playerWillDestroy(l, p, s, by);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            if (l instanceof ServerLevel L && by instanceof net.minecraft.server.level.ServerPlayer sp) TownDoors.use(L, p, s, sp);
            return InteractionResult.SUCCESS;
        }
    }

    /** Any block of the mod's (or, without one, the game's) by its whole name. */
    public static Block any(String n) {
        return ANY.computeIfAbsent(n, k -> {
            Identifier id = k.indexOf(':') >= 0 ? Identifier.parse(k) : Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, k);
            return BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(() -> new IllegalArgumentException("no block " + k));
        });
    }

    private static final Map<String, Block> ANY = new java.util.concurrent.ConcurrentHashMap<>();

    public static void init() {}
}
