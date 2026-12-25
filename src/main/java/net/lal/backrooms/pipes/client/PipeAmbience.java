package net.lal.backrooms.pipes.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.client.LevelAmbience;
import net.lal.backrooms.pipes.Dangers;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeBlocks;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.pipes.PipeNet;
import net.lal.backrooms.pipes.PipeSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** What you hear all the time in Pipe Dreams, by what's round you, and what you hear now and then. */
public final class PipeAmbience {
    private PipeAmbience() {}

    private static LevelAmbience.Loop tunnel, flow, dig, garage, boiler, pump, buzz, under;
    private static PipeNet.Here here = new PipeNet.Here(0, false, 0, 0);
    private static int dripT = 80, tickT = 120, hammerT = 900, hissT = 400, farT = 9000, wellT = 100, lampT;
    private static float lamp;

    /** Test hook: how many of the far-off ones have played. */
    public static int heard;

    public static void init() { ClientPlayNetworking.registerGlobalReceiver(PipeNet.Here.TYPE, (h, c) -> here = h); }

    public static void reset() { tunnel = flow = dig = garage = boiler = pump = buzz = under = null; }

    /** Test hook: which of them are on. */
    public static String on() {
        StringBuilder s = new StringBuilder();
        Object[] all = {tunnel, "tunnel ", flow, "flow ", dig, "dig ", garage, "garage ", boiler, "boiler ", pump, "pump ", buzz, "buzz ", under, "under "};
        for (int i = 0; i < all.length; i += 2) if (all[i] != null && ((LevelAmbience.Loop) all[i]).target > 0) s.append(all[i + 1]);
        return s.toString();
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        boolean in = PipeDreams.in(mc.level), wet = in && p.isUnderWater(), dry = in && !wet;
        Maze.Kind k = Maze.Kind.values()[Math.clamp(here.kind(), 0, Maze.Kind.values().length - 1)];
        boolean open = k == Maze.Kind.DIG || k == Maze.Kind.GARAGE;
        if (dry && --lampT <= 0) { lampT = 10; lamp = lampNear(mc, p.blockPosition().above(2)); }
        float far = wet ? .25f : 1;
        tunnel = LevelAmbience.keep(mc, tunnel, PipeSounds.TUNNEL, dry && !open, .5f);
        flow = LevelAmbience.keep(mc, flow, PipeSounds.FLOW, dry && k != Maze.Kind.GARAGE, k == Maze.Kind.STEAM ? .34f : k == Maze.Kind.WARM ? .42f : k == Maze.Kind.SQUEEZE ? .38f : .16f);
        dig = LevelAmbience.keep(mc, dig, PipeSounds.DIG, dry && k == Maze.Kind.DIG, .6f);
        garage = LevelAmbience.keep(mc, garage, PipeSounds.GARAGE, in && k == Maze.Kind.GARAGE, .6f * far);
        boiler = LevelAmbience.keep(mc, boiler, PipeSounds.BOILER, dry && here.boiler() > 0, here.boiler() * .008f);
        pump = LevelAmbience.keep(mc, pump, PipeSounds.PUMP, dry && here.pump() > 0 && !here.out(), here.pump() * .008f);
        buzz = LevelAmbience.keep(mc, buzz, PipeSounds.BUZZ, dry && lamp > 0, lamp * .28f);
        under = LevelAmbience.keep(mc, under, PipeSounds.UNDER, wet, .8f);
        if (!dry) return;
        RandomSource r = p.getRandom();
        if (--dripT <= 0) { dripT = 60 + r.nextInt(open ? 160 : 340); far(mc, PipeSounds.DRIP, r, 3, 14, .5f); }
        if (--tickT <= 0) { tickT = 140 + r.nextInt(500); far(mc, PipeSounds.TICK, r, 3, 16, .45f); }                                    // steel, warming and cooling
        if (k != Maze.Kind.GARAGE && --hissT <= 0) { hissT = 500 + r.nextInt(1100); far(mc, PipeSounds.HISS, r, 10, 26, .45f); }
        if (--hammerT <= 0) { hammerT = 1400 + r.nextInt(3400); far(mc, PipeSounds.HAMMER, r, 14, 34, .7f); }                            // about every two and a half minutes
        if (k == Maze.Kind.GARAGE && --wellT <= 0) { wellT = 160 + r.nextInt(300); far(mc, PipeSounds.WELL, r, 6, 14, .5f); }
        if (--farT <= 0) { farT = 12_000 + r.nextInt(24_000); far(mc, PipeSounds.FAR, r, 30, 50, .5f); }                                 // every ten to thirty minutes
    }

    /** How near a lit lamp is, 0 to 1. */
    private static float lampNear(Minecraft mc, BlockPos at) {
        double best = 99;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 4, 4))) {
            BlockState s = mc.level.getBlockState(q);
            if (Dangers.isLamp(s) && s.getValue(PipeBlocks.LIT)) best = Math.min(best, q.distSqr(at));
        }
        return best > 24 ? 0 : 1 - (float) Math.sqrt(best) / 5.5f;
    }

    private static void far(Minecraft mc, SoundEvent e, RandomSource r, int from, int to, float v) {
        double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from);
        LocalPlayer p = mc.player;
        heard++;
        mc.getSoundManager().play(new SimpleSoundInstance(e.location(), SoundSource.AMBIENT, v * (float) Math.clamp(8 / d, .3, 1), .96f + r.nextFloat() * .08f, RandomSource.create(r.nextLong()), false, 0, SoundInstance.Attenuation.NONE,
                Math.cos(a), r.nextDouble() - .5, Math.sin(a), true));
    }
}
