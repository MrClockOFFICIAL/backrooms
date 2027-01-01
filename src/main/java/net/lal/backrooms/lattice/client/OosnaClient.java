package net.lal.backrooms.lattice.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.lattice.Oosna;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * The hollow wind leads to Oosna's den. The server says every two seconds how far and which way the den is; the wind rises in pitch
 * and volume as you near it, and a faint second voice of the same wind comes from the den's side, so a careful player can triangulate.
 * Far away it is nearly nothing. (Heard by no one yet: the sandbox has no audio device.)
 */
public final class OosnaClient {
    private OosnaClient() {}

    /** Beyond this, the wind has no more to say. */
    private static final float RANGE = 1500f;
    private static int distance = -1;
    private static float dx, dz;
    private static DirLoop dir;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Oosna.Scent.TYPE, (p, ctx) -> {
            distance = p.distance();
            dx = p.dx();
            dz = p.dz();
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level != null && !mc.isPaused()) for (var e : mc.level.entitiesForRendering()) if (e instanceof net.lal.backrooms.lattice.OosnaEntity o) OosnaRenderer.tick(o);
        });
    }

    public static void reset() {
        distance = -1;
        dir = null;
    }

    /** 0 far away, 1 at the den. */
    public static float closeness() {
        return distance < 0 ? 0 : Math.clamp(1f - distance / RANGE, 0f, 1f);
    }

    public static float mainVolume() {
        return 0.7f + 0.1f * closeness();
    }

    public static float mainPitch() {
        return 0.92f + 0.22f * closeness() * closeness();
    }

    public static void tick(Minecraft mc, boolean inLattice) {
        float c = closeness();
        if (inLattice && distance >= 0 && c > 0 && (dir == null || dir.isStopped() || !mc.getSoundManager().isActive(dir))) {
            dir = new DirLoop();
            mc.getSoundManager().play(dir);
        }
        if (dir != null) {
            dir.target = inLattice ? 0.04f + 0.4f * c : 0f;
            if (!inLattice && dir.isStopped()) dir = null;
        }
    }

    /** The same hollow wind, a little higher, placed eight blocks from you towards the den. */
    private static final class DirLoop extends AbstractTickableSoundInstance {
        float target;

        DirLoop() {
            super(LevelSounds.LATTICE_WIND, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.volume = 0.01f;
            this.pitch = 1.06f;
            this.looping = true;
            this.delay = 0;
            this.attenuation = SoundInstance.Attenuation.LINEAR;
        }

        @Override
        public void tick() {
            var p = Minecraft.getInstance().player;
            if (p == null) {
                stop();
                return;
            }
            x = p.getX() + dx * 8;
            y = p.getY();
            z = p.getZ() + dz * 8;
            volume += Math.max(-0.012f, Math.min(0.012f, target - volume));
            if (target == 0 && volume <= 0.012f) stop();
        }
    }
}
