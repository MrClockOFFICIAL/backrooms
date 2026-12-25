package net.lal.backrooms.offices.client;

import net.lal.backrooms.client.LevelAmbience;
import net.lal.backrooms.offices.OfficeBlocks;
import net.lal.backrooms.offices.OfficeProps;
import net.lal.backrooms.offices.OfficeSounds;
import net.lal.backrooms.offices.Offices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * How the Office Floors sound [BRIEF 23 Dec]: the tubes' hum while there are lit ones over you (it stops when they're off), only the air in the dark, the hollow of the stairwells, the
 * machines by a server rack; the building settling now and then; and somewhere off, somebody typing, who stops when you get near.
 */
public final class OfficeAmbience {
    private OfficeAmbience() {}

    private static LevelAmbience.Loop hum, dark, stairs, machines;
    private static int look, creakT = 900, typeT = 1200, keysT;
    private static int lit, racks;
    private static boolean stair;
    private static Vec3 typist;
    /** Test hook: how often the typist has stopped because somebody came near. */
    public static volatile int hushed;

    public static void reset() {
        hum = dark = stairs = machines = null;
        typist = null;
    }

    /** What's on, for tests. */
    public static String on() {
        return (hum != null && hum.target > 0 ? "hum " : "") + (dark != null && dark.target > 0 ? "dark " : "") + (stairs != null && stairs.target > 0 ? "stairs " : "") + (machines != null && machines.target > 0 ? "machines " : "");
    }

    public static void tick(Minecraft mc, boolean here) {
        var p = mc.player;
        if (here && --look <= 0) { look = 15; space(mc); }
        hum = LevelAmbience.keep(mc, hum, OfficeSounds.HUM, here && !stair && lit > 0, lit > 5 ? .5f : .3f);
        dark = LevelAmbience.keep(mc, dark, OfficeSounds.DARK, here && !stair && lit == 0, .5f);
        stairs = LevelAmbience.keep(mc, stairs, OfficeSounds.STAIRWELL, here && stair, .5f);
        machines = LevelAmbience.keep(mc, machines, OfficeSounds.MACHINES, here && racks > 0, racks > 3 ? .8f : .45f);
        if (!here) { typist = null; return; }
        RandomSource r = p.getRandom();
        if (--creakT <= 0) {                                                                   // every 1 to 4 minutes, the building
            creakT = 1200 + r.nextInt(3600);
            double a = r.nextDouble() * Math.PI * 2, d = 6 + r.nextInt(12);
            play(mc, OfficeSounds.TILE, p.position().add(Math.cos(a) * d, 3, Math.sin(a) * d), .5f, .8f + r.nextFloat() * .2f, r);
        }
        if (typist == null) {
            if (--typeT > 0) return;
            typeT = 3000 + r.nextInt(6000);                                                     // every 2.5 to 7.5 minutes
            double a = r.nextDouble() * Math.PI * 2, d = 16 + r.nextInt(8);
            typist = p.position().add(Math.cos(a) * d, 1, Math.sin(a) * d);
            keysT = 0;
        }
        double d = typist.distanceTo(p.position());
        if (d < 10 || d > 40 || typeT < 1000 && r.nextInt(400) == 0) { if (d < 10) hushed++; typist = null; return; }
        if (--keysT <= 0) { keysT = 50 + r.nextInt(60); play(mc, OfficeSounds.KEYS, typist, 1.7f, .95f + r.nextFloat() * .1f, r); }
    }

    private static void play(Minecraft mc, SoundEvent e, Vec3 at, float v, float pitch, RandomSource r) {
        mc.getSoundManager().play(new SimpleSoundInstance(e, SoundSource.AMBIENT, v, pitch, RandomSource.create(r.nextLong()), at.x, at.y, at.z));
    }

    /** Round you: lit tubes, racks, and whether you're on the stairs. */
    private static void space(Minecraft mc) {
        BlockPos at = mc.player.blockPosition();
        int y = Offices.y(Offices.floorAt(at.getY()));
        lit = racks = 0;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            for (int up = 4; up <= 5; up++) {
                BlockState s = mc.level.getBlockState(q.set(at.getX() + x, y + up, at.getZ() + z));
                if ((s.is(OfficeBlocks.TROFFER) || s.is(OfficeBlocks.TROFFER_FLICKER)) && s.getValue(net.lal.backrooms.LightPanelBlock.LIT)) lit++;
            }
            if ("rack".equals(OfficeProps.name(mc.level.getBlockState(q.set(at.getX() + x, y + 1, at.getZ() + z))))) racks++;
        }
        stair = false;
        for (int k = 0; k < 8 && !stair; k++) stair = mc.level.getBlockState(q.set(at.getX(), at.getY() - k, at.getZ())).getBlock() instanceof net.minecraft.world.level.block.StairBlock;
    }
}
