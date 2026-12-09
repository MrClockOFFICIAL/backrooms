package net.lal.backrooms.clock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.OosnaDen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The Clock Dimension (backrooms:clock), 9 Dec, from the author's brief: a flat plane of grey cement with walking, three-dimensional
 * clock guys on it (drawn after the author's sketch: {@link ClockManEntity}). Reached by the crack that Shielded Anomalous Alloy leaves
 * when it is broken ({@link ClockBlocks}); one crack stands where you arrive, and it leads back to where you came in (or Oosna's den).
 * This first version is only the plane and the wandering clock guys; it will be developed in update 1.1.01 or 1.2 (the author).
 */
public final class ClockDimension {
    private ClockDimension() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock"));
    /** The floor's top is at y 63 (the flat generator in data/backrooms/dimension/clock.json); you land on it. */
    public static final int FLOOR_Y = 64;
    public static final int WANT = 7, SPAWN_MIN = 14, SPAWN_MAX = 34, FORGET = 90;
    /** Where you came from: "dimension|x|y|z". */
    public static final AttachmentType<String> RETURN = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_return"), b -> b.persistent(Codec.STRING));
    /** Test hook: no building in the background. */
    public static volatile boolean pauseBuilding;
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    public static ServerLevel level(MinecraftServer s) {
        return s.getLevel(KEY);
    }

    public static void init() {
        ClockBlocks.init();
        ClockMen.init();
        ServerTickEvents.END_SERVER_TICK.register(ClockDimension::tick);
    }

    public static BlockPos arrival() {
        return new BlockPos(0, FLOOR_Y, 0);
    }

    public static BlockPos returnCrack() {
        return new BlockPos(0, FLOOR_Y, 5);
    }

    /** A player has walked into a crack: in the Clock Dimension it takes them home, anywhere else it takes them in. */
    public static void step(ServerPlayer p, ServerLevel from, BlockPos crack) {
        long now = from.getGameTime();
        Long last = COOLDOWN.get(p.getUUID());
        if (last != null && now - last < 60) return;
        COOLDOWN.put(p.getUUID(), now);
        if (from.dimension() == KEY) leave(p);
        else enter(p, from, crack);
    }

    public static void enter(ServerPlayer p, ServerLevel from, BlockPos crack) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return;
        p.setAttached(RETURN, from.dimension().identifier() + "|" + crack.getX() + "|" + crack.getY() + "|" + crack.getZ());
        L.getChunk(0, 0);
        L.getChunk(0, 1);
        BlockPos rc = returnCrack();
        if (!L.getBlockState(rc).is(ClockBlocks.CLOCK_CRACK)) L.setBlock(rc, ClockBlocks.CLOCK_CRACK.defaultBlockState(), 3);
        COOLDOWN.put(p.getUUID(), L.getGameTime());
        p.teleportTo(L, 0.5, FLOOR_Y, 0.5, java.util.Set.of(), 180f, 0f, false);
    }

    /** Out of the Clock Dimension: to where the player came in, or to Oosna's den if that is not known. */
    public static void leave(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        String rp = p.getAttached(RETURN);
        ServerLevel to = null;
        BlockPos at = null;
        if (rp != null) {
            String[] a = rp.split("\\|");
            to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(a[0])));
            if (to != null) at = new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
        }
        if (to == null || to.dimension() == KEY) {
            to = Lattice.level(server);
            if (to == null) to = server.overworld();
            else at = OosnaDen.doorSpot(to.getSeed());
        }
        if (at == null) at = to.getRespawnData().pos();
        BlockPos spot = freeSpot(to, at);
        COOLDOWN.put(p.getUUID(), to.getGameTime());
        p.teleportTo(to, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0f, false);
    }

    /** A place to stand near the crack you came through (not inside it): two blocks of room and something under the feet. */
    static BlockPos freeSpot(ServerLevel L, BlockPos near) {
        for (int r = 1; r <= 3; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy = 0; dy >= -1; dy--) {
                        BlockPos f = near.offset(dx, dy, dz);
                        if (L.getBlockState(f).getCollisionShape(L, f).isEmpty() && L.getBlockState(f.above()).getCollisionShape(L, f.above()).isEmpty()
                                && !L.getBlockState(f.below()).getCollisionShape(L, f.below()).isEmpty() && !L.getBlockState(f).is(ClockBlocks.CLOCK_CRACK))
                            return f;
                    }
                }
        return near;
    }

    private static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        if (!pauseBuilding) for (ServerPlayer p : L.players()) if (!p.isSpectator()) Suburb.ensure(L, p, 1);
        if (L.getGameTime() % 40 != 0) return;
        // a handful of clock guys wander the plane near each player; ones left far behind are forgotten
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            AABB box = p.getBoundingBox().inflate(SPAWN_MAX + 10, 20, SPAWN_MAX + 10);
            var near = L.getEntitiesOfClass(ClockManEntity.class, box);
            if (near.size() < WANT) {
                double ang = L.getRandom().nextDouble() * Math.PI * 2, d = SPAWN_MIN + L.getRandom().nextDouble() * (SPAWN_MAX - SPAWN_MIN);
                int x = (int) Math.floor(p.getX() + Math.cos(ang) * d), z = (int) Math.floor(p.getZ() + Math.sin(ang) * d);
                L.getChunk(x >> 4, z >> 4);
                ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.NATURAL);
                if (e != null) {
                    e.setJob(Occupation.byId(L.getRandom().nextInt(Occupation.values().length)));
                    e.setPos(x + 0.5, FLOOR_Y, z + 0.5);
                    e.setYRot(L.getRandom().nextFloat() * 360f);
                    L.addFreshEntity(e);
                }
            }
        }
        for (ClockManEntity e : L.getEntities(ClockMen.TYPE, c -> true)) {
            boolean any = false;
            for (ServerPlayer p : L.players()) if (p.distanceToSqr(e) < FORGET * FORGET) { any = true; break; }
            if (!any) e.discard();
        }
    }
}
