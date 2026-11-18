package net.lal.backrooms.bacteria;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.minecraft.core.BlockPos;
import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.lal.backrooms.momo.ai.PlayerObservation;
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
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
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
 */
public class BacteriaEntity extends Monster {
    private int lightTimer = 20, ambientTimer = 40, aloneTicks, idleTicks;
    private boolean screeched;
    private int stuckTicks;
    private double bestDistance = Double.MAX_VALUE;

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
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** Spawned for a player: it already knows where they are. */
    public void hunt(Player player) {
        setTarget(player);
    }

    @Override
    public void setTarget(LivingEntity target) {
        LivingEntity before = getTarget();
        super.setTarget(target);
        if (target != null && before == null && !level().isClientSide() && !screeched) {
            screeched = true;
            playSound(BacteriaSounds.SCREECH, 2.0f, 0.9f + random.nextFloat() * 0.2f);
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
        idleTicks = getTarget() == null ? idleTicks + 1 : 0;
        if (aloneTicks > 600 || idleTicks > 2400) {
            discard();
            return;
        }
        // stuck behind the maze while chasing, and nobody can see it: it reappears closer
        if (getTarget() instanceof ServerPlayer prey && prey.isAlive()) {
            double d = distanceTo(prey);
            if (d < bestDistance - 1.5) { bestDistance = d; stuckTicks = 0; }
            else stuckTicks++;
            if (stuckTicks > 80 && d > 3 && !hasLineOfSight(prey) && !PlayerObservation.couldSee(prey, position().add(0, 2.5, 0), 64)) {
                BlockPos closer = LurkPointFinder.hiddenNearby(level, prey, 5, 14, 3, random);
                if (closer != null) {
                    getNavigation().stop();
                    teleportTo(closer.getX() + 0.5, closer.getY(), closer.getZ() + 0.5);
                }
                stuckTicks = 0;
                bestDistance = distanceTo(prey);
            }
        } else {
            stuckTicks = 0;
            bestDistance = Double.MAX_VALUE;
        }

        if (near != null && distanceTo(near) < 40) {
            if (--lightTimer <= 0) {
                lightTimer = cfg.lightFlickerIntervalTicks / 2 + random.nextInt(Math.max(1, cfg.lightFlickerIntervalTicks));
                disturbLights(level);
            }
            if (--ambientTimer <= 0) {
                ambientTimer = cfg.ambientSoundIntervalTicks / 2 + random.nextInt(Math.max(1, cfg.ambientSoundIntervalTicks));
                level.playSound(null, getX(), getY() + 2.5, getZ(), BacteriaSounds.AMBIENT, SoundSource.HOSTILE,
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
        if (hit) {
            level.broadcastEntityEvent(this, (byte) 4);
            playSound(BacteriaSounds.ATTACK, 1.2f, 0.9f + random.nextFloat() * 0.2f);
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
        return BacteriaSounds.HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BacteriaSounds.DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(BacteriaSounds.STEP, 0.6f, 0.8f + random.nextFloat() * 0.3f);
    }

    @Override
    public int getMaxHeadXRot() {
        return 20;
    }
}
