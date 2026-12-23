package net.lal.backrooms.rdd.client;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.sound.sampled.AudioFormat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.lal.backrooms.cassette.TapeNet;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.mind.client.PerceptionClient;
import net.lal.backrooms.rdd.Cameras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * The radio, on: hiss, made here (no sound file), louder the nearer she is (if she's about, it's a fair warning; it's not always
 * her). What comes through, sent by the server: a carrier tone; numbers, read out in pips (they're coordinates, and they mean
 * something); and the PA, very far off.
 */
public final class RadioClient {
    private RadioClient() {}

    static RadioSound playing;
    /** 0..1: how bad the static is now (she's near, or something's interfering). */
    static volatile float intensity;
    static volatile int carrierFor;
    /** Pips to come: each a length in samples, positive for a tone, negative for a gap. */
    static final ConcurrentLinkedQueue<Integer> PIPS = new ConcurrentLinkedQueue<>();
    /** Test hooks. */
    public static int carriers, numbersHeard, echoes;
    public static float lastIntensity;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(RadioClient::tick);
    }

    public static boolean on() {
        return playing != null && !playing.isStopped();
    }

    static void tick(Minecraft mc) {
        boolean want = mc.player != null && mc.level != null && Cameras.radioOn(mc.player);
        if (!want) {
            if (playing != null) { playing.end(); playing = null; }
            return;
        }
        if (playing == null || playing.isStopped()) {
            playing = new RadioSound();
            mc.getSoundManager().play(playing);
        }
        // her, near: the nearer the worse
        float near = 0;
        for (MomoEntity m : mc.level.getEntitiesOfClass(MomoEntity.class, mc.player.getBoundingBox().inflate(32)))
            near = Math.max(near, 1 - (float) (m.distanceTo(mc.player) / 32));
        if (near > 0 && (mc.player.getMainHandItem().is(net.lal.backrooms.momo.gift.GiftItems.HAIR) || mc.player.getOffhandItem().is(net.lal.backrooms.momo.gift.GiftItems.HAIR))) near = Math.min(1, near * 1.25f + 0.05f);      // some of her, in your hand
        float goal = Math.max(near, PerceptionClient.staticNow() ? 0.9f : 0);
        intensity += (goal - intensity) * 0.1f;
        // near her, under the static, now and then her breathing comes through; once in a while one of her copies
        if (near > 0.15f && !net.lal.backrooms.momo.config.MomoConfig.classicSoundsForced() && mc.player.getRandom().nextInt(600) == 0) {
            var r = mc.player.getRandom();
            String[] copies = {"mimic_chime", "mimic_door", "mimic_switch", "mimic_hm", "mimic_cough", "mimic_squeak"};
            var ev = net.lal.backrooms.momo.sound.MomoSounds.get(r.nextInt(5) == 0 ? copies[r.nextInt(copies.length)] : "radio_breath");
            if (ev != null) mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(ev), 1f, 0.35f + 0.5f * near));
        }
        lastIntensity = intensity;
        if (carrierFor > 0) carrierFor--;
    }

    /** Something from the server, for the radio. */
    public static void receive(int kind, String numbers) {
        Minecraft mc = Minecraft.getInstance();
        switch (kind) {
            case 0 -> { carrierFor = 60 + (int) (Math.random() * 60); carriers++; }
            case 1 -> {
                int rate = RadioSound.RATE;
                for (char ch : numbers.toCharArray()) {
                    if (ch == '-') { PIPS.add(rate / 8); PIPS.add(-rate / 4); continue; }     // a long one: minus
                    if (!Character.isDigit(ch)) { PIPS.add(-rate); continue; }               // between numbers: a pause
                    int n = ch == '0' ? 10 : ch - '0';
                    for (int i = 0; i < n; i++) { PIPS.add(rate / 14); PIPS.add(-rate / 10); }
                    PIPS.add(-rate * 6 / 10);
                }
                numbersHeard++;
                if (mc.player != null) mc.player.sendOverlayMessage(Component.translatable("item.backrooms.radio.numbers"));
            }
            default -> {
                // the PA, far off, through the static
                SoundEvent ev = SoundEvent.createVariableRangeEvent(Identifier.parse("backrooms:block.backrooms.intercom.chime"));
                mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(ev), 0.55f, 0.25f));
                carrierFor = 30;
                echoes++;
            }
        }
    }

    /** Test hook: the radio's sound at this intensity (RMS of this many samples, made fresh), as it would be played. */
    public static float testRms(float atIntensity, int frames) {
        float was = intensity;
        intensity = atIntensity;
        ByteBuffer b = new Stream().read(frames * 2);
        intensity = was;
        double sum = 0;
        int n = b.remaining() / 2;
        for (int i = 0; i < n; i++) { double v = b.getShort() / 32768.0; sum += v * v; }
        return (float) Math.sqrt(sum / Math.max(1, n));
    }

    /** Test hook: pips still to play. */
    public static int pipsQueued() {
        return PIPS.size();
    }

    public static void clear() {
        PIPS.clear();
        carrierFor = 0;
        intensity = 0;
    }

    static final class RadioSound extends AbstractTickableSoundInstance implements FabricSoundInstance {
        static final int RATE = 22050;

        RadioSound() {
            super(TapeNet.TAPE, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            looping = false;
            delay = 0;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.8f;
        }

        void end() {
            stop();
        }

        @Override
        public void tick() {}

        @Override
        public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeatInstantly) {
            return CompletableFuture.completedFuture(new Stream());
        }
    }

    /** The radio's sound, made as it plays. */
    static final class Stream implements AudioStream {
        final AudioFormat format = new AudioFormat(RadioSound.RATE, 16, 1, true, false);
        final java.util.Random r = new java.util.Random();
        long frame;
        int pip;
        boolean tone;
        float lp, hp, prev, crackle;

        @Override
        public AudioFormat getFormat() {
            return format;
        }

        @Override
        public ByteBuffer read(int size) {
            int frames = Math.max(1, size / 2);
            ByteBuffer out = org.lwjgl.BufferUtils.createByteBuffer(frames * 2).order(ByteOrder.LITTLE_ENDIAN);
            float in = intensity;
            boolean carrier = carrierFor > 0, silent = PerceptionClient.silence() > 0;
            for (int i = 0; i < frames; i++, frame++) {
                double t = frame / (double) RadioSound.RATE;
                // hiss, band-limited like a cheap speaker, with a slow swell
                float n = r.nextFloat() * 2 - 1;
                lp += (n - lp) * 0.35f;
                hp = 0.97f * (hp + lp - prev);
                prev = lp;
                float swell = 0.75f + 0.25f * (float) Math.sin(t * 2 * Math.PI * 0.21);
                float x = hp * (0.11f + 0.5f * in) * swell;
                if (crackle <= 0 && r.nextInt(in > 0.3f ? 1500 : 12000) == 0) crackle = 0.5f + r.nextFloat() * 0.4f;
                if (crackle > 0) { x += (r.nextFloat() * 2 - 1) * crackle; crackle *= 0.8f; if (crackle < 0.01f) crackle = 0; }
                if (carrier) x = x * 0.3f + 0.22f * (float) Math.sin(t * 2 * Math.PI * 1000);
                // the numbers: pips
                if (pip == 0) {
                    Integer next = PIPS.poll();
                    if (next != null) { tone = next > 0; pip = Math.abs(next); }
                }
                if (pip > 0) {
                    pip--;
                    if (tone) x = x * 0.4f + 0.3f * (float) Math.sin(t * 2 * Math.PI * 880);
                }
                if (silent) x = 0;
                out.putShort((short) Math.max(-32768, Math.min(32767, (int) (x * 32767))));
            }
            out.flip();
            return out;
        }

        @Override
        public void close() {}
    }
}
