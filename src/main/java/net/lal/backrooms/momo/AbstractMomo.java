package net.lal.backrooms.momo;

import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * What the real Momo and her apparitions share: the synced state that drives the
 * client animation (current state, and whether she is frozen in place). Neither is
 * ever saved to disk (their entity types are registered with noSave).
 */
public abstract class AbstractMomo extends Monster {
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(AbstractMomo.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FROZEN =
            SynchedEntityData.defineId(AbstractMomo.class, EntityDataSerializers.BOOLEAN);

    protected AbstractMomo(EntityType<? extends AbstractMomo> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        MomoConfig cfg = MomoConfig.get();
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, cfg.maxHealth)
                .add(Attributes.MOVEMENT_SPEED, cfg.movementSpeed)
                .add(Attributes.ATTACK_DAMAGE, cfg.attackDamage)
                .add(Attributes.FOLLOW_RANGE, cfg.stalkingRange)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, MomoState.OBSERVING.ordinal());
        builder.define(DATA_FROZEN, true);
    }

    public MomoState getMomoState() {
        return MomoState.byId(entityData.get(DATA_STATE));
    }

    public void syncState(MomoState s) {
        entityData.set(DATA_STATE, s.ordinal());
    }

    public boolean isFrozen() {
        return entityData.get(DATA_FROZEN);
    }

    public void setFrozen(boolean frozen) {
        entityData.set(DATA_FROZEN, frozen);
    }

    /** Client-side countdown for the attack swipe, started by entity event 4. */
    public int attackAnimTicks;

    /** Server: tell clients to play the attack swipe. */
    public void broadcastAttack() {
        level().broadcastEntityEvent(this, (byte) 4);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) attackAnimTicks = 10;
        else super.handleEntityEvent(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && attackAnimTicks > 0) attackAnimTicks--;
    }

    public boolean isHunting() {
        return getMomoState() == MomoState.HUNTING;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;   // her own logic decides when she leaves
    }
}
