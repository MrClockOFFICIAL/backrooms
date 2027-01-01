package net.lal.backrooms.clock;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The thirteenth hour. Some nights the tower strikes twelve and then once more, wrong. Everybody stops where they are and turns to face it; the
 * hands race; and the Hourless walks, looking for anyone who isn't facing the tower. A shut door keeps it out, so does standing still and
 * looking the right way, and it won't go down below. At one o'clock it's over and it never happened.
 */
public final class TownThirteen {
    private TownThirteen() {}

    /** Twelve ordinary strikes before the last. */
    static final int STRIKES = 12 * 50;

    /** To the client: ticks of it left (-1: it isn't), or how long until it. */
    public record Word(int left, int whole, float rush, boolean mended) implements CustomPacketPayload {
        public static final Type<Word> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "thirteenth"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Word> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, w -> w.left + 1, ByteBufCodecs.VAR_INT, Word::whole, ByteBufCodecs.FLOAT, Word::rush, ByteBufCodecs.BOOL, Word::mended, (a, b, c, d) -> new Word(a - 1, b, c, d));
        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void init() { PayloadTypeRegistry.clientboundPlay().register(Word.TYPE, Word.CODEC); }

    private static ClockManEntity walker;
    private static UUID prey;
    private static int lost, wait, struck;
    private static BlockPos to;
    private static final Map<UUID, int[]> still = new HashMap<>();
    private static final Map<UUID, Vec3> was = new HashMap<>();
    private static final Map<UUID, Long> passed = new HashMap<>();
    private static long lastDay = Long.MIN_VALUE;

    static void stop() { walker = null; prey = null; still.clear(); was.clear(); passed.clear(); lastDay = Long.MIN_VALUE; }

    static int whole() { return (int) Math.max(200, ClockConfig.get().thirteenthMinutes * 1200); }

    /** The hour itself, after the thirteenth strike. */
    public static boolean on(ServerLevel L) { int n = TownData.get(L).s.thirteenLeft; return n > 0 && n <= whole(); }

    /** Striking twelve, or in it. */
    public static boolean near(ServerLevel L) { return TownData.get(L).s.thirteenLeft > 0; }

    /** Whether the midnight that begins this day has thirteen strikes: never the first, never two running, and not while the tower is mended. */
    static boolean due(ServerLevel L, long day) {
        TownData d = TownData.get(L);
        int n = ClockConfig.get().thirteenthOneNightIn, first = d.s.notes.getOrDefault("first", Integer.MAX_VALUE);
        if (n <= 0 || day <= first + 1L || day < d.s.mended || d.s.thirteenDay >= 0 && day - d.s.thirteenDay < 2 && day >= d.s.thirteenDay) return false;
        return TownPlan.of(L).unit(day, 0, 100) < 1.0 / n;
    }

    /** Begins it now: the clock is put to midnight and held there. */
    public static void begin(ServerLevel L, boolean strikes) {
        TownData d = TownData.get(L);
        var s = L.getServer();
        long t = L.getDefaultClockTime(), midnight = Math.floorMod(t - 18000, 24000L) < 200 ? t - Math.floorMod(t - 18000, 24000L) : t + Math.floorMod(18000 - t, 24000L);
        s.clockManager().setTotalTicks(TownTime.clock(s), midnight);
        if (Math.abs(midnight - t) < 400) TownLives.moved(L);
        s.clockManager().setPaused(TownTime.clock(s), true);
        d.s.thirteenDay = Math.floorDiv(midnight + 6000, 24000L);
        d.s.thirteenLeft = whole() + (strikes ? STRIKES : 1);
        d.setDirty();
        lastDay = d.s.thirteenDay;
        struck = 0;
        for (ServerPlayer p : L.players()) net.lal.backrooms.achieve.Through.joined("thirteen", p);
        tell(L);
    }

    public static void end(ServerLevel L) {
        TownData d = TownData.get(L);
        if (d.s.thirteenLeft <= 0) return;
        d.s.thirteenLeft = 0;
        d.setDirty();
        net.lal.backrooms.achieve.Through.over("thirteen", L);
        var s = L.getServer();
        long t = L.getDefaultClockTime();
        s.clockManager().setTotalTicks(TownTime.clock(s), t + Math.floorMod(19000 - t, 24000L));
        TownLives.moved(L);
        s.clockManager().setPaused(TownTime.clock(s), false);
        if (walker != null) walker.discard();
        walker = null;
        prey = null;
        tell(L);
    }

    private static void tell(ServerLevel L) { for (ServerPlayer p : L.players()) tell(L, p); }

    static void tell(ServerLevel L, ServerPlayer p) {
        if (ServerPlayNetworking.canSend(p, Word.TYPE)) ServerPlayNetworking.send(p, new Word(on(L) ? TownData.get(L).s.thirteenLeft : -1, whole(), (float) ClockConfig.get().worksRush, TownTime.day(L) < TownData.get(L).s.mended));
    }

    static void tick(ServerLevel L) {
        TownData d = TownData.get(L);
        long day = TownTime.day(L);
        if (!d.s.notes.containsKey("first")) { d.s.notes.put("first", (int) day); d.setDirty(); }
        if (lastDay == Long.MIN_VALUE) lastDay = day;
        if (day != lastDay) {
            if (day == lastDay + 1 && TownTime.hour(L) < .3 && due(L, day)) { begin(L, true); return; }
            lastDay = day;
        }
        if (L.getGameTime() % 100 == 0) tell(L);
        if (d.s.thirteenLeft <= 0) return;
        int left = --d.s.thirteenLeft;
        if (left % 200 == 0) d.setDirty();
        if (left >= whole()) {
            if ((left - whole()) % 50 == 0 && left > whole()) ClockAudio.strike(L, false);
            if (left == whole()) { ClockAudio.strike(L, true); tell(L); freeze(L); }
            return;
        }
        if (left == 0) { d.s.thirteenLeft = 1; end(L); ClockAudio.strike(L, false); return; }
        for (ServerPlayer p : L.players()) {
            Vec3 a = was.put(p.getUUID(), p.position());
            int[] s = still.computeIfAbsent(p.getUUID(), k -> new int[1]);
            s[0] = a != null && a.distanceToSqr(p.position()) < 1e-3 && facing(p) ? s[0] + 1 : 0;
        }
        walk(L, left);
    }

    private static void freeze(ServerLevel L) {
        for (ClockManEntity c : L.getEntitiesOfClass(ClockManEntity.class, new net.minecraft.world.phys.AABB(-800, 0, -800, 800, 320, 800))) { c.panicUntil = 0; c.chasing = false; c.talking = 0; }
    }

    /** Looking at the tower, near enough. */
    static boolean facing(ServerPlayer p) {
        double yaw = Mth.atan2(-(0 - p.getX()), 0 - p.getZ()) * Mth.RAD_TO_DEG;
        return Math.abs(Mth.wrapDegrees(p.getYRot() - yaw)) < 32 && Math.abs(p.getXRot()) < 60;
    }

    /** Standing as they stand: still for a second or more, facing it. */
    public static boolean safe(ServerPlayer p) { return still.getOrDefault(p.getUUID(), new int[1])[0] >= 20; }

    /** Behind a shut front door. */
    public static boolean housed(ServerLevel L, ServerPlayer p) {
        Lot l = TownLaw.indoors(L, p);
        TownLives t = TownLives.now;
        if (l == null) return tower(p);
        if (t == null || t.folk == null) return true;
        for (TownCanvas.Mark m : t.folk.marks.get(l.id())) if (m.kind() == TownCanvas.DOOR) {
            BlockState s = L.getBlockState(m.at());
            if (!(s.getBlock() instanceof TownBlocks.Door)) { if (s.getCollisionShape(L, m.at()).isEmpty()) return false; }
            else if (s.getValue(TownBlocks.Door.OPEN)) return false;
        }
        return true;
    }

    private static boolean tower(ServerPlayer p) { return Math.abs(p.getX()) < 13 && Math.abs(p.getZ()) < 13 && p.getY() > TownPlan.Y + 1; }

    // ------------------------------------------------------------------ the Hourless

    public static ClockManEntity walker() { return walker; }

    static boolean can(ServerLevel L, ServerPlayer p) { return p.isAlive() && !p.isCreative() && !p.isSpectator() && p.getY() > TownPlan.Y - 4 && !housed(L, p); }

    private static void walk(ServerLevel L, int left) {
        TownLives t = TownLives.now;
        List<ServerPlayer> ps = L.players();
        if (t == null || ps.isEmpty()) return;
        if (walker == null || !walker.isAlive() || walker.level() != L || L.getNearestPlayer(walker, 110) == null) {
            if (walker != null) walker.discard();
            walker = null;
            if (whole() - left < 100 || left % 20 != 0) return;                                    // it takes a moment to come
            ServerPlayer p = ps.get(L.getRandom().nextInt(ps.size()));
            BlockPos b = TownLaw.corner(L, t, p, 40, 66);
            if (b == null) return;
            ClockManEntity c = ClockMen.TYPE.create(L, EntitySpawnReason.EVENT);
            if (c == null) return;
            c.setLook(-1);
            c.setKind(1);
            c.setPos(b.getX() + .5, b.getY(), b.getZ() + .5);
            c.setPermanentlyInvulnerable(true);
            c.getAttribute(Attributes.SCALE).setBaseValue(1.24);
            c.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64);
            c.setSilent(true);
            L.addFreshEntity(c);
            walker = c;
            to = null;
            prey = null;
            return;
        }
        ClockManEntity c = walker;
        if (left % 26 == 0 && c.getDeltaMovement().horizontalDistanceSqr() > 1e-4) L.playSound(null, c.blockPosition(), ClockAudio.STEP, net.minecraft.sounds.SoundSource.HOSTILE, 1.6f, .9f + L.getRandom().nextFloat() * .1f);
        if (left % 5 != 0) return;
        ServerPlayer q = prey == null ? null : L.getServer().getPlayerList().getPlayer(prey);
        if (q != null && (q.level() != L || !can(L, q))) q = null;
        if (q == null) for (ServerPlayer p : ps) {
            if (!can(L, p) || c.distanceTo(p) > 44 || safe(p) && L.getGameTime() - passed.getOrDefault(p.getUUID(), -9999L) < 500 || !c.hasLineOfSight(p) && c.distanceTo(p) > 7) continue;
            if (q == null || c.distanceTo(p) < c.distanceTo(q)) q = p;
        }
        if (q == null) { prey = null; wander(L, c, t, ps); return; }
        if (!q.getUUID().equals(prey)) { prey = q.getUUID(); lost = 0; if (!safe(q)) L.playSound(null, c.blockPosition(), ClockAudio.SPIN, net.minecraft.sounds.SoundSource.HOSTILE, 2f, 1f); }
        double d = c.distanceTo(q);
        c.getLookControl().setLookAt(q, 30, 30);
        if (safe(q)) {                                                                             // one of them, then? It comes and looks
            Vec3 in = new Vec3(-q.getX(), 0, -q.getZ()).normalize();
            Vec3 by = q.position().add(in.scale(1.9)).add(-in.z * .9, 0, in.x * .9);
            if (c.distanceToSqr(by) > 1.6 && wait == 0) { c.getNavigation().moveTo(by.x, by.y, by.z, .95); if (++lost > 90) wait = 1; return; }
            c.getNavigation().stop();
            if (++wait > 14) { wait = 0; lost = 0; passed.put(q.getUUID(), L.getGameTime()); prey = null; to = null; }
            return;
        }
        wait = 0;
        if (d < 1.9 || d < 2.6 && Math.abs(c.getY() - q.getY()) < 1.5 && c.hasLineOfSight(q)) {
            q.hurtServer(L, L.damageSources().mobAttack(c), 1000);
            prey = null;
            return;
        }
        lost = c.hasLineOfSight(q) ? 0 : lost + 1;
        if (lost > 40) { prey = null; lost = 0; return; }
        c.getNavigation().moveTo(q, 1.72);
    }

    /** Up and down the streets, never far from somebody. */
    private static void wander(ServerLevel L, ClockManEntity c, TownLives t, List<ServerPlayer> ps) {
        if (to != null && c.distanceToSqr(Vec3.atBottomCenterOf(to)) > 5 && !c.getNavigation().isDone()) return;
        if (wait++ < 6) return;
        wait = 0;
        ServerPlayer p = ps.get(L.getRandom().nextInt(ps.size()));
        for (int k = 0; k < 30; k++) {
            double a = L.getRandom().nextDouble() * Math.PI * 2, r = 9 + L.getRandom().nextDouble() * 26;
            BlockPos b = BlockPos.containing(p.getX() + Math.sin(a) * r, TownPlan.Y, p.getZ() + Math.cos(a) * r);
            if (!TownPlan.street(t.plan.ground(b.getX(), b.getZ())) || !L.getBlockState(b).getCollisionShape(L, b).isEmpty()) continue;
            to = b;
            c.getNavigation().moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, .95);
            return;
        }
    }
}
