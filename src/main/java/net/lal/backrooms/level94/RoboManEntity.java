package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A Robo-Man: a castle guard of dented grey steel. By day it stands at its post by the gate and does
 * nothing; if anyone comes near, it raises an arm and warns, once and clearly. Anyone who stays inside
 * its reach after the warning gets hit. It never leaves the castle's gate: it walks back to its post
 * when you go. At night the gate is open and the guards stand down. None roam the town or the hills.
 */
public class RoboManEntity extends Monster {
    /** Blocks from the post at which a guard warns, and the leash beyond which it gives up and goes back. */
    public static final double WARN_RANGE = 9, LEASH = 14;
    public static final int WARN_TICKS = 50;
    private static final EntityDataAccessor<Boolean> DATA_WARNING = SynchedEntityData.defineId(RoboManEntity.class, EntityDataSerializers.BOOLEAN);
    private BlockPos post;
    private int warnTimer;
    private boolean warned;

    public RoboManEntity(EntityType<? extends RoboManEntity> type, Level level) {
        super(type, level);
        xpReward = 12;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.FOLLOW_RANGE, 16)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_WARNING, false);
    }

    public boolean isWarning() {
        return entityData.get(DATA_WARNING);
    }

    public void setPost(BlockPos p) {
        post = p;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (post == null) post = blockPosition();
        boolean onDuty = server.dimension() != Level94.KEY || !Level94.isNight(server);
        LivingEntity t = getTarget();
        if (!onDuty) {                                                          // night: the gate is open, they stand down
            setTarget(null);
            warnTimer = 0;
            warned = false;
            entityData.set(DATA_WARNING, false);
            goHome();
            return;
        }
        if (t != null) {                                                        // warned and still here: hit
            if (!t.isAlive() || t.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5) > LEASH * LEASH) {
                setTarget(null);
                warned = false;
                warnTimer = 0;
            }
            entityData.set(DATA_WARNING, false);
            return;
        }
        Player near = null;
        for (ServerPlayer p : server.players())
            if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5) < WARN_RANGE * WARN_RANGE
                    && (near == null || p.distanceToSqr(this) < near.distanceToSqr(this))) near = p;
        if (near == null) {
            warnTimer = 0;
            warned = false;
            entityData.set(DATA_WARNING, false);
            goHome();
            return;
        }
        getLookControl().setLookAt(near, 30, 30);
        getNavigation().stop();
        if (warnTimer == 0) {                                                   // the warning: arm up, a sound, a short line
            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.6f, 0.5f);
            near.sendOverlayMessage(Component.literal("The Robo-Man raises a hand. \"Castle closed. Back away.\""));
        }
        entityData.set(DATA_WARNING, true);
        warnTimer++;
        if (warnTimer >= WARN_TICKS && !warned) {
            warned = true;
            setTarget(near);                                                    // the warning is over
            playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.4f, 0.4f);
        }
    }

    private void goHome() {
        if (post != null && distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5) > 2.5)
            getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1.0);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.8f, 0.7f);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (post != null) {
            out.putInt("PostX", post.getX());
            out.putInt("PostY", post.getY());
            out.putInt("PostZ", post.getZ());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        if (in.getInt("PostX").isPresent()) post = new BlockPos(in.getIntOr("PostX", 0), in.getIntOr("PostY", 0), in.getIntOr("PostZ", 0));
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }
}
