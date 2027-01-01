package net.lal.backrooms.achieve;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.MillPower;
import net.lal.backrooms.level94.DeathmothEntity;
import net.lal.backrooms.level94.RoboManEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The achievements' way in: the mod's own criteria, and {@link #fire}, which the code where a thing really happens calls once when it does. The achievements themselves are data
 * ({@code data/backrooms/advancement}), made with their names by {@code tools/make_achievements.py}. Nobody in creative or spectator mode earns anything here.
 */
public final class Feats {
    private Feats() {}

    public static final List<Feat> ALL = new ArrayList<>();
    public static final Feat
            /** A level, by its dimension's name; {@code offices} and {@code studio} too, which are levels inside Level 0's. */
            ENTERED_LEVEL = make("entered_level"),
            /** A place inside a level. */
            REACHED_PLACE = make("reached_place"),
            /** Through something solid: {@code shelf}, {@code wall}. */
            NOCLIPPED = make("noclipped"),
            /** {@code real}, {@code fake} (at_least: how many fakes so far), {@code front_door}, {@code untouched} (never died on the way), {@code quick} (within half an hour of coming in). */
            USED_EXIT = make("used_exit"),
            /** at_least: how many they've read. */
            READ_PAPER = make("read_paper"),
            FOUND_TAPE = make("found_tape"),
            /** By what. */
            SURVIVED_HUNT = make("survived_hunt"),
            /** {@code death} or {@code low_sanity}. */
            JUMPSCARED = make("jumpscared"),
            SANITY_CHANGED = make("sanity_changed"),
            VITAL_CHANGED = make("vital_changed"),
            /** {@code seen}, {@code stared_down}, {@code gift}, {@code trap}, {@code text}, {@code phonk}, {@code hunts} (at_least: this visit). */
            MOMO = make("momo"),
            /** {@code climbed} (at_least: steps in all), {@code turns} (at_least: whole turns this visit), {@code leapt}. */
            STAIRCASE = make("staircase"),
            /** {@code heat}, {@code party}, {@code dust_storm}, {@code thirteen}. */
            EVENT_SURVIVED = make("event_survived"),
            /** Something used, and what. */
            INTERACTED = make("interacted"),
            /** With whom: {@code settlement}, {@code partypooper}, {@code baylin} (at_least: emeralds in all). */
            TRADED = make("traded"),
            ARRESTED = make("arrested"),
            SURRENDERED = make("surrendered"),
            /** One of {@link Tally}'s numbers, and how big it is now. */
            COUNTED = make("counted"),
            /** Every one of a set (see {@link Sets}), and which set. */
            COMPLETED = make("completed"),
            /** Anything else that happened to them. */
            HAPPENED = make("happened");

    private static Feat make(String name) {
        Feat f = Registry.register(BuiltInRegistries.TRIGGER_TYPES, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name), new Feat());
        ALL.add(f);
        return f;
    }

    /** Whether what this player does counts. */
    public static boolean counts(Player p) { return anyone || !p.isCreative() && !p.isSpectator(); }
    /** Test hook: creative and spectators too. */
    public static volatile boolean anyone;

    public static void fire(Feat f, Player p, String what) { fire(f, p, what, 1); }

    public static void fire(Feat f, Player p, String what, long much) { if (p instanceof ServerPlayer s && s.connection != null && counts(s)) f.fire(s, what, much); }

    /** One more (or so many) of something, for good. */
    public static void count(Player p, String name, long more) {
        if (p instanceof ServerPlayer s && counts(s)) fire(COUNTED, s, name, Tally.of(s).add(name, more));
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % Rounds.EVERY == 0) { for (ServerPlayer p : s.getPlayerList().getPlayers()) Rounds.go(p, Rounds.EVERY); Hunts.tick(s); } });
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((p, from, to) -> {
            boolean was = BackroomsDims.isBackrooms(from), is = BackroomsDims.isBackrooms(to);
            if (was && !is) left(p);
            if (is && !was) came(p);
            Through.lost(p);
            Rounds.go(p, 0);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, by) -> { if (e instanceof ServerPlayer p) { hurt(p, by); died(p); } });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, by, base, taken, blocked) -> { if (e instanceof ServerPlayer p && taken > 0) hurt(p, by); });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { Rounds.gone(h.player); Through.lost(h.player); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { Hunts.clear(); Through.clear(); Rounds.clear(); });
    }

    /** Something got them. */
    private static void hurt(ServerPlayer p, DamageSource by) {
        Tally t = Tally.of(p);
        if (t.has("visit.overtime")) t.set("visit.overtime", 0);
        if (by.is(MillPower.DAMAGE)) fire(HAPPENED, p, "machinery");
        if (by.getEntity() instanceof RoboManEntity) fire(HAPPENED, p, "warned");                          // (it never hits anybody it hasn't warned)
        if (by.getEntity() instanceof DeathmothEntity m) m.bit = p.getUUID();
    }

    /** Whether they're looking at it, near enough, with nothing between. */
    public static boolean sees(ServerPlayer p, Entity e, double far) {
        Vec3 to = e.getBoundingBox().getCenter().subtract(p.getEyePosition());
        double d = to.length();
        return d < far && (d < 1.5 || to.scale(1 / d).dot(p.getViewVector(1)) > .6) && p.hasLineOfSight(e);
    }

    /** They've put the lights out with this switch. */
    public static void dark(Player p, BlockPos at) { if (p instanceof ServerPlayer s && counts(s)) Rounds.dark(s, at); }

    // ------------------------------------------------------------------ visits and trips

    private static void came(ServerPlayer p) {
        Tally t = Tally.of(p);
        t.endVisit();
        t.endTrip();
        t.set("trip.ticks", 0);
        if ((t.has("got_out") || earned(p, "you_got_out")) && counts(p)) fire(HAPPENED, p, "back_again");
    }

    private static void left(ServerPlayer p) { Tally t = Tally.of(p); t.endVisit(); t.endTrip(); t.endLife(); }

    public static boolean earned(ServerPlayer p, String id) {
        var a = p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static void died(ServerPlayer p) {
        Hunts.died(p);
        Through.lost(p);
        Tally t = Tally.of(p);
        t.endLife();
        if (!BackroomsDims.isBackrooms(p.level())) return;
        if (t.has("trip.ticks")) {
            if (counts(p) && t.get("trip.deaths") == 0 && t.get("trip.ticks") <= 600) fire(HAPPENED, p, "let_me_out");
            t.add("trip.deaths", 1);
        }
        t.endVisit();
    }

    /** Out by a real way out: called before they go. */
    public static void out(ServerPlayer p) {
        Tally t = Tally.of(p);
        fire(USED_EXIT, p, "real");
        if (t.has("trip.ticks")) {
            if (t.get("trip.deaths") == 0) fire(USED_EXIT, p, "untouched");
            if (t.get("trip.ticks") <= 30 * 1200) fire(USED_EXIT, p, "quick");
        }
        t.set("got_out", 1);
    }

    public static void fooled(Player p) {
        if (p instanceof ServerPlayer s && counts(s)) fire(USED_EXIT, s, "fake", Tally.of(s).add("fakes", 1));
    }
}
