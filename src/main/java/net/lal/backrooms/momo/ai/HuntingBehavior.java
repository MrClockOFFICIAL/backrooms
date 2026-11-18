package net.lal.backrooms.momo.ai;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.effects.MomoEnvironment;
import net.lal.backrooms.momo.sound.MomoSoundDirector;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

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
        MomoSoundDirector.play((ServerLevel) momo.level(), momo.position(), MomoSounds.STINGER, 1.6f, 0.95f + 0.1f * r.nextFloat());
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
        momo.getLookControl().setLookAt(target, 30, 30);
        if (t % 4 == 0) momo.getNavigation().moveTo(target, SPEED);

        if (momo.attackCooldown > 0) momo.attackCooldown--;
        double reach = 1.2 + momo.getBbWidth();
        if (momo.attackCooldown <= 0 && momo.distanceToSqr(target) <= reach * reach && momo.hasLineOfSight(target)) {
            momo.broadcastAttack();
            if (momo.doHurtTarget((ServerLevel) momo.level(), target))
                MomoSoundDirector.play((ServerLevel) momo.level(), momo.position(), MomoSounds.ATTACK, 1f, 0.9f + 0.2f * r.nextFloat());
            momo.attackCooldown = 16;
        }

        // she keeps the scent while close; only far away and out of sight does she lose you
        if (momo.hasLineOfSight(target) || momo.distanceTo(target) < 16) momo.lostSightTicks = 0;
        else momo.lostSightTicks++;

        MomoConfig cfg = MomoConfig.get();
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
