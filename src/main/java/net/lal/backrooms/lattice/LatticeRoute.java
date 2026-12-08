package net.lal.backrooms.lattice;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.dreamworld.Dreamworld;
import net.lal.backrooms.level94.Level94;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * The way in to the Lattice, tracked for each player: Overworld (the RDD portal's misfire) > The Collective > Level 0 > Fisher Mill >
 * Potholes > The Collective > Level 0 > Motion > the Dreamworld. Strict: each step is the very next level you arrive in; any other
 * arrival starts you over. Dying and reloading don't count as steps. Finish the route and you can see the black block (and be taken
 * by it); that stays true until you are taken. [DEFAULT]: a player who has finished keeps it however they wander afterwards.
 */
public final class LatticeRoute {
    private LatticeRoute() {}

    /** Steps done so far, 0 to {@link #COMPLETE}. */
    public static final AttachmentType<Integer> PROGRESS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lattice_route"), b -> b.persistent(Codec.INT).copyOnDeath());
    public static final int COMPLETE = 8;

    @SuppressWarnings("unchecked")
    private static ResourceKey<Level>[] route() {
        return new ResourceKey[]{Collective.KEY, net.lal.backrooms.BackroomsDims.LEVEL0, net.lal.backrooms.BackroomsDims.FISHER_MILL,
                net.lal.backrooms.potholes.PotholesData.DIMENSION, Collective.KEY, net.lal.backrooms.BackroomsDims.LEVEL0, Level94.KEY, Dreamworld.KEY};
    }

    /** After a death: the progress to put back, and until when (any arrival until then is the respawn, not a step). */
    private static final Map<UUID, long[]> DIED = new HashMap<>();
    private static final Map<UUID, ResourceKey<Level>> LAST = new HashMap<>();

    public static void clear() {
        DIED.clear();
        LAST.clear();
    }

    public static int progress(ServerPlayer p) {
        Integer i = p.getAttached(PROGRESS);
        return i == null ? 0 : i;
    }

    public static boolean qualified(ServerPlayer p) {
        return progress(p) >= COMPLETE;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {                      // there's no world-change event here: watch each player's dimension
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                ResourceKey<Level> now = p.level().dimension(), was = LAST.put(p.getUUID(), now);
                if (was != null && was != now) arrived(p, was, now);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (e instanceof ServerPlayer p) DIED.put(p.getUUID(), new long[]{progress(p), Long.MAX_VALUE});
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> {
            long[] d = DIED.get(newP.getUUID());
            if (d == null) return;
            newP.setAttached(PROGRESS, (int) d[0]);
            d[1] = newP.level().getGameTime() + 60;
        });
    }

    /** A step (or a misstep): the player has just arrived in {@code to} from {@code from}. */
    public static void arrived(ServerPlayer p, ResourceKey<Level> from, ResourceKey<Level> to) {
        long[] d = DIED.get(p.getUUID());
        if (d != null) {
            if (p.level().getGameTime() <= d[1]) { p.setAttached(PROGRESS, (int) d[0]); return; }
            DIED.remove(p.getUUID());
        }
        int i = progress(p);
        if (i >= COMPLETE || to == Lattice.KEY) return;
        ResourceKey<Level>[] r = route();
        if (i == 0) {
            p.setAttached(PROGRESS, from == Level.OVERWORLD && to == r[0] ? 1 : 0);
            return;
        }
        p.setAttached(PROGRESS, to == r[i] ? i + 1 : 0);
    }

    /** Taken by the black block: the route is spent. */
    public static void entered(ServerPlayer p) {
        p.setAttached(PROGRESS, 0);
    }

    /** Test and op hook: set the progress directly. */
    public static void set(ServerPlayer p, int n) {
        p.setAttached(PROGRESS, n);
    }
}
