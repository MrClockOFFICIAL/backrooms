package net.lal.backrooms.level1.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.level1.SiteAudioConfig;
import net.lal.backrooms.level1.SiteKinds;
import net.lal.backrooms.level1.SitePayload;
import net.lal.backrooms.level1.SiteStationsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Ouroboros Sector's construction site, heard. Every sound is one of the library's recorded-style takes (never pitch-shifted, never the
 * same take twice running), played from where it really is; how far it is, what's in the way and what kind of room it's in pick which baked
 * variant is heard (close, across the hall, far off, behind a wall; in a boxed-in room or on the garage floor) and the volume follows the
 * distance. Single sounds are one voice; a machine is two (clear and muffled) whose mix follows the walls as you move; the generators and
 * ventilation are loops that fade from one variant to the next. {@link SiteDirector} says what happens when; this plays it.
 */
public final class SiteAudio {
    /** What was played, for the tests: kind, take, variant, distance, how muffled, volume, game tick. */
    public record Played(String kind, int take, String variant, double dist, double occ, float gain, long tick) {}

    public static final List<Played> LOG = new ArrayList<>();
    public static int shots, machines, beds, dropped, stolen, peakVoices;
    public static boolean logging;
    /** Test hooks: don't actually start anything (just keep the books); stop the game's own ticking; where the listener is, if not at the player. */
    public static boolean dryRun, frozen;
    public static Vec3 earAt;

    private static final List<Play> plays = new ArrayList<>();
    private static final Map<String, Integer> lastTake = new HashMap<>();
    private static final Map<Long, Boolean> halls = new HashMap<>();
    private static final RandomSource rng = RandomSource.create();

    private SiteAudio() {}

    /** One sound that's playing: a single shot, a machine running (one take, or take after take for a set time), or a bed (loops). */
    static final class Play {
        final SiteTakes.Kind kind;
        final Vec3 pos;
        final boolean hall, bed, chain;
        final float intensity;
        final List<SiteVoice> voices = new ArrayList<>(3);
        long expire, end;
        int probe;
        double d, o;
        String open;
        boolean hasMuffled;

        Play(SiteTakes.Kind kind, Vec3 pos, boolean hall, boolean bed, boolean chain, float intensity) {
            this.kind = kind;
            this.pos = pos;
            this.hall = hall;
            this.bed = bed;
            this.chain = chain;
            this.intensity = intensity;
        }

        boolean alive() {
            for (SiteVoice v : voices) if (!v.isStopped()) return true;
            return false;
        }
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(SitePayload.TYPE, (p, ctx) -> onWorker(Minecraft.getInstance(), p));
        ClientPlayNetworking.registerGlobalReceiver(SiteStationsPayload.TYPE, (p, ctx) -> SiteDirector.onStations(p.stations()));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(SiteAudio::tick);
    }

    private static Vec3 ear(Minecraft mc) {
        return earAt != null ? earAt : mc.player.getEyePosition();
    }

    private static void start(Minecraft mc, SiteVoice v) {
        if (!dryRun) mc.getSoundManager().play(v);
    }

    private static SiteAudioConfig cfg() {
        return SiteAudioConfig.get();
    }

    // ------------------------------------------------------------------ what a worker did

    private static void onWorker(Minecraft mc, SitePayload p) {
        if (!cfg().enabled || !cfg().workerSounds || mc.level == null || p.kind() < 0 || p.kind() >= SiteKinds.NAMES.length) return;
        Vec3 at = new Vec3(p.x(), p.y(), p.z());
        String name = SiteKinds.NAMES[p.kind()];
        if (p.ticks() > 0) machine(mc, name, -1, at, p.intensity(), now(mc) + p.ticks(), true);
        else shot(mc, name, -1, at, p.intensity(), null);
    }

    // ------------------------------------------------------------------ the maths

    /** The variant for something this far off in this kind of room, when nothing's in the way. */
    public static String openVariant(SiteTakes.Kind k, double d, boolean hall) {
        if (k.isLong()) return d < 10 ? "nh" : d < 30 ? "mh" : "f";
        return d < 8 ? (hall ? "nh" : "nt") : d < 26 ? (hall ? "mh" : "mt") : "f";
    }

    /** The volume (0-1) of one variant of a kind, this far away, this muffled (0-1), at this intensity. */
    public static float gain(SiteTakes.Kind k, String variant, double d, double o, float intensity) {
        double db = SiteSpace.heardDb(d) - (variant.equals("m") ? 2 : 8 * o) - SiteTakes.bakedDb(variant);
        double g = Math.pow(10, db / 20) * k.gain() * intensity * cfg().volume * SiteSpace.range(d, cfg().range);
        return (float) Math.min(1, g);
    }

    private static boolean hallAt(Level lv, Vec3 at) {
        long key = ((long) Mth.floor(at.x / 4) * 73856093L) ^ ((long) Mth.floor(at.y / 4) * 19349663L) ^ ((long) Mth.floor(at.z / 4) * 83492791L);
        if (halls.size() > 600) halls.clear();
        return halls.computeIfAbsent(key, k -> SiteSpace.hall(lv, at));
    }

    private static int pick(SiteTakes.Kind k, int want) {
        int n = k.takes();
        if (want >= 0) return want % n;
        if (n == 1) return 0;
        int t = rng.nextInt(n - 1), last = lastTake.getOrDefault(k.name(), -1);
        if (t >= last && last >= 0) t++;
        lastTake.put(k.name(), t);
        return t;
    }

    /**
     * Room for `need` more voices under the limit. When it's full, the quietest single hits give way to something clearly louder, so what is
     * lost is what you'd hardly have heard; if there aren't enough of those, the newcomer is the one left out.
     */
    private static boolean makeRoom(int need, float g) {
        int free = cfg().maxVoices - voices();
        if (free >= need) return true;
        List<Play> quiet = new ArrayList<>();
        for (Play p : plays)
            if (!p.bed && !p.chain && !p.kind.isLong() && p.voices.size() == 1 && !p.voices.get(0).isStopped() && p.voices.get(0).goal() < g * 0.5f) quiet.add(p);
        if (free + quiet.size() < need) return false;
        quiet.sort((a, b) -> Float.compare(a.voices.get(0).goal(), b.voices.get(0).goal()));
        for (int i = 0; free < need; i++, free++) {
            quiet.get(i).voices.get(0).halt();
            plays.remove(quiet.get(i));
            stolen++;
        }
        return true;
    }

    private static int voices() {
        int n = 0;
        for (Play p : plays) for (SiteVoice v : p.voices) if (!v.isStopped()) n++;
        peakVoices = Math.max(peakVoices, n);
        return n;
    }

    private static double occlusion(Minecraft mc, Vec3 ear, Vec3 at) {
        return Math.min(1, SiteSpace.occlusion(mc.level, ear, at) * cfg().muffling);
    }

    private static void log(SiteTakes.Kind k, SiteVoice v, double d, double o, float g, long now) {
        if (logging && LOG.size() < 20000) LOG.add(new Played(k.name(), v.take, v.variant, d, o, g, now));
    }

    // ------------------------------------------------------------------ single sounds

    /** One hit, drop or clank, from where it happened. take < 0 picks one (never the one before); hall null looks at the room. */
    public static boolean shot(Minecraft mc, String kindName, int take, Vec3 at, float intensity, Boolean hall) {
        SiteTakes.Kind k = SiteTakes.kind(kindName);
        if (k == null || !cfg().enabled || mc.player == null || mc.level == null) return false;
        Vec3 ear = ear(mc);
        double d = ear.distanceTo(at);
        if (d > cfg().range) return false;
        double o = occlusion(mc, ear, at);
        boolean h = hall != null ? hall : hallAt(mc.level, at);
        String v = o >= 0.45 ? "m" : openVariant(k, d, h);
        float g = gain(k, v, d, o, intensity);
        if (g < 0.004f) return false;
        if (!makeRoom(1, g)) {
            dropped++;
            return false;
        }
        int t = pick(k, take);
        SiteVoice voice = new SiteVoice(SiteTakes.event(kindName, t, v), kindName, t, v, false, at.x, at.y, at.z, g, 1f, 1f);
        start(mc, voice);
        Play p = new Play(k, at, h, false, false, intensity);
        p.voices.add(voice);
        p.expire = now(mc) + (long) Math.ceil(k.seconds()[t] * 20) + 6;     // (the engine doesn't say when a sound has finished: its length, and a hair)
        plays.add(p);
        shots++;
        log(k, voice, d, o, g, now(mc));
        return true;
    }

    // ------------------------------------------------------------------ machines

    /**
     * A machine running: one take (a station's job), or, with chain set, take after take until the game tick `end`, then it stops. Heard
     * clear and muffled at once, the mix following the walls between you and it; from a long way off, only the far variant.
     */
    public static boolean machine(Minecraft mc, String kindName, int take, Vec3 at, float intensity, long end, boolean chain) {
        SiteTakes.Kind k = SiteTakes.kind(kindName);
        if (k == null || !cfg().enabled || mc.player == null || mc.level == null) return false;
        Vec3 ear = ear(mc);
        double d = ear.distanceTo(at);
        if (d > cfg().range) return false;
        boolean h = hallAt(mc.level, at);
        String open = openVariant(k, d, h);
        if (!makeRoom(2, gain(k, open, d, 0, intensity))) {
            dropped++;
            return false;
        }
        Play p = new Play(k, at, h, false, chain, intensity);
        p.end = end;
        p.open = open;
        long now = now(mc);
        takeOne(mc, p, pick(k, take), now);
        machines++;
        return true;
    }

    private static void takeOne(Minecraft mc, Play p, int take, long now) {
        Vec3 ear = ear(mc);
        p.d = ear.distanceTo(p.pos);
        p.o = occlusion(mc, ear, p.pos);
        p.open = openVariant(p.kind, p.d, p.hall);
        p.hasMuffled = p.d < 60;
        float go = gain(p.kind, p.open, p.d, p.hasMuffled ? 0 : p.o, p.intensity) * (p.hasMuffled ? (float) Math.sqrt(1 - p.o) : 1f);
        SiteVoice a = new SiteVoice(SiteTakes.event(p.kind.name(), take, p.open), p.kind.name(), take, p.open, false, p.pos.x, p.pos.y, p.pos.z, go, 0.06f, 0.06f);
        start(mc, a);
        p.voices.add(a);
        log(p.kind, a, p.d, p.o, go, now);
        if (p.hasMuffled) {
            float gm = gain(p.kind, "m", p.d, 0, p.intensity) * (float) Math.sqrt(p.o);
            SiteVoice m = new SiteVoice(SiteTakes.event(p.kind.name(), take, "m"), p.kind.name(), take, "m", false, p.pos.x, p.pos.y, p.pos.z, gm, 0.06f, 0.06f);
            start(mc, m);
            p.voices.add(m);
        }
        p.expire = Math.max(p.expire, now + (long) Math.ceil(p.kind.seconds()[take] * 20) + 30);
        if (!plays.contains(p)) plays.add(p);
    }

    // ------------------------------------------------------------------ beds (generators, ventilation)

    /** A loop that runs until it's told to stop. Returns it (null if there's no room). */
    static Play bed(Minecraft mc, String kindName, int take, Vec3 at, boolean hall) {
        SiteTakes.Kind k = SiteTakes.kind(kindName);
        if (k == null || !cfg().enabled || mc.player == null || mc.level == null) return null;
        if (voices() + 2 > cfg().maxVoices) {
            dropped++;
            return null;
        }
        Play p = new Play(k, at, hall, true, false, 1f);
        p.d = ear(mc).distanceTo(at);
        p.o = occlusion(mc, ear(mc), at);
        p.open = openVariant(k, p.d, hall);
        p.hasMuffled = p.d < 60;
        startLayer(mc, p, take, p.open);
        if (p.hasMuffled) startLayer(mc, p, take, "m");
        plays.add(p);
        beds++;
        return p;
    }

    private static void startLayer(Minecraft mc, Play p, int take, String variant) {
        SiteVoice v = new SiteVoice(SiteTakes.event(p.kind.name(), take, variant), p.kind.name(), take, variant, true, p.pos.x, p.pos.y, p.pos.z, 0f, 0.025f, 0.025f);
        start(mc, v);
        p.voices.add(v);
        p.probe = 0;
        log(p.kind, v, p.d, p.o, 0, now(mc));
    }

    /** Fades a bed out (quickly: a generator being shut off). */
    static void endBed(Play p) {
        for (SiteVoice v : p.voices) v.fadeOut();
        p.expire = 1;   // (gone from the list once it's quiet)
    }

    // ------------------------------------------------------------------ every tick

    public static void clear() {
        for (Play p : plays) for (SiteVoice v : p.voices) v.halt();
        plays.clear();
        halls.clear();
        lastTake.clear();
    }

    private static void tick(Minecraft mc) {
        if (frozen) return;
        if (mc.level != null) step(mc, mc.level.getGameTime());
        else if (!plays.isEmpty()) clear();
    }

    /** The tick the site is at: the game's own, except while a test is stepping its own clock (frozen). */
    private static long clock;

    private static long now(Minecraft mc) {
        return frozen ? clock : mc.level.getGameTime();
    }

    /** One tick of the site's sound at game tick `now` (the game calls this itself; the tests call it to run the clock fast). */
    public static void step(Minecraft mc, long now) {
        clock = now;
        if (mc.player == null || mc.level == null || mc.level.dimension() != net.lal.backrooms.level1.Level1.KEY || !cfg().enabled) {
            if (!plays.isEmpty()) clear();
            SiteDirector.clear();
            return;
        }
        SiteDirector.tick(mc, now);
        Vec3 ear = ear(mc);
        if (dryRun) for (Play p : plays) for (SiteVoice v : p.voices) if (!v.isStopped()) v.tick();     // (the sound engine isn't there to ease and stop them)
        for (Iterator<Play> it = plays.iterator(); it.hasNext(); ) {
            Play p = it.next();
            if (p.bed) {
                if (p.voices.stream().allMatch(SiteVoice::ending)) {
                    boolean quiet = true;
                    for (SiteVoice v : p.voices) quiet &= v.isStopped();
                    if (quiet) {
                        it.remove();
                        continue;
                    }
                }
                if (++p.probe >= 4) updateBed(mc, p, ear, now);
                continue;
            }
            if (now > p.expire && p.expire > 0 && !(p.chain && now < p.end)) {
                for (SiteVoice v : p.voices) v.halt();
                it.remove();
                continue;
            }
            if (p.voices.size() > 0 && ++p.probe >= 4) {
                p.probe = 0;
                if (p.kind.cls().equals("session") && p.expire - now > 10) updateMachine(mc, p, ear);
            }
            if (p.chain) {
                if (now >= p.end) {
                    for (SiteVoice v : p.voices) v.fadeOut();
                    if (now > p.end + 30) {
                        for (SiteVoice v : p.voices) v.halt();
                        it.remove();
                    }
                } else if (now > p.expire - 28 && now < p.end - 12) {          // that take's done; the machine's still going: the next
                    p.voices.removeIf(SiteVoice::isStopped);
                    p.voices.clear();
                    takeOne(mc, p, pick(p.kind, -1), now);
                }
            }
        }
    }

    private static void updateMachine(Minecraft mc, Play p, Vec3 ear) {
        p.d = ear.distanceTo(p.pos);
        p.o = occlusion(mc, ear, p.pos);
        for (SiteVoice v : p.voices) {
            float g;
            if (v.variant.equals("m")) g = gain(p.kind, "m", p.d, 0, p.intensity) * (float) Math.sqrt(p.o);
            else g = gain(p.kind, v.variant, p.d, p.hasMuffled ? 0 : p.o, p.intensity) * (p.hasMuffled ? (float) Math.sqrt(1 - p.o) : 1f);
            v.goal(g);
        }
    }

    /** The loop's distance variant, and its walls: a new variant is faded in over the old one when you cross from one to the next. */
    private static void updateBed(Minecraft mc, Play p, Vec3 ear, long now) {
        p.probe = 0;
        p.d = ear.distanceTo(p.pos);
        p.o = occlusion(mc, ear, p.pos);
        if (p.voices.stream().allMatch(SiteVoice::ending)) return;
        String want = openVariant(p.kind, p.d, p.hall);
        // (a little slack either side of each boundary, so standing on one doesn't flip back and forth)
        if (!want.equals(p.open)) {
            double d = p.d;
            boolean closer = rank(want) < rank(p.open);
            double edge = closer ? (p.open.equals("f") ? 30 : 10) : (p.open.equals("nh") ? 10 : 30);
            if (Math.abs(d - edge) > 2.5) {
                p.open = want;
                int take = p.voices.get(0).take;
                for (SiteVoice v : p.voices) if (!v.variant.equals("m") && !v.ending()) v.fadeOut();
                startLayer(mc, p, take, want);
            }
        }
        boolean near = p.d < 60;
        boolean hasM = p.voices.stream().anyMatch(v -> v.variant.equals("m") && !v.ending());
        if (near && !hasM) startLayer(mc, p, p.voices.get(0).take, "m");
        p.hasMuffled = near || hasM;
        p.voices.removeIf(SiteVoice::isStopped);
        for (SiteVoice v : p.voices) {
            if (v.ending()) continue;
            float g;
            if (v.variant.equals("m")) g = gain(p.kind, "m", p.d, 0, 1f) * (float) Math.sqrt(p.o);
            else g = gain(p.kind, v.variant, p.d, 0, 1f) * (float) Math.sqrt(1 - p.o);
            v.goal(g);
        }
    }

    private static int rank(String v) {
        return switch (v) {
            case "nh", "nt" -> 0;
            case "mh", "mt" -> 1;
            default -> 2;
        };
    }

    // ------------------------------------------------------------------ for the tests

    /** Whether nothing playing has been pitch-shifted (nothing ever is). */
    public static boolean allPitchOne() {
        for (Play p : plays) for (SiteVoice v : p.voices) if (v.getPitch() != 1f) return false;
        return true;
    }

    /** For the tests: what the voices in use are (kind, as bed/machine/hit). */
    public static void voicesByKind(Map<String, Integer> into) {
        for (Play p : plays) {
            int n = 0;
            for (SiteVoice v : p.voices) if (!v.isStopped()) n++;
            if (n > 0) into.merge(p.kind.name() + (p.bed ? " (bed)" : p.chain ? " (chain)" : p.voices.size() > 1 ? " (machine)" : ""), n, Integer::sum);
        }
    }

    public static int activeVoices() {
        return voices();
    }

    public static int activePlays() {
        return plays.size();
    }

    public static void resetStats() {
        shots = machines = beds = dropped = stolen = peakVoices = 0;
        LOG.clear();
    }
}
