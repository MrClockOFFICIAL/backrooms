package net.lal.backrooms.level1;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Tells the players who could hear it what a worker's just done (the client works out the rest). */
public final class SiteNet {
    /** Beyond this nothing a worker does is heard (blocks). */
    public static final double HEARING = 100;

    /** One sound, now. */
    public static void sound(ServerLevel L, int kind, Vec3 at, float intensity) {
        send(L, new SitePayload(kind, (float) at.x, (float) at.y, (float) at.z, 0, intensity));
    }

    public static void sound(ServerLevel L, int kind, BlockPos at, float intensity) {
        sound(L, kind, Vec3.atCenterOf(at), intensity);
    }

    /** A machine running for this many ticks (the client plays take after take until it's done). */
    public static void machine(ServerLevel L, int kind, BlockPos at, int ticks) {
        Vec3 v = Vec3.atCenterOf(at);
        send(L, new SitePayload(kind, (float) v.x, (float) v.y, (float) v.z, ticks, 1f));
    }

    private static void send(ServerLevel L, SitePayload p) {
        double r2 = HEARING * HEARING;
        for (ServerPlayer pl : L.players())
            if (pl.distanceToSqr(p.x(), p.y(), p.z()) <= r2) ServerPlayNetworking.send(pl, p);
    }

    private SiteNet() {}
}
