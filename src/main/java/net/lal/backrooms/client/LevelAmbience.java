package net.lal.backrooms.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.studio.StudioMaze.Kind;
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
    public enum Place { NONE, LEVEL0, POOLROOMS, MILL, DEN, POTHOLES, LEVEL1, MOTION, DEEP_POOLS, COLLECTIVE, LATTICE, DREAM, STUDIO, STREET, WATER, BASEMENT, OFFICES, HOME, FUN, PIPES }

    private static int poolFarT = 600, poolFloorT = 500;
    private static final Loop[] poolAreas = new Loop[net.lal.backrooms.pools.PoolSounds.AREA.length];
    private static Loop potholesBelow, level0, pools, mill, den, potholes, motionDay, motionNight;
    private static Loop colHum, colHall, colBuzz, colTunnel, colWind, colMachine, latticeWind, dreamBreeze;
    /** The Collective: what kind of space you're in (0 corridor, 1 great hall, 2 rooms lit by tubes, 3 the dark, 4 the tunnels, 5 high up or under the open, 6 among the machines), worked out now and then. */
    private static int colSpace, colDripTimer = 100, colImpactTimer = 600, colBoomTimer = 1200, colCreakTimer = 400, colVentTimer = 300, colBuildTimer = 2400;
    /** Level 1's: drips, a leaking pipe, the ducts groaning. */
    private static int l1DripTimer = 80, leakTimer = 500, groanTimer = 1500;
    /** the Level 0 update: the Studio's room tone, the Red Street's hum, Water Damage's four stages, and their one-offs. */
    private static Loop studioLoop, streetLoop, basementLoop;
    /** The Studio's rooms, each its own: carpet rooms, long halls, antenna halls, the hiss of a ring of speakers, a booth, a control room's window, and the lamps' buzz. */
    private static Loop stCarpet, stLong, stAntenna, stHiss, stBooth, stGlass, stPanels, stCold, stRig, stDeep, stDecks;
    private static int stringT = 300, thumpT = 600;
    private static double stepX, stepZ, strode;
    private static int bsmKnockT = 900, bsmDripT = 120, bsmThudT = 2400, bsmVentT = 1500;
    private static final Loop[] waterLoops = new Loop[4];
    private static int waterStage = 1, studioTimer = 400, speakerHumT = 0, studioRare = 2400, dripT = 60, intercomT = 1800, waterGroanT = 900, trickleT = 500, fallT = 2400, ceilingT = 6000;
    private static Place place = Place.NONE;
    private static int checkTimer, oneShotTimer = 200;
    /** The mill's one-off sounds, each on its own clock: creaks now and then, a bang less often, the creepy ones rarely. */
    private static int creakTimer = 200, bangTimer = 900, creepyTimer = 3000, millDripTimer = 300, sheetTimer = 700, millGustTimer = 1100, pigeonTimer = 1500;
    /** Momo's den's, likewise: the hoard shifting, drips, the shelving, a music box, humming, a breath behind you. */
    /** The Potholes', likewise: gusts, far-off clangs, a sputtering lamp, distant rumbles. */
    private static int gustTimer = 200, clangTimer = 600, buzzTimer = 400, rumbleTimer = 1200;
    private static int rustleTimer = 120, dripTimer = 60, denCreakTimer = 300, musicTimer = 600, humTimer = 1800, breathTimer = 2400, nestTimer = 1400, cluckTimer = 1000, preenTimer = 1900;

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
            java.util.Arrays.fill(waterLoops, null);
            studioLoop = streetLoop = basementLoop = null;
            stCarpet = stLong = stAntenna = stHiss = stBooth = stGlass = stPanels = stCold = stRig = stDeep = stDecks = null;
            net.lal.backrooms.offices.client.OfficeAmbience.reset();
            net.lal.backrooms.home.client.HomeAmbience.reset();
            net.lal.backrooms.fun.client.FunAmbience.reset();
            net.lal.backrooms.shop.client.EndClient.reset();
            net.lal.backrooms.longstair.client.StairAmbience.reset();
            net.lal.backrooms.pipes.client.PipeAmbience.reset();
            net.lal.backrooms.dreamworld.client.DreamMusic.reset();
            MillEcho.decay = 0;
            potholesBelow = level0 = pools = mill = den = potholes = motionDay = motionNight = colHum = colHall = colBuzz = colTunnel = colWind = colMachine = latticeWind = dreamBreeze = null;
            return;
        }
        if (--checkTimer <= 0) {
            checkTimer = 20;
            place = detect(mc.level, p.blockPosition());
        }
        net.lal.backrooms.dreamworld.client.DreamMusic.tick(mc, place == Place.DREAM);
        net.lal.backrooms.offices.client.OfficeAmbience.tick(mc, place == Place.OFFICES);
        net.lal.backrooms.home.client.HomeAmbience.tick(mc, place == Place.HOME);
        net.lal.backrooms.fun.client.FunAmbience.tick(mc, place == Place.FUN);
        net.lal.backrooms.shop.client.EndClient.tick(mc);
        net.lal.backrooms.longstair.client.StairAmbience.tick(mc);
        net.lal.backrooms.pipes.client.PipeAmbience.tick(mc);
        MillEcho.tick(mc, place == Place.MILL || place == Place.DEN);
        Level0Machines.tick(mc, place == Place.LEVEL0);
        level0 = keep(mc, level0, LevelSounds.LEVEL0_LOOP, place == Place.LEVEL0 && !net.lal.backrooms.shop.client.EndClient.inside(), 0.9f * Level0Hum.tick(mc, place == Place.LEVEL0));
        pools = keep(mc, pools, LevelSounds.POOLROOMS_LOOP, place == Place.POOLROOMS, 0.75f);
        mill = keep(mc, mill, LevelSounds.FISHER_MILL_LOOP, place == Place.MILL, 0.6f);
        den = keep(mc, den, LevelSounds.DEN_LOOP, place == Place.DEN, 0.75f);
        boolean under = place == Place.POTHOLES && p != null && p.getY() < net.lal.backrooms.potholes.Potholes.FLOOR - 14, still = StormClient.last().phase() != 0;
        potholes = keep(mc, potholes, LevelSounds.POTHOLES_LOOP, place == Place.POTHOLES && !under && !still, 0.6f);          // (the wind drops before a storm)
        potholesBelow = keep(mc, potholesBelow, LevelSounds.POTHOLES_BELOW, under, 0.5f);
        // Level 1: the garage's tubes and ducts everywhere (but in a blackout); each sector's own sound over it
        boolean in1 = place == Place.LEVEL1, dark = net.lal.backrooms.level1.client.Level1Client.blackout();
        int sector = in1 ? net.lal.backrooms.level1.client.Level1Client.last().sector() : -1;
        net.lal.backrooms.level1.client.HallsAmbience.tick(mc, p, in1, dark, sector);
        // the poolrooms dimension: each area its own sound
        int pa = place == Place.DEEP_POOLS ? net.lal.backrooms.pools.client.PoolClient.area() : -1;
        for (int k = 0; k < poolAreas.length; k++) poolAreas[k] = keep(mc, poolAreas[k], net.lal.backrooms.pools.PoolSounds.AREA[k], pa == k, 0.65f);
        if (net.lal.backrooms.pools.PoolSounds.inMaze(pa) && pa != net.lal.backrooms.pools.PoolSounds.QUIET && --poolFarT <= 0) {      // every 35 to 120 s, water or a pump, somewhere (never in the quiet room)
            RandomSource r = p.getRandom();
            poolFarT = 700 + r.nextInt(1700);
            distant(mc, r.nextBoolean() ? net.lal.backrooms.pools.PoolSounds.FAR_PUMP : net.lal.backrooms.pools.PoolSounds.FAR_WATER, r, 9, 20);
        }
        floors(mc, p.getRandom(), pa, net.lal.backrooms.pools.client.PoolClient.floor());
        // Motion: a breeze and wind chimes by day; crickets by night
        boolean motion = place == Place.MOTION;
        long clock = Math.floorMod(mc.level.getDefaultClockTime(), 24000L);
        boolean night = clock >= 13000 && clock < 23000;
        motionDay = keep(mc, motionDay, net.lal.backrooms.level1.Level1Sounds.MOTION_DAY, motion && !night, 0.5f);
        motionNight = keep(mc, motionNight, net.lal.backrooms.level1.Level1Sounds.MOTION_NIGHT, motion && night, 0.55f);

        studioRooms(mc, p);
        streetLoop = keep(mc, streetLoop, LevelSounds.STREET_LOOP, place == Place.STREET, 0.6f);
        basementLoop = keep(mc, basementLoop, LevelSounds.BASEMENT_LOOP, place == Place.BASEMENT, 0.55f);
        if (place == Place.BASEMENT) {
            RandomSource r = p.getRandom();
            if (--bsmDripT <= 0) { bsmDripT = 160 + r.nextInt(400); distant(mc, LevelSounds.BASEMENT_DRIP, r, 3, 12); }            // every 8-28 s
            if (--bsmKnockT <= 0) { bsmKnockT = 1200 + r.nextInt(2400); distant(mc, LevelSounds.BASEMENT_KNOCK, r, 10, 24); }      // every 1-3 min, far along the pipes
            if (--bsmVentT <= 0) { bsmVentT = 1800 + r.nextInt(2400); distant(mc, LevelSounds.BASEMENT_VENT, r, 6, 18); }
            if (--bsmThudT <= 0) { bsmThudT = 3000 + r.nextInt(4800); distant(mc, LevelSounds.BASEMENT_THUD, r, 10, 26); }        // something heavy, a floor above
            return;
        }
        for (int k = 0; k < 4; k++) waterLoops[k] = keep(mc, waterLoops[k], LevelSounds.WATER_LOOP[k], place == Place.WATER && waterStage == k + 1, 0.6f);
        if (place == Place.STUDIO) {
            RandomSource r = p.getRandom();
            var h = net.lal.backrooms.studio.client.StudioClient.here();
            if (h.is(Kind.MASTER)) return;                                                                       // (nothing at all in there)
            boolean hush = h.is(Kind.BOOTH) || h.is(Kind.VHS);
            if (--speakerHumT <= 0) {                                                                            // the speakers always hum, quietly: six seconds, seamless, from the nearest one within 14 blocks
                speakerHumT = 120;
                if (!hush) fromBlock(mc, LevelSounds.STUDIO_HUM, r, h.is(Kind.SPEAKER) ? 0.35f : 0.25f, net.lal.backrooms.studio.StudioBlocks.SPEAKER, 14, false);
            }
            if (StudioSongClient.playing()) return;                                                             // (every speaker has something else on)
            if (h.kind() == net.lal.backrooms.studio.StudioNet.RIGGING) {
                if (--stringT <= 0) { stringT = 300 + r.nextInt(600); distant(mc, LevelSounds.STUDIO_RIG_CREAK, r, 6, 16); }
                return;
            }
            if (h.is(Kind.VHS)) {                                                                                // one quiet thump, now and then: but not while they are holding their breath
                if (--thumpT <= 0) {
                    thumpT = 700 + r.nextInt(1400);
                    if ((h.flags() & net.lal.backrooms.studio.StudioNet.HUSH) == 0) fromSpeaker(mc, LevelSounds.STUDIO_THUMP, r, 0.7f);
                }
                return;
            }
            if (h.is(Kind.ANTENNA) && --stringT <= 0) {                                                          // every 12-35 s, a placard turns on its string
                stringT = 240 + r.nextInt(460);
                if (!fromBlock(mc, LevelSounds.STUDIO_STRING, r, 0.6f, net.lal.backrooms.studio.StudioProps.get("placard"), 14, false)) stringT = 100;
            }
            if (hush || h.is(Kind.CARPET) || h.is(Kind.ANTENNA) || h.is(Kind.COPY) || h.is(Kind.CLOCKS) || h.is(Kind.LONE) || h.is(Kind.CHAIRS)) return;                                         // (those have nothing to play it through)
            if (--studioTimer <= 0) {                                                                            // every 40-110 s: a kick or a click from a speaker
                studioTimer = 800 + r.nextInt(1400);
                fromSpeaker(mc, r.nextInt(3) == 0 ? LevelSounds.STUDIO_CLICK : LevelSounds.STUDIO_KICK, r, 1f);
            }
            if (--studioRare <= 0) {                                                                             // every 2-5 min: a tone, a counted-in song, a few bars of one
                studioRare = 2400 + r.nextInt(3600);
                int k = r.nextInt(3);
                fromSpeaker(mc, k == 0 ? LevelSounds.STUDIO_TONE : k == 1 ? LevelSounds.STUDIO_COUNT : LevelSounds.STUDIO_SONG, r, 1f);
            }
            return;
        }
        if (place == Place.STREET) return;
        if (place == Place.WATER) {
            RandomSource r = p.getRandom();
            int st = waterStage;
            // drips fall from the stained ceilings near you (a drop now and then, more where it's worse)
            if (r.nextInt(st >= 3 ? 6 : 14) == 0) {
                BlockPos c = p.blockPosition();
                for (int tries = 0; tries < 4; tries++) {
                    BlockPos q = c.offset(r.nextInt(11) - 5, 0, r.nextInt(11) - 5);
                    for (int dy = 1; dy <= 5; dy++) {
                        Block b = mc.level.getBlockState(q.above(dy)).getBlock();
                        if (b == net.lal.backrooms.level0.WaterBlocks.CEILING_STAINED || b == net.lal.backrooms.level0.WaterBlocks.CEILING_POPCORN
                                || b == net.lal.backrooms.level0.WaterBlocks.CEILING_JOISTS) {
                            mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.DRIPPING_WATER, q.getX() + r.nextDouble(), q.getY() + dy - 0.1, q.getZ() + r.nextDouble(), 0, 0, 0);
                            tries = 4;
                            break;
                        }
                        if (!mc.level.getBlockState(q.above(dy)).isAir()) break;
                    }
                }
            }
            if (--dripT <= 0) { dripT = (st >= 3 ? 40 : 100) + r.nextInt(st >= 3 ? 80 : 200); distant(mc, LevelSounds.WATER_DRIP, r, 2, 12); }
            if (--intercomT <= 0) { intercomT = 2400 + r.nextInt(3600); if (st == 4) fromBlock(mc, LevelSounds.WATER_INTERCOM, r, 1f, net.lal.backrooms.Intercoms.SPEAKER, 20, false); }
            if (--waterGroanT <= 0) { waterGroanT = 1200 + r.nextInt(2400); distant(mc, LevelSounds.WATER_GROAN, r, 8, 24); }
            if (--trickleT <= 0) { trickleT = 500 + r.nextInt(900); if (st >= 2) distant(mc, LevelSounds.WATER_TRICKLE, r, 3, 12); }
            if (--fallT <= 0) { fallT = 2400 + r.nextInt(3600); if (st >= 3) distant(mc, LevelSounds.WATER_FALL, r, 8, 24); }
            return;
        }

        if (place == Place.LEVEL1) {
            RandomSource r = p.getRandom();
            if (net.lal.backrooms.level1.client.Level1Client.last().sector() == 3 && --l1DripTimer <= 0) { l1DripTimer = 100 + r.nextInt(200); distant(mc, LevelSounds.LEVEL1_DRIP, r, 3, 14); }      // every 5-15 s
            if (net.lal.backrooms.level1.client.Level1Client.last().place() != 0 || net.lal.backrooms.level1.client.Level1Client.last().sector() > 3) return;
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
        colTunnel = keep(mc, colTunnel, LevelSounds.COLLECTIVE_TUNNEL, col && colSpace == 4, 0.6f);
        colWind = keep(mc, colWind, LevelSounds.COLLECTIVE_WIND, col && colSpace == 5, 0.6f);
        colMachine = keep(mc, colMachine, LevelSounds.COLLECTIVE_MACHINE, col && colSpace == 6, 0.65f);
        if (col) {
            RandomSource r = p.getRandom();
            boolean big = colSpace == 1 || colSpace >= 5, inDark = colSpace == 3;
            if (--colDripTimer <= 0) { colDripTimer = (inDark ? 300 : 140) + r.nextInt(300); distant(mc, LevelSounds.COLLECTIVE_DRIP, r, 3, big ? 24 : 10); }
            if (--colImpactTimer <= 0) { colImpactTimer = 900 + r.nextInt(1800); if (!inDark || r.nextInt(3) == 0) distant(mc, LevelSounds.COLLECTIVE_IMPACT, r, big ? 24 : 12, big ? 48 : 24); }
            if (--colBoomTimer <= 0) { colBoomTimer = 1800 + r.nextInt(3000); if (big) distant(mc, LevelSounds.COLLECTIVE_BOOM, r, 30, 60); }
            if (--colCreakTimer <= 0) { colCreakTimer = 700 + r.nextInt(1200); distant(mc, LevelSounds.COLLECTIVE_CREAK, r, 6, 20); }
            if (--colBuildTimer <= 0) { colBuildTimer = 4800 + r.nextInt(7200); distant(mc, LevelSounds.COLLECTIVE_BUILD, r, 40, 64); }      // somebody at work, every four to ten minutes
            if (--colVentTimer <= 0) { colVentTimer = 500 + r.nextInt(900); if (!inDark) distant(mc, LevelSounds.COLLECTIVE_VENT, r, 4, 12); }
            return;
        }

        if (place == Place.POTHOLES) {
            RandomSource r = p.getRandom();
            if (p.getY() < net.lal.backrooms.potholes.Potholes.FLOOR - 14) {                                                          // under the road: water, and earth settling
                if (--gustTimer <= 0) { gustTimer = 60 + r.nextInt(180); distant(mc, LevelSounds.POTHOLES_DRIP, r, 4, 18); }
                if (--rumbleTimer <= 0) { rumbleTimer = 1200 + r.nextInt(2400); distant(mc, LevelSounds.POTHOLES_SETTLE, r, 10, 30); }
                return;
            }
            if (StormClient.last().phase() != 0) return;                                                                             // (everything goes quiet)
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
            if (--nestTimer <= 0) { nestTimer = 1200 + r.nextInt(1800); distant(mc, LevelSounds.DEN_NEST, r, 4, 10); }           // the nest shifting, every 1-2.5 minutes
            if (--cluckTimer <= 0) { cluckTimer = 900 + r.nextInt(1500); distant(mc, LevelSounds.DEN_CLUCK, r, 4, 10); }        // soft clucks to the momolings
            if (--preenTimer <= 0) { preenTimer = 1800 + r.nextInt(2400); distant(mc, LevelSounds.DEN_PREEN, r, 4, 10); }       // picking at her bare skin
            if (--breathTimer <= 0) {                                                                                             // every 2-4 minutes, right behind you
                breathTimer = 2400 + r.nextInt(2400);
                double back = Math.toRadians(p.getYRot() + 90 + 180);
                near(mc, LevelSounds.DEN_BREATH, r, Math.cos(back) * 1.2, 0.4, Math.sin(back) * 1.2);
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
            if (--millDripTimer <= 0) { millDripTimer = 500 + r.nextInt(900); distant(mc, LevelSounds.MILL_DRIP, r, 4, 14); }           // every 25-70 s
            if (--sheetTimer <= 0) { sheetTimer = 1200 + r.nextInt(2000); distant(mc, LevelSounds.MILL_SHEET, r, 12, 26); }              // every 1-2.7 min
            if (--millGustTimer <= 0) { millGustTimer = 1600 + r.nextInt(2400); distant(mc, LevelSounds.MILL_GUST, r, 14, 30); }         // every 1.3-3.3 min
            if (--pigeonTimer <= 0) { pigeonTimer = 1800 + r.nextInt(3000); distant(mc, LevelSounds.MILL_PIGEON, r, 10, 24); }          // every 1.5-4 min
            return;
        }
        if (place == Place.LEVEL0 && --ceilingT <= 0) {                       // every 5-12 min: something shifting in the ceiling, just above you
            RandomSource r = p.getRandom();
            ceilingT = 6000 + r.nextInt(8400);
            double a = r.nextDouble() * Math.PI * 2, d = 2 + r.nextInt(6);
            near(mc, LevelSounds.CEILING_SHIFT, r, Math.cos(a) * d, 4 + r.nextInt(3), Math.sin(a) * d);
        }
        if ((place == Place.LEVEL0 || place == Place.POOLROOMS) && --oneShotTimer <= 0) {
            RandomSource r = p.getRandom();
            boolean l0 = place == Place.LEVEL0;
            oneShotTimer = l0 ? 600 + r.nextInt(1200) : 100 + r.nextInt(240);
            double a = r.nextDouble() * Math.PI * 2, d = 3 + (l0 ? 10 + r.nextInt(14) : 4 + r.nextInt(12)) * .2;                     // (nearer than it seems: see distant)
            SoundEvent e = l0 ? LevelSounds.LEVEL0_WEIRD : LevelSounds.POOLROOMS_DRIP;
            near(mc, e, r, Math.cos(a) * d, l0 ? 0 : 3, Math.sin(a) * d);
        }
    }

    /** A one-off sound from a random direction, some way off. */
    /** How big the space round you is: the ceiling's height and how far you can see to each side; and whether it's lit by tubes, or dark. */
    private static int collectiveSpace(Minecraft mc, net.minecraft.client.player.LocalPlayer p) {
        var lv = mc.level;
        BlockPos at = p.blockPosition();
        int up = 0;
        while (up < 24 && lv.getBlockState(at.above(up + 1)).getCollisionShape(lv, at.above(up + 1)).isEmpty()) up++;
        int reach = 0;
        boolean steel = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int k = 0;
            while (k < 20 && lv.getBlockState(at.relative(d, k + 1).above()).getCollisionShape(lv, at.relative(d, k + 1).above()).isEmpty()) k++;
            reach += k;
            steel |= lv.getBlockState(at.relative(d, k + 1).above()).is(net.lal.backrooms.collective.CollectiveBlocks.STEEL_PLATE);
        }
        int light = lv.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at);
        if (light <= 3) return 3;
        if (at.getY() < 50) return 4;
        if (up >= 24 || at.getY() > 100 && up >= 7) return 5;
        if (steel && up >= 8) return 6;
        if (up >= 10 || reach >= 60) return 1;
        for (int k = 2; k <= 7; k++) if (lv.getBlockState(at.above(k)).is(net.lal.backrooms.collective.CollectiveBlocks.FLUORESCENT) || lv.getBlockState(at.above(k)).is(net.lal.backrooms.collective.CollectiveBlocks.STRIP_LIGHT)) return 2;
        return 0;
    }

    /** Test hook: which of the Studio's loops are on. */
    public static String studioOn() {
        StringBuilder out = new StringBuilder();
        for (Loop l : new Loop[]{studioLoop, stCold, stCarpet, stLong, stAntenna, stHiss, stBooth, stGlass, stPanels, stRig, stDeep, stDecks}) if (l != null && !l.isStopped()) out.append(l.getIdentifier()).append(' ');
        return out.toString();
    }

    /** The Studio's loops, one for the kind of room you are in, and what comes back of your footsteps there. */
    private static void studioRooms(Minecraft mc, LocalPlayer p) {
        boolean in = place == Place.STUDIO;
        var h = net.lal.backrooms.studio.client.StudioClient.here();
        boolean hush = (h.flags() & net.lal.backrooms.studio.StudioNet.HUSH) != 0, dark = (h.flags() & net.lal.backrooms.studio.StudioNet.DARK) != 0;
        boolean big = h.is(Kind.ORCHESTRA) || h.is(Kind.THEATRE) || h.is(Kind.SET) || h.is(Kind.ECHO) || h.is(Kind.LONE), cold = h.is(Kind.AIRCON);
        boolean none = h.is(Kind.MASTER), rig = h.kind() == net.lal.backrooms.studio.StudioNet.RIGGING, decks = h.is(Kind.DUPE), wide = h.is(Kind.DOCK) || h.is(Kind.LOT);
        boolean carpet = h.is(Kind.CARPET) || h.is(Kind.CHAIRS) || h.is(Kind.CLOCKS), booth = h.is(Kind.BOOTH) || h.is(Kind.DRUM) || h.is(Kind.RADIO), control = h.is(Kind.CONTROL) || h.is(Kind.COPY), tape = h.is(Kind.VHS), lng = h.is(Kind.LONG) || big, antenna = h.is(Kind.ANTENNA);
        studioLoop = keep(mc, studioLoop, LevelSounds.STUDIO_LOOP, in && !carpet && !booth && !control && !tape && !lng && !antenna && !cold && !none && !rig && !decks && !wide, 0.6f);
        stRig = keep(mc, stRig, LevelSounds.STUDIO_RIG, in && rig, 0.6f);
        stDecks = keep(mc, stDecks, LevelSounds.STUDIO_DECKS, in && decks, 0.5f);
        stDeep = keep(mc, stDeep, LevelSounds.STUDIO_DEEP, in && (h.flags() & net.lal.backrooms.studio.StudioNet.DEEP) != 0 && !none, 0.5f);
        stCold = keep(mc, stCold, LevelSounds.STUDIO_COLD, in && cold, 0.8f);
        stCarpet = keep(mc, stCarpet, LevelSounds.STUDIO_CARPET, in && carpet, 0.5f);
        stLong = keep(mc, stLong, LevelSounds.STUDIO_LONG, in && (lng || wide), 0.6f);
        stAntenna = keep(mc, stAntenna, LevelSounds.STUDIO_ANTENNA, in && antenna, 0.5f);
        stHiss = keep(mc, stHiss, LevelSounds.STUDIO_HISS, in && tape && !hush, 0.55f);
        if (stHiss != null && hush) stHiss.cut();
        stBooth = keep(mc, stBooth, LevelSounds.STUDIO_BOOTH, in && booth, 0.6f);
        stGlass = keep(mc, stGlass, LevelSounds.STUDIO_GLASS, in && control, 0.55f);
        boolean lamps = h.is(Kind.SPEAKER) || h.is(Kind.STAIR) || h.is(Kind.GREEN) || h.is(Kind.CAGE) || h.is(Kind.CLOSET) || h.is(Kind.JUNCTION) || h.is(Kind.PIANO) || h.is(Kind.STORE) || h.is(Kind.ARCHIVE) || h.is(Kind.REPAIR) || h.is(Kind.LAMPS) || h.is(Kind.FOLEY) || h.kind() == net.lal.backrooms.studio.StudioNet.HALL;
        stPanels = keep(mc, stPanels, LevelSounds.STUDIO_PANELS, in && lamps && !dark, 0.28f);
        if (stPanels != null && dark) stPanels.cut();
        double dx = p.getX() - stepX, dz = p.getZ() - stepZ, d = Math.sqrt(dx * dx + dz * dz);
        stepX = p.getX();
        stepZ = p.getZ();
        if (!in || !p.onGround() || p.isCrouching() || d > 1) return;
        strode += d;
        if (strode < 1.7) return;                                                                                // about a footstep
        strode = 0;
        RandomSource r = p.getRandom();
        if (lng) {                                                                                               // from the far end, a moment late
            float yaw = (float) Math.toRadians(p.getYRot() + 90);
            boolean alongX = Math.abs(Math.cos(yaw)) > Math.abs(Math.sin(yaw));
            double s = r.nextInt(3) == 0 ? -9 : 9;
            mc.getSoundManager().play(new SimpleSoundInstance(LevelSounds.STUDIO_STEP_LATE, SoundSource.AMBIENT, 0.4f, 0.95f + r.nextFloat() * 0.1f, r,
                    p.getX() + (alongX ? Math.signum(Math.cos(yaw)) * s : 0), p.getY() + 1, p.getZ() + (alongX ? 0 : Math.signum(Math.sin(yaw)) * s)));
        } else if (h.is(Kind.SPEAKER) || h.is(Kind.STAIR) || h.is(Kind.JUNCTION) || h.is(Kind.PIANO) || tape && !hush)
            mc.getSoundManager().play(new SimpleSoundInstance(LevelSounds.STUDIO_STEP, SoundSource.AMBIENT, tape ? 0.2f : 0.35f, 0.92f + r.nextFloat() * 0.16f, r, p.getX(), p.getY() + 2, p.getZ()));
    }

    /** Plays a sound from the nearest Studio speaker within 24 blocks (or, with none, from some way off). */
    private static boolean fromSpeaker(Minecraft mc, SoundEvent e, RandomSource r, float vol) {
        return fromBlock(mc, e, r, vol, net.lal.backrooms.studio.StudioBlocks.SPEAKER, 24, true);
    }

    public static boolean fromBlock(Minecraft mc, SoundEvent e, RandomSource r, float vol, Block want, int reach, boolean fallback) {
        BlockPos at = mc.player.blockPosition(), best = null;
        double bd = 1e9;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx += 1)
            for (int dz = -reach; dz <= reach; dz += 1)
                for (int dy = -3; dy <= 6; dy++) {
                    var b = mc.level.getBlockState(m.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz));
                    if (!b.is(want) && !(want == net.lal.backrooms.studio.StudioBlocks.SPEAKER && net.lal.backrooms.studio.StudioProps.isSpeaker(b))) continue;
                    double dd = dx * dx + dz * dz + dy * dy;
                    if (dd < bd) { bd = dd; best = m.immutable(); }
                }
        if (best == null) { if (fallback) distant(mc, e, r, 8, 24); return false; }
        mc.getSoundManager().play(new SimpleSoundInstance(e, SoundSource.AMBIENT, vol, 1f, r, best.getX() + 0.5, best.getY() + 0.5, best.getZ() + 0.5));
        return true;
    }

    /** The poolrooms' other floors: down an atrium you hear them, muffled; through a slab only a dull thud now and then, from the one over you. */
    private static void floors(Minecraft mc, RandomSource r, int area, int floor) {
        if (area < 0 || floor == 0 || area == net.lal.backrooms.pools.PoolSounds.QUIET || --poolFloorT > 0) return;
        boolean open = area == net.lal.backrooms.pools.PoolSounds.ATRIUM || area == net.lal.backrooms.pools.PoolSounds.FALLING;
        poolFloorT = open ? 300 + r.nextInt(800) : 1200 + r.nextInt(2600);                                   // every 15 to 55 s, or 1 to 3 min
        if (!open && floor <= 1) return;                                                                      // (there is nothing over the Roof)
        double a = r.nextDouble() * Math.PI * 2, d = 4 + r.nextInt(8), y = open ? (floor > 1 && r.nextBoolean() ? 30 : -30) : 14;
        SoundEvent e = !open ? net.lal.backrooms.pools.PoolSounds.OVERHEAD : switch (r.nextInt(4)) {
            case 0 -> net.lal.backrooms.pools.PoolSounds.FAR_WATER;
            case 1 -> net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE;
            default -> net.minecraft.sounds.SoundEvents.GENERIC_SPLASH;
        };
        mc.getSoundManager().play(new SimpleSoundInstance(e, net.minecraft.sounds.SoundSource.AMBIENT, open ? 2.4f : 1f, open ? 0.55f + r.nextFloat() * 0.15f : 0.9f + r.nextFloat() * 0.2f, r,
                mc.player.getX() + Math.cos(a) * d, mc.player.getY() + y, mc.player.getZ() + Math.sin(a) * d));
    }

    /** Plays one somewhere round you, {@code min} to {@code max} blocks off. Far ones are only brought nearer (a sound dies away at 16 blocks), so they stay faint but can be heard. */
    public static void distant(Minecraft mc, SoundEvent e, RandomSource r, int min, int max) {
        double a = r.nextDouble() * Math.PI * 2, d = 3 + (min + r.nextInt(max - min)) * .2;
        near(mc, e, r, Math.cos(a) * d, (r.nextInt(9) - 4) * .5, Math.sin(a) * d);
    }

    /** Plays one this far from your ears. (Minecraft wants the place in the world, not the way to it.) */
    public static SimpleSoundInstance near(Minecraft mc, SoundEvent e, RandomSource r, double x, double y, double z) {
        SimpleSoundInstance it = SimpleSoundInstance.forAmbientMood(e, r, mc.player.getX() + x, mc.player.getEyeY() + y, mc.player.getZ() + z);
        mc.getSoundManager().play(it);
        return it;
    }

    /** Starts, keeps or fades out one loop. Returns the loop to keep tracking (or null once gone). */
    public static Loop keep(Minecraft mc, Loop loop, SoundEvent event, boolean wanted, float volume) {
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
        if (level.dimension() == net.lal.backrooms.home.Home.KEY) return Place.HOME;
        if (level.dimension() == net.lal.backrooms.fun.Fun.KEY) return Place.FUN;
        if (net.lal.backrooms.pipes.PipeDreams.in(level)) return Place.PIPES;
        if (net.lal.backrooms.Strata.isLevel0Dim(level)) {                                    // the layers under Level 0 share its dimension: by how deep you are
            int layer = net.lal.backrooms.Strata.at(at.getY());
            if (layer == net.lal.backrooms.Strata.BASEMENT) return Place.BASEMENT;
            if (layer == net.lal.backrooms.Strata.OFFICES) return Place.OFFICES;
            if (layer == net.lal.backrooms.Strata.STUDIO) return at.getX() >= 300_000 ? Place.STREET : Place.STUDIO;
        }
        int ws = waterStageAt(level, at);
        if (ws > 0) { waterStage = ws; return Place.WATER; }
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

    /** Water Damage's stage (1-4) from the finishes round you, or 0 if there are none: counts each stage's own blocks in a 7x7 column. */
    public static int waterStageAt(Level level, BlockPos at) {
        int[] n = new int[5];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++)
                for (int dy = -1; dy <= 3; dy++) {
                    Block b = level.getBlockState(m.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz)).getBlock();
                    if (b == net.lal.backrooms.level0.WaterBlocks.FLOOR_WET || b == net.lal.backrooms.level0.WaterBlocks.CONCRETE_STAINED) n[4]++;
                    else if (b == net.lal.backrooms.level0.WaterBlocks.FLOOR_MOSSY || b == net.lal.backrooms.level0.WaterBlocks.MOULD_PLASTER
                            || b == net.lal.backrooms.level0.WaterBlocks.MOULD_DOTS || b == net.lal.backrooms.level0.WaterBlocks.WAINSCOT
                            || b == net.lal.backrooms.level0.WaterBlocks.CEILING_JOISTS || b == net.lal.backrooms.level0.WaterBlocks.CEILING_POPCORN) n[3]++;
                    else if (b == net.lal.backrooms.level0.WaterBlocks.FLOOR_CONCRETE || b == net.lal.backrooms.level0.WaterBlocks.PEELING) n[2]++;
                    else if (b == net.lal.backrooms.level0.WaterBlocks.FLOOR_TERRACOTTA || b == net.lal.backrooms.level0.WaterBlocks.DAMP_LOW
                            || b == net.lal.backrooms.level0.WaterBlocks.DAMP_HIGH) n[1]++;
                }
        int best = 0, bs = 0;
        for (int k = 1; k <= 4; k++) if (n[k] > bs) { bs = n[k]; best = k; }
        return bs >= 3 ? best : 0;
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
                    || s.is(BackroomsMod.FISHER_MILL_STAIRS) || s.is(BackroomsMod.FISHER_MILL_DEBRIS)
                    || s.is(BackroomsMod.FISHER_MILL_MUD) || net.lal.backrooms.fisher_mill.MillBlocks.underfoot(s))
                return true;
        }
        return false;
    }

    private static boolean isLevel0Floor(Level level, BlockPos at) {
        for (int dy = 0; dy >= -2; dy--) {
            BlockState s = level.getBlockState(at.offset(0, dy, 0));
            if (s.is(BackroomsMod.LEVEL0_CARPET) || s.is(BackroomsMod.LEVEL0_CARPET_TAN) || s.is(BackroomsMod.LEVEL0_CARPET_SLAB) || s.is(BackroomsMod.LEVEL0_CARPET_STAIRS))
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

        /** Gone at once, not faded. */
        public void cut() {
            target = 0;
            volume = 0;
        }

        @Override
        public void tick() {
            float step = 0.012f;
            volume += Math.max(-step, Math.min(step, target * net.lal.backrooms.stilllife.client.StillLifeClient.dull() - volume));
            pitch += (pitchTarget - pitch) * 0.02f;
            if (target == 0 && volume <= 0.012f) stop();
        }
    }
}
