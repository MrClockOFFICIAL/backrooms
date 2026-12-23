package net.lal.backrooms.momo.ai;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.encounter.EncounterProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * STATE 2: she shadows the player's general location from places they can't see, now and
 * then choosing a doorway or corner where she can be glimpsed. When looked at directly she
 * freezes; stared at for too long she leaves (or, later in the progression, snaps and
 * hunts). Out of sight she sometimes simply relocates. She never stays visible for long,
 * and some stalks are destined to become hunts.
 */
public class StalkingBehavior implements MomoBehavior {
    private static final double SPEED = 0.6;

    @Override
    public void start(MomoEntity momo, ServerPlayer target) {
        RandomSource r = momo.getRandom();
        momo.setFrozen(false);
        momo.stateDuration = 900 + r.nextInt(1500);
        momo.willHunt = net.lal.backrooms.momo.mind.Bonds.tempered(EncounterProgression.stalkEscalates(momo.record(), r), EncounterProgression.mayHunt(momo.record()), target, r);
        momo.huntAt = 200 + r.nextInt(Math.max(1, momo.stateDuration - 200));
        momo.lurkTarget = null;
        momo.lurkWait = 0;
        momo.visibleLimit = 50 + r.nextInt(90);
    }

    @Override
    public MomoState tick(MomoEntity momo, ServerPlayer target) {
        ServerLevel level = (ServerLevel) momo.level();
        RandomSource r = momo.getRandom();
        int t = momo.ticksInState();
        double dist = momo.distanceTo(target);

        if (momo.trailDistance > 0) return trail(momo, target, t, dist);
        if (momo.tactic != null) {
            MomoState s = net.lal.backrooms.momo.mind.Tactics.tick(momo, target);
            if (s != null) return s;
        }
        if (momo.isObservedNow()) {
            // caught: freeze and stare back
            momo.getNavigation().stop();
            momo.setFrozen(true);
            momo.getLookControl().setLookAt(target, 30, 30);
            if (momo.memory.observedTicks > momo.visibleLimit) {
                // stared down: the deception engine decides (she won't always just vanish)
                boolean mayHunt = net.lal.backrooms.momo.mind.Bonds.tempered(EncounterProgression.huntWhenStaredDown(momo.record(), r), EncounterProgression.mayHunt(momo.record()), target, r);
                momo.personality().nudge(r, net.lal.backrooms.momo.mind.Personality.Disposition.DECEPTIVE, net.lal.backrooms.momo.mind.Personality.Disposition.DETACHED);
                var c = net.lal.backrooms.momo.mind.Deception.decide(net.lal.backrooms.momo.mind.Deception.Moment.STARED_DOWN, momo, target, mayHunt);
                switch (c) {
                    case HUNT -> { momo.outcome = "stared_down_hunted"; return MomoState.HUNTING; }
                    case VANISH -> { momo.outcome = "seen_stalking"; return MomoState.VANISHING; }
                    default -> { momo.memory.observedTicks = 0; net.lal.backrooms.momo.mind.Tactics.start(momo, target, c); return MomoState.STALKING; }
                }
            }
            return MomoState.STALKING;
        }
        momo.setFrozen(false);

        if (dist < 5) {
            momo.outcome = momo.willHunt ? "cornered_hunted" : "too_close";
            return momo.willHunt ? MomoState.HUNTING : MomoState.VANISHING;
        }
        if (momo.willHunt && t >= momo.huntAt) {
            momo.outcome = "stalk_became_hunt";
            return MomoState.HUNTING;
        }
        if (t >= momo.stateDuration) {
            momo.outcome = "stalked";
            return MomoState.VANISHING;
        }

        if (momo.tickCount < momo.preyUntil) return MomoState.STALKING;   // she has seen an animal: that first, then back to her hiding places
        if (t % 10 != 0) return MomoState.STALKING;   // the rest is decided twice a second

        Vec3 anchor = momo.memory.lastKnownPlayerPos != null ? momo.memory.lastKnownPlayerPos : target.position();
        boolean arrived = momo.lurkTarget != null && momo.blockPosition().distManhattan(momo.lurkTarget) <= 2;
        if (momo.lurkTarget == null || arrived || momo.getNavigation().isDone()) {
            if (arrived && momo.lurkWait <= 0) {
                momo.lurkWait = 20 + r.nextInt(80);   // pause at the corner
                // and sometimes, there, watch something other than you
                var c = net.lal.backrooms.momo.mind.Deception.decide(net.lal.backrooms.momo.mind.Deception.Moment.IDLE, momo, target, false);
                if (c == net.lal.backrooms.momo.mind.Tactic.WATCH_ELSE || c == net.lal.backrooms.momo.mind.Tactic.TURN_AWAY) {
                    net.lal.backrooms.momo.mind.Tactics.start(momo, target, c);
                    return MomoState.STALKING;
                }
            }
            if (momo.lurkWait > 0) {
                momo.lurkWait -= 10;
                momo.getLookControl().setLookAt(anchor.x, anchor.y + 1.5, anchor.z);
                return MomoState.STALKING;
            }
            // mostly hidden spots; sometimes a doorway where she can be glimpsed
            boolean peek = r.nextFloat() < 0.22f && momo.memory.visibleTicks < 120;
            LurkPointFinder.Visibility want = peek ? LurkPointFinder.Visibility.PEEK : LurkPointFinder.Visibility.HIDDEN;
            BlockPos next = null;
            for (int attempt = 0; attempt < 3 && next == null; attempt++) {
                BlockPos here = momo.blockPosition();
                BlockPos c = LurkPointFinder.find(level, target, anchor, peek ? 12 : 9, peek ? 22 : 20, want, momo.memory, r, here);
                if (c == null) c = LurkPointFinder.find(level, target, anchor, 8, 24, LurkPointFinder.Visibility.ANY, momo.memory, r, here);
                // only places she could walk to (never inside a sealed room)
                Path path = c == null ? null : momo.getNavigation().createPath(c, 1);
                if (path != null && path.canReach()) next = c;
            }
            if (next == null) return MomoState.STALKING;
            momo.lurkTarget = next;
            momo.memory.rememberLurk(next);
            Vec3 dest = Vec3.atBottomCenterOf(next);
            // out of everyone's sight and far to walk: she just relocates
            boolean unseen = !momo.isInAnyonesView() && !PlayerObservation.couldSee(target, dest.add(0, 1.35, 0), 64);
            if (unseen && (momo.position().distanceTo(dest) > 14 || r.nextFloat() < 0.25f)) {
                momo.relocate(dest);
                return MomoState.STALKING;
            }
            momo.getNavigation().moveTo(dest.x, dest.y, dest.z, SPEED);
        }
        return MomoState.STALKING;
    }

    /**
     * Trailing, down in the mill basements: about {@code trailDistance} behind you, wherever you go.
     * She drifts closer if you get ahead, backs off if you come toward her, and otherwise stands and
     * watches. Seen, she freezes; walk up to her or stare too long and she's gone. She never hunts.
     */
    private MomoState trail(MomoEntity momo, ServerPlayer target, int t, double dist) {
        double want = momo.trailDistance;
        if (dist < Math.max(8, want - 10)) {                                 // you came for her
            momo.outcome = "trailed_approached";
            return MomoState.VANISHING;
        }
        if (t >= momo.stateDuration) {
            momo.outcome = "trailed";
            return MomoState.VANISHING;
        }
        momo.getLookControl().setLookAt(target, 10, 10);
        if (momo.isObservedNow()) {
            momo.getNavigation().stop();
            momo.setFrozen(true);
            if (momo.memory.observedTicks > momo.visibleLimit * 2) {
                momo.outcome = "trailed_seen";
                return MomoState.VANISHING;
            }
            return MomoState.STALKING;
        }
        momo.setFrozen(false);
        if (t % 10 != 0) return MomoState.STALKING;
        Vec3 me = momo.position(), you = target.position();
        if (dist > want + 2) {                                             // you've got ahead: close in to about the distance
            if (dist > want + 30 && !momo.isInAnyonesView()) {
                BlockPos spot = LurkPointFinder.find((ServerLevel) momo.level(), target, you, want - 4, want + 4,
                        LurkPointFinder.Visibility.HIDDEN, null, momo.getRandom());
                if (spot != null) { momo.relocate(Vec3.atBottomCenterOf(spot)); return MomoState.STALKING; }
            }
            Path path = momo.getNavigation().createPath(target, (int) want - 3);
            if (path != null) momo.getNavigation().moveTo(path, SPEED);
        } else if (dist < want - 3) {                                      // too close: drift back
            Vec3 away = me.add(me.subtract(you).normalize().scale(4));
            momo.getNavigation().moveTo(away.x, away.y, away.z, SPEED * 0.8);
        } else momo.getNavigation().stop();
        return MomoState.STALKING;
    }
}
