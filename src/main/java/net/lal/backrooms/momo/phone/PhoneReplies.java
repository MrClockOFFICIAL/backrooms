package net.lal.backrooms.momo.phone;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Strata;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.momo.mind.Director;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * What she does when a player writes to her: reads the text (ReplyLogic), notes what it costs the player (each text draws her; several close together draw her
 * a lot), checks named places against where the player really is (lies), and answers from her line bank after a delay that depends on her mood.
 */
final class PhoneReplies {
    private PhoneReplies() {}

    private record Pending(UUID player, String text, long due) {}

    private static final ArrayDeque<Pending> QUEUE = new ArrayDeque<>();
    private static final Random RNG = new Random();
    /** The mood she is in with each player (stays until she changes it, mostly). */
    private static final Map<UUID, String> MOOD = new HashMap<>();

    static void reset() {
        QUEUE.clear();
        MOOD.clear();
    }

    static String moodOf(UUID id) {
        return MOOD.computeIfAbsent(id, k -> ReplyLogic.MOODS.get(RNG.nextInt(ReplyLogic.MOODS.size())));
    }

    /** Where the player really is, as a place she would name. */
    static Set<ReplyLogic.Place> where(ServerPlayer p) {
        var dim = p.level().dimension();
        if (dim == BackroomsDims.LEVEL0) {
            return switch (Strata.at(p.getY())) {
                case Strata.STUDIO -> Set.of(ReplyLogic.Place.STUDIO, ReplyLogic.Place.DOWN);
                case Strata.BASEMENT, Strata.WATER -> Set.of(ReplyLogic.Place.BASEMENT, ReplyLogic.Place.DOWN);
                case Strata.OFFICES -> Set.of(ReplyLogic.Place.UP);
                default -> Set.of(ReplyLogic.Place.LEVEL0);
            };
        }
        if (dim == BackroomsDims.FISHER_MILL) return Set.of(ReplyLogic.Place.MILL);
        if (dim == net.lal.backrooms.pools.Poolrooms.KEY) return Set.of(ReplyLogic.Place.POOLS);
        if (dim == net.lal.backrooms.level1.Level1.KEY) return Set.of(ReplyLogic.Place.PARKING);
        if (dim == net.lal.backrooms.level94.Level94.KEY) return Set.of(ReplyLogic.Place.MOTION);
        return Set.of();
    }

    static void onPlayerText(ServerPlayer p, String text) {
        MinecraftServer s = p.level().getServer();
        PhoneState st = PhoneState.get(s);
        PhoneState.Player me = st.of(p.getUUID());
        MomoConfig.Phone cfg = MomoConfig.get().phone;
        long now = s.overworld().getGameTime();
        boolean back = PhoneRules.inBackrooms(p);
        Sentiment.Feel feel = Sentiment.read(text, me.saidFreak);
        PhoneTalk.felt(p, me, feel, now);
        me.theirLast = now;

        // what texting costs: pressure builds with each text and fades with time; it moves her next event nearer
        me.pressure = Math.max(0, me.pressure - (now - me.pressureAt) / 1200.0) + 1;
        me.pressureAt = now;
        long cost = (long) (cfg.textCostTicks * (me.pressure > 2 ? me.pressure : 0.4));        // one text: little; several: a lot
        ReplyLogic.Reading r = ReplyLogic.read(text);
        String mood = moodOf(p.getUUID());
        String section = r.section();
        boolean lie = false;

        if (r.place() != null) {                                                                   // a named place: she goes there, or does not believe it
            boolean real = where(p).contains(r.place());
            boolean direction = r.place().ordinal() >= ReplyLogic.Place.LEFT.ordinal();
            if (!real && !direction && r.place() != ReplyLogic.Place.DEN) { me.lies++; lie = true; Bonds.event(p, me.lies > cfg.liesUntilDisbelief ? "lied_badly" : "lied_well", 1, 600); }
            if (lie && me.lies > cfg.liesUntilDisbelief) { section = "trying_to_outsmart_her"; cost = Math.max(cost, cfg.textCostTicks); }   // she stops believing: comes for where they really are
            else if (lie) cost = -cfg.textCostTicks;                                                // believed: she goes the wrong way
        }
        Director.textedPressure(p, cost);
        if (r.place() != null) redirect(p, r.place(), lie, lie && me.lies > cfg.liesUntilDisbelief);
        if (PhoneSeasons.quiet(p, me, now)) {                                                      // she has gone quiet: read, and nothing
            PhoneSeasons.wrote(me, text);
            st.save();
            return;
        }
        PhoneSeasons.busy(p, me, mood, now);
        if (r.silent() && RNG.nextInt(3) > 0) { st.save(); return; }                              // a cold threat often gets nothing

        String line = PhoneTalk.answer(p, me, feel, r, text, now);
        if (line == null) line = pickLine(p, me, section, mood, r, text);
        if (line == null) { st.save(); return; }

        double scale = cfg.replyDelayScale;
        if (!back) {
            if (RNG.nextDouble() > cfg.overworldReplyChance) { st.save(); return; }              // slower and sparser out in the world above
            scale *= cfg.overworldDelayFactor;
        }
        int[] d = ReplyLogic.delay(r.swears() || r.insult() ? "aggressive" : mood);
        long due = now + (long) ((d[0] + RNG.nextInt(Math.max(1, d[1] - d[0]))) * scale);
        QUEUE.add(new Pending(p.getUUID(), line, due));
        if (section == null && RNG.nextInt(100) < 10) queueChain(p, me, due);
        st.save();
    }

    private static String pickLine(ServerPlayer p, PhoneState.Player me, String section, String mood, ReplyLogic.Reading r, String text) {
        if (section == null && RNG.nextInt(100) < 20) {                                           // an echo of what they said, sometimes changed
            String e = ReplyLogic.echo(text, RNG);
            if (!e.isEmpty()) return e;
        }
        LineBank.Mix mix = PhoneSlots.mix();
        String l = PhoneSlots.line(p, me, section != null ? section : mood, mix, false, false);
        return l != null ? l : PhoneSlots.line(p, me, mood, mix, false, false);
    }

    /**
     * She goes where the player says (or the wrong way, if it is a lie she believes): a Momo already after this player gets her last known spot for them moved there.
     * A level or place she cannot walk to from here (it is in another dimension) sends her the wrong way instead. A lie she no longer believes shows her the truth.
     */
    static void redirect(ServerPlayer p, ReplyLogic.Place place, boolean lie, boolean disbelieved) {
        net.minecraft.world.phys.Vec3 at = target(p, place, lie, disbelieved);
        long now = p.level().getGameTime();
        var box = p.getBoundingBox().inflate(96);
        for (var m : p.level().getEntitiesOfClass(net.lal.backrooms.momo.MomoEntity.class, box, e -> e.targetPlayer() == p)) m.memory.rememberPlayer(at, now);
        lastRedirect = at;
    }

    /** The last place she was sent to (a hook for tests). */
    static volatile net.minecraft.world.phys.Vec3 lastRedirect;

    static net.minecraft.world.phys.Vec3 target(ServerPlayer p, ReplyLogic.Place place, boolean lie, boolean disbelieved) {
        net.minecraft.world.phys.Vec3 here = p.position();
        if (disbelieved) return here;                                                          // she looks where they really are
        double yaw = Math.toRadians(p.getYRot());
        net.minecraft.world.phys.Vec3 fwd = new net.minecraft.world.phys.Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        net.minecraft.world.phys.Vec3 left = new net.minecraft.world.phys.Vec3(fwd.z, 0, -fwd.x);
        return switch (place) {
            case LEFT -> here.add(left.scale(24));
            case RIGHT -> here.add(left.scale(-24));
            case UP -> here.add(fwd.scale(10)).add(0, 8, 0);
            case DOWN -> here.add(fwd.scale(10)).add(0, -8, 0);
            default -> {
                if (!lie && where(p).contains(place)) yield here;                              // really there
                double a = RNG.nextDouble() * Math.PI * 2;                                       // the wrong way
                yield here.add(Math.cos(a) * 40, 0, Math.sin(a) * 40);
            }
        };
    }

    /** After a reply, now and then the rest of a short run of messages, a little apart. */
    static void queueChain(ServerPlayer p, PhoneState.Player me, long after) {
        LineBank.Audience who = PhoneSlots.audience(p, me);
        Map<String, String> slots = PhoneSlots.of(p);
        java.util.List<LineBank.Line> c = null;
        String row = switch (Bonds.type(p)) { case FRIEND -> "t1"; case PET -> "t3"; case RIVAL -> "t4"; case PREY -> "t5"; case OBSESSION -> "t6"; case ENEMY -> "t7"; default -> "t8"; };
        if (RNG.nextBoolean()) c = LineBank.get().pickChain(row, RNG, me.used, who, slots.keySet());
        if (c == null) c = LineBank.get().pickChain("message_chains", RNG, me.used, who, slots.keySet());
        if (c == null) return;
        long t = after;
        for (LineBank.Line l : c) {
            t += 40 + RNG.nextInt(160);
            QUEUE.add(new Pending(p.getUUID(), LineBank.fill(l.text(), slots), t));
        }
    }

    static void enqueueChain(ServerPlayer p, long delay) {
        PhoneState.Player me = PhoneState.get(p.level().getServer()).of(p.getUUID());
        if (me.used == null) me.used = new java.util.HashSet<>();
        queueChain(p, me, p.level().getServer().overworld().getGameTime() + delay);
    }

    /** Sends the replies that are due. Called from the poll (about once a second). */
    static void flush(MinecraftServer s) throws Exception {
        long now = s.overworld().getGameTime();
        int n = QUEUE.size();
        for (int i = 0; i < n; i++) {
            Pending pd = QUEUE.poll();
            if (pd == null) break;
            if (pd.due > now) { QUEUE.add(pd); continue; }
            ServerPlayer p = s.getPlayerList().getPlayer(pd.player);
            if (p == null) continue;
            if (PhoneRules.silent(p)) { QUEUE.add(pd); continue; }                                 // (it comes when they leave)
            if (!PhoneRules.canText(s, p)) continue;
            if (PhoneSeasons.quiet(p, PhoneState.get(s).of(pd.player), now)) continue;
            MomoPhone.send(p, pd.text);
        }
    }

    /** One more message, this many ticks from now. */
    static void enqueue(ServerPlayer p, String line, long delay) {
        if (line != null) QUEUE.add(new Pending(p.getUUID(), line, p.level().getServer().overworld().getGameTime() + delay));
    }

    static int pending() { return QUEUE.size(); }
}
