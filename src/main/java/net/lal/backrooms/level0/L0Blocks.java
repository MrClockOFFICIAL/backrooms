package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** The new Level 0's own pieces (tools/make_level0v2.py). */
public final class L0Blocks {
    private L0Blocks() {}

    /** The wooden cap along the top of a half-height partition wall, or a balcony's parapet. */
    public static final Block PARTITION_CAP = register("level0_partition_cap", p -> new DecorBlock(p, 0, 0, 0, 16, 3, 16),
            indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    /** A garage door, three wide and two high, in an indoor street's wall. */
    public static final Block GARAGE_DOOR = register("level0_garage_door", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16),
            indestructible(MapColor.SNOW, SoundType.METAL).noOcclusion());

    /** The Photo's (tools/make_level0_photo.py): the thin rail low on its walls, the same in a corner, and a wall whose one end is painted olive. */
    public static final Block WALL_RAIL = register("level0_wall_rail", p -> new DecorBlock.Ghost(p, 0, 3, 15, 16, 5, 16), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block WALL_RAIL_CORNER = register("level0_wall_rail_corner", p -> new DecorBlock.Ghost(p, 0, 3, 15, 16, 5, 16), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block WALL_OLIVE = register("level0_wall_olive", p -> new DecorBlock(p, 5, 0, 0, 11, 16, 16), indestructible(MapColor.COLOR_YELLOW, SoundType.WOOL).noOcclusion());
    /** [BRIEF 24 Dec: "thin half slab things"] its thin walls, and the small outlet on one of them (only for show: nothing behind it to crawl into). */
    public static final Block THIN_WALL = register("level0_thin_wall", ThinWallBlock::new, indestructible(MapColor.SAND, SoundType.WOOL).noOcclusion());
    public static final Block SMALL_OUTLET = register("level0_small_outlet", p -> new DecorBlock.Ghost(p, 6, 3, 15, 10, 9, 16), indestructible(MapColor.SAND, SoundType.WOOL).noOcclusion());

    public static final List<Block> ALL = List.of(PARTITION_CAP, GARAGE_DOOR, WALL_RAIL, WALL_RAIL_CORNER, WALL_OLIVE, THIN_WALL, SMALL_OUTLET);

    public static void init() {}
}
