package net.lal.backrooms.momo;

import java.util.List;
import java.util.UUID;

import net.lal.backrooms.momo.ai.MomoMemory;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.ai.MomoStateManager;
import net.lal.backrooms.momo.encounter.EncounterTracker;
import net.lal.backrooms.momo.sound.MomoSoundDirector;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Momo. Euclid-class, high threat. A pale, bird-bodied figure about 1.5 blocks tall,
 * with bulging eyes, a too-wide smile and long black hair, standing on scaly taloned
 * bird legs. She mostly watches, sometimes follows, and only occasionally hunts. All behaviour is
 * server-side in {@link MomoStateManager}; clients only see the synced state.
 *
 * <p>She is bound to one player (her target) per encounter. She is never saved: if
 * her chunk unloads or the server stops she is simply gone, and the encounter
 * history (kept in {@link EncounterTracker}) decides when she comes back.
 */
public class MomoEntity extends AbstractMomo {
    public final MomoMemory memory = new MomoMemory();
    private final MomoStateManager brain = new MomoStateManager(this);
    private UUID targetId;
    private int encounterIndex = -1;
    private boolean observedNow, inAnyonesView;

    // working state for the behaviours (transient)
    public int stateDuration, huntAt, lurkWait, visibleLimit, lostSightTicks, attackCooldown, stuckTicks;
    public double bestHuntDistance;
    /** Ticks until her next blow at prey or at Oosna (MomoRivalry). */
    public int rivalCooldown;
    /** Until this age she is after an animal (or Oosna) she can get to: stalking does not send her off to a hiding place meanwhile. */
    public int preyUntil;
    public boolean willHunt, resumeHunt;
    /** Trailing: she follows this far behind (blocks), never closer, for a minute or two; 0 = the usual stalking. */
    public double trailDistance;

    /** The mill basements' shadow: she keeps about {@code blocks} behind you, never comes for you, and goes if you go to her. */
    public void trail(double blocks) {
        trailDistance = blocks;
        willHunt = false;
        stateDuration = 1200 + getRandom().nextInt(1200);
    }
    public BlockPos lurkTarget;
    /** How long her target has been hiding close by (see Tactics.ringOut). */
    public int hiddenTicks;
    /** What she is on her way to silence (see PhonkRage). */
    public net.lal.backrooms.cassette.Broadcasts.Near silencing;
    public String outcome = "vanished";
    public int ambientTimer = 40, footstepTimer = 120, lightTimer = 30, screamTimer = 40, stalkSoundTimer = 60, moodSoundTimer = 60;
    public List<BlockPos> lightCache = List.of();
    public BlockPos lightCacheCentre;
    public int lightCacheRadius;
    private boolean vanished;

    // ---- her mind (see net.lal.backrooms.momo.mind)
    /** A tactic under way, on top of her state (see Tactics), and its working values. */
    public net.lal.backrooms.momo.mind.Tactic tactic;
    public int tacticTicks, tacticLength;
    public Vec3 tacticPos;
    public net.minecraft.world.entity.Entity tacticEntity;
    /** Whether she's already decided what to do about having lost them, this hunt. */
    public boolean lostDecided;
    private net.lal.backrooms.momo.mind.Personality personality;

    public net.lal.backrooms.momo.mind.Personality personality() {
        if (personality == null) personality = new net.lal.backrooms.momo.mind.Personality(net.lal.backrooms.momo.mind.Personality.Disposition.WATCHFUL);
        return personality;
    }

    public MomoEntity(EntityType<? extends MomoEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    /** Starts an encounter with {@code target} in the given state. */
    public void begin(ServerPlayer target, MomoState opening) {
        targetId = target.getUUID();
        encounterIndex = EncounterTracker.get((ServerLevel) level()).get(targetId).encounters();
        memory.rememberPlayer(target.position(), level().getGameTime());
        personality = new net.lal.backrooms.momo.mind.Personality(net.lal.backrooms.momo.mind.Personality.opening(
                net.lal.backrooms.momo.mind.BehavioralMemory.get(((ServerLevel) level()).getServer()), targetId, level().getGameTime(), encounterIndex, getRandom(),
                net.lal.backrooms.momo.mind.Bonds.type(target)));
        net.lal.backrooms.momo.mind.Director.noteEncounterStart(target);
        brain.switchTo(opening);
    }

    public ServerPlayer targetPlayer() {
        if (targetId == null) return null;
        Player p = level().getPlayerByUUID(targetId);
        return p instanceof ServerPlayer sp ? sp : null;
    }

    /** Without a target (spawn egg), she latches on to the nearest player in range. */
    public ServerPlayer adoptNearestPlayer(double range) {
        Player p = level().getNearestPlayer(this, range);
        if (p instanceof ServerPlayer sp && !sp.isSpectator()) {
            targetId = sp.getUUID();
            return sp;
        }
        return null;
    }

    /**
     * The target's encounter history as it stood when this encounter began, so the whole
     * encounter plays by the same progression stage (the stored count already includes
     * this encounter once it has started).
     */
    public EncounterTracker.Record record() {
        ServerPlayer t = targetPlayer();
        if (t == null) return EncounterTracker.Record.empty();
        EncounterTracker.Record r = EncounterTracker.get((ServerLevel) level()).get(t.getUUID());
        if (encounterIndex < 0) encounterIndex = r.encounters();
        return new EncounterTracker.Record(encounterIndex, r.lastEncounter(), r.lastApparition(), r.history(), r.recentSpawns());
    }

    public MomoState brainState() {
        return brain.state();
    }

    public int ticksInState() {
        return brain.ticksInState();
    }

    public void forceState(MomoState s) {
        brain.switchTo(s);
    }

    public boolean isObservedNow() {
        return observedNow;
    }

    public boolean isInAnyonesView() {
        return inAnyonesView;
    }

    public void setObservedNow(boolean looked, boolean inView) {
        observedNow = looked;
        inAnyonesView = inView;
    }

    /** Instant, silent move to a spot nobody is watching. */
    public void relocate(Vec3 to) {
        getNavigation().stop();
        teleportTo(to.x, to.y, to.z);    // [links: stays in the level]
    }

    /** Spawned by a player (spawn egg, /summon, dispenser, spawner): she comes straight for them. */
    public boolean huntOnAdopt;

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.EntitySpawnReason reason,
            net.minecraft.world.entity.SpawnGroupData data) {
        if (reason == net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE || reason == net.minecraft.world.entity.EntitySpawnReason.COMMAND
                || reason == net.minecraft.world.entity.EntitySpawnReason.DISPENSER || reason == net.minecraft.world.entity.EntitySpawnReason.SPAWNER
                || reason == net.minecraft.world.entity.EntitySpawnReason.TRIAL_SPAWNER)
            huntOnAdopt = true;
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** Whether a ward candle burns near, and if one does she's gone. Asked four times a second and again before she strikes, or she can run in from outside its reach and kill first. */
    public boolean warded(ServerLevel level) {
        if (!(net.lal.backrooms.fisher_mill.WardCandleBlock.wardNear(level, blockPosition()) || net.lal.backrooms.shop.EndShops.lit(level, blockPosition()))) return false;
        outcome = "warded";
        vanishNow();
        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        // a ward candle burning near: she won't stay
        if (!vanished && tickCount % 5 == 1 && warded(level)) return;
        if (!vanished) {
            if (!net.lal.backrooms.fisher_mill.MillClimb.tick(this, level)) brain.tick();
            if (!vanished) MomoRivalry.tick(this, level);
            if (!vanished && brain.state() == MomoState.HUNTING && targetPlayer() != null) net.lal.backrooms.achieve.Hunts.after(this, "momo", targetPlayer());
            if (!vanished && tickCount % 10 == 0 && net.lal.backrooms.level1.halls.Bases.in(this) != null) vanishNow();      // (not in the settlements)
        }
    }

    /** Gone: no death animation, the sounds linger, the encounter is recorded. */
    public void vanishNow() {
        if (vanished || !(level() instanceof ServerLevel level)) return;
        vanished = true;
        MomoSoundDirector.lingerAfterVanish(level, position(), getRandom(), net.lal.backrooms.momo.config.MomoConfig.classicSounds(getUUID()));
        ServerPlayer t = targetPlayer();
        if (t != null) {
            if (outcome.equals("seen_stalking") || outcome.equals("trailed_seen") || outcome.equals("held")) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.MOMO, t, "stared_down");
            EncounterTracker tracker = EncounterTracker.get(level);
            tracker.finishEncounter(t.getUUID(), outcome, level.getGameTime());
            net.lal.backrooms.momo.mind.Director.noteEncounterEnd(this, t, outcome);
            if (resumeHunt)
                tracker.scheduleComeback(t.getUUID(), MomoState.HUNTING, level.getGameTime() + 100 + getRandom().nextInt(200));
        }
        discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isAlive() && source.getEntity() instanceof Player) brain.onHurt();
        return hurt;
    }

    @Override
    protected void tickDeath() {
        // no death animation: killed, she just isn't there any more
        if (!level().isClientSide()) {
            outcome = "killed";
            vanishNow();
        }
    }

    @Override
    public void checkDespawn() {
        if (level().getDifficulty() == Difficulty.PEACEFUL) discard();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;   // the sound director handles her presence
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return net.lal.backrooms.momo.config.MomoConfig.classicSounds(getUUID()) ? MomoSounds.classicOf(MomoSounds.HURT) : MomoSounds.HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    private int lastStepSound;

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // barely audible: you hear her mostly through the footsteps the director places
        if (net.lal.backrooms.momo.config.MomoConfig.classicSounds(getUUID())) {
            playSound(MomoSounds.FOOTSTEP, 0.12f, 0.9f);
            return;
        }
        // her feet on whatever she is on: a heel, the toes, the talons; creeping while she follows, running while she hunts
        if (level().isClientSide() || tickCount - lastStepSound < 3) return;
        lastStepSound = tickCount;
        String gait = isHunting() ? "run" : brainState() == net.lal.backrooms.momo.ai.MomoState.STALKING ? "creep" : "walk";
        net.lal.backrooms.momo.sound.MomoSoundDirector.playNamed(this, (net.minecraft.server.level.ServerLevel) level(), position(),
                "step_" + net.lal.backrooms.momo.sound.MimicLog.floorOf(state) + "_" + gait, isHunting() ? 0.9f : 0.35f);
    }
}
