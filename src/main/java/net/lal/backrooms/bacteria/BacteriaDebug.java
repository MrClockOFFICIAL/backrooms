package net.lal.backrooms.bacteria;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Ops' debug view ({@code /bacteria debug}): above every Bacteria its state, suspicion and what it is
 * doing, a green mark where it guesses a noise came from, a red one where it last knew you were, and a white
 * puff at every noise it could hear. Server-side only, sent only to the players who switched it on.
 */
public final class BacteriaDebug {
    private static final Set<UUID> ON = new HashSet<>();

    private BacteriaDebug() {}

    public static boolean on(ServerPlayer p) { return ON.contains(p.getUUID()); }

    public static void set(ServerPlayer p, boolean on) {
        if (on) ON.add(p.getUUID()); else ON.remove(p.getUUID());
        if (!on) clearLabels(p.level() instanceof ServerLevel l ? l : null);
    }

    public static boolean anyOn() { return !ON.isEmpty(); }

    private static void clearLabels(ServerLevel level) {
        if (level == null || !ON.isEmpty()) return;
        for (BacteriaEntity b : level.getEntities(BacteriaEntities.BACTERIA, x -> true)) {
            b.setCustomNameVisible(false);
            b.setCustomName(null);
        }
    }

    public static void tick(ServerLevel level) {
        if (ON.isEmpty() || level.getGameTime() % 5 != 0) return;
        var viewers = level.players().stream().filter(BacteriaDebug::on).toList();
        if (viewers.isEmpty()) return;
        for (BacteriaEntity b : level.getEntities(BacteriaEntities.BACTERIA, x -> x.isAlive())) {
            b.setCustomName(net.minecraft.network.chat.Component.literal(b.brain.describe() + (b.crawling() ? " crawl" : "")));
            b.setCustomNameVisible(true);
            mark(level, viewers, b.brain.guessPos(), 0.1f, 1f, 0.1f);
            mark(level, viewers, b.brain.lastKnownPos(), 1f, 0.1f, 0.1f);
            mark(level, viewers, b.brain.goalPos(), 0.2f, 0.4f, 1f);
        }
        for (var ev : BacteriaNoise.recent(level)) {
            if (level.getGameTime() - ev.tick() > 10) continue;
            for (ServerPlayer p : viewers) level.sendParticles(p, ParticleTypes.END_ROD, true, false, ev.pos().x, ev.pos().y + 0.2, ev.pos().z, 1, 0, 0, 0, 0);
        }
    }

    private static void mark(ServerLevel level, java.util.List<ServerPlayer> viewers, Vec3 at, float r, float g, float b) {
        if (at == null) return;
        for (ServerPlayer p : viewers)
            level.sendParticles(p, new DustParticleOptions(((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255), 1.5f), true, false, at.x, at.y + 1.2, at.z, 2, 0.1, 0.8, 0.1, 0);
    }
}
