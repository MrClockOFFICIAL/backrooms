package net.lal.backrooms.stilllife;

import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.PropBlock;
import net.lal.backrooms.Strata;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBlocks;
import net.lal.backrooms.studio.StudioMaze;
import net.lal.backrooms.studio.StudioRegions;
import net.lal.backrooms.studio.StudioRender;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where they are. Which of Level 0's sections and the Studio's rooms has one is settled by the world's seed; it is put there once,
 * when somebody comes within reach of the place but can't see it. And what every player has been doing for the last few seconds,
 * for the ones who copy.
 */
public final class StillLifeDirector {
    private StillLifeDirector() {}

    /** The places that have had theirs. */
    public static final class Had extends SavedData {
        private static final Codec<Had> CODEC = Codec.STRING.listOf().xmap(l -> { Had h = new Had(); h.done.addAll(l); return h; }, h -> List.copyOf(h.done));
        public static final SavedDataType<Had> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "still_lives"), Had::new, CODEC, null);
        private final Set<String> done = new HashSet<>();
        static Had get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }
        boolean has(String k) { return done.contains(k); }
        void add(String k) { done.add(k); setDirty(); }
    }

    // ------------------------------------------------------------------ what somebody was doing

    public record Was(boolean crouch, float yaw, float pitch, boolean swing, double dx, double dz) {}

    private static final Map<UUID, ArrayDeque<Was>> LAST = new HashMap<>();

    private static final Map<UUID, Boolean> SWUNG = new HashMap<>();

    /** What a player was doing so many ticks ago, or null. */
    public static Was was(ServerPlayer p, int ago) {
        ArrayDeque<Was> q = LAST.get(p.getUUID());
        if (q == null || q.isEmpty()) return null;
        int i = q.size() - 1 - ago;
        if (i < 0) return q.peekFirst();
        for (Was w : q) if (i-- == 0) return w;
        return null;
    }

    /** Nobody else is on. */
    static boolean alone(ServerPlayer p) { return p != null && p.level().getServer().getPlayerList().getPlayerCount() < 2; }

    public static void clear() { LAST.clear(); StillNet.forget(); }

    // ------------------------------------------------------------------ every tick, in Level 0's dimension

    /** What everybody has just done, for the ones that copy it. */
    public static void record(net.minecraft.server.MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            ArrayDeque<Was> q = LAST.computeIfAbsent(p.getUUID(), u -> new ArrayDeque<>());
            Vec3 m = p.getKnownMovement();
            q.addLast(new Was(p.isCrouching(), p.getYHeadRot(), p.getXRot(), p.isSwinging() && !SWUNG.getOrDefault(p.getUUID(), false), m.x, m.z));
            SWUNG.put(p.getUUID(), p.isSwinging());
            while (q.size() > 120) q.removeFirst();
        }
    }

    public static void events(ServerLevel L) {
        StillLifeConfig c = StillLifeConfig.get();
        if (!c.enabled || L.getGameTime() % 40 != 17 || L.getGameTime() < c.firstMinutes * 1200) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            int layer = Strata.of(L, p.getY());
            if (layer == Strata.LEVEL0) level0(L, p);
            else if (Studio.in(L, p.getY())) studio(L, p);
            else if (layer == Strata.OFFICES) offices(L, p);
        }
    }

    static long mix(long a, long b, long c, long d) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ d * 0x27D4EB2F165667C5L;
        h ^= h >>> 32; h *= 0xD6E8FEB86659FD93L; h ^= h >>> 32; h *= 0xD6E8FEB86659FD93L;
        return h ^ h >>> 32;
    }

    /** Whether a section of Level 0 is one of the one in so many. */
    public static boolean section(long seed, int tx, int tz) {
        int n = StillLifeConfig.get().spawn.level0;
        return n > 0 && Math.floorMod(mix(seed, tx, tz, 0x57111), n) == 0;
    }

    public static int odds(StudioMaze.Kind k) {
        StillLifeConfig.Spawn s = StillLifeConfig.get().spawn;
        return switch (k) { case STAIR, CLOSET, GREEN, AIRCON, COPY, CLOCKS, LONE, CHAIRS, HATCH -> 0; case CARPET -> s.studioCarpet; case VHS -> s.studioVhs; default -> s.studio; };
    }

    public static boolean room(long seed, int rx, int rz, int id, StudioMaze.Kind k) {
        int n = odds(k);
        return n > 0 && Math.floorMod(mix(seed, rx, rz, 0x5000 + id), n) == 0;
    }

    /** The same on any of the Studio's levels: the middle one's as it always was, half as many on the top one, twice as many on the bottom one [ANSWER 23 Dec: "Twice as many"]. */
    public static boolean room(long seed, int level, int rx, int rz, int id, StudioMaze.Kind k) {
        if (level == net.lal.backrooms.studio.StudioLevels.MIDDLE) return room(seed, rx, rz, id, k);
        var c = net.lal.backrooms.studio.StudioConfig.get();
        double p = odds(k) <= 0 ? 0 : (level == net.lal.backrooms.studio.StudioLevels.TOP ? c.topStillLifes : c.bottomStillLifes) / odds(k);
        return (mix(seed ^ level * 0x5EEDL, rx, rz, 0x5000 + id) >>> 12 & 0xFFFFF) / (double) 0x100000 < p;
    }

    private static void level0(ServerLevel L, ServerPlayer p) {
        int T = BackroomsGenerator.TILE, tx = Math.floorDiv(p.getBlockX(), T), tz = Math.floorDiv(p.getBlockZ(), T);
        BackroomsTiles tiles = BackroomsTiles.get(L);
        for (int i = tx - 1; i <= tx + 1; i++) for (int j = tz - 1; j <= tz + 1; j++) {
            if (!section(L.getSeed(), i, j)) continue;
            Integer f = tiles.floorY(i, j);
            String key = "0:" + i + "," + j;
            if (f == null || Had.get(L).has(key)) continue;
            Spot s = level0Spot(L, i, j, f, p.getRandom());
            if (s != null && place(L, s, null, key, p)) return;
        }
    }

    /** One section of a floor in so many, on the Office Floors. */
    public static boolean officeSection(long seed, int floor, int i, int j) {
        int n = StillLifeConfig.get().spawn.office;
        return n > 0 && Math.floorMod(mix(seed ^ 0x0FF1CEL, i, j, 0x57112 + floor), n) == 0;
    }

    private static void offices(ServerLevel L, ServerPlayer p) {
        int S = net.lal.backrooms.offices.OfficePlan.S, floor = net.lal.backrooms.offices.Offices.floorAt(p.getY()), ci = Math.floorDiv(p.getBlockX(), S), cj = Math.floorDiv(p.getBlockZ(), S);
        for (int i = ci - 1; i <= ci + 1; i++) for (int j = cj - 1; j <= cj + 1; j++) {
            String key = "o:" + floor + "," + i + "," + j;
            if (!officeSection(L.getSeed(), floor, i, j) || !net.lal.backrooms.offices.Offices.Data.get(L).has(floor, i, j) || Had.get(L).has(key)) continue;
            Spot s = officeSpot(L, floor, i, j, p.getRandom());
            if (s != null && place(L, s, null, key, p)) return;
        }
    }

    /** At a desk or in a chair, mostly; or facing a wall. */
    public static Spot officeSpot(ServerLevel L, int floor, int i, int j, RandomSource r) {
        int S = net.lal.backrooms.offices.OfficePlan.S, y = net.lal.backrooms.offices.Offices.y(floor) + 1;
        Spot best = null;
        double most = -1;
        for (int t = 0; t < 90; t++) {
            BlockPos b = new BlockPos(i * S + 2 + r.nextInt(S - 4), y, j * S + 2 + r.nextInt(S - 4));
            if (!L.isLoaded(b) || !open(L, b) || !hidden(L, Vec3.atBottomCenterOf(b))) continue;
            Spot s = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                String n = net.lal.backrooms.offices.OfficeProps.name(L.getBlockState(b.relative(d)));
                if (n != null && (n.startsWith("desk") || n.startsWith("files_") || n.equals("lateral")))
                    s = new Spot(Vec3.atBottomCenterOf(b), d.toYRot(), n.startsWith("desk") ? StillLifeEntity.TYPE : StillLifeEntity.DRAWER, StillSkins.Place.OFFICE);
            }
            if (s == null) s = level0At(L, b, r);
            double v = r.nextDouble() + (s.stance == StillLifeEntity.TYPE || s.stance == StillLifeEntity.DRAWER ? 1 : 0);
            if (v > most) { most = v; best = s; }
        }
        return best;
    }

    private static void studio(ServerLevel L, ServerPlayer p) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            int rx = Math.floorDiv(p.getBlockX() + i * 28, StudioRender.S), rz = Math.floorDiv(p.getBlockZ() + j * 28, StudioRender.S);
            int level = net.lal.backrooms.studio.StudioLevels.of(p.getY());
            StudioRender R = StudioRegions.region(L, level, rx, rz);
            for (StudioRender.Room q : R.rooms) {
                if (!room(L.getSeed(), level, rx, rz, q.s.id, q.s.kind)) continue;
                BlockPos mid = StudioRegions.world(R, new BlockPos(q.x0 + q.w / 2, q.base + 1, q.z0 + q.d / 2));
                String key = "s:" + rx + "," + rz + "," + q.s.id + (level == net.lal.backrooms.studio.StudioLevels.MIDDLE ? "" : "," + level);
                if (mid.distSqr(p.blockPosition()) > 44 * 44 || !L.isLoaded(mid) || StudioRegions.room(L, mid) == null || Had.get(L).has(key)) continue;
                Spot s = studioSpot(L, R, q, p.getRandom());
                if (s != null && place(L, s, q.s.kind == StudioMaze.Kind.VHS ? StillLifeEntity.RUSHER : null, key, p)) return;
            }
        }
    }

    // ------------------------------------------------------------------ a spot that fits them

    public record Spot(Vec3 at, float yaw, int stance, StillSkins.Place place) {}

    private static boolean open(ServerLevel L, BlockPos b) {
        return L.getBlockState(b).getCollisionShape(L, b).isEmpty() && L.getBlockState(b.above()).getCollisionShape(L, b.above()).isEmpty() && L.getBlockState(b.below()).isFaceSturdy(L, b.below(), Direction.UP)
                && L.getFluidState(b).isEmpty();
    }

    private static boolean wall(ServerLevel L, BlockPos b) { return L.getBlockState(b).isSolidRender() && L.getBlockState(b.above()).isSolidRender(); }

    /** An office worker in an empty yellow room, mostly: by a desk or a chair if there is one, at the end of a hall, facing a wall, in a corner or a doorway. */
    public static Spot level0Spot(ServerLevel L, int tx, int tz, int floor, RandomSource r) {
        int T = BackroomsGenerator.TILE;
        Spot best = null;
        double most = -1;
        for (int t = 0; t < 90; t++) {
            BlockPos b = new BlockPos(tx * T + 2 + r.nextInt(T - 4), floor + 1, tz * T + 2 + r.nextInt(T - 4));
            if (!L.isLoaded(b)) continue;
            if (!open(L, b) || !hidden(L, Vec3.atBottomCenterOf(b))) continue;
            Spot s = level0At(L, b, r);
            double v = r.nextDouble() + (s.stance == StillLifeEntity.TYPE || s.stance == StillLifeEntity.SIT ? 1 : 0);
            if (v > most) { most = v; best = s; }
        }
        return best;
    }

    private static Spot level0At(ServerLevel L, BlockPos b, RandomSource r) {
        Vec3 at = Vec3.atBottomCenterOf(b);
        List<Direction> walls = new ArrayList<>();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos o = b.relative(d);
            BlockState s = L.getBlockState(o);
            if (s.getBlock() instanceof PropBlock && s.getValue(PropBlock.STYLE) == PropBlock.Style.STANDING) {
                String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
                if (n.contains("desk") || n.contains("cabinet")) return new Spot(at, d.toYRot(), n.contains("desk") ? StillLifeEntity.TYPE : StillLifeEntity.DRAWER, StillSkins.Place.OFFICE);
                if (n.contains("chair")) return new Spot(Vec3.atBottomCenterOf(o), s.getValue(PropBlock.FACING).toYRot(), StillLifeEntity.SIT, StillSkins.Place.OFFICE);
            }
            if (wall(L, o)) walls.add(d);
        }
        if (walls.size() == 2 && walls.get(0) == walls.get(1).getOpposite()) return new Spot(at, walls.get(0).getClockWise().toYRot(), StillLifeEntity.PLAIN, r.nextInt(3) == 0 ? StillSkins.Place.HALL : StillSkins.Place.OFFICE);
        if (!walls.isEmpty()) {
            Direction d = walls.get(r.nextInt(walls.size()));
            boolean into = r.nextInt(3) > 0;                                               // facing the wall, or with its back to it
            return new Spot(at, (into ? d : d.getOpposite()).toYRot(), StillLifeEntity.PLAIN, StillSkins.Place.OFFICE);
        }
        return new Spot(at, r.nextInt(4) * 90, r.nextInt(6) == 0 ? StillLifeEntity.MOP : -1, r.nextInt(6) == 0 ? StillSkins.Place.HALL : StillSkins.Place.OFFICE);
    }

    public static Spot studioSpot(ServerLevel L, StudioRender R, StudioRender.Room q, RandomSource r) {
        StudioMaze.Kind k = q.s.kind;
        boolean stage = q.features.contains("stage"), mirror = q.features.contains("mirror");
        StillSkins.Place place = switch (k) {
            case CONTROL, BOOTH, CAGE, REPAIR, ARCHIVE, STORE, RADIO, DUPE, LAMPS, FOLEY -> StillSkins.Place.DESK;
            case CARPET -> mirror ? StillSkins.Place.MIRROR : StillSkins.Place.CARPET;
            case LONG, JUNCTION -> StillSkins.Place.HALL;
            case VHS -> StillSkins.Place.TAPE;
            default -> mirror ? StillSkins.Place.MIRROR : stage ? StillSkins.Place.STAGE : StillSkins.Place.SPEAKERS;
        };
        Spot best = null;
        double most = -1;
        for (int t = 0; t < 80; t++) {
            int x = q.x0 + r.nextInt(q.w), z = q.z0 + r.nextInt(q.d);
            BlockPos b = StudioRegions.world(R, new BlockPos(x, q.base + 1, z));
            if (!L.isLoaded(b)) return null;
            for (int up = 0; up < 3 && !open(L, b); up++) b = b.above();
            if (!open(L, b) || !hidden(L, Vec3.atBottomCenterOf(b))) continue;
            boolean raised = b.getY() > StudioRegions.world(R, new BlockPos(x, q.base + 1, z)).getY();
            double v = r.nextDouble() + (place == StillSkins.Place.STAGE && raised ? 2 : 0);
            float yaw = r.nextInt(4) * 90;
            int stance = place == StillSkins.Place.MIRROR ? r.nextInt(2) == 0 ? StillLifeEntity.DANCE : -1 : -1;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState s = L.getBlockState(b.relative(d));
                if (s.is(StudioBlocks.DESK) && place == StillSkins.Place.DESK) { v += 2; yaw = d.toYRot(); stance = StillLifeEntity.TYPE; }
                else if (wall(L, b.relative(d)) && place != StillSkins.Place.STAGE) { v += 0.4; yaw = (r.nextInt(3) == 0 ? d : d.getOpposite()).toYRot(); }
            }
            if (v > most) { most = v; best = new Spot(Vec3.atBottomCenterOf(b), yaw, stance, place); }
        }
        return best;
    }

    /** Nobody can see that place, nor is anybody near it. */
    public static boolean hidden(ServerLevel L, Vec3 at) {
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.position().distanceTo(at) > 80) continue;
            if (p.position().distanceTo(at) < 14) return false;
            for (double h : new double[]{0.4, 1.2, 1.9})
                if (L.clip(new ClipContext(p.getEyePosition(), at.add(0, h, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return false;
        }
        return true;
    }

    /** How many live ones there are around a place, and how many of those are Rushers. */
    public static int[] around(ServerLevel L, Vec3 at, double range) {
        int[] n = new int[2];
        for (StillLifeEntity e : L.getEntitiesOfClass(StillLifeEntity.class, new AABB(at, at).inflate(range), e -> !e.dead() && e.position().distanceTo(at) <= range)) { n[0]++; if (e.kind() == StillLifeEntity.RUSHER) n[1]++; }
        return n;
    }

    /** Whether another may come here: around everybody who would be near it. */
    public static boolean room(ServerLevel L, Vec3 at, boolean rusher) {
        StillLifeConfig c = StillLifeConfig.get();
        List<Vec3> all = new ArrayList<>(List.of(at));
        for (ServerPlayer p : L.players()) if (p.position().distanceTo(at) <= c.nearRange) all.add(p.position());
        for (Vec3 v : all) { int[] n = around(L, v, c.nearRange); if (n[0] >= c.maxNear || rusher && n[1] >= c.maxRushersNear) return false; }
        return true;
    }

    private static boolean place(ServerLevel L, Spot s, Integer kind, String key, ServerPlayer near) {
        RandomSource r = near.getRandom();
        int k = kind != null ? kind : StillLifeEntity.roll(r);
        ServerPlayer copy = kind != null ? null : impostor(L, s.at, near, r);
        if (copy != null) k = r.nextInt(5) < 3 ? StillLifeEntity.MIMIC : StillLifeEntity.RUSHER;
        if (!room(L, s.at, k == StillLifeEntity.RUSHER)) return false;
        StillLifeEntity e = make(L, s, k, copy == null ? StillSkins.pick(r, s.place) : player(copy), r.nextInt(1 << 30) + 1);
        if (e == null) return false;
        if (copy != null) dress(e, copy);
        if (kind != null) e.tape();
        L.addFreshEntity(e);
        if (key != null) Had.get(L).add(key);
        return true;
    }

    /** One of a kind at a spot, not yet in the world. Its head has to fit under the ceiling. */
    public static StillLifeEntity make(ServerLevel L, Spot s, int kind, String skin, int seed) {
        StillLifeEntity e = StillLives.TYPE.create(L, EntitySpawnReason.EVENT);
        if (e == null) return null;
        BlockPos b = BlockPos.containing(s.at);
        int head = 2;
        while (head < 4 && L.getBlockState(b.above(head)).getCollisionShape(L, b.above(head)).isEmpty()) head++;
        for (int t = 0; t < 12 && StillTraits.of(seed, false, StillLifeConfig.get().extremeness).height() / 16f > head; t++) seed = seed * 31 + 17 & 0x3FFFFFFF | 1;
        e.be(kind, skin, seed);
        if (s.stance >= 0) { if (kind == StillLifeEntity.MIMIC) e.task(s.stance); else e.stand(s.stance > StillLifeEntity.DANCE ? s.stance == StillLifeEntity.TYPE ? StillLifeEntity.BOW : StillLifeEntity.PLAIN : s.stance); }
        e.snapTo(s.at.x, s.at.y, s.at.z, s.yaw, 0);
        e.setYBodyRot(s.yaw);
        e.setYHeadRot(s.yaw);
        return e;
    }

    // ------------------------------------------------------------------ somebody you know

    public static String player(ServerPlayer p) { return StillSkins.PLAYER + p.getUUID() + "/" + p.getGameProfile().name(); }

    /** Whom the next one copies: nearly always nobody. Somebody else who is on, not near the place, and not already copied; or, very rarely and only if you are alone, you. */
    public static ServerPlayer impostor(ServerLevel L, Vec3 at, ServerPlayer near, RandomSource r) {
        StillLifeConfig c = StillLifeConfig.get();
        if (!c.impostors) return null;
        List<ServerPlayer> all = L.getServer().getPlayerList().getPlayers();
        if (all.size() < 2) return r.nextDouble() < c.selfChance && !copied(L, near.getUUID()) ? near : null;
        if (r.nextDouble() >= c.impostorChance) return null;
        List<ServerPlayer> could = new ArrayList<>();
        for (ServerPlayer p : all) if (p != near && !p.isSpectator() && !copied(L, p.getUUID()) && (p.level() != L || p.position().distanceTo(at) > c.nearRange)) could.add(p);
        return could.isEmpty() ? null : could.get(r.nextInt(could.size()));
    }

    public static boolean copied(ServerLevel L, UUID u) {
        for (var e : L.getAllEntities()) if (e instanceof StillLifeEntity s && !s.dead() && u.equals(s.copied())) return true;
        return false;
    }

    /** What they are wearing and holding now, to look at only: it can't be taken from it and never falls. */
    public static void dress(StillLifeEntity e, ServerPlayer p) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            e.setItemSlot(s, p.getItemBySlot(s).copy());
            e.setDropChance(s, 0);
        }
    }

    /** For Momo, who may mention it: the player copied by one near somebody, or null. */
    public static java.util.UUID friendNear(ServerPlayer p, double range) {
        for (StillLifeEntity e : p.level().getEntitiesOfClass(StillLifeEntity.class, p.getBoundingBox().inflate(range), e -> !e.dead() && e.impostor())) if (!p.getUUID().equals(e.copied())) return e.copied();
        return null;
    }
}
