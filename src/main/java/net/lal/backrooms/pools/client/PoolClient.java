package net.lal.backrooms.pools.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.pools.PoolPayload;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.client.Minecraft;

/** The poolrooms dimension on the client: which area you're in (for the ambience). */
public final class PoolClient {
    private static PoolPayload last = new PoolPayload(0, 0, 0);
    private static long lastAt;

    private PoolClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(PoolPayload.TYPE, (payload, ctx) -> {
            last = payload;
            lastAt = System.currentTimeMillis();
        });
    }

    /** The area you're in, or -1 if you're not in the poolrooms dimension. */
    public static int area() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Poolrooms.KEY || System.currentTimeMillis() - lastAt > 5000) return -1;
        return last.area();
    }

    /** The fog tint of the region you are in (0: none, 1: mint), or 0 outside the poolrooms. */
    public static int tint() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Poolrooms.KEY || System.currentTimeMillis() - lastAt > 5000) return 0;
        return last.tint();
    }

    private static float dark;
    private static long darkAt;

    /** How dark the depth makes it where the camera is (0: the deck, to 0.85): what the lower floor you are on asks for, or, in a deep basin, more the deeper you are. Eases in and out. */
    public static float dark() {
        Minecraft mc = Minecraft.getInstance();
        float want = switch (tint()) {
            case 2 -> 0.4f;
            case 3 -> 0.7f;
            case 4 -> mc.player == null ? 0 : Math.clamp((float) (160 - mc.player.getEyeY()) / 36f, 0f, 0.85f);
            default -> 0f;
        };
        long now = System.currentTimeMillis();
        float dt = Math.min(0.25f, (now - darkAt) / 1000f);
        darkAt = now;
        dark += Math.clamp(want - dark, -dt * 0.6f, dt * 0.6f);
        return dark;
    }
}
