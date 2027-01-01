package net.lal.backrooms.level94;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * A Male Deathmoth: a moth the size of a person, grey and dusty, with eyes painted on its wings. It
 * comes out after dark and is drawn to any bright light, which it circles in slow, heavy loops. Stand near
 * one and it comes for you: a dusty, choking hit. At sunrise they're gone. Rare.
 */
public class DeathmothEntity extends Monster {
    private BlockPos light;
    /** Whoever it last bit, and how long it has let them be since. */
    public java.util.UUID bit;
    private int let;

    public DeathmothEntity(EntityType<? extends DeathmothEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new SeekLightGoal());
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (e, l) -> light != null && e.distanceToSqr(light.getX(), light.getY(), light.getZ()) < 100));
    }

    @Override
    public void tick() {
        super.tick();
        if (bit != null && !level().isClientSide() && (let = getTarget() != null && bit.equals(getTarget().getUUID()) ? 0 : let + 1) >= 200) over();
        if (level() instanceof ServerLevel server && tickCount > 20 && server.dimension() == Level94.KEY && !Level94.isNight(server) && !net.lal.backrooms.facility.CellEntity.kept(this)) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 12, 0.5, 0.4, 0.5, 0.02);
            discard();
        }
    }

    /** It's gone, or has lost them: they've outlived it, if they're there to say so. */
    private void over() {
        if (bit != null && level().getPlayerByUUID(bit) instanceof net.minecraft.server.level.ServerPlayer p && p.isAlive()) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.SURVIVED_HUNT, p, "deathmoth");
        bit = null;
    }

    @Override
    public void remove(RemovalReason why) {
        if (why.shouldDestroy() && !level().isClientSide()) over();
        super.remove(why);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit && target instanceof LivingEntity le) le.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));     // the dust off its wings
        return hit;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_FLAP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    /** Drift toward the brightest thing about, and loop around it. */
    private class SeekLightGoal extends Goal {
        private int next;

        SeekLightGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private int shine(BlockPos p) {
            return level() instanceof net.minecraft.server.level.ServerLevel in ? net.lal.backrooms.lights.Lights.at(in, p) : level().getBrightness(LightLayer.BLOCK, p);
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null) return false;
            if (light != null && shine(light) >= 10) return true;
            light = null;
            BlockPos best = null;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < 40; i++) {
                BlockPos p = blockPosition().offset(random.nextInt(33) - 16, random.nextInt(17) - 6, random.nextInt(33) - 16);
                if (shine(p) < 11) continue;
                double d = p.distSqr(blockPosition());
                if (d < bd) { bd = d; best = p; }
            }
            light = best;
            return best != null;
        }

        @Override
        public void tick() {
            if (light == null || --next > 0) return;
            next = 25 + random.nextInt(20);
            double a = random.nextDouble() * Math.PI * 2, r = 2 + random.nextDouble() * 3;
            getNavigation().moveTo(light.getX() + Math.cos(a) * r, light.getY() + 1 + random.nextInt(3), light.getZ() + Math.sin(a) * r, 0.8);
        }
    }
}
