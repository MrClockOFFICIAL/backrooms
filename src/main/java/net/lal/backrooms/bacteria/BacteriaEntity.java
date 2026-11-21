package net.lal.backrooms.bacteria;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.util.EnumSet;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Bacteria: a three-block-tall, glossy black thing of tangled stilt-legs under a lumpy,
 * flapping mass. Unlike Momo there is nothing subtle about it: it turns up out of sight,
 * already knows where you are, and comes for you. It can't fit into the 2-high crawlspaces,
 * which are the only places to get away from it. It never saves to disk and leaves once
 * no one is near.
 *
 * <p>It always chases on foot ({@link FootRoute} finds the way through the maze) and
 * comes in several kinds ({@link BacteriaVariant}) with their own looks and stats.
 */
public class BacteriaEntity extends Monster {
    private int lightTimer = 20, ambientTimer = 40, aloneTicks, idleTicks;
    private boolean screeched;
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(BacteriaEntity.class, EntityDataSerializers.INT);
    private boolean variantChosen;

    public BacteriaEntity(EntityType<? extends BacteriaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        BacteriaConfig cfg = BacteriaConfig.get();
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, cfg.maxHealth)
                .add(Attributes.MOVEMENT_SPEED, cfg.movementSpeed)
                .add(Attributes.ATTACK_DAMAGE, cfg.attackDamage)
                .add(Attributes.FOLLOW_RANGE, cfg.followRange)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.ATTACK_KNOCKBACK, 0.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new ChaseGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // ------------------------------------------------------------------ variants

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
    }

    public BacteriaVariant variant() {
        return BacteriaVariant.byId(entityData.get(DATA_VARIANT));
    }

    /** Sets the kind and its stats (full health). */
    public void setVariant(BacteriaVariant v) {
        variantChosen = true;
        entityData.set(DATA_VARIANT, v.ordinal());
        BacteriaConfig cfg = BacteriaConfig.get();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(cfg.maxHealth * v.health);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(cfg.movementSpeed * v.speed);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(cfg.attackDamage * v.damage);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(v.knockbackResistance);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(v == BacteriaVariant.HULK ? 1.5 : 0);
        getAttribute(Attributes.SCALE).setBaseValue(v.scale);
        setHealth(getMaxHealth());
        refreshDimensions();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data) {
        if (!variantChosen) setVariant(BacteriaVariant.random(random));
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Variant", variant().ordinal());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        int v = in.getIntOr("Variant", -1);
        if (v >= 0) setVariant(BacteriaVariant.byId(v));   // e.g. /summon backrooms:bacteria ~ ~ ~ {Variant:2}
    }

    @Override
    protected Component getTypeName() {
        BacteriaVariant v = variant();
        return v == BacteriaVariant.COMMON ? super.getTypeName() : Component.translatable("entity.backrooms.bacteria." + v.id);
    }

    private BacteriaSounds.Set sounds() {
        return BacteriaSounds.of(variant());
    }

    private boolean silent() {
        return variant() == BacteriaVariant.SHADE;
    }

    /** The player it was sent after: it doesn't forget them. */
    private java.util.UUID prey;

    /** Spawned for a player: it already knows where they are. */
    public void hunt(Player player) {
        prey = player.getUUID();
        setTarget(player);
    }

    @Override
    public void setTarget(LivingEntity target) {
        LivingEntity before = getTarget();
        super.setTarget(target);
        if (target != null && before == null && !level().isClientSide() && !screeched && !silent()) {
            screeched = true;
            playSound(sounds().screech(), 2.0f, 0.9f + random.nextFloat() * 0.2f);
        }
        if (target == null) screeched = false;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        BacteriaConfig cfg = BacteriaConfig.get();
        // leaves when nobody is around, or after a long time with no prey
        Player near = level.getNearestPlayer(this, cfg.leaveRange);
        aloneTicks = near == null ? aloneTicks + 1 : 0;
        // lost track of its prey somehow: it picks the scent back up while they're anywhere near
        if (getTarget() == null && prey != null && level.getPlayerByUUID(prey) instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator()
                && distanceTo(p) < cfg.followRange)
            setTarget(p);
        idleTicks = getTarget() == null ? idleTicks + 1 : 0;
        if (aloneTicks > 600 || idleTicks > 2400) {
            discard();
            return;
        }
        if (near != null && distanceTo(near) < 40 && !silent()) {
            if (--lightTimer <= 0) {
                lightTimer = cfg.lightFlickerIntervalTicks / 2 + random.nextInt(Math.max(1, cfg.lightFlickerIntervalTicks));
                disturbLights(level);
            }
            if (--ambientTimer <= 0) {
                ambientTimer = cfg.ambientSoundIntervalTicks / 2 + random.nextInt(Math.max(1, cfg.ambientSoundIntervalTicks));
                level.playSound(null, getX(), getY() + 2.5, getZ(), sounds().ambient(), SoundSource.HOSTILE,
                        1.0f, 0.85f + random.nextFloat() * 0.3f);
            }
        }
    }

    private void disturbLights(ServerLevel level) {
        BlockPos at = blockPosition();
        int found = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int tries = 0; tries < 40 && found < 2; tries++) {
            p.set(at.getX() + random.nextInt(13) - 6, at.getY(), at.getZ() + random.nextInt(13) - 6);
            for (int dy = 2; dy <= 13; dy++) {
                p.setY(at.getY() + dy);
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof LightPanelBlock || s.getBlock() instanceof FlickeringLightBlock) {
                    if (LightPanelBlock.disturb(level, p.immutable(), 2 + random.nextInt(12))) found++;
                    break;
                }
                if (!s.isAir()) break;
            }
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit && variant() == BacteriaVariant.BLIGHT && target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1), this);
            victim.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 160, 0), this);
        }
        if (hit) {
            level.broadcastEntityEvent(this, (byte) 4);
            playSound(sounds().attack(), silent() ? 0.4f : 1.2f, 0.9f + random.nextFloat() * 0.2f);
        }
        return hit;
    }

    /** Client: countdown for the lashing attack animation. */
    public int attackAnimTicks;

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) attackAnimTicks = 12;
        else super.handleEntityEvent(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && attackAnimTicks > 0) attackAnimTicks--;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;   // played from customServerAiStep, louder and from its body
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sounds().hurt();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return sounds().death();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        float pitch = 0.85f;   // each kind's steps already sound different
        playSound(sounds().step(), silent() ? 0.08f : 0.6f, pitch + random.nextFloat() * 0.3f);
    }

    @Override
    public int getMaxHeadXRot() {
        return 20;
    }

    // ------------------------------------------------------------------ the chase

    /**
     * Runs its prey down on foot. Close by or with a clear route it heads straight for
     * them; otherwise it follows {@link FootRoute} through the maze. It never teleports.
     */
    static final class ChaseGoal extends Goal {
        private static final double SPEED = 1.25;
        private final BacteriaEntity mob;
        private final FootRoute route = new FootRoute();
        private int repath, cooldown;
        private LivingEntity last;
        /** Getting unstuck: where it was a moment ago, and how many checks in a row it hasn't got anywhere. */
        private net.minecraft.world.phys.Vec3 lastSpot;
        private int stuckFor, stuckChecks;

        ChaseGoal(BacteriaEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        private boolean valid(LivingEntity t) {
            return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
        }

        @Override
        public boolean canUse() {
            return valid(mob.getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return valid(mob.getTarget());
        }

        @Override
        public void start() {
            mob.setAggressive(true);
            repath = 0;
        }

        @Override
        public void stop() {
            mob.setAggressive(false);
            mob.getNavigation().stop();
            route.reset();
            last = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            if (target != last) { route.reset(); last = target; }
            mob.getLookControl().setLookAt(target, 30, 30);
            if (cooldown > 0) cooldown--;
            if (cooldown <= 0 && mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target)) {
                mob.doHurtTarget((ServerLevel) mob.level(), target);
                cooldown = mob.variant().attackInterval;
            }
            if (++stuckFor >= 40) {
                stuckFor = 0;
                boolean still = lastSpot != null && mob.position().distanceTo(lastSpot) < 1.0 && mob.distanceToSqr(target) > 9;
                stuckChecks = still ? stuckChecks + 1 : 0;
                lastSpot = mob.position();
                if (still) repath = 0;
            }
            if (--repath > 0) return;
            repath = 8 + mob.getRandom().nextInt(5);
            steer(target);
        }

        private void steer(LivingEntity target) {
            var nav = mob.getNavigation();
            if (mob.distanceToSqr(target) < 9 && mob.hasLineOfSight(target)) {
                nav.moveTo(target, SPEED);
                return;
            }
            Path direct = nav.createPath(target, 0);
            if (direct != null && direct.canReach()) {
                nav.moveTo(direct, SPEED);
                return;
            }
            // the maze is in the way: walk the route, a short stretch at a time (a step at a time when stuck on a corner)
            if (stuckChecks >= 3) {                                    // still stuck: shuffle sideways and try again
                stuckChecks = 0;
                route.reset();
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(mob.getRandom());
                nav.moveTo(mob.getX() + side.getStepX() * 2, mob.getY(), mob.getZ() + side.getStepZ() * 2, SPEED);
                return;
            }
            if (stuckChecks >= 2 && mob.getRandom().nextBoolean()) {           // nothing's working: let vanilla try the direct way
                nav.moveTo(target, SPEED);
                return;
            }
            BlockPos w = route.next((ServerLevel) mob.level(), mob, target, 3, stuckChecks > 0 ? 1 : 10);
            if (w != null && !w.equals(mob.blockPosition())) nav.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, SPEED);
            else if (direct != null) nav.moveTo(direct, SPEED);   // no way through: get as close as it can
        }
    }
}
