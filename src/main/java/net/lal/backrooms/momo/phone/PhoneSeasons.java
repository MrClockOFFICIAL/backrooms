package net.lal.backrooms.momo.phone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.BehavioralMemory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Her long silences (days without a word, though she hunts as ever), and the flood of messages that ends one. */
final class PhoneSeasons {
    private PhoneSeasons() {}

    private static final Random RNG = new Random();
    /** Test hook: the messages of the last flood. */
    static List<String> lastFlood = List.of();

    static boolean quiet(ServerPlayer p, PhoneState.Player me, long now) {
        return me.quietUntil > 0;                                                                  // it ends with a flood (tick), not by itself
    }

    static void hush(ServerPlayer p, PhoneState.Player me, double days, long now) {
        me.quietFrom = now;
        me.quietUntil = now + Math.max(1, (long) (days * 24000));
        me.whileQuiet = new ArrayList<>();
        me.quietDid = new java.util.HashMap<>();
        me.busy = 0;
        PhoneTyping.stop(p);
    }

    /** They wrote into the silence. */
    static void wrote(PhoneState.Player me, String text) {
        if (me.whileQuiet.size() < 12) me.whileQuiet.add(text);
        did(me, "texted");
    }

    static void did(PhoneState.Player me, String what) {
        if (me.quietUntil > 0) me.quietDid.merge(what, 1, Integer::sum);
    }

    /** After a busy stretch she may go quiet; likelier when she is patient or detached. */
    static void busy(ServerPlayer p, PhoneState.Player me, String mood, long now) {
        MomoConfig.Phone c = MomoConfig.get().phone;
        if (!c.floods || ++me.busy < 10) return;
        double chance = c.silenceChance * (mood.equals("detached") || mood.equals("patient") ? 2 : 1);
        if (RNG.nextDouble() >= chance) return;
        hush(p, me, c.silenceDaysMin + RNG.nextDouble() * Math.max(0, c.silenceDaysMax - c.silenceDaysMin), now);
    }

    /** Once a second. */
    static void tick(MinecraftServer s) {
        long now = s.overworld().getGameTime();
        PhoneState st = PhoneState.get(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            PhoneState.Player me = st.players.get(p.getUUID().toString());
            if (me == null || !me.revealed || me.quietUntil <= 0 || now < me.quietUntil) continue;
            if (!p.isAlive() || !PhoneRules.canText(s, p)) continue;
            if (!flood(p, me)) { me.quietUntil = 0; st.save(); }                                    // she just picks up where she left off
        }
    }

    /** At most so many an hour, unless a command says so. */
    static boolean mayFlood(PhoneState.Player me) {
        int n = MomoConfig.get().phone.floodMaxPerHour;
        return n > 0 && System.currentTimeMillis() - me.floodedAt >= 3600000L / n;
    }

    static boolean flood(ServerPlayer p, PhoneState.Player me) {
        return MomoConfig.get().phone.floods && mayFlood(me) && floodNow(p, me);
    }

    static boolean floodNow(ServerPlayer p, PhoneState.Player me) {
        MomoConfig.Phone c = MomoConfig.get().phone;
        MinecraftServer s = p.level().getServer();
        int n = c.floodMin + RNG.nextInt(Math.max(1, c.floodMax - c.floodMin + 1));
        List<String> out = new ArrayList<>(), rest = new ArrayList<>();
        me.quietUntil = 0;
        String watching = watched(p, me);
        for (int i = 0; i < 3; i++) add(rest, PhoneSlots.from(p, me, "after_a_silence", Map.of()));
        List<String> theirs = new ArrayList<>(me.whileQuiet);
        Collections.shuffle(theirs, RNG);
        for (int i = 0; i < Math.min(3, theirs.size()); i++) add(rest, ReplyLogic.echo(theirs.get(i), RNG));
        LineBank.Mix fast = new LineBank.Mix(80, 15, 5);
        int hot = 1 + RNG.nextInt(2);
        String[] small = {"hi_hello_hey", "are_you_there_hello", "ignored", "watchful", "curious", "lol_haha", "very_rare_very_strange", "s1", "p1"};
        for (int guard = 0; rest.size() < n - 2 && guard < 200; guard++) {
            String l = hot > 0 ? PhoneSlots.from(p, me, RNG.nextBoolean() ? "p3" : "watchful", Map.of()) : pickFast(p, me, small[RNG.nextInt(small.length)], fast);
            if (l != null) hot--;
            add(rest, l);
        }
        Collections.shuffle(rest, RNG);
        if (watching != null) rest.add(Math.min(rest.size(), 2 + RNG.nextInt(Math.max(1, rest.size() - 1))), watching);
        add(out, PhoneSlots.from(p, me, "after_a_silence", Map.of()));
        for (String l : rest) if (out.size() < n) out.add(l);
        if (watching != null && !out.contains(watching)) out.set(out.size() - 1, watching);
        long t = 0;
        int call = c.calls && RNG.nextInt(3) > 0 ? 2 + RNG.nextInt(Math.max(1, out.size() - 3)) : -1;
        for (int i = 0; i < out.size(); i++) {
            PhoneReplies.enqueue(p, out.get(i), t);
            t += 20 + RNG.nextInt(25);
            if (i == call) { PhoneCalls.later(p, t, false); t += 130; }
        }
        lastFlood = List.copyOf(out);
        me.floodedAt = System.currentTimeMillis();
        me.whileQuiet = new ArrayList<>();
        me.quietDid = new java.util.HashMap<>();
        me.busy = 0;
        long now = s.overworld().getGameTime();
        BehavioralMemory mem = BehavioralMemory.get(s);
        mem.stamp(p.getUUID(), "phone", now + 2 * PhoneTriggers.COOLDOWN);                          // and then less than usual for a while
        mem.stamp(p.getUUID(), "rare", now);
        PhoneState.get(s).save();
        return true;
    }

    private static String pickFast(ServerPlayer p, PhoneState.Player me, String section, LineBank.Mix mix) {
        Map<String, String> slots = PhoneSlots.of(p);
        LineBank.Line l = LineBank.get().pick(section, mix, RNG, me.used, x -> false, PhoneSupport::switchOn, slots.keySet(), PhoneSlots.audience(p, me));
        return l == null ? null : LineBank.fill(l.text(), slots);
    }

    private static void add(List<String> to, String l) {
        if (l != null && !l.isBlank() && !to.contains(l)) to.add(l);
    }

    /** One line that shows she went on watching, from what they really did meanwhile; without anything of the sort, one that is true anyway. */
    static String watched(ServerPlayer p, PhoneState.Player me) {
        LineBank.Section s = LineBank.get().section("after_a_silence");
        if (s == null) return null;
        int texted = me.quietDid.getOrDefault("texted", 0), slept = me.quietDid.getOrDefault("slept", 0), basement = me.quietDid.getOrDefault("basement", 0);
        String want = basement >= 2 ? "basement twice" : slept >= 2 ? "you slept" : texted >= 2 ? "you texted me" : texted > 0 ? "i read everything you sent" : "i wasnt away";
        int n = want.equals("you slept") ? slept : texted;
        for (LineBank.Line l : s.lines()) if (l.text().contains(want)) return LineBank.fill(l.text(), Map.of("count", String.valueOf(n)));
        return null;
    }
}
