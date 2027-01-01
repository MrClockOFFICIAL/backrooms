package net.lal.backrooms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
                if (fm != null) for (BlockPos door : FisherMills.get(fm).denDoors()) out.add(new Place(BackroomsDims.FISHER_MILL, door, "the door of Momo's den, in the basement", true));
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
        for (Landmarks.At a : Landmarks.get(server).all("torn_wall"))
            if (a.dimension().equals(dim.identifier().toString()))
                out.add(new Teleporters.Found(a.pos().offset(1, 0, -2), net.lal.backrooms.fisher_mill.TearBlocks.TORN_WALL, "a wall torn open, into the Fisher Mill"));      // (in front of it)
        return out;
    }


    // ---- /backrooms locate|go [level] [thing] ----

    /** A level: the word for it, its dimension, whether it's a secret (typed only), and its word for {@code /backrooms go}. */
    public record Lvl(String word, ResourceKey<Level> dim, boolean secret, String go, int layer) {
        public Lvl(String word, ResourceKey<Level> dim, boolean secret, String go) { this(word, dim, secret, go, -1); }

        /** The word after /backrooms go that lands in the level itself: "poolrooms" is the old pools under Level 0, whose drain is the way in. */
        public String straight() { return word.equals("poolrooms") ? "deep_pools" : go; }

        /** Its colour on the admin panel's maps; one worked out from its name, for a level nobody has picked one for. */
        public int colour() {
            return switch (word) {
                case "level0" -> 0xD9C35A; case "offices" -> 0x9AA3BD; case "level_fun" -> 0xE8779F; case "liminal_home" -> 0xD9A066; case "level_64bit" -> 0xE8E4DA; case "parking_lot" -> 0xA9A79C;
                case "pipe_dreams" -> 0xD07B45; case "motion" -> 0x7FC46B; case "fisher_mill" -> 0xC9604A; case "potholes" -> 0xB59A78; case "poolrooms" -> 0x62C7CF; case "dreamworld" -> 0x9DB4F2;
                case "studio" -> 0xAB82D9; case "basement" -> 0x8C7A5E; case "water_damage" -> 0x5C8FA8; case "collective" -> 0x7E8794; case "clock" -> 0xC9A24A; case "lattice" -> 0xD9DDE2;
                default -> java.awt.Color.HSBtoRGB((word.hashCode() & 0xFFFF) / 65536f, .45f, .85f) & 0xFFFFFF;
            };
        }

        /** What to call it, for people. */
        public String title() {
            String n = layer < 0 ? BackroomsDims.name(dim) : Strata.title(layer);
            return Character.toUpperCase(n.charAt(0)) + n.substring(1);
        }
    }

    public static final List<Lvl> LEVELS = List.of(
            new Lvl("level0", BackroomsDims.LEVEL0, false, "level0"),
            new Lvl("offices", BackroomsDims.LEVEL0, false, "offices", Strata.OFFICES),
            new Lvl("level_fun", net.lal.backrooms.fun.Fun.KEY, false, "level_fun"),
            new Lvl("liminal_home", net.lal.backrooms.home.Home.KEY, false, "liminal_home"),
            new Lvl("level_64bit", net.lal.backrooms.longstair.LongStair.KEY, false, "level_64bit"),
            new Lvl("parking_lot", net.lal.backrooms.level1.Level1.KEY, false, "parking_lot"),
            new Lvl("pipe_dreams", net.lal.backrooms.pipes.PipeDreams.KEY, false, "pipe_dreams"),
            new Lvl("motion", net.lal.backrooms.level94.Level94.KEY, false, "motion"),
            new Lvl("fisher_mill", BackroomsDims.FISHER_MILL, false, "fisher_mill"),
            new Lvl("potholes", net.lal.backrooms.potholes.PotholesData.DIMENSION, false, "potholes"),
            new Lvl("poolrooms", net.lal.backrooms.pools.Poolrooms.KEY, false, "poolrooms"),
            new Lvl("dreamworld", net.lal.backrooms.dreamworld.Dreamworld.KEY, false, "dreamworld"),
            new Lvl("studio", BackroomsDims.LEVEL0, false, "studio", Strata.STUDIO),
            new Lvl("basement", BackroomsDims.LEVEL0, false, "basement", Strata.BASEMENT),
            new Lvl("water_damage", BackroomsDims.LEVEL0, false, "water_damage", Strata.WATER),
            new Lvl("collective", net.lal.backrooms.collective.Collective.KEY, true, "collective"),
            new Lvl("clock", net.lal.backrooms.clock.ClockDimension.KEY, true, "clock"),
            new Lvl("lattice", Lattice.KEY, true, "oosna"));

    /** Level 0's rooms (every module variant, plus the furnished rooms), as {@code /backrooms locate level0 <room>} words. */
    public static final List<String> L0_ROOMS = List.of("break_room", "chamfered_passages", "colonnade", "dead_lights", "exhibit_corridor", "furniture_pile",
            "garage_street", "laboratory", "leaning_pillars", "living_corner", "lone_chair", "long_hall", "low_rooms", "overhang", "pit_grid", "showroom",
            "stockroom", "storage", "sunken_holes", "thresholds", "furnished", "deep_frames", "auditorium", "attic", "mannequins", "store", "window_wall", "atrium", "the_photo", "the_end_is_near");
    /** Places whose sections the world's seed alone decides. */
    private static boolean seeded(String kind) { return kind.equals("l0:the_photo") || kind.equals("l0:the_end_is_near"); }

    private static boolean planned(String kind, long seed, int tx, int tz) {
        return kind.equals("l0:the_photo") ? net.lal.backrooms.level0.ThePhoto.here(seed, tx, tz) : net.lal.backrooms.shop.EndShop.of(seed, tx, tz) != null;
    }

    public static final List<String> L0_WAYS = List.of("crawl_ladder", "upper_stair", "crawl_hole", "torn_wall", "generator");
    public static final List<String> L0_SECRET = List.of("studio_stair", "deep_pit", "exit", "fake_exit", "lodger");
    public static final List<String> LAYER_STAIRS = List.of("basement_stair", "water_stair");

    public static Lvl level(String word) {
        for (Lvl l : LEVELS) if (l.word().equals(word)) return l;
        return null;
    }

    /** The Parking Lot's sectors, in the order {@link net.lal.backrooms.level1.Level1#sector} numbers them. */
    public static final List<String> SECTORS = List.of("aquila_sector", "gild_sector", "gothic_sector", "ouroboros_sector", "fabled_sector", "garden_sector");
    /** Its settlements, in the order of the groups; and the ways into the Corridors. */
    public static final List<String> SETTLEMENTS = List.of("lantern_hall", "counting_house", "ward_nine");

    /**
     * Somewhere to stand at a place, now it is built: the nearest column with a floor and two blocks of air that {@code name} calls the same as the place itself (dry if there is one,
     * else in the water). The place itself if there is none.
     */
    public static BlockPos settle(ServerLevel L, BlockPos at, int r, int up, java.util.function.Function<BlockPos, String> name) {
        String want = name.apply(at);
        BlockPos wet = null;
        for (int q = 0; q <= r; q++) for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != q) continue;
            for (int k = 0; k <= up * 2; k++) {                                           // here, then one up, one down, two up...
                BlockPos p = at.offset(x, k % 2 == 0 ? -k / 2 : k / 2 + 1, z);
                var feet = L.getBlockState(p);
                if (!feet.getCollisionShape(L, p).isEmpty() || !L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty() || feet.is(net.minecraft.world.level.block.Blocks.LAVA)) continue;
                boolean water = !feet.getFluidState().isEmpty();
                if (!water && !L.getBlockState(p.below()).isFaceSturdy(L, p.below(), net.minecraft.core.Direction.UP) || water && wet != null || !java.util.Objects.equals(want, name.apply(p))) continue;
                if (!water) return p;
                if (L.getBlockState(p.above()).getFluidState().isEmpty()) wet = p;
            }
        }
        return wet != null ? wet : at;
    }

    /** The ground at a place of one of the levels that build as you go, built; and where to stand in it. */
    public static BlockPos settle(ServerLevel L, String level, BlockPos at) {
        switch (level) {
            case "poolrooms" -> { return settle(L, at, 24, 6, p -> net.lal.backrooms.pools.Poolrooms.areaOf(L, p)); }
            case "basement" -> {
                net.lal.backrooms.layers.Layers.ensureAround(L, net.lal.backrooms.layers.Layers.BASEMENT, at.getX(), at.getZ(), 0);
                return settle(L, at, 14, 2, p -> net.lal.backrooms.layers.LayerPlaces.basement(L, p));
            }
            case "water_damage" -> {
                net.lal.backrooms.layers.Layers.ensureAround(L, net.lal.backrooms.layers.Layers.WATER, at.getX(), at.getZ(), 0);
                return settle(L, at, 8, 2, p -> "");
            }
            case "parking_lot" -> {
                net.lal.backrooms.level1.Level1.buildAround(L, at.getX(), at.getZ(), 1);
                return settle(L, at, 12, 0, p -> "" + net.lal.backrooms.level1.Level1.sector(L, p.getX(), p.getZ()));
            }
            case "offices" -> { return Strata.at(at.getY()) != Strata.OFFICES ? at : settle(L, at, 10, 0, p -> net.lal.backrooms.offices.Offices.where(L, p)); }
            case "pipe_dreams" -> { return at; }                                                               // (every one of its places is worked out to stand in)
            case "level_fun" -> { return settle(L, at, 10, 0, p -> { var q = net.lal.backrooms.fun.Fun.room(L, p); return q == null ? "" : q.kind.name(); }); }
            case "liminal_home" -> { return settle(L, at, 10, 2, p -> net.lal.backrooms.home.Home.where(L, p)); }
            case "studio" -> {
                return settle(L, at, 10, 0, p -> { var q = net.lal.backrooms.studio.StudioRegions.room(L, p); return q == null ? "" : q.s.kind.name(); });
            }
            default -> { return at; }
        }
    }

    /** The things in a level you can name after it (the secret ones only if asked for); "way_in" is always first. */
    public static List<String> things(String level, boolean withSecret) {
        List<String> out = new ArrayList<>();
        out.add("way_in");
        switch (level) {
            case "level0" -> { out.addAll(List.of("rooms", "stairs")); out.addAll(L0_WAYS); out.addAll(L0_ROOMS); if (withSecret) out.addAll(L0_SECRET); }
            case "offices" -> out.addAll(net.lal.backrooms.offices.Offices.THINGS);
            case "level_fun" -> { for (String t : net.lal.backrooms.fun.Fun.THINGS) if (withSecret || !t.contains("exit")) out.add(t); }
            case "liminal_home" -> { for (String t : net.lal.backrooms.home.Home.THINGS) if (withSecret || !t.equals("front_door")) out.add(t); }
            case "pipe_dreams" -> out.addAll(net.lal.backrooms.pipes.PipeFind.THINGS);
            case "fisher_mill" -> out.add("momo_den");
            case "potholes" -> { out.addAll(net.lal.backrooms.potholes.Potholes.THINGS); if (withSecret) out.add("stair_shaft"); }
            case "level_64bit" -> out.addAll(List.of("starting_room", "top", "predatory_door"));
            case "poolrooms" -> { out.addAll(net.lal.backrooms.pools.PoolPlaces.suggested()); if (withSecret) out.add("glass_floor"); }
            case "dreamworld" -> { out.addAll(List.of(net.lal.backrooms.dreamworld.DreamLayout.IDS)); out.add("hole"); }
            case "studio" -> {
                out.addAll(List.of("top_level", "middle_level", "bottom_level", "rigging"));
                out.addAll(net.lal.backrooms.studio.StudioRegions.ROOMS.keySet());
                out.add("strange_room");
                if (withSecret) out.addAll(List.of("hollow_suburb", "red_street"));
            }
            case "basement" -> out.addAll(net.lal.backrooms.layers.LayerPlaces.BASEMENT);
            case "water_damage" -> out.addAll(net.lal.backrooms.layers.LayerPlaces.WATER);
            case "parking_lot" -> { out.addAll(SECTORS); out.addAll(SETTLEMENTS); out.add("corridors"); out.add("lift"); out.add("cloth"); out.add("crate"); out.add("pipe_area"); }
            case "clock" -> out.addAll(net.lal.backrooms.clock.TownFind.things());
            case "collective" -> out.addAll(net.lal.backrooms.collective.Collective.things());
            case "lattice" -> out.addAll(List.of("den", "entrance", "wreck"));
            default -> { }
        }
        return out;
    }

    /** The landmark kind(s) Level 0 writes down for a thing (comma-separated for the groups "rooms" and "stairs"), or null if it isn't one of those. */
    public static String l0Kind(String thing) {
        if (thing.equals("rooms")) return String.join(",", L0_ROOMS.stream().map(r -> "l0:" + r).toList());
        if (thing.equals("stairs")) return "l0:crawl_ladder,l0:upper_stair";
        return thing.equals("torn_wall") ? thing : thing.equals("crawl_hole") ? "crawl_hole,torn_wall" : L0_ROOMS.contains(thing) || thing.equals("crawl_ladder") || thing.equals("upper_stair") || L0_SECRET.contains(thing) && !thing.equals("lodger") ? "l0:" + thing : null;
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
        if (level.equals("level_64bit")) {
            ServerLevel S = server.getLevel(lv.dim());
            if (thing.equals("way_in")) {
                for (Landmarks.At a : Landmarks.get(server).all("l0:the_end_is_near")) if (a.dimension().equals(BackroomsDims.LEVEL0.identifier().toString())) out.add(new Place(BackroomsDims.LEVEL0, a.pos(), "a shelf that won't sit still, in The End Is Near", true));
            } else if (S != null && thing.equals("starting_room")) out.add(new Place(lv.dim(), new BlockPos(27, 0, 0), "the foot of the stairs, in the Starting Room", true));
            else if (S != null) {
                net.lal.backrooms.longstair.Num n = thing.equals("top") ? net.lal.backrooms.longstair.Num.TOP : net.lal.backrooms.longstair.Deco.nearestDoor(S, dim == lv.dim() ? net.lal.backrooms.longstair.Columns.at(S, from.getX(), from.getY(), from.getZ()) : null, from.getY());
                if (n != null) out.add(new Place(lv.dim(), from, (thing.equals("top") ? "the top, step " : "a door on the landing at step ") + n.text(), true, "level_64bit " + thing));
            }
        } else if (level.equals("pipe_dreams") || thing.equals("pipe_area")) {
            ServerLevel P = server.getLevel(net.lal.backrooms.pipes.PipeDreams.KEY), G = server.getLevel(net.lal.backrooms.level1.Level1.KEY);
            if (thing.equals("way_in") || thing.equals("pipe_area")) { if (G != null && P != null) for (BlockPos q : net.lal.backrooms.pipes.PipeFind.areas(G, dim == G.dimension() ? from : BlockPos.ZERO)) out.add(new Place(G.dimension(), q, "the Pipe Area, in the Parking Lot", true)); }
            else if (P != null) for (BlockPos q : net.lal.backrooms.pipes.PipeFind.locate(P, thing, dim == P.dimension() ? from : net.lal.backrooms.pipes.PipeDreams.start(P))) out.add(new Place(P.dimension(), q, thing.replace('_', ' '), true));
        } else if (level.equals("clock")) {
            ServerLevel T = server.getLevel(lv.dim());
            if (T != null) for (var e : net.lal.backrooms.clock.TownFind.find(T, thing.equals("way_in") ? "crack" : thing, from).entrySet()) out.add(new Place(lv.dim(), e.getKey(), e.getValue(), true, null));
        } else if (level.equals("offices")) {
            ServerLevel L0 = server.getLevel(BackroomsDims.LEVEL0);
            if (L0 != null) for (BlockPos q : net.lal.backrooms.offices.Offices.locate(L0, thing, dim == lv.dim() ? from : from.atY(Strata.OFFICE_FLOOR))) out.add(new Place(lv.dim(), q, thing.equals("way_in") ? "a way up to the Office Floors" : thing.replace('_', ' '), true));
        } else if (level.equals("level_fun")) {
            ServerLevel F = server.getLevel(lv.dim()), H = server.getLevel(net.lal.backrooms.home.Home.KEY);
            if (thing.equals("way_in")) { if (H != null) for (BlockPos q : net.lal.backrooms.home.Home.locate(H, "birthday", dim == H.dimension() ? from : new BlockPos(0, net.lal.backrooms.home.Home.y(net.lal.backrooms.home.HomePlan.GROUND) + 1, 0))) out.add(new Place(H.dimension(), q, "a painted door in Liminal Home", true, dim == H.dimension() ? null : "liminal_home birthday")); }
            else if (F != null) for (BlockPos q : net.lal.backrooms.fun.Fun.locate(F, thing, dim == lv.dim() ? from : new BlockPos(32, net.lal.backrooms.fun.Fun.FLOOR + 1, 32))) out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true, dim == lv.dim() ? null : "level_fun " + thing));
        } else if (level.equals("liminal_home")) {
            ServerLevel H = server.getLevel(lv.dim()), L0 = server.getLevel(BackroomsDims.LEVEL0);
            if (thing.equals("way_in")) { if (L0 != null) for (BlockPos q : net.lal.backrooms.offices.Offices.locate(L0, "liminal_home_door", dim == L0.dimension() && Strata.at(from.getY()) == Strata.OFFICES ? from : from.atY(Strata.OFFICE_FLOOR))) out.add(new Place(BackroomsDims.LEVEL0, q, "a glowing door on the Office Floors", true)); }
            else if (H != null) for (BlockPos q : net.lal.backrooms.home.Home.locate(H, thing, dim == lv.dim() ? from : new BlockPos(0, net.lal.backrooms.home.Home.y(net.lal.backrooms.home.HomePlan.GROUND) + 1, 0))) out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true, dim == lv.dim() ? null : "liminal_home " + thing));
        } else if (k != null) {
            for (String one : k.split(","))
                for (Landmarks.At a : Landmarks.get(server).all(one))
                    if (a.dimension().equals(lv.dim().identifier().toString())) out.add(new Place(lv.dim(), a.pos(), one.substring(3).replace('_', ' '), true));
        } else if (thing.equals("lodger")) {
            ServerLevel L0 = server.getLevel(BackroomsDims.LEVEL0);
            if (L0 != null)
                for (var e : L0.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.lal.backrooms.lodger.LodgerEntity.class), x -> true))
                    out.add(new Place(BackroomsDims.LEVEL0, e.blockPosition(), "the Lodger (somewhere in the ceilings)", true));
        } else if (thing.equals("way_in") || thing.equals("crawl_hole") || thing.equals("torn_wall") || thing.equals("generator")) {
            if (level.equals("basement") || level.equals("water_damage")) {
                for (Landmarks.At a : Landmarks.get(server).all(level.equals("basement") ? "l0:basement_stair" : "l0:water_stair"))
                    out.add(new Place(BackroomsDims.LEVEL0, a.pos(), level.equals("basement") ? "a staircase down to the Basement" : "a staircase down to Water Damage", true));
                if (level.equals("water_damage")) for (Landmarks.At a : Landmarks.get(server).all("l0:rotten_patch")) out.add(new Place(BackroomsDims.LEVEL0, a.pos(), "a rotten patch that drops into Water Damage", true));
            } else if (level.equals("studio")) {
                for (Landmarks.At a : Landmarks.get(server).all("l0:studio_stair")) out.add(new Place(BackroomsDims.LEVEL0, a.pos(), "a staircase down to the Studio", true));
                for (Landmarks.At a : Landmarks.get(server).all("l0:deep_pit")) out.add(new Place(BackroomsDims.LEVEL0, a.pos(), "a bottomless pit into the Studio", true));
            } else if (level.equals("level0") && (thing.equals("crawl_hole") || thing.equals("torn_wall"))) {
                ServerLevel L0 = server.getLevel(BackroomsDims.LEVEL0);
                if (L0 != null) for (Teleporters.Found f : Teleporters.find(L0, from, Teleporters.KINDS.get(thing))) out.add(new Place(BackroomsDims.LEVEL0, f.pos(), f.what(), true));
                if (L0 != null) for (Teleporters.Found f : recordedCrawlHoles(server, BackroomsDims.LEVEL0)) if (thing.equals("crawl_hole") || f.block() != BackroomsMod.CRAWL_HOLE) out.add(new Place(BackroomsDims.LEVEL0, f.pos(), f.what(), true));
            } else if (isPlace(level)) out.addAll(find(server, level, dim, from));
            else {
                ServerLevel there = server.getLevel(lv.dim());                      // collective, clock, dreamworld, lattice: the level itself
                if (there != null) out.add(new Place(lv.dim(), there.getRespawnData().pos(), BackroomsDims.name(lv.dim()), true, lv.go()));
            }
        } else if (level.equals("poolrooms")) {                                     // worked out from the seed, built or not
            ServerLevel P = server.getLevel(lv.dim());
            if (P != null)
                for (BlockPos q : net.lal.backrooms.pools.Poolrooms.find(P, thing, dim == lv.dim() ? from.getX() : 0, dim == lv.dim() ? from.getY() : 120, dim == lv.dim() ? from.getZ() : 0))
                    out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true, dim == lv.dim() ? null : "poolrooms " + thing));
        } else if (lv.layer() == Strata.BASEMENT || lv.layer() == Strata.WATER) {
            ServerLevel L0 = server.getLevel(lv.dim());
            if (L0 != null) for (BlockPos q : net.lal.backrooms.layers.LayerPlaces.find(L0, level.equals("basement") ? net.lal.backrooms.layers.Layers.BASEMENT : net.lal.backrooms.layers.Layers.WATER, thing, dim == lv.dim() ? from : BlockPos.ZERO))
                out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true));
        } else if (level.equals("parking_lot")) {
            ServerLevel P = server.getLevel(lv.dim());
            BlockPos at = dim == lv.dim() ? from : BlockPos.ZERO;
            if (P != null && SETTLEMENTS.contains(thing)) {
                var a = net.lal.backrooms.level1.halls.Bases.of(P).nearest(SETTLEMENTS.indexOf(thing), at.getX(), at.getZ());
                if (a != null) out.add(new Place(lv.dim(), a.gate(), net.lal.backrooms.level1.halls.Bases.NAMES[a.group()], true));
            } else if (P != null && thing.equals("cloth")) {
                for (BlockPos q : net.lal.backrooms.level1.Level1.builder(P).halls.cloths(at)) out.add(new Place(lv.dim(), q, "a settlement's cloth", true));
            } else if (P != null && thing.equals("crate")) {
                for (BlockPos q : net.lal.backrooms.level1.halls.Crates.all(P)) out.add(new Place(lv.dim(), q, "a crate", true));
            } else if (P != null && thing.equals("lift")) {
                for (BlockPos q : net.lal.backrooms.level1.Level1.builder(P).halls.lifts(at)) out.add(new Place(lv.dim(), q, "a lift", true));
            } else if (P != null && thing.equals("corridors")) {
                for (BlockPos q : net.lal.backrooms.level1.Level1.builder(P).halls.doors(at)) out.add(new Place(lv.dim(), q, "a door into the Corridors", true));
            } else if (P != null) for (BlockPos q : net.lal.backrooms.level1.Level1.findSector(P, SECTORS.indexOf(thing), dim == lv.dim() ? from : BlockPos.ZERO)) out.add(new Place(lv.dim(), q, "the " + thing.replace('_', ' '), true));
        } else if (level.equals("fisher_mill") && thing.equals("momo_den")) out.addAll(find(server, "momo_den", dim, from));
        else if (level.equals("studio") && (thing.equals("hollow_suburb") || thing.equals("red_street")))
            out.add(new Place(lv.dim(), new BlockPos(thing.equals("red_street") ? net.lal.backrooms.studio.Studio.STREET_X : net.lal.backrooms.studio.Studio.SUBURB_X, Strata.STUDIO_FLOOR + 1, 0),
                    thing.replace('_', ' '), true, thing));
        else if (level.equals("studio") && server.getLevel(lv.dim()) != null)
            for (BlockPos q : net.lal.backrooms.studio.StudioRegions.find(server.getLevel(lv.dim()), thing, from)) out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true));
        else if (level.equals("dreamworld") && thing.equals("hole")) {
            var dc = net.lal.backrooms.dreamworld.DreamConfig.get();
            out.add(new Place(lv.dim(), new BlockPos(dc.craterX, net.lal.backrooms.dreamworld.DreamLayout.natural(dc.craterX, dc.craterZ), dc.craterZ), "the hole back to Motion", true, "dream_hole"));
        } else if (level.equals("dreamworld")) out.add(new Place(lv.dim(), dreamAt(thing), "the dream area " + thing.replace('_', ' '), true, "dream_" + thing));
        else if (level.equals("collective")) {
            ServerLevel C = server.getLevel(lv.dim());
            BlockPos q = C == null ? null : net.lal.backrooms.collective.Collective.nearest(C, thing, dim == lv.dim() ? from : new BlockPos(0, 61, 0));
            if (q != null) out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true));
        } else if (level.equals("potholes")) {
            ServerLevel H = server.getLevel(lv.dim());
            BlockPos q = H == null ? null : net.lal.backrooms.potholes.Potholes.nearest(H, thing, dim == lv.dim() ? from : new BlockPos(0, 137, 0));
            if (q != null) out.add(new Place(lv.dim(), q, thing.replace('_', ' '), true));
        } else if (level.equals("lattice") && thing.equals("wreck")) {
            var w = net.lal.backrooms.lattice.Wreck.nearest(Lattice.level(server).getSeed(), from.getX(), from.getZ());
            out.add(new Place(Lattice.KEY, new BlockPos(w.x(), w.y(), w.z()), "a piece of " + net.lal.backrooms.lattice.Wreck.FROM[w.kind()], true));
        } else if (level.equals("lattice")) out.addAll(find(server, thing.equals("den") ? "oosna" : "oosna_entrance", dim, from));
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
        String kind = "crawl_hole,torn_wall";
        boolean go;
        int n;
        int[] cur;
        long next;
        Seek(int tx0, int tz0, int f, int k, int before) { this.tx0 = tx0; this.tz0 = tz0; this.f = f; this.k = k; this.before = before; }
    }

    /** Start (or restart) a seek for this player in Level 0. False if it can't (not in Level 0 on a built section). */
    public static boolean startSeek(ServerPlayer p) { return startSeek(p, "crawl_hole,torn_wall", false); }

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
                String name = s.kind.contains("torn_wall") ? "a way into the Fisher Mill" : s.kind.contains(",") ? "one" : s.kind.equals("l0:the_photo") ? "The Photo" : s.kind.equals("l0:the_end_is_near") ? "The End Is Near" : s.kind.replace("l0:", "").replace('_', ' ');
                if (s.go) {
                    LevelLinks.by(p, LevelLinks.COMMAND);
                    BackroomsDims.noteEntry(p);
                    BackroomsDims.send(p, L0, best.getX() + 0.5, best.getY(), best.getZ() + 0.5, p.getYRot());
                    p.sendSystemMessage(Component.literal("Found one, built ahead for you: " + name + ". Taking you there.").withStyle(ChatFormatting.GOLD));
                } else
                p.sendSystemMessage(Component.literal("Found one, built ahead for you: " + name + ", " + net.lal.backrooms.potholes.ObeliskItems.describe(p.blockPosition(), best) + " [" + at + "]")
                        .withStyle(ChatFormatting.GOLD));
                it.remove();
                continue;
            }
            if (s.n >= MAX_TILES * (seeded(s.kind) ? 100 : 1)) {
                p.sendSystemMessage(Component.literal("Still none found after " + MAX_TILES + " sections. Run it again to keep going.").withStyle(ChatFormatting.GRAY));
                it.remove();
                continue;
            }
            BackroomsTiles tiles = BackroomsTiles.get(L0);
            // the next section out that isn't built yet (one floor per step), skipping what's there
            boolean built = false;
            if (seeded(s.kind) && s.cur == null)            // The Photo's sections, and the shop's, are known from the seed: straight to the next one that isn't built
                while (s.n < MAX_TILES * 100) {
                    int[] t = spiral(s.n);
                    if (planned(s.kind, L0.getSeed(), s.tx0 + t[0], s.tz0 + t[1]) && !tiles.has(s.tx0 + t[0], s.tz0 + t[1])) { s.cur = t; break; }
                    s.n++;
                }
            while ((s.n < MAX_TILES || s.cur != null && seeded(s.kind)) && !built) {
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

    /** Where you'd arrive in one of the Dreamworld's places. */
    private static BlockPos dreamAt(String id) {
        int area = net.lal.backrooms.dreamworld.DreamLayout.byName(id);
        if (area < 0) return new BlockPos(0, net.lal.backrooms.dreamworld.DreamLayout.GROUND, 0);
        var a = net.lal.backrooms.dreamworld.DreamLayout.arrival(area);
        return BlockPos.containing(a.x(), a.y(), a.z());
    }
}
