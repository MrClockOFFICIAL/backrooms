package net.lal.backrooms.fun.client;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.EXTEfx;

import net.lal.backrooms.BackroomsMod;

/** Sound with its top end gone: under the balls nearly all of it, in the smoke more the longer you breathe it. A low-pass filter on every source, where the sound card's driver has one. */
public final class FunDull {
    private FunDull() {}

    /** How dull it is now, 0 (not at all) to 1. */
    public static volatile float now;
    /** At least this dull, whatever's going on: the panel's soundboard, with a wall between. */
    public static volatile float asked;
    /** Test hook: how many times a sound has been given the filter. */
    public static volatile int used;
    private static int filter;
    private static float set = -1;
    private static boolean broken, any;

    /** Called on the sound thread for a source that is starting or being turned up or down. */
    public static void on(int source) {
        float d = now;
        if (broken || d <= 0 && !any) return;
        try {
            if (d > 0) {
                if (filter == 0) {
                    filter = EXTEfx.alGenFilters();
                    EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
                }
                if (Math.abs(set - d) > .01f) {
                    EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, 1 - .35f * d);
                    EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, (float) Math.pow(.02, d));
                    set = d;
                }
                any = true;
                used++;
            }
            AL11.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, d > 0 ? filter : EXTEfx.AL_FILTER_NULL);
            if (AL10.alGetError() != AL10.AL_NO_ERROR) throw new IllegalStateException("the driver refused the filter");
        } catch (Throwable t) {
            broken = true;
            BackroomsMod.LOGGER.info("No low-pass filter for sounds here, so nothing will be muffled: {}", t.toString());
        }
    }

    /** The sound engine started again: its old filter is gone with it. */
    public static void forget() { filter = 0; set = -1; any = broken = false; }
}
