package net.lal.backrooms.momo.ai;

import java.util.EnumMap;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.effects.MomoEnvironment;
import net.lal.backrooms.momo.sound.MomoSoundDirector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Runs Momo's states. Each server tick it updates who is looking at her (every 4 ticks),
 * her memory of the target, and hands control to the current state's behaviour. It also
 * guards the whole thing: if her target leaves, logs off or gets too far away she
 * vanishes rather than wandering, so nothing is left behind.
 */
public class MomoStateManager {
    private final MomoEntity momo;
    private final Map<MomoState, MomoBehavior> behaviors = new EnumMap<>(MomoState.class);
    private MomoState state = MomoState.OBSERVING;
    private int ticksInState;
    private int targetMissingTicks;
    private boolean started;

    public MomoStateManager(MomoEntity momo) {
        this.momo = momo;
        behaviors.put(MomoState.OBSERVING, new ObservationBehavior());
        behaviors.put(MomoState.STALKING, new StalkingBehavior());
        behaviors.put(MomoState.HUNTING, new HuntingBehavior());
        behaviors.put(MomoState.VANISHING, new DisappearanceBehavior());
    }

    public MomoState state() {
        return state;
    }

    /** Whether the state's own start has run: it needs her target, who may not be in this dimension yet. */
    private boolean entered;

    public int ticksInState() {
        return ticksInState;
    }

    /** Enter a state (also used to start the encounter in its opening state). */
    public void switchTo(MomoState next) {
        ServerPlayer target = momo.targetPlayer();
        if (started) behaviors.get(state).stop(momo);
        if (BackroomsMod.LOGGER.isDebugEnabled())
            BackroomsMod.LOGGER.debug("Momo #{} {} -> {} after {} ticks (outcome so far: {})",
                    momo.getId(), started ? state : "spawn", next, ticksInState, momo.outcome);
        state = next;
        ticksInState = 0;
        started = true;
        momo.syncState(next);
        entered = target != null || next == MomoState.VANISHING;
        if (entered) behaviors.get(next).start(momo, target);
    }

    public void tick() {
        ServerLevel level = (ServerLevel) momo.level();
        MomoConfig cfg = MomoConfig.get();
        ServerPlayer target = momo.targetPlayer();
        if (target == null) {
            target = momo.adoptNearestPlayer(cfg.detectionRange);   // e.g. spawned from an egg
            if (target != null && !started && momo.huntOnAdopt) state = MomoState.HUNTING;
        }
        if (!started) switchTo(state);

        ticksInState++;
        if (state != MomoState.VANISHING) {
            boolean lost = target == null || !target.isAlive() || target.isSpectator()
                    || target.level() != level || momo.distanceTo(target) > cfg.stalkingRange;
            targetMissingTicks = lost ? targetMissingTicks + 1 : 0;
            if (targetMissingTicks > 40) {
                momo.outcome = "lost_target";
                switchTo(MomoState.VANISHING);
                return;
            }
            if (lost) return;
        }
        if (!entered) {                   // she got here before her target did (through a clock crack): the state starts properly now they are here
            entered = true;
            behaviors.get(state).start(momo, target);
        }

        if (ticksInState % 4 == 0 && target != null) updateObservation(level, target);

        if (ticksInState % 20 == 0 && target != null && state != MomoState.VANISHING) net.lal.backrooms.momo.mind.Tactics.ringOut(momo, target);

        MomoState next = behaviors.get(state).tick(momo, target);
        if (next != state && !momo.isRemoved()) switchTo(next);

        if (target != null && state != MomoState.VANISHING && !momo.isRemoved()) {
            MomoEnvironment.tick(momo, target);
            MomoSoundDirector.tick(momo, target);
        }
    }

    private void updateObservation(ServerLevel level, ServerPlayer target) {
        double range = MomoConfig.get().detectionRange;
        boolean looked = false, inView = false;
        for (Player p : level.players()) {
            if (p.distanceToSqr(momo) > range * range) continue;
            if (PlayerObservation.isLookingAt(p, momo, range)) looked = true;
            if (PlayerObservation.inView(p, momo.getEyePosition(), range)) inView = true;
        }
        momo.setObservedNow(looked, inView);
        MomoMemory mem = momo.memory;
        mem.observedTicks = looked ? mem.observedTicks + 4 : 0;
        if (inView) mem.visibleTicks += 4;
        if (looked && PlayerObservation.isLookingAt(target, momo, range)) { mem.seenByTarget = true; net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.MOMO, target, "seen"); }
        if (PlayerObservation.couldSee(target, momo.getEyePosition(), range)) mem.rememberPlayer(target.position(), level.getGameTime());
    }

    /** Taking damage provokes a hunt, once she hunts at all; before that (her first five encounters) she just goes. */
    public void onHurt() {
        if (state == MomoState.HUNTING || state == MomoState.VANISHING) return;
        if (!net.lal.backrooms.momo.encounter.EncounterProgression.mayHunt(momo.record())) {
            momo.outcome = "hurt";
            switchTo(MomoState.VANISHING);
            return;
        }
        momo.personality().nudge(momo.getRandom(), net.lal.backrooms.momo.mind.Personality.Disposition.AGGRESSIVE);
        momo.tactic = null;
        // she never forgives it: whatever she was doing, she comes for you
        momo.outcome = "hurt_hunted";
        switchTo(MomoState.HUNTING);
    }
}
