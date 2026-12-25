package net.lal.backrooms.cassette.client;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.cassette.TapeNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Tapes, heard: what the server says to play, fetched (an audio file comes from the server once, and is kept in the cassette
 * cache), decoded and played with the cassette's static through the game's own sound system (the Records volume slider).
 */
public final class TapeClient {
    private TapeClient() {}

    static final Map<String, TapeSound> PLAYING = new HashMap<>();
    /** Playbacks waiting for their file to arrive. */
    static final Map<String, TapeNet.Play> WAITING = new HashMap<>();
    static final Map<String, Long> WAIT_SINCE = new HashMap<>();
    /** Pieces of files arriving. */
    static final Map<String, byte[][]> ARRIVING = new HashMap<>();

    static Path cache() {
        return FabricLoader.getInstance().getGameDir().resolve("backrooms_cassette_cache");
    }

    static Path cached(Cassettes.Tape t) {
        return cache().resolve(t.hash() + "." + t.ext());
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(TapeNet.Play.TYPE, (p, ctx) -> play(p));
        ClientPlayNetworking.registerGlobalReceiver(TapeNet.Volume.TYPE, (v, ctx) -> {
            TapeSound s = PLAYING.get(v.key());
            if (s != null) s.target = v.volume();
            if (v.volume() <= 0) {
                WAITING.remove(v.key());
                if (s != null) PLAYING.remove(v.key());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(TapeNet.Chunk.TYPE, (c, ctx) -> chunk(c));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> {
            for (TapeSound s : PLAYING.values()) mc.getSoundManager().stop(s);
            PLAYING.clear();
            WAITING.clear();
            ARRIVING.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> PLAYING.values().removeIf(s -> s.isStopped() && s.started));
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "tape_pulse"), (g, hudDelta) -> TapeClient.pulse(g, net.minecraft.client.Minecraft.getInstance().getDeltaTracker()));
    }

    static void play(TapeNet.Play p) {
        TapeSound old = PLAYING.remove(p.key());
        if (old != null) old.target = 0;
        Cassettes.Tape t = p.tape();
        if (t.kind().equals("file") && !Files.exists(cached(t))) {
            WAITING.put(p.key(), p);
            WAIT_SINCE.put(p.key(), System.currentTimeMillis());
            if (!ARRIVING.containsKey(t.hash())) {
                ARRIVING.put(t.hash(), null);
                ClientPlayNetworking.send(new TapeNet.Request(t.hash()));
            }
            return;
        }
        start(p, 0);
    }

    static void start(TapeNet.Play p, int extraTicks) {
        Minecraft mc = Minecraft.getInstance();
        TapeSound s = new TapeSound(p, p.offset() + extraTicks);
        PLAYING.put(p.key(), s);
        mc.getSoundManager().play(s);
        if (p.mode() == TapeNet.OWN || p.mode() == TapeNet.PA)
            mc.gui.hud.setNowPlaying(net.minecraft.network.chat.Component.literal(p.tape().title() + (p.tape().artist().isEmpty() ? "" : " - " + p.tape().artist())));
    }

    static void chunk(TapeNet.Chunk c) {
        byte[][] parts = ARRIVING.get(c.hash());
        if (parts == null) {
            parts = new byte[c.total()][];
            ARRIVING.put(c.hash(), parts);
        }
        parts[c.index()] = c.data();
        for (byte[] b : parts) if (b == null) return;
        ARRIVING.remove(c.hash());
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        for (byte[] b : parts) all.writeBytes(b);
        received++;
        for (var e : Map.copyOf(WAITING).entrySet()) {
            Cassettes.Tape t = e.getValue().tape();
            if (!t.hash().equals(c.hash())) continue;
            try {
                Files.createDirectories(cache());
                Files.write(cached(t), all.toByteArray());
            } catch (java.io.IOException ex) {
                BackroomsMod.LOGGER.warn("Couldn't keep a cassette's audio: {}", ex.toString());
            }
            WAITING.remove(e.getKey());
            long waited = System.currentTimeMillis() - WAIT_SINCE.getOrDefault(e.getKey(), System.currentTimeMillis());
            start(e.getValue(), (int) (waited / 50));
        }
    }

    /** Test hooks. */
    public static int received;

    public static int playingCount() {
        return (int) PLAYING.values().stream().filter(s -> !s.isStopped()).count();
    }

    public static float volumeOf(String keyPrefix) {
        for (var e : PLAYING.entrySet()) if (e.getKey().startsWith(keyPrefix)) return e.getValue().target;
        return -1;
    }

    /** Test hook: how dark the lights last dipped (0 to 1). */
    public static float lastPulse;

    /** Her song on the PA: the lights pulse with it, a little (brightest on the beat, dipping between). */
    static void pulse(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker delta) {
        TapeSound song = null;
        for (TapeSound s : PLAYING.values())
            if (s.play.mode() == TapeNet.PA && net.lal.backrooms.momo.MomoDance.isSong(s.play.tape()) && s.started && !s.isStopped()) song = s;
        if (song == null) { lastPulse = 0; return; }
        float pt = delta.getGameTimeDeltaPartialTick(false);
        float beat = net.lal.backrooms.momo.MomoDance.beat(song.offset + song.ticks + pt);
        if (beat < 0) return;
        float dip = 1 - net.lal.backrooms.momo.MomoDance.nod(beat);         // 0 on the beat, 1 halfway between
        float amount = dip * 0.16f * Math.min(1f, song.getVolume() * 1.5f);
        lastPulse = amount;
        if (amount > 0.005f) g.fill(0, 0, g.guiWidth(), g.guiHeight(), ((int) (amount * 255)) << 24 | 0x0a0804);
    }

    /** A tape playing: through your headphones (or the PA, wherever you are), or from someone near you. */
    public static final class TapeSound extends AbstractTickableSoundInstance implements FabricSoundInstance {
        final TapeNet.Play play;
        final int offset;
        float target;
        boolean started;
        /** Ticks since it started playing here. */
        int ticks;

        TapeSound(TapeNet.Play p, int offset) {
            super(TapeNet.TAPE, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.play = p;
            this.offset = offset;
            this.target = p.volume();
            this.volume = p.mode() == TapeNet.NEARBY ? target : 0.05f;
            this.looping = false;
            this.delay = 0;
            boolean own = p.mode() != TapeNet.NEARBY;
            this.relative = own;
            this.attenuation = own ? SoundInstance.Attenuation.NONE : SoundInstance.Attenuation.LINEAR;
            follow();
        }

        void follow() {
            if (play.mode() != TapeNet.NEARBY) return;
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level == null ? null : mc.level.getEntity(play.entity());
            if (e != null) {
                x = e.getX();
                y = e.getY() + 1;
                z = e.getZ();
            }
        }

        @Override
        public void tick() {
            started = true;
            ticks++;
            follow();
            float goal = target;
            volume += Math.max(-0.03f, Math.min(0.03f, goal - volume));
            if (target <= 0 && volume <= 0.02f) stop();
        }

        @Override
        public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeatInstantly) {
            Cassettes.Tape t = play.tape();
            return CompletableFuture.supplyAsync(() -> {
                try {
                    InputStream in = null;
                    String ext = t.ext();
                    if (t.kind().equals("file")) in = new ByteArrayInputStream(Files.readAllBytes(cached(t)));
                    else if (t.kind().equals("song")) {
                        in = Minecraft.getInstance().getResourceManager().open(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "sounds/music/" + t.source() + ".ogg"));
                        ext = "ogg";
                    }
                    // the PA's songs, found on old tapes, come through heavy static; tape-only songs are already worn in their file
                    boolean heavy = t.kind().equals("song") && t.source().startsWith("intercom_");
                    return new TapeStream(in, ext, play.mode(), offset, t.kind().equals("link") ? 0 : t.seconds(), heavy);
                } catch (Exception e) {
                    BackroomsMod.LOGGER.warn("Couldn't play a cassette: {}", e.toString());
                    try {
                        return new TapeStream(null, "", play.mode(), 0, 20, false);
                    } catch (java.io.IOException ex) {
                        throw new RuntimeException(ex);
                    }
                }
            }, net.minecraft.util.Util.backgroundExecutor());
        }
    }
}
