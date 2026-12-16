package net.lal.backrooms.bacteria;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Holder;
import net.minecraft.world.phys.Vec3;

/**
 * Everything the Bacteria says, from one place. Rules kept here, not in the brain:
 * one voice per Bacteria (a new sound waits for the old one to end, unless it is more urgent),
 * at most two howls anywhere, no two takes of one kind in a row, a little random pitch and volume
 * on every playback, muffling through walls, and a sound started once by the server (each player's
 * client plays it positionally).
 */
public final class BacteriaVoice {
    /** What it can say. The brain picks a cue; this picks the take. */
    public enum Cue {
        FAR_HOWL(true, 1), GROWL(false, 1), CUT_HOWL(true, 2), SNIFF(false, 1), INTAKE(false, 3), CLICKS(false, 1),
        HUNT_HOWL_1(true, 2), HUNT_HOWL_2(true, 3), HUNT_HOWL_3(true, 4), BREATH(false, 1),
        SEARCH_CALL(true, 2), SEARCH_GROWL(false, 1), ATTACK(false, 5), HURT(false, 4), DEATH(false, 6),
        MIMIC_CRY(false, 2), CRAWL(false, 0), CREAK(false, 0), TILE_SCRAPE(false, 0), PANEL_KNOCK(false, 0), KNOCK(false, 0);

        public final boolean howl;
        /** Higher cuts off a lower one that is still sounding; 0 = a body sound that doesn't count as the voice. */
        public final int urgency;

        Cue(boolean howl, int urgency) {
            this.howl = howl;
            this.urgency = urgency;
        }
    }

    private record Playing(long until, int urgency, boolean howl) {}

    private static final Map<UUID, Playing> VOICES = new HashMap<>();
    private static final Map<Long, Integer> LAST_TAKE = new HashMap<>();

    private BacteriaVoice() {}

    /** True if it may make this sound right now. */
    public static boolean mayPlay(BacteriaEntity b, Cue cue) {
        if (cue.urgency == 0) return true;
        long now = b.level().getGameTime();
        Playing mine = VOICES.get(b.getUUID());
        if (mine != null && mine.until > now && mine.urgency >= cue.urgency) return false;      // still sounding
        if (cue.howl) {
            int others = 0;
            for (var e : VOICES.entrySet())
                if (!e.getKey().equals(b.getUUID()) && e.getValue().howl && e.getValue().until > now) others++;
            if (others >= 2) return false;                                                       // never more than two howls
        }
        return true;
    }

    /** Plays a cue from the Bacteria (if it may), and returns whether it did. */
    public static boolean cue(BacteriaEntity b, Cue cue, float strength) {
        if (!(b.level() instanceof ServerLevel level) || !mayPlay(b, cue)) return false;
        long key = b.getUUID().getLeastSignificantBits() * 31 + cue.ordinal();
        BacteriaSounds.Take take = BacteriaSounds.pick(cue, b.getRandom(), LAST_TAKE.getOrDefault(key, -1));
        if (take == null) return false;
        LAST_TAKE.put(key, take.index());
        long now = level.getGameTime();
        if (cue.urgency > 0) VOICES.put(b.getUUID(), new Playing(now + take.ticks(), cue.urgency, cue.howl));
        BacteriaConfig cfg = BacteriaConfig.get();
        float pitch = 1f + (float) ((b.getRandom().nextDouble() * 2 - 1) * cfg.pitchRange);
        float db = (float) ((b.getRandom().nextDouble() * 2 - 1) * cfg.volumeDb);
        float vol = strength * (float) Math.pow(10, db / 20);
        Vec3 at = b.position().add(0, b.crawling() ? 1.2 : 2.5, 0);
        double reach = cue.howl ? cfg.howlReach : take.reach();
        if (cue.howl) BacteriaNoise.emit(level, at, Math.min(reach, 60), BacteriaNoise.Kind.HOWL, b.getUUID());
        Holder<SoundEvent> holder = Holder.direct(take.event());
        for (ServerPlayer p : level.players()) {
            double d = p.position().distanceTo(at);
            if (d > reach) continue;
            int walls = BacteriaNoise.walls(level, at, p.getEyePosition(), cfg.maxWallsCounted);
            float v = vol * (float) Math.pow(cfg.wallMuffle, walls);
            if (v < 0.02f) continue;
            // louder than 1 reaches further on the client (volume x 16 blocks) unless the event pins a range
            p.connection.send(new ClientboundSoundPacket(holder, SoundSource.HOSTILE, at.x, at.y, at.z, v, pitch, level.getRandom().nextLong()));
        }
        return true;
    }

    /** One voice: is this Bacteria making a sound that counts as its voice right now? */
    public static boolean speaking(BacteriaEntity b) {
        Playing p = VOICES.get(b.getUUID());
        return p != null && p.until > b.level().getGameTime();
    }

    public static void forget(UUID id) {
        VOICES.remove(id);
        LAST_TAKE.remove(id);
    }

    public static int howlsNow(ServerLevel level) {
        long now = level.getGameTime();
        int n = 0;
        for (Playing p : VOICES.values()) if (p.howl && p.until > now) n++;
        return n;
    }

    public static void clear() {
        VOICES.clear();
        LAST_TAKE.clear();
    }
}
