package net.lal.backrooms.momo.mind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * What Momo has learned about each player, kept with the world, and fading with time (a half-life in the mind config).
 * <ul>
 * <li><b>expectations</b>: for each thing she does, how used to it this player is. It only grows when the player actually
 *     witnessed it (she was in their view when she did it), so she learns what they've seen, not what she's done;</li>
 * <li><b>escapes</b>: how this player gets away (up or down a floor, into a small room, through a doorway, by running far, by
 *     standing their ground and staring);</li>
 * <li><b>recent</b>: what she did lately to this player (so she doesn't repeat herself), and the last encounters (where, how
 *     they ended, and whether they really did);</li>
 * <li><b>cooldowns</b>: when each of the uncanny events last happened to them.</li>
 * </ul>
 */
public class BehavioralMemory extends SavedData {
    /** An encounter remembered: where (dimension and place), when, how it ended, and whether it was left unfinished. */
    public record Note(String dim, long pos, long at, String outcome, boolean unfinished) {
        static final Codec<Note> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("dim").forGetter(Note::dim),
                Codec.LONG.fieldOf("pos").forGetter(Note::pos), Codec.LONG.fieldOf("at").forGetter(Note::at),
                Codec.STRING.fieldOf("outcome").forGetter(Note::outcome), Codec.BOOL.fieldOf("unfinished").forGetter(Note::unfinished)).apply(i, Note::new));

        public BlockPos blockPos() {
            return BlockPos.of(pos);
        }
    }

    /** One player's record. Values are stored with the time they were last updated, and decay when read. */
    public static final class Mind {
        final Map<String, Double> expect = new HashMap<>();
        final Map<String, Long> expectAt = new HashMap<>();
        final Map<String, Double> escapes = new HashMap<>();
        final Map<String, Long> escapesAt = new HashMap<>();
        final List<String> recent = new ArrayList<>();
        final List<Note> notes = new ArrayList<>();
        final Map<String, Long> cooldowns = new HashMap<>();

        static final Codec<Mind> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("expect").forGetter(m -> m.expect),
                Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("expect_at").forGetter(m -> m.expectAt),
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("escapes").forGetter(m -> m.escapes),
                Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("escapes_at").forGetter(m -> m.escapesAt),
                Codec.STRING.listOf().fieldOf("recent").forGetter(m -> m.recent),
                Note.CODEC.listOf().fieldOf("notes").forGetter(m -> m.notes),
                Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("cooldowns").forGetter(m -> m.cooldowns)).apply(i, (a, b, c, d, e, f, g) -> {
            Mind m = new Mind();
            m.expect.putAll(a);
            m.expectAt.putAll(b);
            m.escapes.putAll(c);
            m.escapesAt.putAll(d);
            m.recent.addAll(e);
            m.notes.addAll(f);
            m.cooldowns.putAll(g);
            return m;
        }));
    }

    static final Codec<BehavioralMemory> CODEC = Codec.unboundedMap(Codec.STRING, Mind.CODEC).xmap(BehavioralMemory::new, b -> {
        Map<String, Mind> out = new HashMap<>();
        b.minds.forEach((k, v) -> out.put(k.toString(), v));
        return out;
    });
    public static final SavedDataType<BehavioralMemory> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_mind"),
            BehavioralMemory::new, CODEC, null);

    final Map<UUID, Mind> minds = new HashMap<>();

    public BehavioralMemory() {}

    private BehavioralMemory(Map<String, Mind> m) {
        m.forEach((k, v) -> {
            try {
                minds.put(UUID.fromString(k), v);
            } catch (IllegalArgumentException ignored) {
            }
        });
    }

    public static BehavioralMemory get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Mind of(UUID player) {
        return minds.computeIfAbsent(player, k -> new Mind());
    }

    static double decay(double v, long since, long now) {
        double half = Math.max(1, MindConfig.get().behavioralMemoryHalfLife);
        return v * Math.pow(0.5, Math.max(0, now - since) / half);
    }

    // ---------------------------------------------------------------- what they expect of her

    /** The player saw her do this. */
    public void witnessed(UUID player, String what, long now) {
        Mind m = of(player);
        m.expect.put(what, expectation(player, what, now) + 1);
        m.expectAt.put(what, now);
        setDirty();
    }

    /** How used to this the player is (0 = never seen it; grows with each sighting, fades with time). */
    public double expectation(UUID player, String what, long now) {
        Mind m = of(player);
        Double v = m.expect.get(what);
        return v == null ? 0 : decay(v, m.expectAt.getOrDefault(what, now), now);
    }

    /** She did this (seen or not): kept in a short list so she doesn't repeat herself. */
    public void did(UUID player, String what) {
        Mind m = of(player);
        m.recent.add(what);
        while (m.recent.size() > 12) m.recent.removeFirst();
        setDirty();
    }

    /** How many of her last few actions toward this player were this one. */
    public int recentCount(UUID player, String what, int lastN) {
        List<String> r = of(player).recent;
        int n = 0;
        for (int i = Math.max(0, r.size() - lastN); i < r.size(); i++) if (r.get(i).equals(what)) n++;
        return n;
    }

    public List<String> recent(UUID player) {
        return List.copyOf(of(player).recent);
    }

    // ---------------------------------------------------------------- how they get away

    public void escaped(UUID player, String how, long now) {
        Mind m = of(player);
        Double v = m.escapes.get(how);
        m.escapes.put(how, (v == null ? 0 : decay(v, m.escapesAt.getOrDefault(how, now), now)) + 1);
        m.escapesAt.put(how, now);
        setDirty();
    }

    /** Their habit, if they have one strong enough to anticipate (seen at least twice, and more than any other). */
    public String habit(UUID player, long now) {
        Mind m = of(player);
        String best = null;
        double bv = 1.6;
        for (var e : m.escapes.entrySet()) {
            double v = decay(e.getValue(), m.escapesAt.getOrDefault(e.getKey(), now), now);
            if (v > bv) { bv = v; best = e.getKey(); }
        }
        return best;
    }

    public Map<String, Double> escapes(UUID player, long now) {
        Mind m = of(player);
        Map<String, Double> out = new HashMap<>();
        m.escapes.forEach((k, v) -> out.put(k, decay(v, m.escapesAt.getOrDefault(k, now), now)));
        return out;
    }

    // ---------------------------------------------------------------- encounters, and the uncanny events' cooldowns

    public void noteEncounter(UUID player, String dim, BlockPos pos, long now, String outcome, boolean unfinished) {
        Mind m = of(player);
        m.notes.add(new Note(dim, pos.asLong(), now, outcome, unfinished));
        while (m.notes.size() > 10) m.notes.removeFirst();
        setDirty();
    }

    /** The latest encounter left unfinished (not yet picked up again), if any. */
    public Note unfinished(UUID player) {
        List<Note> n = of(player).notes;
        for (int i = n.size() - 1; i >= 0; i--) if (n.get(i).unfinished()) return n.get(i);
        return null;
    }

    public void closeUnfinished(UUID player) {
        List<Note> n = of(player).notes;
        for (int i = 0; i < n.size(); i++) if (n.get(i).unfinished()) n.set(i, new Note(n.get(i).dim(), n.get(i).pos(), n.get(i).at(), n.get(i).outcome(), false));
        setDirty();
    }

    public List<Note> notes(UUID player) {
        return List.copyOf(of(player).notes);
    }

    public long lastTime(UUID player, String key) {
        return of(player).cooldowns.getOrDefault(key, Long.MIN_VALUE / 4);
    }

    public void stamp(UUID player, String key, long now) {
        of(player).cooldowns.put(key, now);
        setDirty();
    }

    public Map<String, Long> cooldowns(UUID player) {
        return Map.copyOf(of(player).cooldowns);
    }

    public void forget(UUID player) {
        minds.remove(player);
        setDirty();
    }
}
