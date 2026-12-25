package net.lal.backrooms.pools.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.pools.PoolPayload;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.client.Minecraft;

/** The poolrooms dimension on the client: which area you're in (for the ambience). */
public final class PoolClient {
    private static PoolPayload last = new PoolPayload(0, 0, 0, 0, 0);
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

    /** The kind of floor you are on (1: the Roof, to 6: the Deep), or 0. */
    public static int floor() {
        return area() < 0 ? 0 : last.floor();
    }

    /** The fog tint of the region you are in (0: none, 1: mint), or 0 outside the poolrooms. */
    public static int tint() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Poolrooms.KEY || System.currentTimeMillis() - lastAt > 5000) return 0;
        return last.tint();
    }

    private static float fog;
    private static long fogAt;
    private static boolean gas;
    private static final net.minecraft.resources.Identifier[] BLUR = new net.minecraft.resources.Identifier[4];

    static {
        for (int k = 0; k < 4; k++) BLUR[k] = net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "chlorine_" + (k + 1));
    }

    /** How much of a fog there is where you are: 0, a little while it is coming, 1 when it is here. It takes some seconds to come and go. */
    public static float fog() {
        int want = area() < 0 ? 0 : last.fog();
        long now = System.currentTimeMillis();
        float dt = Math.min(0.25f, (now - fogAt) / 1000f), to = want == 0 ? 0 : want % 2 == 1 ? 0.18f : 1;
        fogAt = now;
        if (want > 0) gas = want > 2;
        fog = area() < 0 ? 0 : fog + Math.clamp(to - fog, -dt * 0.16f, dt * 0.16f);
        return fog;
    }

    /** Whether it is the chlorine. */
    public static boolean gas() {
        return gas;
    }

    /** The blur over everything while there is chlorine in your eyes, which comes and goes, or null. Off with the game's own Distortion Effects at 0. */
    public static net.minecraft.resources.Identifier look() {
        Minecraft mc = Minecraft.getInstance();
        if (area() < 0 || last.fog() != 4 || fog < 0.6f || mc.player == null || mc.player.isCreative() || mc.player.isSpectator() || mc.options.screenEffectScale().get() <= 0 || !net.lal.backrooms.pools.PoolConfig.get().fog.blur) return null;
        double t = System.currentTimeMillis() % 100000 / 1000.0;
        return BLUR[(int) Math.clamp(Math.round(1.5 + 1.5 * Math.sin(t * 0.9) * Math.cos(t * 0.37)), 0, 3)];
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
        boolean shaft = tint() == 6;                                                     // an atrium: the top floor's light comes down it, fading with the depth
        if (area() >= 0 && last.floor() > 0) want = Math.max(want, net.lal.backrooms.pools.Floors.Kind.values()[last.floor() - 1].dark * (shaft ? 0.5f : 1));
        long now = System.currentTimeMillis();
        float dt = Math.min(0.25f, (now - darkAt) / 1000f);
        darkAt = now;
        dark += Math.clamp(want - dark, -dt * 0.6f, dt * 0.6f);
        return dark;
    }
}
