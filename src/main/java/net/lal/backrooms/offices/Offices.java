package net.lal.backrooms.offices;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Strata;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The Office Floors [BRIEF 23 Dec]: six endless floors of empty offices in Level 0's own dimension, over the height its roof used to be at, so nothing older can be in their way. Built a
 * section at a time round whoever is up there ({@link OfficePlan}, {@link OfficeRender}); the cores, with the stairs between the floors, stand at the same places on all of them.
 */
public final class Offices {
    public static final net.lal.backrooms.LevelLinks.Link STAIRS = net.lal.backrooms.LevelLinks.way("office_stairs", "level0", "offices", "A very long stairwell, a lift, or a ladder to a hatch in the ceiling", "rare", true);

    private static final int S = OfficePlan.S;
    /** How many sections round you are built on your own floor. */
    public static final int RADIUS = 2;
    /** Test hook: nothing built on the tick. */
    public static volatile boolean paused;
    /** How long the last section took to build, in milliseconds. */
    public static volatile double lastMs;

    private Offices() {}

    public static void init() {
        OfficeBlocks.init();
        OfficeProps.init();
        OfficeSounds.init();
        OfficeLift.init();
        OfficeConfig.get();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Offices::old);
    }

    /** The ground somebody had been on before the newer areas were made, and what's next to it, keeps its old plans [DEFAULT]. Written down once, the first time a world is opened with them. */
    static void old(MinecraftServer server) {
        ServerLevel L = Level0Dimension.level(server);
        if (L == null) return;
        Data d = Data.get(L);
        if (!d.hasKey("areas")) {
            Set<String> keep = new HashSet<>();
            for (String e : d.entries) {
                String[] q = e.split("\\|");
                if (q.length != 3 || !q[0].matches("[0-5]") || !q[1].matches("-?\\d+") || !q[2].matches("-?\\d+")) continue;
                int i = Integer.parseInt(q[1]), j = Integer.parseInt(q[2]);
                for (int[] c : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) keep.add("old|" + (i + c[0]) + "|" + (j + c[1]));
            }
            keep.forEach(d::addKey);
            d.addKey("areas");
        }
        Set<Long> all = new HashSet<>();
        for (String e : d.entries) if (e.startsWith("old|")) { String[] q = e.split("\\|"); all.add(OfficePlan.column(Integer.parseInt(q[1]), Integer.parseInt(q[2]))); }
        OfficePlan.OLD = Set.copyOf(all);
        OfficePlan.forget();
    }

    /** Everything made over: nothing is old ground any more. */
    public static void clear() {
        OfficePlan.OLD = Set.of();
        OfficePlan.forget();
    }

    /** The y of a floor's floor blocks (floors are counted from 0 here, and from 1 for players). */
    public static int y(int floor) {
        return Strata.OFFICE_FLOOR + floor * Strata.OFFICE_PITCH;
    }

    public static boolean in(Level l, double y) {
        return Strata.of(l, y) == Strata.OFFICES;
    }

    /** The floor a height is on. */
    public static int floorAt(double y) {
        return Math.max(0, Math.min(Strata.OFFICE_COUNT - 1, Math.floorDiv((int) Math.floor(y) - Strata.OFFICE_FLOOR, Strata.OFFICE_PITCH)));
    }

    public static void ensure(ServerLevel L, int floor, int i, int j) {
        Data d = Data.get(L);
        if (floor < 0 || floor >= Strata.OFFICE_COUNT || d.has(floor, i, j)) return;
        long t = System.nanoTime();
        d.addKey("areas");
        OfficeRender.build(L, OfficePlan.of(L.getSeed(), floor, i, j));
        d.add(floor, i, j);
        lastMs = (System.nanoTime() - t) / 1e6;
    }

    /** Builds a piece that's there already over again, as it was planned; false if it isn't there. */
    public static boolean again(ServerLevel L, int floor, int i, int j) {
        if (!Data.get(L).has(floor, i, j)) return false;
        OfficeRender.build(L, OfficePlan.of(L.getSeed(), floor, i, j));
        return true;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = Level0Dimension.level(server);
        if (L == null || L.players().isEmpty()) return;
        OfficeThings.tick(L);
        if (paused) return;
        for (ServerPlayer p : L.players()) {
            if (!in(L, p.getY())) {
                OfficeLinks.tick(L, p);
                if (p.getY() > Strata.OFFICE_FLOOR - 70 && Strata.Chutes.get(L).contains(p.getX(), p.getZ()) && one(L, 0, Math.floorDiv(p.getBlockX(), S), Math.floorDiv(p.getBlockZ(), S))) return;
                continue;
            }
            lifts(L, p);
            int i = Math.floorDiv(p.getBlockX(), S), j = Math.floorDiv(p.getBlockZ(), S), k = floorAt(p.getY());
            if (one(L, k, i, j) || one(L, k + 1, i, j) || one(L, k - 1, i, j)) return;   // yours, and where its stairs go; one section a tick
            if (OfficePlan.coreAt(L.getSeed(), i, j) != null) for (int q = 0; q < Strata.OFFICE_COUNT; q++) if (one(L, q, i, j)) return;       // a core whole, for its lifts
            for (int q = 1; q <= RADIUS; q++)
                for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) if (Math.max(Math.abs(a), Math.abs(b)) == q && one(L, k, i + a, j + b)) return;
        }
    }

    /** The cars of the core you're near, put in its shafts if they aren't there. */
    private static void lifts(ServerLevel L, ServerPlayer p) {
        if (p.tickCount % 40 != 3) return;
        int i = Math.floorDiv(p.getBlockX(), S), j = Math.floorDiv(p.getBlockZ(), S);
        int[] c = OfficePlan.coreAt(L.getSeed(), i, j);
        if (c == null) return;
        for (int k = 0; k < Strata.OFFICE_COUNT; k++) if (!Data.get(L).has(k, i, j)) return;                 // the whole shaft has to be there
        for (int n = 0; n < 3; n++) {
            if (OfficePlan.shaft(L.getSeed(), i, j, n) != OfficePlan.MOVES) continue;
            int x = i * S + c[0] + 8 + 4 * n, z = j * S + c[1] + 2;
            String key = "car|" + x + "|" + z;
            if (Data.get(L).hasKey(key)) continue;
            Data.get(L).addKey(key);
            OfficeLift.put(L, x, z, Strata.OFFICE_FLOOR, Strata.OFFICE_PITCH, Strata.OFFICE_COUNT, new java.util.Random(OfficePlan.mix(L.getSeed(), x, z)).nextInt(Strata.OFFICE_COUNT));
        }
    }

    private static boolean one(ServerLevel L, int k, int i, int j) {
        if (k < 0 || k >= Strata.OFFICE_COUNT || Data.get(L).has(k, i, j) || !Ahead.ready(L, Ahead.Area.cell(i, j, S))) return false;
        ensure(L, k, i, j);
        return true;
    }

    /** Where {@code /backrooms go offices} puts you: the corridor of the core nearest the middle of the world. */
    public static BlockPos arrival(ServerLevel L, int floor) {
        int[] s = OfficePlan.coreSection(L.getSeed(), 0, 0), c = OfficePlan.coreAt(L.getSeed(), s[0], s[1]);
        return new BlockPos(s[0] * S + c[0] + 12, y(floor) + 1, s[1] * S + c[1] + 11);
    }

    public static void enter(ServerPlayer p, int floor) {
        ServerLevel L = Level0Dimension.level(p.level().getServer());
        BlockPos at = arrival(L, floor);
        ensure(L, floor, Math.floorDiv(at.getX(), S), Math.floorDiv(at.getZ(), S));
        p.fallDistance = 0;
        BackroomsDims.send(p, L, at.getX() + .5, at.getY(), at.getZ() + .5, 90);    // [links: the caller says]
    }

    /** The nearest area that {@code ok} says yes to on a floor, by rings of sections, from the plans alone (nothing is built): {its section, its number there}, or null. */
    public static int[] find(long seed, int floor, int i, int j, int rings, java.util.function.BiPredicate<OfficePlan, OfficePlan.Area> ok) {
        for (int q = 0; q <= rings; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
            if (Math.max(Math.abs(a), Math.abs(b)) != q) continue;
            OfficePlan p = OfficePlan.inside(seed, floor, i + a, j + b);
            for (int k = 0; k < p.areas.size(); k++) if (ok.test(p, p.areas.get(k))) return new int[]{i + a, j + b, k};
        }
        return null;
    }

    /** What {@code /backrooms locate offices} knows. The very rare places are worked out from the plans, built or not. */
    public static final List<String> THINGS = List.of("stairwell_up", "hatch_up", "lift", "core", "roof_door", "hole", "the_department", "office_left_on", "the_window", "no_carpet", "sunken_carpet", "open_plan", "liminal_home_door",
            "vacant_floor", "cubicles", "filing_room", "glass_offices", "door_corridor", "service_corridor", "meeting_rooms", "pillar_hall", "interior_offices", "odd_rooms", "dark_offices", "decayed_offices",
            "break_room", "copy_room", "training_room", "mail_room", "reception", "server_room", "executive_office", "archive",
            "cafeteria", "call_centre", "boardroom", "nurses_room", "mothers_room", "gym", "supply_cage", "atrium", "auditorium", "window_gallery", "parking_lobby", "mezzanine",
            "boiler_room", "air_plant", "loading_bay", "security_room", "print_shop", "phone_exchange", "indoor_lawn", "flooded_desks", "shrinking_corridor", "dust_sheets", "the_seventies");

    /** The word for an ordinary kind of area, or null. */
    static String word(OfficePlan.Kind k) {
        return switch (k) {
            case VACANT -> "vacant_floor"; case CUBES -> "cubicles"; case FILING -> "filing_room"; case GLASS -> "glass_offices"; case DOORS -> "door_corridor"; case SERVICE -> "service_corridor";
            case MEETING -> "meeting_rooms"; case PILLARS -> "pillar_hall"; case INTERIOR -> "interior_offices"; case ODD -> "odd_rooms"; case DARK -> "dark_offices"; case DECAY -> "decayed_offices";
            case BREAK -> "break_room"; case COPY -> "copy_room"; case TRAINING -> "training_room"; case MAIL -> "mail_room"; case RECEPTION -> "reception"; case SERVER -> "server_room";
            case EXECUTIVE -> "executive_office"; case ARCHIVE -> "archive"; case SUNKEN -> "sunken_carpet"; case CORE -> "core";
            case CAFETERIA -> "cafeteria"; case CALLS -> "call_centre"; case BOARDROOM -> "boardroom"; case NURSE -> "nurses_room"; case MOTHERS -> "mothers_room"; case GYM -> "gym"; case SUPPLY -> "supply_cage";
            case BOILER -> "boiler_room"; case AIR -> "air_plant"; case LOADING -> "loading_bay"; case SECURITY -> "security_room"; case PRINT -> "print_shop"; case PHONES -> "phone_exchange";
            case GALLERY -> "window_gallery"; case PARKING -> "parking_lobby"; case SHRINK -> "shrinking_corridor"; case ATRIUM -> "atrium"; case MEZZANINE -> "mezzanine"; case AUDITORIUM -> "auditorium";
        };
    }

    /** Where one of those is: nearest first, or nothing. */
    public static List<BlockPos> locate(ServerLevel L, String thing, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        String marks = switch (thing) { case "way_in" -> "l0:stairwell_up,l0:hatch_up,l0:lift"; case "stairwell_up", "hatch_up", "lift" -> "l0:" + thing; case "hole" -> "of:hole"; default -> null; };
        if (marks != null) {
            for (String m : marks.split(",")) for (Landmarks.At a : Landmarks.get(L.getServer()).all(m)) out.add(a.pos());
        } else {
            int here = Strata.at(from.getY()) == Strata.OFFICES ? floorAt(from.getY()) : 0, floor = thing.equals("parking_lobby") ? Math.min(here, 1) : here,   // (those are on the two lowest floors only)
                     ci = Math.floorDiv(from.getX(), S), cj = Math.floorDiv(from.getZ(), S);
            long seed = L.getSeed(), until = System.nanoTime() + 1_500_000_000L;
            if (thing.equals("core") || thing.equals("roof_door")) {
                boolean roof = thing.equals("roof_door");
                for (int q = 0; q <= 60 && out.isEmpty(); q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != q) continue;
                    int[] c = OfficePlan.coreAt(seed, ci + a, cj + b);
                    if (c == null || roof && !OfficePlan.roofDoor(seed, ci + a, cj + b)) continue;
                    out.add(new BlockPos((ci + a) * S + c[0] + 12, y(roof ? Strata.OFFICE_COUNT - 1 : floor) + 1, (cj + b) * S + c[1] + 11));
                }
            } else if (thing.equals("liminal_home_door")) {
                for (int q = 0; q <= 40 && out.isEmpty() && System.nanoTime() < until; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != q || System.nanoTime() > until) continue;
                    for (int[] d : OfficePlan.of(seed, floor, ci + a, cj + b).glowing) out.add(new BlockPos((ci + a) * S + d[0] + OfficeRooms.DX[d[2]], y(floor) + 1, (cj + b) * S + d[1] + OfficeRooms.DZ[d[2]]));
                }
            } else if (thing.equals("open_plan")) {                                              // so rare it's asked for by the block of twelve sections it could be in
                for (int q = 0; q <= 300 && out.isEmpty() && System.nanoTime() < until; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != q || !OfficePlan.endless(seed, floor, ci + a, cj + b)) continue;
                    OfficePlan p = OfficePlan.inside(seed, floor, ci + a, cj + b);
                    for (OfficePlan.Area r : p.areas) if ("endless".equals(r.rare)) {
                        BlockPos at = clear(p, r);
                        if (at != null) { out.add(new BlockPos((ci + a) * S + at.getX(), y(floor) + 1, (cj + b) * S + at.getZ())); break; }
                    }
                }
            } else {
                String rare = switch (thing) { case "the_department" -> "department"; case "office_left_on" -> "left_on"; case "the_window" -> "window"; case "sunken_carpet" -> "sunken"; case "open_plan" -> "endless"; case "indoor_lawn" -> "lawn"; case "flooded_desks" -> "flooded"; case "dust_sheets" -> "sheets"; case "the_seventies" -> "seventies"; default -> thing; };
                for (int q = 0; q <= 40 && out.isEmpty() && System.nanoTime() < until; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != q || System.nanoTime() > until) continue;
                    OfficePlan p = OfficePlan.inside(seed, floor, ci + a, cj + b);
                    for (OfficePlan.Area r : p.areas) if (rare.equals(r.rare) || r.rare == null && rare.equals(word(r.kind))) {
                        BlockPos at = clear(p, r);
                        if (at != null) out.add(new BlockPos((ci + a) * S + at.getX(), y(floor) + 1, (cj + b) * S + at.getZ()));
                    }
                }
            }
        }
        out.sort(java.util.Comparator.comparingDouble(q -> q.distSqr(from)));
        return out;
    }

    /** A free cell of an area, as near its middle as there is. */
    private static BlockPos clear(OfficePlan p, OfficePlan.Area r) {
        BlockPos best = null;
        double least = 1e9;
        for (int x = Math.max(0, r.x0 + 1); x < Math.min(S, r.x1); x++) for (int z = Math.max(0, r.z0 + 1); z < Math.min(S, r.z1); z++) {
            double d = Math.hypot(x - (r.x0 + r.x1) / 2., z - (r.z0 + r.z1) / 2.);
            if (p.cell[x][z] == OfficePlan.FREE && d < least) { least = d; best = new BlockPos(x, 0, z); }
        }
        return best;
    }

    /** The section a place is in, built now if it wasn't. */
    /** Whether the floor over somebody who just fell one floor has a hole in it, by them: looked for in the world, so holes built before they were all written down count too. */
    public static boolean underHole(net.minecraft.world.level.Level l, BlockPos at, double fallen) {
        int f = floorAt(at.getY());
        if (at.getY() < y(0) || f >= net.lal.backrooms.Strata.OFFICE_COUNT - 1 || fallen > net.lal.backrooms.Strata.OFFICE_PITCH + 1) return false;
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) if (l.getBlockState(new BlockPos(at.getX() + a, y(f + 1), at.getZ() + b)).isAir()) return true;
        return false;
    }

    public static void ensureAt(ServerLevel L, BlockPos at) { ensure(L, floorAt(at.getY()), Math.floorDiv(at.getX(), S), Math.floorDiv(at.getZ(), S)); }

    /** The name of where somebody is, for {@code /backrooms where}. */
    public static String name(double y) {
        return "the Office Floors, floor " + (floorAt(y) + 1);
    }

    /** The same, with the sort of area it is. */
    public static String where(ServerLevel L, BlockPos at) {
        OfficePlan p = OfficePlan.of(L.getSeed(), floorAt(at.getY()), Math.floorDiv(at.getX(), S), Math.floorDiv(at.getZ(), S));
        int a = p.area[Math.floorMod(at.getX(), S)][Math.floorMod(at.getZ(), S)];
        return name(at.getY()) + (a < 0 ? "" : ", " + word(p.areas.get(a).kind).replace('_', ' '));
    }

    /** What's built. */
    public static final class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "offices"), Data::new, CODEC, null);
        private final List<String> entries;
        private final Set<String> set;

        public Data() { this(List.of()); }

        private Data(List<String> e) { entries = new ArrayList<>(e); set = new HashSet<>(e); }

        public static Data get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

        public boolean has(int floor, int i, int j) { return set.contains(floor + "|" + i + "|" + j); }

        public boolean hasKey(String k) { return set.contains(k); }

        public void addKey(String k) { if (set.add(k)) { entries.add(k); setDirty(); } }

        void add(int floor, int i, int j) {
            String k = floor + "|" + i + "|" + j;
            if (set.add(k)) { entries.add(k); setDirty(); }
        }
    }
}
