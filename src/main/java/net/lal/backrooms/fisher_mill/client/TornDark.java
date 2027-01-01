package net.lal.backrooms.fisher_mill.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.fisher_mill.TearBlocks;
import net.lal.backrooms.pipes.PipeDreams;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Going in through a torn wall, the glow a level has everywhere goes: the mill has none, and by where you're moved there it's gone, so nothing changes when you are. */
public final class TornDark {
    private TornDark() {}

    private static float now, was;
    private static BlockPos hole;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            was = now;
            if (mc.level == null || mc.player == null || mc.level.dimension() != BackroomsDims.LEVEL0 && mc.level.dimension() != PipeDreams.KEY) { now = was = 0; hole = null; return; }
            if (mc.level.getGameTime() % 5 == 0) hole = find(mc);
            double u = hole == null ? 0 : mc.player.getX() - hole.getX(), v = hole == null ? 0 : mc.player.getZ() - hole.getZ();
            double in = hole == null || v < 1 || v > 10 || u < 0 || u > 12 ? 0 : v + Math.max(0, u - 2.5);
            float k = (float) Math.clamp((in - 2) / 6, 0, 1);
            now += Math.clamp(k - now, -.12f, .12f);
        });
    }

    /** The torn wall somebody could be behind: from u 0 to 12 and v 0 to 10, it's this far back. */
    private static BlockPos find(Minecraft mc) {
        BlockPos p = mc.player.blockPosition();
        for (int dx = -13; dx <= 0; dx++) for (int dz = -10; dz <= 0; dz++) {
            BlockPos q = p.offset(dx, 1, dz);
            BlockState s = mc.level.getBlockState(q);
            if (s.is(TearBlocks.TORN_WALL) && s.getValue(TearBlocks.PART) == 1 && s.getValue(TearBlocks.WALL) != TearBlocks.INNER) return q.offset(1, -1, 0);
        }
        return null;
    }

    /** How much of the glow is gone, 0 to 1. */
    public static float dark() { return was + (now - was) * Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false); }
}
