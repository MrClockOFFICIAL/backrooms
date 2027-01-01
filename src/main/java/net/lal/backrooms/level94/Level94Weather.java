package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Motion's rare weather, by day only. <b>Clayfall</b>: fat blue droplets of wet clay fall for a minute,
 * harmless, and leave everything a little damp-smelling. <b>Snowstos</b>: a flat white sky and a snow
 * that is not snow; a warning first (the sky goes quiet, a low tone), then it comes down: anyone left
 * under open sky is slowed, chilled and sickened until they get under a roof.
 * <p>Rare: each morning there is a 1 in {@link #MORNING_ODDS} chance of one event that day, somewhere
 * in the first two-thirds of it. Nothing at night, and an event ends at dusk.
 */
public final class Level94Weather {
    public enum Kind { NONE, CLAYFALL, SNOWSTOS }

    /** [DEFAULT] "Rare" [ANSWER 8 Dec]: about one day in five has weather. */
    public static final int MORNING_ODDS = 5;
    public static final int WARNING_TICKS = 600, EVENT_TICKS = 1800;
    private static final DustParticleOptions CLAY = new DustParticleOptions(0x3f6fd8, 1.6f);

    private static Kind kind = Kind.NONE;
    private static long startsAt = -1, endsAt = -1;
    private static boolean rolledToday;

    private Level94Weather() {}

    public static void reset() {
        kind = Kind.NONE;
        startsAt = endsAt = -1;
        rolledToday = false;
    }

    public static Kind kind() {
        return kind;
    }

    /** True while the weather is actually falling (not during the warning). */
    public static boolean falling(long now) {
        return kind != Kind.NONE && now >= startsAt && now < endsAt;
    }

    /** Plans an event to begin {@code delay} ticks from now (tests, and the morning roll). */
    public static void plan(Kind k, long now, long delay) {
        kind = k;
        startsAt = now + delay + (k == Kind.SNOWSTOS ? WARNING_TICKS : 0);
        endsAt = startsAt + EVENT_TICKS;
    }

    /** Ticks until it's over, its warning included; 0 if there's none. */
    public static long left(long now) { return kind == Kind.NONE ? 0 : Math.max(0, endsAt - now); }

    /** Ends it. */
    public static void stop() { kind = Kind.NONE; startsAt = endsAt = -1; }

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        boolean night = Level94.isNight(L);
        if (night) {
            if (kind != Kind.NONE) reset();
            rolledToday = false;
            return;
        }
        RandomSource r = L.getRandom();
        if (!rolledToday && kind == Kind.NONE) {                                 // the morning roll
            rolledToday = true;
            if (r.nextInt(MORNING_ODDS) == 0) plan(r.nextInt(3) < 2 ? Kind.CLAYFALL : Kind.SNOWSTOS, now, 600 + r.nextInt(5000));
        }
        if (kind == Kind.NONE) return;
        if (now == startsAt - WARNING_TICKS && kind == Kind.SNOWSTOS) warn(L);
        if (now >= endsAt) {
            for (ServerPlayer p : L.players()) p.sendOverlayMessage(Component.literal(kind == Kind.SNOWSTOS ? "The white sky clears. It's only a hill again." : "The last of the blue clay patters down."));
            kind = Kind.NONE;
            return;
        }
        if (!falling(now) || now % 4 != 0) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            for (int i = 0; i < 18; i++) {                                       // a column of it, round the player
                double x = p.getX() + (r.nextDouble() - 0.5) * 24, z = p.getZ() + (r.nextDouble() - 0.5) * 24, y = p.getY() + 6 + r.nextDouble() * 6;
                if (kind == Kind.CLAYFALL) L.sendParticles(CLAY, x, y, z, 0, 0, -0.6, 0, 1.0);
                else L.sendParticles(ParticleTypes.ITEM_SNOWBALL, x, y, z, 1, 0.05, 0, 0.05, 0.0);
            }
            if (kind == Kind.SNOWSTOS && now % 20 == 0 && exposed(L, p)) {
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0, false, false));
                p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 40, p.getTicksFrozen() + 30));
            }
        }
    }

    private static void warn(ServerLevel L) {
        for (ServerPlayer p : L.players()) {
            p.sendOverlayMessage(Component.literal("The sky has gone flat and white, and the birds have stopped. Get under a roof."));
            L.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 1.2f, 0.5f);
        }
    }

    /** Open to the sky. */
    public static boolean exposed(ServerLevel L, ServerPlayer p) {
        BlockPos at = p.blockPosition().above();
        return L.canSeeSky(at);
    }
}
