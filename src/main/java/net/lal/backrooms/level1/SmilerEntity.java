package net.lal.backrooms.level1;

import java.util.EnumSet;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Smiler: in the dark, two small burning eyes and a long smile of teeth, and next to nothing behind them. They only come where there's no light at all (so in a blackout, they
 * come). One that has seen you doesn't come at once: it stands a long way off and watches. Every time you look away it's nearer. Then, close enough or tired of it, it rushes, very
 * fast, and hits hard. But they can't stand light: shine a flashlight on one and it's gone in a moment; out under the lights, it fades away.
 */
public class SmilerEntity extends Monster {
    private static final EntityDataAccessor<Boolean> DATA_CHASING = SynchedEntityData.defineId(SmilerEntity.class, EntityDataSerializers.BOOLEAN);
    /** Ticks a Smiler takes in a flashlight's beam before it vanishes; in ordinary light, before it fades. */
    public static final int BEAM_TICKS = 10, LIGHT_TICKS = 50;
    /** Watching: this near it rushes; it never waits longer than this (ticks); and it creeps this far at most each time you look away. */
    public static final double RUSHES = 6.5;
    public static final int SOONEST = 80, WAITS_LO = 600, WAITS_HI = 1200;
    private static final double CREEPS = 6;
    private boolean rushing;
    private int watched, patience, unseen;
    private Vec3 stood;
    private int lit, lureTicks;
    private BlockPos lure;
    /** Test hook: how many have vanished, and how. */
    public static int vanishedInBeam, fadedInLight;

    public SmilerEntity(EntityType<? extends SmilerEntity> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ATTACK_KNOCKBACK, 0.6)
                .add(Attributes.FOLLOW_RANGE, 36)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_CHASING, false);
    }

    public boolean isChasing() {
        return entityData.get(DATA_CHASING);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Watch());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.6, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 4, true, false, null));
    }

    /** A key fob's chirp, or a car's horn: it goes to look, for a while. */
    public void lureTo(BlockPos p, int ticks) {
        lure = p;
        lureTicks = ticks;
        setTarget(null);
        getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 1.4);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (random.nextInt(3) == 0 && level().getBrightness(LightLayer.BLOCK, blockPosition().above()) > 3)      // the shadow it's made of, smoking off it, where there's light to see it by
                level().addParticle(ParticleTypes.LARGE_SMOKE, getX() + (random.nextDouble() - 0.5) * 0.8, getY() + random.nextDouble() * 1.3,
                        getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.005, 0);
            return;
        }
        ServerLevel L = (ServerLevel) level();
        if (lureTicks > 0) {
            lureTicks--;
            setTarget(null);
            if (lure != null && getNavigation().isDone() && distanceToSqr(lure.getX() + 0.5, lure.getY(), lure.getZ() + 0.5) > 4)
                getNavigation().moveTo(lure.getX() + 0.5, lure.getY(), lure.getZ() + 0.5, 1.4);
        }
        if (tickCount % 5 == 0) {                                                // the settlements are lit, and it can't come in after you
            if (net.lal.backrooms.level1.halls.Bases.in(this) != null) { vanish(); return; }
            if (getTarget() != null && net.lal.backrooms.level1.halls.Bases.in(getTarget()) != null) setTarget(null);
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) { rushing = false; watched = 0; stood = null; }
        entityData.set(DATA_CHASING, rushing);
        if (rushing && t != null) net.lal.backrooms.achieve.Hunts.after(this, "smiler", t);
        if (tickCount % 10 == 0) {                                               // out under the lights, it can't last
            int light = net.lal.backrooms.lights.Lights.at(L, blockPosition().above());
            if (light >= 9) lit += 10;
            else lit = Math.max(0, lit - 5);
            if (lit >= LIGHT_TICKS) {
                fadedInLight++;
                vanish();
            }
        }
        if (rushing && tickCount % 30 == 0 && random.nextInt(2) == 0) playSound(Level1Sounds.SMILER_CHATTER, 1.0f, 0.9f + random.nextFloat() * 0.3f);
    }

    /** No more watching: it comes. (An alarm somebody pulled, a blow, or its patience.) */
    public void rush() {
        if (rushing || getTarget() == null) return;
        rushing = true;
        entityData.set(DATA_CHASING, true);
        playSound(Level1Sounds.SMILER_SCREAM, 1.8f, 0.95f + random.nextFloat() * 0.1f);
    }

    /** Whether anybody has it in view. */
    private boolean seen() {
        for (Player p : level().players()) {
            if (p.isSpectator() || p.distanceToSqr(this) > 48 * 48) continue;
            Vec3 to = getEyePosition().subtract(p.getEyePosition()).normalize();
            if (p.getViewVector(1).dot(to) > .55 && p.hasLineOfSight(this)) return true;
        }
        return false;
    }

    /** Stands and watches; nearer, whenever nobody's looking. */
    private class Watch extends Goal {
        Watch() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return !rushing && getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            getNavigation().stop();
            watched = unseen = 0;
            patience = WAITS_LO + random.nextInt(WAITS_HI - WAITS_LO);
            stood = position();
        }

        @Override
        public void stop() { getNavigation().stop(); }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 60, 60);
            watched++;
            double far = distanceTo(t);
            if (watched > SOONEST && far < RUSHES || watched > patience && far < 20 || far < 2.5) { rush(); return; }
            if (seen()) {
                if (unseen > 0 || !getNavigation().isDone()) getNavigation().stop();
                unseen = 0;
                stood = position();
                setYRot((float) Math.toDegrees(Math.atan2(-(t.getX() - getX()), t.getZ() - getZ())));
                yBodyRot = yHeadRot = getYRot();
                return;
            }
            if (++unseen < 12) return;                                          // (a glance away isn't enough)
            if (stood != null && stood.distanceTo(position()) > CREEPS || far < RUSHES - 1.5) { getNavigation().stop(); return; }
            if (getNavigation().isDone()) getNavigation().moveTo(t, 1.25);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hit = super.hurtServer(level, source, amount);
        if (hit && source.getEntity() instanceof LivingEntity by) { if (getTarget() == null) setTarget(by); rush(); }
        return hit;
    }

    /** Caught in a flashlight's beam: it's gone in half a second. */
    private int beam;

    public void inBeam() { inBeam(null); }

    public void inBeam(net.minecraft.server.level.ServerPlayer by) {
        if (++beam >= BEAM_TICKS) {
            if (by != null) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, by, "smiler_beamed");
            vanishedInBeam++;
            vanish();
        }
    }

    /** Gone: the grin last, like a light going out. */
    public void vanish() {
        if (net.lal.backrooms.facility.CellEntity.kept(this)) return;                      // (in a cell with the light on: it can only stand it)
        if (level() instanceof ServerLevel L) {
            L.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.2, getZ(), 24, 0.4, 0.7, 0.4, 0.02);
            L.playSound(null, blockPosition(), Level1Sounds.SMILER_VANISH, SoundSource.HOSTILE, 1.4f, 1.0f);
        }
        discard();
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) playSound(Level1Sounds.SMILER_CHATTER, 1.4f, 0.7f + random.nextFloat() * 0.2f);
        return hit;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Level1Sounds.SMILER_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return isChasing() ? 80 : 180;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Level1Sounds.SMILER_CHATTER;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Level1Sounds.SMILER_VANISH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public boolean removeWhenFarAway(double d) {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }
}
