package net.lal.backrooms.rdd;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** Research towards the Reality Displacement Device: the lab benches where reports turn up, and what each player has worked out. */
public final class RddResearch {
    private RddResearch() {}

    /** A cluttered lab bench in Level 0's laboratories. */
    public static final Block LAB_BENCH = register("rdd_lab_bench", p -> new DecorBlock(p, 0, 0, 0, 16, 15, 16),
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());

    public static void init() {}
}
