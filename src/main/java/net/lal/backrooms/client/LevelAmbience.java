package net.lal.backrooms.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plays each level's ambience on the client. Once a second it works out where the player
 * is from the blocks around them (backrooms carpet and ceiling tiles mean Level 0; pool
 * tile, its lights and water mean the poolrooms), cross-fades that level's loop in and the
 * other out, and every so often adds a one-off sound from a random direction: strange
 * distant noises in Level 0, drips and sloshes in the poolrooms. Uses the Ambient/Environment
 * volume slider.
 */
public final class LevelAmbience {
    public enum Place { NONE, LEVEL0, POOLROOMS }

    private static Loop level0, pools;
    private static Place place = Place.NONE;
    private static int checkTimer, oneShotTimer = 200;

    private LevelAmbience() {}

    public static Place current() {
        return place;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            place = Place.NONE;
            level0 = pools = null;
            return;
        }
        if (--checkTimer <= 0) {
            checkTimer = 20;
            place = detect(mc.level, p.blockPosition());
        }
        level0 = keep(mc, level0, LevelSounds.LEVEL0_LOOP, place == Place.LEVEL0, 0.55f);
        pools = keep(mc, pools, LevelSounds.POOLROOMS_LOOP, place == Place.POOLROOMS, 0.75f);

        if (place != Place.NONE && --oneShotTimer <= 0) {
            RandomSource r = p.getRandom();
            boolean l0 = place == Place.LEVEL0;
            oneShotTimer = l0 ? 600 + r.nextInt(1200) : 100 + r.nextInt(240);
            double a = r.nextDouble() * Math.PI * 2, d = l0 ? 10 + r.nextInt(14) : 4 + r.nextInt(12);
            SoundEvent e = l0 ? LevelSounds.LEVEL0_WEIRD : LevelSounds.POOLROOMS_DRIP;
            mc.getSoundManager().play(SimpleSoundInstance.forAmbientMood(e, r, Math.cos(a) * d, l0 ? 0 : 3, Math.sin(a) * d));
        }
    }

    /** Starts, keeps or fades out one loop. Returns the loop to keep tracking (or null once gone). */
    private static Loop keep(Minecraft mc, Loop loop, SoundEvent event, boolean wanted, float volume) {
        if (wanted && (loop == null || loop.isStopped() || !mc.getSoundManager().isActive(loop))) {
            loop = new Loop(event, volume);
            mc.getSoundManager().play(loop);
        }
        if (loop != null) {
            loop.target = wanted ? volume : 0;
            if (!wanted && loop.isStopped()) loop = null;
        }
        return loop;
    }

    /** Looks below and above the player for the blocks each level is made of. */
    static Place detect(Level level, BlockPos at) {
        // standing on backrooms carpet is Level 0, even right above the poolrooms
        if (isLevel0Floor(level, at)) return Place.LEVEL0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -8; dy <= 14; dy++) {
            Block b = level.getBlockState(m.set(at.getX(), at.getY() + dy, at.getZ())).getBlock();
            if (b == BackroomsMod.POOL_TILE || b == BackroomsMod.DARK_POOL_TILE || b == BackroomsMod.POOL_LIGHT
                    || b == BackroomsMod.POOL_LAMP || b == BackroomsMod.DARK_POOL_LAMP || b == BackroomsMod.POOL_TILE_STAIRS
                    || b == BackroomsMod.DARK_POOL_TILE_STAIRS)
                return Place.POOLROOMS;
        }
        for (int dy = 2; dy <= 14; dy++) {
            BlockState s = level.getBlockState(m.set(at.getX(), at.getY() + dy, at.getZ()));
            if (s.is(BackroomsMod.LEVEL0_CEILING_TILE) || s.is(BackroomsMod.LEVEL0_LIGHT) || s.is(BackroomsMod.LEVEL0_FLICKERING_LIGHT))
                return Place.LEVEL0;
            if (!s.isAir()) break;
        }
        return Place.NONE;
    }

    private static boolean isLevel0Floor(Level level, BlockPos at) {
        for (int dy = 0; dy >= -2; dy--) {
            BlockState s = level.getBlockState(at.offset(0, dy, 0));
            if (s.is(BackroomsMod.LEVEL0_CARPET) || s.is(BackroomsMod.LEVEL0_CARPET_SLAB) || s.is(BackroomsMod.LEVEL0_CARPET_STAIRS))
                return true;
        }
        return false;
    }

    /** A looping, non-positional ambience track that fades toward a target volume. */
    static final class Loop extends AbstractTickableSoundInstance {
        float target;

        Loop(SoundEvent event, float target) {
            super(event, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.target = target;
            this.volume = 0.01f;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            float step = 0.012f;
            volume += Math.max(-step, Math.min(step, target - volume));
            if (target == 0 && volume <= 0.012f) stop();
        }
    }
}
