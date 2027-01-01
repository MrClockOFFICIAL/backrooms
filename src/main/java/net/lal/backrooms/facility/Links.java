package net.lal.backrooms.facility;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Something the linking tool can join to something else. */
public interface Links {
    /** Joins it to another (or undoes that). Returns what to say about it, or null if the two have nothing to do with each other. */
    String link(BlockEntity other, Player by);

    /** Whether the tool goes on from it, so that many things can be joined to it one after another. */
    default boolean many() { return false; }
}
