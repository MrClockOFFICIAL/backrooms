package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.lal.backrooms.clock.TownDay.Stop;
import net.lal.backrooms.clock.TownDay.Where;
import net.lal.backrooms.clock.TownFolk.Person;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The residents near a player, put where their day says they are and taken away again when nobody is near; and the town's deaths, births and newcomers. */
public final class TownLives {
    static final double NEAR = 72, GONE = 100;
    static TownLives now;

    final ServerLevel L;
    final TownPlan plan;
    TownFolk folk;
    TownDay days;
    private final CompletableFuture<TownFolk> making;
    final Map<Integer, ClockManEntity> live = new HashMap<>();
    private final Map<Integer, List<Stop>> stops = new HashMap<>();
    private final TownDay.Books books = new TownDay.Books();
    private long stopsDay = Long.MIN_VALUE;
    private Set<Integer> mourners = new HashSet<>();
    private record Near(Person q, Where w, double score) {}
    private List<Near> sweep = new ArrayList<>();
    private int turn;
    private final Map<java.util.UUID, Integer> here = new HashMap<>();
    /** Test hook: the hour it is for the residents, whatever the clock says (-1: the clock's). */
    public static double hourOverride = -1;

    private TownLives(ServerLevel L) {
        this.L = L;
        plan = TownPlan.of(L);
        making = CompletableFuture.supplyAsync(() -> TownFolk.of(plan), net.minecraft.util.Util.backgroundExecutor());
    }

    /** The town's people; made off to one side the first time, so null for a second or two. */
    public static TownLives of(ServerLevel L) {
        if (now == null || now.L != L) now = new TownLives(L);
        TownLives t = now;
        if (t.folk == null) {
            if (!t.making.isDone()) return null;
            t.folk = t.making.join();
            t.days = new TownDay(t.folk);
            t.souls();
        }
        return t;
    }

    /** The same, waited for. */
    public static TownLives must(ServerLevel L) { of(L); now.making.join(); return of(L); }

    static void stop() { now = null; }

    /** The clock is about to be moved on by the town itself: nobody jumps to a new place for that. */
    public static void moved(ServerLevel L) { if (now != null && now.L == L) now.wasTime = Long.MIN_VALUE; }

    double hour() { return hourOverride >= 0 ? hourOverride : TownTime.hour(L); }

    static double hourTicks() { return 1000 / TownTime.perTick(); }

    // ------------------------------------------------------------------ who there is

    /** Puts what has happened since on top of what the seed says: whose beds are somebody else's now. */
    private void souls() {
        TownData d = TownData.get(L);
        long day = TownTime.day(L);
        for (Map.Entry<Integer, TownData.Bed> e : d.s.beds.entrySet()) soul(e.getKey(), e.getValue(), day);
        if (d.s.settled < 0) { d.s.settled = day; d.setDirty(); }
    }

    private void soul(int i, TownData.Bed b, long day) {
        if (i < 0 || i >= folk.beds.size()) return;
        Person was = folk.all.get(i);
        if (day < b.from) { folk.all.set(i, null); return; }
        if (was != null && was.soul == b.soul && (b.born < 0 || was.child == day - b.born < 20)) return;
        Person q = folk.make(i, b.soul);
        if (b.born >= 0) {
            for (Person o : folk.family(q)) { q.last = o.last; break; }
            q.child = day - b.born < 20;
            q.job = q.child ? "pupil" : "";
        } else q.child = false;
        if (q.work == null && !q.child) job(q);
        if (q.job == null) q.job = "";
        folk.all.set(i, q);
        stops.remove(i);
        books.drop(i);
    }

    /** The nearest place of work with nobody in it. */
    private void job(Person q) {
        Person like = TownFolk.vacant(folk, q, L);
        if (like == null) return;
        q.work = like.work;
        q.place = like.place;
        q.job = like.job;
        q.hat = like.hat;
        q.night = like.night;
    }

    /** Midnight: newcomers get off the bus, children are born, the grown ones grow up. */
    private void settle(long day) {
        TownData d = TownData.get(L);
        if (d.s.settled >= day) return;
        for (long t = Math.max(d.s.settled + 1, day - 30); t <= day; t++) {
            d.s.settled = t;
            if (plan.unit(t, 0, 70) < .25) birth(d, t);
        }
        for (Map.Entry<Integer, TownData.Bed> e : d.s.beds.entrySet()) soul(e.getKey(), e.getValue(), day);
        d.s.dead.removeIf(x -> day - x.day > 40);
        d.setDirty();
    }

    /** A family with a bed to spare has a little one. */
    private void birth(TownData d, long day) {
        for (int k = 0; k < 40; k++) {
            int i = (int) Math.floorMod(plan.hash(day, k, 71), folk.all.size());
            Person q = folk.all.get(i);
            if (q == null || q.home == null || q.child || q.home.type() == Type.BARRACKS || folk.family(q).stream().noneMatch(o -> !o.child)) continue;
            for (int e : folk.empty(q.household)) {
                if (d.s.beds.containsKey(e) || let(d, q.home.id())) continue;
                TownData.Bed b = new TownData.Bed();
                b.soul = 1;
                b.from = b.born = day;
                d.s.beds.put(e, b);
                return;
            }
        }
    }

    static boolean let(TownData d, int lot) { return d.s.players.values().stream().anyMatch(k -> k.let != null && k.let.lot == lot); }

    /** Somebody has died: the bed is empty for a week, and those who loved them go to the cemetery tomorrow. */
    void died(ClockManEntity c) {
        Person q = person(c);
        if (q == null) return;
        TownData d = TownData.get(L);
        long day = TownTime.day(L);
        TownData.Dead x = new TownData.Dead();
        x.name = q.name();
        x.bed = q.id;
        x.day = day;
        x.household = q.household;
        d.s.dead.add(x);
        TownData.Bed b = new TownData.Bed();
        b.soul = q.soul + 1;
        b.from = day + 6 + (long) (plan.unit(q.id, day, 72) * 4);
        d.s.beds.put(q.id, b);
        d.setDirty();
        folk.all.set(q.id, null);
        live.remove(q.id);
        stops.remove(q.id);
        books.drop(q.id);
    }

    public Person person(ClockManEntity c) { return c.resident < 0 || c.resident >= folk.all.size() ? null : folk.all.get(c.resident); }

    // ------------------------------------------------------------------ where they are

    List<Stop> stops(Person q) {
        long day = TownTime.day(L);
        if (day != stopsDay) {
            stopsDay = day;
            stops.clear();
            books.clear();
            mourners = new HashSet<>();
            for (TownData.Dead x : TownData.get(L).s.dead) if (x.day == day - 1) for (Person o : folk.all) if (o != null && o.home != null && o.home.type() != Type.BARRACKS
                    && (o.household == x.household || o.bed.at().distSqr(folk.beds.get(x.bed).at()) < 22 * 22)) mourners.add(o.id);
        }
        return stops.computeIfAbsent(q.id, i -> days.book(q, days.plan(q, day, mourners.contains(i)), books));
    }

    /** Where they ought to be this minute. */
    public Where where(Person q) { return days.where(stops(q), hour(), hourTicks()); }

    static void tick(ServerLevel L) {
        TownLives t = of(L);
        if (t != null) t.tick();
    }

    long wasTime = Long.MIN_VALUE;

    private void tick() {
        long clock = L.getDefaultClockTime();
        if (wasTime != Long.MIN_VALUE && Math.abs(clock - wasTime) > 300) { again(); TownNight.again(); }     // the time was changed: everybody is somewhere else now
        wasTime = clock;
        settle(TownTime.day(L));
        List<ServerPlayer> ps = L.players();
        int n = 10;
        for (int i = turn; i < folk.all.size(); i += n) {
            Person q = folk.all.get(i);
            if (q == null) continue;
            Where w = where(q);
            if (w.gone()) continue;
            double best = 1e9;
            for (ServerPlayer p : ps) best = Math.min(best, p.position().distanceTo(new Vec3(w.x(), w.y(), w.z())));
            // those out of doors count for more: a street with nobody in it is a worse lie than a house
            if (best < GONE) sweep.add(new Near(q, w, best * (w.walking() || w.stop().lot() == null ? .6 : 1)));
        }
        if (++turn < n) return;
        turn = 0;
        List<Near> all = sweep;
        sweep = new ArrayList<>();
        all.sort(java.util.Comparator.comparingDouble(Near::score));
        int cap = ClockConfig.get().residentsNearPlayer * Math.max(1, ps.size());
        Set<Integer> want = new HashSet<>(), keep = new HashSet<>();
        for (int i = 0; i < all.size() && i < cap + 12; i++) { if (i < cap && all.get(i).score < NEAR) want.add(all.get(i).q.id); keep.add(all.get(i).q.id); }
        live.values().removeIf(c -> c.isRemoved());
        if (TownThirteen.on(L)) { sweep.clear(); if (here.values().stream().allMatch(v -> v >= 12)) return; }     // nobody goes anywhere
        for (ClockManEntity c : new ArrayList<>(live.values())) {
            boolean far = L.getNearestPlayer(c.getX(), c.getY(), c.getZ(), GONE, e -> true) == null;
            if (!far && (keep.contains(c.resident) || c.chasing || c.busy(L.getGameTime()))) continue;
            if (!far && seen(c.position().add(0, 1.2, 0), 28)) continue;
            c.discard();
            live.remove(c.resident);
        }
        Set<java.util.UUID> in = new HashSet<>();
        for (ServerPlayer p : ps) { in.add(p.getUUID()); here.merge(p.getUUID(), 1, Integer::sum); }
        here.keySet().retainAll(in);
        boolean fresh = here.values().stream().anyMatch(v -> v < 12);                              // just arrived: the street was already full
        for (Near k : all) {
            if (live.size() >= cap) break;
            if (!want.contains(k.q.id) || live.containsKey(k.q.id)) continue;
            Vec3 at = new Vec3(k.w.x(), k.w.y(), k.w.z());
            if (!fresh && seen(at.add(0, 1.2, 0), 40)) continue;
            put(k.q, k.w);
        }
    }

    /** Whether a player could be looking at that spot. */
    boolean seen(Vec3 at, double sure) {
        for (ServerPlayer p : L.players()) {
            Vec3 eye = p.getEyePosition(), to = at.subtract(eye);
            double d = to.length();
            if (d < 5) return true;
            if (d > 90 || to.normalize().dot(p.getLookAngle()) < .35) continue;
            if (d < sure + 60 && L.clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    ClockManEntity put(Person q, Where w) {
        BlockPos b = BlockPos.containing(w.x(), w.y(), w.z());
        if (!L.hasChunkAt(b)) return null;
        ClockManEntity c = ClockMen.TYPE.create(L, EntitySpawnReason.EVENT);
        if (c == null) return null;
        c.resident = q.id;
        c.setKind(q.kind);
        c.setLook(q.look);
        c.setJob(q.hat);
        c.home = q.bed.at();
        c.work = q.workAt();
        c.setCustomName(net.minecraft.network.chat.Component.literal(q.name()));
        if (q.child) c.getAttribute(Attributes.SCALE).setBaseValue(.62);
        else c.getAttribute(Attributes.SCALE).setBaseValue(.94 + (q.look >> 3 & 15) / 125.0);
        c.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
        if (q.job.equals("soldier")) c.hasKey = plan.unit(q.id, 0, 73) < .25;
        c.setPos(w.x(), w.y(), w.z());
        ResidentGoal g = c.life;
        g.far = w.walking() ? w.far() : 1e9;
        g.index = w.index();
        if (!w.walking()) {
            if (g.taken(L, w.stop().at())) g.beside(L);
            else g.settle(w.stop());
        }
        else { double[] n = w.way().point(w.far() + 3); c.setYRot((float) (Mth.atan2(n[1] - w.z(), n[0] - w.x()) * Mth.RAD_TO_DEG) - 90); c.yBodyRot = c.yHeadRot = c.getYRot(); }
        L.addFreshEntity(c);
        live.put(q.id, c);
        return c;
    }

    /** Brings somebody by name, for the commands and tests. */
    public ClockManEntity bring(Person q) {
        ClockManEntity c = live.get(q.id);
        if (c != null && c.isAlive()) return c;
        Where w = where(q);
        return put(q, w);
    }

    /** All of them off the map, to be put back where they are now: after the time has been changed. */
    public void again() {
        for (ClockManEntity c : live.values()) c.discard();
        live.clear();
        stops.clear();
            books.clear();
        stopsDay = Long.MIN_VALUE;
        here.clear();
        sweep.clear();
        turn = 0;
    }

    /** Everyone of a kind in range, for the police and the rest. */
    static List<ClockManEntity> round(ServerLevel L, Entity e, double r, java.util.function.Predicate<ClockManEntity> f) {
        return L.getEntitiesOfClass(ClockManEntity.class, e.getBoundingBox().inflate(r), c -> c.isAlive() && f.test(c));
    }
}
