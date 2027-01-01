package net.lal.backrooms.fun.client;

import net.lal.backrooms.client.LevelAmbience;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunBlocks;
import net.lal.backrooms.fun.FunProps;
import net.lal.backrooms.fun.FunSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** How Level Fun sounds: the lights' hum in the halls, a big soft room in the Play Rooms (with a music box somewhere in it), the Kitchen, the smoke; and a party, always a few rooms away. */
public final class FunAmbience {
    private FunAmbience() {}

    private static LevelAmbience.Loop hum, hall, play, kitchen, smoke;
    private static int look, laughT = 900, popT = 700, songT = 2600, runT = 1500, musicT = 1800, boxT = 500, climbT = 1100;
    private static boolean big, cooks, hazy, unlit, blown;
    /** Test hook: how many far-off sounds have been played. */
    public static volatile int far;

    public static void reset() { hum = hall = play = kitchen = smoke = null; }

    public static String on() {
        String s = "";
        LevelAmbience.Loop[] l = {hum, hall, play, kitchen, smoke};
        String[] n = {"hum", "hall", "play", "kitchen", "smoke"};
        for (int k = 0; k < l.length; k++) if (l[k] != null && l[k].target > 0) s += n[k] + " ";
        return s;
    }

    public static void tick(Minecraft mc, boolean here) {
        if (--look <= 0) { look = 10; space(mc, here); }
        float want = 0;                                                                                       // under the balls, and in the smoke once it has got to you
        if (here && mc.player != null && !mc.player.isSpectator()) {
            float s = net.lal.backrooms.fun.FunBody.smoke(mc.player);
            want = Math.clamp((s - 3) / 25, 0, .7f);
            if (mc.level.getBlockState(BlockPos.containing(mc.player.getEyePosition())).is(FunBlocks.BALLS)) want = 1;
        }
        want = Math.max(want, FunDull.asked);
        FunDull.now = Math.abs(want - FunDull.now) < .02f ? want : FunDull.now + (want - FunDull.now) * .25f;
        hum = LevelAmbience.keep(mc, hum, FunSounds.HUM, here && !unlit && !big, .4f);
        hall = LevelAmbience.keep(mc, hall, FunSounds.HALL, here && !big, .45f);
        play = LevelAmbience.keep(mc, play, FunSounds.PLAY, here && big, blown ? .95f : .5f);
        kitchen = LevelAmbience.keep(mc, kitchen, FunSounds.KITCHEN, here && cooks, .5f);
        smoke = LevelAmbience.keep(mc, smoke, FunSounds.SMOKE, here && hazy, .5f);
        if (!here) return;
        RandomSource r = mc.player.getRandom();
        if (--laughT <= 0) { laughT = 1000 + r.nextInt(2600); off(mc, FunSounds.FAR_LAUGH, r, 14, 30, .7f); }
        if (--popT <= 0) { popT = 800 + r.nextInt(2400); off(mc, FunSounds.FAR_POP, r, 12, 30, .8f); }
        if (--runT <= 0) { runT = 1600 + r.nextInt(3600); off(mc, FunSounds.FAR_RUN, r, 12, 24, .7f); }
        if (--musicT <= 0) { musicT = 2400 + r.nextInt(4200); off(mc, FunSounds.FAR_MUSIC, r, 18, 34, .8f); }
        if (--songT <= 0) { songT = 6000 + r.nextInt(9000); off(mc, FunSounds.FAR_SONG, r, 18, 32, .8f); }
        if (big && --climbT <= 0) { climbT = 900 + r.nextInt(2000); off(mc, FunSounds.NET, r, 7, 16, .6f); }
        if (big && --boxT <= 0) { boxT = 900 + r.nextInt(900); off(mc, FunSounds.MUSIC_BOX, r, 8, 16, .5f); }
    }

    private static void off(Minecraft mc, SoundEvent e, RandomSource r, int from, int to, float v) {
        far++;
        double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from);
        var p = mc.player;
        mc.getSoundManager().play(new SimpleSoundInstance(e, SoundSource.AMBIENT, v * 2, .97f + r.nextFloat() * .06f, RandomSource.create(r.nextLong()), p.getX() + Math.cos(a) * d, p.getY() + 1, p.getZ() + Math.sin(a) * d));
    }

    private static void space(Minecraft mc, boolean here) {
        big = cooks = hazy = unlit = blown = false;
        if (!here) return;
        BlockPos at = mc.player.blockPosition();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        big = at.getY() > Fun.FLOOR + 5 || at.getY() < Fun.FLOOR - 1;
        if (!big) { big = true; for (int y = 5; y <= 8; y++) if (!mc.level.getBlockState(q.set(at.getX(), Fun.FLOOR + y, at.getZ())).isAir()) big = false; }
        unlit = Math.max(mc.level.getMaxLocalRawBrightness(at), net.lal.backrooms.lights.client.BeamLights.near(mc.player)) < 5;
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 1; y <= 3; y++) {
            BlockState s = mc.level.getBlockState(q.set(at.getX() + x, Fun.FLOOR + y, at.getZ() + z));
            if (s.isAir()) continue;
            if (s.is(FunBlocks.SMOKE)) hazy = true;
            if (s.is(FunBlocks.INFLATE)) blown = big = true;                                     // its blower, right there
            String n = FunProps.name(s);
            if (n != null && n.startsWith("k_")) cooks = true;
        }
    }
}
