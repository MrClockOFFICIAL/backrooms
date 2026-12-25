package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.stilllife.StillLifeDirector;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.stilllife.StillSkins;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.phys.Vec3;

/**
 * "Do You Like Air Conditioning": very rarely, every loudspeaker in the Studio plays it, once through. For as long as it does, Still Lifes come out of the rooms around whoever is
 * down there, open the doors and hunt them. When it stops so do they; and each is gone as soon as nobody is looking at it. Nothing says so.
 */
public final class StudioSong {
    private StudioSong() {}

    /** How long the song is, in ticks. */
    public static final int LENGTH = 3327;

    private static final class Band { UUID who; int came; long next; }

    private static int serial;
    private static long since = -1, empty;
    private static final Map<UUID, Band> BANDS = new HashMap<>();
    /** For tests. */
    public static int came, moved;

    public static boolean playing() { return since >= 0; }

    public static int elapsed(ServerLevel L) { return since < 0 ? 0 : (int) (L.getGameTime() - since); }

    public static void clear() {
        since = -1;
        BANDS.clear();
    }

    public static void start(ServerLevel L) {
        since = L.getGameTime();
        empty = since;
        serial++;
        came = moved = 0;
        BANDS.clear();
    }

    public static void stop(ServerLevel L) {
        if (since < 0) return;
        clear();
        for (ServerPlayer p : L.players()) if (Studio.in(L, p.getY())) ServerPlayNetworking.send(p, new StudioNet.Song(-1, 0, 0));
    }

    /** Those the song is for: anybody down there who isn't only watching. */
    public static List<ServerPlayer> here(ServerLevel L) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : L.players()) if (!p.isSpectator() && p.isAlive() && Studio.in(L, p.getY()) && Math.abs(p.getX()) < 100_000) out.add(p);
        return out;
    }

    static void tick(ServerLevel L) {
        long t = L.getGameTime();
        StudioConfig c = StudioConfig.get();
        if (since < 0) {
            if (t % 20 == 3 && c.songHours > 0 && L.getRandom().nextDouble() < 1 / (c.songHours * 3600) && !here(L).isEmpty()) start(L);
            return;
        }
        if (t % 10 != 3) return;
        List<ServerPlayer> all = here(L);
        if (!all.isEmpty()) empty = t;
        if (t - since >= LENGTH || t - empty > 200) { stop(L); return; }
        for (ServerPlayer p : L.players()) if (Studio.in(L, p.getY())) ServerPlayNetworking.send(p, new StudioNet.Song(serial, (int) (1000 * loud(L, p)), elapsed(L)));
        if (t - since < 60 || t - since > LENGTH - 400 || L.getDifficulty() == Difficulty.PEACEFUL) return;                 // (nobody new at the very end)
        for (ServerPlayer p : all) {
            if (p.isCreative()) continue;
            Band b = BANDS.get(p.getUUID());
            if (b == null) {                                                                          // people together are hunted together
                for (Band o : BANDS.values()) if (L.getPlayerByUUID(o.who) instanceof ServerPlayer q && q.distanceTo(p) < 64) b = o;
                if (b == null) { b = new Band(); b.who = p.getUUID(); BANDS.put(p.getUUID(), b); }
            }
            if (b.came >= c.songStillLifes || !b.who.equals(p.getUUID())) continue;
            Vec3 at = spot(L, p, L.getRandom());
            if (at == null) continue;
            StillLifeEntity e = StillLifeDirector.make(L, new StillLifeDirector.Spot(at, L.getRandom().nextInt(4) * 90, StillLifeEntity.PLAIN, StillSkins.Place.SPEAKERS), StillLifeEntity.RUSHER,
                    StillSkins.pick(L.getRandom(), StillSkins.Place.values()[L.getRandom().nextInt(StillSkins.Place.values().length)]), L.getRandom().nextInt(1 << 30) + 1);
            if (e == null) continue;
            e.hunt();
            L.addFreshEntity(e);
            b.came++;
            came++;
        }
    }

    /** By how far off the nearest loudspeaker is, and never so quiet that you'd miss it. */
    private static double loud(ServerLevel L, ServerPlayer p) {
        StudioRender.Room in = StudioRegions.room(L, p.blockPosition());
        if (in != null && in.s.kind == StudioMaze.Kind.MASTER) return 0;                               // (the one silent room there is)
        double best = 60;
        int rx = Math.floorDiv(p.getBlockX(), StudioRender.S), rz = Math.floorDiv(p.getBlockZ(), StudioRender.S);
        if (StudioRegions.old(L, p.blockPosition())) return 0.7;                               // (ground from before the redesign: there is always one near)
        StudioRender R = StudioRegions.region(L, StudioLevels.of(p.getY()), rx, rz);
        for (StudioRender.Room q : R.rooms) for (int[] s : q.speakers) best = Math.min(best, Math.hypot(rx * StudioRender.S + s[0] + 0.5 - p.getX(), rz * StudioRender.S + s[1] + 0.5 - p.getZ()));
        return Math.clamp(1 - best / 45, 0.35, 1);
    }

    /** Somewhere in another room, near enough to come from and out of everybody's sight. Null if this go found nowhere. */
    public static Vec3 spot(ServerLevel L, ServerPlayer p, RandomSource r) {
        for (int t = 0; t < 14; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = 16 + r.nextDouble() * 34;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            BlockPos b = new BlockPos(x, StudioLevels.floor(StudioLevels.of(p.getY())) + 1, z);
            if (!L.isLoaded(b)) continue;
            StudioRender.Room q = StudioRegions.room(L, b);
            if (q != null && (q.s.kind == StudioMaze.Kind.COPY || q.s.kind == StudioMaze.Kind.CLOSET)) continue;
            for (int up = -1; up < 4; up++) {
                BlockPos f = b.above(up);
                if (!L.getBlockState(f.below()).isFaceSturdy(L, f.below(), Direction.UP) || !L.getBlockState(f).getCollisionShape(L, f).isEmpty() || !L.getBlockState(f.above()).getCollisionShape(L, f.above()).isEmpty()) continue;
                Vec3 at = Vec3.atBottomCenterOf(f);
                if (!StillLifeDirector.hidden(L, at)) break;
                return at;
            }
        }
        return null;
    }
}
