package net.lal.backrooms.dreamworld.client;

import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.dreamworld.DreamConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * The Dreamworld's music: the author's two songs, turn about, soft and the same everywhere, with some minutes of only the breeze
 * between them [ANSWER 31 Dec: soft background music, now and then]. Leave and the song fades away; the Music slider rules it.
 */
public final class DreamMusic {
    private DreamMusic() {}

    /** One song, easing in and out. */
    private static final class Song extends AbstractTickableSoundInstance {
        private static final float SOFT = .5f;
        private boolean leaving;
        private int age;

        Song(SoundEvent e) {
            super(e, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            volume = .01f;
            relative = true;
            attenuation = Attenuation.NONE;
        }

        @Override
        public void tick() {
            float to = leaving ? 0 : SOFT * net.lal.backrooms.stilllife.client.StillLifeClient.dull();
            volume += Math.clamp(to - volume, -.006f, .005f);
            if (leaving && volume <= .006f) stop();
        }
    }

    private static Song song;
    /** Ticks till the next one; under 0: not been here yet. */
    private static int wait = -1;
    private static int next = -1, played;

    /** How many songs have begun, and whether one is sounding (tests). */
    public static int played() { return played; }
    public static boolean playing(Minecraft mc) { return song != null && !song.leaving && mc.getSoundManager().isActive(song); }
    /** The next one begins now (tests). */
    public static void soon() { wait = 1; }

    public static void reset() {
        song = null;
        wait = -1;
    }

    public static void tick(Minecraft mc, boolean here) {
        DreamConfig cfg = DreamConfig.get();
        if (!here || !cfg.music) {
            if (song != null) {                                              // it fades behind you, and the quiet starts over
                song.leaving = true;
                song = null;
                wait = gap(mc, cfg);
            }
            return;
        }
        if (song != null) {
            if (song.age++ > 40 && !mc.getSoundManager().isActive(song)) {
                song = null;
                wait = gap(mc, cfg);
            }
            return;
        }
        if (wait < 0) wait = 600 + mc.level.getRandom().nextInt(1200);       // first time in: half a minute to a minute and a half of breeze [DEFAULT]
        if (--wait > 0) return;
        if (next < 0) next = mc.level.getRandom().nextInt(2);
        song = new Song(LevelSounds.DREAM_SONGS[next]);
        next = 1 - next;
        played++;
        mc.getSoundManager().play(song);
    }

    private static int gap(Minecraft mc, DreamConfig cfg) {
        double a = Math.clamp(cfg.musicMinMinutes, 0.1, 600), b = Math.max(a, Math.min(600, cfg.musicMaxMinutes));
        return (int) ((a + (b - a) * mc.level.getRandom().nextDouble()) * 1200);
    }
}
