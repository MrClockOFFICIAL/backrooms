package net.lal.backrooms.collective;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Wallflower (the Collective's own, very rare): it stands as a block of the wall it's against, or a framed photograph on it,
 * and does nothing at all until someone comes within {@link #WAKE_RANGE} blocks of it or stares at it for {@link #STARE_TICKS}.
 * Then it peels away from the wall, a tall thin grey figure with no face, and goes for them (and its touch can kill, with a
 * jumpscare). Once it has struck, or lost them, it slips out of sight, goes to some other wall at least {@link #HOP} blocks off and
 * becomes a block again; for {@link #REST} ticks it won't ambush the same player. Hitting the disguised block wakes it too.
 * Every number is a [DEFAULT] (the author asked only for: very rare, blends into surroundings, ambusher, can kill, blocks and paintings).
 */
public class WallflowerEntity extends Monster {
    public static final double WAKE_RANGE = 3;
    public static final int STARE_TICKS = 80, REST = 2400, HOP = 24, LOST = 160, GONE = 1200;
    /** Damage per hit; three or four of them kill, and so does the lunge's jumpscare once your health is gone. */
    public static final float DAMAGE = 4;

    /** Forms: standing in the world as a block (invisible itself), crouched (a block that has sprouted legs, creeping while unseen), awake (the tall figure). */
    public static final int HIDDEN = 0, CROUCH = 1, AWAKE = 2;
    private static final EntityDataAccessor<Integer> DATA_FORM = SynchedEntityData.defineId(WallflowerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockState> DATA_BLOCK = SynchedEntityData.defineId(WallflowerEntity.class, EntityDataSerializers.BLOCK_STATE);
    /** The wall it was against: what it unfolds on its back, and the colour it is. */
    private static final EntityDataAccessor<BlockState> DATA_WALL = SynchedEntityData.defineId(WallflowerEntity.class, EntityDataSerializers.BLOCK_STATE);
    /** It takes this long to unfold, and does nothing else till it has [DEFAULT]. */
    public static final int UNFOLD = 26;
    private int unfold = -1;

    /** 0 folded up as it was, 1 standing. */
    public float unfolded(float partial) { return form() != AWAKE ? 0 : net.minecraft.util.Mth.clamp((unfold + partial) / UNFOLD, 0, 1); }

    private boolean up() { return !isDisguised() && unfold >= UNFOLD; }

    public BlockState wall() { return entityData.get(DATA_WALL); }

    private int stare, lost, alone, struckTicks;
    private final java.util.Map<java.util.UUID, Long> rested = new java.util.HashMap<>();
    /** Test hook: how many have woken. */
    public static volatile int woken;

    public WallflowerEntity(EntityType<? extends WallflowerEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.24)                      // a little slower than a sprint: it can be outrun
                .add(Attributes.ATTACK_DAMAGE, DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 20)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_FORM, HIDDEN);
        b.define(DATA_BLOCK, Blocks.AIR.defaultBlockState());
        b.define(DATA_WALL, CollectiveBlocks.CONCRETE.defaultBlockState());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                return up() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return up() && super.canContinueToUse();
            }
        });
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return !isDisguised() && super.canUse();
            }
        });
    }

    public boolean isDisguised() {
        return entityData.get(DATA_FORM) != AWAKE;
    }

    public int form() {
        return entityData.get(DATA_FORM);
    }

    /** What block it is copying (for drawing the crouched block and the one folded out on its back). */
    public BlockState block() {
        return entityData.get(DATA_BLOCK);
    }

    /** The blocks it is standing in as (a copy of the wall, or a framed photograph); removed the moment it wakes. */
    private final java.util.List<BlockPos> placed = new java.util.ArrayList<>();
    private BlockState look = Blocks.AIR.defaultBlockState();

    public java.util.List<BlockPos> placed() {
        return placed;
    }

    /** Becomes a wall: puts the disguise into the world at the spot it stands in. */
    public void setDisguise(Wallflowers.Look l) {
        unplace();
        look = l.state();
        placedIsPhoto = Wallflowers.flat(look);
        entityData.set(DATA_WALL, l.wall());
        for (BlockPos p : l.cells()) {
            level().setBlock(p, look, 3);
            placed.add(p);
        }
        entityData.set(DATA_FORM, HIDDEN);
        entityData.set(DATA_BLOCK, look);
        setInvisible(true);
        setNoAi(false);
        getNavigation().stop();
        setTarget(null);
        stare = 0;
        lost = 0;
        alone = 0;
        struckTicks = 0;
    }

    private void unplace() {
        for (BlockPos p : placed) if (level().getBlockState(p).is(look.getBlock())) level().setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        placed.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide() && reason.shouldDestroy()) unplace();
        super.remove(reason);
    }

    /** Test hook: wake it as if someone had come close. */
    public void wake(ServerPlayer p) {
        if (!isDisguised()) return;
        unplace();
        entityData.set(DATA_FORM, AWAKE);
        setInvisible(false);
        setTarget(p);
        woken++;
        level().playSound(null, blockPosition(), WallflowerSounds.WAKE, SoundSource.HOSTILE, 1.4f, 1f);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isDisguised()) {                                                  // striking it wakes it; it does nothing worse for that
            if (source.getEntity() instanceof ServerPlayer p) wake(p);
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public boolean isPushable() {
        return !isDisguised() && super.isPushable();
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity e) {
        if (!isDisguised()) super.doPush(e);
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return isDisguised() && !(source.getEntity() instanceof Player) || super.isInvulnerableTo(level, source);
    }

    /** Test hook: freezes its behaviour so a still picture can be taken. */
    public static volatile boolean hold;

    /** Test hook: why it will or won't freeze. */
    public String debug(ServerPlayer p) {
        BlockPos c = blockPosition();
        return "watched " + watched((ServerLevel) level()) + " canSee " + canSee(p) + " cell " + c + " air " + level().getBlockState(c).isAir() + "/" + level().getBlockState(c.above()).isAir()
                + " canCreep " + canCreep() + " form " + form() + " noAi " + isNoAi() + " tick " + tickCount + " hold " + hold;
    }

    /** Test hook: becomes a wall again where it stands. */
    public void refreeze() {
        freeze();
    }

    /** Test hook: puts it straight into a form. */
    public void testForm(int f) {
        unplace();
        entityData.set(DATA_FORM, f);
        setInvisible(f == HIDDEN);
    }

    @Override
    public void tick() {
        super.tick();
        if (form() != AWAKE) unfold = 0;
        else if (unfold < 0) unfold = UNFOLD;                               // (it was standing when we first saw it)
        else if (unfold < UNFOLD) unfold++;
        if (hold || !(level() instanceof ServerLevel server)) return;
        gaitSounds();
        if (isDisguised()) {
            tickDisguised(server);
        } else {
            tickAwake(server);
        }
    }

    private double strideDist;
    private net.minecraft.world.phys.Vec3 lastGait;

    /** A footfall every 0.9 blocks walked awake (every 0.5 crouched, short quick steps), and now and then a rattle of loose ribs [ANSWER 16 Dec: new takes tied to each move]. */
    private void gaitSounds() {
        Vec3 now = position();
        if (lastGait != null && form() != 0) {
            double d = Math.hypot(now.x - lastGait.x, now.z - lastGait.z);
            if (d < 2) strideDist += d;
        }
        lastGait = now;
        double every = form() == 1 ? 0.5 : 0.9;
        if (strideDist >= every) {
            strideDist -= every;
            level().playSound(null, getX(), getY(), getZ(), WallflowerSounds.STRIDE, SoundSource.HOSTILE, form() == 1 ? 0.5f : 0.8f, 0.9f + random.nextFloat() * 0.2f);
            if (form() == 2 && random.nextInt(5) == 0)
                level().playSound(null, getX(), getY() + 1.5, getZ(), WallflowerSounds.RATTLE, SoundSource.HOSTILE, 0.5f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    private boolean canCreep() {
        return !placedIsPhoto;
    }

    private boolean placedIsPhoto;

    /** A clear sight line from the player's eyes to the middle of it (only solid, visible blocks get in the way). */
    private boolean canSee(ServerPlayer p) {
        Vec3 from = p.getEyePosition();
        for (double h : new double[] {1.0, 1.8, 0.4}) {                       // chest, head, knees: any one in the clear is enough
            Vec3 to = new Vec3(getX(), getY() + h, getZ());
            var hit = level().clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getLocation().distanceTo(to) < 0.7) return true;
        }
        return false;
    }

    /** Nobody who can see it is looking its way (a wide cone, with a line of sight). */
    private boolean watched(ServerLevel server) {
        for (ServerPlayer p : server.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            Vec3 lk = p.getLookAngle(), to = getBoundingBox().getCenter().subtract(p.getEyePosition());
            double d = to.length();
            if (d < 40 && d > 0.1 && lk.dot(to.scale(1 / d)) > 0.55 && canSee(p)) return true;
        }
        return false;
    }

    /** Crouches out of the wall: the world block goes and it shows as a block on legs. */
    private void crouch() {
        unplace();
        entityData.set(DATA_FORM, CROUCH);
        setInvisible(false);
        level().playSound(null, blockPosition(), WallflowerSounds.STEP, SoundSource.HOSTILE, 0.8f, 1f);
    }

    /** Freezes back into the wall where it stands, if the two cells are free. */
    private void freeze() {
        BlockPos p = blockPosition();
        boolean tall = look.isCollisionShapeFullBlock(level(), p);
        if (!level().getBlockState(p).isAir() || tall && !level().getBlockState(p.above()).isAir()) return;
        var facing = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
        Player near = level().getNearestPlayer(this, 40);
        if (!tall && near != null && look.hasProperty(facing))                    // a chair always turns out to be facing you
            look = look.setValue(facing, Direction.getApproximateNearest(near.getX() - getX(), 0, near.getZ() - getZ()));
        getNavigation().stop();
        setDeltaMovement(0, 0, 0);
        snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, getYRot(), 0);
        setDisguise(new Wallflowers.Look(look, tall ? java.util.List.of(p, p.above()) : java.util.List.of(p), wall()));
    }

    private void tickDisguised(ServerLevel server) {
        if (form() == HIDDEN) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        ServerPlayer nearest = null;
        double best = 1e9;
        for (ServerPlayer p : server.players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            double d = p.distanceToSqr(this);
            if (d < best) { best = d; nearest = p; }
        }
        if (nearest == null || best > 64 * 64) {
            if (++alone > GONE) discard();
            return;
        }
        alone = 0;
        Long until = rested.get(nearest.getUUID());
        if (until != null && server.getGameTime() < until) return;           // it has just had them: leave them be a while
        if (best <= WAKE_RANGE * WAKE_RANGE) {
            wake(nearest);
            return;
        }
        // a faint dry click as you pass within six blocks: the tell
        if (best < 36 && tickCount % 60 == 0 && random.nextInt(3) == 0) level().playSound(null, blockPosition(), WallflowerSounds.TELL, SoundSource.BLOCKS, 0.4f, 1f);
        // staring: looking at it for four seconds
        Vec3 look = nearest.getLookAngle(), to = getBoundingBox().getCenter().subtract(nearest.getEyePosition());
        double dist = to.length();
        boolean looking = dist < 14 && dist > 0.1 && look.dot(to.scale(1 / dist)) > 0.985 && canSee(nearest);
        if (form() == HIDDEN) for (BlockPos p : placed) if (!level().getBlockState(p).is(this.look.getBlock())) { wake(nearest); return; }
        // creeping: a pillar of wall crouches out and shuffles toward the nearest player while nobody is looking, and freezes the moment someone does
        if (canCreep() && best < 26 * 26) {
            boolean seen = watched(server);
            if (form() == HIDDEN && !seen && tickCount % 20 == 0) crouch();
            else if (form() == CROUCH && seen) freeze();
            else if (form() == CROUCH && tickCount % 10 == 0) getNavigation().moveTo(nearest, 0.45);
        } else if (form() == CROUCH) {
            freeze();
        }
        stare = looking ? stare + 1 : Math.max(0, stare - 2);
        if (stare >= STARE_TICKS) wake(nearest);
    }

    private void tickAwake(ServerLevel server) {
        if (!up()) { getNavigation().stop(); return; }
        var t = getTarget();
        if (t instanceof ServerPlayer p && (!p.isAlive() || p.isSpectator() || p.isCreative())) t = null;
        if (t != null && Collective.inFirstRoom(server, t.blockPosition())) { setTarget(null); t = null; lost = LOST; }
        if (t != null && hasLineOfSight(t) && distanceToSqr(t) < 30 * 30) lost = 0;
        else lost++;
        if (t != null) net.lal.backrooms.achieve.Hunts.after(this, "wallflower", t);
        if (struckTicks > 0) struckTicks--;
        // it has struck, or lost them: slip away and become a wall again, when nobody is looking
        boolean retreat = struckTicks == 0 && hasStruck || lost > LOST;
        if (retreat && !seenByAnyone(server)) hide(server, t instanceof ServerPlayer sp ? sp : null);
    }

    private boolean hasStruck;

    @Override
    public boolean doHurtTarget(ServerLevel level, net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) {
            hasStruck = true;
            struckTicks = 40;                                                  // a moment to flee in, before it goes
            level.playSound(null, blockPosition(), WallflowerSounds.STRIKE, SoundSource.HOSTILE, 1.2f, 1f);
        }
        return hit;
    }

    private boolean seenByAnyone(ServerLevel server) {
        for (ServerPlayer p : server.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            Vec3 look = p.getLookAngle(), to = getBoundingBox().getCenter().subtract(p.getEyePosition());
            double d = to.length();
            if (d < 48 && d > 0.1 && look.dot(to.scale(1 / d)) > 0.35 && canSee(p)) return true;
        }
        return false;
    }

    private void hide(ServerLevel server, ServerPlayer from) {
        Wallflowers.Look l = Wallflowers.find(server, blockPosition(), HOP, HOP + 24, random);
        if (l == null) return;
        if (from != null) rested.put(from.getUUID(), server.getGameTime() + REST);
        BlockPos at = l.cells().get(0);
        snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
        hasStruck = false;
        setDisguise(l);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Form", form());
        out.putBoolean("Photo", placedIsPhoto);
        out.store("Look", BlockState.CODEC, look);
        out.store("Wall", BlockState.CODEC, wall());
        out.putInt("N", placed.size());
        for (int i = 0; i < placed.size(); i++) out.putLong("P" + i, placed.get(i).asLong());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(DATA_FORM, in.getIntOr("Form", HIDDEN));
        placedIsPhoto = in.getBooleanOr("Photo", false);
        in.read("Look", BlockState.CODEC).ifPresent(s -> look = s);
        in.read("Wall", BlockState.CODEC).ifPresent(s -> entityData.set(DATA_WALL, s));
        placed.clear();
        for (int i = 0, n = in.getIntOr("N", 0); i < n; i++) placed.add(BlockPos.of(in.getLongOr("P" + i, 0L)));
        setInvisible(form() == HIDDEN);
        entityData.set(DATA_BLOCK, look);
    }
}
