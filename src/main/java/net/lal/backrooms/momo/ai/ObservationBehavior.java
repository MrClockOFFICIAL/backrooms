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
        if (momo.tactic != null) {
            MomoState s = net.lal.backrooms.momo.mind.Tactics.tick(momo, target);
            if (s != null) return s;
        }
        momo.getNavigation().stop();
        momo.getLookControl().setLookAt(target, 6, 6);   // turns her head slowly toward you
        if (momo.distanceTo(target) < MomoConfig.get().vanishWhenApproachedWithin) {
            // walked up to: what now is the deception engine's to decide (not always to vanish, as players come to expect)
            boolean mayHunt = net.lal.backrooms.momo.mind.Bonds.tempered(EncounterProgression.huntWhenApproached(momo.record(), momo.getRandom()),
                    EncounterProgression.mayHunt(momo.record()), target, momo.getRandom());
            momo.personality().nudge(momo.getRandom(), net.lal.backrooms.momo.mind.Personality.Disposition.CURIOUS, net.lal.backrooms.momo.mind.Personality.Disposition.PATIENT);
            var t = net.lal.backrooms.momo.mind.Deception.decide(net.lal.backrooms.momo.mind.Deception.Moment.APPROACHED, momo, target, mayHunt);
            switch (t) {
                case HUNT -> { momo.outcome = "approached_hunted"; return MomoState.HUNTING; }
                case VANISH -> { momo.outcome = "approached"; return MomoState.VANISHING; }
                default -> { net.lal.backrooms.momo.mind.Tactics.start(momo, target, t); return MomoState.OBSERVING; }
            }
        }
        // now and then, while she watches, her attention goes somewhere else entirely
        if (momo.ticksInState() % 80 == 40) {
            var t = net.lal.backrooms.momo.mind.Deception.decide(net.lal.backrooms.momo.mind.Deception.Moment.IDLE, momo, target, false);
            if (t != net.lal.backrooms.momo.mind.Tactic.CONTINUE && t != net.lal.backrooms.momo.mind.Tactic.VANISH && t != net.lal.backrooms.momo.mind.Tactic.WALK_OFF) {
                net.lal.backrooms.momo.mind.Tactics.start(momo, target, t);
                return MomoState.OBSERVING;
            }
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
