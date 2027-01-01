package net.lal.backrooms.clock;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.clock.TownFolk.Person;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The small wrongnesses of an ordinary day in town. Rare, and nobody will explain them: at most one every ten minutes. */
public final class TownOdd {
    private TownOdd() {}

    public static final int LOOK_UP = 0, TWICE = 1, LAMPS = 2, BELLS = 3, CLOCKS = 4;
    static final int COOLDOWN = 12000, CHANCE = 12;
    /** When they last all looked up; until when they are; until when the lamps burn by day. */
    static long looked = -100000, up = -1, lampsUntil = -1;
    private static final Map<UUID, Long> next = new HashMap<>();
    private static ClockManEntity twin;
    private static long twinUntil;
    /** 1 of the kinds: the next look round is that one, for certain (tests); -1 none. */
    public static volatile int forced = -1;

    static void stop() { next.clear(); looked = up = lampsUntil = -100000; twin = null; }

    static void tick(ServerLevel L) {
        long now = L.getGameTime();
        if (twin != null && (now > twinUntil || !twin.isAlive()) && (TownLives.now == null || !TownLives.now.seen(twin.position().add(0, 1.2, 0), 30))) { twin.discard(); twin = null; }
        if (now % 200 != 11 && forced < 0) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() && forced < 0 || TownThirteen.near(L)) continue;
            if (forced < 0 && (now < next.getOrDefault(p.getUUID(), now + 2400) || L.getRandom().nextInt(CHANCE) != 0)) { next.putIfAbsent(p.getUUID(), now + 2400); continue; }
            int k = forced >= 0 ? forced : L.getRandom().nextInt(4);
            forced = -1;
            next.put(p.getUUID(), now + COOLDOWN);
            fire(L, p, k, now);
        }
    }

    static boolean fire(ServerLevel L, ServerPlayer p, int kind, long now) {
        TownLives t = TownLives.now;
        if (t == null || t.folk == null || !happens(L, p, kind, now, t)) return false;
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "town_odd");
        return true;
    }

    /** One of them now; false if there's nobody about for it, or it's the wrong time of day. */
    public static boolean now(ServerLevel L, ServerPlayer p, int kind) { return fire(L, p, kind, L.getGameTime()); }

    /** Whether it did: there may be nobody about for it. */
    private static boolean happens(ServerLevel L, ServerPlayer p, int kind, long now, TownLives t) {
        switch (kind) {
            case LOOK_UP -> { if (TownNight.night(t.hour())) return false; up = now + 70; looked = now + 70; }                   // everyone, everywhere, at the same moment
            case TWICE -> {                                                                         // somebody you've just walked past is standing round the corner
                List<ClockManEntity> l = TownLives.round(L, p, 26, c -> c.resident >= 0 && c.hasLineOfSight(p));
                BlockPos b = TownLaw.corner(L, t, p, 22, 40);
                if (l.isEmpty() || b == null || twin != null) return false;
                ClockManEntity o = l.get(L.getRandom().nextInt(l.size()));
                Person q = t.person(o);
                ClockManEntity c = ClockMen.TYPE.create(L, EntitySpawnReason.EVENT);
                if (q == null || c == null) return false;
                c.setKind(q.kind);
                c.setLook(q.look);
                c.setJob(q.hat);
                c.getAttribute(Attributes.SCALE).setBaseValue(o.getAttributeBaseValue(Attributes.SCALE));
                c.setCustomName(o.getCustomName());
                c.twin = true;
                c.setPos(b.getX() + .5, b.getY(), b.getZ() + .5);
                L.addFreshEntity(c);
                twin = c;
                twinUntil = now + 1800;
            }
            case LAMPS -> lampsUntil = now + 2400;
            default -> {
                for (int k = 0; k < 5; k++) {
                    double a = L.getRandom().nextDouble() * Math.PI * 2, r = 70 + L.getRandom().nextInt(50);
                    ClockAudio.schedule(now + 30 + k * 70L, p.blockPosition().offset((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)), ClockAudio.BELL_FAR, 4f);
                }
            }
        }
        return true;
    }
}
