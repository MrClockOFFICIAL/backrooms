package net.lal.backrooms.facility.client;

import java.util.HashMap;
import java.util.Map;
import net.lal.backrooms.facility.DoorSounds;
import net.lal.backrooms.facility.LampBlock;
import net.lal.backrooms.facility.LampEntity;
import net.lal.backrooms.facility.Opener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** What goes on sounding while something moves: its motor, rollers, chains or slats, as fast and as loud as it's going; and the whir of the lamps that turn, the buzz of the signs. */
public final class DoorLoops {
    private DoorLoops() {}

    private static final Map<BlockPos, Moving> MOVING = new HashMap<>();
    private static final Map<BlockPos, Lamp> LAMPS = new HashMap<>();

    /** How many doors (and shutters and frames) are being heard on their way (for the tests). */
    public static int heard() { return MOVING.size(); }

    /** Each tick something's on its way. */
    static void moving(Opener o) {
        String n = o.loop();
        if (n == null || MOVING.containsKey(o.getBlockPos()) || o.motion().speed == 0) return;
        Moving m = new Moving(DoorSounds.ALL.get(n), o);
        MOVING.put(o.getBlockPos(), m);
        Minecraft.getInstance().getSoundManager().play(m);
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { MOVING.clear(); LAMPS.clear(); return; }
        MOVING.values().removeIf(m -> m.isStopped());
        LAMPS.values().removeIf(l -> l.isStopped());
        if (mc.level.getGameTime() % 20 != 0) return;
        BlockPos at = mc.player.blockPosition();
        for (int x = at.getX() - 8 >> 4; x <= at.getX() + 8 >> 4; x++) for (int z = at.getZ() - 8 >> 4; z <= at.getZ() + 8 >> 4; z++)
            if (mc.level.getChunkSource().getChunkNow(x, z) instanceof LevelChunk c) for (var e : c.getBlockEntities().values())
                if (LAMPS.size() < 4 && e instanceof LampEntity l && l.lit() && (l.kind().beacon() || l.kind() == LampBlock.Kind.EXIT) && l.getBlockPos().closerThan(at, 8) && !LAMPS.containsKey(l.getBlockPos())) {
                    Lamp s = new Lamp(l);
                    LAMPS.put(l.getBlockPos(), s);
                    mc.getSoundManager().play(s);
                }
    }

    private static final class Moving extends AbstractTickableSoundInstance {
        final Opener o;
        final double voice;
        float through = 1;
        int age;

        Moving(SoundEvent e, Opener o) {
            super(e, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.o = o;
            voice = 1 + (Math.floorMod(Mth.getSeed(o.getBlockPos()), 1000) / 1000.0 - .5) * .05;
            looping = true;
            delay = 0;
            Vec3 c = o.middle();
            x = c.x; y = c.y; z = c.z;
            set();
            volume = Math.max(volume, .05f);
        }

        private void set() {
            double s = Math.min(1.15, Math.abs(o.motion().speed) / o.top());
            pitch = (float) ((.62 + .4 * s) * voice);
            Minecraft mc = Minecraft.getInstance();
            if (age++ % 8 == 0 && mc.player != null) through = (float) Math.pow(.45, DoorSounds.walls(mc.player.level(), o.middle(), mc.player.getEyePosition()));
            volume += ((float) (Math.min(1, s * 1.25) * o.loud()) * through - volume) * .5f;
        }

        @Override
        public boolean canStartSilent() { return true; }

        @Override
        public void tick() {
            if (o.isRemoved()) { stop(); return; }
            set();
            if (!o.motion().moving() && volume < .02f || o.motion().speed == 0 && volume < .004f) stop();
        }
    }

    private static final class Lamp extends AbstractTickableSoundInstance {
        final LampEntity l;

        Lamp(LampEntity l) {
            super(DoorSounds.ALL.get(l.kind().beacon() ? "beacon" : "sign_buzz"), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.l = l;
            looping = true;
            volume = .8f;
            pitch = 1 + (Math.floorMod(Mth.getSeed(l.getBlockPos()), 100) / 100f - .5f) * .1f;
            x = l.getBlockPos().getX() + .5; y = l.getBlockPos().getY() + .5; z = l.getBlockPos().getZ() + .5;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (l.isRemoved() || !l.lit() || mc.player == null || !l.getBlockPos().closerThan(mc.player.blockPosition(), 12)) stop();
        }
    }
}
