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
                           float volume, float pitch, long due, boolean classic) {}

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
        boolean classic = MomoConfig.classicSounds(momo.getUUID());

        // presence: the old distorted drone that grows as she approaches; her own close breathing in the new set
        if (--momo.ambientTimer <= 0) {
            momo.ambientTimer = cfg.ambientSoundIntervalTicks / 2 + r.nextInt(Math.max(1, cfg.ambientSoundIntervalTicks));
            if (classic || dist < 12)
                play(momo, momo.position(), MomoSounds.AMBIENT, classic ? 0.25f + 0.9f * closeness : 0.25f + 0.5f * closeness, 0.9f + 0.2f * r.nextFloat());
            if (dist < 14 && r.nextInt(3) == 0)
                play(momo, momo.getEyePosition(), MomoSounds.WHISPER, 0.5f + 0.5f * closeness, 0.9f + 0.2f * r.nextFloat());
            // rarely, while she follows you out of sight: a low laugh
            else if (momo.brainState() == MomoState.STALKING && !momo.isInAnyonesView() && dist < 24 && r.nextInt(5) == 0)
                play(momo, momo.getEyePosition(), MomoSounds.LAUGH, 0.6f + 0.4f * closeness, 0.85f + 0.15f * r.nextFloat());
        }
        // hunting: she screams as she comes for you; in the new set most are ragged screeches, and she pants between
        if (momo.isHunting() && --momo.screamTimer <= 0) {
            momo.screamTimer = 50 + r.nextInt(70);                         // every 2.5-6 s
            SoundEvent e = classic || r.nextInt(3) == 0 ? MomoSounds.SCREAM : MomoSounds.get("screech");
            play(momo, momo.getEyePosition(), e, 1.3f + 0.5f * closeness, 0.92f + 0.16f * r.nextFloat());
        }
        MomoState s = momo.brainState();
        if (momo.isHunting() && !classic && dist < 28 && --momo.stalkSoundTimer <= 0) {
            momo.stalkSoundTimer = 30 + r.nextInt(40);
            playNamed(momo, level, momo.getEyePosition(), "pant", 0.6f + 0.5f * closeness);
        } else if (!momo.isHunting() && (s == MomoState.OBSERVING || s == MomoState.STALKING)) {
            if (classic) {
                // watching or following: quiet breathing and clicking, only heard fairly close
                if (--momo.stalkSoundTimer <= 0) {
                    momo.stalkSoundTimer = 70 + r.nextInt(110);                    // every 3.5-9 s
                    play(momo, momo.getEyePosition(), MomoSounds.STALK, 0.18f + 0.3f * closeness, 0.9f + 0.15f * r.nextFloat());
                }
            } else {
                MomoMoodSounds.tick(momo, target, dist, r);                // her mood's own palette
            }
        }
        // heartbeat for the player when she is very close and hunting
        if (momo.isHunting() && dist < 12 && level.getGameTime() % 22 == 0)
            playTo(target, MomoSounds.HEARTBEAT, 0.6f + 0.4f * closeness, 1f);

        // footsteps in an adjacent corridor, from roughly her direction
        if (--momo.footstepTimer <= 0) {
            momo.footstepTimer = cfg.footstepIntervalTicks / 2 + r.nextInt(Math.max(1, cfg.footstepIntervalTicks));
            if (!momo.isObservedNow() && dist > 6) footstepBurst(level, target, momo.position(), r, classic);
        }
    }

    public static void footstepBurst(ServerLevel level, ServerPlayer near, Vec3 from, RandomSource r) {
        footstepBurst(level, near, from, r, MomoConfig.classicSoundsForced());
    }

    /** 3-5 steps a few blocks off the player's position toward (and to one side of) {@code from}, on the floor they are on. */
    public static void footstepBurst(ServerLevel level, ServerPlayer near, Vec3 from, RandomSource r, boolean classic) {
        Vec3 p = near.position();
        Vec3 dir = from.subtract(p);
        double len = Math.max(1, dir.horizontalDistance());
        Vec3 fwd = new Vec3(dir.x / len, 0, dir.z / len);
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x).scale(r.nextBoolean() ? 1 : -1);
        double d = Math.min(len, 7 + r.nextInt(6));
        Vec3 start = p.add(fwd.scale(d)).add(side.scale(3 + r.nextInt(3)));
        int steps = 3 + r.nextInt(3);
        long now = level.getGameTime();
        SoundEvent step = MomoSounds.FOOTSTEP;
        if (!classic) {
            String floor = MimicLog.floorOf(level.getBlockState(near.blockPosition().below()));
            SoundEvent e = MomoSounds.get("step_" + floor + "_walk");
            if (e != null) step = e;
        }
        for (int i = 0; i < steps; i++) {
            Vec3 at = start.add(side.scale(-0.7 * i));
            queue(level, at, step, 0.7f, classic ? 0.9f + 0.2f * r.nextFloat() : 0.98f + 0.04f * r.nextFloat(), now + 1 + i * 7L, classic);
        }
    }

    /** Sounds that carry on briefly where she was, after she is gone (the new set: her breathing simply stops, and nothing follows). */
    public static void lingerAfterVanish(ServerLevel level, Vec3 at, RandomSource r) {
        lingerAfterVanish(level, at, r, MomoConfig.classicSoundsForced());
    }

    public static void lingerAfterVanish(ServerLevel level, Vec3 at, RandomSource r, boolean classic) {
        long now = level.getGameTime();
        MomoRoom.play(level, at, MomoSounds.VANISH, classic ? 0.7f : 0.9f, classic ? 0.9f + 0.2f * r.nextFloat() : 1f, classic);
        if (!classic) return;
        int steps = 2 + r.nextInt(3);
        for (int i = 0; i < steps; i++)
            queue(level, at.add(r.nextGaussian() * 2, 0, r.nextGaussian() * 2), MomoSounds.FOOTSTEP, 0.5f, 0.95f, now + 12 + i * 9L, true);
        queue(level, at, MomoSounds.AMBIENT, 0.35f, 0.85f, now + 40 + r.nextInt(30), true);
    }

    /** For callers with no Momo behind the sound: the old recordings only if the setting forces them. */
    public static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        MomoRoom.play(level, at, sound, volume, narrow(pitch, MomoConfig.classicSoundsForced()), MomoConfig.classicSoundsForced());
    }

    /** Her sound, in her set (new or classic), through the room it is heard in. */
    public static void play(MomoEntity momo, Vec3 at, SoundEvent sound, float volume, float pitch) {
        boolean classic = MomoConfig.classicSounds(momo.getUUID());
        MomoRoom.play((ServerLevel) momo.level(), at, sound, volume, narrow(pitch, classic), classic);
    }

    /** One of the new set by short name ("pant", "mimic_door", "step_tile_run"), through the room. */
    public static void playNamed(MomoEntity momo, ServerLevel level, Vec3 at, String name, float volume) {
        SoundEvent e = MomoSounds.get(name);
        if (e == null) return;
        MomoRoom.play(level, at, e, volume, 0.985f + 0.03f * momo.getRandom().nextFloat(), false);
    }

    /** Same, for the things that are not a Momo with a mind (her apparition dancing). */
    public static void playNamed(MomoEntity none, ServerLevel level, Vec3 at, String name, float volume, RandomSource r) {
        SoundEvent e = MomoSounds.get(name);
        if (e == null) return;
        MomoRoom.play(level, at, e, volume, 0.985f + 0.03f * r.nextFloat(), false);
    }

    /** The new takes are all different recordings, so pitch only varies a little; the classic ones need the spread. */
    private static float narrow(float pitch, boolean classic) {
        return classic ? pitch : 1f + (pitch - 1f) * 0.3f;
    }

    /** A sound only this player hears (e.g. their own heartbeat). */
    public static void playTo(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.HOSTILE, player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    private static void queue(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch, long due, boolean classic) {
        if (QUEUE.size() >= MAX_QUEUED) return;
        QUEUE.add(new Pending(level, at.x, at.y, at.z, sound, volume, pitch, due, classic));
    }

    /** Drained once per level tick. */
    public static void tickQueue(ServerLevel level) {
        long now = level.getGameTime();
        for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (p.level != level || p.due > now) continue;
            MomoRoom.play(level, new Vec3(p.x, p.y, p.z), p.sound, p.volume, p.pitch, p.classic);
            it.remove();
        }
    }

    public static void clear() {
        QUEUE.clear();
    }
}
