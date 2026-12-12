package net.lal.backrooms.momo.sound;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Plays Momo's audio. Everything is server-side and rate limited: per-entity timers
 * for the drone and footsteps, plus a small queue of delayed sounds (footstep
 * bursts and the sounds that linger after she vanishes). The queue holds only
 * plain values, is drained every tick and cleared when the server stops.
 */
public final class MomoSoundDirector {
    private record Pending(ServerLevel level, double x, double y, double z, SoundEvent sound,
                           float volume, float pitch, long due) {}

    private static final List<Pending> QUEUE = new ArrayList<>();
    private static final int MAX_QUEUED = 64;

    private MomoSoundDirector() {}

    /** Per-entity timers; called from the entity tick. */
    public static void tick(MomoEntity momo, ServerPlayer target) {
        ServerLevel level = (ServerLevel) momo.level();
        RandomSource r = momo.getRandom();
        MomoConfig cfg = MomoConfig.get();
        double dist = momo.distanceTo(target);
        if (dist > 40) return;
        float closeness = (float) Math.clamp(1 - dist / 40, 0, 1);   // 0 far .. 1 on top of you

        // distorted drone that grows as she approaches
        if (--momo.ambientTimer <= 0) {
            momo.ambientTimer = cfg.ambientSoundIntervalTicks / 2 + r.nextInt(Math.max(1, cfg.ambientSoundIntervalTicks));
            play(level, momo.position(), MomoSounds.AMBIENT, 0.25f + 0.9f * closeness, 0.9f + 0.2f * r.nextFloat());
            if (dist < 14 && r.nextInt(3) == 0)
                play(level, momo.getEyePosition(), MomoSounds.WHISPER, 0.5f + 0.5f * closeness, 0.9f + 0.2f * r.nextFloat());
            // rarely, while she follows you out of sight: a low laugh
            else if (momo.brainState() == MomoState.STALKING && !momo.isInAnyonesView() && dist < 24 && r.nextInt(5) == 0)
                play(level, momo.getEyePosition(), MomoSounds.LAUGH, 0.6f + 0.4f * closeness, 0.85f + 0.15f * r.nextFloat());
        }
        // hunting: she screams as she comes for you
        if (momo.isHunting() && --momo.screamTimer <= 0) {
            momo.screamTimer = 50 + r.nextInt(70);                         // every 2.5-6 s
            play(level, momo.getEyePosition(), MomoSounds.SCREAM, 1.3f + 0.5f * closeness, 0.92f + 0.16f * r.nextFloat());
        }
        // watching or following: quiet breathing and clicking, only heard fairly close
        MomoState s = momo.brainState();
        if ((s == MomoState.OBSERVING || s == MomoState.STALKING) && --momo.stalkSoundTimer <= 0) {
            momo.stalkSoundTimer = 70 + r.nextInt(110);                    // every 3.5-9 s
            play(level, momo.getEyePosition(), MomoSounds.STALK, 0.18f + 0.3f * closeness, 0.9f + 0.15f * r.nextFloat());
        }
        // heartbeat for the player when she is very close and hunting
        if (momo.isHunting() && dist < 12 && level.getGameTime() % 22 == 0)
            playTo(target, MomoSounds.HEARTBEAT, 0.6f + 0.4f * closeness, 1f);

        // footsteps in an adjacent corridor, from roughly her direction
        if (--momo.footstepTimer <= 0) {
            momo.footstepTimer = cfg.footstepIntervalTicks / 2 + r.nextInt(Math.max(1, cfg.footstepIntervalTicks));
            if (!momo.isObservedNow() && dist > 6) footstepBurst(level, target, momo.position(), r);
        }
    }

    /** 3-5 steps a few blocks off the player's position toward (and to one side of) {@code from}. */
    public static void footstepBurst(ServerLevel level, ServerPlayer near, Vec3 from, RandomSource r) {
        Vec3 p = near.position();
        Vec3 dir = from.subtract(p);
        double len = Math.max(1, dir.horizontalDistance());
        Vec3 fwd = new Vec3(dir.x / len, 0, dir.z / len);
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x).scale(r.nextBoolean() ? 1 : -1);
        double d = Math.min(len, 7 + r.nextInt(6));
        Vec3 start = p.add(fwd.scale(d)).add(side.scale(3 + r.nextInt(3)));
        int steps = 3 + r.nextInt(3);
        long now = level.getGameTime();
        for (int i = 0; i < steps; i++) {
            Vec3 at = start.add(side.scale(-0.7 * i));
            queue(level, at, MomoSounds.FOOTSTEP, 0.7f, 0.9f + 0.2f * r.nextFloat(), now + 1 + i * 7L);
        }
    }

    /** Sounds that carry on briefly where she was, after she is gone. */
    public static void lingerAfterVanish(ServerLevel level, Vec3 at, RandomSource r) {
        long now = level.getGameTime();
        play(level, at, MomoSounds.VANISH, 0.7f, 0.9f + 0.2f * r.nextFloat());
        int steps = 2 + r.nextInt(3);
        for (int i = 0; i < steps; i++)
            queue(level, at.add(r.nextGaussian() * 2, 0, r.nextGaussian() * 2), MomoSounds.FOOTSTEP, 0.5f, 0.95f, now + 12 + i * 9L);
        queue(level, at, MomoSounds.AMBIENT, 0.35f, 0.85f, now + 40 + r.nextInt(30));
    }

    public static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** A sound only this player hears (e.g. their own heartbeat). */
    public static void playTo(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.HOSTILE, player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    private static void queue(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch, long due) {
        if (QUEUE.size() >= MAX_QUEUED) return;
        QUEUE.add(new Pending(level, at.x, at.y, at.z, sound, volume, pitch, due));
    }

    /** Drained once per level tick. */
    public static void tickQueue(ServerLevel level) {
        long now = level.getGameTime();
        for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (p.level != level || p.due > now) continue;
            level.playSound(null, p.x, p.y, p.z, p.sound, SoundSource.HOSTILE, p.volume, p.pitch);
            it.remove();
        }
    }

    public static void clear() {
        QUEUE.clear();
    }
}
