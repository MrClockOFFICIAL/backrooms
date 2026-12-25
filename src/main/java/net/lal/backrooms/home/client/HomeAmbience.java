package net.lal.backrooms.home.client;

import net.lal.backrooms.client.LevelAmbience;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomeBlocks;
import net.lal.backrooms.home.HomePlan;
import net.lal.backrooms.home.HomeProps;
import net.lal.backrooms.home.HomeSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How the house sounds [BRIEF 23 Dec]: the vents, the fridge by you, the fan over you, a clock; downstairs the furnace; and right beside a glowing door, something warm behind it. The heating
 * comes on now and then, the wood settles, and some stairs creak: always the same ones.
 */
public final class HomeAmbience {
    private HomeAmbience() {}

    private static LevelAmbience.Loop house, cellar, fridge, fan, glow, street, dark;
    private static int look, settleT = 700, heatT = 1500, clockT;
    private static boolean nearFridge, nearFan, nearGlow, wide, black;
    private static BlockPos clock, stood = BlockPos.ZERO;
    private static float close;
    /** Test hook: how many stairs have creaked. */
    public static volatile int creaks;

    public static void reset() { house = cellar = fridge = fan = glow = street = dark = null; }

    /** What's on, for tests. */
    public static String on() {
        String s = "";
        LevelAmbience.Loop[] l = {house, cellar, fridge, fan, glow, street, dark};
        String[] n = {"house", "cellar", "fridge", "fan", "glow", "street", "void"};
        for (int k = 0; k < l.length; k++) if (l[k] != null && l[k].target > 0) s += n[k] + " ";
        return s;
    }

    /** One stair in five creaks, and it's always that one. */
    public static boolean creaky(BlockPos p) { return Math.floorMod(p.asLong() * 0x9E3779B97F4A7C15L >>> 37, 5) == 0; }

    public static void tick(Minecraft mc, boolean here) {
        var p = mc.player;
        boolean door = nearGlow;
        if (--look <= 0) { look = 10; space(mc, here); }
        boolean down = here && Home.floorAt(p.getY()) < HomePlan.GROUND;
        house = LevelAmbience.keep(mc, house, HomeSounds.HOUSE, here && !down && !wide && !black, .5f);
        cellar = LevelAmbience.keep(mc, cellar, HomeSounds.BASEMENT, here && down && !wide && !black, .5f);
        fridge = LevelAmbience.keep(mc, fridge, HomeSounds.FRIDGE_HUM, here && nearFridge, .45f);
        fan = LevelAmbience.keep(mc, fan, HomeSounds.FAN, here && nearFan, .4f);
        glow = LevelAmbience.keep(mc, glow, HomeSounds.GLOW, door, close);
        street = LevelAmbience.keep(mc, street, HomeSounds.STREET, here && wide, .55f);
        dark = LevelAmbience.keep(mc, dark, HomeSounds.VOID, here && black, .5f);
        if (!here) return;
        RandomSource r = p.getRandom();
        BlockPos at = p.onGround() ? BlockPos.containing(p.getX(), p.getY() - .1, p.getZ()) : stood;
        if (!at.equals(stood)) {
            stood = at;
            if (mc.level.getBlockState(at).getBlock() instanceof StairBlock && creaky(at)) { creaks++; play(mc, HomeSounds.CREAK, at, .5f, .9f + (at.asLong() & 7) * .025f, r); }
        }
        if (clock != null && --clockT <= 0) { clockT = 20; play(mc, HomeSounds.CLOCK, clock, .28f, 1, r); }
        if (--settleT <= 0) { settleT = 700 + r.nextInt(2200); play(mc, HomeSounds.SETTLE, off(p.blockPosition(), r, 9), .5f, .8f + r.nextFloat() * .3f, r); }
        if (--heatT <= 0) { heatT = 3600 + r.nextInt(4800); play(mc, HomeSounds.FURNACE, off(p.blockPosition(), r, 7).below(down ? 0 : 3), down ? .9f : .5f, 1, r); }
    }

    private static BlockPos off(BlockPos at, RandomSource r, int d) { return at.offset(r.nextInt(2 * d + 1) - d, 2, r.nextInt(2 * d + 1) - d); }

    private static void play(Minecraft mc, SoundEvent e, BlockPos at, float v, float pitch, RandomSource r) {
        mc.getSoundManager().play(new SimpleSoundInstance(e, SoundSource.AMBIENT, v, pitch, RandomSource.create(r.nextLong()), at.getX() + .5, at.getY() + .5, at.getZ() + .5));
    }

    /** What's round you. A glowing door is listened for on the Office Floors too, close to. */
    private static void space(Minecraft mc, boolean here) {
        BlockPos at = mc.player.blockPosition();
        nearFridge = nearFan = nearGlow = wide = black = false;
        clock = null;
        close = 0;
        boolean offices = net.lal.backrooms.offices.Offices.in(mc.level, at.getY());
        if (!here && !offices) return;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        int walls = 0, floor = here ? Home.y(Home.floorAt(at.getY())) : at.getY() - 1;
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = 1; y <= 3; y++) {
            BlockState s = mc.level.getBlockState(q.set(at.getX() + x, floor + y, at.getZ() + z));
            if (s.isAir()) continue;
            if (s.is(HomeBlocks.DOOR_GLOW) || s.is(HomeBlocks.DOOR_WAY_OUT)) { nearGlow = true; close = Math.max(close, .6f - (float) Math.hypot(x, z) * .08f); }
            if (!here) continue;
            if (y == 2) walls++;
            String n = HomeProps.name(s);
            if (n == null) continue;
            if (n.equals("fridge") && Math.hypot(x, z) < 5) nearFridge = true;
            if (n.equals("fan_hub") && Math.hypot(x, z) < 5) nearFan = true;
            if (n.equals("clock")) clock = q.immutable();
        }
        if (close <= .1f) nearGlow = false;
        if (!here) return;
        black = mc.level.getBlockState(q.set(at.getX(), floor, at.getZ())).is(HomeBlocks.VOID);
        wide = !black && walls < 9 && mc.level.getBlockState(q.set(at.getX(), floor + 4, at.getZ())).isAir();
    }
}
