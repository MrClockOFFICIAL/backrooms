package net.lal.backrooms.home;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.home.HomePlan.Area;
import net.lal.backrooms.home.HomePlan.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Liminal Home: a house that doesn't end, behind a glowing door on the Office Floors. Its own dimension; thirteen floors, eight of them under the ground floor, in sections of 40 x 40
 * blocks worked out from the seed ({@link HomePlan}), furnished ({@link HomeRooms}) and built round you ({@link HomeRender}). Nobody lives in it.
 */
public final class Home {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "liminal_home"));
    /** The y of the lowest floor's floor blocks, and how far apart the floors are. */
    public static final int LOWEST = 8, PITCH = 5;
    private static final int S = HomePlan.S;
    public static final int RADIUS = 1;
    /** Test hook: nothing built on the tick. */
    public static volatile boolean paused;
    /** How long the last section's floor took to build, in milliseconds. */
    public static volatile double lastMs;

    private Home() {}

    public static void init() {
        HomeBlocks.init();
        HomeProps.init();
        HomeSounds.init();
        HomeConfig.get();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Home::old);
    }

    public static boolean in(Level l) { return l.dimension() == KEY; }

    public static ServerLevel level(MinecraftServer server) { return server.getLevel(KEY); }

    public static int y(int k) { return LOWEST + k * PITCH; }

    /** The floor a height is on. */
    public static int floorAt(double y) { return Math.clamp(Math.floorDiv((int) Math.floor(y) - LOWEST, PITCH), HomePlan.LOW, HomePlan.HIGH); }

    public static void ensure(ServerLevel L, int k, int i, int j) {
        Data d = Data.get(L);
        if (k < HomePlan.LOW || k > HomePlan.HIGH || d.hasKey(k + "|" + i + "|" + j)) return;
        d.addKey("houses");
        d.addKey("strange");
        d.addKey("cellar");
        long t = System.nanoTime();
        HomeRender.build(L, k, i, j);
        d.addKey(k + "|" + i + "|" + j);
        lastMs = (System.nanoTime() - t) / 1e6;
    }

    /** Builds a piece that's there already over again, as it was planned; false if it isn't there. */
    public static boolean again(ServerLevel L, int k, int i, int j) {
        if (!Data.get(L).hasKey(k + "|" + i + "|" + j)) return false;
        HomeRender.build(L, k, i, j);
        return true;
    }

    private static boolean one(ServerLevel L, int k, int i, int j) {
        if (k < HomePlan.LOW || k > HomePlan.HIGH || Data.get(L).hasKey(k + "|" + i + "|" + j) || !Ahead.ready(L, Ahead.Area.cell(i, j, S))) return false;
        ensure(L, k, i, j);
        return true;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        HomeThings.tick(L);
        if (paused) return;
        for (ServerPlayer p : L.players()) {
            int i = Math.floorDiv(p.getBlockX(), S), j = Math.floorDiv(p.getBlockZ(), S), k = floorAt(p.getY());
            if (one(L, k, i, j) || one(L, k - 1, i, j) || one(L, k + 1, i, j) || one(L, k - 2, i, j) || one(L, k + 2, i, j)) return;      // yours, and where its stairs and holes go
            for (int d = 0; d < 3; d++) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if ((a != 0 || b != 0) && one(L, d == 0 ? k : d == 1 ? k - 1 : k + 1, i + a, j + b)) return;
            // a street with houses on it: all of it there is to see, both sides and all the way up
            if (HomePlan.suburb(L.getSeed(), k, i, j) > 0) for (int d = 0; d < 4; d++) for (int a = -d; a <= d; a++) for (int b = -1; b <= 1; b++) for (int q = -3; q <= 3; q++)
                if (Math.abs(a) == d && HomePlan.suburb(L.getSeed(), k + q, i + a, j + b) > 0 && one(L, k + q, i + a, j + b)) return;
            // a strange place, yours or next door: every storey of it
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int q = -3; q <= 3; q++) if (HomePlan.big(L.getSeed(), k + q, i + a, j + b) > 0 && one(L, k + q, i + a, j + b)) return;
            // a street, or a black room, is seen the whole length of
            for (int a = -2; a <= 2; a++) if (HomePlan.street(L.getSeed(), k, i + a, j) > 0) for (int q = -2; q <= 2; q++) if (HomePlan.street(L.getSeed(), k + q, i + a, j) > 0 && one(L, k + q, i + a, j)) return;
        }
    }

    // ------------------------------------------------------------------ where things are

    /** What a place is, from the plan. */
    public static Area area(ServerLevel L, BlockPos at) {
        HomePlan p = HomePlan.get(L.getSeed(), floorAt(at.getY()), Math.floorDiv(at.getX(), S), Math.floorDiv(at.getZ(), S));
        return p.areas.get(Math.max(0, p.area[Math.floorMod(at.getX(), S)][Math.floorMod(at.getZ(), S)]));
    }

    public static String name(Kind k) {
        return switch (k) {
            case HALL -> "a hallway"; case LIVING -> "a living room"; case KITCHEN -> "a kitchen"; case DINING -> "a dining room"; case BED -> "a bedroom"; case BATH -> "a bathroom"; case BASEMENT -> "a basement";
            case LAUNDRY -> "a laundry room"; case CLOSET -> "a closet"; case GREAT -> "a great room"; case SUNROOM -> "a sunroom"; case THEATRE -> "a home theatre"; case ATTIC -> "an attic"; case GARAGE -> "a garage";
            case NOOK -> "an office"; case NORMAL -> "a living room"; case RENOVATION -> "a room being done up"; case DUNES -> "the carpet dunes"; case ODD -> "a room"; case BLACK -> "the dark";
            case STAIRWELL -> "the endless stairwell"; case STREET -> "the Indoor Street"; case UPSIDE -> "the upside-down room"; case REPEAT -> "a hallway"; case TREE -> "a living room at Christmas";
            case BIRTHDAY -> "the Birthday"; case MODEL -> "the Model Home"; case YOURS -> "Your Room"; case DEEP_DOOR -> "the Basement Door";
            case SQUASH -> "a kitchen, too low"; case DOORS -> "a room of doors"; case SINKS -> "a bathroom, more or less"; case BEDS -> "a room of beds"; case SETS -> "a room of televisions"; case GIANT -> "a living room, too big";
            case TAPER -> "a hallway, getting narrower"; case COPIES -> "a bedroom, again"; case YARD -> "the back garden"; case FLIGHTS -> "the house of stairs"; case NEST -> "a house in a house"; case CELLAR -> "the carpeted basement";
        };
    }

    /** For {@code /backrooms where}. */
    public static String where(ServerLevel L, BlockPos at) {
        int k = floorAt(at.getY()) - HomePlan.GROUND;
        Area a = area(L, at);
        return "Liminal Home, " + (HomePlan.houseFront(a) >= 0 ? "a house front, indoors" : name(a.kind)) + (k == 0 ? ", ground floor" : k > 0 ? ", " + k + (k == 1 ? " floor up" : " floors up") : ", " + -k + (k == -1 ? " floor down" : " floors down"));
    }

    public static final List<String> THINGS = List.of("indoor_street", "great_room", "endless_stairwell", "void_doorway", "carpet_dunes", "birthday", "model_home", "your_room", "basement_door", "christmas", "upside_down",
            "repeating_hall", "house_front", "backyard", "house_of_stairs", "house_in_a_house", "giant_room", "shrinking_hallway", "copied_bedrooms", "carpeted_basement", "low_kitchen", "room_of_doors", "room_of_sinks", "room_of_beds", "room_of_televisions", "way_back", "front_door",
            "hallway", "living_room", "kitchen", "dining_room", "bedroom", "bathroom", "basement", "laundry_room", "closet", "sunroom", "home_theatre", "attic", "garage", "office", "unfinished_room");

    /** Where one of those is, worked out from the plans, built or not: nearest first, or nothing. */
    public static List<BlockPos> locate(ServerLevel L, String thing, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        long seed = L.getSeed(), until = System.nanoTime() + 1_800_000_000L;
        int ci = Math.floorDiv(from.getX(), S), cj = Math.floorDiv(from.getZ(), S), ck = floorAt(from.getY());
        Kind kind = switch (thing) {
            case "great_room" -> Kind.GREAT; case "carpet_dunes" -> Kind.DUNES; case "birthday" -> Kind.BIRTHDAY; case "model_home" -> Kind.MODEL; case "your_room" -> Kind.YOURS; case "basement_door" -> Kind.DEEP_DOOR;
            case "christmas" -> Kind.TREE; case "upside_down" -> Kind.UPSIDE; case "repeating_hall" -> Kind.REPEAT; case "indoor_street" -> Kind.STREET; case "endless_stairwell" -> Kind.STAIRWELL; case "void_doorway" -> Kind.BLACK;
            case "hallway" -> Kind.HALL; case "living_room" -> Kind.LIVING; case "kitchen" -> Kind.KITCHEN; case "dining_room" -> Kind.DINING; case "bedroom" -> Kind.BED; case "bathroom" -> Kind.BATH; case "basement" -> Kind.BASEMENT;
            case "laundry_room" -> Kind.LAUNDRY; case "closet" -> Kind.CLOSET; case "sunroom" -> Kind.SUNROOM; case "home_theatre" -> Kind.THEATRE; case "attic" -> Kind.ATTIC; case "garage" -> Kind.GARAGE; case "office" -> Kind.NOOK;
            case "unfinished_room" -> Kind.RENOVATION; case "backyard" -> Kind.YARD; case "house_of_stairs" -> Kind.FLIGHTS; case "house_in_a_house" -> Kind.NEST; case "giant_room" -> Kind.GIANT; case "shrinking_hallway" -> Kind.TAPER;
            case "copied_bedrooms" -> Kind.COPIES; case "carpeted_basement" -> Kind.CELLAR; case "low_kitchen" -> Kind.SQUASH; case "room_of_doors" -> Kind.DOORS; case "room_of_sinks" -> Kind.SINKS; case "room_of_beds" -> Kind.BEDS; case "room_of_televisions" -> Kind.SETS; default -> null;
        };
        for (int q = 0; q <= 60 && out.isEmpty() && System.nanoTime() < until; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
            if (Math.max(Math.abs(a), Math.abs(b)) != q || System.nanoTime() > until) continue;
            for (int k = HomePlan.LOW; k <= HomePlan.HIGH; k++) {
                int i = ci + a, j = cj + b;
                if (kind != null && kind.big()) {
                    int g = HomePlan.big(seed, k, i, j);
                    if (g > 0 && g % 10 == 1 && HomePlan.BIGS[g / 10 - 1] == kind) { int[] e = HomeBig.entry(seed, k, i, j); if (e != null) out.add(new BlockPos(i * S + e[0], y(k) + 1, j * S + e[1])); }
                    continue;
                }
                boolean may = switch (thing) {
                    case "way_back" -> HomePlan.wayBack(seed, k, i, j) || HomePlan.nook(k, i, j); case "front_door" -> HomePlan.frontDoor(seed, k, i, j); case "indoor_street" -> HomePlan.street(seed, k, i, j) % 10 == 1 || HomePlan.suburb(seed, k, i, j) == 1;
                    case "endless_stairwell" -> k == ck && HomePlan.tower(seed, i, j); case "void_doorway" -> HomePlan.black(seed, k, i, j); default -> true;
                };
                if (!may) continue;
                HomePlan p = HomePlan.of(seed, k, i, j);
                if (thing.equals("house_front")) { for (Area r : p.areas) if (HomePlan.houseFront(r) >= 0) { BlockPos c = clear(p, r); if (c != null) out.add(new BlockPos(i * S + c.getX(), y(k) + 1, j * S + c.getZ())); } }
                else if (kind == null) {
                    HomeRooms r = new HomeRooms(p);
                    int[] d = thing.equals("way_back") ? r.glow : r.front;
                    if (d != null) out.add(new BlockPos(i * S + d[0] + HomePlan.DX[d[2]], y(k) + 1, j * S + d[1] + HomePlan.DZ[d[2]]));
                } else for (Area r : p.areas) if (r.kind == kind) { BlockPos c = clear(p, r); if (c != null) out.add(new BlockPos(i * S + c.getX(), y(k) + 1, j * S + c.getZ())); }
            }
        }
        out.sort(java.util.Comparator.comparingDouble(q -> q.distSqr(from)));
        return out;
    }

    /** A cell of a room with nothing planned in it, as near its middle as there is. */
    static BlockPos clear(HomePlan p, Area r) {
        if (r.kind.big()) { int[] e = HomeBig.entry(p.seed, p.k - p.big % 10 + 1, p.i, p.j); return e == null ? null : new BlockPos(e[0], 0, e[1]); }
        HomeRooms f = new HomeRooms(p);
        Set<Long> taken = new HashSet<>();
        for (var t : f.things) for (var q : HomeProps.spec(t.name()).parts()) { BlockPos o = net.lal.backrooms.studio.StudioProps.offset(q, HomeRooms.FACES[t.f()]); if (t.y() + o.getY() < 3) taken.add((long) (t.x() + o.getX()) * 64 + t.z() + o.getZ()); }
        BlockPos best = null;
        double least = 1e9;
        for (int x = r.x0 + 1; x < Math.min(S, r.x1); x++) for (int z = r.z0 + 1; z < Math.min(S, r.z1); z++) {
            double d = Math.hypot(x - (r.x0 + r.x1) / 2., z - (p.sub > 0 && r.kind == Kind.STREET ? p.side == 0 ? 35 : 4 : (r.z0 + r.z1) / 2.));
            if (p.area[x][z] >= 0 && p.areas.get(p.area[x][z]) == r && p.cell[x][z] == HomePlan.FREE && d < least && !taken.contains((long) x * 64 + z)) { least = d; best = new BlockPos(x, 0, z); }
        }
        return best;
    }

    /** The section a place is in, built now if it wasn't, and the floors next to it. */
    public static void ensureAt(ServerLevel L, BlockPos at) {
        int k = floorAt(at.getY()), i = Math.floorDiv(at.getX(), S), j = Math.floorDiv(at.getZ(), S);
        ensure(L, k, i, j);
        ensure(L, k - 1, i, j);
        ensure(L, k + 1, i, j);
    }

    /** By the glowing door of the office you arrive in: in front of it, looking into the room; {x, y, z, yaw}. */
    public static int[] arrival(ServerLevel L, int i, int j) {
        HomeRooms r = new HomeRooms(HomePlan.of(L.getSeed(), HomePlan.GROUND, i, j));
        int[] d = r.glow;
        if (d == null) return null;
        return new int[]{i * S + d[0] + HomePlan.DX[d[2]], y(HomePlan.GROUND) + 1, j * S + d[1] + HomePlan.DZ[d[2]], new int[]{180, 270, 0, 90}[d[2]]};
    }

    /** Which ground somebody had been in before the houses were made [DEFAULT]: whole blocks of 4 x 4 sections of it stay as they were. Written down once, the first time a world is opened with them. */
    static void old(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null) return;
        Data d = Data.get(L);
        if (!d.hasKey("houses")) {
            Set<String> old = new HashSet<>();
            for (String e : d.entries) { String[] q = e.split("\\|"); if (q.length == 3 && q[0].matches("\\d+")) old.add("old|" + Math.floorDiv(Integer.parseInt(q[1]), 4) + "|" + Math.floorDiv(Integer.parseInt(q[2]), 4)); }
            old.forEach(d::addKey);
            d.addKey("houses");
        }
        Set<Long> all = new HashSet<>();
        for (String e : d.entries) if (e.startsWith("old|")) { String[] q = e.split("\\|"); all.add(HomePlan.block(Integer.parseInt(q[1]), Integer.parseInt(q[2]))); }
        HomePlan.OLD = Set.copyOf(all);
        if (!d.hasKey("strange")) {                                                          // (and the same again for the strange places)
            Set<String> plain = new HashSet<>();
            for (String e : d.entries) { String[] q = e.split("\\|"); if (q.length == 3 && q[0].matches("\\d+")) plain.add("plain|" + Math.floorDiv(Integer.parseInt(q[1]), 4) + "|" + Math.floorDiv(Integer.parseInt(q[2]), 4)); }
            plain.forEach(d::addKey);
            d.addKey("strange");
        }
        Set<Long> plain = new HashSet<>();
        for (String e : d.entries) if (e.startsWith("plain|")) { String[] q = e.split("\\|"); plain.add(HomePlan.block(Integer.parseInt(q[1]), Integer.parseInt(q[2]))); }
        HomePlan.PLAIN = Set.copyOf(plain);
        if (!d.hasKey("cellar")) {                                                           // (and for the carpeted basement)
            Set<String> been = new HashSet<>();
            for (String e : d.entries) { String[] q = e.split("\\|"); if (q.length == 3 && q[0].matches("\\d+")) been.add("nocellar|" + Math.floorDiv(Integer.parseInt(q[1]), 4) + "|" + Math.floorDiv(Integer.parseInt(q[2]), 4)); }
            been.forEach(d::addKey);
            d.addKey("cellar");
        }
        Set<Long> none = new HashSet<>();
        for (String e : d.entries) if (e.startsWith("nocellar|")) { String[] q = e.split("\\|"); none.add(HomePlan.block(Integer.parseInt(q[1]), Integer.parseInt(q[2]))); }
        HomePlan.NO_CELLAR = Set.copyOf(none);
        HomePlan.forget();
    }

    public static void clear() { HomePlan.OLD = Set.of(); HomePlan.PLAIN = Set.of(); HomePlan.NO_CELLAR = Set.of(); HomePlan.forget(); HomeThings.clear(); }

    /** What's built, and what's been used up. */
    public static final class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "liminal_home"), Data::new, CODEC, null);
        private final List<String> entries;
        private final Set<String> set;

        public Data() { this(List.of()); }

        private Data(List<String> e) { entries = new ArrayList<>(e); set = new HashSet<>(e); }

        public static Data get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

        public boolean hasKey(String k) { return set.contains(k); }

        public void addKey(String k) { if (set.add(k)) { entries.add(k); setDirty(); } }
    }
}
