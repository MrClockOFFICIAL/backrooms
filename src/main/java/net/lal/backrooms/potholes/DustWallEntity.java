package net.lal.backrooms.potholes;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The dust storm's wall, as a thing in the world: a vast billowing slab of dust, the full height of
 * the Potholes and hundreds of blocks across, that the server moves across the lot with the storm's
 * front (one for each player in the Potholes, kept level with them sideways). It's never saved, can't
 * be hit, and doesn't collide with anything; the client draws it (see DustWallRenderer).
 *
 * <p>To be sent to players while still far off, it keeps within {@link #NEAR} blocks of the player,
 * and says how much further off the real front is ({@code reach}): the wall is drawn that far behind it.
 */
public class DustWallEntity extends Entity {
    public static final double NEAR = 96;
    private static final EntityDataAccessor<Float> DATA_REACH = SynchedEntityData.defineId(DustWallEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DIR = SynchedEntityData.defineId(DustWallEntity.class, EntityDataSerializers.INT);
    /** Server side: the player it's for, and when it was last moved. */
    public java.util.UUID owner;
    public long touched;

    public DustWallEntity(EntityType<? extends DustWallEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_REACH, 0f);
        b.define(DATA_DIR, 2);
    }

    /** How far beyond this entity, against the storm's way, the real front is. */
    public float reach() {
        return entityData.get(DATA_REACH);
    }

    /** The way the storm travels: a horizontal Direction's ordinal. */
    public int dir() {
        return entityData.get(DATA_DIR);
    }

    public void set(float reach, int dir) {
        entityData.set(DATA_REACH, reach);
        entityData.set(DATA_DIR, dir);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && level().getGameTime() - touched > 40) discard();       // the storm's moved on, or it's over
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {}
}
