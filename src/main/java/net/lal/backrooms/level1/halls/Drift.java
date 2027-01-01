package net.lal.backrooms.level1.halls;

import java.util.EnumSet;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Halls' distances lie: now and then somebody walking is moved, by a whole step of the grid everything plain in the Halls repeats on ({@link #STEP_X} by
 * {@link #STEP_Z}: pillars, lights, stairwells, walls). It's done only when it can't be seen: every block in view from where they are has to be the same as
 * the one that will be in its place, and lit the same.
 */
public final class Drift {
    private Drift() {}

    /** What the plain Halls repeat on: six pillars one way, two rows of them the other. */
    public static final int STEP_X = 48, STEP_Z = 40;
    /** Every way somebody may be moved. */
    public static final int[][] WAYS = {{STEP_X, 0}, {-STEP_X, 0}, {0, STEP_Z}, {0, -STEP_Z}, {STEP_X, STEP_Z}, {-STEP_X, STEP_Z}, {STEP_X, -STEP_Z}, {-STEP_X, -STEP_Z}};
    /** How far the two views are compared, in blocks: past this it's too dark and hazy to tell. */
    public static final int SIGHT = 80;
    /** Past this, which stain or crack a stretch of plain floor or wall has may differ: at that slant, and in that light, it's a few pixels of grey. */
    private static final int FINE = 28;
    /** How far to the sides of where they're looking (degrees): past the edge of the widest screen. Behind them, only what's near. */
    private static final int SIDE = 80, BEHIND = 12;

    /** How many steps of light (of 15) a wall or a floor may differ by; one more, further off than {@link #FINE}. */
    public static int dim = 0;

    /** Test hooks: how many have been moved, and the first thing that differed the last time it couldn't be done. */
    public static int moves;
    public static String why = "";
    public static long nanos;
    /** The same as {@link #why} and where, for each thread by itself (test hooks). */
    public static final ThreadLocal<String> last = ThreadLocal.withInitial(() -> "");
    public static final ThreadLocal<int[]> where = ThreadLocal.withInitial(() -> new int[3]);
    private static void not(String s, int x, int y, int z) { why = s; last.set(s); where.set(new int[]{x, y, z}); }

    /** Tells somebody's game where they may be moved to in a moment, so that it can be drawn beforehand. */
    public record Soon(int dx, int dy, int dz) implements CustomPacketPayload {
        public static final Type<Soon> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "drift"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Soon> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Soon::dx, ByteBufCodecs.VAR_INT, Soon::dy, ByteBufCodecs.VAR_INT, Soon::dz, Soon::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Whether somebody at {@code eye}, looking {@code yaw}, would see just the same from so far over. */
    public static boolean same(ServerLevel L, ServerPlayer who, Vec3 eye, float yaw, int dx, int dz) {
        long t0 = System.nanoTime();
        try {
            int sees = Math.min(L.getServer().getPlayerList().getViewDistance(), Math.max(2, who.requestedViewDistance())) * 16;
            if (!alike(of(L), of(L), eye, yaw, dx, dz, sees)) return false;
            AABB near = new AABB(eye, eye).inflate(SIGHT, 6, SIGHT);
            for (AABB box : new AABB[]{near, near.move(dx, 0, dz)})                                             // nobody and nothing else about, here or there
                for (Entity e : L.getEntities(who, box, x -> !x.isSpectator())) { why = "not alone: " + e; return false; }
            return true;
        } finally {
            nanos = System.nanoTime() - t0;
        }
    }

    /** What there is somewhere: null where nothing's loaded; and how light it is there. */
    public interface There {
        BlockState at(int x, int y, int z);
        int light(int x, int y, int z);
    }

    /** The world's. */
    public static There of(ServerLevel L) {
        return new There() {
            LevelChunk c;
            final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

            @Override
            public BlockState at(int x, int y, int z) {
                if (c == null || c.getPos().x() != x >> 4 || c.getPos().z() != z >> 4) c = L.getChunkSource().getChunkNow(x >> 4, z >> 4);
                return c == null ? null : c.getBlockState(p.set(x, y, z));
            }

            @Override
            public int light(int x, int y, int z) { return L.getBrightness(LightLayer.BLOCK, p.set(x, y, z)); }
        };
    }

    /** Whether two places look the same from an eye there and one so far over. */
    public static boolean alike(There here, There there, Vec3 eye, float yaw, int dx, int dz) { return alike(here, there, eye, yaw, dx, dz, 0); }

    /** The same, for somebody whose game has only so much around them (blocks; 0: all of it). Moved the way they look, they'd find the far end of a long view not
     * there yet: what they can see has to be loaded already where it'll be seen from next. */
    public static boolean alike(There here, There there, Vec3 eye, float yaw, int dx, int dz, int sees) {
        Look look = new Look(here, there, dx, dz, sees);
        for (int a = -180; a < 180; a++) {
            boolean front = Math.abs(a) <= SIDE;
            if (!front && a % 4 != 0) continue;
            for (int e = -84; e <= 84; e += Math.abs(e) < 16 ? 1 : 4) {                                        // (floor and ceiling are close: only level looks go far)
                if (!front && e % 4 != 0) continue;
                if (!look.along(eye, yaw + a, e, front ? Math.max(SIGHT, sees) : BEHIND)) return false;
            }
        }
        return true;
    }

    /** Two views, followed side by side. */
    private static final class Look {
        final There here, there;
        final int dx, dz, sees;

        Look(There here, There there, int dx, int dz, int sees) { this.sees = sees; this.here = here; this.there = there; this.dx = dx; this.dz = dz; }

        /** Along one line of sight, block by block, to the first that can't be seen through. */
        boolean along(Vec3 eye, float yaw, float up, int far) {
            double cy = Math.cos(Math.toRadians(up)), vx = -Math.sin(Math.toRadians(yaw)) * cy, vy = Math.sin(Math.toRadians(up)), vz = Math.cos(Math.toRadians(yaw)) * cy;
            int x = Mth.floor(eye.x), y = Mth.floor(eye.y), z = Mth.floor(eye.z), px = x, py = y, pz = z;
            int sx = vx > 0 ? 1 : -1, sy = vy > 0 ? 1 : -1, sz = vz > 0 ? 1 : -1;
            double ix = Math.abs(1 / vx), iy = Math.abs(1 / vy), iz = Math.abs(1 / vz);
            double tx = (vx > 0 ? x + 1 - eye.x : eye.x - x) * ix, ty = (vy > 0 ? y + 1 - eye.y : eye.y - y) * iy, tz = (vz > 0 ? z + 1 - eye.z : eye.z - z) * iz;
            boolean first = true;
            double gone = 0;
            while (true) {
                if (sees > 0 && Math.hypot(x + .5 - eye.x + dx, z + .5 - eye.z + dz) > sees - 16 && Math.hypot(x + .5 - eye.x, z + .5 - eye.z) < sees) { not("sees further than what's loaded: " + x + " " + y + " " + z, x, y, z); return false; }
                BlockState a = here.at(x, y, z);
                if (gone > SIGHT) {                                                                             // too far to tell what it is, but not whether it's there
                    if (a == null || a.isSolidRender()) return true;
                    gone = Math.min(tx, Math.min(ty, tz));
                    if (gone > far) return true;
                    if (tx <= ty && tx <= tz) { x += sx; tx += ix; } else if (ty <= tz) { y += sy; ty += iy; } else { z += sz; tz += iz; }
                    continue;
                }
                BlockState b = there.at(x + dx, y, z + dz);
                if (a == null || b == null) { not("not loaded: " + x + " " + y + " " + z, x, y, z); return false; }
                if (a != b && !(gone > FINE && a.getBlock() == b.getBlock() && a.getBlock() instanceof net.lal.backrooms.pipes.PipeBlocks.Thing && a.hasProperty(HallBlocks.V) && a.isSolidRender())) { not(a + " at " + x + " " + y + " " + z + " but " + b + " at " + (x + dx) + " " + y + " " + (z + dz), x, y, z); return false; }
                if (a.isSolidRender()) {
                    int by = first ? 0 : Math.abs(here.light(px, py, pz) - there.light(px + dx, py, pz + dz));
                    if (by > dim + (gone > FINE ? 1 : 0)) { not("lit another way by " + by + (gone > FINE ? ", far off" : ", near") + " at " + px + " " + py + " " + pz, px, py, pz); return false; }
                    return true;
                }
                px = x; py = y; pz = z; first = false; gone = Math.min(tx, Math.min(ty, tz));
                if (tx <= ty && tx <= tz) { if (tx > far) return true; x += sx; tx += ix; }
                else if (ty <= tz) { if (ty > far) return true; y += sy; ty += iy; }
                else { if (tz > far) return true; z += sz; tz += iz; }
            }
        }
    }

    /** Over by so much, still walking and still looking the same way. False: it would have shown. */
    public static boolean shift(ServerPlayer p, int dx, int dz) {
        if (Lifts.in(p)) return false;
        ServerLevel L = p.level();
        if (!same(L, p, p.getEyePosition(), p.getYRot(), dx, dz)) return false;
        double fell = p.fallDistance;
        p.teleportTo(L, dx, 0, dz, EnumSet.allOf(Relative.class), 0, 0, false);    // [links: stays in the level]
        p.fallDistance = fell;
        moves++;
        return true;
    }
}
