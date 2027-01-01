package net.lal.backrooms.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.level0.HomeBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

/** What Level 0's machines sound like while you're near one: water coolers hum, televisions hiss, radiators tick, and about one washing machine in three is still turning. */
public final class Level0Machines {
    private static final int REACH = 12, MOST = 4;
    private static final Map<BlockPos, Running> RUNNING = new HashMap<>();
    private static int timer;

    private Level0Machines() {}

    /** How many are being heard now (for the tests). */
    public static int heard() { return RUNNING.size(); }

    private static SoundEvent loopOf(Block b, BlockPos p) {
        if (b == HomeBlocks.WATER_COOLER) return LevelSounds.COOLER;
        if (b == HomeBlocks.WALL_TV) return LevelSounds.TV;
        if (b == HomeBlocks.RADIATOR) return LevelSounds.RADIATOR;
        return b == HomeBlocks.WASHING_MACHINE && Math.floorMod(Mth.getSeed(p), 3) == 0 ? LevelSounds.WASHER : null;
    }

    static void tick(Minecraft mc, boolean here) {
        if (mc.player == null || mc.level == null) { RUNNING.clear(); return; }
        if (--timer > 0) return;
        timer = 20;
        BlockPos at = mc.player.blockPosition();
        for (Iterator<Map.Entry<BlockPos, Running>> it = RUNNING.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            boolean stay = here && e.getKey().closerThan(at, REACH + 3) && loopOf(mc.level.getBlockState(e.getKey()).getBlock(), e.getKey()) == e.getValue().event;
            if (stay && mc.getSoundManager().isActive(e.getValue())) continue;
            e.getValue().over = true;
            it.remove();
        }
        if (!here) return;
        RandomSource r = mc.player.getRandom();
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(at, REACH, 3, REACH)) {                                       // nearest first
            if (RUNNING.size() >= MOST) break;
            if (RUNNING.containsKey(p)) continue;
            SoundEvent loop = loopOf(mc.level.getBlockState(p).getBlock(), p);
            if (loop == null) continue;
            Running s = new Running(loop, p);
            RUNNING.put(p.immutable(), s);
            mc.getSoundManager().play(s);
        }
        for (var e : RUNNING.entrySet()) {
            SoundEvent now = e.getValue().event == LevelSounds.COOLER && r.nextInt(50) == 0 ? LevelSounds.COOLER_GLUG            // every 50 s or so
                    : e.getValue().event == LevelSounds.RADIATOR && r.nextInt(70) == 0 ? LevelSounds.RADIATOR_KNOCK : null;
            if (now != null) mc.level.playLocalSound(e.getKey().getX() + .5, e.getKey().getY() + .5, e.getKey().getZ() + .5, now, SoundSource.BLOCKS, .6f, .92f + r.nextFloat() * .16f, false);
        }
    }

    /** One machine, going round and round where it stands. */
    private static final class Running extends AbstractTickableSoundInstance {
        final SoundEvent event;
        boolean over;

        Running(SoundEvent event, BlockPos p) {
            super(event, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.event = event;
            x = p.getX() + .5;
            y = p.getY() + .5;
            z = p.getZ() + .5;
            looping = true;
            delay = 0;
            volume = .02f;
        }

        @Override
        public void tick() {
            volume = Mth.clamp(volume + (over ? -.05f : .04f), 0, 1);
            if (over && volume <= 0) stop();
        }
    }
}
