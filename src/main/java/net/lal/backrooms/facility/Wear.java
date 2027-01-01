package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What reinforced blocks and doors have been through: dents, claw marks and scorching. Only to look at; it never weakens them, and a steel ingot puts it
 * right. Kept with the chunk as one whole number for each marked face: where it is in the chunk (20 bits), which way it faces (3), and how bad each kind
 * is (2 each, nothing to 3). So a mark is four bytes, there are {@link #MOST} to a chunk at most, and a chunk without any has nothing.
 */
public final class Wear {
    private Wear() {}

    public static final int DENT = 0, SCRATCH = 1, SCORCH = 2, WORST = 3, MOST = 256;

    public static final AttachmentType<List<Integer>> MARKS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "wear"),
            b -> b.persistent(Codec.INT.listOf()).syncWith(ByteBufCodecs.INT.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all()));

    // ---- a mark's number
    private static int at(BlockPos p, Direction f) { return (p.getX() & 15) | (p.getZ() & 15) << 4 | (p.getY() + 2048 & 4095) << 8 | f.ordinal() << 20; }
    public static BlockPos pos(int m, int cx, int cz) { return new BlockPos((cx << 4) + (m & 15), (m >> 8 & 4095) - 2048, (cz << 4) + (m >> 4 & 15)); }
    public static Direction face(int m) { return Direction.values()[Math.min(5, m >> 20 & 7)]; }
    public static int stage(int m, int kind) { return m >> 23 + kind * 2 & 3; }
    private static final int WHERE = (1 << 23) - 1;

    /** Whether a block shows what it's been through: the mod's own of either tier. */
    public static boolean shows(BlockState s) { return Tough.holds(s) && BackroomsMod.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace()); }

    /** The marks on one face, or 0. */
    public static int on(net.minecraft.world.level.Level L, BlockPos p, Direction f) {
        List<Integer> l = L.getChunkAt(p).getAttached(MARKS);
        if (l != null) for (int m : l) if ((m & WHERE) == at(p, f)) return m;
        return 0;
    }

    /** Makes a face worse by so much. */
    public static void mark(ServerLevel L, BlockPos p, Direction f, int kind, int more) {
        if (!FacilityConfig.get().wear || !L.isLoaded(p) || !shows(L.getBlockState(p))) return;
        LevelChunk c = L.getChunkAt(p);
        List<Integer> l = new ArrayList<>(c.getAttachedOrElse(MARKS, List.of()));
        int w = at(p, f), i = 0;
        while (i < l.size() && (l.get(i) & WHERE) != w) i++;
        int m = i < l.size() ? l.get(i) : w, n = Math.min(WORST, stage(m, kind) + more);
        if (n == stage(m, kind)) return;
        m = m & ~(3 << 23 + kind * 2) | n << 23 + kind * 2;
        if (i < l.size()) l.set(i, m); else { if (l.size() >= MOST) l.removeFirst(); l.add(m); }                    // (the oldest goes)
        c.setAttached(MARKS, List.copyOf(l));
    }

    /** Puts a block right (all of a door, if it's one). Whether there was anything to do. */
    public static boolean mend(ServerLevel L, BlockPos p) {
        List<BlockPos> all = List.of(p);
        if (L.getBlockState(p).getBlock() instanceof DoorBlock && DoorBlock.door(L, p, L.getBlockState(p)) instanceof DoorEntity d) all = DoorBlock.cells(d.getBlockPos(), d.facing(), d.kind());
        boolean did = false;
        for (BlockPos q : all) {
            LevelChunk c = L.getChunkAt(q);
            List<Integer> l = c.getAttached(MARKS);
            if (l == null) continue;
            List<Integer> n = l.stream().filter(m -> !pos(m, c.getPos().x(), c.getPos().z()).equals(q)).toList();
            if (n.size() == l.size()) continue;
            did = true;
            if (n.isEmpty()) c.removeAttached(MARKS); else c.setAttached(MARKS, n);
        }
        return did;
    }

    /** Something went off here: what faces it is blackened, the nearer the worse. */
    public static void blast(ServerLevel L, Vec3 c, float r) {
        if (!FacilityConfig.get().wear) return;
        int n = Math.min(6, (int) Math.ceil(r)), left = 96;
        BlockPos o = BlockPos.containing(c);
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-n, -n, -n), o.offset(n, n, n))) if (L.isLoaded(p) && shows(L.getBlockState(p))) all.add(p.immutable());
        all.sort(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(c)));                                   // the nearest first
        for (BlockPos p : all) {
            if (!L.isLoaded(p) || p.distToCenterSqr(c) > r * r || !shows(L.getBlockState(p))) continue;
            for (Direction f : Direction.values()) {
                Vec3 m = Vec3.atCenterOf(p).relative(f, .51);
                if (c.subtract(m).dot(Vec3.atLowerCornerOf(f.getUnitVec3i())) <= .05 || L.getBlockState(p.relative(f)).isCollisionShapeFullBlock(L, p.relative(f))) continue;
                if (left-- <= 0) return;
                BlockHitResult h = L.clip(new ClipContext(c, m, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if (h.getType() == HitResult.Type.MISS || h.getBlockPos().equals(p)) mark(L, p.immutable(), f, SCORCH, m.distanceTo(c) < r * .45 ? 2 : 1);
            }
        }
    }

    // ---- creatures that try, and don't get through ---------------------------------------------------------------------------------

    private static final Map<Entity, Long> NEXT = new WeakHashMap<>();
    /** Blocks showing cracks: they heal. {when it was, how bad} */
    private static final Map<ServerLevel, Map<BlockPos, long[]>> CRACKED = new WeakHashMap<>();
    /** Test hook: how often something has hit one. */
    public static int hits;

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Wear::tick);
    }

    private static void tick(MinecraftServer s) {
        int now = s.getTickCount();
        if (now % 4 == 0) heal();
        if (now % 5 != 1) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            for (Mob e : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12), e -> e.isAlive() && Tough.creature(e) && after(e, p))) tries((ServerLevel) p.level(), e, p);
        }
    }

    private static boolean after(Mob e, ServerPlayer p) { return e.getTarget() == p || e instanceof MomoEntity m && m.targetPlayer() == p && m.brainState() == net.lal.backrooms.momo.ai.MomoState.HUNTING || e instanceof net.lal.backrooms.lattice.OosnaEntity o && o.hunting; }

    /** It wants somebody on the far side of something it can't get through: every so often it has a go at it. Momo waits at a door, and only seldom hits a wall. */
    private static void tries(ServerLevel L, Mob e, ServerPlayer p) {
        long now = L.getGameTime(), next = NEXT.getOrDefault(e, 0L);
        if (now < next) return;
        Vec3 a = e.position().add(0, Math.min(e.getBbHeight() * .7, 2), 0);
        BlockHitResult h = L.clip(new ClipContext(a, p.position().add(0, .9, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        if (h.getType() == HitResult.Type.MISS || h.getLocation().distanceTo(a) > e.getBbWidth() * .7 + 1.4) return;
        BlockState s = L.getBlockState(h.getBlockPos());
        if (!shows(s)) return;
        boolean momo = e instanceof MomoEntity;
        if (momo && s.getBlock() instanceof DoorBlock) return;
        if (next == 0 && momo) { NEXT.put(e, now + 200 + L.getRandom().nextInt(300)); return; }
        NEXT.put(e, now + (momo ? 400 + L.getRandom().nextInt(500) : 25 + L.getRandom().nextInt(50)));
        e.swingAndResetAttackStrength(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        struck(L, h.getBlockPos(), h.getDirection(), h.getLocation(), e.getBbHeight() < 2.2 || momo);
    }

    /** A blow that did nothing, but nearly: dust, cracks for a moment, a mark. */
    public static void struck(ServerLevel L, BlockPos p, Direction f, Vec3 at, boolean claws) {
        hits++;
        BlockState s = L.getBlockState(p);
        Facility.sound(L, at, s.getBlock() instanceof DoorBlock ? "struck_door" : s.getSoundType() == DoorSounds.GLASS ? "struck_glass" : (s.getSoundType() == DoorSounds.STEEL || s.getSoundType() == DoorSounds.GRATING) ? "struck_metal" : "struck_stone", 1);
        BlockState dust = s.getBlock() instanceof DoorBlock ? Reinforced.PLATE.defaultBlockState() : s;
        L.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dust), at.x + f.getStepX() * .1, at.y, at.z + f.getStepZ() * .1, 14, .25, .25, .25, .05);
        L.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, dust), p.getX() + .5 + f.getStepX() * .55, p.getY() + 1, p.getZ() + .5 + f.getStepZ() * .55, 5, .3, .1, .3, 0);
        if (ReinforcedConfig.get().failedCracks && !(s.getBlock() instanceof DoorBlock)) {
            var m = CRACKED.computeIfAbsent(L, k -> new java.util.HashMap<>());
            long[] c = m.computeIfAbsent(p.immutable(), k -> new long[2]);
            c[0] = L.getGameTime();
            c[1] = Math.min(8, c[1] + 4);
            L.destroyBlockProgress(id(p), p, (int) c[1]);
        }
        if (L.getRandom().nextInt(3) == 0 || on(L, p, f) == 0) mark(L, p, f, claws ? SCRATCH : DENT, 1);
    }

    private static int id(BlockPos p) { return -1000 - (p.hashCode() & 0xFFFFFFF); }

    private static void heal() {
        for (var e : CRACKED.entrySet()) e.getValue().entrySet().removeIf(q -> {
            long[] c = q.getValue();
            if (e.getKey().getGameTime() - c[0] < 12) return false;
            c[0] = e.getKey().getGameTime() - 6;
            e.getKey().destroyBlockProgress(id(q.getKey()), q.getKey(), (int) --c[1]);
            return c[1] < 0;
        });
    }

    /** Forgotten once the block's gone. */
    static void gone(ServerLevel L, BlockPos p) { mend(L, p); }

}
