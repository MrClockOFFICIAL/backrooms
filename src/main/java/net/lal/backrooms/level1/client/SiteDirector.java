package net.lal.backrooms.level1.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import net.lal.backrooms.level1.SiteAudioConfig;
import net.lal.backrooms.level1.SiteKinds;
import net.lal.backrooms.level1.SiteStation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Who's doing what, and when, on the construction site. Nothing here is random on the spot: what a station does in any stretch of two
 * minutes is worked out from its id and the stretch's number alone (a nailing run, a drill working through its holes, a saw, a torch, a
 * compressor cycling, things dropped in the yard), and each generator and fan runs for as long as its own window says, then is cut off.
 * So every station keeps its own time, nobody's waiting for anybody, two players hear the same site, and it goes on while you're
 * somewhere else: when you come back, the drill is wherever it had got to.
 */
public final class SiteDirector {
    /** A station's plan is made for each stretch of this many ticks (two minutes), and generators and fans decide for every four times that. */
    public static final int EPOCH = 2400;
    private static final long BED_WINDOW = 9600;
    /** How likely a station of each type (SiteKinds.ST_*) is to be at work in a given stretch. */
    private static final double[] P_ACTIVE = {0.50, 0.45, 0.50, 0.50, 0.40, 0.40, 0.60, 0.85, 0};
    /** The most loops at a time (the nearest). */
    private static final int MAX_BEDS = 5;

    /** One thing a station does: when (game tick), what (SiteKinds), which take, how hard, and for machines how many ticks (0 for a single sound). */
    public record Ev(long tick, int kind, int take, float intensity, int ticks) {}

    private static final class Stn {
        final SiteStation s;
        long epoch = Long.MIN_VALUE;
        List<Ev> plan = List.of();
        int cur;
        boolean near;
        Boolean hall;
        SiteAudio.Play bed;

        Stn(SiteStation s) {
            this.s = s;
        }
    }

    private static final Map<Integer, Stn> stations = new HashMap<>();
    public static int fired;

    private SiteDirector() {}

    // ------------------------------------------------------------------ the stations the server knows of

    static void onStations(List<SiteStation> list) {
        Map<Integer, Stn> keep = new HashMap<>();
        for (SiteStation s : list) {
            Stn old = stations.remove(s.id());
            keep.put(s.id(), old != null && old.s.equals(s) ? old : new Stn(s));
            if (old != null && !old.s.equals(s) && old.bed != null) SiteAudio.endBed(old.bed);
        }
        for (Stn gone : stations.values()) if (gone.bed != null) SiteAudio.endBed(gone.bed);
        stations.clear();
        stations.putAll(keep);
    }

    static void clear() {
        stations.clear();
    }

    public static List<SiteStation> stationList() {
        List<SiteStation> out = new ArrayList<>();
        for (Stn s : stations.values()) out.add(s.s);
        return out;
    }

    public static int stationCount() {
        return stations.size();
    }

    // ------------------------------------------------------------------ each tick

    static void tick(Minecraft mc, long now) {
        if (stations.isEmpty() || !SiteTakes.loaded()) return;
        SiteAudioConfig cfg = SiteAudioConfig.get();
        Vec3 ear = SiteAudio.earAt != null ? SiteAudio.earAt : mc.player.getEyePosition();
        double r2 = cfg.range * cfg.range;
        List<Stn> wantBed = new ArrayList<>();
        for (Stn st : stations.values()) {
            SiteStation s = st.s;
            double d2 = ear.distanceToSqr(s.x() + 0.5, s.y() + 1, s.z() + 0.5);
            boolean in = d2 <= r2;
            if (!in) {
                st.near = false;
                if (st.bed != null) {
                    SiteAudio.endBed(st.bed);
                    st.bed = null;
                }
                continue;
            }
            long epoch = Math.floorDiv(now, (long) EPOCH);
            if (epoch != st.epoch) {
                st.plan = plan(s.id(), s.type(), epoch, cfg.activity);
                st.epoch = epoch;
                st.cur = 0;
                if (!st.near) skipPast(st, now);
            }
            if (!st.near) {                                                       // just come into earshot: whatever was under way is over
                st.near = true;
                skipPast(st, now);
            }
            while (st.cur < st.plan.size() && st.plan.get(st.cur).tick() <= now) {
                Ev e = st.plan.get(st.cur++);
                if (e.tick() >= now - 6) fire(mc, st, e, now);
            }
            if (s.type() == SiteKinds.ST_PLANT || s.type() == SiteKinds.ST_HUM) {
                if (bedOn(s.id(), s.type(), now, cfg.activity)) wantBed.add(st);
                else if (st.bed != null) {
                    SiteAudio.endBed(st.bed);
                    st.bed = null;
                }
            }
        }
        // the loops: only the nearest few
        wantBed.sort((a, b) -> Double.compare(ear.distanceToSqr(a.s.x(), a.s.y(), a.s.z()), ear.distanceToSqr(b.s.x(), b.s.y(), b.s.z())));
        for (int i = 0; i < wantBed.size(); i++) {
            Stn st = wantBed.get(i);
            if (i >= MAX_BEDS) {
                if (st.bed != null) {
                    SiteAudio.endBed(st.bed);
                    st.bed = null;
                }
            } else if (st.bed == null) {
                Vec3 at = new Vec3(st.s.x() + 0.5, st.s.y() + 1.6, st.s.z() + 0.5);
                if (st.hall == null && mc.level.isLoaded(new net.minecraft.core.BlockPos(st.s.x(), st.s.y(), st.s.z()))) st.hall = SiteSpace.hall(mc.level, at);
                st.bed = SiteAudio.bed(mc, bedKind(st.s.id(), st.s.type()), bedTake(st.s.id()), at, st.hall == null || st.hall);
            }
        }
    }

    private static void skipPast(Stn st, long now) {
        while (st.cur < st.plan.size() && st.plan.get(st.cur).tick() < now - 6) st.cur++;
    }

    private static void fire(Minecraft mc, Stn st, Ev e, long now) {
        SiteStation s = st.s;
        SplittableRandom r = new SplittableRandom(mix(s.id(), e.tick(), 0x90d));
        Vec3 at = new Vec3(s.x() + 0.5 + (r.nextDouble() - 0.5) * 1.6, s.y() + 0.8 + r.nextDouble() * 0.9, s.z() + 0.5 + (r.nextDouble() - 0.5) * 1.6);
        if (st.hall == null && mc.level.isLoaded(new net.minecraft.core.BlockPos(s.x(), s.y(), s.z()))) st.hall = SiteSpace.hall(mc.level, new Vec3(s.x() + 0.5, s.y() + 1, s.z() + 0.5));
        String name = SiteKinds.NAMES[e.kind()];
        boolean ok = e.ticks() > 0 ? SiteAudio.machine(mc, name, e.take(), at, e.intensity(), 0, false) : SiteAudio.shot(mc, name, e.take(), at, e.intensity(), st.hall);
        if (ok) fired++;
    }

    // ------------------------------------------------------------------ what a station does (a pure function of its id and the time)

    private static long mix(long a, long b, long salt) {
        long h = a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    private static int T(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    /** Builds one station's events for one stretch. */
    private static final class Gen {
        final List<Ev> out = new ArrayList<>();
        final SplittableRandom r;
        final long base;
        final int[] last = new int[SiteKinds.NAMES.length];

        Gen(SplittableRandom r, long base) {
            this.r = r;
            this.base = base;
            Arrays.fill(last, -1);
        }

        boolean room(int t) {
            return t < EPOCH - 30;
        }

        int take(int kind) {
            int n = SiteTakes.kind(SiteKinds.NAMES[kind]).takes();
            int t = n == 1 ? 0 : r.nextInt(n - 1);
            if (n > 1 && last[kind] >= 0 && t >= last[kind]) t++;
            last[kind] = t;
            return t;
        }

        int which(int[] kinds, double[] w) {
            double s = 0;
            for (double x : w) s += x;
            double u = r.nextDouble() * s;
            for (int i = 0; i < kinds.length; i++) if ((u -= w[i]) <= 0) return kinds[i];
            return kinds[kinds.length - 1];
        }

        /** A run of n hits, each a little different in force and a little off the beat. Returns when the run ends. */
        int hits(int t, int n, int[] kinds, double[] w, double ivMin, double ivMax) {
            double iv = ivMin + (ivMax - ivMin) * r.nextDouble();
            for (int i = 0; i < n && room(t); i++) {
                int k = which(kinds, w);
                out.add(new Ev(base + t, k, take(k), (float) (0.72 + 0.5 * r.nextDouble()), 0));
                iv = Math.max(ivMin * 0.8, Math.min(ivMax * 1.2, iv * (0.92 + 0.16 * r.nextDouble())));
                t += T(iv * (r.nextInt(14) == 0 ? 1.7 : 0.88 + 0.24 * r.nextDouble()));
            }
            return t;
        }

        int one(int t, int kind, double intensity) {
            if (room(t)) out.add(new Ev(base + t, kind, take(kind), (float) (intensity * (0.8 + 0.35 * r.nextDouble())), 0));
            return t;
        }

        /** A machine runs through one take; returns when it's done. */
        int session(int t, int[] kinds, double[] w) {
            int k = which(kinds, w), before = last[k], tk = take(k), len = T(SiteTakes.kind(SiteKinds.NAMES[k]).seconds()[tk]);
            if (!room(t + len)) {
                last[k] = before;                                                              // (never played, so it doesn't count as the last)
                return t + 20;
            }
            out.add(new Ev(base + t, k, tk, (float) (0.85 + 0.3 * r.nextDouble()), len));
            return t + len;
        }
    }

    private static final int[] DRILLS = {SiteKinds.DRILL_CONCRETE, SiteKinds.DRILL_WOOD, SiteKinds.DRILL_METAL, SiteKinds.DRIVER};
    private static final int[] SAWS = {SiteKinds.CIRC_SAW, SiteKinds.GRINDER, SiteKinds.HAND_SAW};
    private static final int[] METALS = {SiteKinds.HIT_PLATE, SiteKinds.HIT_BEAM, SiteKinds.HIT_PIPE};
    private static final int[] YARD = {SiteKinds.PIPE_DROP, SiteKinds.TOOL_DROP, SiteKinds.CHAIN, SiteKinds.SCAFFOLD, SiteKinds.BOARD_DROP, SiteKinds.SLAP};

    /** What station `id` (of this type) does in stretch number `epoch`, in order. Same answer every time, for everyone. */
    public static List<Ev> plan(int id, int type, long epoch, double activity) {
        SplittableRandom r = new SplittableRandom(mix(id, epoch, 0x5173));
        Gen g = new Gen(r, epoch * EPOCH);
        if (type < 0 || type >= P_ACTIVE.length || !SiteTakes.loaded() || r.nextDouble() >= Math.min(0.96, P_ACTIVE[type] * activity)) return g.out;
        int a = (int) (r.nextDouble() * EPOCH * 0.4);
        int b = Math.min(EPOCH - 40, a + (int) (EPOCH * (0.15 + 0.4 * r.nextDouble())));
        double rest = 1 / Math.max(0.3, activity);
        int t = a;
        switch (type) {
            case SiteKinds.ST_WOOD -> {                                                      // nailing: short runs, a breath, now and then a board down
                while (t < b) {
                    t = g.hits(t, 2 + r.nextInt(5), new int[]{SiteKinds.HIT_WOOD}, new double[]{1}, 0.2, 0.4);
                    if (r.nextInt(8) == 0) t = g.one(t + T(0.4), r.nextBoolean() ? SiteKinds.BOARD_DROP : SiteKinds.SLAP, 0.9);
                    t += T((0.7 + 2.8 * r.nextDouble()) * rest) + (r.nextInt(10) == 0 ? T(6 + 14 * r.nextDouble()) : 0);
                }
            }
            case SiteKinds.ST_CONCRETE -> {                                                  // the sledge, slow and heavy; the chisel, quick and light
                while (t < b) {
                    if (r.nextInt(3) == 0) t = g.hits(t, 2 + r.nextInt(6), new int[]{SiteKinds.HIT_SLEDGE}, new double[]{1}, 1.1, 2.4);
                    else t = g.hits(t, 6 + r.nextInt(17), new int[]{SiteKinds.HIT_CHISEL}, new double[]{1}, 0.18, 0.5);
                    t += T((1 + 5 * r.nextDouble()) * rest);
                }
            }
            case SiteKinds.ST_METAL -> {                                                     // plate, beam and pipe; a scaffold clank; a chain
                while (t < b) {
                    t = g.hits(t, 3 + r.nextInt(12), METALS, new double[]{0.4, 0.25, 0.35}, 0.45, 1.5);
                    if (r.nextInt(4) == 0) t = g.one(t + T(0.3), SiteKinds.SCAFFOLD, 0.9);
                    if (r.nextInt(9) == 0) t = g.one(t + T(0.4), SiteKinds.CHAIN, 0.8);
                    t += T((2 + 7 * r.nextDouble()) * rest);
                }
            }
            case SiteKinds.ST_DRILL -> {                                                     // a few holes, then something else for a while
                while (t < b) {
                    for (int k = 1 + r.nextInt(4); k > 0 && g.room(t); k--) t = g.session(t, DRILLS, new double[]{0.35, 0.25, 0.2, 0.2}) + T(0.5 + 3 * r.nextDouble());
                    t += T((6 + 24 * r.nextDouble()) * rest);
                }
            }
            case SiteKinds.ST_SAW -> {
                while (t < b) {
                    for (int k = 1 + r.nextInt(3); k > 0 && g.room(t); k--) t = g.session(t, SAWS, new double[]{0.4, 0.3, 0.3}) + T(0.8 + 4 * r.nextDouble());
                    t += T((8 + 30 * r.nextDouble()) * rest);
                }
            }
            case SiteKinds.ST_WELD -> {                                                      // a bead, then knocking the slag off, a touch with the grinder
                while (t < b) {
                    t = g.session(t, new int[]{SiteKinds.WELDING}, new double[]{1}) + T(1 + 5 * r.nextDouble());
                    if (r.nextInt(3) == 0) t = g.hits(t, 2 + r.nextInt(4), new int[]{SiteKinds.HIT_PLATE}, new double[]{1}, 0.4, 0.9) + T(1);
                    if (r.nextInt(5) == 0) t = g.session(t, new int[]{SiteKinds.GRINDER}, new double[]{1}) + T(1);
                    t += T((4 + 20 * r.nextDouble()) * rest);
                }
            }
            case SiteKinds.ST_PLANT -> {                                                     // the compressor cycling on and off
                while (t < b) t = g.session(t, new int[]{SiteKinds.COMPRESSOR}, new double[]{1}) + T((3 + 22 * r.nextDouble()) * rest);
            }
            case SiteKinds.ST_YARD -> {                                                      // things falling over and being dropped, at no particular time
                for (int k = 2 + r.nextInt(6); k > 0; k--) {
                    int at = a + r.nextInt(Math.max(1, b - a));
                    int kind = g.which(YARD, new double[]{0.2, 0.25, 0.15, 0.2, 0.1, 0.1});
                    g.one(at, kind, 0.95);
                    if (r.nextInt(4) == 0) g.one(at + T(0.5 + 1.5 * r.nextDouble()), g.which(YARD, new double[]{0.2, 0.25, 0.15, 0.2, 0.1, 0.1}), 0.8);
                }
            }
            default -> {}
        }
        g.out.sort((x, y) -> Long.compare(x.tick(), y.tick()));
        if (type == SiteKinds.ST_YARD) {                                                         // (these were made in no particular order: never the same take twice running)
            int[] prev = new int[SiteKinds.NAMES.length];
            Arrays.fill(prev, -1);
            for (int i = 0; i < g.out.size(); i++) {
                Ev e = g.out.get(i);
                int n = SiteTakes.kind(SiteKinds.NAMES[e.kind()]).takes();
                int tk = e.take();
                if (n > 1 && tk == prev[e.kind()]) {
                    tk = (tk + 1) % n;
                    g.out.set(i, new Ev(e.tick(), e.kind(), tk, e.intensity(), e.ticks()));
                }
                prev[e.kind()] = tk;
            }
        }
        return g.out;
    }

    /** Whether a generator or fan is running at this moment: each has its own long windows, some running right through, some cut off. */
    public static boolean bedOn(int id, int type, long tick, double activity) {
        if (type == SiteKinds.ST_HUM && Math.floorMod(id, 3) == 0) return true;               // the hum that's always there
        if (type != SiteKinds.ST_PLANT && type != SiteKinds.ST_HUM) return false;
        long w = Math.floorDiv(tick, BED_WINDOW), off = tick - w * BED_WINDOW;
        SplittableRandom r = new SplittableRandom(mix(id, w, 0xBED));
        double pOff = Math.max(0.02, Math.min(0.7, (type == SiteKinds.ST_PLANT ? 0.22 : 0.15) / Math.max(0.3, activity)));
        if (r.nextDouble() < pOff) return false;
        long start = r.nextDouble() < 0.45 ? 0 : (long) (r.nextDouble() * 0.5 * BED_WINDOW);
        long end = r.nextDouble() < 0.5 ? BED_WINDOW : start + (long) ((0.25 + 0.75 * r.nextDouble()) * (BED_WINDOW - start));
        return off >= start && off < end;
    }

    public static String bedKind(int id, int type) {
        return type == SiteKinds.ST_PLANT ? "generator" : Math.floorMod(id, 3) == 0 ? "hum" : "vent";
    }

    public static int bedTake(int id) {
        return Math.floorMod(id >> 3, 2);
    }
}
