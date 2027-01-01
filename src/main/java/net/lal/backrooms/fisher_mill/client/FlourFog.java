package net.lal.backrooms.fisher_mill.client;

import net.lal.backrooms.fisher_mill.MillRooms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.level.block.state.BlockState;

/** What the dust room does to your eyes: a few blocks of cream white, and, when it goes up, nothing but the flash. */
public final class FlourFog {
    private static float thick, flash;
    private static boolean was;
    private static long last;

    private FlourFog() {}

    public static void fog(FogData d) {
        Minecraft m = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(.1f, (now - last) / 1e9f);
        last = now;
        if (m.level == null) { thick = flash = 0; was = false; return; }
        BlockState s = m.level.getBlockState(net.minecraft.core.BlockPos.containing(m.gameRenderer.mainCamera().position()));
        boolean in = s.is(MillRooms.AIR), full = in && !s.getValue(MillRooms.THIN);
        if (was && in && !full) flash = 1;
        was = full;
        thick += Math.clamp((full ? 1 : in ? .25f : 0) - thick, -dt * 1.6f, dt * 1.6f);
        flash = Math.max(0, flash - dt * .8f);
        if (thick < .01f && flash <= 0) return;
        float end = 90 * (float) Math.pow(6 / 90.0, thick), lit = Math.min(1, thick * 1.3f);
        if (flash > 0) { end = Math.min(end, .4f + 30 * (1 - flash) * (1 - flash)); lit = Math.max(lit, Math.min(1, flash * 2)); }
        float r = .80f + .2f * flash, g = .77f + .15f * flash, b = .69f + .02f * flash;
        d.color.set(d.color.x + (r - d.color.x) * lit, d.color.y + (g - d.color.y) * lit, d.color.z + (b - d.color.z) * lit, d.color.w);
        d.environmentalStart = Math.min(d.environmentalStart, 0);
        d.renderDistanceStart = Math.min(d.renderDistanceStart, 0);
        d.environmentalEnd = Math.min(d.environmentalEnd, end);
        d.renderDistanceEnd = Math.min(d.renderDistanceEnd, end);
    }
}
