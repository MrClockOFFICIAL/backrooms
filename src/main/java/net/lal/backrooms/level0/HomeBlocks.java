package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The furnished rooms' furniture and trim (tools/make_level0_home.py): a piano, tables and chairs, sofas, a
 * washing machine, barrels, paintings, a fireplace, red carpet, door frames and a leaded window. Unlike the
 * level's own walls these can be crafted and mined (each drops itself).
 */
public final class HomeBlocks {
    private HomeBlocks() {}

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD).strength(1.0F).noOcclusion();
    }

    private static BlockBehaviour.Properties cloth() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).sound(BlockSoundSets.WOOL).strength(0.6F).noOcclusion();
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(BlockSoundSets.METAL).strength(2.0F).noOcclusion();
    }

    /** A decor block with a painting (0 to 5) on it: a framed painting, or an easel holding one. */
    public static class ArtBlock extends DecorBlock {
        public static final IntegerProperty ART = IntegerProperty.create("art", 0, 5);
        private final boolean ghost;

        public ArtBlock(BlockBehaviour.Properties props, boolean ghost, double x0, double y0, double z0, double x1, double y1, double z1) {
            super(props, x0, y0, z0, x1, y1, z1);
            this.ghost = ghost;
            registerDefaultState(defaultBlockState().setValue(ART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(ART);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return ghost ? Shapes.empty() : super.getCollisionShape(state, level, pos, ctx);
        }
    }

    /** A doorway casing, one block of it: part 0 the foot, 1 the middle, 2 the head (the carved one has a pediment). Nothing to bump into. */
    public static class FrameBlock extends DecorBlock.Ghost {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);

        public FrameBlock(BlockBehaviour.Properties props) {
            super(props, 0, 0, 6, 16, 16, 10);
            registerDefaultState(defaultBlockState().setValue(PART, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(PART);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockState below = ctx.getLevel().getBlockState(ctx.getClickedPos().below());
            int part = below.getBlock() == this ? Math.min(2, below.getValue(PART) + 1) : 0;
            return super.getStateForPlacement(ctx).setValue(PART, part);
        }
    }

    public static final Block PIANO = register("home_piano", p -> new DecorBlock(p, 0, 0, 3, 16, 16, 16), wood());
    public static final Block PIANO_STOOL = register("home_piano_stool", p -> new DecorBlock(p, 4, 0, 4, 12, 10, 12), wood());
    public static final Block DINING_TABLE = register("home_dining_table", p -> new DecorBlock(p, 0, 0, 0, 16, 14, 16), wood());
    public static final Block DINING_CHAIR = register("home_dining_chair", p -> new DecorBlock(p, 3, 0, 3, 13, 16, 13), wood());
    public static final Block RED_SOFA = register("home_red_sofa", p -> new DecorBlock(p, 0, 0, 3, 16, 9, 16), cloth());
    public static final Block RED_ARMCHAIR = register("home_red_armchair", p -> new DecorBlock(p, 0, 0, 2, 16, 10, 16), cloth());
    public static final Block NAVY_CHAIR = register("home_navy_chair", p -> new DecorBlock(p, 2, 0, 2, 14, 16, 14), cloth());
    public static final Block COFFEE_TABLE = register("home_coffee_table", p -> new DecorBlock(p, 1, 0, 1, 15, 8, 15), wood());
    public static final Block BOOKSHELF = register("home_bookshelf", p -> new DecorBlock(p, 0, 0, 2, 16, 16, 16), wood());
    public static final Block WASHING_MACHINE = register("home_washing_machine", p -> new DecorBlock(p, 1, 0, 2, 15, 15, 15), metal());
    public static final Block WICKER_BASKET = register("home_wicker_basket", p -> new DecorBlock(p, 3, 0, 3, 13, 9, 13), wood());
    public static final Block BARREL = register("home_barrel", p -> new DecorBlock(p, 3, 0, 3, 13, 15, 13), wood());
    public static final Block BENCH = register("home_bench", p -> new DecorBlock(p, 0, 0, 4, 16, 9, 12), wood());
    public static final Block SAFE = register("home_safe", p -> new DecorBlock(p, 1, 0, 1, 15, 13, 15), metal());
    public static final Block TYRE = register("home_tyre", p -> new DecorBlock(p, 1, 0, 1, 15, 6, 15), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
            .sound(BlockSoundSets.WOOL).strength(0.8F).noOcclusion());
    public static final Block WAGON_WHEEL = register("home_wagon_wheel", p -> new DecorBlock(p, 0, 0, 13, 16, 16, 16), wood());
    public static final Block PLANKS = register("home_planks", p -> new DecorBlock(p, 1, 0, 8, 15, 16, 16), wood());
    public static final Block RUG = register("home_rug", p -> new DecorBlock.Ghost(p, 0, 0, 0, 16, 1, 16), cloth());
    public static final Block FIREPLACE = register("home_fireplace", p -> new DecorBlock(p, 0, 0, 6, 16, 16, 16), BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND).sound(BlockSoundSets.STONE).strength(2.0F).noOcclusion().lightLevel(s -> 12));
    public static final Block PAINTING = register("home_painting", p -> new ArtBlock(p, true, 1, 2, 14, 15, 15, 16), wood());
    public static final Block EASEL = register("home_easel", p -> new ArtBlock(p, false, 3, 0, 3, 13, 17, 11), wood());
    public static final Block FRAME_CARVED = register("home_frame_carved", FrameBlock::new, wood());
    public static final Block FRAME_PATCHWORK = register("home_frame_patchwork", FrameBlock::new, wood());
    public static final Block FRAME_MINT = register("home_frame_mint", FrameBlock::new, wood());
    public static final Block RED_CARPET = register("home_red_carpet", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).sound(BlockSoundSets.WOOL).strength(0.6F));
    public static final Block LEADED_WINDOW = register("home_leaded_window", TransparentBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
            .sound(BlockSoundSets.GLASS).strength(0.8F).noOcclusion());

    public static final Block RADIATOR = register("home_radiator", p -> new DecorBlock(p, 0.5, 2, 11, 15.5, 15, 16), metal());
    public static final Block WATER_COOLER = register("home_water_cooler", p -> new DecorBlock(p, 3, 0, 3, 13, 16, 13), metal());
    public static final Block WAITING_CHAIR = register("home_waiting_chair", p -> new DecorBlock(p, 3, 0, 3, 13, 19, 13), metal());
    public static final Block BENTWOOD_CHAIR = register("home_bentwood_chair", p -> new DecorBlock(p, 3, 0, 3, 13, 16, 13), wood());
    public static final Block OCTAGONAL_TABLE = register("home_octagonal_table", p -> new DecorBlock(p, 0, 0, 0, 16, 14, 16), wood());
    public static final Block CABINET_DESK = register("home_cabinet_desk", p -> new DecorBlock(p, 0, 0, 1, 16, 16, 16), wood());
    public static final Block WARDROBE = register("home_wardrobe", p -> new DecorBlock(p, 0, 0, 2, 16, 16, 16), wood());
    /** The new areas' pieces (20 Dec, tools/make_level0_home.py): mannequins in three poses, a chandelier, a rack of monitors, a folding chair, a yellow floor decal. */
    private static BlockBehaviour.Properties plaster() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(BlockSoundSets.STONE).strength(0.8F).noOcclusion();
    }

    public static final Block MANNEQUIN = register("home_mannequin", p -> new DecorBlock(p, 4, 0, 5, 12, 29, 11), plaster());
    public static final Block MANNEQUIN_SEATED = register("home_mannequin_seated", p -> new DecorBlock(p, 3, 0, 1, 13, 20, 12), plaster());
    public static final Block MANNEQUIN_LYING = register("home_mannequin_lying", p -> new DecorBlock(p, 3, 0, 0, 14, 4, 16), plaster());
    public static final Block CHANDELIER = register("home_chandelier", p -> new DecorBlock.Ghost(p, 3, 6, 3, 13, 16, 13), BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD).sound(BlockSoundSets.METAL).strength(1.0F).noOcclusion().lightLevel(s -> 11));
    public static final Block MONITOR_RACK = register("home_monitor_rack", p -> new DecorBlock(p, 0, 0, 4, 16, 16, 15), metal());
    public static final Block FOLDING_CHAIR = register("home_folding_chair", p -> new DecorBlock(p, 3, 0, 3, 13, 17, 13), metal());
    public static final Block FLOOR_DECAL = register("home_floor_decal", p -> new DecorBlock.Ghost(p, 3, 0, 3, 13, 1, 13), BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW).sound(BlockSoundSets.WOOL).strength(0.2F).noOcclusion());
    /** The crawlspaces' ladder (tools/make_level0_ladder.py): a LadderBlock (climbable by tag) in galvanised steel. */
    public static final Block METAL_LADDER = register("level0_metal_ladder", net.minecraft.world.level.block.LadderBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).sound(BlockSoundSets.METAL).strength(1.0F).noOcclusion());
    /** A pillar block whose look is shifted a few pixels (tools/make_level0_leaning.py), so a stack of them leans; the collision stays a straight cube. */
    public static class LeaningPillar extends Block {
        public static final IntegerProperty PAPER = IntegerProperty.create("paper", 0, 1);
        public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 8);
        public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 8);

        public LeaningPillar(BlockBehaviour.Properties props) {
            super(props);
            registerDefaultState(defaultBlockState().setValue(PAPER, 0).setValue(DX, 4).setValue(DZ, 4));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PAPER, DX, DZ);
        }
    }

    public static final Block LEANING_PILLAR = register("level0_leaning_pillar", LeaningPillar::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
            .sound(BlockSoundSets.WOOL).strength(-1.0F, 3600000.0F).noOcclusion().noLootTable());
    public static final Block WALL_TV = register("home_wall_tv", p -> new DecorBlock.Ghost(p, 1, 3, 13, 15, 13, 16), metal());

    /** The pieces the generator places by index (a {@code K_HOME} extra's third number). */
    public static final int I_PIANO = 0, I_STOOL = 1, I_TABLE = 2, I_CHAIR = 3, I_SOFA = 4, I_ARMCHAIR = 5, I_NAVY = 6, I_COFFEE = 7, I_BOOKSHELF = 8,
            I_WASHER = 9, I_BASKET = 10, I_BARREL = 11, I_BENCH = 12, I_SAFE = 13, I_TYRE = 14, I_WHEEL = 15, I_PLANKS = 16, I_RUG = 17, I_FIREPLACE = 18,
            I_PAINTING = 19, I_EASEL = 20, I_FRAME_CARVED = 21, I_FRAME_PATCH = 22, I_FRAME_MINT = 23, I_WINDOW = 24,
            I_RADIATOR = 25, I_COOLER = 26, I_WAIT_CHAIR = 27, I_BENTWOOD = 28, I_OCTAGON = 29, I_CABINET = 30, I_WARDROBE = 31, I_WALL_TV = 32,
            I_MANNEQUIN = 33, I_MANNEQUIN_SIT = 34, I_MANNEQUIN_LIE = 35, I_CHANDELIER = 36, I_RACK = 37, I_FOLDING = 38, I_DECAL = 39;

    public static final List<Block> BY_INDEX = List.of(PIANO, PIANO_STOOL, DINING_TABLE, DINING_CHAIR, RED_SOFA, RED_ARMCHAIR, NAVY_CHAIR, COFFEE_TABLE, BOOKSHELF,
            WASHING_MACHINE, WICKER_BASKET, BARREL, BENCH, SAFE, TYRE, WAGON_WHEEL, PLANKS, RUG, FIREPLACE, PAINTING, EASEL, FRAME_CARVED, FRAME_PATCHWORK,
            FRAME_MINT, LEADED_WINDOW, RADIATOR, WATER_COOLER, WAITING_CHAIR, BENTWOOD_CHAIR, OCTAGONAL_TABLE, CABINET_DESK, WARDROBE, WALL_TV,
            MANNEQUIN, MANNEQUIN_SEATED, MANNEQUIN_LYING, CHANDELIER, MONITOR_RACK, FOLDING_CHAIR, FLOOR_DECAL);

    /** Every block of the set (for the creative tab). */
    public static final List<Block> ALL = List.of(PIANO, PIANO_STOOL, DINING_TABLE, DINING_CHAIR, RED_SOFA, RED_ARMCHAIR, NAVY_CHAIR, COFFEE_TABLE, BOOKSHELF,
            WASHING_MACHINE, WICKER_BASKET, BARREL, BENCH, SAFE, TYRE, WAGON_WHEEL, PLANKS, RUG, FIREPLACE, PAINTING, EASEL, FRAME_CARVED, FRAME_PATCHWORK,
            FRAME_MINT, LEADED_WINDOW, RED_CARPET, RADIATOR, WATER_COOLER, WAITING_CHAIR, BENTWOOD_CHAIR, OCTAGONAL_TABLE, CABINET_DESK, WARDROBE, WALL_TV, MANNEQUIN, MANNEQUIN_SEATED, MANNEQUIN_LYING, CHANDELIER, MONITOR_RACK, FOLDING_CHAIR, FLOOR_DECAL, METAL_LADDER);

    /** Whether the piece at this index is in the way of walking (the planner keeps a way through, so it needs to know). */
    public static boolean blocksWalking(int index) {
        return index != I_RUG && index != I_PAINTING && index != I_FRAME_CARVED && index != I_FRAME_PATCH && index != I_FRAME_MINT && index != I_WALL_TV
                && index != I_DECAL && index != I_CHANDELIER && index != I_MANNEQUIN_LIE;
    }

    /** The state of a K_HOME extra {x, dy, z, K_HOME, facing, index, variant}. */
    public static BlockState state(int[] e) {
        Block b = BY_INDEX.get(e[5] % BY_INDEX.size());
        BlockState s = b.defaultBlockState();
        if (b instanceof DecorBlock) s = s.setValue(DecorBlock.FACING, Direction.values()[e[4]]);
        int v = e.length > 6 ? e[6] : 0;
        if (b instanceof ArtBlock) s = s.setValue(ArtBlock.ART, Math.floorMod(v, 6));
        if (b instanceof FrameBlock) s = s.setValue(FrameBlock.PART, Math.max(0, Math.min(2, v)));
        return s;
    }

    public static void init() {}
}
