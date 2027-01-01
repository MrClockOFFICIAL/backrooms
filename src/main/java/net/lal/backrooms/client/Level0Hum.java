package net.lal.backrooms.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Level 0's hum is its lights' [BRIEF 28 Dec]: louder under lit panels, quieter where they are dead, and now and then a pocket where even that drops away.
 * And the carpet squelches where it's wet. Nothing of it is ever explained.
 */
public final class Level0Hum {
    /** How far to look for panels, and how many lit columns in reach are as loud as it gets. */
    private static final int REACH = 9;
    private static final float FULL = 10;
    /** The loudest it is with no light anywhere near, and in a pocket. */
    public static final float DEAD = .22f, POCKET = .05f;
    private static float lit = 1, walked;
    private static int wait;

    private Level0Hum() {}

    /** Once a tick: how loud the hum should be here, from 0 to 1. */
    static float tick(Minecraft mc, boolean here) {
        LocalPlayer p = mc.player;
        if (!here || p == null || mc.level == null) { lit = 1; wait = 0; return 1; }
        squelch(mc, p);
        if (--wait <= 0) {
            wait = 10;
            lit = level(mc, p.blockPosition());
        }
        return lit;
    }

    static float level(Minecraft mc, BlockPos at) {
        float sum = 0;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dx = -REACH; dx <= REACH; dx++)
            for (int dz = -REACH; dz <= REACH; dz++) {
                float d = Mth.sqrt(dx * dx + dz * dz);
                if (d > REACH) continue;
                for (int dy = 2; dy <= 9; dy++) {
                    BlockState s = mc.level.getBlockState(q.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz));
                    if (s.isAir()) continue;
                    if ((s.is(BackroomsMod.LEVEL0_LIGHT) || s.is(BackroomsMod.LEVEL0_FLICKERING_LIGHT)) && s.getLightEmission() > 0) sum += 1 - d / (REACH + 1);
                    if (s.isSolidRender() || s.getLightEmission() > 0) break;
                }
            }
        float v = DEAD + (1 - DEAD) * Mth.sqrt(Math.min(1, sum / FULL));
        float quiet = pocket(at.getX(), at.getY(), at.getZ());
        return v + (POCKET - v) * quiet;
    }

    /** 0 nearly everywhere, 1 in the middle of a pocket of near-silence: about one place in thirty, twenty blocks or so across [DEFAULT]. */
    public static float pocket(int x, int y, int z) {
        return Mth.clamp((OldPaper.cloud(x, Math.floorDiv(y, 8) * 24, z, 26, 211) - .80f) / .05f, 0, 1);
    }

    private static void squelch(Minecraft mc, LocalPlayer p) {
        if (!p.onGround() || p.isCrouching()) { walked = 0; return; }
        walked += (float) p.getDeltaMovement().horizontalDistance();
        if (walked < 1.05f) return;                                                  // about as often as a footstep
        walked = 0;
        BlockPos under = p.getOnPos();
        if (!mc.level.getBlockState(under).is(BackroomsMod.LEVEL0_CARPET) || !LaidFloor.wetAt(p.getX(), under.getY(), p.getZ())) return;
        mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), LevelSounds.SQUELCH, SoundSource.PLAYERS, .45f, .92f + .16f * mc.level.getRandom().nextFloat(), false);
    }
}
