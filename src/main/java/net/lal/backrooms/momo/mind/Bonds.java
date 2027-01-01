package net.lal.backrooms.momo.mind;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Momo's hidden relationship with each player, saved with the world: four scores from -100 to 100 that drift slowly back to 0, a grudge that does not, and the
 * type that follows from them. Players are never shown any of it (operators: /momo relation). It works without the phone mod; texts only add to the same scores.
 */
public final class Bonds extends SavedData {
    public enum Score { AFFECTION, FEAR, RESPECT, INTEREST }

    public enum Type {
        STRANGER, FRIEND, PET, RIVAL, PREY, OBSESSION, ENEMY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** One player's side of it. */
    public static final class Bond {
        final double[] v = new double[4];
        long at;
        double grudge;
        long grudgeAt;
        String grudgeWhy = "";
        Type type = Type.STRANGER, pending = Type.STRANGER;
        long pendingSince;
        /** The first thing they ever gave her ("" if nothing yet), and the last things that moved the scores (newest last). */
        public String firstGift = "";
        final List<String> recent = new ArrayList<>();
        public final Map<String, Long> stamps = new HashMap<>();
        public final Map<String, Integer> counts = new HashMap<>();
        public final Set<String> places = new HashSet<>();

        public Type type() {
            return type;
        }

        public List<String> recent() {
            return List.copyOf(recent);
        }

        public String grudgeWhy() {
            return grudgeWhy;
        }

        public int count(String key) {
            return counts.getOrDefault(key, 0);
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            for (Score s : Score.values()) t.putDouble(s.name(), v[s.ordinal()]);
            t.putLong("at", at);
            t.putDouble("grudge", grudge);
            t.putLong("grudge_at", grudgeAt);
            t.putString("grudge_why", grudgeWhy);
            t.putString("type", type.name());
            t.putString("pending", pending.name());
            t.putLong("pending_since", pendingSince);
            t.putString("first_gift", firstGift);
            ListTag l = new ListTag();
            for (String s : recent) l.add(StringTag.valueOf(s));
            t.put("recent", l);
            CompoundTag st = new CompoundTag(), c = new CompoundTag();
            stamps.forEach(st::putLong);
            counts.forEach(c::putInt);
            t.put("stamps", st);
            t.put("counts", c);
            ListTag pl = new ListTag();
            for (String s : places) pl.add(StringTag.valueOf(s));
            t.put("places", pl);
            return t;
        }

        static Type type(String s) {
            for (Type k : Type.values()) if (k.name().equals(s)) return k;
            return Type.STRANGER;
        }

        static Bond load(CompoundTag t) {
            Bond b = new Bond();
            for (Score s : Score.values()) b.v[s.ordinal()] = t.getDoubleOr(s.name(), 0);
            b.at = t.getLongOr("at", 0);
            b.grudge = t.getDoubleOr("grudge", 0);
            b.grudgeAt = t.getLongOr("grudge_at", 0);
            b.grudgeWhy = t.getStringOr("grudge_why", "");
            b.type = type(t.getStringOr("type", ""));
            b.pending = type(t.getStringOr("pending", ""));
            b.pendingSince = t.getLongOr("pending_since", 0);
            b.firstGift = t.getStringOr("first_gift", "");
            for (var e : t.getListOrEmpty("recent")) e.asString().ifPresent(b.recent::add);
            CompoundTag st = t.getCompoundOrEmpty("stamps"), c = t.getCompoundOrEmpty("counts");
            for (String k : st.keySet()) b.stamps.put(k, st.getLongOr(k, 0));
            for (String k : c.keySet()) b.counts.put(k, c.getIntOr(k, 0));
            for (var e : t.getListOrEmpty("places")) e.asString().ifPresent(b.places::add);
            return b;
        }
    }

    private static final Codec<Bonds> CODEC = CompoundTag.CODEC.xmap(Bonds::new, Bonds::toTag);
    public static final SavedDataType<Bonds> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_bonds"), Bonds::new, CODEC, null);

    private final Map<UUID, Bond> bonds = new HashMap<>();

    public Bonds() {}

    private Bonds(CompoundTag t) {
        for (String k : t.keySet()) try {
            bonds.put(UUID.fromString(k), Bond.load(t.getCompoundOrEmpty(k)));
        } catch (IllegalArgumentException ignored) {
        }
    }

    private CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        bonds.forEach((k, b) -> t.put(k.toString(), b.save()));
        return t;
    }

    public static Bonds get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    static MomoConfig.Relationship cfg() {
        return MomoConfig.get().relationship;
    }

    public static boolean on() {
        return cfg().enabled;
    }

    public Bond of(UUID p) {
        return bonds.computeIfAbsent(p, k -> new Bond());
    }

    /** This player's type now (STRANGER when the whole thing is switched off). */
    public static Type type(ServerPlayer p) {
        return on() ? get(p.level().getServer()).of(p.getUUID()).type : Type.STRANGER;
    }

    static long now(MinecraftServer s) {
        return s.overworld().getGameTime();
    }

    // ---------------------------------------------------------------- the scores

    /** Brings the drift up to date: the scores fade toward 0; the grudge only fades with its own, much slower, time. */
    void settle(Bond b, long now) {
        MomoConfig.Relationship c = cfg();
        if (now > b.at) {
            double k = c.driftHalfLifeDays <= 0 ? 1 : Math.pow(0.5, (now - b.at) / (c.driftHalfLifeDays * 24000));
            for (int i = 0; i < 4; i++) b.v[i] *= k;
        }
        b.at = now;
        if (b.grudge > 0 && now > b.grudgeAt) b.grudge = Math.max(0, b.grudge - (now - b.grudgeAt) / 24000.0 * c.grudgeFadePerDay);
        b.grudgeAt = now;
    }

    public double score(UUID p, Score s, long now) {
        Bond b = of(p);
        settle(b, now);
        return b.v[s.ordinal()];
    }

    public double grudge(UUID p, long now) {
        Bond b = of(p);
        settle(b, now);
        return b.grudge;
    }

    /** Moves one score, and notes why. Affection can't rise above the cap while a grudge stands. */
    public void add(UUID p, Score s, double amount, String why, long now) {
        if (!on() || amount == 0) return;
        Bond b = of(p);
        settle(b, now);
        double before = b.v[s.ordinal()], v = Math.max(-100, Math.min(100, before + amount * cfg().changeScale));
        if (s == Score.AFFECTION && b.grudge > 0) v = Math.min(v, Math.max(before, cfg().grudgeAffectionCap));
        b.v[s.ordinal()] = v;
        b.recent.add(String.format(Locale.ROOT, "%s %+.1f (%s)", s.name().toLowerCase(Locale.ROOT), v - before, why));
        while (b.recent.size() > 20) b.recent.removeFirst();
        setDirty();
    }

    public void set(UUID p, Score s, double value, long now) {
        Bond b = of(p);
        settle(b, now);
        b.v[s.ordinal()] = Math.max(-100, Math.min(100, value));
        setDirty();
    }

    public void setGrudge(UUID p, double value, String why, long now) {
        Bond b = of(p);
        settle(b, now);
        b.grudge = Math.max(0, Math.min(100, value));
        b.grudgeWhy = b.grudge > 0 ? why : "";
        setDirty();
    }

    /** A wrong that lasts. */
    public void grudge(UUID p, double amount, String why, long now) {
        if (!on() || amount <= 0) return;
        setGrudge(p, grudge(p, now) + amount, why, now);
        Bond b = of(p);
        b.v[0] = Math.min(b.v[0], cfg().grudgeAffectionCap);
        b.recent.add(String.format(Locale.ROOT, "grudge %+.1f (%s)", amount, why));
    }

    /** Something that makes up for it (an apology, a gift). */
    public void appease(UUID p, double amount, String why, long now) {
        double g = grudge(p, now);
        if (!on() || g <= 0) return;
        String w = of(p).grudgeWhy;
        setGrudge(p, g - amount, w, now);
        of(p).recent.add(String.format(Locale.ROOT, "grudge %+.1f (%s)", -Math.min(g, amount), why));
    }

    public void forget(UUID p) {
        bonds.remove(p);
        setDirty();
    }

    // ---------------------------------------------------------------- what happens moves them

    /** Something a player did. The amounts are in the config ({@code relationship.changes}): affection, fear, respect, interest, grudge. */
    public static void event(ServerPlayer p, String key) {
        event(p, key, 1, 0);
    }

    /** As above, at most once every {@code cooldown} ticks (0: always). Returns whether it counted. */
    public static boolean event(ServerPlayer p, String key, double times, long cooldown) {
        if (!on() || p.isSpectator()) return false;
        MinecraftServer s = p.level().getServer();
        Bonds all = get(s);
        Bond b = all.of(p.getUUID());
        long now = now(s);
        Long last = b.stamps.get(key);
        if (cooldown > 0 && last != null && now - last < cooldown) return false;
        b.stamps.put(key, now);
        b.counts.merge(key, 1, Integer::sum);
        if (BondEvents.listener != null) BondEvents.listener.happened(p, key);
        double[] c = cfg().changes.get(key);
        if (c == null) return true;
        for (Score k : Score.values()) if (k.ordinal() < c.length) all.add(p.getUUID(), k, c[k.ordinal()] * times, key, now);
        if (c.length > 4) all.grudge(p.getUUID(), c[4] * times, key, now);
        all.setDirty();
        return true;
    }

    /** The first time a player is somewhere (a level, or a kind of place): she respects people who find things. */
    public static void foundPlace(ServerPlayer p, String place) {
        if (!get(p.level().getServer()).of(p.getUUID()).places.add(place)) return;
        get(p.level().getServer()).setDirty();
        net.lal.backrooms.panel.Doings.found(p);
        if (on()) event(p, "found_place");
    }

    public long stamp(UUID p, String key) {
        return of(p).stamps.getOrDefault(key, Long.MIN_VALUE / 2);
    }

    public void stamp(UUID p, String key, long now) {
        of(p).stamps.put(key, now);
        setDirty();
    }

    // ---------------------------------------------------------------- the type

    /** What the scores alone say. */
    public static Type fits(double a, double f, double r, double i) {
        MomoConfig.Relationship c = cfg();
        if (i >= c.obsessionInterest && Math.abs(a) >= c.obsessionAffection) return Type.OBSESSION;
        if (a <= -c.enemyAffection && r >= c.enemyRespect) return Type.ENEMY;
        if (a >= c.friendAffection) return f >= c.fearHigh ? Type.PET : Type.FRIEND;
        if (a <= -c.preyAffection && f >= c.fearHigh) return Type.PREY;
        if (r >= c.rivalRespect && Math.abs(a) < c.friendAffection) return Type.RIVAL;
        return Type.STRANGER;
    }

    /** Types close enough to change straight into each other; anything else goes by way of STRANGER. */
    private static final Map<Type, Set<Type>> NEXT = new EnumMap<>(Map.of(
            Type.STRANGER, Set.of(Type.values()),
            Type.FRIEND, Set.of(Type.STRANGER, Type.PET, Type.RIVAL, Type.OBSESSION),
            Type.PET, Set.of(Type.STRANGER, Type.FRIEND, Type.PREY, Type.OBSESSION),
            Type.RIVAL, Set.of(Type.STRANGER, Type.FRIEND, Type.ENEMY),
            Type.PREY, Set.of(Type.STRANGER, Type.PET, Type.ENEMY, Type.OBSESSION),
            Type.OBSESSION, Set.of(Type.STRANGER, Type.PET, Type.PREY, Type.ENEMY, Type.FRIEND),
            Type.ENEMY, Set.of(Type.STRANGER, Type.RIVAL, Type.PREY, Type.OBSESSION)));

    /** Looks at the scores again. A new type must fit for a while before it takes. Returns {old, new} when it changes, else null. */
    public Type[] update(UUID p, long now) {
        Bond b = of(p);
        settle(b, now);
        Type want = fits(b.v[0], b.v[1], b.v[2], b.v[3]);
        if (want == b.type) { b.pending = want; b.pendingSince = now; return null; }
        if (!NEXT.get(b.type).contains(want)) want = Type.STRANGER;
        if (want != b.pending) { b.pending = want; b.pendingSince = now; setDirty(); return null; }
        if (now - b.pendingSince < cfg().typeHoldTicks) return null;
        Type old = b.type;
        b.type = want;
        b.pendingSince = now;
        b.recent.add("type " + old.id() + " -> " + want.id());
        setDirty();
        return new Type[]{old, want};
    }

    /** Test and command hook. */
    public void forceType(UUID p, Type t, long now) {
        Bond b = of(p);
        b.type = b.pending = t;
        b.pendingSince = now;
        setDirty();
    }

    // ---------------------------------------------------------------- what the type changes

    private static final Map<Type, Map<Tactic, Double>> TACTICS = new EnumMap<>(Type.class);

    private static void tac(Type t, Object... kv) {
        Map<Tactic, Double> m = new EnumMap<>(Tactic.class);
        for (int i = 0; i < kv.length; i += 2) m.put((Tactic) kv[i], (Double) kv[i + 1]);
        TACTICS.put(t, m);
    }

    static {
        tac(Type.FRIEND, Tactic.WALK_OFF, 2.0, Tactic.WATCH_ELSE, 1.5, Tactic.TURN_AWAY, 1.3, Tactic.HUNT, 0.35, Tactic.CONTINUE, 0.6, Tactic.TURN_AROUND, 2.0);
        tac(Type.PET, Tactic.STEP_TOWARD, 2.2, Tactic.HOLD, 2.0, Tactic.VANISH, 0.6, Tactic.WALK_OFF, 0.5, Tactic.HUNT, 0.6);
        tac(Type.RIVAL, Tactic.INVESTIGATE, 2.2, Tactic.HOLD, 1.3, Tactic.VANISH, 0.8, Tactic.WALK_OFF, 0.8);
        tac(Type.PREY, Tactic.HUNT, 2.2, Tactic.CONTINUE, 1.8, Tactic.INVESTIGATE, 1.4, Tactic.WALK_OFF, 0.5, Tactic.TURN_AWAY, 0.6);
        tac(Type.OBSESSION, Tactic.HOLD, 1.8, Tactic.STEP_TOWARD, 1.8, Tactic.VANISH, 0.6, Tactic.INVESTIGATE, 1.5);
        tac(Type.ENEMY, Tactic.HUNT, 1.8, Tactic.INVESTIGATE, 2.5, Tactic.CONTINUE, 1.5, Tactic.STEP_TOWARD, 1.2, Tactic.WATCH_ELSE, 0.6);
    }

    /** How much a tactic suits what this player is to her (1: no difference). */
    public static double tactic(Type type, Tactic t) {
        return TACTICS.getOrDefault(type, Map.of()).getOrDefault(t, 1.0);
    }

    /** How ready she is to hunt this kind of player (1: as ever; never 0). */
    public static double hunting(Type t) {
        return switch (t) { case FRIEND -> 0.35; case PET -> 0.45; case PREY -> 1.8; case ENEMY -> 1.5; case OBSESSION -> 1.1; default -> 1; };
    }

    /** Whether a hunt she was going to start (or not) goes ahead, given who it is. She never starts hunting before her progression allows it. */
    public static boolean tempered(boolean hunts, boolean mayHunt, ServerPlayer p, net.minecraft.util.RandomSource r) {
        double f = p == null ? 1 : hunting(type(p));
        if (hunts) return f >= 1 || r.nextDouble() < f;
        return mayHunt && f > 1 && r.nextDouble() < (f - 1) * 0.25;
    }

    /** How likely she is to turn up for this player at all, against a stranger. */
    public static double attention(Type t, boolean company) {
        return switch (t) { case OBSESSION -> 1.6; case PET -> 1.25; case PREY -> 1.35; case ENEMY -> company ? 2.0 : 1.25; case FRIEND -> 0.85; default -> 1; };
    }

    /** What mood she comes in: extra weight on some dispositions. */
    public static Map<Personality.Disposition, Double> moods(Type t) {
        return switch (t) {
            case FRIEND -> Map.of(Personality.Disposition.CURIOUS, 1.5, Personality.Disposition.WATCHFUL, 1.0);
            case PET -> Map.of(Personality.Disposition.WATCHFUL, 2.0, Personality.Disposition.PATIENT, 1.0);
            case RIVAL -> Map.of(Personality.Disposition.INVESTIGATIVE, 2.0, Personality.Disposition.PATIENT, 1.0);
            case PREY -> Map.of(Personality.Disposition.AGGRESSIVE, 2.5, Personality.Disposition.DECEPTIVE, 1.5);
            case OBSESSION -> Map.of(Personality.Disposition.WATCHFUL, 2.0, Personality.Disposition.CURIOUS, 2.0);
            case ENEMY -> Map.of(Personality.Disposition.AGGRESSIVE, 1.5, Personality.Disposition.INVESTIGATIVE, 1.5, Personality.Disposition.DECEPTIVE, 1.5);
            default -> Map.of();
        };
    }

    // ---------------------------------------------------------------- favourites

    /** Of the players here now, the one she likes and thinks about most ({@code best}) or least; null with fewer than two, or while nobody stands out. */
    public static ServerPlayer favourite(MinecraftServer s, boolean best) {
        if (!on() || !cfg().jealousy) return null;
        List<ServerPlayer> ps = s.getPlayerList().getPlayers();
        if (ps.size() < 2) return null;
        Bonds b = get(s);
        long now = now(s);
        ServerPlayer out = null;
        double at = 0;
        for (ServerPlayer p : ps) {
            double v = b.score(p.getUUID(), Score.AFFECTION, now) + b.score(p.getUUID(), Score.INTEREST, now);
            if (best ? v > at + 5 : v < at - 5) { at = v; out = p; }
        }
        return out;
    }

    /** /momo relation: everything, for operators. */
    public static String describe(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        Bonds all = get(s);
        Bond b = all.of(p.getUUID());
        long now = now(s);
        StringBuilder o = new StringBuilder(p.getGameProfile().name()).append(": ").append(b.type.id());
        if (b.pending != b.type) o.append(" (turning ").append(b.pending.id()).append(')');
        for (Score k : Score.values()) o.append(String.format(Locale.ROOT, "\n%s %.1f", k.name().toLowerCase(Locale.ROOT), all.score(p.getUUID(), k, now)));
        o.append(String.format(Locale.ROOT, "\ngrudge %.1f%s", all.grudge(p.getUUID(), now), b.grudgeWhy.isEmpty() ? "" : " (" + b.grudgeWhy + ")"));
        ServerPlayer f = favourite(s, true), l = favourite(s, false);
        o.append("\nfavourite: ").append(f == null ? "-" : f.getGameProfile().name()).append(", least: ").append(l == null ? "-" : l.getGameProfile().name());
        o.append("\nfirst gift to her: ").append(b.firstGift.isEmpty() ? "-" : b.firstGift);
        List<String> r = b.recent;
        o.append("\nrecent: ").append(r.isEmpty() ? "-" : String.join("; ", r.subList(Math.max(0, r.size() - 8), r.size())));
        return o.toString();
    }
}
