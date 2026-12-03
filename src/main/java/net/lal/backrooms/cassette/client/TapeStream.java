package net.lal.backrooms.cassette.client;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;

/**
 * A tape, played: the audio decoded (Ogg Vorbis with the game's own decoder, MP3, or WAV), then put through what a cassette does
 * to it (hiss, a little flutter, the top end rolled off, now and then a crackle) and, on the PA, what old building wiring does to it
 * as well (squeezed into a narrow band, clipped, and much more static). A tape with nothing playable on it is only hiss.
 */
public class TapeStream implements AudioStream {
    /** Where it's heard: 0 your own headphones, 1 someone else's (mono, from them), 2 the PA. */
    final int mode;
    final boolean heavy;
    final Pcm src;
    final int channels;
    final AudioFormat format;
    long skip;
    boolean done;
    long frame;
    final java.util.Random rng = new java.util.Random();
    // filters (per output channel)
    final Biquad[] lowpass, highpass;
    float crackle, dropout;
    /** Test hook: samples sent to the sound card. */
    public static volatile long samples;

    /** Decoded audio, as frames of floats in -1..1. */
    interface Pcm {
        int channels();

        float rate();

        /** Fills up to max frames (interleaved); returns how many, or -1 at the end. */
        int read(float[] buf, int max) throws IOException;

        void close() throws IOException;
    }

    /**
     * @param in the file (or null: hiss only)
     * @param ext ogg, mp3 or wav
     * @param offsetTicks how far into the tape to start
     * @param seconds how long a hiss-only tape runs (0: until stopped)
     * @param heavy an old tape: more static and dropouts
     */
    public TapeStream(InputStream in, String ext, int mode, int offsetTicks, int seconds, boolean heavy) throws IOException {
        this.mode = mode;
        this.heavy = heavy;
        Pcm p = null;
        if (in != null) {
            try {
                // what the file really is, whatever it was called
                in = in.markSupported() ? in : new BufferedInputStream(in);
                in.mark(16);
                byte[] head = in.readNBytes(4);
                in.reset();
                ext = net.lal.backrooms.cassette.CassetteLibrary.sniff(head, ext);
                p = switch (ext) {
                    case "ogg" -> new Ogg(in);
                    case "mp3" -> new Mp3(in);
                    default -> new Wav(in);
                };
            } catch (Throwable e) {
                // (a file the decoder can't read plays as hiss; say so, or it just looks like a tape with nothing on it)
                net.lal.backrooms.BackroomsMod.LOGGER.warn("A cassette's audio couldn't be decoded, so it plays as hiss: {}", e.toString());
                p = null;
            }
        }
        src = p != null ? p : new Hiss(seconds);
        channels = mode == 1 ? 1 : Math.min(2, src.channels());
        format = new AudioFormat(src.rate(), 16, channels, true, false);
        skip = (long) (offsetTicks / 20.0 * src.rate());
        float rate = src.rate();
        lowpass = new Biquad[channels];
        highpass = new Biquad[channels];
        for (int c = 0; c < channels; c++) {
            lowpass[c] = Biquad.lowpass(rate, mode == 2 ? 3400 : heavy ? 6000 : 9500, 0.7);
            highpass[c] = Biquad.highpass(rate, mode == 2 ? 320 : heavy ? 120 : 45, 0.7);
        }
    }

    /**
     * Test hook: decodes a whole file the way a tape does, and says how many seconds of it came out. Unlike the constructor, a file the
     * decoder rejects throws here instead of quietly turning into hiss.
     */
    public static double decodeAll(InputStream in, String ext) throws Exception {
        in = in.markSupported() ? in : new BufferedInputStream(in);
        in.mark(16);
        byte[] head = in.readNBytes(4);
        in.reset();
        ext = net.lal.backrooms.cassette.CassetteLibrary.sniff(head, ext);
        Pcm p = switch (ext) {
            case "ogg" -> new Ogg(in);
            case "mp3" -> new Mp3(in);
            default -> new Wav(in);
        };
        try {
            float[] buf = new float[4096 * p.channels()];
            long frames = 0;
            int n;
            while ((n = p.read(buf, 4096)) > 0) frames += n;
            return frames / (double) p.rate();
        } finally {
            p.close();
        }
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    /** Reads the next stretch; a file that won't decode any further just ends the tape (it never takes the game down with it). */
    @Override
    public ByteBuffer read(int size) throws IOException {
        try {
            return readSafely(size);
        } catch (Throwable e) {
            if (!done) net.lal.backrooms.BackroomsMod.LOGGER.warn("A cassette stopped playing: {}", e.toString());
            done = true;
            ByteBuffer out = org.lwjgl.BufferUtils.createByteBuffer(0);
            return out;
        }
    }

    ByteBuffer readSafely(int size) throws IOException {
        int frames = Math.max(1, size / (2 * channels));
        ByteBuffer out = org.lwjgl.BufferUtils.createByteBuffer(frames * 2 * channels).order(ByteOrder.LITTLE_ENDIAN);
        if (done) {
            out.flip();
            return out;
        }
        int sc = src.channels();
        float[] buf = new float[frames * sc];
        // skip to where the tape is now (late in: someone else's Walkman, or the PA mid-song)
        while (skip > 0) {
            int n = src.read(buf, (int) Math.min(frames, skip));
            if (n < 0) { done = true; out.flip(); return out; }
            skip -= n;
        }
        int n = src.read(buf, frames);
        if (n <= 0) {
            done = true;
            out.flip();
            return out;
        }
        float hiss = mode == 2 ? 0.05f : 0.012f;
        if (heavy) hiss += 0.035f;
        if (src instanceof Hiss) hiss = 0;
        float rate = src.rate();
        // interference (her): the signal ducks under a burst of static and crackle, on tapes and on the PA alike
        boolean glitch = net.lal.backrooms.momo.mind.client.PerceptionClient.staticNow();
        if (glitch) hiss += mode == 2 ? 0.3f : 0.22f;
        for (int i = 0; i < n; i++) {
            frame++;
            double t = frame / (double) rate;
            float flutter = 1 + 0.015f * (float) Math.sin(t * 2 * Math.PI * 0.6) + 0.006f * (float) Math.sin(t * 2 * Math.PI * 7.3);
            // now and then a crackle, and on old tapes a moment where the signal sags
            if (crackle <= 0 && rng.nextInt(mode == 2 ? 5000 : heavy ? 9000 : 40000) == 0) crackle = 0.4f + rng.nextFloat() * 0.5f;
            if (heavy && dropout <= 0 && rng.nextInt(400000) == 0) dropout = rate * (0.15f + rng.nextFloat() * 0.4f);
            if (glitch && crackle <= 0 && rng.nextInt(1200) == 0) crackle = 0.6f + rng.nextFloat() * 0.4f;
            float gain = flutter * (dropout > 0 ? 0.35f : 1f) * (glitch ? 0.3f : 1f);
            if (dropout > 0) dropout--;
            float mono = 0;
            if (channels == 1) for (int c = 0; c < sc; c++) mono += buf[i * sc + c] / sc;
            for (int c = 0; c < channels; c++) {
                float x = channels == 1 ? mono : buf[i * sc + Math.min(c, sc - 1)];
                x = highpass[c].step(lowpass[c].step(x * gain));
                if (mode == 2) x = (float) Math.tanh(x * 1.8) * 0.7f;                // the PA's amplifier, overdriven
                x += (rng.nextFloat() * 2 - 1) * hiss;
                if (crackle > 0) x += (rng.nextFloat() * 2 - 1) * crackle;
                int v = Math.max(-32768, Math.min(32767, (int) (x * 32767)));
                out.putShort((short) v);
            }
            if (crackle > 0) crackle *= 0.7f;
            if (crackle < 0.01f) crackle = 0;
        }
        samples += n;
        out.flip();
        return out;
    }

    @Override
    public void close() throws IOException {
        src.close();
    }

    // ---------------------------------------------------------------- decoders

    static final class Ogg implements Pcm {
        final JOrbisAudioStream s;
        final FloatArrayList pending = new FloatArrayList();
        int pos;

        Ogg(InputStream in) throws IOException {
            s = new JOrbisAudioStream(in);
        }

        public int channels() { return s.getFormat().getChannels(); }

        public float rate() { return s.getFormat().getSampleRate(); }

        public int read(float[] buf, int max) throws IOException {
            int ch = channels(), want = max * ch, got = 0;
            while (got < want) {
                if (pos >= pending.size()) {
                    pending.clear();
                    pos = 0;
                    if (!s.readChunk(pending::add) && pending.isEmpty()) break;
                    if (pending.isEmpty()) continue;
                }
                int k = Math.min(want - got, pending.size() - pos);
                for (int i = 0; i < k; i++) buf[got + i] = pending.getFloat(pos + i);
                pos += k;
                got += k;
            }
            return got == 0 ? -1 : got / ch;
        }

        public void close() throws IOException { s.close(); }
    }

    static final class Wav implements Pcm {
        final AudioInputStream s;
        final AudioFormat f;
        final byte[] bytes = new byte[8192];

        Wav(InputStream in) throws Exception {
            AudioInputStream raw = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
            AudioFormat r = raw.getFormat();
            f = new AudioFormat(r.getSampleRate(), 16, r.getChannels(), true, false);
            s = AudioSystem.getAudioInputStream(f, raw);
        }

        public int channels() { return f.getChannels(); }

        public float rate() { return f.getSampleRate(); }

        public int read(float[] buf, int max) throws IOException {
            int ch = channels();
            int want = Math.min(max * ch * 2, bytes.length - bytes.length % (ch * 2));
            int n = s.readNBytes(bytes, 0, want);
            if (n <= 0) return -1;
            int samples = n / 2;
            for (int i = 0; i < samples; i++) buf[i] = (short) ((bytes[2 * i] & 0xFF) | (bytes[2 * i + 1] << 8)) / 32768f;
            return samples / ch;
        }

        public void close() throws IOException { s.close(); }
    }

    static final class Mp3 implements Pcm {
        final javazoom.jl.decoder.Bitstream bs;
        final javazoom.jl.decoder.Decoder dec = new javazoom.jl.decoder.Decoder();
        short[] pending = new short[0];
        int pendLen, pos, ch = 2;
        float rate = 44100;

        Mp3(InputStream in) throws Exception {
            bs = new javazoom.jl.decoder.Bitstream(new BufferedInputStream(in));
            if (!next()) throw new IOException("no mp3 frames");
        }

        boolean next() throws IOException {
            try {
                javazoom.jl.decoder.Header h = bs.readFrame();
                if (h == null) return false;
                javazoom.jl.decoder.SampleBuffer sb = (javazoom.jl.decoder.SampleBuffer) dec.decodeFrame(h, bs);
                ch = sb.getChannelCount();
                rate = sb.getSampleFrequency();
                pending = sb.getBuffer();
                pendLen = sb.getBufferLength();
                pos = 0;
                bs.closeFrame();
                return true;
            } catch (javazoom.jl.decoder.JavaLayerException e) {
                throw new IOException(e);
            }
        }

        public int channels() { return ch; }

        public float rate() { return rate; }

        public int read(float[] buf, int max) throws IOException {
            int want = max * ch, got = 0;
            while (got < want) {
                if (pos >= pendLen && !next()) break;
                int k = Math.min(want - got, pendLen - pos);
                for (int i = 0; i < k; i++) buf[got + i] = pending[pos + i] / 32768f;
                pos += k;
                got += k;
            }
            return got == 0 ? -1 : got / ch;
        }

        public void close() throws IOException {
            try { bs.close(); } catch (javazoom.jl.decoder.BitstreamException e) { throw new IOException(e); }
        }
    }

    /** Nothing on the tape: hiss, a faint hum of the motor, the odd thump. */
    static final class Hiss implements Pcm {
        final long frames;
        long at;
        final java.util.Random r = new java.util.Random();

        Hiss(int seconds) {
            frames = seconds > 0 ? (long) seconds * 22050 : Long.MAX_VALUE;
        }

        public int channels() { return 1; }

        public float rate() { return 22050; }

        public int read(float[] buf, int max) {
            if (at >= frames) return -1;
            int n = (int) Math.min(max, frames - at);
            for (int i = 0; i < n; i++, at++)
                buf[i] = (r.nextFloat() * 2 - 1) * 0.09f + 0.02f * (float) Math.sin(at / 22050.0 * 2 * Math.PI * 50);
            return n;
        }

        public void close() {}
    }

    /** A second-order filter (RBJ cookbook). */
    static final class Biquad {
        final double b0, b1, b2, a1, a2;
        double x1, x2, y1, y2;

        Biquad(double b0, double b1, double b2, double a0, double a1, double a2) {
            this.b0 = b0 / a0;
            this.b1 = b1 / a0;
            this.b2 = b2 / a0;
            this.a1 = a1 / a0;
            this.a2 = a2 / a0;
        }

        static Biquad lowpass(double rate, double f, double q) {
            double w = 2 * Math.PI * Math.min(f, rate * 0.45) / rate, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad((1 - c) / 2, 1 - c, (1 - c) / 2, 1 + al, -2 * c, 1 - al);
        }

        static Biquad highpass(double rate, double f, double q) {
            double w = 2 * Math.PI * f / rate, c = Math.cos(w), al = Math.sin(w) / (2 * q);
            return new Biquad((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + al, -2 * c, 1 - al);
        }

        float step(float x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1;
            x1 = x;
            y2 = y1;
            y1 = y;
            return (float) y;
        }
    }
}
