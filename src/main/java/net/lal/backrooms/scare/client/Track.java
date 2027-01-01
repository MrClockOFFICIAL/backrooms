package net.lal.backrooms.scare.client;

import java.util.Arrays;

/** One number over the time of a jumpscare: its value at set moments (ms), and how it gets from each to the next. */
public final class Track {
    private static final int EVEN = 0, IN = 1, OUT = 2, SOFT = 3, CUT = 4;
    private float[] at = {0}, value;
    private int[] how = {CUT};

    private Track(float v) { value = new float[]{v}; }

    public static Track from(float v) { return new Track(v); }

    private Track add(float ms, float v, int h) {
        int n = at.length;
        if (ms < at[n - 1]) throw new IllegalArgumentException("back in time: " + ms);
        at = Arrays.copyOf(at, n + 1); value = Arrays.copyOf(value, n + 1); how = Arrays.copyOf(how, n + 1);
        at[n] = ms; value[n] = v; how[n] = h;
        return this;
    }

    /** Stays as it is until then. */
    public Track hold(float ms) { return add(ms, value[value.length - 1], EVEN); }
    public Track even(float ms, float v) { return add(ms, v, EVEN); }
    /** Slow, then fast. */
    public Track in(float ms, float v) { return add(ms, v, IN); }
    /** Fast, then slow. */
    public Track out(float ms, float v) { return add(ms, v, OUT); }
    public Track soft(float ms, float v) { return add(ms, v, SOFT); }
    /** All at once, at that moment. */
    public Track cut(float ms, float v) { return add(ms, v, CUT); }

    public float get(float ms) {
        int i = at.length - 1;
        while (i > 0 && at[i] > ms) i--;
        if (i == at.length - 1) return value[i];
        float t = (ms - at[i]) / (at[i + 1] - at[i]), k = switch (how[i + 1]) {
            case EVEN -> t;
            case IN -> t * t * t;
            case OUT -> 1 - (1 - t) * (1 - t) * (1 - t);
            case SOFT -> t * t * (3 - 2 * t);
            default -> 0;
        };
        return value[i] + (value[i + 1] - value[i]) * k;
    }

    @Override
    public boolean equals(Object o) { return o instanceof Track t && Arrays.equals(at, t.at) && Arrays.equals(value, t.value) && Arrays.equals(how, t.how); }

    @Override
    public int hashCode() { return Arrays.hashCode(at) * 31 + Arrays.hashCode(value); }
}
