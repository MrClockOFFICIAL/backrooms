package net.lal.backrooms.level1;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Ouroboros Sector's workers: smoky black figures with no faces, in dusty overalls and hard hats,
 * forever repairing the place. One pulls a block out of a wall or a pillar, hammers at it, and puts it
 * back exactly as it was; another runs the cutting saw or the welding rig for a while; some work up on
 * the scaffolding. None of it ever gets anywhere.
 *
 * <p>They don't attack. They don't look at you, don't answer, don't notice you at all, and nothing you
 * do to them makes them flinch. But they don't stop for you either: stand in front of one while it's
 * swinging and the swing catches you; get close to a machine while it's running and it cuts or burns
 * you; stand in one's way and it walks straight through you; stand under the scaffolding and something
 * comes down on you.
 */
public class WorkerEntity extends PathfinderMob {
    private enum Mode { IDLE, WALK, WORK, OPERATE }

    private Mode mode = Mode.IDLE;
    private int timer = 20, swingIn, stuck, dropIn;
    private BlockPos job, stand;
    private BlockState held;
    private boolean onScaffold;
    private final Map<UUID, Long> hitAt = new HashMap<>();
    /** Test hooks: how many times each kind of accident has happened, and how many blocks pulled out and put back. */
    public static int swingsLanded, machineHurts, shoves, drops, repairsDone, blocksPulled;

    public WorkerEntity(EntityType<? extends WorkerEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Level1Items.ALLOY_PIPE));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setDropChance(EquipmentSlot.OFFHAND, 0);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    public void putOnScaffold() {
        onScaffold = true;
        dropIn = 100 + random.nextInt(200);
    }

    public boolean onScaffold() {
        return onScaffold;
    }

    public boolean working() {
        return mode == Mode.WORK || mode == Mode.OPERATE || onScaffold;
    }

    // ------------------------------------------------------------------ nothing you do registers

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (source.getEntity() instanceof Player p && random.nextInt(3) == 0)
            p.sendOverlayMessage(Component.literal("It doesn't flinch. It doesn't even look round."));
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    // ------------------------------------------------------------------ the endless job

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (random.nextInt(3) == 0)                                          // smoke coming off it
                level().addParticle(ParticleTypes.SMOKE, getX() + (random.nextDouble() - 0.5) * 0.6, getY() + random.nextDouble() * 1.9,
                        getZ() + (random.nextDouble() - 0.5) * 0.6, 0, 0.01, 0);
            return;
        }
        ServerLevel L = (ServerLevel) level();
        if (onScaffold) {
            scaffoldWork(L);
            return;
        }
        if (!getNavigation().isDone()) shove(L);
        switch (mode) {
            case IDLE -> {
                if (--timer <= 0) pickJob(L);
            }
            case WALK -> {
                if (stand != null && distanceToSqr(Vec3.atBottomCenterOf(stand)) < 1.2) start(L);
                else if (++stuck > 240) idle(40);
                else if (getNavigation().isDone() && stand != null) getNavigation().moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0.8);
            }
            case WORK -> work(L);
            case OPERATE -> operate(L);
        }
    }

    private void idle(int t) {
        mode = Mode.IDLE;
        timer = t;
        job = stand = null;
        stuck = 0;
        getNavigation().stop();
    }

    /** What they take out of walls and put back; never anything that's reinforced, or that somebody put up themselves (facility.Placed). */
    public static boolean repairable(BlockState s) {
        return !net.lal.backrooms.facility.Tough.holds(s) && (s.is(Level1Blocks.PATCHED_WALL) || s.is(Level1Blocks.PATCHED_WALL_2) || s.is(Level1Blocks.CINDER_BLOCK) || s.is(Level1Blocks.INSULATION)
                || s.is(net.lal.backrooms.level1.halls.HallBlocks.SITE_WALL) || s.is(Level1Blocks.PILLAR) || s.is(Level1Blocks.WALL) || s.is(Level1Blocks.WALL_CRACKED));
    }

    private boolean standable(ServerLevel L, BlockPos p) {
        return L.getBlockState(p).isAir() && L.getBlockState(p.above()).isAir() && !L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty()
                && Level1.builder(L).ouroboros(p.getX(), p.getZ());                          // (past the edge of the site they'd be gone, and the block with them)
    }

    private void pickJob(ServerLevel L) {
        double r = random.nextDouble();
        BlockPos at = blockPosition();
        if (r < 0.55) {                                                          // something to take apart, and put back
            for (int t = 0; t < 40; t++) {
                BlockPos q = at.offset(random.nextInt(17) - 8, random.nextInt(3), random.nextInt(17) - 8);
                if (!repairable(L.getBlockState(q)) || net.lal.backrooms.facility.Placed.get(L).has(q)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos s = q.relative(d).atY(at.getY());
                    if (standable(L, s)) {
                        go(q, s, Mode.WORK);
                        return;
                    }
                }
            }
        } else if (r < 0.85) {                                                   // a machine to run
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-12, -1, -12), at.offset(12, 1, 12))) {
                BlockState s = L.getBlockState(q);
                if (!(s.getBlock() instanceof Level1Blocks.Contraption) || s.getValue(Level1Blocks.Contraption.ON)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos st = q.relative(d);
                    if (standable(L, st)) {
                        go(q.immutable(), st, Mode.OPERATE);
                        return;
                    }
                }
            }
        }
        for (int t = 0; t < 10; t++) {                                           // just somewhere else, to work there instead
            BlockPos s = at.offset(random.nextInt(21) - 10, 0, random.nextInt(21) - 10);
            if (standable(L, s)) {
                go(null, s, Mode.IDLE);
                return;
            }
        }
        timer = 40;
    }

    private Mode next;

    private void go(BlockPos target, BlockPos s, Mode then) {
        job = target;
        stand = s;
        next = then;
        mode = Mode.WALK;
        stuck = 0;
        getNavigation().moveTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, 0.8);
    }

    private void start(ServerLevel L) {
        getNavigation().stop();
        if (next == Mode.IDLE || job == null) {
            idle(20 + random.nextInt(60));
            return;
        }
        mode = next;
        timer = mode == Mode.WORK ? 120 + random.nextInt(120) : 160 + random.nextInt(120);
        swingIn = 10;
        if (mode == Mode.WORK) {
            BlockState s = L.getBlockState(job);
            if (!repairable(s)) {
                idle(20);
                return;
            }
            held = s;                                                            // out it comes
            L.setBlock(job, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            L.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), job.getX() + 0.5, job.getY() + 0.5, job.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.05);
            L.playSound(null, job, s.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.0f, 0.8f);
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(s.getBlock().asItem()));
            blocksPulled++;
        } else {
            BlockState s = L.getBlockState(job);
            if (!(s.getBlock() instanceof Level1Blocks.Contraption)) {
                idle(20);
                return;
            }
            L.setBlock(job, s.setValue(Level1Blocks.Contraption.ON, true), Block.UPDATE_ALL);
            SiteNet.machine(L, ((Level1Blocks.Contraption) s.getBlock()).welder() ? SiteKinds.WELDING : SiteKinds.CIRC_SAW, job, timer);
        }
    }

    /** What a hammer sounds like on this: a nail into the fluffy insulation, the sledge or the chisel on the concrete and block. */
    private int hitOn(BlockState s) {
        if (s == null) return SiteKinds.HIT_SLEDGE;
        if (s.is(Level1Blocks.INSULATION)) return SiteKinds.HIT_WOOD;
        return random.nextInt(5) < 2 ? SiteKinds.HIT_SLEDGE : SiteKinds.HIT_CHISEL;
    }

    private void face(BlockPos p) {
        getLookControl().setLookAt(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
        double dx = p.getX() + 0.5 - getX(), dz = p.getZ() + 0.5 - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    private void work(ServerLevel L) {
        face(job);
        if (--swingIn <= 0) {
            swingIn = 14 + random.nextInt(12);
            swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            SiteNet.sound(L, hitOn(held), job, 0.8f + random.nextFloat() * 0.4f);
            L.sendParticles(ParticleTypes.CRIT, job.getX() + 0.5, job.getY() + 0.5, job.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.2);
            swingHazard(L);
        }
        if (--timer <= 0) {
            putBack(L);
            idle(30 + random.nextInt(90));
        }
    }

    /** The block goes back in, exactly as it was. */
    private void putBack(ServerLevel L) {
        if (held != null && job != null) {
            if (L.isLoaded(job) && L.getBlockState(job).isAir()) {
                L.setBlock(job, held, Block.UPDATE_ALL);
                L.playSound(null, job, held.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 0.8f);
                repairsDone++;
            }
            held = null;
            setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    private void operate(ServerLevel L) {
        face(job);
        BlockState s = L.getBlockState(job);
        if (!(s.getBlock() instanceof Level1Blocks.Contraption c)) {
            idle(20);
            return;
        }
        if (timer % 25 == 0) swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        if (timer % 10 == 0)
            for (Player p : L.getEntitiesOfClass(Player.class, new AABB(job).inflate(1.6, 0.5, 1.6), p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
                if (!cooled(p, 20)) continue;
                p.hurtServer(L, L.damageSources().mobAttack(this), 3);
                if (c.welder()) p.igniteForSeconds(2);
                p.sendOverlayMessage(Component.literal(c.welder() ? "The torch's flame licks across you. The welder never looks up." : "The saw's blade catches you. Nobody stops it."));
                machineHurts++;
            }
        if (--timer <= 0) {
            L.setBlock(job, s.setValue(Level1Blocks.Contraption.ON, false), Block.UPDATE_ALL);
            idle(40 + random.nextInt(80));
        }
    }

    private boolean cooled(Player p, int ticks) {
        long now = level().getGameTime();
        Long last = hitAt.get(p.getUUID());
        if (last != null && now - last < ticks) return false;
        hitAt.put(p.getUUID(), now);
        return true;
    }

    /** Whoever's in reach when it swings: right beside or behind it (the backswing), or a little further in front. */
    private void swingHazard(ServerLevel L) {
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        for (Player p : L.getEntitiesOfClass(Player.class, getBoundingBox().inflate(2.2, 0.5, 2.2), p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
            boolean close = to.length() <= 1.8, ahead = to.length() <= 2.4 && to.normalize().dot(look) >= 0.4;   // the backswing too
            if (!close && !ahead || !cooled(p, 15)) continue;
            p.hurtServer(L, L.damageSources().mobAttack(this), 4);
            p.knockback(0.7, -to.x, -to.z, L.damageSources().mobAttack(this), 0);
            p.sendOverlayMessage(Component.literal("Its swing catches you. It never even looks round."));
            swingsLanded++;
        }
    }

    /** Walking to its next job, it goes straight through whoever's in the way. */
    private void shove(ServerLevel L) {
        for (Player p : L.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.45, 0, 0.45), p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            if (!cooled(p, 30)) continue;
            Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
            if (to.lengthSqr() < 1e-4) to = Vec3.directionFromRotation(0, getYRot() + 90);
            p.hurtServer(L, L.damageSources().mobAttack(this), 2);
            p.knockback(1.1, -to.x, -to.z, L.damageSources().mobAttack(this), 0);
            p.sendOverlayMessage(Component.literal("It walks straight through where you're standing, and you go flying."));
            shoves++;
        }
    }

    /** Up on the scaffolding: hammering at the ceiling, and now and then something comes down. */
    private void scaffoldWork(ServerLevel L) {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (--swingIn <= 0) {
            swingIn = 20 + random.nextInt(20);
            swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            SiteNet.sound(L, new int[]{SiteKinds.HIT_PLATE, SiteKinds.HIT_BEAM, SiteKinds.HIT_PIPE}[random.nextInt(3)], blockPosition().above(2), 0.8f + random.nextFloat() * 0.4f);
            L.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.4, getZ(), 5, 0.3, 0.1, 0.3, 0.2);
            swingHazard(L);
        }
        if (--dropIn <= 0) {
            dropIn = 160 + random.nextInt(200);
            SiteNet.sound(L, random.nextInt(4) == 0 ? SiteKinds.TOOL_DROP : SiteKinds.PIPE_DROP, blockPosition(), 0.9f + random.nextFloat() * 0.3f);
            L.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Level1Blocks.CINDER_BLOCK.defaultBlockState()), getX(), getY() - 0.5, getZ(), 16, 0.6, 0.8, 0.6, 0.05);
            AABB below = new AABB(getX() - 2.5, getY() - 6, getZ() - 2.5, getX() + 2.5, getY() - 0.5, getZ() + 2.5);
            for (Player p : L.getEntitiesOfClass(Player.class, below, p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
                p.hurtServer(L, L.damageSources().mobAttack(this), 4);
                p.sendOverlayMessage(Component.literal("Something comes down off the scaffolding: a length of pipe. Nobody looks down."));
                drops++;
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (level() instanceof ServerLevel L) {
            putBack(L);
            if (job != null && L.isLoaded(job)) {
                BlockState s = L.getBlockState(job);
                if (s.getBlock() instanceof Level1Blocks.Contraption && s.getValue(Level1Blocks.Contraption.ON))
                    L.setBlock(job, s.setValue(Level1Blocks.Contraption.ON, false), Block.UPDATE_ALL);
            }
        }
        super.remove(reason);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(Level1Entities.STEP, 0.5f, 0.8f + random.nextFloat() * 0.2f);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    /** Test hooks: set it to work on (or run) this block now, from the spot next to it; walk somewhere; drop something soon. */
    public void forceWork(ServerLevel L, BlockPos target, boolean operate) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos st = target.relative(d).atY(Level1Builder.floorY(Level1Builder.floorOf(target.getY())));
            if (standable(L, st)) {
                snapTo(st.getX() + 0.5, st.getY(), st.getZ() + 0.5, 0, 0);
                job = target;
                stand = st;
                next = operate ? Mode.OPERATE : Mode.WORK;
                start(L);
                return;
            }
        }
    }

    public void walkTo(BlockPos p) {
        go(null, p, Mode.IDLE);
    }

    public void dropSoon() {
        dropIn = 20;
    }

    /** For tests. */
    public String describe() {
        return mode + (onScaffold ? " on scaffold" : "") + " job " + (job == null ? "-" : job.toShortString()) + " held " + held;
    }

    public static List<WorkerEntity> near(ServerLevel L, ServerPlayer p, double r) {
        return L.getEntitiesOfClass(WorkerEntity.class, p.getBoundingBox().inflate(r));
    }
}
