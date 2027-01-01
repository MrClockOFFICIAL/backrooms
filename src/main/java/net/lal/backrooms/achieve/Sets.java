package net.lal.backrooms.achieve;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.SupplyBoxBlock;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.dreamworld.DreamLayout;
import net.lal.backrooms.level1.halls.Bases;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.rdd.Papers;
import net.lal.backrooms.scare.DeathJumpscares;
import net.minecraft.server.level.ServerPlayer;

/**
 * Things there are so many of, all of which somebody might find. What's in each is asked of the mod's own lists every time, never written down here: a new paper, tape, level or
 * creature makes its set bigger by itself. (Somebody who has finished one keeps the achievement when it grows.)
 */
public final class Sets {
    private Sets() {}

    private static final Map<String, Supplier<Set<String>>> ALL = new LinkedHashMap<>();

    static {
        ALL.put("levels", () -> new LinkedHashSet<>(BackroomsDims.LEVELS));
        ALL.put("secret_levels", () -> new LinkedHashSet<>(BackroomsDims.SECRET));
        ALL.put("box_sizes", () -> { Set<String> s = new LinkedHashSet<>(); for (SupplyBoxBlock.Size z : SupplyBoxBlock.Size.values()) s.add(z.name()); return s; });
        ALL.put("settlements", () -> new LinkedHashSet<>(List.of(Bases.NAMES)));
        ALL.put("dream_places", () -> new LinkedHashSet<>(List.of(DreamLayout.IDS).subList(DreamLayout.FIRST, DreamLayout.AREAS)));
        ALL.put("killers", () -> new LinkedHashSet<>(DeathJumpscares.KILLERS.keySet()));
        ALL.put("tapes", () -> new LinkedHashSet<>(Cassettes.rareTapes()));
    }

    public static Set<String> names() { return ALL.keySet(); }

    /** All there is of it. */
    public static Set<String> of(String set) { return ALL.get(set).get(); }

    /** They've been to, met or found this one. */
    public static void found(ServerPlayer p, String set, String thing) {
        if (!Feats.counts(p)) return;
        Tally t = Tally.of(p);
        if (!t.put(set, thing)) return;
        Set<String> all = of(set);
        long have = all.stream().filter(t.all(set)::contains).count();
        Feats.fire(Feats.COUNTED, p, set, have);
        if (have == all.size()) Feats.fire(Feats.COMPLETED, p, set);
    }

    /** The papers that turn up only in the poolrooms or the Water Damage, and all of them. */
    public static List<String> WET = List.of("poolrooms", "water");

    /** They've read another paper. */
    public static void read(ServerPlayer p, int doc) {
        if (!Feats.counts(p)) return;
        Set<Integer> have = new java.util.HashSet<>(Papers.read(p));
        Feats.fire(Feats.READ_PAPER, p, Lore.titleOf(doc), have.stream().filter(d -> d >= Lore.FIRST).count());
        if (WET.contains(Lore.placeOf(doc)) && WET.stream().allMatch(w -> have.containsAll(Lore.at(w)))) Feats.fire(Feats.COMPLETED, p, "wet_papers");
        if (have.size() >= Lore.count() && Lore.places().stream().allMatch(w -> have.containsAll(Lore.at(w)))) Feats.fire(Feats.COMPLETED, p, "papers");
    }
}
