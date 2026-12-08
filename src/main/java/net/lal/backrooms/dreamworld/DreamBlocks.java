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

    private static BlockBehaviour.Properties solid(MapColor c, SoundType s) {
        return indestructible(c, s);
    }

    public static final Block GRASS = register("dream_grass", Block::new, solid(MapColor.GRASS, SoundType.GRASS));
    public static final Block DIRT = register("dream_dirt", Block::new, solid(MapColor.DIRT, SoundType.GRAVEL));
    public static final Block STONE = register("dream_stone", Block::new, solid(MapColor.STONE, SoundType.STONE));
    public static final Block TURF_LIGHT = register("dream_turf_light", Block::new, solid(MapColor.GRASS, SoundType.GRASS));
    public static final Block TURF_DARK = register("dream_turf_dark", Block::new, solid(MapColor.GRASS, SoundType.GRASS));
    public static final Block CLIFF = register("dream_cliff", Block::new, solid(MapColor.SNOW, SoundType.STONE));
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
    public static final Block SEAT_STAIRS = register("dream_seat_stairs", p -> new BackroomsMod.IndestructibleStairBlock(PLASTER.defaultBlockState(), p), solid(MapColor.COLOR_RED, SoundType.WOOL));
    public static final Block WINDOW_BLACK = register("dream_window_black", Block::new, solid(MapColor.COLOR_BLACK, SoundType.GLASS));
    public static final Block ASPHALT = register("dream_asphalt", Block::new, solid(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block STRIPE = register("dream_stripe", Block::new, solid(MapColor.COLOR_YELLOW, SoundType.STONE));
    public static final Block FLOOR_GRAY = register("dream_floor_gray", Block::new, solid(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE));
    public static final Block PATH_BLUE = register("dream_path_blue", Block::new, solid(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE));
    public static final Block PATH_DIRT = register("dream_path_dirt", Block::new, solid(MapColor.DIRT, SoundType.GRAVEL));
    public static final Block OAK_PANEL = register("dream_oak_panel", Block::new, solid(MapColor.WOOD, SoundType.WOOD));
    public static final Block OAK_FLOOR = register("dream_oak_floor", Block::new, solid(MapColor.WOOD, SoundType.WOOD));
    public static final Block TRIM_BLUE = register("dream_trim_blue", Block::new, solid(MapColor.COLOR_BLUE, SoundType.WOOD));
    public static final Block CURTAIN = register("dream_curtain", Block::new, solid(MapColor.SNOW, SoundType.WOOL));
    public static final Block SOFA = register("dream_sofa", Block::new, solid(MapColor.COLOR_GREEN, SoundType.WOOL));
    public static final Block LAMP = register("dream_lamp", Block::new, solid(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15));

    public static final List<Block> ALL = List.of(GRASS, DIRT, STONE, TURF_LIGHT, TURF_DARK, CLIFF, PLASTER, PLASTER_GRAY, PLASTER_BLUE, PLASTER_PINK, TOWER, BEAM,
            ROOF_GRAY, ROOF_BLACK, ROOF_WHITE, ROOF_STAIRS_GRAY, ROOF_STAIRS_BLACK, ROOF_STAIRS_WHITE, SEAT_STAIRS, WINDOW_BLACK, ASPHALT, STRIPE, FLOOR_GRAY, PATH_BLUE,
            PATH_DIRT, OAK_PANEL, OAK_FLOOR, TRIM_BLUE, CURTAIN, SOFA, LAMP);

    public static void init() {}
}
