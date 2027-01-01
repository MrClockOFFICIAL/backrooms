package net.lal.backrooms.momo.ai;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.effects.MomoEnvironment;
import net.lal.backrooms.momo.sound.MomoSoundDirector;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * STATE 3: she chases the player through the corridors (vanilla ground pathfinding
 * handles the maze) and attacks at arm's reach. Hunts don't last: they break off when
 * she loses track of the player (out of sight and far away for a while), when the hunt
 * runs its course, or at random,
 * and she may come back hunting from somewhere else shortly after.
 */
public class HuntingBehavior implements MomoBehavior {
    private static final double SPEED = 1.0;

    @Override
    public void start(MomoEntity momo, ServerPlayer target) {
        RandomSource r = momo.getRandom();
        momo.setFrozen(false);
        momo.setTarget(target);
        momo.stateDuration = 400 + r.nextInt(600);
        momo.lostSightTicks = 0;
        momo.attackCooldown = 15;
        momo.stuckTicks = 0;
        momo.bestHuntDistance = momo.distanceTo(target);
        momo.lostDecided = false;
        momo.tactic = null;
        // the hunt starts: the old stinger sweep and scream, or (the new set) a sharp inhale and the first scream in one
        MomoSoundDirector.play(momo, momo.position(), MomoSounds.STINGER, 1.6f, 0.95f + 0.1f * r.nextFloat());
        if (net.lal.backrooms.momo.config.MomoConfig.classicSounds(momo.getUUID()))
            MomoSoundDirector.play(momo, momo.getEyePosition(), MomoSounds.SCREAM, 1.8f, 0.95f + 0.1f * r.nextFloat());
        momo.screamTimer = 40 + r.nextInt(40);
        MomoEnvironment.huntBurst(momo);
    }

    @Override
    public MomoState tick(MomoEntity momo, ServerPlayer target) {
        RandomSource r = momo.getRandom();
        int t = momo.ticksInState();
        if (!target.isAlive()) {
            momo.outcome = "hunt_killed";
            return MomoState.VANISHING;
        }
        if (momo.tactic != null) {
            MomoState s = net.lal.backrooms.momo.mind.Tactics.tick(momo, target);
            if (s != null) return s;
        }
        // mid-hunt, she may simply stop, turn round, or walk away, and not say why
        if (t > 60 && t % 40 == 0 && r.nextDouble() < net.lal.backrooms.momo.mind.MindConfig.get().interruptChance * momo.personality().affinity(net.lal.backrooms.momo.mind.Tactic.TURN_AROUND) * 2) {
            var c = net.lal.backrooms.momo.mind.Deception.decide(net.lal.backrooms.momo.mind.Deception.Moment.HUNTING, momo, target, true);
            switch (c) {
                case CONTINUE -> {}
                case VANISH -> { momo.outcome = "hunt_interrupted"; return MomoState.VANISHING; }
                default -> { net.lal.backrooms.momo.mind.Tactics.start(momo, target, c); return MomoState.HUNTING; }
            }
        }
        momo.getLookControl().setLookAt(target, 30, 30);
        if (t % 4 == 0) momo.getNavigation().moveTo(target, SPEED);

        if (momo.attackCooldown > 0) momo.attackCooldown--;
        double reach = 1.2 + momo.getBbWidth();
        if (momo.attackCooldown <= 0 && momo.distanceToSqr(target) <= reach * reach && momo.hasLineOfSight(target)) {
            if (momo.warded((ServerLevel) momo.level())) return MomoState.VANISHING;           // never beside a candle, however fast she came
            momo.broadcastAttack();
            MomoSoundDirector.play(momo, momo.getEyePosition(), MomoSounds.ATTACK_SCREAM, 1.6f, 0.95f + 0.1f * r.nextFloat());
            if (momo.doHurtTarget((ServerLevel) momo.level(), target))
                MomoSoundDirector.play(momo, momo.position(), MomoSounds.ATTACK, 1f, 0.9f + 0.2f * r.nextFloat());
            // her touch kills (the author's rule, 8 Dec): whatever the armour, a player she lays a hand on dies, with her jumpscare
            if (target instanceof net.minecraft.server.level.ServerPlayer sp && sp.isAlive() && !sp.isCreative() && !sp.isSpectator())
            {
                var src = momo.level().damageSources().mobAttack(momo);
                sp.hurtServer((ServerLevel) momo.level(), src, Float.MAX_VALUE);
                if (sp.isAlive()) {                                                   // a totem or the like: it doesn't save you from her
                    sp.setHealth(0);
                    sp.die(src);
                }
            }
            momo.attackCooldown = 16;
        }

        // stuck (the maze route is too long or blocked) and out of sight: reappear closer, hidden
        double dNow = momo.distanceTo(target);
        if (dNow < momo.bestHuntDistance - 1.5) { momo.bestHuntDistance = dNow; momo.stuckTicks = 0; }
        else momo.stuckTicks++;
        if (momo.stuckTicks > 60 && dNow > 2.5 && !momo.hasLineOfSight(target) && !momo.isInAnyonesView()) {
            // somewhere a short walk from the player (the next corridor over), out of their sight
            BlockPos closer = LurkPointFinder.hiddenNearby((ServerLevel) momo.level(), target, 4, 12, 2, r);
            if (closer != null) momo.relocate(Vec3.atBottomCenterOf(closer));
            momo.stuckTicks = 0;
            momo.bestHuntDistance = momo.distanceTo(target);
        }

        // she keeps the scent while close; only far away and out of sight does she lose you
        if (momo.hasLineOfSight(target) || momo.distanceTo(target) < 16) momo.lostSightTicks = 0;
        else momo.lostSightTicks++;

        MomoConfig cfg = MomoConfig.get();
        // losing them: she notes how they got away; if it's their habit she may go straight to where they've gone
        if (!momo.lostDecided && momo.lostSightTicks > cfg.huntLoseTrackTicks / 2) {
            momo.lostDecided = true;
            ServerLevel lv = (ServerLevel) momo.level();
            var mem = net.lal.backrooms.momo.mind.BehavioralMemory.get(lv.getServer());
            String kind = net.lal.backrooms.momo.mind.Tactics.escapeKind(lv, target, momo);
            String habit = mem.habit(target.getUUID(), lv.getGameTime());
            if (kind.equals(habit)) net.lal.backrooms.momo.mind.Bonds.event(target, "same_way_again", 1, 200);
            mem.escaped(target.getUUID(), kind, lv.getGameTime());
            momo.personality().nudge(r, net.lal.backrooms.momo.mind.Personality.Disposition.INVESTIGATIVE);
            // losing you: she stops, breathes, sniffs, and moves on
            if (!net.lal.backrooms.momo.config.MomoConfig.classicSounds(momo.getUUID()))
                MomoSoundDirector.playNamed(momo, lv, momo.getEyePosition(), "lose_you", 0.8f);
            var c = net.lal.backrooms.momo.mind.Deception.decide(net.lal.backrooms.momo.mind.Deception.Moment.LOST, momo, target, true);
            if (c == net.lal.backrooms.momo.mind.Tactic.INVESTIGATE) {
                net.lal.backrooms.momo.mind.Tactics.start(momo, target, c);
                momo.tacticPos = net.lal.backrooms.momo.mind.Tactics.searchSpot(lv, target, momo, habit, kind);
                return MomoState.HUNTING;
            }
        }
        boolean lost = momo.lostSightTicks > cfg.huntLoseTrackTicks;
        boolean breakOff = lost || t >= momo.stateDuration || (t > 60 && r.nextDouble() < cfg.huntRandomBreakOffChancePerTick);
        if (breakOff) {
            momo.outcome = lost ? "hunt_lost" : "hunt_broke_off";
            momo.resumeHunt = r.nextDouble() < cfg.resumeHuntChance;
            return MomoState.VANISHING;
        }
        return MomoState.HUNTING;
    }

    @Override
    public void stop(MomoEntity momo) {
        momo.setTarget(null);
        momo.getNavigation().stop();
    }
}
