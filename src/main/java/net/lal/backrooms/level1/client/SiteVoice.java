package net.lal.backrooms.level1.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * One take of one construction sound at one distance variant, in the world: heard from where it is (the distance and the walls are in the
 * variant and in the volume, which the director sets and this eases toward, so nothing jumps), never pitch-shifted.
 */
public final class SiteVoice extends AbstractTickableSoundInstance {
    public final String kind, variant;
    public final int take;
    private float goal;
    private final float up, down;
    private boolean ending;

    SiteVoice(SoundEvent event, String kind, int take, String variant, boolean loop, double x, double y, double z, float goal, float up, float down) {
        super(event, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.kind = kind;
        this.take = take;
        this.variant = variant;
        this.x = x;
        this.y = y;
        this.z = z;
        this.looping = loop;
        this.delay = 0;
        this.pitch = 1f;
        this.relative = false;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.goal = goal;
        this.volume = Math.max(0.0001f, goal);
        this.up = up;
        this.down = down;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    /** Always the pitch it was recorded at (the engine would multiply in the sound's own pitch, which is 1 for every take). */
    @Override
    public float getPitch() {
        return pitch;
    }

    @Override
    public void tick() {
        volume += Math.max(-down, Math.min(up, goal - volume));
        if (ending && volume <= 0.004f) stop();
    }

    void goal(float g) {
        if (!ending) goal = Math.max(0f, g);
    }

    float goal() {
        return goal;
    }

    float level() {
        return volume;
    }

    void fadeOut() {
        ending = true;
        goal = 0;
    }

    boolean ending() {
        return ending;
    }

    void halt() {
        ending = true;
        goal = 0;
        volume = 0;
        stop();
    }
}
