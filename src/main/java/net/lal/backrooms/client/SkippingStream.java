package net.lal.backrooms.client;

import java.io.IOException;
import java.nio.ByteBuffer;

import javax.sound.sampled.AudioFormat;

import net.minecraft.client.sounds.AudioStream;

/** An audio stream started partway in: the first so many seconds are decoded and thrown away. */
public final class SkippingStream implements AudioStream {
    private final AudioStream in;
    private long skip;

    public SkippingStream(AudioStream in, double seconds) {
        this.in = in;
        AudioFormat f = in.getFormat();
        int frame = f.getChannels() * Math.max(1, f.getSampleSizeInBits() / 8);
        this.skip = (long) (seconds * f.getSampleRate()) * frame;
    }

    @Override
    public AudioFormat getFormat() {
        return in.getFormat();
    }

    @Override
    public ByteBuffer read(int size) throws IOException {
        while (skip > 0) {
            ByteBuffer b = in.read(Math.max(size, 65536));
            if (b == null || !b.hasRemaining()) return b;
            if (b.remaining() <= skip) {
                skip -= b.remaining();
                continue;
            }
            b.position(b.position() + (int) skip);
            skip = 0;
            return b;
        }
        return in.read(size);
    }

    @Override
    public void close() throws IOException {
        in.close();
    }
}
