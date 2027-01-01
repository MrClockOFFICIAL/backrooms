package net.lal.backrooms.dreamworld;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The Dreamworld's blocks (tools/make_dreamworld.py): clean, bright materials. Whole blocks only; plants, doors, panes and water stay as they are. */
public final class DreamBlocks {
    private DreamBlocks() {}

    private static BlockBehaviour.Properties solid(MapColor c, net.minecraft.world.level.block.SoundType s) {
        return indestructible(c, s);
    }

    public static final Block GRASS = register("dream_grass", Block::new, solid(MapColor.GRASS, SoundType.GRASS));
    public static final Block DIRT = register("dream_dirt", Block::new, solid(MapColor.DIRT, SoundType.GRAVEL));
    public static final Block STONE = register("dream_stone", Block::new, solid(MapColor.STONE, SoundType.STONE));
    public static final Block TURF_LIGHT = register("dream_turf_light", Block::new, solid(MapColor.GRASS, SoundType.GRASS));
    public static final Block TURF_DARK = register("dream_turf_dark", Block::new, solid(MapColor.GRASS, SoundType.GRASS));
    public static final Block CLIFF = register("dream_cliff", Block::new, solid(MapColor.PLANT, SoundType.MOSS));
    public static final Block PLASTER = register("dream_plaster", Block::new, solid(MapColor.SNOW, SoundType.STONE));
    public static final Block PLASTER_GRAY = register("dream_plaster_gray", Block::new, solid(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE));
    public static final Block PLASTER_BLUE = register("dream_plaster_blue", Block::new, solid(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE));
    public static final Block PLASTER_PINK = register("dream_plaster_pink", Block::new, solid(MapColor.COLOR_PINK, SoundType.STONE));
    public static final Block TOWER = register("dream_tower", Block::new, solid(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE));
    public static final Block BEAM = register("dream_beam", Block::new, solid(MapColor.SNOW, SoundType.STONE));
    public static final Block ROOF_GRAY = register("dream_roof_gray", Block::new, solid(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block ROOF_BLACK = register("dream_roof_black", Block::new, solid(MapColor.COLOR_BLACK, SoundType.STONE));
    public static final Block ROOF_WHITE = register("dream_roof_white", Block::new, solid(MapColor.SNOW, SoundType.STONE));
    public static final Block ROOF_STAIRS_GRAY = register("dream_roof_stairs_gray", p -> new BackroomsMod.IndestructibleStairBlock(ROOF_GRAY.defaultBlockState(), p), solid(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block ROOF_STAIRS_BLACK = register("dream_roof_stairs_black", p -> new BackroomsMod.IndestructibleStairBlock(ROOF_BLACK.defaultBlockState(), p), solid(MapColor.COLOR_BLACK, SoundType.STONE));
    public static final Block ROOF_STAIRS_WHITE = register("dream_roof_stairs_white", p -> new BackroomsMod.IndestructibleStairBlock(ROOF_WHITE.defaultBlockState(), p), solid(MapColor.SNOW, SoundType.STONE));
    public static final Block SEAT_STAIRS = register("dream_seat_stairs", p -> new BackroomsMod.IndestructibleStairBlock(PLASTER.defaultBlockState(), p), solid(MapColor.COLOR_RED, SoundType.WOOD));
    public static final Block WINDOW_BLACK = register("dream_window_black", Block::new, solid(MapColor.COLOR_BLACK, SoundType.GLASS));
    public static final Block ASPHALT = register("dream_asphalt", Block::new, solid(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block STRIPE = register("dream_stripe", Block::new, solid(MapColor.COLOR_YELLOW, SoundType.STONE));
    public static final Block FLOOR_GRAY = register("dream_floor_gray", Block::new, solid(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE));
    public static final Block PATH_BLUE = register("dream_path_blue", Block::new, solid(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE));
    public static final Block PATH_DIRT = register("dream_path_dirt", Block::new, solid(MapColor.DIRT, SoundType.GRAVEL));
    public static final Block OAK_PANEL = register("dream_oak_panel", Block::new, solid(MapColor.WOOD, SoundType.WOOD));
    public static final Block OAK_FLOOR = register("dream_oak_floor", Block::new, solid(MapColor.WOOD, SoundType.WOOD));
    public static final Block TRIM_BLUE = register("dream_trim_blue", Block::new, solid(MapColor.COLOR_BLUE, SoundType.WOOD));
    public static final Block CURTAIN = register("dream_curtain", p -> new net.lal.backrooms.level94.DecorBlock.Ghost(p, 0, 0, 9, 15, 16, 16), solid(MapColor.SNOW, SoundType.WOOL).noOcclusion());
    public static final Block SOFA = register("dream_sofa", Block::new, solid(MapColor.COLOR_GREEN, SoundType.WOOL));
    public static final Block LAMP = register("dream_lamp", Block::new, solid(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15));

    // plants: they break at once, and drop themselves
    private static BlockBehaviour.Properties plant(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).sound(SoundType.GRASS).noCollision().instabreak().replaceable().offsetType(BlockBehaviour.OffsetType.XZ)
                .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED);
    }

    public static final Block SHORT_GRASS = register("dream_short_grass", DreamPlant::new, plant(MapColor.PLANT));
    public static final Block TALL_GRASS = register("dream_tall_grass", p -> new DreamPlant(p, 15), plant(MapColor.PLANT));
    public static final Block POPPY = register("dream_poppy", DreamPlant::new, plant(MapColor.COLOR_RED));
    public static final Block CORNFLOWER = register("dream_cornflower", DreamPlant::new, plant(MapColor.COLOR_BLUE));
    public static final Block WILDFLOWER = register("dream_wildflower", DreamPlant::new, plant(MapColor.COLOR_YELLOW));
    public static final Block DREAMBLOOM = register("dream_dreambloom", DreamPlant::new, plant(MapColor.COLOR_PINK));

    // dreamwood: an ordinary breakable wood
    private static BlockBehaviour.Properties wood(float strength) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).sound(SoundType.WOOD).strength(strength, 3.0F);
    }

    public static final Block LOG = register("dream_log", net.minecraft.world.level.block.RotatedPillarBlock::new, wood(2.0F));
    public static final Block STRIPPED_LOG = register("dream_stripped_log", net.minecraft.world.level.block.RotatedPillarBlock::new, wood(2.0F));
    public static final Block PLANKS = register("dream_planks", Block::new, wood(2.0F));
    public static final Block WOOD_STAIRS = register("dream_wood_stairs", p -> new BackroomsMod.IndestructibleStairBlock(PLANKS.defaultBlockState(), p), wood(2.0F));
    public static final Block WOOD_SLAB = register("dream_wood_slab", net.minecraft.world.level.block.SlabBlock::new, wood(2.0F));
    public static final Block WOOD_FENCE = register("dream_wood_fence", DreamFence::new, wood(2.0F));
    public static final Block LEAVES = register("dream_leaves", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.GRASS)
            .strength(0.2F).noOcclusion());
    public static final Block SAPLING = register("dream_sapling", DreamSapling::new, plant(MapColor.PLANT));

    // railings and lights
    public static final Block RAILING = register("dream_railing", DreamRailing::new, solid(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block HANGING_LAMP = register("dream_hanging_lamp", p -> new net.lal.backrooms.level94.DecorBlock.Ghost(p, 4.5, 4.5, 4.5, 11.5, 16, 11.5),
            solid(MapColor.GOLD, SoundType.METAL).noOcclusion().lightLevel(s -> 15));
    public static final Block POST_LAMP = register("dream_post_lamp", p -> new net.lal.backrooms.level94.DecorBlock(p, 4, 0, 4, 12, 14, 12),
            solid(MapColor.GOLD, SoundType.METAL).noOcclusion().lightLevel(s -> 15));
    public static final Block STRIP_LIGHT = register("dream_strip_light", p -> new net.lal.backrooms.level94.DecorBlock.Ghost(p, 1, 13, 5, 15, 16, 11),
            solid(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> 15));
    public static final Block GLOW_GREEN = register("dream_glow_green", Block::new, solid(MapColor.COLOR_LIGHT_GREEN, SoundType.GLASS).lightLevel(s -> 13));

    /** A paper lying on the ground: take it to read it (one of the Dreamworld's fifteen). */
    public static final Block PAPER = register("dream_paper", DreamPaper::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).sound(SoundType.WOOL)
            .noCollision().instabreak().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));

    // ------------------------------------------------------------------ the remodel of 27 Dec (tools/make_dream_remodel.py)
    private static Block cube(String n, MapColor c, SoundType s) { return register(n, Block::new, solid(c, s)); }
    private static Block stair(String n, MapColor c, SoundType s) { return register(n, p -> new BackroomsMod.IndestructibleStairBlock(PLASTER.defaultBlockState(), p), solid(c, s)); }
    private static Block slab(String n, MapColor c, SoundType s) { return register(n, net.minecraft.world.level.block.SlabBlock::new, solid(c, s)); }
    private static Block glass(String n, MapColor c) { return register(n, p -> new net.minecraft.world.level.block.TransparentBlock(p) {}, solid(c, SoundType.GLASS).noOcclusion()); }
    private static Block decor(String n, MapColor c, SoundType s, double... b) {
        return register(n, p -> new net.lal.backrooms.level94.DecorBlock(p, b[0], b[1], b[2], b[3], b[4], b[5]), solid(c, s).noOcclusion());
    }
    private static Block ghost(String n, MapColor c, SoundType s, double... b) {
        return register(n, p -> new net.lal.backrooms.level94.DecorBlock.Ghost(p, b[0], b[1], b[2], b[3], b[4], b[5]), solid(c, s).noOcclusion());
    }
    private static Block pane(String n) { return register(n, DreamRailing::new, solid(MapColor.COLOR_LIGHT_BLUE, SoundType.GLASS).noOcclusion()); }
    private static Block door(String n, MapColor c, net.minecraft.world.level.block.state.properties.BlockSetType t, SoundType s) {
        return register(n, p -> new net.minecraft.world.level.block.DoorBlock(t, p) {}, solid(c, s).noOcclusion());
    }

    public static final Block LIME_STRIP = decor("dream_lime_strip", MapColor.GRASS, SoundType.GRASS, 0, 0, 0, 16, 1, 16);
    public static final Block WHITE_STAIRS = stair("dream_white_stairs", MapColor.SNOW, SoundType.STONE);
    public static final Block WHITE_SLAB = slab("dream_white_slab", MapColor.SNOW, SoundType.STONE);
    public static final Block CREAM_SLAB = slab("dream_cream_slab", MapColor.SAND, SoundType.STONE);
    public static final Block ROOF_SLAB_WHITE = slab("dream_roof_slab_white", MapColor.SNOW, SoundType.STONE);
    public static final Block GRAVEL_ROAD = cube("dream_gravel_road", MapColor.STONE, SoundType.STONE);
    public static final Block DARK_BOARDS = cube("dream_dark_boards", MapColor.PODZOL, SoundType.WOOD);
    public static final Block SEAT_BLOCK = cube("dream_seat_block", MapColor.COLOR_RED, SoundType.WOOD);
    public static final Block SEAT_SLAB = slab("dream_seat_slab", MapColor.COLOR_RED, SoundType.WOOD);
    public static final Block COBBLE = cube("dream_cobble", MapColor.STONE, SoundType.STONE);
    public static final Block BAMBOO = cube("dream_bamboo", MapColor.COLOR_YELLOW, SoundType.BAMBOO_WOOD);
    public static final Block BAMBOO_SLAB = slab("dream_bamboo_slab", MapColor.COLOR_YELLOW, SoundType.BAMBOO_WOOD);
    public static final Block SOFA_STAIRS = stair("dream_sofa_stairs", MapColor.COLOR_CYAN, SoundType.WOOL);
    public static final Block SOFA_SLAB = slab("dream_sofa_slab", MapColor.COLOR_CYAN, SoundType.WOOL);
    public static final Block RUG = decor("dream_rug", MapColor.COLOR_LIGHT_GREEN, SoundType.WOOL, 0, 0, 0, 16, 1, 16);
    public static final Block IVY = ghost("dream_ivy", MapColor.PLANT, SoundType.VINE, 0, 0, 14, 16, 16, 16);
    public static final Block TRAILER = ghost("dream_trailer", MapColor.PLANT, SoundType.VINE, 1, 0, 1, 15, 16, 15);
    public static final Block GLASS = glass("dream_glass", MapColor.COLOR_LIGHT_BLUE);
    public static final Block GLOBE = glass("dream_globe", MapColor.COLOR_LIGHT_BLUE);
    public static final Block GLASS_GREEN = glass("dream_glass_green", MapColor.COLOR_LIGHT_GREEN);
    public static final Block PANE = pane("dream_pane");
    public static final Block PANE_ROSE = pane("dream_pane_rose");
    public static final Block CLOUD = register("dream_cloud", p -> new net.minecraft.world.level.block.TransparentBlock(p) {}, solid(MapColor.SNOW, SoundType.SNOW).noCollision().lightLevel(s -> 13));
    public static final Block MIST = register("dream_mist", p -> new net.minecraft.world.level.block.TransparentBlock(p) {}, solid(MapColor.SNOW, SoundType.SNOW).noCollision().noOcclusion());
    public static final Block CHAIN = ghost("dream_chain", MapColor.METAL, SoundType.CHAIN, 6, 0, 6, 10, 16, 10);
    public static final Block POLE = decor("dream_pole", MapColor.COLOR_YELLOW, SoundType.BAMBOO_WOOD, 6, 0, 6, 10, 16, 10);
    public static final Block WHITE_POST = decor("dream_white_post", MapColor.SNOW, SoundType.STONE, 5, 0, 5, 11, 16, 11);
    public static final Block BUTTON = ghost("dream_button", MapColor.STONE, SoundType.STONE, 5, 6, 14, 11, 10, 16);
    public static final Block DOOR_WHITE = door("dream_door_white", MapColor.METAL, net.minecraft.world.level.block.state.properties.BlockSetType.OAK, SoundType.METAL);
    public static final Block DOOR_RED = door("dream_door_red", MapColor.COLOR_RED, net.minecraft.world.level.block.state.properties.BlockSetType.OAK, SoundType.WOOD);
    /** The slits: nothing stops you slipping through one. */
    public static final Block SLIT_OAK = ghost("dream_slit_oak", MapColor.WOOD, SoundType.WOOD, 0, 0, 0, 16, 16, 16);
    public static final Block SLIT_WHITE = ghost("dream_slit_white", MapColor.SNOW, SoundType.STONE, 0, 0, 0, 16, 16, 16);
    public static final Block PALE_GRASS = register("dream_pale_grass", p -> new DreamPlant(p, 15), plant(MapColor.PLANT));
    public static final Block POPPY_BUSH = register("dream_poppy_bush", p -> new DreamPlant(p, 15), plant(MapColor.COLOR_RED));
    private static Block pot(String k) { return decor("dream_pot_" + k, MapColor.TERRACOTTA_RED, SoundType.STONE, 4, 0, 4, 12, 7, 12); }
    public static final Block POT_WHITE = pot("white"), POT_BLUE = pot("blue"), POT_VIOLET = pot("violet"), POT_ORANGE = pot("orange"), POT_FERN = pot("fern");

    // ------------------------------------------------------------------ the eleven rarer places (tools/make_dream_places.py)
    private static Block bright(String n, MapColor c, SoundType s, int light) { return register(n, Block::new, solid(c, s).lightLevel(st -> light)); }
    private static Block sunk(String n, MapColor c) { return ghost(n, c, SoundType.WET_GRASS, 0, 0, 0, 16, 9, 16); }
    public static final Block SAND = cube("dream_sand", MapColor.SAND, SoundType.SAND);
    public static final Block DOOR_BLUE = door("dream_door_blue", MapColor.COLOR_BLUE, net.minecraft.world.level.block.state.properties.BlockSetType.OAK, SoundType.WOOD);
    public static final Block DOOR_YELLOW = door("dream_door_yellow", MapColor.COLOR_YELLOW, net.minecraft.world.level.block.state.properties.BlockSetType.OAK, SoundType.WOOD);
    public static final Block DOOR_GREEN = door("dream_door_green", MapColor.COLOR_GREEN, net.minecraft.world.level.block.state.properties.BlockSetType.OAK, SoundType.WOOD);
    public static final Block DOOR_PINK = door("dream_door_pink", MapColor.COLOR_PINK, net.minecraft.world.level.block.state.properties.BlockSetType.OAK, SoundType.WOOD);
    /** What's behind a door that goes somewhere: white light, and a board across the back. */
    public static final Block DOORLIGHT = register("dream_doorlight", p -> new net.lal.backrooms.level94.DecorBlock(p, 0, 0, 0, 16, 16, 2), solid(MapColor.SNOW, SoundType.WOOD).noOcclusion().lightLevel(s -> 12));
    /** The thin white frame of a door that stands by itself: a post on each side (facing west and east) and the piece across the top. */
    public static final Block DOOR_POST = register("dream_door_post", p -> new net.lal.backrooms.level94.DecorBlock(p, 0, 0, 0, 16, 16, 4) {
        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos q, net.minecraft.world.phys.shapes.CollisionContext c) {
            return s.getValue(FACING) == net.minecraft.core.Direction.WEST ? Block.box(12, 0, 0, 16, 16, 4) : Block.box(0, 0, 0, 4, 16, 4);
        }
    }, solid(MapColor.SNOW, SoundType.WOOD).noOcclusion());
    public static final Block DOOR_LINTEL = decor("dream_door_lintel", MapColor.SNOW, SoundType.WOOD, 0, 0, 0, 16, 4, 4);
    /** Clear water up to the knee, that you can walk through: with nothing in it, or with something growing in it. */
    public static final Block SHALLOWS = ghost("dream_shallows", MapColor.WATER, SoundType.WET_GRASS, 0, 0, 0, 16, 9, 16);
    /** An indoor ceiling with an even light on it. */
    public static final Block CEILING = bright("dream_ceiling", MapColor.SNOW, SoundType.STONE, 6);
    public static final Block SUNK_GRASS = sunk("dream_sunk_grass", MapColor.PLANT), SUNK_YELLOW = sunk("dream_sunk_yellow", MapColor.COLOR_YELLOW), SUNK_PINK = sunk("dream_sunk_pink", MapColor.COLOR_PINK);
    public static final Block BALLOON_RED = cube("dream_balloon_red", MapColor.COLOR_RED, SoundType.WOOL), BALLOON_YELLOW = cube("dream_balloon_yellow", MapColor.COLOR_YELLOW, SoundType.WOOL),
            BALLOON_BLUE = cube("dream_balloon_blue", MapColor.COLOR_LIGHT_BLUE, SoundType.WOOL), BALLOON_WHITE = cube("dream_balloon_white", MapColor.SNOW, SoundType.WOOL);
    public static final Block WICKER = cube("dream_wicker", MapColor.COLOR_BROWN, SoundType.BAMBOO_WOOD);
    public static final Block ROPE = ghost("dream_rope", MapColor.WOOD, SoundType.WOOL, 7, 0, 7, 9, 16, 9);
    public static final Block CARPET = cube("dream_carpet", MapColor.COLOR_RED, SoundType.WOOL);
    public static final Block WALLPAPER = cube("dream_wallpaper", MapColor.SAND, SoundType.STONE), WAINSCOT = cube("dream_wainscot", MapColor.SNOW, SoundType.WOOD);
    public static final Block SKY_PAINT = bright("dream_sky_paint", MapColor.COLOR_LIGHT_BLUE, SoundType.STONE, 9), CLOUD_PAINT = bright("dream_cloud_paint", MapColor.SNOW, SoundType.STONE, 9);
    public static final Block GLASS_MIST = glass("dream_glass_mist", MapColor.SNOW);
    public static final Block CLASS_FLOOR = cube("dream_class_floor", MapColor.WOOD, SoundType.WOOD), PLASTER_CREAM = cube("dream_plaster_cream", MapColor.SAND, SoundType.STONE),
            CHALKBOARD = cube("dream_chalkboard", MapColor.COLOR_GREEN, SoundType.STONE), CUBBY = decor("dream_cubby", MapColor.WOOD, SoundType.WOOD, 0, 0, 4, 16, 16, 16);
    public static final Block DESK = decor("dream_desk", MapColor.WOOD, SoundType.WOOD, 0, 0, 2, 16, 12, 14), CHAIR = decor("dream_chair", MapColor.COLOR_LIGHT_BLUE, SoundType.WOOD, 3, 0, 3, 13, 8, 13);
    public static final Block STARS_YELLOW = ghost("dream_stars_yellow", MapColor.COLOR_YELLOW, SoundType.WOOL, 3, 0, 3, 13, 16, 13), STARS_BLUE = ghost("dream_stars_blue", MapColor.COLOR_LIGHT_BLUE, SoundType.WOOL, 3, 0, 3, 13, 16, 13);
    public static final Block RAILS = ghost("dream_rails", MapColor.METAL, SoundType.METAL, 0, 0, 0, 16, 3, 16);
    public static final Block MOON = bright("dream_moon", MapColor.SNOW, SoundType.STONE, 12), MOON_DARK = bright("dream_moon_dark", MapColor.COLOR_LIGHT_GRAY, SoundType.STONE, 10);
    public static final Block MOON_TURF = cube("dream_moon_turf", MapColor.SNOW, SoundType.GRASS), WHITE_LEAVES = cube("dream_white_leaves", MapColor.SNOW, SoundType.GRASS);
    public static final Block MOONFLOWER = register("dream_moonflower", DreamPlant::new, plant(MapColor.SNOW).lightLevel(s -> 6)), WHITE_GRASS = register("dream_white_grass", DreamPlant::new, plant(MapColor.SNOW));

    public static final List<Block> ALL = java.util.stream.Stream.concat(java.util.stream.Stream.of(GRASS, DIRT, STONE, TURF_LIGHT, TURF_DARK, CLIFF, PLASTER, PLASTER_GRAY, PLASTER_BLUE, PLASTER_PINK, TOWER, BEAM,
            ROOF_GRAY, ROOF_BLACK, ROOF_WHITE, ROOF_STAIRS_GRAY, ROOF_STAIRS_BLACK, ROOF_STAIRS_WHITE, SEAT_STAIRS, WINDOW_BLACK, ASPHALT, STRIPE, FLOOR_GRAY, PATH_BLUE,
            PATH_DIRT, OAK_PANEL, OAK_FLOOR, TRIM_BLUE, CURTAIN, SOFA, LAMP,
            SHORT_GRASS, TALL_GRASS, POPPY, CORNFLOWER, WILDFLOWER, DREAMBLOOM, LOG, STRIPPED_LOG, PLANKS, WOOD_STAIRS, WOOD_SLAB, WOOD_FENCE, LEAVES, SAPLING,
            RAILING, HANGING_LAMP, POST_LAMP, STRIP_LIGHT, GLOW_GREEN, PAPER),
            java.util.stream.Stream.of(LIME_STRIP, WHITE_STAIRS, WHITE_SLAB, CREAM_SLAB, ROOF_SLAB_WHITE, GRAVEL_ROAD, DARK_BOARDS, SEAT_BLOCK, SEAT_SLAB, COBBLE, BAMBOO, BAMBOO_SLAB,
                    SOFA_STAIRS, SOFA_SLAB, RUG, IVY, TRAILER, GLASS, GLOBE, GLASS_GREEN, PANE, PANE_ROSE, CLOUD, MIST, CHAIN, POLE, WHITE_POST, BUTTON, DOOR_WHITE, DOOR_RED,
                    SLIT_OAK, SLIT_WHITE, PALE_GRASS, POPPY_BUSH, POT_WHITE, POT_BLUE, POT_VIOLET, POT_ORANGE, POT_FERN,
                    SAND, DOOR_BLUE, DOOR_YELLOW, DOOR_GREEN, DOOR_PINK, DOORLIGHT, DOOR_POST, DOOR_LINTEL, SHALLOWS, CEILING, SUNK_GRASS, SUNK_YELLOW, SUNK_PINK, BALLOON_RED, BALLOON_YELLOW, BALLOON_BLUE, BALLOON_WHITE, WICKER, ROPE,
                    CARPET, WALLPAPER, WAINSCOT, SKY_PAINT, CLOUD_PAINT, GLASS_MIST, CLASS_FLOOR, PLASTER_CREAM, CHALKBOARD, CUBBY, DESK, CHAIR, STARS_YELLOW, STARS_BLUE, RAILS,
                    MOON, MOON_DARK, MOON_TURF, WHITE_LEAVES, MOONFLOWER, WHITE_GRASS)).toList();

    public static void init() {}
}
