package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.momo.MomoEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A blob of glistening flesh and slime in the muddy basement, beating like a heart. It
 * doesn't move and nothing hurts it, but punch it and it bursts, and the thing inside climbs
 * out after you ({@link SlimeWalkerEntity}).
 *
 * <p>A blob can also be growing: where the thing melted back down (quickly), or back at its
 * old spot after the thing was killed (over two minutes). Until it's grown it can't be burst.
 */
public class SlimeBlobEntity extends Mob {
    /** Ticks between beats: 50 a minute. */
    public static final int BEAT = 24;
    /** Two minutes, to grow back after the thing is killed. */
    public static final int REGROW = 2400;

    private static final EntityDataAccessor<Integer> DATA_GROW = SynchedEntityData.defineId(SlimeBlobEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_GROW_TOTAL = SynchedEntityData.defineId(SlimeBlobEntity.class, EntityDataSerializers.INT);

    /** How long it takes to split open and sink away, once it's burst: the thing climbs out of it in the first two seconds. */
    public static final int SPLIT = 64;
    /** Bits of slime thrown up: dirty white, and the darker grey from inside. */
    static final net.minecraft.core.particles.DustParticleOptions BITS = new net.minecraft.core.particles.DustParticleOptions(0xB9B4A4, 1.3f), DARK_BITS = new net.minecraft.core.particles.DustParticleOptions(0x5F5C5C, 1.1f);
    private static final EntityDataAccessor<Integer> DATA_SPLIT = SynchedEntityData.defineId(SlimeBlobEntity.class, EntityDataSerializers.INT);

    /** Where it first grew: the thing that comes out of it regrows here if it's killed. */
    private BlockPos home;

    /** Test hook: how many have burst. */
    public static volatile int bursts;

    public SlimeBlobEntity(EntityType<? extends SlimeBlobEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_GROW, 0);
        builder.define(DATA_GROW_TOTAL, 1);
        builder.define(DATA_SPLIT, 0);
    }

    /** Starts it growing from nothing over {@code ticks}. */
    public void startGrowing(int ticks) {
        entityData.set(DATA_GROW, ticks);
        entityData.set(DATA_GROW_TOTAL, Math.max(1, ticks));
    }

    /** 0 to 1: how grown it is. */
    public float grownFraction() {
        return 1 - entityData.get(DATA_GROW) / (float) entityData.get(DATA_GROW_TOTAL);
    }

    public boolean isGrown() {
        return entityData.get(DATA_GROW) <= 0;
    }

    /** It's been burst, and is falling apart. */
    public boolean isSplitting() {
        return entityData.get(DATA_SPLIT) > 0;
    }

    /** 0 to 1: how far it has split and sunk. */
    public float split(float partialTick) {
        int n = entityData.get(DATA_SPLIT);
        return n == 0 ? 0 : Math.min(1, (n - 1 + partialTick) / SPLIT);
    }

    public BlockPos home() {
        return home != null ? home : blockPosition();
    }

    public void setHome(BlockPos home) {
        this.home = home;
    }

    @Override
    public void tick() {
        super.tick();
        int g = entityData.get(DATA_GROW);
        if (!level().isClientSide() && g > 0) entityData.set(DATA_GROW, g - 1);
        if (!level().isClientSide() && isSplitting()) {
            int n = entityData.get(DATA_SPLIT) + 1;
            if (n > SPLIT) discard();
            else entityData.set(DATA_SPLIT, n);
        }
        // the beat: played where the animation is drawn, so the thump lands on the swell
        if (level().isClientSide() && isGrown() && !isSplitting() && tickCount % BEAT == 0)
            level().playLocalSound(getX(), getY(), getZ(), BlobSounds.HEARTBEAT, SoundSource.HOSTILE, 1.0f, 0.95f + random.nextFloat() * 0.1f, false);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isGrown() && !isSplitting() && source.getEntity() instanceof Player player && !player.isSpectator()) burst(level, player);
        return false;
    }

    /** It splits open, and the thing inside climbs up out of it, and then comes after {@code player}. */
    public void burst(ServerLevel level, Player player) {
        SlimeWalkerEntity walker = MomoEntities.SLIME_WALKER.create(level, EntitySpawnReason.EVENT);
        if (walker == null) return;
        walker.snapTo(getX(), getY(), getZ(), (float) Math.toDegrees(Math.atan2(getX() - player.getX(), player.getZ() - getZ())), 0);          // facing them
        walker.setYHeadRot(walker.getYRot());
        walker.setYBodyRot(walker.getYRot());
        walker.climbOut();
        for (var p : level.players()) if (net.lal.backrooms.achieve.Feats.sees(p, this, 32)) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "climbing_out");
        walker.setHome(home());
        walker.setTarget(player);
        level.addFreshEntity(walker);
        level.playSound(null, blockPosition(), BlobSounds.BURST, SoundSource.HOSTILE, 1.4f, 0.9f + random.nextFloat() * 0.15f);
        level.sendParticles(BITS, getX(), getY() + 0.5, getZ(), 60, 0.8, 0.4, 0.8, 0.15);
        level.sendParticles(DARK_BITS, getX(), getY() + 0.5, getZ(), 25, 0.7, 0.3, 0.7, 0.1);
        bursts++;
        entityData.set(DATA_SPLIT, 1);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Grow", entityData.get(DATA_GROW));
        out.putInt("Split", entityData.get(DATA_SPLIT));
        out.putInt("GrowTotal", entityData.get(DATA_GROW_TOTAL));
        BlockPos h = home();
        out.putInt("HomeX", h.getX());
        out.putInt("HomeY", h.getY());
        out.putInt("HomeZ", h.getZ());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(DATA_GROW, in.getIntOr("Grow", 0));
        entityData.set(DATA_GROW_TOTAL, Math.max(1, in.getIntOr("GrowTotal", 1)));
        entityData.set(DATA_SPLIT, in.getIntOr("Split", 0));
        home = new BlockPos(in.getIntOr("HomeX", blockPosition().getX()), in.getIntOr("HomeY", blockPosition().getY()), in.getIntOr("HomeZ", blockPosition().getZ()));
    }
}
