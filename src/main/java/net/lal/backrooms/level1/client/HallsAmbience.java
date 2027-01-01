package net.lal.backrooms.level1.client;

import net.lal.backrooms.client.LevelAmbience;
import net.lal.backrooms.level1.Level1Sounds;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** What the Halls sound like where you are: each sector's own air, the Corridors, a settlement; now and then something in them; and what comes back of your steps. */
public final class HallsAmbience {
    private HallsAmbience() {}

    /** Each sector's (Ouroboros has its own, elsewhere), then the Corridors' and a settlement's. */
    private static final SoundEvent[] AIR = {Level1Sounds.AQUILA, Level1Sounds.GILD, Level1Sounds.GOTHIC, null, Level1Sounds.FABLED, Level1Sounds.GARDEN, Level1Sounds.CORRIDORS, Level1Sounds.CAMP};
    private static final float[] LOUD = {.6f, .6f, .6f, 0, .55f, .5f, .5f, .5f};
    private static final LevelAmbience.Loop[] LOOPS = new LevelAmbience.Loop[AIR.length];
    private static int often = 60, seldom = 700, near = 200;
    private static double x, z, strode;

    public static void tick(Minecraft mc, LocalPlayer p, boolean in, boolean dark, int sector) {
        int place = Level1Client.last().place(), here = !in ? -1 : place == 2 ? 6 : place == 1 ? 7 : sector;
        for (int k = 0; k < AIR.length; k++) if (AIR[k] != null) LOOPS[k] = LevelAmbience.keep(mc, LOOPS[k], AIR[k], k == here && !(dark && k == 0), LOUD[k]);
        if (!in) return;
        RandomSource r = p.getRandom();
        steps(mc, p, here, r);
        if (--often <= 0) switch (here) {
            case 0, 1 -> { often = 90 + r.nextInt(200); LevelAmbience.distant(mc, Level1Sounds.PUDDLE, r, 3, 16); }                     // every 5-15 s
            case 2 -> { often = 120 + r.nextInt(240); LevelAmbience.distant(mc, Level1Sounds.VAULT_DRIP, r, 6, 24); }
            case 4 -> { often = 300 + r.nextInt(500); LevelAmbience.distant(mc, Level1Sounds.BOARD, r, 4, 16); }
            case 5 -> { often = 160 + r.nextInt(300); LevelAmbience.distant(mc, r.nextInt(3) == 0 ? Level1Sounds.LEAVES : Level1Sounds.BIRD, r, 6, 24); }
            case 7 -> { often = 160 + r.nextInt(260); LevelAmbience.distant(mc, Level1Sounds.MURMUR, r, 8, 24); }
            default -> often = 100;
        }
        if (--seldom <= 0) {                                                                                                          // every 1 to 3 minutes
            seldom = 1200 + r.nextInt(2400);
            switch (here) {
                case 1 -> LevelAmbience.distant(mc, r.nextInt(3) == 0 ? Level1Sounds.REVERSING : Level1Sounds.RAFTER, r, 14, 34);
                case 4 -> LevelAmbience.distant(mc, Level1Sounds.MUSIC_BOX, r, 14, 34);
                case 6 -> LevelAmbience.distant(mc, Level1Sounds.FAR_DOOR, r, 14, 34);
                default -> {}
            }
        }
        if (--near <= 0) {                                                                                                            // things that go on by themselves
            near = here == 6 ? 158 : here == 7 ? 130 + r.nextInt(300) : 200;
            if (here == 6) LevelAmbience.fromBlock(mc, Level1Sounds.TAP, r, .6f, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "po_tap")), 8, false);
            if (here == 7) LevelAmbience.fromBlock(mc, Level1Sounds.RADIO, r, .5f, net.lal.backrooms.level94.Level94Blocks.RADIO, 10, false);
        }
    }

    private static void steps(Minecraft mc, LocalPlayer p, int here, RandomSource r) {
        double dx = p.getX() - x, dz = p.getZ() - z, d = Math.sqrt(dx * dx + dz * dz);
        x = p.getX();
        z = p.getZ();
        if (!p.onGround() || p.isCrouching() || d > 1) return;
        strode += d;
        if (strode < 1.7) return;
        strode = 0;
        boolean wet = mc.level.getBlockState(p.blockPosition()).is(HallBlocks.WATER);
        if (wet) play(mc, p, r, Level1Sounds.SPLASH, .45f);
        else if (here == 6) play(mc, p, r, Level1Sounds.CLOSE, .5f);
        else if (here >= 0 && here <= 2) play(mc, p, r, Level1Sounds.WIDE, .22f);
    }

    private static void play(Minecraft mc, LocalPlayer p, RandomSource r, SoundEvent e, float vol) {
        mc.getSoundManager().play(new SimpleSoundInstance(e, SoundSource.AMBIENT, vol, .93f + r.nextFloat() * .14f, r, p.getX(), p.getY() + 1, p.getZ()));
    }
}
