package net.lal.backrooms.momo.ai;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.encounter.EncounterProgression;
import net.minecraft.server.level.ServerPlayer;

/**
 * STATE 1: she stands completely still at a distance and watches. Getting close makes
 * her vanish. When the watch ends she either starts following or leaves.
 */
public class ObservationBehavior implements MomoBehavior {
    @Override
    public void start(MomoEntity momo, ServerPlayer target) {
        momo.getNavigation().stop();
        momo.setFrozen(true);
        momo.stateDuration = 140 + momo.getRandom().nextInt(260);
    }

    @Override
    public MomoState tick(MomoEntity momo, ServerPlayer target) {
        momo.getNavigation().stop();
        momo.getLookControl().setLookAt(target, 6, 6);   // turns her head slowly toward you
        if (momo.distanceTo(target) < MomoConfig.get().vanishWhenApproachedWithin) {
            if (net.lal.backrooms.momo.encounter.EncounterProgression.huntWhenApproached(momo.record(), momo.getRandom())) {
                momo.outcome = "approached_hunted";
                return MomoState.HUNTING;
            }
            momo.outcome = "approached";
            return MomoState.VANISHING;
        }
        if (momo.ticksInState() >= momo.stateDuration) {
            if (EncounterProgression.observeThenStalk(momo.record(), momo.getRandom())) {
                momo.outcome = "watched_then_followed";
                return MomoState.STALKING;
            }
            momo.outcome = momo.memory.seenByTarget ? "watched" : "watched_unseen";
            return MomoState.VANISHING;
        }
        return MomoState.OBSERVING;
    }
}
