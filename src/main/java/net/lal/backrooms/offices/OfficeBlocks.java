package net.lal.backrooms.offices;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.studio.StudioShapes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** What the Office Floors are built of (tools/make_offices.py). All indestructible. */
public final class OfficeBlocks {
    private OfficeBlocks() {}

    public static void init() {}

    /** A floor covering and its dirty version. */
    public record Carpet(Block clean, Block dirty) {}

    /** A wall finish: plain, with the baseboard, peeling, water-stained, and dirty with the baseboard. */
    public record Paint(Block plain, Block base, Block peeling, Block stained, Block dirtyBase) {}

    private static Block hard(String n, MapColor c) {
        return register(n, Block::new, indestructible(c, SoundType.STONE));
    }

    private static Carpet carpet(String n, MapColor c) {
        return new Carpet(register("office_carpet_" + n, Block::new, indestructible(c, SoundType.WOOL)), register("office_carpet_" + n + "_dirty", Block::new, indestructible(c, SoundType.WOOL)));
    }

    private static Paint paint(String n, MapColor c) {
        String w = "office_wall_" + n;
        return new Paint(hard(w, c), hard(w + "_base", c), hard(w + "_peeling", c), hard(w + "_stained", c), hard(w + "_dirty_base", c));
    }

    public static final Carpet BLUE = carpet("blue", MapColor.COLOR_LIGHT_BLUE), CHARCOAL = carpet("charcoal", MapColor.COLOR_GRAY), BLACK = carpet("black", MapColor.COLOR_BLACK),
            SPECKLED = carpet("speckled", MapColor.COLOR_LIGHT_GRAY), BEIGE = carpet("beige", MapColor.SAND), TILES = carpet("tiles", MapColor.COLOR_GRAY);
    public static final Block SLAB = hard("office_slab", MapColor.STONE);
    public static final Paint WHITE = paint("white", MapColor.SNOW), CREAM = paint("beige", MapColor.SAND), PALE = paint("blue", MapColor.COLOR_LIGHT_BLUE);
    public static final Block CONCRETE = hard("office_concrete", MapColor.STONE), PANEL = hard("office_panel", MapColor.WOOD), PANEL_BASE = hard("office_panel_base", MapColor.WOOD);
    public static final Block CEILING = hard("office_ceiling", MapColor.SNOW), CEILING_STAINED = hard("office_ceiling_stained", MapColor.SNOW);
    /** The lights: worked by the switches as Level 0's are. STYLE: 0 a prismatic lens, 1 louvred, 2 plain, 3 one tube dead. */
    public static final Block PILLAR_ROUND = register("office_pillar_round", Round::new, indestructible(MapColor.SNOW, SoundType.STONE).noOcclusion());

    /** A round pillar. */
    public static class Round extends Block {
        private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = Block.box(2.5, 0, 2.5, 13.5, 16, 13.5);

        public Round(net.minecraft.world.level.block.state.BlockBehaviour.Properties p) { super(p); }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p,
                                                                      net.minecraft.world.phys.shapes.CollisionContext c) { return SHAPE; }
    }

    /** An outside window, two panes high; the lower one has a sill. */
    public static class Window extends StudioShapes.Inset {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty SILL = net.minecraft.world.level.block.state.properties.BooleanProperty.create("sill");

        public Window(net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
            super(p, 9);
            registerDefaultState(defaultBlockState().setValue(SILL, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, net.minecraft.world.level.block.state.BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(SILL);
        }
    }

    public static final Block TROFFER = register("office_troffer", LightPanelBlock::new, indestructible(MapColor.SNOW, SoundType.STONE).lightLevel(s -> s.getValue(LightPanelBlock.LIT) ? 15 : 0));
    public static final Block TROFFER_FLICKER = register("office_troffer_flicker", FlickeringLightBlock::new, indestructible(MapColor.SNOW, SoundType.STONE).lightLevel(s -> s.getValue(FlickeringLightBlock.LIT) ? 14 : 0));
    /** Windows with light in them and never a view. */
    public static final Block WINDOW = register("office_window_day", Window::new, indestructible(MapColor.SNOW, SoundType.GLASS).noOcclusion().lightLevel(s -> 12)),
            WINDOW_FROST = register("office_window_frost", Window::new, indestructible(MapColor.COLOR_LIGHT_GRAY, SoundType.GLASS).noOcclusion().lightLevel(s -> 6));
}
