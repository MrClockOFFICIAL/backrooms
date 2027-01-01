package net.lal.backrooms.achieve;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * What's counted for the achievements, kept with each player (through death too): numbers, and sets of things they've been to, met or found.
 *
 * <p>Three kinds of number. Plain names are for good. Those that begin {@code visit.} are this <b>visit</b>'s: from coming into the backrooms to leaving or dying, whichever is
 * first. Those that begin {@code life.} go with either too. Those that begin {@code trip.} are this <b>trip</b>'s: from coming in to getting out, however often you die on the way (dying leaves you in Level 0).
 */
public final class Tally {
    private static final Codec<Tally> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("counts", Map.of()).forGetter(t -> t.counts),
            Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("sets", Map.of()).forGetter(t -> {
                Map<String, List<String>> m = new HashMap<>();
                t.sets.forEach((k, v) -> m.put(k, List.copyOf(v)));
                return m;
            })).apply(i, Tally::new));
    public static final AttachmentType<Tally> TYPE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "tally"),
            b -> b.persistent(CODEC).initializer(() -> new Tally(Map.of(), Map.of())).copyOnDeath());

    private final Map<String, Long> counts;
    private final Map<String, Set<String>> sets = new HashMap<>();

    private Tally(Map<String, Long> counts, Map<String, List<String>> sets) {
        this.counts = new HashMap<>(counts);
        sets.forEach((k, v) -> this.sets.put(k, new LinkedHashSet<>(v)));
    }

    public static Tally of(ServerPlayer p) { return p.getAttachedOrCreate(TYPE); }

    public long get(String name) { return counts.getOrDefault(name, 0L); }
    public boolean has(String name) { return counts.containsKey(name); }
    public void set(String name, long n) { counts.put(name, n); }
    public void clear(String name) { counts.remove(name); }
    public long add(String name, long n) { return counts.merge(name, n, Long::sum); }
    public Set<String> all(String set) { return sets.getOrDefault(set, Set.of()); }
    /** True the first time. */
    public boolean put(String set, String thing) { return sets.computeIfAbsent(set, k -> new LinkedHashSet<>()).add(thing); }

    void endVisit() { counts.keySet().removeIf(k -> k.startsWith("visit.")); sets.keySet().removeIf(k -> k.startsWith("visit.")); }
    void endLife() { counts.keySet().removeIf(k -> k.startsWith("life.")); }
    void endTrip() { counts.keySet().removeIf(k -> k.startsWith("trip.")); }
}
