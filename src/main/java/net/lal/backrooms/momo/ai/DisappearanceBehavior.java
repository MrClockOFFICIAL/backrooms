package net.lal.backrooms.momo.ai;

import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.server.level.ServerPlayer;

/**
 * STATE 4: a few ticks of total stillness, then she is gone: no death animation, no
 * particles, just the sounds that carry on where she stood. The encounter is recorded
 * and she goes dormant until the spawner brings her back.
 */
public class DisappearanceBehavior implements MomoBehavior {
    @Override
    public void start(MomoEntity momo, ServerPlayer target) {
        momo.getNavigation().stop();
        momo.setFrozen(true);
        momo.stateDuration = 4 + momo.getRandom().nextInt(6);
    }

    @Override
    public MomoState tick(MomoEntity momo, ServerPlayer target) {
        if (momo.ticksInState() >= momo.stateDuration) momo.vanishNow();
        return MomoState.VANISHING;
    }
}
