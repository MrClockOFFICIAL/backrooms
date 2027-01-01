package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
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
 * Level Fun = ): a children's party that never ends. Its own dimension, one floor of halls and party rooms worked out from the seed ({@link FunPlan}), furnished ({@link FunRooms})
 * and built round you ({@link FunRender}). It gets worse with every step away from the Entrance Room.
 */
public final class Fun {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level_fun"));
    public static final String NAME = "Level Fun = )";
    /** The y of the floor blocks. */
    public static final int FLOOR = 64;
    private static final int S = FunPlan.S;
    /** Test hook: nothing built on the tick. */
    public static volatile boolean paused;
    /** How long the last area took to build, in milliseconds. */
    public static volatile double lastMs;

    private Fun() {}

    public static void init() {
        FunBlocks.init();
        FunProps.init();
        FunDoors.init();
        FunThings.init();
        FunConfig.get();
    }

    public static boolean in(Level l) { return l.dimension() == KEY; }

    public static ServerLevel level(MinecraftServer server) { return server.getLevel(KEY); }

    public static void ensure(ServerLevel L, int i, int j) {
        Data d = Data.get(L);
        if (d.hasKey(i + "|" + j)) return;
        long t = System.nanoTime();
        FunRender.build(L, i, j);
        d.addKey(i + "|" + j);
        lastMs = (System.nanoTime() - t) / 1e6;
    }

    /** Builds a piece that's there already over again, as it was planned; false if it isn't there. */
    public static boolean again(ServerLevel L, int i, int j) {
        if (!Data.get(L).hasKey(i + "|" + j)) return false;
        FunRender.build(L, i, j);
        return true;
    }

    /** The area a place is in and those round it whose walls it can have. */
    public static void ensureAt(ServerLevel L, BlockPos at) {
        int i = Math.floorDiv(at.getX(), S), j = Math.floorDiv(at.getZ(), S);
        ensure(L, i, j);
        ensure(L, i + 1, j);
        ensure(L, i, j + 1);
    }

    private static boolean one(ServerLevel L, int i, int j) {
        if (Data.get(L).hasKey(i + "|" + j) || !Ahead.ready(L, Ahead.Area.cell(i, j, S))) return false;
        ensure(L, i, j);
        return true;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L != null) FunBirthday.tick(server, L);
        FunBody.tick(server);
        FunWays.tick(server);
        if (L != null) FunParty.tick(L);
        if (L == null || L.players().isEmpty()) return;
        FunThings.tick(L);
        FunDirector.tick(L);
        if (paused) return;
        for (ServerPlayer p : L.players()) {
            int i = Math.floorDiv(p.getBlockX(), S), j = Math.floorDiv(p.getBlockZ(), S);
            if (one(L, i, j)) return;
            // the nearer ones first: the side of the area you're on
            int a = Math.floorMod(p.getBlockX(), S) < S / 2 ? -1 : 1, b = Math.floorMod(p.getBlockZ(), S) < S / 2 ? -1 : 1;
            for (int[] q : new int[][]{{a, 0}, {0, b}, {a, b}, {-a, 0}, {0, -b}, {-a, b}, {a, -b}, {-a, -b}}) if (one(L, i + q[0], j + q[1])) return;
        }
    }

    // ------------------------------------------------------------------ where things are

    public static FunPlan plan(ServerLevel L, BlockPos at) { return FunPlan.of(L.getSeed(), Math.floorDiv(at.getX(), S), Math.floorDiv(at.getZ(), S)); }

    /** The room a place is in, or null in a hall. */
    public static Room room(ServerLevel L, BlockPos at) { return plan(L, at).at(at.getX(), at.getZ()); }

    public static String name(Kind k) {
        return switch (k) {
            case HALL -> "a hallway"; case PARTY -> "a party room"; case LONG -> "a long party hall"; case LONELY -> "a party for two"; case DARK -> "a dark party room"; case MURAL -> "a mural room"; case MUSIC -> "a music room"; case KITCHEN -> "a kitchen";
            case PLAY -> "a play room"; case BLACKLIGHT -> "a blacklight room"; case SEALED -> "a room with no way in"; case ENTRANCE -> "the Entrance Room"; case FOYER -> "the first hall"; case CAMP -> "somebody's camp";
        };
    }

    /** For {@code /backrooms where}. */
    public static String where(ServerLevel L, BlockPos at) {
        Room a = room(L, at);
        return NAME + ", " + name(a == null ? Kind.HALL : a.kind) + ", " + Math.round(FunPlan.far(at.getX() + .5, at.getZ() + .5)) + " blocks in";
    }

    public static final List<String> THINGS = List.of("entrance_room", "party_room", "long_party_hall", "lonely_party", "dark_party", "mural_room", "music_room", "kitchen", "play_room", "blacklight_room", "sealed_room", "camp", "partypooper", "exit", "fake_exit");

    static Kind kind(String thing) {
        return switch (thing) {
            case "entrance_room" -> Kind.ENTRANCE; case "party_room" -> Kind.PARTY; case "long_party_hall" -> Kind.LONG; case "lonely_party" -> Kind.LONELY; case "dark_party" -> Kind.DARK; case "mural_room" -> Kind.MURAL; case "music_room" -> Kind.MUSIC;
            case "kitchen" -> Kind.KITCHEN; case "play_room" -> Kind.PLAY; case "blacklight_room" -> Kind.BLACKLIGHT; case "sealed_room" -> Kind.SEALED; case "camp", "partypooper" -> Kind.CAMP; default -> null;
        };
    }

    /** Where one of those is, worked out from the plans, built or not: nearest first, or nothing. */
    public static List<BlockPos> locate(ServerLevel L, String thing, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        long seed = L.getSeed(), until = System.nanoTime() + 1_800_000_000L;
        int ci = Math.floorDiv(from.getX(), S), cj = Math.floorDiv(from.getZ(), S);
        Kind kind = kind(thing);
        if (kind == Kind.ENTRANCE) return new ArrayList<>(List.of(new BlockPos(FunPlan.anchor(ci) * S + 32, FLOOR + 1, FunPlan.anchor(cj) * S + 46)));
        for (int q = 0; q <= 60 && System.nanoTime() < until; q++) {
            for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                if (Math.max(Math.abs(a), Math.abs(b)) != q) continue;
                FunPlan p = FunPlan.of(seed, ci + a, cj + b);
                if (kind == null) for (FunPlan.Exit e : p.exits) { if (e.real() == thing.equals("exit")) out.add(new BlockPos(p.i * S + e.x() - FunPlan.DX[e.f()], FLOOR + 1, p.j * S + e.z() - FunPlan.DZ[e.f()])); }
                else for (Room m : p.rooms) if (m.kind == kind) out.add(clear(p, m));
            }
            if (!out.isEmpty() && q > 0) break;
        }
        out.sort(java.util.Comparator.comparingDouble(o -> o.distSqr(from)));
        return out;
    }

    /** Somewhere to stand in a room, as near its middle as there is. */
    public static BlockPos clear(FunPlan p, Room m) {
        Set<Long> taken = new HashSet<>();
        FunRooms in = new FunRooms(p);
        for (var t : in.bits) if (t.y() < 3) taken.add((long) t.x() * S + t.z());
        for (var t : in.things) for (var q : FunProps.spec(t.name()).parts()) { BlockPos o = net.lal.backrooms.studio.StudioProps.offset(q, FunRooms.FACES[t.f()]); if (t.y() + o.getY() < 3 && FunProps.spec(t.name()).solid()) taken.add((long) (t.x() + o.getX()) * S + t.z() + o.getZ()); }
        BlockPos best = null;
        double least = 1e9;
        for (int x = m.x0 + 1; x < m.x1; x++) for (int z = m.z0 + 1; z < m.z1; z++) {
            double d = Math.hypot(x - (m.x0 + m.x1) / 2., z - (m.z0 + m.z1) / 2.);
            if (!p.wall[x][z] && d < least && !taken.contains((long) x * S + z) && !FunPits.over(p, x, z)) { least = d; best = new BlockPos(p.i * S + x, FLOOR + 1, p.j * S + z); }
        }
        return best == null ? new BlockPos(p.i * S + (m.x0 + m.x1) / 2, FLOOR + 1, p.j * S + (m.z0 + m.z1) / 2) : best;
    }

    public static void clear() { FunPlan.forget(); FunThings.clear(); }

    /** What's built, and what's been used up. */
    public static final class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> List.copyOf(d.set));
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level_fun"), Data::new, CODEC, null);
        private final Set<String> set;

        public Data() { this(List.of()); }

        private Data(List<String> e) { set = new java.util.LinkedHashSet<>(e); }

        public static Data get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

        public boolean hasKey(String k) { return set.contains(k); }

        public void addKey(String k) { if (set.add(k)) setDirty(); }

        public void removeKey(String k) { if (set.remove(k)) setDirty(); }
    }
}
