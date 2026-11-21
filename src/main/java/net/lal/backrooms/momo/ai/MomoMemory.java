package net.lal.backrooms.momo.ai;

import java.util.ArrayDeque;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Short-term memory of one Momo. Lives only as long as she does (it is never saved);
 * the long-term record of encounters is in {@link net.lal.backrooms.momo.encounter.EncounterTracker}.
 */
public final class MomoMemory {
    /** Where she last saw her target, and when (game time). */
    public Vec3 lastKnownPlayerPos;
    public long lastSeenPlayerAt = -1;
    /** Consecutive ticks a player has been looking straight at her. */
    public int observedTicks;
    /** Ticks she has spent anywhere in a player's view during this encounter. */
    public int visibleTicks;
    /** Whether her target has looked at her at least once this encounter. */
    public boolean seenByTarget;
    /** Places she lurked recently, so she doesn't keep using the same corner. */
    private final ArrayDeque<BlockPos> recentLurks = new ArrayDeque<>();

    public void rememberPlayer(Vec3 pos, long now) {
        lastKnownPlayerPos = pos;
        lastSeenPlayerAt = now;
    }

    public void rememberLurk(BlockPos pos) {
        recentLurks.addLast(pos.immutable());
        while (recentLurks.size() > 6) recentLurks.removeFirst();
    }

    public boolean lurkedNear(BlockPos pos, double within) {
        for (BlockPos p : recentLurks) if (p.distSqr(pos) < within * within) return true;
        return false;
    }
}
