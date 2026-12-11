package net.lal.backrooms.lodger;

import net.lal.backrooms.lights.Lights;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lodger (secret; Level 0): a thin, pale, many-jointed figure that lives on the ceiling. It shadows one player along the ceiling
 * at about {@link #KEEP} blocks, never closer while they keep moving. If they linger within {@link #LINGER_R} blocks of one spot for
 * {@link #LINGER_TICKS} it creeps overhead and, after a held beat, drops and grabs them ({@link #DAMAGE} damage, slowness; a death
 * from it gets the usual jumpscare), then climbs back up and leaves. A lit flashlight held on it for {@link #REPEL_TICKS} drives it
 * off. It goes by itself after {@link #LIFE} ticks or when its player has left. Every number is a [DEFAULT]; the author chose only
 * "a ceiling stalker you can glimpse".
 */
public class LodgerEntity extends Mob {
    public static final int KEEP = 7, LINGER_TICKS = 160, REPEL_TICKS = 60, LIFE = 6000, HOLD = 30, GONE_TICKS = 400;
    public static final double LINGER_R = 3.0, SPEED = 0.06, CREEP = 0.11;
    public static final float DAMAGE = 10;

    /** 0 stalking on the ceiling, 1 creeping overhead, 2 dropping/grabbing, 3 climbing away. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(LodgerEntity.class, EntityDataSerializers.INT);

    private java.util.UUID target;
    private Vec3 anchor = Vec3.ZERO;
    private int linger, lit, hold, age2, lost, creep;
    /** Test hooks. */
    public int grabs, repelled;

    public LodgerEntity(EntityType<? extends LodgerEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_STATE, 0);
    }

    public int state() { return entityData.get(DATA_STATE); }

    public void setState(int s) { entityData.set(DATA_STATE, s); }

    /** On the ceiling (drawn upside down) rather than on its feet. */
    public boolean hanging() { return state() != 2; }

    public void setTarget(ServerPlayer p) { target = p.getUUID(); anchor = p.position(); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (state() != 3) { setState(3); lost = 0; }                       // hurt: it climbs away
        return false;
    }

    /** The ceiling's underside above (x, z), searching up from y; NaN if none within 8 blocks. */
    private double ceilingAt(double x, double z, double fromY) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y0 = (int) Math.floor(fromY);
        for (int dy = 0; dy <= 8; dy++) {
            m.set(Math.floor(x), y0 + dy, Math.floor(z));
            if (!level().getBlockState(m).getCollisionShape(level(), m).isEmpty()) return y0 + dy;
        }
        return Double.NaN;
    }

    private void step(Vec3 want, double speed) {
        Vec3 d = want.subtract(position());
        double len = Math.hypot(d.x, d.z);
        if (len < 1e-3) return;
        double k = Math.min(1, speed / len);
        double dx = d.x * k, dz = d.z * k;
        AABB box = getBoundingBox();
        if (level().noCollision(this, box.move(dx, 0, dz))) setPos(getX() + dx, getY(), getZ() + dz);
        else if (level().noCollision(this, box.move(dx, 0, 0))) setPos(getX() + dx, getY(), getZ());
        else if (level().noCollision(this, box.move(0, 0, dz))) setPos(getX(), getY(), getZ() + dz);
        setYRot((float) (Math.toDegrees(Math.atan2(-dx, dz))));
        yBodyRot = getYRot(); yHeadRot = getYRot();
    }

    private void stick(ServerPlayer p) {
        double c = ceilingAt(getX(), getZ(), p.getEyeY());
        if (!Double.isNaN(c)) setPos(getX(), c - getBbHeight(), getZ());
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel sl)) return;
        ServerPlayer p = target == null ? null : (sl.getPlayerByUUID(target) instanceof ServerPlayer sp ? sp : null);
        if (p == null || p.isSpectator() || p.level() != sl || ++age2 > LIFE || (state() == 3 && ++lost > GONE_TICKS)) { discard(); return; }
        double dist = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
        if (state() == 3) {                                               // climbing away: up, then out of sight
            setPos(getX(), getY() + 0.05, getZ());
            if (lost > 60 || dist > 40) discard();
            return;
        }
        if (state() == 2) {                                               // down on them
            setPos(p.getX(), p.getY(), p.getZ());
            if (++hold > HOLD) { setState(3); lost = 0; setPos(getX(), p.getEyeY() - 0.2, getZ()); }
            return;
        }
        stick(p);
        // a lit flashlight held on it
        boolean beam = false;
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()})
            if (s.is(Lights.FLASHLIGHT) && Lights.isOn(s)) beam = true;
        Vec3 to = getBoundingBox().getCenter().subtract(p.getEyePosition());
        if (beam && to.length() < Lights.BEAM && to.normalize().dot(p.getLookAngle()) > 0.93) lit++; else lit = Math.max(0, lit - 2);
        if (lit > REPEL_TICKS) {
            repelled++;
            setState(3); lost = 0;
            playSound(net.lal.backrooms.LevelSounds.CEILING_SHIFT, 1.0f, 1.4f);
            return;
        }
        // lingering under one spot
        if (p.position().distanceToSqr(anchor.x, p.getY(), anchor.z) > LINGER_R * LINGER_R) { anchor = p.position(); linger = 0; }
        else linger++;
        if (state() == 0) {
            if (linger > LINGER_TICKS) { setState(1); hold = 0; }
            else if (dist > KEEP + 1.5) step(p.position(), SPEED);
            else if (dist < KEEP - 1.5) step(position().add(position().subtract(p.position())), SPEED * 0.8);
            return;
        }
        // creeping overhead, then the drop
        if (dist > 1.2) {
            step(p.position(), CREEP); hold = 0;
            if (++creep > 400) { setPos(p.getX(), getY(), p.getZ()); creep = 0; }       // snagged on a pillar: it is simply there
            return;
        }
        if (++hold > HOLD) {
            setState(2); hold = 0; grabs++;
            setPos(p.getX(), p.getY(), p.getZ());
            p.hurtServer(sl, damageSources().mobAttack(this), DAMAGE);
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
            sl.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_HURT, SoundSource.HOSTILE, 1f, 0.6f);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
    }

    @Override
    public boolean removeWhenFarAway(double d) { return true; }
}
