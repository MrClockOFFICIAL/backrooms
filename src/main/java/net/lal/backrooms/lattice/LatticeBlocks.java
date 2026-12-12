package net.lal.backrooms.lattice;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;

/** The Lattice's blocks (tools/make_lattice.py): flat black, white and gray beams, slats, and the numbered plates. */
public final class LatticeBlocks {
    private LatticeBlocks() {}

    public static final Block BLACK = register("lattice_black", Block::new, indestructible(MapColor.COLOR_BLACK, BlockSoundSets.STONE));
    public static final Block WHITE = register("lattice_white", Block::new, indestructible(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block GRAY = register("lattice_gray", Block::new, indestructible(MapColor.COLOR_GRAY, BlockSoundSets.STONE));
    public static final Block SLAT = register("lattice_slat", Block::new, indestructible(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block PLATE = register("lattice_plate", PlateBlock::new, indestructible(MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.METAL));
    /** A sheet lying on a beam: take it to read it (the Lattice's papers, rdd/Lore place "lattice"). */
    public static final Block PAPER = register("lattice_paper", p -> new net.lal.backrooms.dreamworld.DreamPaper(p) {
        @Override
        protected String place() {
            return net.lal.backrooms.rdd.Lore.LATTICE;
        }
    }, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).sound(BlockSoundSets.WOOL)
            .noCollision().instabreak().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
    public static final List<Block> ALL = List.of(BLACK, WHITE, GRAY, SLAT, PLATE);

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

    public static void init() {}
}
