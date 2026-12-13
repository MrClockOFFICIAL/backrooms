package net.lal.backrooms.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Fisher Mill's Disease makes your vision shake: an unsteady, uneven wobble of where you're
 * looking (a slow sway, a faster tremor, and a fine jitter on top, each at odd rates so it never
 * settles into a rhythm), easing in over a couple of seconds when you catch it and out when it
 * goes, and much worse for a moment each time it hurts you. Only the view moves, not where you
 * are actually facing.
 */
public final class DiseaseShake {
    /** Degrees of shake while you have it, and on top of that each time it hurts you. */
    public static final float BASE = 1.6f, FLARE = 4.0f;
    /** Degrees of the slow, drunken sway that comes on as your sanity runs out. */
    public static final float SANITY_SWAY = 2.5f;

    private static float level, levelO, flare, flareO;

    private DiseaseShake() {}

    /** Once a client tick: ease the shake in or out, and flare it up when the disease hurts you. */
    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        levelO = level;
        flareO = flare;
        boolean sick = p != null && p.hasEffect(BackroomsMod.FISHER_MILLS_DISEASE);
        level = Mth.approach(level, sick ? 1 : 0, sick ? 0.025f : 0.04f);              // in over 2 s, out over 1.25 s
        flare = Math.max(0, flare - 0.05f);                                             // a second
        if (sick && p.hurtTime == p.hurtDuration - 1) flare = 1;
    }

    /** {yaw, pitch} to add to the camera this frame, in degrees. */
    public static float[] offset(float partialTick) {
        LocalPlayer p = Minecraft.getInstance().player;
        float l = Mth.lerp(partialTick, levelO, level), f = Mth.lerp(partialTick, flareO, flare);
        float mad = SanityHud.sway(partialTick), high = WeedClient.sway(partialTick);
        if (p == null || l <= 0 && f <= 0 && mad <= 0 && high <= 0) return new float[]{0, 0};
        float t = p.tickCount + partialTick;
        float amp = BASE * l + FLARE * f * f + SANITY_SWAY * mad + WeedClient.SWAY * high;
        float yaw = (Mth.sin(t * 0.21f) * 0.55f + Mth.sin(t * 0.67f + 1.3f) * 0.3f + Mth.sin(t * 1.93f + 2.1f) * 0.15f) * amp;
        float pitch = (Mth.sin(t * 0.17f + 0.8f) * 0.5f + Mth.sin(t * 0.83f + 2.6f) * 0.32f + Mth.sin(t * 2.31f) * 0.18f) * amp * 0.8f;
        return new float[]{yaw, pitch};
    }

    /** Test hook: how strong the shake is right now (0 to 1). */
    public static float level() {
        return level;
    }
}
