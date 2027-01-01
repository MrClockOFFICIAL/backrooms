package net.lal.backrooms.lattice;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;

/** The Lattice's blocks (tools/make_lattice.py): flat black, white and gray beams, slats, and the numbered plates. */
public final class LatticeBlocks {
    private LatticeBlocks() {}

    public static final Block BLACK = register("lattice_black", Block::new, indestructible(MapColor.COLOR_BLACK, SoundType.STONE));
    public static final Block WHITE = register("lattice_white", Block::new, indestructible(MapColor.SNOW, SoundType.STONE));
    public static final Block GRAY = register("lattice_gray", Block::new, indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block SLAT = register("lattice_slat", Block::new, indestructible(MapColor.SNOW, SoundType.STONE));
    /** The same beams where the big lattice stands in their light (LatticePlan). */
    public static final Block WHITE_SHADE = register("lattice_white_shade", Block::new, indestructible(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE));
    public static final Block GRAY_SHADE = register("lattice_gray_shade", Block::new, indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block WHITE_STAIRS = register("lattice_white_stairs", p -> new net.lal.backrooms.BackroomsMod.IndestructibleStairBlock(WHITE.defaultBlockState(), p), indestructible(MapColor.SNOW, SoundType.STONE));
    public static final Block GRAY_STAIRS = register("lattice_gray_stairs", p -> new net.lal.backrooms.BackroomsMod.IndestructibleStairBlock(GRAY.defaultBlockState(), p), indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block BLACK_STAIRS = register("lattice_black_stairs", p -> new net.lal.backrooms.BackroomsMod.IndestructibleStairBlock(BLACK.defaultBlockState(), p), indestructible(MapColor.COLOR_BLACK, SoundType.STONE));
    public static final Block PLATE = register("lattice_plate", PlateBlock::new, indestructible(MapColor.COLOR_LIGHT_GRAY, SoundType.METAL));
    /** A sheet lying on a beam: take it to read it (the Lattice's papers, rdd/Lore place "lattice"). */
    public static final Block PAPER = register("lattice_paper", p -> new net.lal.backrooms.dreamworld.DreamPaper(p) {
        @Override
        protected String place() {
            return net.lal.backrooms.rdd.Lore.LATTICE;
        }
    }, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).sound(SoundType.WOOL)
            .noCollision().instabreak().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
    /** The lair's: a few bowls, or a heap of them; what he has scratched in the cage's wall (three across, two down); a standing mirror, turned to the wall. */
    public static final Block BOWLS = register("lattice_bowls", BowlsBlock::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block SCRATCHED = register("lattice_scratched", ScratchedBlock::new, indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block MIRROR = register("lattice_mirror", MirrorBlock::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final List<Block> ALL = List.of(BLACK, WHITE, GRAY, WHITE_SHADE, GRAY_SHADE, WHITE_STAIRS, GRAY_STAIRS, BLACK_STAIRS, SLAT, PLATE, SCRATCHED, BOWLS, MIRROR);

    /** A small engraved plate on a beam: a single digit, nothing else. */
    public static class PlateBlock extends Block {
        public static final IntegerProperty NUMBER = IntegerProperty.create("number", 0, 9);

        public PlateBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(NUMBER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(NUMBER);
        }
    }

    public static class BowlsBlock extends Block {
        public static final IntegerProperty BOWLS = IntegerProperty.create("bowls", 1, 3);
        private static final net.minecraft.world.phys.shapes.VoxelShape LOW = Block.box(2, 0, 2, 14, 4, 14);

        public BowlsBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(BOWLS, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BOWLS); }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return s.getValue(BOWLS) == 3 ? net.minecraft.world.phys.shapes.Shapes.block() : LOW;
        }
    }

    public static class ScratchedBlock extends Block {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);

        public ScratchedBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART); }
    }

    /** Two blocks high, against the wall to the north. */
    public static class MirrorBlock extends Block {
        private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = Block.box(1, 0, 0, 15, 16, 4);

        public MirrorBlock(Properties p) { super(p); }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) { return SHAPE; }
    }

    public static void init() {}
}
