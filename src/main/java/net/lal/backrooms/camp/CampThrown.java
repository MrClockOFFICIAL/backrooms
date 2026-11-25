package net.lal.backrooms.camp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Something thrown or shot from a camp: a ball bearing, a burning road flare, a bottle bomb. Which it is, is the item it carries. */
public class CampThrown extends ThrowableItemProjectile {
    /** Test hook: what the last bomb hurt, and how many. */
    public static int bombHits;

    public CampThrown(EntityType<? extends CampThrown> type, Level level) {
        super(type, level);
    }

    public CampThrown(ServerLevel level, LivingEntity owner, ItemStack stack) {
        super(CampItems.THROWN, owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return CampItems.BALL_BEARINGS;
    }

    private boolean is(Item i) {
        return getItem().is(i);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && is(CampItems.ROAD_FLARE)) {
            level().addParticle(new net.minecraft.core.particles.DustParticleOptions(0xFF3020, 1.2f), getX(), getY(), getZ(), 0, 0, 0);
            if (random.nextInt(2) == 0) level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0.02, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult r) {
        super.onHitEntity(r);
        if (!(level() instanceof ServerLevel server)) return;
        Entity e = r.getEntity();
        if (is(CampItems.BALL_BEARINGS)) e.hurtServer(server, damageSources().thrown(this, getOwner()), 5.0f);
        else if (is(CampItems.ROAD_FLARE)) {
            e.hurtServer(server, damageSources().thrown(this, getOwner()), 2.0f);
            e.igniteForSeconds(4);
        }
    }

    @Override
    protected void onHit(HitResult r) {
        super.onHit(r);
        if (!(level() instanceof ServerLevel server)) return;
        if (is(CampItems.BOTTLE_BOMB)) burst(server);
        else if (is(CampItems.ROAD_FLARE)) land(server, r);
        else {
            server.playSound(null, blockPosition(), CampSounds.PING, SoundSource.PLAYERS, 0.7f, 0.9f + random.nextFloat() * 0.3f);
            if (r.getType() == HitResult.Type.BLOCK && random.nextInt(2) == 0)        // half the time it's still lying there to pick up
                server.addFreshEntity(new ItemEntity(server, getX(), getY(), getZ(), new ItemStack(CampItems.BALL_BEARINGS)));
        }
        discard();
    }

    /** A bang, glass and bolts everywhere: hurts everything within three blocks (more the closer), knocks it back. Breaks nothing. */
    private void burst(ServerLevel server) {
        Vec3 c = position();
        server.playSound(null, blockPosition(), CampSounds.BOMB, SoundSource.PLAYERS, 2.2f, 0.9f + random.nextFloat() * 0.2f);
        server.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 14, 0.6, 0.4, 0.6, 0.02);
        server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.GLASS_BOTTLE), c.x, c.y, c.z, 18, 0.3, 0.3, 0.3, 0.2);
        bombHits = 0;
        for (LivingEntity le : server.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.5))) {
            double d = le.position().distanceTo(c);
            if (d > 3.5) continue;
            float dmg = (float) (9 * (1 - d / 4.5));
            if (le.hurtServer(server, damageSources().explosion(this, getOwner()), dmg)) bombHits++;
            Vec3 k = le.position().subtract(c).normalize().scale(0.6);
            le.push(k.x, 0.3, k.z);
        }
    }

    /** It burns where it lands: on the floor below, wherever it hit. */
    private void land(ServerLevel server, HitResult r) {
        BlockPos at = r instanceof BlockHitResult b ? b.getBlockPos().relative(b.getDirection()) : blockPosition();
        for (int i = 0; i < 6; i++) {
            BlockState s = server.getBlockState(at), below = server.getBlockState(at.below());
            if ((s.isAir() || s.canBeReplaced()) && below.isFaceSturdy(server, at.below(), Direction.UP)) {
                server.setBlockAndUpdate(at, CampGear.FLARE.defaultBlockState().setValue(CampGear.Flare.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
                return;
            }
            at = at.below();
        }
    }
}
