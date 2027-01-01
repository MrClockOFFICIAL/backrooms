package net.lal.backrooms.collective.client;

import net.lal.backrooms.collective.Collective;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.BlockPos;

/** The Collective's distance: grey where it's open above you, and dark where there's a ceiling. */
public final class CollectiveFog {
    private static float open = 1;
    private static long last;

    private CollectiveFog() {}

    public static void fog(FogData d) {
        Minecraft m = Minecraft.getInstance();
        if (m.level == null || m.level.dimension() != Collective.KEY) return;
        long now = System.nanoTime();
        float dt = Math.min(.1f, (now - last) / 1e9f);
        last = now;
        BlockPos at = BlockPos.containing(m.gameRenderer.mainCamera().position());
        int up = 0;
        while (up < 56 && m.level.getBlockState(at.above(up)).getCollisionShape(m.level, at.above(up)).isEmpty()) up++;
        open = Math.clamp(open + (up >= 56 ? dt : -dt) * .7f, 0, 1);
        float k = 1 - open;
        d.color.set(d.color.x + (.075f - d.color.x) * k, d.color.y + (.070f - d.color.y) * k, d.color.z + (.062f - d.color.z) * k, d.color.w);
        d.environmentalEnd = Math.min(d.environmentalEnd, 150 - 40 * k);
    }
}
