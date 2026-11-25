package net.lal.backrooms.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.Intercoms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Level 0's PA, heard: the track the server says is on, at the loudness it says (by how near the nearest speaker is). */
public final class IntercomClient {
    private IntercomClient() {}

    private static Broadcast playing;
    private static int serial = -1, quiet;
    private static float target;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Intercoms.Payload.TYPE, (p, ctx) -> {
            quiet = 0;
            target = p.volume();
            Minecraft mc = ctx.client();
            if (p.track() < 0) {
                if (playing != null) playing.target = 0;
                return;
            }
            if (p.serial() != serial || playing == null) {
                if (playing != null) playing.target = 0;
                boolean fresh = p.serial() != serial;
                serial = p.serial();
                if (fresh && p.elapsed() < 40) mc.getSoundManager().play(SimpleSoundInstance.forUI(Intercoms.CHIME, 1.0f, target * 0.8f));
                playing = new Broadcast(Intercoms.MUSIC[p.track()], target, p.elapsed() / 20.0);  // from where the broadcast is, not the top
                lastStartAt = playing.startAt;
                mc.getSoundManager().play(playing);
            }
            playing.target = target;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (playing == null) return;
            if (++quiet > 30 || mc.level == null) {                       // out of Level 0 (nothing heard for a second and a half): fade it out
                playing.target = 0;
                if (playing.isStopped() || quiet > 100) {                    // faded out (or never got going): let it go
                    mc.getSoundManager().stop(playing);
                    playing = null;
                }
            }
        });
    }

    /** For tests: how loud the track playing is meant to be (-1 if none). */
    public static float volume() {
        return playing == null ? -1 : playing.target;
    }

    /** For tests: how far in (seconds) the last track was started. */
    public static double lastStartAt = -1;

    /** The broadcast's sound: played from {@link #startAt} seconds in (SoundEngineMixin skips the stream ahead). */
    public static final class Broadcast extends AbstractTickableSoundInstance {
        float target;
        public final double startAt;

        Broadcast(SoundEvent e, float target, double startAt) {
            super(e, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.target = target;
            this.startAt = startAt;
            this.volume = 0.01f;
            this.looping = false;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            float step = 0.02f;
            volume += Math.max(-step, Math.min(step, target - volume));
            if (target <= 0 && volume <= 0.02f) stop();
        }
    }
}
