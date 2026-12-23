package net.lal.backrooms.cassette;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.Intercoms;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tapes playing, on the server: Walkmans (heard by their owner, and quietly by anyone close by) and intercom input panels in
 * Level 0 (a tape in one takes over the PA on every speaker within about a hundred blocks, until it ends or is taken out). Every
 * half second each player is told what they should be hearing and how loud; each player's client does the rest.
 */
public final class Broadcasts {
    private Broadcasts() {}

    /** How far a Walkman carries to anyone else, and how far a panel's tape takes over the PA. */
    public static final double BOOMBOX_RANGE = 24, PA_RANGE = 100;

    static final class Playback {
        final String key;
        final Cassettes.Tape tape;
        final long started;
        final UUID holder;          // a Walkman's owner (or null)
        final BlockPos panel;       // an intercom input panel (or null)
        boolean loud;               // a boombox: heard by everyone near

        Playback(String key, Cassettes.Tape tape, long started, UUID holder, BlockPos panel) {
            this.key = key;
            this.tape = tape;
            this.started = started;
            this.holder = holder;
            this.panel = panel;
        }

        int elapsed(long now) {
            return (int) (now - started);
        }

        boolean over(long now) {
            return tape.seconds() > 0 && elapsed(now) > tape.seconds() * 20 + 10;
        }
    }

    private static final Map<String, Playback> PLAYING = new HashMap<>();
    /** What each player has been told to hear. */
    private static final Map<UUID, Map<String, Playback>> HEARING = new HashMap<>();

    static long now(MinecraftServer s) {
        return s.overworld().getGameTime();
    }

    public static boolean walkmanPlaying(UUID who) {
        return PLAYING.containsKey("w:" + who);
    }

    /** A Walkman (only its owner hears it) or a boombox (everyone near does) starts playing. One at a time each. */
    public static void startWalkman(ServerPlayer p, Cassettes.Tape t, boolean loud) {
        Playback b = new Playback("w:" + p.getUUID(), t, now(p.level().getServer()), p.getUUID(), null);
        b.loud = loud;
        PLAYING.put(b.key, b);
    }

    public static boolean playingLoud(UUID who) {
        Playback b = PLAYING.get("w:" + who);
        return b != null && b.loud;
    }

    public static void stopWalkman(UUID who) {
        PLAYING.remove("w:" + who);
    }

    public static void startPanel(MinecraftServer s, BlockPos panel, Cassettes.Tape t) {
        String k = "p:" + panel.asLong();
        PLAYING.put(k, new Playback(k, t, now(s), null, panel.immutable()));
        net.lal.backrooms.momo.MomoDance.started(s, panel, t, now(s));
    }

    /** A tape on a Studio mixing desk: it plays through that studio's speakers (heard within {@link #DESK_RANGE} blocks), until it ends or the desk is used again. */
    public static void startDesk(MinecraftServer s, BlockPos desk, Cassettes.Tape t) {
        String k = "p:" + desk.asLong();
        PLAYING.put(k, new Playback(k, t, now(s), null, desk.immutable()));
    }

    public static final double DESK_RANGE = 40;

    /** How loud a desk's tape is where a player stands (0 if out of range). */
    private static float deskVolume(Playback b, ServerPlayer p) {
        double d = Math.sqrt(Math.pow(b.panel.getX() - p.getX(), 2) + Math.pow(b.panel.getZ() - p.getZ(), 2));
        return (float) Math.max(0, 1 - d / DESK_RANGE * 0.7);
    }

    /** Is a tape playing on this desk? */
    public static boolean deskPlayingNear(net.minecraft.server.level.ServerLevel L, BlockPos at, double r) {
        if (!net.lal.backrooms.studio.Studio.in(L, at.getY())) return false;
        for (Playback b : PLAYING.values())
            if (b.panel != null && b.panel.distSqr(at) < r * r) return true;
        return false;
    }

    /** Something playing out loud near a player: what it is, where, how far it carries, and what plays it (a panel or desk, or someone's boombox or Walkman). */
    public record Near(String key, String title, String artist, net.minecraft.world.phys.Vec3 at, double range, BlockPos panel, UUID holder) {}

    /** The nearest tape playing within {@code r} blocks of a player, or null. */
    public static Near near(ServerPlayer p, double r) {
        Near best = null;
        double bd = r * r;
        for (Playback b : PLAYING.values()) {
            net.minecraft.world.phys.Vec3 at;
            if (b.panel != null) {
                if (p.level().dimension() != net.lal.backrooms.BackroomsDims.LEVEL0) continue;
                at = net.minecraft.world.phys.Vec3.atCenterOf(b.panel);
            } else {
                ServerPlayer h = p.level().getServer().getPlayerList().getPlayer(b.holder);
                if (h == null || h.level() != p.level()) continue;
                at = h.position().add(0, 1, 0);
            }
            double d = at.distanceToSqr(p.position());
            if (d > bd) continue;
            bd = d;
            best = new Near(b.key + "#" + b.started, b.tape.title(), b.tape.artist(), at, b.holder != null && !b.loud ? 8 : BOOMBOX_RANGE, b.panel, b.holder);
        }
        return best;
    }

    public static void stopPanel(BlockPos panel) {
        PLAYING.remove("p:" + panel.asLong());
    }

    public static boolean panelPlaying(BlockPos panel) {
        return PLAYING.containsKey("p:" + panel.asLong());
    }

    /** The panel tape taking over the PA where this player is, if any. */
    static Playback paTape(ServerPlayer p) {
        boolean studio = net.lal.backrooms.studio.Studio.in(p.level(), p.getY());
        if (p.level().dimension() != net.lal.backrooms.BackroomsDims.LEVEL0 && !studio) return null;
        Playback best = null;
        double bd = (studio ? DESK_RANGE : PA_RANGE) * (studio ? DESK_RANGE : PA_RANGE);
        for (Playback b : PLAYING.values()) {
            if (b.panel == null) continue;
            double dx = b.panel.getX() - p.getX(), dz = b.panel.getZ() - p.getZ();
            double d = dx * dx + dz * dz;
            if (d < bd && Math.abs(b.panel.getY() - p.getY()) < 40) { bd = d; best = b; }
        }
        return best;
    }

    /** For the PA: is a tape on instead, here? */
    public static boolean paOverridden(ServerPlayer p) {
        return paTape(p) != null;
    }

    /** Test hooks. */
    public static int playing() {
        return PLAYING.size();
    }

    static void tick(MinecraftServer server) {
        long now = now(server);
        // finished tapes stop (and a Walkman whose owner has gone, or put it away, stops too)
        PLAYING.values().removeIf(b -> {
            if (b.over(now)) {
                if (b.panel != null) IntercomInput.finished(server, b.panel);
                return true;
            }
            if (b.holder != null) {
                ServerPlayer h = server.getPlayerList().getPlayer(b.holder);
                return h == null || !Walkman.carrying(h, b.tape.id());
            }
            return false;
        });
        if (now % 10 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Map<String, float[]> want = new HashMap<>();          // key -> {mode, entity, volume}
            for (Playback b : PLAYING.values()) {
                if (b.holder == null) continue;
                ServerPlayer h = server.getPlayerList().getPlayer(b.holder);
                if (h == null) continue;
                if (h == p) want.put(b.key, new float[]{TapeNet.OWN, h.getId(), 1f});
                else if (b.loud && h.level() == p.level() && h.distanceTo(p) < BOOMBOX_RANGE)     // a boombox carries; a Walkman's only in your ears
                    want.put(b.key, new float[]{TapeNet.NEARBY, h.getId(), 1.5f});
            }
            Playback pa = paTape(p);
            if (pa != null) {
                float v = net.lal.backrooms.studio.Studio.in(p.level(), p.getY()) ? deskVolume(pa, p) : Intercoms.volumeAt(Intercoms.Data.get((ServerLevel) p.level()), p.blockPosition());
                want.put(pa.key, new float[]{TapeNet.PA, 0, v});
            }
            Map<String, Playback> had = HEARING.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
            for (var e : want.entrySet()) {
                Playback b = PLAYING.get(e.getKey());
                float[] m = e.getValue();
                if (had.put(e.getKey(), b) != b)                      // (another tape in the same machine, however quickly it was changed, is a new thing to hear)
                    ServerPlayNetworking.send(p, new TapeNet.Play(b.key, b.tape, b.elapsed(now), (int) m[0], (int) m[1], m[2]));
                else ServerPlayNetworking.send(p, new TapeNet.Volume(b.key, m[2]));
            }
            for (String k : Set.copyOf(had.keySet()))
                if (!want.containsKey(k)) {
                    had.remove(k);
                    ServerPlayNetworking.send(p, new TapeNet.Volume(k, 0));
                }
        }
        HEARING.keySet().removeIf(u -> server.getPlayerList().getPlayer(u) == null);
    }

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Broadcasts::tick);
    }

    public static void clear() {
        PLAYING.clear();
        HEARING.clear();
    }
}
