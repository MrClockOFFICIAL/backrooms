package net.lal.backrooms.shop.client;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.client.LevelAmbience;
import net.lal.backrooms.client.Renderers;
import net.lal.backrooms.shop.EndBlocks;
import net.lal.backrooms.shop.EndNet;
import net.lal.backrooms.shop.EndProps;
import net.lal.backrooms.shop.EndShops;
import net.lal.backrooms.shop.EndSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** The shop on your own screen and in your own ears: what the server last said about it, its music, its announcements. */
public final class EndClient {
    private EndClient() {}

    private static final Map<Long, EndNet.State> SHOPS = new HashMap<>();
    private static final Map<Long, Long> HEARD = new HashMap<>();
    private static LevelAmbience.Loop room, air, hum, sign, hold;
    private static SoundInstance music;
    private static int musicT = 200, boardT = 1500, letterT = 1300, cameraT = 500, sayT, sayLine = -1, look, lastTune = -1;
    private static boolean inside, stock, off;
    /** Test hooks: the last announcement heard, and how many pieces of music have been started. */
    public static volatile int lastSaid = -1, tunes;

    public static void init() {
        Renderers.blockEntity(EndBlocks.DRAWN, EndRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(EndNet.State.TYPE, (s, ctx) -> {
            SHOPS.put(key(s.tx(), s.tz()), s);
            HEARD.put(key(s.tx(), s.tz()), ctx.client().level == null ? 0 : ctx.client().level.getGameTime());
        });
        ClientPlayNetworking.registerGlobalReceiver(EndNet.Say.TYPE, (s, ctx) -> { sayLine = s.line(); sayT = 46; sound(ctx.client(), EndSounds.CHIME, .5f); });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { SHOPS.clear(); HEARD.clear(); });
    }

    private static long key(int tx, int tz) { return (long) tx << 32 | tz & 0xFFFFFFFFL; }

    /** What's known of the shop in the section a place is in. */
    public static EndNet.State state(BlockPos at) { return SHOPS.get(key(Math.floorDiv(at.getX(), BackroomsGenerator.TILE), Math.floorDiv(at.getZ(), BackroomsGenerator.TILE))); }

    public static int left(BlockPos at) {
        EndNet.State s = state(at);
        return s == null ? -1 : s.left();
    }

    private static boolean ours(BlockState s) {
        return s.is(EndBlocks.CARPET) || s.is(EndBlocks.CARPET_WORN) || s.is(EndBlocks.CARPET_KIDS) || s.is(EndBlocks.CARPET_BACK) || s.is(EndBlocks.CARPET_TRIM) || s.is(EndBlocks.CARPET_SLANT) || s.is(EndBlocks.CONCRETE);
    }

    /** In the shop now (or its stockroom). */
    public static boolean inside() { return inside; }

    public static String on() {
        return (room != null && room.target > 0 ? "room " : "") + (air != null && air.target > 0 ? "air " : "") + (hum != null && hum.target > 0 ? "hum " : "") + (sign != null && sign.target > 0 ? "sign " : "") + (hold != null && hold.target > 0 ? "hold " : "") + (music != null ? "music" : "");
    }

    public static void reset() { room = air = hum = sign = hold = null; music = null; inside = false; }

    public static void tick(Minecraft mc) {
        if (--look <= 0) { look = 10; space(mc); }
        boolean shut = false, going = false;
        EndNet.State st = inside ? state(mc.player.blockPosition()) : null;
        if (st != null) { shut = st.phase() == EndShops.CLOSED; going = st.phase() != EndShops.OPEN; }
        room = LevelAmbience.keep(mc, room, EndSounds.ROOM, inside, shut ? .3f : .5f);
        air = LevelAmbience.keep(mc, air, EndSounds.AIR, inside && !shut, stock ? .15f : .4f);
        hum = LevelAmbience.keep(mc, hum, EndSounds.HUM, inside && !shut, .35f);
        float glow = 0;
        if (shut) glow = (float) Math.clamp(1 - mc.player.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(BlockPos.of(st.end()))) / 34, 0, 1);
        sign = LevelAmbience.keep(mc, sign, EndSounds.SIGN, glow > .02f, glow * .6f);
        hold = LevelAmbience.keep(mc, hold, EndSounds.HOLD, off, .45f);
        if (sayLine >= 0 && --sayT <= 0) say(mc);
        if (!inside || going) { if (music != null) { mc.getSoundManager().stop(music); music = null; } musicT = 200; }
        else if (music != null) { if (!mc.getSoundManager().isActive(music)) { music = null; musicT = 160 + mc.player.getRandom().nextInt(400); } }
        else if (--musicT <= 0) {
            int k;
            do k = mc.player.getRandom().nextInt(EndSounds.MUSIC.length); while (k == lastTune);
            lastTune = k;
            tunes++;
            music = new SimpleSoundInstance(EndSounds.MUSIC[k].location(), SoundSource.RECORDS, .16f, 1, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
            mc.getSoundManager().play(music);
        }
        if (!inside) return;
        RandomSource r = mc.player.getRandom();
        if (--boardT <= 0) { boardT = 2400 + r.nextInt(5000); far(mc, EndSounds.BOARD, r, 24, 44, .8f); }
        if (!shut && --cameraT <= 0) { cameraT = 300 + r.nextInt(900); far(mc, EndSounds.CAMERA, r, 4, 9, .25f); }
        if (shut && --letterT <= 0) { letterT = 1200 + r.nextInt(3600); far(mc, EndSounds.LETTER, r, 14, 34, .8f); }
    }

    private static void say(Minecraft mc) {
        int k = sayLine;
        sayLine = -1;
        lastSaid = k;
        if (k >= EndShops.LINES.size()) return;
        sound(mc, EndSounds.MIC, .5f);
        var id = EndSounds.say(k);
        if (mc.getSoundManager().getSoundEvent(id) != null)
            mc.getSoundManager().play(new SimpleSoundInstance(id, SoundSource.RECORDS, .7f, 1, SoundInstance.createUnseededRandom(), false, 6, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        mc.gui.hud.setOverlayMessage(Component.literal("[" + EndShops.LINES.get(k) + "]"), false);                 // [ANSWER 24 Dec] the words, until the author's recordings are here
    }

    private static void sound(Minecraft mc, SoundEvent e, float v) {
        mc.getSoundManager().play(new SimpleSoundInstance(e.location(), SoundSource.RECORDS, v, 1, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    private static void far(Minecraft mc, SoundEvent e, RandomSource r, int from, int to, float v) {
        double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from);
        var p = mc.player;
        mc.getSoundManager().play(new SimpleSoundInstance(e, SoundSource.AMBIENT, v * 2, .97f + r.nextFloat() * .06f, RandomSource.create(r.nextLong()), p.getX() + Math.cos(a) * d, p.getY() + 1, p.getZ() + Math.sin(a) * d));
    }

    private static void space(Minecraft mc) {
        inside = stock = off = false;
        if (mc.player == null || mc.level == null || !net.lal.backrooms.Strata.isLevel0Dim(mc.level)) return;
        BlockPos at = mc.player.blockPosition();
        for (int dy = 0; dy >= -4 && !inside; dy--) { BlockState s = mc.level.getBlockState(at.offset(0, dy, 0)); inside = ours(s); stock = s.is(EndBlocks.CONCRETE); }
        if (!inside) return;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 2, 4))) if ("phone_off".equals(EndProps.name(mc.level.getBlockState(q)))) off = true;
    }
}
