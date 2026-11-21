package net.lal.backrooms.potholes;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.block.Block;

/**
 * The Potholes' dust storm. Every few minutes the air goes still, and a roar starts up far off: a
 * dust storm is coming. Half a minute later a wall of dust appears at one edge of the lot and rolls
 * right across it, a few hundred blocks thick, at about 25 blocks a second. Caught out in it, the
 * grit strips you away in about five seconds. The only shelter: down in a deep pothole (at least
 * {@link #DEEP} blocks below the lot), or inside a hollow obelisk.
 */
public final class DustStorm {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_storm"));
    /** How far down a pothole you have to be, below where you'd stand on the lot. */
    public static final int DEEP = 4;
    /** How long the warning lasts, how fast the front comes (blocks a tick), how thick the storm is. */
    public static final int WARNING_TICKS = 600, THICKNESS = 420, MARGIN = 300;
    public static final float SPEED = 1.25f;
    /** Ticks between storms (from the end of one to the warning of the next). */
    public static final int GAP_MIN = 3600, GAP_MAX = 7200;
    /** Damage every 10 ticks, out in it. */
    public static final float DAMAGE_PER_HALF_SECOND = 2.5f;

    public enum Phase { NONE, WARNING, ROLLING }

    private static Phase phase = Phase.NONE;
    private static long next = -1, phaseStart;
    private static Direction dir = Direction.EAST;
    /** Test hooks. */
    public static volatile boolean disabled;
    public static int stormsStarted;

    private DustStorm() {}

    /** The wall of dust, as a thing in the world (see {@link DustWallEntity}). */
    public static final net.minecraft.world.entity.EntityType<DustWallEntity> WALL = net.minecraft.core.Registry.register(
            net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
            ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_wall")),
            net.minecraft.world.entity.EntityType.Builder.<DustWallEntity>of(DustWallEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1, 1).noSave().noSummon().clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_wall"))));
    private static final java.util.Map<java.util.UUID, DustWallEntity> walls = new java.util.HashMap<>();

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(StormPayload.TYPE, StormPayload.CODEC);
    }

    /** Keeps each player's wall of dust where the storm's front is, level with them sideways. */
    private static void moveWalls(ServerLevel level, float front) {
        for (ServerPlayer p : level.players()) {
            float dist = along(p.blockPosition()) + (float) (along(p) - Math.floor(along(p))) - front;
            if (dist > 900 || dist < -60) {
                DustWallEntity w = walls.remove(p.getUUID());
                if (w != null) w.discard();
                continue;
            }
            DustWallEntity w = walls.get(p.getUUID());
            if (w == null || w.isRemoved() || w.level() != level) {
                w = WALL.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
                if (w == null) continue;
                w.owner = p.getUUID();
                walls.put(p.getUUID(), w);
                place(w, p, dist);
                level.addFreshEntity(w);
            } else place(w, p, dist);
            w.touched = level.getGameTime();
        }
    }

    private static void place(DustWallEntity w, ServerPlayer p, float dist) {
        float k = (float) Math.max(-DustWallEntity.NEAR, Math.min(DustWallEntity.NEAR, dist));
        double x = p.getX() - dir.getStepX() * k, z = p.getZ() - dir.getStepZ() * k;
        w.setPos(x, PotholesGenerator.FLOOR_Y + 1, z);
        w.setYRot(dir.toYRot());
        w.set(dist - k, dir.get2DDataValue());
    }

    /** Along the storm's way, to the fraction of a block. */
    static double along(ServerPlayer p) {
        double lx = p.getX() - Math.floorDiv(p.getBlockX(), PotholesGenerator.SPACING) * (double) PotholesGenerator.SPACING, lz = p.getZ();
        return switch (dir) {
            case EAST -> lx;
            case WEST -> PotholesGenerator.SIZE - lx;
            case SOUTH -> lz;
            default -> PotholesGenerator.SIZE - lz;
        };
    }

    public static Phase phase() {
        return phase;
    }

    /** Starts the warning now (operators' /backrooms storm, and tests). */
    public static void start(ServerLevel level, Direction from) {
        phase = Phase.WARNING;
        phaseStart = level.getGameTime();
        dir = from.getOpposite();
        stormsStarted++;
        for (ServerPlayer p : level.players()) {
            level.playSound(null, p.blockPosition(), LevelSounds.STORM_WARNING, SoundSource.AMBIENT, 3.0f, 0.9f);
            p.sendSystemMessage(Component.literal("The air goes still. Far off to the " + from.getName() + ", a roar: a dust storm is coming. Get down into a deep pothole, or inside an obelisk!"));
        }
    }

    /** Test hook: the storm rolling, its front this far short of {@code at} (coming from {@code from}). */
    public static void placeFront(ServerLevel level, BlockPos at, Direction from, float distance) {
        dir = from.getOpposite();
        phase = Phase.ROLLING;
        phaseStart = level.getGameTime() - WARNING_TICKS - (long) ((along(at) - distance + MARGIN) / SPEED);
    }

    /** Ends any storm now. */
    public static void stop(ServerLevel level) {
        phase = Phase.NONE;
        walls.values().forEach(DustWallEntity::discard);
        walls.clear();
        next = level.getGameTime() + GAP_MIN;
        for (ServerPlayer p : level.players()) ServerPlayNetworking.send(p, new StormPayload(0, 999, 0, 0, false));
    }

    /** How far the front has travelled across a Potholes (from its starting edge, along the storm's way). */
    static float front(long now) {
        return -MARGIN + SPEED * (now - phaseStart - WARNING_TICKS);
    }

    /** How far along the storm's way this spot is, in its Potholes (0 at the edge it comes from). */
    static float along(BlockPos p) {
        int lx = Math.floorMod(p.getX(), PotholesGenerator.SPACING), lz = p.getZ();
        return switch (dir) {
            case EAST -> lx;
            case WEST -> PotholesGenerator.SIZE - lx;
            case SOUTH -> lz;
            default -> PotholesGenerator.SIZE - lz;
        };
    }

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(PotholesData.DIMENSION);
        if (level == null || level.players().isEmpty()) return;
        long now = level.getGameTime();
        RandomSource r = level.getRandom();
        if (phase == Phase.NONE) {
            if (disabled) return;
            if (next < 0) next = now + GAP_MIN + r.nextInt(GAP_MAX - GAP_MIN);
            if (now >= next) start(level, Direction.Plane.HORIZONTAL.getRandomDirection(r));
            return;
        }
        if (phase == Phase.WARNING && now - phaseStart >= WARNING_TICKS) {
            phase = Phase.ROLLING;
            for (ServerPlayer p : level.players()) p.sendSystemMessage(Component.literal("The dust storm is here, rolling in from the " + dir.getOpposite().getName() + "."));
        }
        float front = front(now);
        if (phase == Phase.ROLLING) moveWalls(level, front);
        if (phase == Phase.ROLLING && front - THICKNESS > PotholesGenerator.SIZE + MARGIN) {
            phase = Phase.NONE;
            next = now + GAP_MIN + r.nextInt(GAP_MAX - GAP_MIN);
            for (ServerPlayer p : level.players()) {
                p.sendSystemMessage(Component.literal("The roar dies away. The dust settles, grey on everything."));
                ServerPlayNetworking.send(p, new StormPayload(0, 999, 0, 0, false));
            }
            return;
        }
        if (now % 10 != 0) return;
        DamageSource dust = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE));
        for (ServerPlayer p : level.players()) {
            float a = along(p.blockPosition());
            float dist = phase == Phase.ROLLING ? a - front : 999;
            boolean inside = phase == Phase.ROLLING && dist <= 0 && dist > -THICKNESS;
            boolean safe = sheltered(level, p.blockPosition());
            ServerPlayNetworking.send(p, new StormPayload(phase.ordinal(), inside ? Math.max(-THICKNESS, dist) : dist, dir.getStepX(), dir.getStepZ(), safe));
            if (inside && !safe && !p.isCreative() && !p.isSpectator()) {
                p.hurtServer(level, dust, DAMAGE_PER_HALF_SECOND);              // (in the bypasses_cooldown tag: the grit does not let up)
            }
        }
    }

    /** Down in a deep pothole, or inside an obelisk (obelisk stone on every side close by, and over your head). */
    public static boolean sheltered(ServerLevel level, BlockPos at) {
        if (at.getY() <= PotholesGenerator.FLOOR_Y + 1 - DEEP) return true;
        BlockPos eye = at.above();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            boolean wall = false;
            for (int k = 1; k <= 8 && !wall; k++) {
                Block b = level.getBlockState(eye.relative(d, k)).getBlock();
                if (b == BackroomsMod.POTHOLES_OBELISK || b == BackroomsMod.POTHOLES_OBELISK_INNER) wall = true;
                else if (!level.getBlockState(eye.relative(d, k)).isAir() && !level.getBlockState(eye.relative(d, k)).getCollisionShape(level, eye.relative(d, k)).isEmpty()) break;
            }
            if (!wall) return false;
        }
        for (int k = 1; k <= 60; k++) {
            Block b = level.getBlockState(eye.above(k)).getBlock();
            if (b == BackroomsMod.POTHOLES_OBELISK || b == BackroomsMod.POTHOLES_OBELISK_INNER) return true;
        }
        return false;
    }

    public static void clear() {
        walls.clear();
        phase = Phase.NONE;
        next = -1;
    }
}
