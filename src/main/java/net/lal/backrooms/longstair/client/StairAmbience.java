package net.lal.backrooms.longstair.client;

import net.lal.backrooms.client.LevelAmbience;
import net.lal.backrooms.longstair.Climate;
import net.lal.backrooms.longstair.Doors;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.StairSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** What goes on all the time on the endless staircase: the breeze, and what it turns into further up and further down; the mist, the weather, the Starting Room, a lift on its way. And now and then something far off. */
public final class StairAmbience {
    private StairAmbience() {}

    private static LevelAmbience.Loop breeze, moan, howl, mist, hall, hot, snow, rain, lift;
    private static int pillarT = 500, chimeT = 700, iceT = 300, thunderT = 300, birdT = 60, countT;
    private static double x, z, strode;
    /** Test hook: how many things far off have been heard. */
    public static int heard;

    public static void reset() { breeze = moan = howl = mist = hall = hot = snow = rain = lift = null; }

    /** Test hook: which of them are on. */
    public static String on() {
        StringBuilder s = new StringBuilder();
        Object[] all = {breeze, "breeze ", moan, "moan ", howl, "howl ", mist, "mist ", hall, "hall ", hot, "hot ", snow, "snow ", rain, "rain ", lift, "lift "};
        for (int i = 0; i < all.length; i += 2) if (all[i] != null && ((LevelAmbience.Loop) all[i]).target > 0) s.append(all[i + 1]);
        return s.toString();
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        boolean in = LongStair.in(mc.level);
        Num n = in ? StairClient.near() : null;
        int k = in ? Doors.place(p.getX(), p.getZ()) : -1;
        boolean stairs = n != null && k < 0, room = stairs && StairClient.inRoom(), out = stairs && !room;
        float up = out && n.side() > 0 ? (float) n.depth() : 0, down = out && n.side() < 0 ? (float) n.depth() : 0, thick = out ? StairClient.mist() : 0;
        Climate.Weather w = out ? Climate.weather(n) : Climate.Weather.CLEAR;
        double c = StairClient.degrees();
        boolean riding = StairClient.riding(), torn = out && n.lap() < 0;
        float cut = torn && mc.level.getGameTime() / 3 % 7 == 3 ? 0 : 1;                                          // (past the end it drops out, and comes back)
        breeze = LevelAmbience.keep(mc, breeze, StairSounds.BREEZE, out && !riding, cut * (.55f - .3f * Math.max(up, down)) * (w == Climate.Weather.WIND ? 1.5f : 1) * (1 - .5f * thick));
        moan = LevelAmbience.keep(mc, moan, StairSounds.MOAN, out && !riding && (down > .1f || torn), cut * (torn ? .8f : .2f + .6f * down));
        howl = LevelAmbience.keep(mc, howl, StairSounds.HOWL, out && !riding && (up > .45f || w == Climate.Weather.WIND), Math.max(w == Climate.Weather.WIND ? .4f : 0, (up - .4f) * 1.2f));
        mist = LevelAmbience.keep(mc, mist, StairSounds.MIST, thick > .25f && !riding, thick * .6f);
        hall = LevelAmbience.keep(mc, hall, StairSounds.HALL, room, .6f);
        hot = LevelAmbience.keep(mc, hot, StairSounds.HOT, stairs && !riding && c > 45, (float) Math.min(.7, (c - 45) / 220));
        snow = LevelAmbience.keep(mc, snow, StairSounds.SNOW, w == Climate.Weather.ICE && !riding, .6f);
        rain = LevelAmbience.keep(mc, rain, StairSounds.RAIN, w == Climate.Weather.CLOUD && !riding, .5f);
        lift = LevelAmbience.keep(mc, lift, StairSounds.LIFT, riding, .7f);
        if (!in) return;
        if (riding && --countT <= 0) { countT = 3 + p.getRandom().nextInt(6); near(mc, StairSounds.COUNT, .5f); }
        double dx = p.getX() - x, dz = p.getZ() - z;
        x = p.getX(); z = p.getZ();
        if (!stairs) return;
        RandomSource r = p.getRandom();
        if (p.onGround() && dx * dx + dz * dz < 4 && c < -12) { strode += Math.sqrt(dx * dx + dz * dz); if (strode > 1.65) { strode = 0; if (!p.isCrouching()) near(mc, StairSounds.FROST, .35f); } }
        if (room) { if (--chimeT <= 0) { chimeT = 1200 + r.nextInt(3600); far(mc, StairSounds.FAR_CHIME, r, 30, 60, .5f); } return; }
        if (riding) return;
        if (--pillarT <= 0) { pillarT = 900 + r.nextInt(2400); far(mc, StairSounds.PILLAR, r, 24, 50, .8f); }
        if (c < -20 && --iceT <= 0) { iceT = 200 + r.nextInt(700); far(mc, StairSounds.ICE, r, 5, 28, .7f); }
        if (w == Climate.Weather.ELECTRIC && --thunderT <= 0) { thunderT = 240 + r.nextInt(500); far(mc, StairSounds.THUNDER, r, 30, 60, 1); }
        if (n.lap() == 0 && n.side() > 0 && Num.TOP.minus(n) < 120 && --birdT <= 0) { birdT = 70 + r.nextInt(200); far(mc, StairSounds.BIRD, r, 6, 20, .25f + .5f * (1 - Math.max(0, Num.TOP.minus(n)) / 120f)); }
    }

    private static void near(Minecraft mc, SoundEvent e, float v) {
        LocalPlayer p = mc.player;
        mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), e, SoundSource.AMBIENT, v, .95f + p.getRandom().nextFloat() * .1f, false);
    }

    private static void far(Minecraft mc, SoundEvent e, RandomSource r, int from, int to, float v) {
        double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from);
        LocalPlayer p = mc.player;
        heard++;
        mc.getSoundManager().play(new SimpleSoundInstance(e.location(), SoundSource.AMBIENT, v, .96f + r.nextFloat() * .08f, RandomSource.create(r.nextLong()), false, 0, net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,
                Math.cos(a), r.nextDouble() - .5, Math.sin(a), true));
    }
}
