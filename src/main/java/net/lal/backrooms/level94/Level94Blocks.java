package net.lal.backrooms.level94;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.PropBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;

/** Level 94's blocks: the stuff of a hand-made town. All of it, like the rest of the backrooms, can't be broken in survival. */
public final class Level94Blocks {
    private static Block cube(String name, MapColor c, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> s) {
        return register(name, Block::new, indestructible(c, s));
    }

    public static final Block GRASS = cube("l94_grass", MapColor.GRASS, BlockSoundSets.WOOL);
    public static final Block GRASS_DARK = cube("l94_grass_dark", MapColor.GRASS, BlockSoundSets.WOOL);
    public static final Block DIRT = cube("l94_dirt", MapColor.DIRT, BlockSoundSets.GRAVEL);
    public static final Block ROAD = cube("l94_road", MapColor.STONE, BlockSoundSets.STONE);
    public static final Block SIDEWALK = cube("l94_sidewalk", MapColor.SAND, BlockSoundSets.STONE);
    public static final Block SIDING_CREAM = cube("l94_siding_cream", MapColor.SAND, BlockSoundSets.WOOD);
    public static final Block SIDING_YELLOW = cube("l94_siding_yellow", MapColor.COLOR_YELLOW, BlockSoundSets.WOOD);
    public static final Block SIDING_BLUE = cube("l94_siding_blue", MapColor.COLOR_LIGHT_BLUE, BlockSoundSets.WOOD);
    public static final Block SIDING_PINK = cube("l94_siding_pink", MapColor.COLOR_PINK, BlockSoundSets.WOOD);
    public static final Block SIDING_WHITE = cube("l94_siding_white", MapColor.SNOW, BlockSoundSets.WOOD);
    public static final Block SIDING_GREEN = cube("l94_siding_green", MapColor.COLOR_LIGHT_GREEN, BlockSoundSets.WOOD);
    public static final List<Block> SIDINGS = List.of(SIDING_CREAM, SIDING_YELLOW, SIDING_BLUE, SIDING_PINK, SIDING_WHITE, SIDING_GREEN);
    public static final Block TRIM = cube("l94_trim", MapColor.SNOW, BlockSoundSets.WOOD);
    public static final Block ROOF_BROWN = cube("l94_roof_brown", MapColor.COLOR_BROWN, BlockSoundSets.WOOD);
    public static final Block ROOF_RED = cube("l94_roof_red", MapColor.COLOR_RED, BlockSoundSets.WOOD);
    public static final Block ROOF_SLATE = cube("l94_roof_slate", MapColor.COLOR_GRAY, BlockSoundSets.WOOD);
    public static final Block ROOF_BROWN_STAIRS = stairs("l94_roof_brown_stairs", ROOF_BROWN);
    public static final Block ROOF_RED_STAIRS = stairs("l94_roof_red_stairs", ROOF_RED);
    public static final Block ROOF_SLATE_STAIRS = stairs("l94_roof_slate_stairs", ROOF_SLATE);
    public static final Block ROOF_BROWN_SLAB = slab("l94_roof_brown_slab");
    public static final Block ROOF_RED_SLAB = slab("l94_roof_red_slab");
    public static final Block ROOF_SLATE_SLAB = slab("l94_roof_slate_slab");
    public static final List<Block> ROOFS = List.of(ROOF_BROWN, ROOF_RED, ROOF_SLATE);
    public static final List<Block> ROOF_STAIRS = List.of(ROOF_BROWN_STAIRS, ROOF_RED_STAIRS, ROOF_SLATE_STAIRS);
    public static final List<Block> ROOF_SLABS = List.of(ROOF_BROWN_SLAB, ROOF_RED_SLAB, ROOF_SLATE_SLAB);
    public static final Block WINDOW = register("l94_window", net.minecraft.world.level.block.TransparentBlock::new, indestructible(MapColor.SNOW, BlockSoundSets.GLASS).noOcclusion());
    public static final Block HOUSE_DOOR = cube("l94_house_door", MapColor.COLOR_BROWN, BlockSoundSets.WOOD);
    public static final Block HOUSE_DOOR_TOP = cube("l94_house_door_top", MapColor.COLOR_BROWN, BlockSoundSets.WOOD);
    public static final Block BRICK = cube("l94_brick", MapColor.COLOR_RED, BlockSoundSets.STONE);
    public static final Block FOUNTAIN_STONE = cube("l94_fountain_stone", MapColor.QUARTZ, BlockSoundSets.STONE);
    public static final Block CASTLE_WALL = cube("l94_castle_wall", MapColor.QUARTZ, BlockSoundSets.STONE);
    public static final Block TRIAL_WALL = cube("l94_trial_wall", MapColor.STONE, BlockSoundSets.STONE);
    public static final Block TRIAL_WHITE = cube("l94_trial_white", MapColor.SNOW, BlockSoundSets.STONE);
    public static final Block TRIAL_BLACK = cube("l94_trial_black", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block TRIAL_FLOOR = cube("l94_trial_floor", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block TRIAL_PILLAR = cube("l94_trial_pillar", MapColor.COLOR_GRAY, BlockSoundSets.STONE);
    /** The castle's gate across the way in: iron bars you can see through but not pass. */
    public static final Block GATE_BARS = register("l94_gate_bars", net.minecraft.world.level.block.TransparentBlock::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block CASTLE_WINDOW = cube("l94_castle_window", MapColor.QUARTZ, BlockSoundSets.STONE);
    public static final Block CASTLE_ROOF = cube("l94_castle_roof", MapColor.COLOR_RED, BlockSoundSets.STONE);
    public static final Block MIRROR = register("l94_mirror", Block::new, indestructible(MapColor.COLOR_LIGHT_BLUE, BlockSoundSets.GLASS).emissiveRendering(st -> true));
    /** The castle's transparent mountain: invisible from afar, glass up close (see {@link MountainFade}). */
    public static final Block MOUNTAIN = register("l94_mountain", MountainBlock::new, indestructible(MapColor.COLOR_LIGHT_BLUE, BlockSoundSets.GLASS).noOcclusion());
    public static final Block LEAVES = register("l94_leaves", Block::new, indestructible(MapColor.PLANT, BlockSoundSets.WOOL));
    public static final Block LOG = cube("l94_log", MapColor.WOOD, BlockSoundSets.WOOD);
    public static final Block TANK = cube("l94_tank", MapColor.SNOW, BlockSoundSets.METAL);
    public static final Block POST = register("l94_post", p -> new DecorBlock(p, 6, 0, 6, 10, 16, 10), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block ALMOND_WATER = register("l94_almond_water", AlmondWaterPoolBlock::new,
            indestructible(MapColor.SNOW, BlockSoundSets.GLASS).noSound().noOcclusion().replaceable());
    public static final Block FOUNTAIN_SPOUT = register("l94_fountain_spout", FountainSpoutBlock::new, indestructible(MapColor.QUARTZ, BlockSoundSets.STONE).noOcclusion());
    public static final Block PICKET_FENCE = register("l94_picket_fence", PicketFenceBlock::new, indestructible(MapColor.SNOW, BlockSoundSets.WOOD).noOcclusion());
    public static final Block STOP_SIGN = register("l94_stop_sign", p -> new DecorBlock(p, 7, 0, 7, 9, 16, 9), indestructible(MapColor.COLOR_RED, BlockSoundSets.METAL).noOcclusion());
    public static final Block SIREN_POLE = register("l94_siren_pole", SirenPoleBlock::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    public static final Block CAR_MAROON = car("maroon"), CAR_GREEN = car("green"), CAR_CREAM = car("cream"), CAR_BLACK = car("black"), CAR_BLUE = car("blue");
    public static final List<Block> CARS = List.of(CAR_MAROON, CAR_GREEN, CAR_CREAM, CAR_BLACK, CAR_BLUE);
    public static final Block MILK_VAN = register("l94_milk_van", MilkVanBlock::new, indestructible(MapColor.SNOW, BlockSoundSets.METAL).noOcclusion());
    public static final Block ARMCHAIR = furniture("l94_armchair", 12), SOFA = furniture("l94_sofa", 12), RADIO = furniture("l94_radio", 16),
            ICEBOX = furniture("l94_icebox", 16), ROUND_TABLE = furniture("l94_round_table", 12.5);
    public static final Block STANDING_LAMP = register("l94_standing_lamp", p -> new DecorBlock.Ghost(p, 4, 0, 4, 12, 16, 12),
            indestructible(MapColor.SAND, BlockSoundSets.WOOD).noOcclusion().lightLevel(s -> 12));
    public static final List<Block> FURNITURE = List.of(ARMCHAIR, SOFA, RADIO, ICEBOX, ROUND_TABLE, STANDING_LAMP);
    public static final Block DOOR = register("l94_door", Level94DoorBlock::new, indestructible(MapColor.COLOR_LIGHT_GREEN, BlockSoundSets.WOOD).noOcclusion());

    // ---- Motion's hills and roads (tools/make_motion.py)
    public static final Block GRASS_SLAB = register("l94_grass_slab", SlabBlock::new, indestructible(MapColor.GRASS, BlockSoundSets.WOOL));
    public static final Block GRASS_DARK_SLAB = register("l94_grass_dark_slab", SlabBlock::new, indestructible(MapColor.GRASS, BlockSoundSets.WOOL));
    public static final Block PATH = cube("l94_path", MapColor.DIRT, BlockSoundSets.GRAVEL);
    public static final Block CURB = cube("l94_curb", MapColor.SNOW, BlockSoundSets.STONE);
    public static final Block ROAD_LINE = cube("l94_road_line", MapColor.COLOR_YELLOW, BlockSoundSets.STONE);
    public static final Block GUARDRAIL = register("l94_guardrail", PicketFenceBlock::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block NO_OUTLET_SIGN = register("l94_no_outlet_sign", p -> new DecorBlock(p, 7, 0, 7, 9, 16, 9), indestructible(MapColor.COLOR_YELLOW, BlockSoundSets.METAL).noOcclusion());
    public static final Block CURVE_SIGN = register("l94_curve_sign", p -> new DecorBlock(p, 7, 0, 7, 9, 16, 9), indestructible(MapColor.SNOW, BlockSoundSets.METAL).noOcclusion());
    public static final Block BILLBOARD = register("l94_billboard", BillboardBlock::new, indestructible(MapColor.COLOR_RED, BlockSoundSets.WOOD).noOcclusion());
    public static final Block TILE_BLUE = cube("l94_tile_blue", MapColor.COLOR_BLUE, BlockSoundSets.STONE);
    public static final Block TILE_YELLOW = cube("l94_tile_yellow", MapColor.COLOR_YELLOW, BlockSoundSets.STONE);
    public static final Block CANDY_PILLAR = cube("l94_candy_pillar", MapColor.COLOR_RED, BlockSoundSets.STONE);
    // ---- the castle's fun-house
    public static final Block FOAM_RED = cube("l94_foam_red", MapColor.COLOR_RED, BlockSoundSets.WOOL), FOAM_BLUE = cube("l94_foam_blue", MapColor.COLOR_BLUE, BlockSoundSets.WOOL),
            FOAM_YELLOW = cube("l94_foam_yellow", MapColor.COLOR_YELLOW, BlockSoundSets.WOOL), FOAM_GREEN = cube("l94_foam_green", MapColor.COLOR_GREEN, BlockSoundSets.WOOL);
    public static final List<Block> FOAMS = List.of(FOAM_RED, FOAM_BLUE, FOAM_YELLOW, FOAM_GREEN);
    public static final Block BALL_PIT = register("l94_ball_pit", BallPitBlock::new, indestructible(MapColor.COLOR_RED, BlockSoundSets.WOOL).noOcclusion());
    public static final Block STAR_RUG = ghost("l94_star_rug", 0, 0, 0, 16, 0.6, 16);

    // ---- insides: the houses' rooms, the hill cellars, the castle
    public static final Block STOVE = fx("l94_stove", 2, 14), SINK_COUNTER = fx("l94_sink_counter", 0, 14), PIANO = fx("l94_piano", 4, 16),
            BOOKSHELF = fx("l94_bookshelf", 9, 16), BED = fx("l94_bed", 0, 9), BATHTUB = fx("l94_bathtub", 0, 9), PEDESTAL_SINK = fx("l94_pedestal_sink", 5, 13),
            TOILET = fx("l94_toilet", 3, 15), BARREL = fx("l94_barrel", 2, 14), WORKBENCH = fx("l94_workbench", 1, 14), THRONE = fx("l94_throne", 1, 16),
            BANQUET_TABLE = fx("l94_banquet_table", 0, 12.5), SUIT_OF_ARMOR = fx("l94_suit_of_armor", 4, 16), WEAPON_RACK = fx("l94_weapon_rack", 13, 16);
    public static final Block FIREPLACE = register("l94_fireplace", p -> new DecorBlock(p, 0, 0, 8, 16, 16, 16), indestructible(MapColor.COLOR_RED, BlockSoundSets.STONE).noOcclusion().lightLevel(s -> 13));
    public static final Block NIGHTSTAND = register("l94_nightstand", p -> new DecorBlock(p, 3, 0, 3, 13, 10, 13), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion().lightLevel(s -> 12));
    public static final Block CANDELABRA = register("l94_candelabra", p -> new DecorBlock.Ghost(p, 3, 0, 6, 13, 16, 10), indestructible(MapColor.GOLD, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 14));
    public static final Block CEILING_LAMP = register("l94_ceiling_lamp", p -> new DecorBlock.Ghost(p, 4, 5, 4, 12, 16, 12), indestructible(MapColor.SAND, BlockSoundSets.GLASS).noOcclusion().lightLevel(s -> 15));
    public static final Block LANTERN = register("l94_lantern", p -> new DecorBlock.Ghost(p, 5, 4, 5, 11, 16, 11), indestructible(MapColor.METAL, BlockSoundSets.LANTERN).noOcclusion().lightLevel(s -> 14));
    public static final Block WALL_CLOCK = ghost("l94_wall_clock", 3, 2, 14, 13, 14, 16), PICTURE = ghost("l94_picture", 2, 3, 15, 14, 13, 16),
            TAPESTRY = ghost("l94_tapestry", 1, 0, 15, 15, 14, 16), RUG = ghost("l94_rug", 0, 0, 0, 16, 0.6, 16);
    public static final Block CUPBOARD = loot("l94_cupboard", LootFixtureBlock.Kind.HUTCH, 1, 0, 4, 15, 16, 15),
            DRESSER = loot("l94_dresser", LootFixtureBlock.Kind.DRESSER, 1, 0, 5, 15, 15, 15),
            PRESERVES_SHELF = loot("l94_preserves_shelf", LootFixtureBlock.Kind.CELLAR, 1, 0, 8, 15, 16, 15),
            COFFER = loot("l94_coffer", LootFixtureBlock.Kind.COFFER, 1, 0, 3, 15, 12, 13);
    public static final Block ROPE_LADDER = register("l94_rope_ladder", RopeLadderBlock::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOL).noOcclusion());
    public static final List<Block> INTERIOR = List.of(STOVE, SINK_COUNTER, CUPBOARD, FIREPLACE, PIANO, BOOKSHELF, WALL_CLOCK, PICTURE, RUG, CEILING_LAMP, BED, DRESSER,
            NIGHTSTAND, BATHTUB, PEDESTAL_SINK, TOILET, BARREL, PRESERVES_SHELF, WORKBENCH, LANTERN, THRONE, BANQUET_TABLE, CANDELABRA, TAPESTRY, SUIT_OF_ARMOR,
            WEAPON_RACK, COFFER, ROPE_LADDER);

    private static Block fx(String name, double inset, double h) {
        return register(name, p -> new DecorBlock(p, 1, 0, inset, 15, h, 16), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    }

    private static Block ghost(String name, double x0, double y0, double z0, double x1, double y1, double z1) {
        return register(name, p -> new DecorBlock.Ghost(p, x0, y0, z0, x1, y1, z1), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    }

    private static Block loot(String name, LootFixtureBlock.Kind kind, double x0, double y0, double z0, double x1, double y1, double z1) {
        return register(name, p -> new LootFixtureBlock(p, kind, x0, y0, z0, x1, y1, z1), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    }

    public static final List<Block> ALL = List.of(GRASS, GRASS_DARK, DIRT, ROAD, SIDEWALK, SIDING_CREAM, SIDING_YELLOW, SIDING_BLUE, SIDING_PINK, SIDING_WHITE,
            SIDING_GREEN, TRIM, ROOF_BROWN, ROOF_RED, ROOF_SLATE, ROOF_BROWN_STAIRS, ROOF_RED_STAIRS, ROOF_SLATE_STAIRS, ROOF_BROWN_SLAB, ROOF_RED_SLAB,
            ROOF_SLATE_SLAB, WINDOW, HOUSE_DOOR, HOUSE_DOOR_TOP, BRICK, FOUNTAIN_STONE, CASTLE_WALL, TRIAL_WALL, TRIAL_WHITE, TRIAL_BLACK, TRIAL_FLOOR, TRIAL_PILLAR, GATE_BARS, CASTLE_WINDOW, CASTLE_ROOF, MIRROR, MOUNTAIN, LEAVES, LOG, TANK,
            POST, ALMOND_WATER, FOUNTAIN_SPOUT, PICKET_FENCE, STOP_SIGN, SIREN_POLE, CAR_MAROON, CAR_GREEN, CAR_CREAM, CAR_BLACK, CAR_BLUE, MILK_VAN,
            ARMCHAIR, SOFA, RADIO, ICEBOX, ROUND_TABLE, STANDING_LAMP, DOOR, STOVE, SINK_COUNTER, CUPBOARD, FIREPLACE, PIANO, BOOKSHELF, WALL_CLOCK,
            PICTURE, RUG, CEILING_LAMP, BED, DRESSER, NIGHTSTAND, BATHTUB, PEDESTAL_SINK, TOILET, BARREL, PRESERVES_SHELF, WORKBENCH, LANTERN, THRONE,
            BANQUET_TABLE, CANDELABRA, TAPESTRY, SUIT_OF_ARMOR, WEAPON_RACK, COFFER, ROPE_LADDER, GRASS_SLAB, GRASS_DARK_SLAB, PATH, CURB, ROAD_LINE,
            GUARDRAIL, NO_OUTLET_SIGN, CURVE_SIGN, BILLBOARD, TILE_BLUE, TILE_YELLOW, CANDY_PILLAR, STAR_RUG, FOAM_RED, FOAM_BLUE, FOAM_YELLOW, FOAM_GREEN, BALL_PIT);

    private static Block stairs(String name, Block base) {
        return register(name, p -> new BackroomsMod.IndestructibleStairBlock(base.defaultBlockState(), p), indestructible(MapColor.COLOR_BROWN, BlockSoundSets.WOOD));
    }

    private static Block slab(String name) {
        return register(name, SlabBlock::new, indestructible(MapColor.COLOR_BROWN, BlockSoundSets.WOOD));
    }

    private static Block car(String colour) {
        return register("l94_car_" + colour, VehicleBlock.Car::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    }

    private static Block furniture(String name, double h) {
        return register(name, p -> new DecorBlock(p, 2, 0, 2, 14, h, 14), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    }

    public static void init() {}

    private Level94Blocks() {}
}
