package net.lal.backrooms.level94;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.PropBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** Level 94's blocks: the stuff of a hand-made town. All of it, like the rest of the backrooms, can't be broken in survival. */
public final class Level94Blocks {
    private static Block cube(String name, MapColor c, SoundType s) {
        return register(name, Block::new, indestructible(c, s));
    }

    public static final Block GRASS = cube("l94_grass", MapColor.GRASS, SoundType.WOOL);
    public static final Block GRASS_DARK = cube("l94_grass_dark", MapColor.GRASS, SoundType.WOOL);
    public static final Block DIRT = cube("l94_dirt", MapColor.DIRT, SoundType.GRAVEL);
    public static final Block ROAD = cube("l94_road", MapColor.STONE, SoundType.STONE);
    public static final Block SIDEWALK = cube("l94_sidewalk", MapColor.SAND, SoundType.STONE);
    public static final Block SIDING_CREAM = cube("l94_siding_cream", MapColor.SAND, SoundType.WOOD);
    public static final Block SIDING_YELLOW = cube("l94_siding_yellow", MapColor.COLOR_YELLOW, SoundType.WOOD);
    public static final Block SIDING_BLUE = cube("l94_siding_blue", MapColor.COLOR_LIGHT_BLUE, SoundType.WOOD);
    public static final Block SIDING_PINK = cube("l94_siding_pink", MapColor.COLOR_PINK, SoundType.WOOD);
    public static final Block SIDING_WHITE = cube("l94_siding_white", MapColor.SNOW, SoundType.WOOD);
    public static final Block SIDING_GREEN = cube("l94_siding_green", MapColor.COLOR_LIGHT_GREEN, SoundType.WOOD);
    public static final List<Block> SIDINGS = List.of(SIDING_CREAM, SIDING_YELLOW, SIDING_BLUE, SIDING_PINK, SIDING_WHITE, SIDING_GREEN);
    public static final Block TRIM = cube("l94_trim", MapColor.SNOW, SoundType.WOOD);
    public static final Block ROOF_BROWN = cube("l94_roof_brown", MapColor.COLOR_BROWN, SoundType.WOOD);
    public static final Block ROOF_RED = cube("l94_roof_red", MapColor.COLOR_RED, SoundType.WOOD);
    public static final Block ROOF_SLATE = cube("l94_roof_slate", MapColor.COLOR_GRAY, SoundType.WOOD);
    public static final Block ROOF_BROWN_STAIRS = stairs("l94_roof_brown_stairs", ROOF_BROWN);
    public static final Block ROOF_RED_STAIRS = stairs("l94_roof_red_stairs", ROOF_RED);
    public static final Block ROOF_SLATE_STAIRS = stairs("l94_roof_slate_stairs", ROOF_SLATE);
    public static final Block ROOF_BROWN_SLAB = slab("l94_roof_brown_slab");
    public static final Block ROOF_RED_SLAB = slab("l94_roof_red_slab");
    public static final Block ROOF_SLATE_SLAB = slab("l94_roof_slate_slab");
    public static final List<Block> ROOFS = List.of(ROOF_BROWN, ROOF_RED, ROOF_SLATE);
    public static final List<Block> ROOF_STAIRS = List.of(ROOF_BROWN_STAIRS, ROOF_RED_STAIRS, ROOF_SLATE_STAIRS);
    public static final List<Block> ROOF_SLABS = List.of(ROOF_BROWN_SLAB, ROOF_RED_SLAB, ROOF_SLATE_SLAB);
    public static final Block WINDOW = register("l94_window", net.minecraft.world.level.block.TransparentBlock::new, indestructible(MapColor.SNOW, SoundType.GLASS).noOcclusion());
    public static final Block HOUSE_DOOR = cube("l94_house_door", MapColor.COLOR_BROWN, SoundType.WOOD);
    public static final Block HOUSE_DOOR_TOP = cube("l94_house_door_top", MapColor.COLOR_BROWN, SoundType.WOOD);
    public static final Block BRICK = cube("l94_brick", MapColor.COLOR_RED, SoundType.STONE);
    public static final Block FOUNTAIN_STONE = cube("l94_fountain_stone", MapColor.QUARTZ, SoundType.STONE);
    public static final Block CASTLE_WALL = cube("l94_castle_wall", MapColor.QUARTZ, SoundType.STONE);
    public static final Block CASTLE_WINDOW = cube("l94_castle_window", MapColor.QUARTZ, SoundType.STONE);
    public static final Block CASTLE_ROOF = cube("l94_castle_roof", MapColor.COLOR_RED, SoundType.STONE);
    public static final Block MIRROR = register("l94_mirror", Block::new, indestructible(MapColor.COLOR_LIGHT_BLUE, SoundType.GLASS));
    public static final Block LEAVES = register("l94_leaves", Block::new, indestructible(MapColor.PLANT, SoundType.WOOL));
    public static final Block LOG = cube("l94_log", MapColor.WOOD, SoundType.WOOD);
    public static final Block TANK = cube("l94_tank", MapColor.SNOW, SoundType.METAL);
    public static final Block POST = register("l94_post", p -> new DecorBlock(p, 6, 0, 6, 10, 16, 10), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block ALMOND_WATER = register("l94_almond_water", AlmondWaterPoolBlock::new,
            indestructible(MapColor.SNOW, SoundType.EMPTY).noOcclusion().replaceable());
    public static final Block FOUNTAIN_SPOUT = register("l94_fountain_spout", FountainSpoutBlock::new, indestructible(MapColor.QUARTZ, SoundType.STONE).noOcclusion());
    public static final Block PICKET_FENCE = register("l94_picket_fence", PicketFenceBlock::new, indestructible(MapColor.SNOW, SoundType.WOOD).noOcclusion());
    public static final Block STOP_SIGN = register("l94_stop_sign", p -> new DecorBlock(p, 7, 0, 7, 9, 16, 9), indestructible(MapColor.COLOR_RED, SoundType.METAL).noOcclusion());
    public static final Block SIREN_POLE = register("l94_siren_pole", SirenPoleBlock::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block CAR_MAROON = car("maroon"), CAR_GREEN = car("green"), CAR_CREAM = car("cream"), CAR_BLACK = car("black"), CAR_BLUE = car("blue");
    public static final List<Block> CARS = List.of(CAR_MAROON, CAR_GREEN, CAR_CREAM, CAR_BLACK, CAR_BLUE);
    public static final Block MILK_VAN = register("l94_milk_van", MilkVanBlock::new, indestructible(MapColor.SNOW, SoundType.METAL).noOcclusion());
    public static final Block ARMCHAIR = furniture("l94_armchair", 12), SOFA = furniture("l94_sofa", 12), RADIO = furniture("l94_radio", 16),
            ICEBOX = furniture("l94_icebox", 16), ROUND_TABLE = furniture("l94_round_table", 12.5);
    public static final Block STANDING_LAMP = register("l94_standing_lamp", p -> new DecorBlock.Ghost(p, 4, 0, 4, 12, 16, 12),
            indestructible(MapColor.SAND, SoundType.WOOD).noOcclusion().lightLevel(s -> 12));
    public static final List<Block> FURNITURE = List.of(ARMCHAIR, SOFA, RADIO, ICEBOX, ROUND_TABLE, STANDING_LAMP);
    public static final Block DOOR = register("l94_door", Level94DoorBlock::new, indestructible(MapColor.COLOR_LIGHT_GREEN, SoundType.WOOD).noOcclusion());

    public static final List<Block> ALL = List.of(GRASS, GRASS_DARK, DIRT, ROAD, SIDEWALK, SIDING_CREAM, SIDING_YELLOW, SIDING_BLUE, SIDING_PINK, SIDING_WHITE,
            SIDING_GREEN, TRIM, ROOF_BROWN, ROOF_RED, ROOF_SLATE, ROOF_BROWN_STAIRS, ROOF_RED_STAIRS, ROOF_SLATE_STAIRS, ROOF_BROWN_SLAB, ROOF_RED_SLAB,
            ROOF_SLATE_SLAB, WINDOW, HOUSE_DOOR, HOUSE_DOOR_TOP, BRICK, FOUNTAIN_STONE, CASTLE_WALL, CASTLE_WINDOW, CASTLE_ROOF, MIRROR, LEAVES, LOG, TANK,
            POST, ALMOND_WATER, FOUNTAIN_SPOUT, PICKET_FENCE, STOP_SIGN, SIREN_POLE, CAR_MAROON, CAR_GREEN, CAR_CREAM, CAR_BLACK, CAR_BLUE, MILK_VAN,
            ARMCHAIR, SOFA, RADIO, ICEBOX, ROUND_TABLE, STANDING_LAMP, DOOR);

    private static Block stairs(String name, Block base) {
        return register(name, p -> new BackroomsMod.IndestructibleStairBlock(base.defaultBlockState(), p), indestructible(MapColor.COLOR_BROWN, SoundType.WOOD));
    }

    private static Block slab(String name) {
        return register(name, SlabBlock::new, indestructible(MapColor.COLOR_BROWN, SoundType.WOOD));
    }

    private static Block car(String colour) {
        return register("l94_car_" + colour, p -> new DecorBlock(p, 2, 0, 0, 14, 16, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    }

    private static Block furniture(String name, double h) {
        return register(name, p -> new DecorBlock(p, 2, 0, 2, 14, h, 14), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    }

    public static void init() {}

    private Level94Blocks() {}
}
