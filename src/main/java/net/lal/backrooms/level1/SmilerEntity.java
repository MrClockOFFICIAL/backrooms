package net.lal.backrooms.level1;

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
 * A Smiler: in the dark of Level 1, a pair of glowing eyes and a wide grin full of teeth, and behind
 * them a shape you can't quite see. They only come where there's no light at all (so in a blackout, they
 * come). Once one sees you it comes at you very fast and hits hard. But they can't stand light: shine a
 * flashlight on one and it's gone in a moment; out under the lights, it fades away.
 */
public class SmilerEntity extends Monster {
    private static final EntityDataAccessor<Boolean> DATA_CHASING = SynchedEntityData.defineId(SmilerEntity.class, EntityDataSerializers.BOOLEAN);
    /** Ticks a Smiler takes in a flashlight's beam before it vanishes; in ordinary light, before it fades. */
    public static final int BEAM_TICKS = 10, LIGHT_TICKS = 50;
    private LivingEntity lastTarget;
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
            if (random.nextInt(2) == 0)                                          // the shadow it's made of, smoking off it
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
        LivingEntity t = getTarget();
        boolean chasing = t != null && t.isAlive();
        entityData.set(DATA_CHASING, chasing);
        if (chasing && t != lastTarget) playSound(Level1Sounds.SMILER_SCREAM, 1.8f, 0.9f + random.nextFloat() * 0.2f);
        lastTarget = t;
        if (tickCount % 10 == 0) {                                               // out under the lights, it can't last
            int light = L.getBrightness(LightLayer.BLOCK, blockPosition().above());
            if (light >= 9) lit += 10;
            else lit = Math.max(0, lit - 5);
            if (lit >= LIGHT_TICKS) {
                fadedInLight++;
                vanish();
            }
        }
        if (chasing && tickCount % 30 == 0 && random.nextInt(2) == 0) playSound(Level1Sounds.SMILER_CHATTER, 1.0f, 0.9f + random.nextFloat() * 0.3f);
    }

    /** Caught in a flashlight's beam: it's gone in half a second. */
    private int beam;

    public void inBeam() {
        if (++beam >= BEAM_TICKS) {
            vanishedInBeam++;
            vanish();
        }
    }

    /** Gone: the grin last, like a light going out. */
    public void vanish() {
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
