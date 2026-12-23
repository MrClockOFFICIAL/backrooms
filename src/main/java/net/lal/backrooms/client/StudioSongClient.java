package net.lal.backrooms.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.studio.StudioNet;

/** The Studio's loudspeakers playing the song: from where it has got to, as loud as the server says. */
public final class StudioSongClient {
    private StudioSongClient() {}

    private static IntercomClient.Broadcast song;
    private static int serial = -1, quiet;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(StudioNet.Song.TYPE, (p, ctx) -> {
            quiet = 0;
            if (p.serial() < 0) { if (song != null) song.target = 0; return; }
            if (p.serial() != serial || song == null) {
                if (song != null) song.target = 0;
                serial = p.serial();
                song = new IntercomClient.Broadcast(LevelSounds.STUDIO_AIRCON, p.volume() / 1000f, p.elapsed() / 20.0);
                ctx.client().getSoundManager().play(song);
            }
            song.target = p.volume() / 1000f;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (song == null || mc.isPaused()) return;
            if (++quiet > 30 || mc.level == null) song.target = 0;
            if (song.target == 0 && (song.isStopped() || quiet > 100)) { mc.getSoundManager().stop(song); song = null; }
        });
    }

    /** How loud it is meant to be; -1 when it isn't on. */
    public static float volume() { return song == null ? -1 : song.target; }

    public static boolean playing() { return song != null && song.target > 0; }
}
