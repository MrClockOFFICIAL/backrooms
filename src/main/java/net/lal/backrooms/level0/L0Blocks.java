package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;

/** The new Level 0's own pieces (tools/make_level0v2.py). */
public final class L0Blocks {
    private L0Blocks() {}

    /** The wooden cap along the top of a half-height partition wall, or a balcony's parapet. */
    public static final Block PARTITION_CAP = register("level0_partition_cap", p -> new DecorBlock(p, 0, 0, 0, 16, 3, 16),
            indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    /** A garage door, three wide and two high, in an indoor street's wall. */
    public static final Block GARAGE_DOOR = register("level0_garage_door", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16),
            indestructible(MapColor.SNOW, BlockSoundSets.METAL).noOcclusion());

    public static final List<Block> ALL = List.of(PARTITION_CAP, GARAGE_DOOR);

    public static void init() {}
}
