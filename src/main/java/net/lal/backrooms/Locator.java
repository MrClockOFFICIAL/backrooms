package net.lal.backrooms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.OosnaDen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * What {@code /backrooms locate} looks for beyond the teleporter blocks: named places (Momo's den, the way into each level, and the
 * secret ones, typed only), and a seek-ahead for Level 0 that builds sections outward, a few ticks apart, until a crawl hole turns up.
 * A named place is always answered: from where it is, or, for one that isn't built yet, from where it will be.
 */
public final class Locator {
    private Locator() {}

    /** A place: which dimension, where, and what it is (and {@code built}: whether it exists yet). */
    public record Place(ResourceKey<Level> dim, BlockPos pos, String what, boolean built, String go) {
        public Place(ResourceKey<Level> dim, BlockPos pos, String what, boolean built) { this(dim, pos, what, built, null); }
    }

    /** The words anyone may use (and are suggested). */
    public static final List<String> PUBLIC = List.of("momo_den", "level0", "fisher_mill", "motion", "parking_lot", "potholes", "poolrooms");
    /** Typed only: never suggested, never in the help (these are secret places). */
    public static final List<String> SECRET = List.of("oosna", "oosna_entrance");

    public static boolean isPlace(String w) {
        return PUBLIC.contains(w) || SECRET.contains(w);
    }

    /** Where a named place is, nearest {@code from} first; empty only if this world can't have it (no Lattice, say). */
    public static List<Place> find(MinecraftServer server, String word, ResourceKey<Level> dim, BlockPos from) {
        List<Place> out = new ArrayList<>();
        switch (word) {
            case "oosna" -> {
                ServerLevel L = Lattice.level(server);
                if (L != null) out.add(new Place(Lattice.KEY, OosnaDen.doorSpot(L.getSeed()), "the door of the den", true));
            }
            case "oosna_entrance" -> {
                ServerLevel L = Lattice.level(server);
                if (L != null) out.add(new Place(Lattice.KEY, OosnaDen.entrance(L.getSeed()), "the way into the den", true));
            }
            case "momo_den" -> {
                ServerLevel fm = server.getLevel(BackroomsDims.FISHER_MILL);
                if (fm != null) for (BlockPos min : FisherMills.get(fm).mins()) out.add(new Place(BackroomsDims.FISHER_MILL, FisherMillGenerator.denDoorFrom(min), "the door of Momo's den, in the basement", true));
                if (out.isEmpty())
                    out.add(new Place(BackroomsDims.FISHER_MILL, new BlockPos(0, 40, 0), "the first Fisher Mill, where Momo's den will be: not built yet (crawl into one)", false));
            }
            default -> {
                List<net.minecraft.world.level.block.Block> only = switch (word) {
                    case "level0" -> Teleporters.KINDS.get("generator");
                    case "fisher_mill" -> Teleporters.KINDS.get("crawl_hole");
                    case "motion", "parking_lot" -> Teleporters.KINDS.get("door");
                    case "potholes" -> Teleporters.KINDS.get("manhole");
                    default -> Teleporters.KINDS.get("sewer_grate");
                };
                ServerLevel here = server.getLevel(dim);
                if (here != null)
                    for (Teleporters.Found f : Teleporters.find(here, from, only)) out.add(new Place(dim, f.pos(), f.what(), true));
            }
        }
        out.sort(java.util.Comparator.comparingDouble(p -> p.dim() == dim ? p.pos().distSqr(from) : Double.MAX_VALUE));
        return out;
    }

    /** Recorded crawl holes in a dimension (anywhere in it, loaded or not), as Found entries. */
    public static List<Teleporters.Found> recordedCrawlHoles(MinecraftServer server, ResourceKey<Level> dim) {
        List<Teleporters.Found> out = new ArrayList<>();
        for (Landmarks.At a : Landmarks.get(server).all("crawl_hole"))
            if (a.dimension().equals(dim.identifier().toString()))
                out.add(new Teleporters.Found(a.pos(), BackroomsMod.CRAWL_HOLE, "a crawl hole into the Fisher Mill"));
        return out;
    }


    // ---- /backrooms locate|go [level] [thing] ----

    /** A level: the word for it, its dimension, whether it's a secret (typed only), and its word for {@code /backrooms go}. */
    public record Lvl(String word, ResourceKey<Level> dim, boolean secret, String go, int layer) {
        public Lvl(String word, ResourceKey<Level> dim, boolean secret, String go) { this(word, dim, secret, go, -1); }
    }

    public static final List<Lvl> LEVELS = List.of(
            new Lvl("level0", BackroomsDims.LEVEL0, false, "level0"),
            new Lvl("parking_lot", net.lal.backrooms.level1.Level1.KEY, false, "parking_lot"),
            new Lvl("motion", net.lal.backrooms.level94.Level94.KEY, false, "motion"),
            new Lvl("fisher_mill", BackroomsDims.FISHER_MILL, false, "fisher_mill"),
            new Lvl("potholes", net.lal.backrooms.potholes.PotholesData.DIMENSION, false, "potholes"),
            new Lvl("poolrooms", net.lal.backrooms.pools.Poolrooms.KEY, false, "poolrooms"),
            new Lvl("dreamworld", net.lal.backrooms.dreamworld.Dreamworld.KEY, false, "dreamworld"),
            new Lvl("studio", BackroomsDims.LEVEL0, true, "studio", Strata.STUDIO),
            new Lvl("basement", BackroomsDims.LEVEL0, false, "basement", Strata.BASEMENT),
            new Lvl("water_damage", BackroomsDims.LEVEL0, false, "water_damage", Strata.WATER),
            new Lvl("collective", net.lal.backrooms.collective.Collective.KEY, true, "collective"),
            new Lvl("clock", net.lal.backrooms.clock.ClockDimension.KEY, true, "clock"),
            new Lvl("lattice", Lattice.KEY, true, "oosna"));

    /** Level 0's rooms (every module variant, plus the furnished rooms), as {@code /backrooms locate level0 <room>} words. */
    public static final List<String> L0_ROOMS = List.of("break_room", "chamfered_passages", "colonnade", "dead_lights", "exhibit_corridor", "furniture_pile",
            "garage_street", "laboratory", "leaning_pillars", "living_corner", "lone_chair", "long_hall", "low_rooms", "overhang", "pit_grid", "showroom",
            "storage", "sunken_holes", "thresholds", "furnished", "deep_frames", "auditorium", "attic", "mannequins", "store", "window_wall", "atrium");
    public static final List<String> L0_WAYS = List.of("crawl_ladder", "upper_stair", "crawl_hole", "generator");
    public static final List<String> L0_SECRET = List.of("studio_stair", "deep_pit", "exit", "fake_exit", "lodger");
    public static final List<String> LAYER_STAIRS = List.of("basement_stair", "water_stair");

    public static Lvl level(String word) {
        for (Lvl l : LEVELS) if (l.word().equals(word)) return l;
        return null;
    }

    /** The things in a level you can name after it (the secret ones only if asked for); "way_in" is always first. */
    public static List<String> things(String level, boolean withSecret) {
        List<String> out = new ArrayList<>();
        out.add("way_in");
        switch (level) {
            case "level0" -> { out.addAll(List.of("rooms", "stairs")); out.addAll(L0_WAYS); out.addAll(L0_ROOMS); if (withSecret) out.addAll(L0_SECRET); }
            case "fisher_mill" -> out.add("momo_den");
            case "poolrooms" -> { out.addAll(net.lal.backrooms.pools.DeckFloors.THINGS); if (withSecret) out.add("glass_floor"); }
            case "dreamworld" -> { out.addAll(List.of(net.lal.backrooms.dreamworld.DreamLayout.IDS)); out.add("hole"); }
            case "studio" -> out.addAll(List.of("hollow_suburb", "red_street", "orchestra_hall", "television_set", "theatre", "strange_room"));
            case "lattice" -> out.addAll(List.of("den", "entrance"));
            default -> { }
        }
        return out;
    }

    /** The landmark kind(s) Level 0 writes down for a thing (comma-separated for the groups "rooms" and "stairs"), or null if it isn't one of those. */
    public static String l0Kind(String thing) {
        if (thing.equals("rooms")) return String.join(",", L0_ROOMS.stream().map(r -> "l0:" + r).toList());
        if (thing.equals("stairs")) return "l0:crawl_ladder,l0:upper_stair";
        return L0_ROOMS.contains(thing) || thing.equals("crawl_ladder") || thing.equals("upper_stair") || L0_SECRET.contains(thing) && !thing.equals("lodger") ? "l0:" + thing : null;
    }

    /** Every landmark of these kinds (comma-separated). */
    public static List<Landmarks.At> allOf(MinecraftServer server, String kinds) {
        List<Landmarks.At> out = new ArrayList<>();
        for (String k : kinds.split(",")) out.addAll(Landmarks.get(server).all(k));
        return out;
    }

    /** Where {@code thing} of {@code level} is, nearest {@code from} first (empty: none built / none in this world). */
    public static List<Place> findThing(MinecraftServer server, String level, String thing, ResourceKey<Level> dim, BlockPos from) {
        Lvl lv = level(level);
        List<Place> out = new ArrayList<>();
        if (lv == null) return out;
        String k = level.equals("level0") ? l0Kind(thing) : null;
        if (k != null) {
            for (String one : k.split(","))
                for (Landmarks.At a : Landmarks.get(server).all(one))
                    if (a.dimension().equals(lv.dim().identifier().toString())) out.add(new Place(lv.dim(), a.pos(), one.substring(3).replace('_', ' '), true));
        } else if (thing.equals("lodger")) {
            ServerLevel L0 = server.getLevel(BackroomsDims.LEVEL0);
            if (L0 != null)
                for (var e : L0.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.lal.backrooms.lodger.LodgerEntity.class), x -> true))
                    out.add(new Place(BackroomsDims.LEVEL0, e.blockPosition(), "the Lodger (somewhere in the ceilings)", true));
        } else if (thing.equals("way_in") || thing.equals("crawl_hole") || thing.equals("generator")) {
            if (level.equals("basement") || level.equals("water_damage")) {
                for (Landmarks.At a : Landmarks.get(server).all(level.equals("basement") ? "l0:basement_stair" : "l0:water_stair"))
                    out.add(new Place(BackroomsDims.LEVEL0, a.pos(), level.equals("basement") ? "a staircase down to the Basement" : "a staircase down to Water Damage", true));
                if (level.equals("water_damage")) for (Landmarks.At a : Landmarks.get(server).all("l0:rotten_patch")) out.add(new Place(BackroomsDims.LEVEL0, a.pos(), "a rotten patch that drops into Water Damage", true));
            } else if (level.equals("studio")) {
                for (Landmarks.At a : Landmarks.get(server).all("l0:studio_stair")) out.add(new Place(BackroomsDims.LEVEL0, a.pos(), "a staircase down to the Studio", true));
                for (Landmarks.At a : Landmarks.get(server).all("l0:deep_pit")) out.add(new Place(BackroomsDims.LEVEL0, a.pos(), "a bottomless pit into the Studio", true));
            } else if (level.equals("level0") && thing.equals("crawl_hole")) {
                ServerLevel L0 = server.getLevel(BackroomsDims.LEVEL0);
                if (L0 != null) for (Teleporters.Found f : Teleporters.find(L0, from, Teleporters.KINDS.get("crawl_hole"))) out.add(new Place(BackroomsDims.LEVEL0, f.pos(), f.what(), true));
                if (L0 != null) for (Teleporters.Found f : recordedCrawlHoles(server, BackroomsDims.LEVEL0)) out.add(new Place(BackroomsDims.LEVEL0, f.pos(), f.what(), true));
            } else if (isPlace(level)) out.addAll(find(server, level, dim, from));
            else {
                ServerLevel there = server.getLevel(lv.dim());                      // collective, clock, dreamworld, lattice: the level itself
                if (there != null) out.add(new Place(lv.dim(), there.getRespawnData().pos(), BackroomsDims.name(lv.dim()), true, lv.go()));
            }
        } else if (level.equals("poolrooms")) {                                     // worked out from the seed, built or not
            ServerLevel P = server.getLevel(lv.dim());
            if (P != null)
                for (BlockPos q : net.lal.backrooms.pools.DeckFloors.find(net.lal.backrooms.pools.Poolrooms.builder(P), thing, dim == lv.dim() ? from.getX() : 0, dim == lv.dim() ? from.getZ() : 0))
                    out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true, dim == lv.dim() ? null : "poolrooms " + thing));
        } else if (level.equals("fisher_mill") && thing.equals("momo_den")) out.addAll(find(server, "momo_den", dim, from));
        else if (level.equals("studio") && (thing.equals("hollow_suburb") || thing.equals("red_street")))
            out.add(new Place(lv.dim(), new BlockPos(thing.equals("red_street") ? net.lal.backrooms.studio.Studio.STREET_X : net.lal.backrooms.studio.Studio.SUBURB_X, Strata.STUDIO_FLOOR + 1, 0),
                    thing.replace('_', ' '), true, thing));
        else if (level.equals("studio") && server.getLevel(lv.dim()) != null)
            for (BlockPos q : net.lal.backrooms.studio.StudioRegions.find(server.getLevel(lv.dim()), thing, from)) out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true));
        else if (level.equals("dreamworld") && thing.equals("hole")) {
            var dc = net.lal.backrooms.dreamworld.DreamConfig.get();
            out.add(new Place(lv.dim(), new BlockPos(dc.pitX, net.lal.backrooms.dreamworld.DreamLayout.natural(dc.pitX, dc.pitZ), dc.pitZ), "the hole back to Motion", true, "dream_hole"));
        } else if (level.equals("dreamworld")) out.add(new Place(lv.dim(), BlockPos.ZERO.atY(64), "the dream area " + thing.replace('_', ' '), true, "dream_" + thing));
        else if (level.equals("lattice")) out.addAll(find(server, thing.equals("den") ? "oosna" : "oosna_entrance", dim, from));
        out.sort(java.util.Comparator.comparingDouble(p -> p.dim() == dim ? p.pos().distSqr(from) : Double.MAX_VALUE));
        return out;
    }

    // ---- seek-ahead in Level 0 ----

    private static final int MAX_TILES = 400;
    private static final int GAP = 6;                                  // ticks between sections built
    private static final Map<UUID, Seek> SEEKS = new HashMap<>();

    private static final class Seek {
        final int tx0, tz0, f, k;
        final int before;
        String kind = "crawl_hole";
        boolean go;
        int n;
        int[] cur;
        long next;
        Seek(int tx0, int tz0, int f, int k, int before) { this.tx0 = tx0; this.tz0 = tz0; this.f = f; this.k = k; this.before = before; }
    }

    /** Start (or restart) a seek for this player in Level 0. False if it can't (not in Level 0 on a built section). */
    public static boolean startSeek(ServerPlayer p) { return startSeek(p, "crawl_hole", false); }

    /** The same, for any landmark kind Level 0 writes down; with {@code go}, the player is taken there when one turns up. */
    public static boolean startSeek(ServerPlayer p, String kind, boolean go) {
        ServerLevel L0 = Level0Dimension.level(p.level().getServer());
        if (L0 == null || p.level() != L0) return false;
        int tx = Math.floorDiv(p.getBlockX(), BackroomsGenerator.TILE), tz = Math.floorDiv(p.getBlockZ(), BackroomsGenerator.TILE);
        BackroomsTiles tiles = BackroomsTiles.get(L0);
        Integer f = tiles.floorY(tx, tz);
        if (f == null) return false;
        int k = tiles.isV2(tx, tz) && !tiles.isV3(tx, tz) ? Math.max(0, BackroomsGenerator.floorOf(f, p.getY())) : 0;
        Seek sk = new Seek(tx, tz, f, k, allOf(L0.getServer(), kind).size());
        sk.kind = kind;
        sk.go = go;
        SEEKS.put(p.getUUID(), sk);
        return true;
    }

    /** The n-th tile of a square spiral around the origin tile. */
    private static int[] spiral(int n) {
        if (n == 0) return new int[]{0, 0};
        int r = (int) Math.ceil((Math.sqrt(n + 1) - 1) / 2);
        int side = 2 * r, base = (2 * r - 1) * (2 * r - 1), i = n - base;
        int s = i / side, o = i % side;
        return switch (s) {
            case 0 -> new int[]{r, -r + 1 + o};
            case 1 -> new int[]{r - 1 - o, r};
            case 2 -> new int[]{-r, r - 1 - o};
            default -> new int[]{-r + 1 + o, -r};
        };
    }

    /** Every tick: builds the next section outward for each seeking player, and answers when a crawl hole appears. */
    public static void tick(MinecraftServer server) {
        if (SEEKS.isEmpty()) return;
        ServerLevel L0 = Level0Dimension.level(server);
        var it = SEEKS.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Seek s = e.getValue();
            if (p == null || L0 == null || p.level() != L0) { it.remove(); continue; }
            if (L0.getGameTime() < s.next) continue;
            List<Landmarks.At> now = allOf(server, s.kind);
            if (now.size() > s.before) {
                BlockPos best = null;
                for (Landmarks.At a : now.subList(s.before, now.size()))
                    if (best == null || a.pos().distSqr(p.blockPosition()) < best.distSqr(p.blockPosition())) best = a.pos();
                String at = best.getX() + " " + best.getY() + " " + best.getZ();
                String name = s.kind.equals("crawl_hole") ? "a crawl hole into the Fisher Mill" : s.kind.contains(",") ? "one" : s.kind.replace("l0:", "").replace('_', ' ');
                if (s.go) {
                    BackroomsDims.noteEntry(p);
                    BackroomsDims.send(p, L0, best.getX() + 0.5, best.getY(), best.getZ() + 0.5, p.getYRot());
                    p.sendSystemMessage(Component.literal("Found one, built ahead for you: " + name + ". Taking you there.").withStyle(ChatFormatting.GOLD));
                } else
                p.sendSystemMessage(Component.literal("Found one, built ahead for you: " + name + ", " + net.lal.backrooms.potholes.ObeliskItems.describe(p.blockPosition(), best) + " [" + at + "]")
                        .withStyle(ChatFormatting.GOLD));
                it.remove();
                continue;
            }
            if (s.n >= MAX_TILES) {
                p.sendSystemMessage(Component.literal("Still none found after " + MAX_TILES + " sections. Run it again to keep going.").withStyle(ChatFormatting.GRAY));
                it.remove();
                continue;
            }
            BackroomsTiles tiles = BackroomsTiles.get(L0);
            // the next section out that isn't built yet (one floor per step), skipping what's there
            boolean built = false;
            while (s.n < MAX_TILES && !built) {
                if (s.cur == null) s.cur = spiral(s.n);
                int tx = s.tx0 + s.cur[0], tz = s.tz0 + s.cur[1];
                if (tiles.has(tx, tz) && !tiles.isNew(tx, tz)) { s.n++; s.cur = null; continue; }        // an old section: left as it was
                if (tiles.isNew(tx, tz) && tiles.hasFloor(tx, tz, tiles.floorY(tx, tz) + (tiles.isV3(tx, tz) ? 0 : s.k) * net.lal.backrooms.level0.L0Config.PITCH)) { s.n++; s.cur = null; continue; }
                if (!Level0Dimension.chunksReady(L0, tx, tz)) break;                                    // loading first; try again next time
                BackroomsGenerator.generateFloor(L0, tx, tz, s.k, s.f, null, L0.getRandom());
                s.n++;
                s.cur = null;
                built = true;
            }
            s.next = L0.getGameTime() + GAP;
        }
    }

    public static void clear() {
        SEEKS.clear();
    }
}
