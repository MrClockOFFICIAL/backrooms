package net.lal.backrooms.momo.mind;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** What players do in the world that changes how Momo sees them ({@link Bonds}). Watched once a second; the one-off things call {@link Bonds#event} where they happen. */
public final class BondEvents {
    private BondEvents() {}

    /** Per player, not saved: where they were last second, how long they have been in the backrooms, and beside whom. */
    private static final class Watch {
        double lastDistance = -1;
        int inside, denCalm, beside;
        UUID besideWho;
    }

    private static final Map<UUID, Watch> WATCH = new HashMap<>();
    /** Set by the phone side: told when a type changes, a grudge ends, a friend should be warned, or she is jealous. Never set without the phone mod. */
    public interface Listener {
        void changed(ServerPlayer p, Bonds.Type from, Bonds.Type to);
        void forgiven(ServerPlayer p);
        boolean warn(ServerPlayer p, String danger);
        void jealous(ServerPlayer favourite, ServerPlayer friend);
        /** Something a player did that counted ({@link Bonds#event}). */
        void happened(ServerPlayer p, String key);
        /** A tape playing where she can hear it. */
        void played(ServerPlayer p, String title, String artist);
        /** A gift (see {@link net.lal.backrooms.momo.gift.Gifts}): "left", "real", "bait", "poison", "edge", "empty", "ignored", "given_away" (to {@code other}), or "to_her". */
        void gift(ServerPlayer p, String stage, net.lal.backrooms.momo.gift.Gifts.Given g, String other);
    }

    public static Listener listener;
    /** Test hook: friends warned. */
    public static int warned;

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(BondEvents::tick);
        net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents.STOP_SLEEPING.register((e, at) -> { if (e instanceof ServerPlayer p && p.getSleepTimer() >= 60) Bonds.event(p, "slept", 1, 1200); });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (e instanceof ServerPlayer p && Bonds.on()) {
                Watch w = WATCH.get(p.getUUID());
                if (w != null) w.inside = 0;
                if (src.getEntity() instanceof MomoEntity) Bonds.event(p, "caught");
                else if (p.level().dimension().identifier().getNamespace().equals("backrooms")) Bonds.event(p, "died");
            } else if (e instanceof MomolingEntity && src.getEntity() instanceof ServerPlayer p) Bonds.event(p, "momoling_killed");
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, taken, blocked) -> {
            if (!(src.getEntity() instanceof ServerPlayer p) || taken <= 0) return;
            if (e instanceof MomoEntity) Bonds.event(p, "hurt_her", 1, 20);
            else if (e instanceof MomolingEntity) Bonds.event(p, "momoling_hurt", 1, 20);
        });
    }

    public static void clear() {
        PhonkRage.clear();
        WATCH.clear();
    }

    /** How an encounter ended, as it tells her something about the player. */
    public static void ended(ServerPlayer p, String outcome) {
        if (outcome.equals("hunt_lost") || outcome.equals("lost_target") || outcome.equals("hunt_broke_off")) {
            Bonds.event(p, "escaped");
        } else if (outcome.equals("approached") || outcome.equals("held_close") || outcome.startsWith("trailed_approached") || outcome.equals("turned_away_close")
                || outcome.equals("watched_elsewhere_close") || outcome.equals("too_close")) Bonds.event(p, "walked_up_to_her");
        else if (outcome.equals("seen_stalking") || outcome.equals("held") || outcome.equals("stepped_closer")) Bonds.event(p, "stood_ground");
    }

    static void tick(MinecraftServer s) {
        PhonkRage.tick(s);
        if (!Bonds.on() || s.getTickCount() % 20 != 13) return;
        WATCH.keySet().removeIf(u -> s.getPlayerList().getPlayer(u) == null);
        Bonds all = Bonds.get(s);
        long now = Bonds.now(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            Watch w = WATCH.computeIfAbsent(p.getUUID(), k -> new Watch());
            Bonds.Bond b = all.of(p.getUUID());
            boolean inside = p.level().dimension().identifier().getNamespace().equals("backrooms");
            if (inside) {
                w.inside++;
                Bonds.foundPlace(p, p.level().dimension().identifier().getPath() + (p.level().dimension() == BackroomsDims.LEVEL0 ? net.lal.backrooms.Strata.at(p.getY()) : ""));
                all.stamp(p.getUUID(), "inside", now);
                if (w.inside % 600 == 0) Bonds.event(p, "keeps_playing");
                if (w.inside % 1800 == 0) Bonds.event(p, "survived");
            } else if (b.stamps.containsKey("inside") && now - b.stamps.get("inside") > 3 * 24000L) Bonds.event(p, b.type == Bonds.Type.PET ? "left_her" : "stayed_away", 1, 24000);
            near(p, w);
            if (s.getTickCount() % 100 == 13) {
                boolean had = b.grudge > 0;
                Bonds.Type[] ch = all.update(p.getUUID(), now);
                if (ch != null && listener != null) listener.changed(p, ch[0], ch[1]);
                if (had && b.grudge <= 0) b.stamps.put("grudge_over", now);
                if (b.grudge <= 0 && !b.grudgeWhy.isEmpty()) {                                    // she says so, once
                    b.grudgeWhy = "";
                    all.setDirty();
                    if (listener != null) listener.forgiven(p);
                }
                if (inside && b.type == Bonds.Type.FRIEND) warn(p, all, now);
                company(s, p, w, all);
            }
        }
    }

    /** With her about: running, hiding and standing still each say something. */
    private static void near(ServerPlayer p, Watch w) {
        MomoEntity her = null;
        for (MomoEntity m : p.level().getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(40), m -> m.targetPlayer() == p)) her = m;
        if (her == null) w.lastDistance = -1;
        else {
            double d = her.distanceTo(p);
            Bonds.event(p, "near_her", 1, 1200);
            if (her.brainState() == MomoState.HUNTING && w.lastDistance >= 0) {
                if (p.isSprinting()) Bonds.event(p, "ran", 1, 200);
                else if (p.isCrouching() && !her.hasLineOfSight(p)) Bonds.event(p, "hid", 1, 400);
                else if (d < w.lastDistance - 1 && her.hasLineOfSight(p) && toward(p, her)) Bonds.event(p, "stood_ground", 1, 400);
            }
            w.lastDistance = d;
        }
        // calm among her young
        boolean young = p.level().dimension() == BackroomsDims.FISHER_MILL && !p.level().getEntitiesOfClass(MomolingEntity.class, p.getBoundingBox().inflate(12), m -> !m.isAngry()).isEmpty();
        w.denCalm = young ? w.denCalm + 1 : 0;
        if (w.denCalm >= 60) { w.denCalm = 0; Bonds.event(p, "spared_momolings", 1, 24000); }
    }

    private static boolean toward(ServerPlayer p, MomoEntity m) {
        Vec3 v = p.getKnownMovement(), to = m.position().subtract(p.position());
        return v.horizontalDistanceSqr() > 0.002 && v.normalize().dot(to.normalize()) > 0.6;
    }

    /** A friend is warned of the Bacteria, the Lodger or a storm: a text if she can, else her whisper from the far side of them. */
    private static void warn(ServerPlayer p, Bonds all, long now) {
        if (now - all.stamp(p.getUUID(), "warned") < 12000) return;
        ServerLevel L = (ServerLevel) p.level();
        var box = p.getBoundingBox().inflate(32);
        net.minecraft.world.entity.Entity what = null;
        String danger = null;
        var bac = L.getEntitiesOfClass(net.lal.backrooms.bacteria.BacteriaEntity.class, box);
        if (!bac.isEmpty()) { what = bac.getFirst(); danger = "bacteria"; }
        else {
            var lod = L.getEntitiesOfClass(net.lal.backrooms.lodger.LodgerEntity.class, box);
            if (!lod.isEmpty()) { what = lod.getFirst(); danger = "lodger"; }
        }
        if (what == null || p.hasLineOfSight(what)) return;                                  // they can see it for themselves
        all.stamp(p.getUUID(), "warned", now);
        warned++;
        if (listener != null && listener.warn(p, danger)) return;
        Vec3 from = p.position().add(p.position().subtract(what.position()).normalize().scale(4)).add(0, 1.4, 0);
        Director.sound(p, from, "backrooms:entity.momo.whisper", 0.7f);
    }

    /** Her favourite keeping someone else's company: she notices them. */
    private static void company(MinecraftServer s, ServerPlayer p, Watch w, Bonds all) {
        ServerPlayer fav = Bonds.favourite(s, true);
        if (fav != p) { w.beside = 0; return; }
        ServerPlayer friend = null;
        for (ServerPlayer o : Director.othersNear(p, 10)) if (o.getUUID().equals(w.besideWho) || friend == null) friend = o;
        if (friend == null) { w.beside = 0; return; }
        if (!friend.getUUID().equals(w.besideWho)) { w.besideWho = friend.getUUID(); w.beside = 0; }
        if (++w.beside >= 60) {                                                               // five minutes side by side
            w.beside = 0;
            jealous(p, friend);
        }
    }

    public static void jealous(ServerPlayer fav, ServerPlayer friend) {
        if (!Bonds.event(friend, "friend_of_favourite", 1, 12000)) return;
        if (friend.getRandom().nextInt(3) == 0) Director.noteEncounterStart(friend);             // and now and then she turns to them instead
        if (listener != null) listener.jealous(fav, friend);
    }
}
