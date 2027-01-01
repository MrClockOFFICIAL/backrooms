package net.lal.backrooms.momo.mind;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.cassette.Broadcasts;
import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** She listens to what is playing near her. Phonk she can't stand: she drops everything, walks straight at it and breaks what is playing it, if she can get there. */
public final class PhonkRage {
    private PhonkRage() {}

    private static final Map<UUID, String> HEARD = new HashMap<>();
    /** Test hook: speakers she has broken. */
    public static int broken;

    public static boolean isPhonk(String... words) {
        return String.join(" ", words).toLowerCase(Locale.ROOT).contains("phonk");
    }

    public static void clear() {
        HEARD.clear();
    }

    static void tick(MinecraftServer s) {
        if (s.getTickCount() % 20 != 3 || Broadcasts.playing() == 0) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            Broadcasts.Near b = Broadcasts.near(p, 24);
            if (b == null) { HEARD.remove(p.getUUID()); continue; }
            for (MomoEntity m : p.level().getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(40), e -> e.isAlive() && e.position().distanceTo(b.at()) <= b.range())) {
                if (!b.key().equals(HEARD.put(p.getUUID(), b.key())) && BondEvents.listener != null) BondEvents.listener.played(p, b.title(), b.artist());
                if (isPhonk(b.title(), b.artist()) && m.targetPlayer() == p && m.tactic != Tactic.SILENCE_IT) {
                    Bonds.event(p, "played_phonk", 1, 1200);
                    net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.MOMO, p, "phonk");
                    m.silencing = b;
                    Tactics.start(m, p, Tactic.SILENCE_IT);
                }
            }
        }
    }

    /** She is there: it stops. An intercom panel breaks; a boombox or Walkman is only knocked quiet. */
    static void breakIt(ServerLevel L, MomoEntity m, Broadcasts.Near b) {
        broken++;
        if (b.panel() != null) {
            Broadcasts.stopPanel(b.panel());
            if (!net.lal.backrooms.studio.Studio.in(L, b.panel().getY())) L.destroyBlock(b.panel(), true, m);
        } else Broadcasts.stopWalkman(b.holder());
        L.playSound(null, b.at().x, b.at().y, b.at().z, net.minecraft.sounds.SoundEvents.ITEM_BREAK.value(), net.minecraft.sounds.SoundSource.HOSTILE, 1, 0.7f);
    }
}
