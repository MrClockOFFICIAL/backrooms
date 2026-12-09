package net.lal.backrooms.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * distant noises in Level 0, drips and sloshes in the poolrooms. In the Fisher Mill: a
 * near-silent loop of wind and room tone, creaks every so often, something falling now and
 * then, and rarely something worse. In Momo's den, its own: a close, airless loop with
 * something breathing, a fly and the lamp's buzz; her hoard shifting, drips, the shelving
 * creaking, a music box winding down, faint humming, and a breath right behind you. Uses the Ambient/Environment
 * volume slider.
 */
public final class LevelAmbience {
    public enum Place { NONE, LEVEL0, POOLROOMS, MILL, DEN, POTHOLES, LEVEL1, MOTION, DEEP_POOLS, COLLECTIVE, LATTICE, DREAM }

    private static final Loop[] poolAreas = new Loop[net.lal.backrooms.pools.PoolBuilder.AREA_NAMES.length];
    private static Loop level0, pools, mill, den, potholes, level1, gild, gothic, fabled, motionDay, motionNight;
    private static Loop colHum, colHall, colBuzz, latticeWind, dreamBreeze;
    /** The Collective: what kind of space you're in (0 corridor, 1 great hall, 2 fluorescent rooms, 3 the dark), worked out now and then. */
    private static int colSpace, colDripTimer = 100, colImpactTimer = 600, colBoomTimer = 1200, colCreakTimer = 400, colVentTimer = 300;
    /** Level 1's: drips, a leaking pipe, the ducts groaning. */
    private static int l1DripTimer = 80, leakTimer = 500, groanTimer = 1500;
    private static Place place = Place.NONE;
    private static int checkTimer, oneShotTimer = 200;
    /** The mill's one-off sounds, each on its own clock: creaks now and then, a bang less often, the creepy ones rarely. */
    private static int creakTimer = 200, bangTimer = 900, creepyTimer = 3000;
    /** Momo's den's, likewise: the hoard shifting, drips, the shelving, a music box, humming, a breath behind you. */
    /** The Potholes', likewise: gusts, far-off clangs, a sputtering lamp, distant rumbles. */
    private static int gustTimer = 200, clangTimer = 600, buzzTimer = 400, rumbleTimer = 1200;
    private static int rustleTimer = 120, dripTimer = 60, denCreakTimer = 300, musicTimer = 600, humTimer = 1800, breathTimer = 2400;

    private LevelAmbience() {}

    public static Place current() {
        return place;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            place = Place.NONE;
            net.lal.backrooms.lattice.client.OosnaClient.reset();
            java.util.Arrays.fill(poolAreas, null);
            level0 = pools = mill = den = potholes = level1 = gild = gothic = fabled = motionDay = motionNight = colHum = colHall = colBuzz = latticeWind = dreamBreeze = null;
            return;
        }
        if (--checkTimer <= 0) {
            checkTimer = 20;
            place = detect(mc.level, p.blockPosition());
        }
        level0 = keep(mc, level0, LevelSounds.LEVEL0_LOOP, place == Place.LEVEL0, 0.55f);
        pools = keep(mc, pools, LevelSounds.POOLROOMS_LOOP, place == Place.POOLROOMS, 0.75f);
        mill = keep(mc, mill, LevelSounds.FISHER_MILL_LOOP, place == Place.MILL, 0.6f);
        den = keep(mc, den, LevelSounds.DEN_LOOP, place == Place.DEN, 0.75f);
        potholes = keep(mc, potholes, LevelSounds.POTHOLES_LOOP, place == Place.POTHOLES, 0.6f);
        // Level 1: the garage's tubes and ducts everywhere (but in a blackout); each sector's own sound over it
        boolean in1 = place == Place.LEVEL1, dark = net.lal.backrooms.level1.client.Level1Client.blackout();
        int sector = in1 ? net.lal.backrooms.level1.client.Level1Client.last().sector() : -1;
        level1 = keep(mc, level1, LevelSounds.LEVEL1_LOOP, in1 && !dark && (sector == 0 || sector == 2), sector == 0 ? 0.6f : 0.25f);
        gild = keep(mc, gild, net.lal.backrooms.level1.Level1Sounds.GILD_LOOP, sector == 1, 0.6f);
        gothic = keep(mc, gothic, net.lal.backrooms.level1.Level1Sounds.GOTHIC_LOOP, sector == 2, 0.6f);
        fabled = keep(mc, fabled, net.lal.backrooms.level1.Level1Sounds.FABLED_LOOP, sector == 4, 0.6f);
        // the poolrooms dimension: each area its own sound
        int pa = place == Place.DEEP_POOLS ? net.lal.backrooms.pools.client.PoolClient.area() : -1;
        for (int k = 0; k < poolAreas.length; k++) poolAreas[k] = keep(mc, poolAreas[k], net.lal.backrooms.pools.PoolSounds.AREA[k], pa == k, 0.65f);
        // Motion: a breeze and wind chimes by day; crickets by night
        boolean motion = place == Place.MOTION;
        long clock = Math.floorMod(mc.level.getDefaultClockTime(), 24000L);
        boolean night = clock >= 13000 && clock < 23000;
        motionDay = keep(mc, motionDay, net.lal.backrooms.level1.Level1Sounds.MOTION_DAY, motion && !night, 0.5f);
        motionNight = keep(mc, motionNight, net.lal.backrooms.level1.Level1Sounds.MOTION_NIGHT, motion && night, 0.55f);

        if (place == Place.LEVEL1) {
            RandomSource r = p.getRandom();
            if (--l1DripTimer <= 0) { l1DripTimer = 100 + r.nextInt(200); distant(mc, LevelSounds.LEVEL1_DRIP, r, 3, 14); }      // every 5-15 s
            if (--leakTimer <= 0) { leakTimer = 600 + r.nextInt(900); distant(mc, LevelSounds.LEVEL1_LEAK, r, 6, 18); }          // every 30-75 s
            if (--groanTimer <= 0) { groanTimer = 1800 + r.nextInt(2400); distant(mc, LevelSounds.LEVEL1_GROAN, r, 12, 30); }   // every 1.5-3.5 min
            return;
        }

        // The Collective: its sound depends on the space round you (and silence, in the dark)
        dreamBreeze = keep(mc, dreamBreeze, LevelSounds.DREAM_BREEZE, place == Place.DREAM, 0.55f);
        latticeWind = keep(mc, latticeWind, LevelSounds.LATTICE_WIND, place == Place.LATTICE, net.lal.backrooms.lattice.client.OosnaClient.mainVolume());
        if (latticeWind != null) latticeWind.pitchTarget = net.lal.backrooms.lattice.client.OosnaClient.mainPitch();
        net.lal.backrooms.lattice.client.OosnaClient.tick(mc, place == Place.LATTICE);
        boolean col = place == Place.COLLECTIVE;
        if (col && checkTimer == 20) colSpace = collectiveSpace(mc, p);
        colHum = keep(mc, colHum, LevelSounds.COLLECTIVE_HUM, col && colSpace == 0, 0.5f);
        colHall = keep(mc, colHall, LevelSounds.COLLECTIVE_HALL, col && colSpace == 1, 0.7f);
        colBuzz = keep(mc, colBuzz, LevelSounds.COLLECTIVE_BUZZ, col && colSpace == 2, 0.45f);
        if (col) {
            RandomSource r = p.getRandom();
            boolean big = colSpace == 1, inDark = colSpace == 3;
            if (--colDripTimer <= 0) { colDripTimer = (inDark ? 300 : 140) + r.nextInt(300); distant(mc, LevelSounds.COLLECTIVE_DRIP, r, 3, big ? 24 : 10); }
            if (--colImpactTimer <= 0) { colImpactTimer = 900 + r.nextInt(1800); if (!inDark || r.nextInt(3) == 0) distant(mc, LevelSounds.COLLECTIVE_IMPACT, r, big ? 24 : 12, big ? 48 : 24); }
            if (--colBoomTimer <= 0) { colBoomTimer = 1800 + r.nextInt(3000); if (big) distant(mc, LevelSounds.COLLECTIVE_BOOM, r, 30, 60); }
            if (--colCreakTimer <= 0) { colCreakTimer = 700 + r.nextInt(1200); distant(mc, LevelSounds.COLLECTIVE_CREAK, r, 6, 20); }
            if (--colVentTimer <= 0) { colVentTimer = 500 + r.nextInt(900); if (!inDark) distant(mc, LevelSounds.COLLECTIVE_VENT, r, 4, 12); }
            return;
        }

        if (place == Place.POTHOLES) {
            RandomSource r = p.getRandom();
            if (--gustTimer <= 0) { gustTimer = 300 + r.nextInt(500); distant(mc, LevelSounds.POTHOLES_GUST, r, 8, 24); }         // every 15-40 s
            if (--clangTimer <= 0) { clangTimer = 900 + r.nextInt(1500); distant(mc, LevelSounds.POTHOLES_CLANG, r, 20, 40); }    // every 45 s-2 min
            if (--buzzTimer <= 0) { buzzTimer = 500 + r.nextInt(900); distant(mc, LevelSounds.POTHOLES_BUZZ, r, 6, 16); }         // every 25-70 s
            if (--rumbleTimer <= 0) { rumbleTimer = 1500 + r.nextInt(2400); distant(mc, LevelSounds.POTHOLES_RUMBLE, r, 20, 40); } // every 1-3 min
            return;
        }

        if (place == Place.DEN) {
            RandomSource r = p.getRandom();
            if (--rustleTimer <= 0) { rustleTimer = 200 + r.nextInt(300); distant(mc, LevelSounds.DEN_RUSTLE, r, 3, 8); }       // every 10-25 s
            if (--dripTimer <= 0) { dripTimer = 120 + r.nextInt(180); distant(mc, LevelSounds.DEN_DRIP, r, 2, 6); }              // every 6-15 s
            if (--denCreakTimer <= 0) { denCreakTimer = 400 + r.nextInt(400); distant(mc, LevelSounds.DEN_CREAK, r, 3, 8); }     // every 20-40 s
            if (--musicTimer <= 0) { musicTimer = 1200 + r.nextInt(1200); distant(mc, LevelSounds.DEN_MUSICBOX, r, 4, 9); }      // every 1-2 minutes
            if (--humTimer <= 0) { humTimer = 1800 + r.nextInt(2400); distant(mc, LevelSounds.DEN_HUM, r, 6, 12); }              // every 1.5-3.5 minutes
            if (--breathTimer <= 0) {                                                                                             // every 2-4 minutes, right behind you
                breathTimer = 2400 + r.nextInt(2400);
                double back = Math.toRadians(p.getYRot() + 90 + 180);
                mc.getSoundManager().play(SimpleSoundInstance.forAmbientMood(LevelSounds.DEN_BREATH, r, Math.cos(back) * 1.2, 0.4, Math.sin(back) * 1.2));
            }
            return;
        }

        if (place == Place.MILL) {
            RandomSource r = p.getRandom();
            if (--creakTimer <= 0) {
                creakTimer = 300 + r.nextInt(500);                                // every 15-40 s
                distant(mc, LevelSounds.FISHER_MILL_CREAK, r, 6, 20);
            }
            if (--bangTimer <= 0) {
                bangTimer = 1400 + r.nextInt(2200);                               // every 1-3 minutes
                distant(mc, LevelSounds.FISHER_MILL_BANG, r, 12, 30);
            }
            if (--creepyTimer <= 0) {
                creepyTimer = 4000 + r.nextInt(6000);                             // every 3-8 minutes
                distant(mc, LevelSounds.FISHER_MILL_CREEPY, r, 10, 28);
            }
            return;
        }
        if ((place == Place.LEVEL0 || place == Place.POOLROOMS) && --oneShotTimer <= 0) {
            RandomSource r = p.getRandom();
            boolean l0 = place == Place.LEVEL0;
            oneShotTimer = l0 ? 600 + r.nextInt(1200) : 100 + r.nextInt(240);
            double a = r.nextDouble() * Math.PI * 2, d = l0 ? 10 + r.nextInt(14) : 4 + r.nextInt(12);
            SoundEvent e = l0 ? LevelSounds.LEVEL0_WEIRD : LevelSounds.POOLROOMS_DRIP;
            mc.getSoundManager().play(SimpleSoundInstance.forAmbientMood(e, r, Math.cos(a) * d, l0 ? 0 : 3, Math.sin(a) * d));
        }
    }

    /** A one-off sound from a random direction, some way off. */
    /** How big the space round you is: the ceiling's height and how far you can see to each side; and whether it's lit by tubes, or dark. */
    private static int collectiveSpace(Minecraft mc, net.minecraft.client.player.LocalPlayer p) {
        var lv = mc.level;
        BlockPos at = p.blockPosition();
        int up = 0;
        while (up < 24 && lv.getBlockState(at.above(up + 1)).isAir()) up++;
        int reach = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int k = 0;
            while (k < 20 && lv.getBlockState(at.relative(d, k + 1).above()).isAir()) k++;
            reach += k;
        }
        int light = lv.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at);
        if (light <= 3) return 3;
        if (up >= 10 || reach >= 60) return 1;
        for (int k = 2; k <= 7; k++) if (lv.getBlockState(at.above(k)).is(net.lal.backrooms.collective.CollectiveBlocks.FLUORESCENT)) return 2;
        return 0;
    }

    private static void distant(Minecraft mc, SoundEvent e, RandomSource r, int min, int max) {
        double a = r.nextDouble() * Math.PI * 2, d = min + r.nextInt(max - min);
        mc.getSoundManager().play(SimpleSoundInstance.forAmbientMood(e, r, Math.cos(a) * d, r.nextInt(9) - 4, Math.sin(a) * d));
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
        if (level.dimension() == net.lal.backrooms.potholes.PotholesData.DIMENSION) return Place.POTHOLES;
        if (level.dimension() == net.lal.backrooms.lattice.Lattice.KEY) return Place.LATTICE;
        if (level.dimension() == net.lal.backrooms.dreamworld.Dreamworld.KEY) return Place.DREAM;
        if (level.dimension() == net.lal.backrooms.level1.Level1.KEY) return Place.LEVEL1;
        if (level.dimension() == net.lal.backrooms.collective.Collective.KEY) return Place.COLLECTIVE;
        if (level.dimension() == net.lal.backrooms.level94.Level94.KEY) return Place.MOTION;
        if (level.dimension() == net.lal.backrooms.pools.Poolrooms.KEY) return Place.DEEP_POOLS;
        // standing on backrooms carpet is Level 0, even right above the poolrooms
        if (isLevel0Floor(level, at)) return Place.LEVEL0;
        if (isDen(level, at)) return Place.DEN;
        if (isMill(level, at)) return Place.MILL;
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

    /** In Momo's den: her hoard, her nest or her chest all round (they're nowhere else), and no way to see past them. */
    static boolean isDen(Level level, BlockPos at) {
        int hoard = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++)
                for (int dy = -1; dy <= 1; dy++) {
                    BlockState s = level.getBlockState(m.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz));
                    if (s.is(BackroomsMod.MOMO_NEST) || s.is(BackroomsMod.DEN_CHEST)) return true;
                    if (s.is(BackroomsMod.MOMO_HOARD) && ++hoard >= 8) return true;
                }
        return false;
    }

    /** Standing on the mill's floorboards, concrete or stairs (none of which are used anywhere else). */
    private static boolean isMill(Level level, BlockPos at) {
        for (int dy = 0; dy >= -2; dy--) {
            BlockState s = level.getBlockState(at.offset(0, dy, 0));
            if (s.is(BackroomsMod.FISHER_MILL_PLANKS) || s.is(BackroomsMod.FISHER_MILL_CONCRETE) || s.is(BackroomsMod.FISHER_MILL_CONCRETE_STAIRS)
                    || s.is(BackroomsMod.FISHER_MILL_STAIRS) || s.is(BackroomsMod.FISHER_MILL_DEBRIS))
                return true;
        }
        return false;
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
    public static final class Loop extends AbstractTickableSoundInstance {
        public float target;
        /** The pitch the loop is easing to (the Lattice's wind bends with the way to the den). */
        public float pitchTarget = 1f;

        public Loop(SoundEvent event, float target) {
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
            pitch += (pitchTarget - pitch) * 0.02f;
            if (target == 0 && volume <= 0.012f) stop();
        }
    }
}
