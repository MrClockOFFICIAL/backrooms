package net.lal.backrooms.level1.halls;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.longstair.StairSounds;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What the Parking Lot's Halls are made of (tools/make_halls.py). Nothing here looks different by where it stands: whatever varies is in the block itself, or the Halls' trick would show. */
public final class HallBlocks {
    private HallBlocks() {}

    /** Where a wall or floor block is in its 4 x 4 block picture: along, and up (or across), and which picture. */
    public static final IntegerProperty A = IntegerProperty.create("a", 0, 3), B = IntegerProperty.create("b", 0, 3), V = IntegerProperty.create("v", 0, 3);
    /** A pillar's: which look, which quarter of its 2 x 2, and how high up. */
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 6), PART = IntegerProperty.create("part", 0, 3), ROW = IntegerProperty.create("row", 0, 4);
    public static final int PLAIN = 0, FLAKED = 1, WHITE_PAINT = 2, OF_BLOCKS = 3, RED = 4, BLUE = 5, GREEN = 6;
    public static final IntegerProperty LETTER_OF = IntegerProperty.create("letter", 0, 7), NUMBER_OF = IntegerProperty.create("number", 0, 99);
    public static final BooleanProperty WORN = BooleanProperty.create("worn"), DARK = BooleanProperty.create("dark"), FOOT = BooleanProperty.create("foot"), HEAD = BooleanProperty.create("head");
    /** Which way the reflection of a tube runs in standing water: 0 none, 1 north to south, 2 east to west. */
    public static final IntegerProperty SHINE = IntegerProperty.create("shine", 0, 2);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty LIT = BlockStateProperties.LIT, NORTH = BlockStateProperties.NORTH, EAST = BlockStateProperties.EAST, SOUTH = BlockStateProperties.SOUTH, WEST = BlockStateProperties.WEST;

    public static final Block CONCRETE = mural("concrete", MapColor.STONE), WHITE = mural("white", MapColor.QUARTZ), CINDER = mural("cinder", MapColor.STONE), RIBBED = mural("ribbed", MapColor.METAL),
            FLOOR = mural("floor", MapColor.STONE), CEILING = mural("ceiling", MapColor.STONE), GILD_FLOOR = mural("gild_floor", MapColor.SAND), VAULT_FLOOR = mural("vault_floor", MapColor.DIRT), VAULT_WALL = mural("vault_wall", MapColor.DIRT),
            SITE_FLOOR = mural("site_floor", MapColor.SAND), OLD_FLOOR = mural("old_floor", MapColor.WOOD), SITE_WALL = mural("site_wall", MapColor.STONE), RED_PLANKS = mural("red_planks", MapColor.TERRACOTTA_RED), CLEAN_WHITE = mural("clean_white", MapColor.SNOW),
            PALE = mural("pale", MapColor.COLOR_LIGHT_BLUE), PALE_FLOOR = mural("pale_floor", MapColor.STONE), BRICK = mural("brick", MapColor.COLOR_RED), PADDING = mural("padding", MapColor.SAND);
    /** The Gothic Sector's: where in its 8 x 8 bay a piece of vault is (the column at 0, 0), which of the storey's top three rows; and the column's foot, collar and shaft. */
    public static final IntegerProperty BAY_X = IntegerProperty.create("a", 0, 7), BAY_Z = IntegerProperty.create("b", 0, 7), TIER = IntegerProperty.create("row", 0, 2), SHAFT_PART = IntegerProperty.create("part", 0, 2);
    public static final Block VAULT = register("hall_vault", p -> new Thing(p, Shapes.block(), BAY_X, BAY_Z, TIER), thing(MapColor.DIRT, StairSounds.CONCRETE).noCollision()),
            SHAFT = register("hall_shaft", p -> new Thing(p, Block.box(1, 0, 1, 15, 16, 15), SHAFT_PART), thing(MapColor.DIRT, StairSounds.CONCRETE));
    public static final Block STAIRS = register("hall_stairs", p -> new BackroomsMod.IndestructibleStairBlock(CONCRETE.defaultBlockState(), p), indestructible(MapColor.STONE, StairSounds.CONCRETE)),
            SLAB = register("hall_slab", SlabBlock::new, indestructible(MapColor.STONE, StairSounds.CONCRETE));
    public static final Block PILLAR = register("hall_pillar", p -> new Thing(p, Shapes.block(), KIND, PART, ROW), indestructible(MapColor.STONE, StairSounds.CONCRETE)),
            ROUND = register("hall_round_pillar", p -> new Thing(p, Block.box(1, 0, 1, 15, 16, 15), DARK, FOOT), thing(MapColor.STONE, StairSounds.CONCRETE));

    /** Paint: flat against the pillar or wall behind it, or on the floor. */
    public static final Block LETTER = register("hall_letter", p -> new Thing(p, Block.box(1, 1, 15.5, 15, 15, 16), FACING, LETTER_OF, WORN), flat()), NUMBER = register("hall_number", p -> new Thing(p, Block.box(1, 1, 15.5, 15, 15, 16), FACING, NUMBER_OF), flat()),
            LINE = register("hall_line", p -> new Flat(p, AXIS), flat()), YELLOW_LINE = register("hall_line_yellow", p -> new Flat(p, AXIS), flat());
    /** Standing water. Its sides are where it goes on; shining, a tube is mirrored in it. Bottles fill from it as from any puddle here. */
    public static final Block WATER = register("hall_water", p -> new Flat(p, NORTH, EAST, SOUTH, WEST, SHINE), indestructible(MapColor.WATER, SoundType.MUD).noOcclusion().noCollision());

    public static final Block UPRIGHT_TUBE = register("hall_upright_tube", p -> new Thing(p, Block.box(6, 0, 12, 10, 16, 16), FACING, LIT), lamp(15)),
            BATTEN = register("hall_batten", p -> new Overhead(p, 13, 6, 10, AXIS, LIT), lamp(15)), BULKHEAD = register("hall_bulkhead", p -> new Thing(p, Block.box(4, 12, 4, 12, 16, 12), LIT), lamp(14));

    public static final Block RED_PIPE = over("red_pipe", MapColor.COLOR_RED, 9, 6, 10), CREAM_PIPE = over("cream_pipe", MapColor.QUARTZ, 9, 6, 10), FAT_PIPE = over("fat_pipe", MapColor.METAL, 5, 4, 12),
            PIPE_BUNDLE = over("pipe_bundle", MapColor.COLOR_RED, 8, 0, 16), TRAY = over("tray", MapColor.METAL, 9, 2, 14);
    public static final Block PIPE_DROP = facing("pipe_drop", MapColor.COLOR_RED, SoundType.METAL, Block.box(6, 0, 11, 10, 16, 16)), HOSE_REEL = facing("hose_reel", MapColor.COLOR_RED, SoundType.METAL, Block.box(1, 0, 9, 15, 15, 16));
    /** The Gild Sector's: slender columns, and what hangs under its high roof. */
    public static final Block TAN_COLUMN = register("hall_tan_column", p -> new Thing(p, Block.box(3, 0, 3, 13, 16, 13)), thing(MapColor.SAND, StairSounds.CONCRETE)),
            PANEL = register("hall_panel", p -> new Along(p, 2, 6, 3, 13, AXIS, LIT), lamp(15)), RODS = register("hall_rods", p -> new Along(p, 0, 16, 7, 9, AXIS), thing(MapColor.METAL, SoundType.METAL).noCollision()),
            ROUND_DUCT = register("hall_round_duct", p -> new Along(p, 0, 16, 0, 16, AXIS), thing(MapColor.METAL, SoundType.METAL).noCollision()), TRUSS = register("hall_truss", p -> new Along(p, 0, 16, 6, 10, AXIS), thing(MapColor.COLOR_BLACK, SoundType.METAL).noCollision());
    /** The Corridors': a leaf of a pair of push doors, a painting (on a wall, leaning, or on the floor), and what's in their rooms. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left"), UPPER = BooleanProperty.create("upper"), OPEN = BlockStateProperties.OPEN;
    public static final IntegerProperty ART = IntegerProperty.create("art", 0, 5), POSE = IntegerProperty.create("pose", 0, 2);
    public static final Block PUSH_DOOR = register("hall_push_door", p -> new PushDoor(p), thing(MapColor.COLOR_GRAY, SoundType.METAL)),
            PAINTING = register("hall_painting", p -> new Thing(p, Block.box(1, 0, 1, 15, 1, 15), FACING, ART, POSE), flat()),
            BARBER_CHAIR = facing("barber_chair", MapColor.SAND, SoundType.WOOL, Block.box(1, 0, 2, 15, 16, 14)), SUNK_CHAIR = facing("sunk_chair", MapColor.WOOD, SoundType.WOOD, Block.box(3, 0, 3, 13, 4, 13)),
            TIMBERS = facing("timbers", MapColor.WOOD, SoundType.WOOD, Block.box(3, 0, 11, 16, 16, 16));
    /** What the ball of yarn lays. */
    public static final Block THREAD = register("hall_thread", Thread::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).instabreak().sound(SoundType.WOOL).noOcclusion().noCollision().noLootTable());
    public static final Block KERB = register("hall_kerb", p -> new Along(p, 0, 5, 3, 13, true), thing(MapColor.STONE, StairSounds.CONCRETE));
    public static final Block SACK = facing("sack", MapColor.SAND, SoundType.WOOL, Block.box(1, 0, 3, 15, 4, 12)), SACK_STACK = facing("sack_stack", MapColor.SAND, SoundType.WOOL, Block.box(0, 0, 0, 16, 14, 16)),
            RUBBLE = facing("rubble", MapColor.STONE, SoundType.GRAVEL, Block.box(1, 0, 1, 15, 2, 15)), REBAR = facing("rebar", MapColor.METAL, SoundType.METAL, Block.box(0, 0, 1, 16, 2, 15)),
            TABLE = facing("folding_table", MapColor.SAND, SoundType.WOOD, Block.box(0, 0, 1, 16, 12.4, 15)), CHAIR = facing("folding_chair", MapColor.COLOR_BLACK, SoundType.METAL, Shapes.or(Block.box(3, 0, 3, 13, 8, 13), Block.box(3, 8, 12, 13, 16, 13.5))),
            LOUVRE = facing("louvred_unit", MapColor.METAL, SoundType.METAL, Block.box(0, 0, 2, 16, 15.6, 14));

    /** The Garden's: what's underfoot, in shade and in sun; its walls; ivy flat on them or hanging free, banks and drifts of leaves; the gap in the roof and the light under it. */
    public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 3), STRAND = IntegerProperty.create("look", 0, 1);
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    public static final Block GARDEN_FLOOR = register("hall_garden_floor", p -> new Thing(p, Shapes.block(), A, B, V), indestructible(MapColor.GRASS, SoundType.GRASS).lightLevel(s -> 11)),
            SUNLIT_FLOOR = register("hall_sunlit_floor", p -> new Thing(p, Shapes.block(), A, B, V), indestructible(MapColor.COLOR_LIGHT_GREEN, SoundType.GRASS).lightLevel(s -> 15)),
            MOSS = mural("moss", MapColor.COLOR_GREEN), SUN_WALL = mural("sun_wall", MapColor.SAND);
    public static final Block IVY = register("hall_ivy", p -> new Thing(p, Block.box(0, 0, 14.4, 16, 16, 16), FACING, LOOK), plant()), STRAND_IVY = register("hall_strand", p -> new Thing(p, Block.box(4, 0, 4, 12, 16, 12), STRAND, TIP), plant()),
            LEAVES = register("hall_leaves", p -> new Thing(p, Shapes.block()), thing(MapColor.PLANT, SoundType.GRASS)), SUNLIT_LEAVES = register("hall_sunlit_leaves", p -> new Thing(p, Shapes.block()), thing(MapColor.COLOR_LIGHT_GREEN, SoundType.GRASS).lightLevel(s -> 13)),
            DRIFT = register("hall_drift", p -> new Flat(p, LOOK), plant()), TUFT = register("hall_tuft", p -> new Thing(p, Block.box(3, 0, 3, 13, 10, 13), LOOK), plant()),
            TRUNK = register("hall_trunk", p -> new Thing(p, Block.box(5, 0, 5, 11, 16, 11)), thing(MapColor.WOOD, SoundType.WOOD));
    public static final Block SKYGAP = register("hall_skygap", p -> new Thing(p, Shapes.block()), indestructible(MapColor.SAND, SoundType.GRASS).lightLevel(s -> 15)),
            SUNBEAM = register("hall_sunbeam", p -> new Thing(p, Shapes.empty(), AXIS, ROW), plant());

    // the settlements': walls of what could be carried, what's slept in, the groups' colours, what's left under them, and what's bought at
    public static final IntegerProperty THIRD = IntegerProperty.create("third", 0, 2);
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    public static final IntegerProperty GROUP = IntegerProperty.create("look", 0, 2);
    public static final Block SCRAP_WALL = mural("scrap_wall", MapColor.WOOD);
    public static final Block BUNK = register("hall_bunk", p -> new Bunk(p, 9), thing(MapColor.METAL, SoundType.WOOL)), HAMMOCK = register("hall_hammock", p -> new Bunk(p, 8), thing(MapColor.COLOR_GREEN, SoundType.WOOL));
    public static final Block FLAG = register("hall_flag", p -> new Thing(p, Block.box(0, 0, 13, 16, 16, 16), FACING, GROUP), flat()), CLOTH = register("hall_cloth", p -> new Thing(p, Block.box(1, 0, 14, 15, 13, 16), FACING, GROUP), flat());
    public static final Block PARCEL = register("hall_parcel", Parcel::new, thing(MapColor.COLOR_GREEN, SoundType.WOOL).noCollision());
    public static final Block BIG_MAP = register("hall_big_map", BigMap::new, flat()), BOARD = register("hall_board", Board::new, flat());
    public static final Block STALL = register("hall_stall", p -> new Thing(p, Block.box(0, 0, 1, 16, 13, 14), FACING, GROUP, THIRD), thing(MapColor.WOOD, SoundType.WOOD));
    public static final Block SET = register("hall_set", p -> new Thing(p, Block.box(1, 0, 1, 15, 14, 15), FACING), thing(MapColor.COLOR_RED, SoundType.METAL));

    /** What of the settlements' there is to have. */
    public static final java.util.List<Block> CAMP = java.util.List.of(SCRAP_WALL, BUNK, HAMMOCK, FLAG, CLOTH, PARCEL, BIG_MAP, BOARD, STALL, SET);

    private static final VoxelShape[] SLOPE = new VoxelShape[16];

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) for (int q = 0; q < 4; q++) {                           // two small steps a block: low behind, high in front
            boolean x = d.getAxis() == Direction.Axis.X, up = d.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            double a = up ? q * 4 + 1 : q * 4 + 3, b = up ? q * 4 + 3 : q * 4 + 1;
            SLOPE[d.get2DDataValue() * 4 + q] = x ? Shapes.or(Block.box(0, 0, 0, 8, a, 16), Block.box(8, 0, 0, 16, b, 16)) : Shapes.or(Block.box(0, 0, 0, 16, a, 8), Block.box(0, 0, 8, 16, b, 16));
        }
    }

    /** A ramp, a quarter of a block up for every block: which quarter, and the way it climbs. */
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, 3);
    public static final Block RAMP = register("hall_ramp", p -> new Thing(p, Shapes.block(), FACING, STEP) {
        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, CollisionContext c) { return SLOPE[s.getValue(FACING).get2DDataValue() * 4 + s.getValue(STEP)]; }
    }, thing(MapColor.STONE, StairSounds.CONCRETE));
    public static final Block RAIL = facing("rail", MapColor.METAL, SoundType.METAL, Block.box(0, 0, 0, 16, 16, 2.4));
    public static void init() {}

    static BlockBehaviour.Properties thing(MapColor c, SoundType s) { return indestructible(c, s).noOcclusion(); }
    private static BlockBehaviour.Properties flat() { return indestructible(MapColor.NONE, StairSounds.CONCRETE).noOcclusion().noCollision(); }
    private static BlockBehaviour.Properties plant() { return indestructible(MapColor.PLANT, SoundType.GRASS).noOcclusion().noCollision(); }
    private static BlockBehaviour.Properties lamp(int light) { return indestructible(MapColor.QUARTZ, SoundType.GLASS).noOcclusion().noCollision().lightLevel(s -> s.getValue(LIT) ? light : 0); }
    static Block mural(String n, MapColor c) { return register("hall_" + n, p -> new Thing(p, Shapes.block(), A, B, V), indestructible(c, StairSounds.CONCRETE)); }
    static Block facing(String n, MapColor c, SoundType s, VoxelShape v) { return register("hall_" + n, p -> new Thing(p, v, FACING), thing(c, s)); }
    static Block over(String n, MapColor c, double y, double w0, double w1) { return register("hall_" + n, p -> new Overhead(p, y, w0, w1, AXIS, HEAD), thing(c, SoundType.METAL).noCollision()); }

    /** On the floor, and next to nothing to touch. */
    static class Flat extends Thing {
        Flat(BlockBehaviour.Properties p, net.minecraft.world.level.block.state.properties.Property<?>... of) { super(p, Block.box(0, 0, 0, 16, .4, 16), of); }
    }

    /** Something running along x or z. */
    static class Along extends Thing {
        private final VoxelShape x, z;

        Along(BlockBehaviour.Properties p, double y0, double y1, double w0, double w1, boolean only) { this(p, y0, y1, w0, w1, AXIS); }

        Along(BlockBehaviour.Properties p, double y0, double y1, double w0, double w1, net.minecraft.world.level.block.state.properties.Property<?>... of) {
            super(p, Shapes.block(), of);
            x = Block.box(0, y0, w0, 16, y1, w1);
            z = Block.box(w0, y0, 0, w1, y1, 16);
        }

        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, CollisionContext c) { return s.getValue(AXIS) == Direction.Axis.X ? x : z; }
    }

    /** Somewhere to lie down. In a settlement, and there it's yours for the asking: you sleep, and it's where you'll wake. */
    public static class Bunk extends net.lal.backrooms.camp.CampGear.SleepingBag {
        private final VoxelShape low;

        Bunk(BlockBehaviour.Properties p, int high) {
            super(p);
            low = Block.box(0, 0, 0, 16, high, 16);
            registerDefaultState(defaultBlockState().setValue(GROUP, 0).setValue(OCCUPIED, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(GROUP); }

        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, CollisionContext c) { return low; }

        @Override
        public java.util.OptionalDouble getSleepHeight(BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos p) { return java.util.OptionalDouble.of(.55); }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos at, net.minecraft.world.entity.player.Player p, net.minecraft.world.phys.BlockHitResult hit) {
            if (p instanceof net.minecraft.server.level.ServerPlayer sp && !Settlements.mayLie(sp, s.getValue(GROUP))) return net.minecraft.world.InteractionResult.SUCCESS;
            return super.useWithoutItem(s, l, at, p, hit);
        }
    }

    /** What's pinned up in a settlement, a sheet at a time: what to tell somebody new first, then the rest. */
    static class Board extends Thing {
        private static final java.util.List<String> SHEETS = java.util.List.of("So You've Arrived", "Notice: Mess Rota", "Patrol Log: Third Team", "Counting House: Prices", "Ward Notes: Puddles", "Patrol Log: Second Team", "Counting House: Lost and Found", "Ward Notes: The Green Place", "Patrol Log: First Team");
        private static int next;

        Board(BlockBehaviour.Properties p) { super(p, Block.box(0, 1, 14.5, 16, 16, 16), FACING); }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos at, net.minecraft.world.entity.player.Player p, net.minecraft.world.phys.BlockHitResult hit) {
            if (l.isClientSide()) {
                String t = SHEETS.get(next++ % SHEETS.size());
                for (int k = 0; k < net.lal.backrooms.rdd.RddDocs.ALL.size(); k++) if (net.lal.backrooms.rdd.RddDocs.ALL.get(k).title().equals(t)) { net.lal.backrooms.rdd.Rdd.client.openDocument(k, false); break; }
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    /** The Wayfinders' own map, all of it in pencil. */
    static class BigMap extends Thing {
        BigMap(BlockBehaviour.Properties p) { super(p, Block.box(0, 0, 15, 16, 16, 16), FACING); }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos at, net.minecraft.world.entity.player.Player p, net.minecraft.world.phys.BlockHitResult hit) {
            if (p instanceof net.minecraft.server.level.ServerPlayer sp) Settlements.map(sp, 3);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    /** What's been left under a piece of tied cloth: something to eat, something to drink, and a note. */
    static class Parcel extends Thing {
        Parcel(BlockBehaviour.Properties p) { super(p, Block.box(1, 0, 2, 15, 6, 15), FACING, GROUP, FULL); }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos at, net.minecraft.world.entity.player.Player p, net.minecraft.world.phys.BlockHitResult hit) {
            if (p instanceof net.minecraft.server.level.ServerPlayer sp) Settlements.parcel(sp, at, s);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    /** The same, slung under the ceiling. */
    static class Overhead extends Along {
        Overhead(BlockBehaviour.Properties p, double y0, double w0, double w1, net.minecraft.world.level.block.state.properties.Property<?>... of) { super(p, y0, 16, w0, w1, of); }
    }
}
