package net.lal.backrooms.pools.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.pools.PoolPayload;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.client.Minecraft;

/** The poolrooms dimension on the client: which area you're in (for the ambience). */
public final class PoolClient {
    private static PoolPayload last = new PoolPayload(0, 0);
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
}
