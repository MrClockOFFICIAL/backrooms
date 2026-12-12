package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsMod.register;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The Exit's door (see {@link ExitDoor}): indestructible; the sign part gives off a little green light. */
public final class ExitBlocks {
    private ExitBlocks() {}

    public static final Block DOOR = register("exit_door", ExitDoor::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(BlockSoundSets.METAL)
            .strength(-1, 3600000).lightLevel(s -> s.getValue(ExitDoor.PART) == 2 ? 9 : s.getValue(ExitDoor.OPEN) ? 15 : 0)
            .emissiveRendering(s -> s.getValue(ExitDoor.OPEN) && s.getValue(ExitDoor.PART) < 2));

    public static void init() {}
}
