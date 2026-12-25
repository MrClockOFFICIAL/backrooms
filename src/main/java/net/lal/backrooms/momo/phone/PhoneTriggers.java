package net.lal.backrooms.momo.phone;

import java.util.Random;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.BehavioralMemory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * When she texts first. Rare and never certain: mostly just after something with her (an encounter ends), very rarely out of nowhere. It uses her mind's
 * own memory: a text stamps the same "rare" time her private events use (so the phone never makes those more frequent), and has its own cooldown.
 */
public final class PhoneTriggers {
    private PhoneTriggers() {}

    private static final Random RNG = new Random();
    /** Game ticks between her first-texts to one player (20 minutes), and the share of finished encounters that bring one. */
    static final long COOLDOWN = 24000;
    static final double AFTER_ENCOUNTER_FIRST = 0.25, AFTER_ENCOUNTER = 0.12;

    /** An encounter with her ended (called from the Director). */
    public static void afterEncounter(ServerPlayer p, String outcome) {
        if (!PhoneSupport.active() || outcome == null || outcome.startsWith("false")) return;
        PhoneState.Player me = PhoneState.get(p.level().getServer()).of(p.getUUID());
        double chance = me.revealed ? AFTER_ENCOUNTER : AFTER_ENCOUNTER_FIRST;
        if (RNG.nextDouble() >= chance) return;
        String section = !me.revealed ? "first_contact" : outcome.startsWith("walked_off") ? "when_she_walks_away" : "when_she_s_just_seen";
        textFirst(p, section);
    }

    /** Called about once a second; does its real work once a minute: the very rare text out of nowhere. */
    public static void tick(MinecraftServer s) {
        if (!PhoneSupport.active() || s.getTickCount() % 1200 != 600) return;
        MomoConfig.Phone cfg = MomoConfig.get().phone;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive() || PhoneRules.silent(p)) continue;
            PhoneState.Player me = PhoneState.get(s).of(p.getUUID());
            boolean back = PhoneRules.inBackrooms(p);
            if (!back && !(me.revealed && PhoneRules.canText(s, p))) continue;
            double chance = back ? cfg.firstTextChanceBackrooms : cfg.firstTextChanceOverworld;
            if (RNG.nextDouble() >= chance) continue;
            textFirst(p, !me.revealed ? "first_contact" : RNG.nextInt(4) == 0 ? "very_rare_very_strange" : "out_of_nowhere");
        }
    }

    /** A player tried to order something in the backrooms: about one time in three she texts about it soon after, within her cooldowns. */
    public static void afterOrderAttempt(ServerPlayer p) {
        if (!PhoneSupport.active() || RNG.nextInt(3) != 0) return;
        PhoneState.Player me = PhoneState.get(p.level().getServer()).players.get(p.getUUID().toString());
        if (me == null || !me.revealed) return;
        textFirst(p, "manny_trapeatzbeatz_and_ordering", "phone:order", 1200);
    }

    private static final java.util.Set<java.util.UUID> BASEMENT = new java.util.HashSet<>();
    private static final java.util.Set<java.util.UUID> DIED = new java.util.HashSet<>();

    /** A player died (from the game's death event). */
    public static void died(ServerPlayer p) {
        if (PhoneSupport.active()) DIED.add(p.getUUID());
    }

    /** Health, death and late night: checked every few seconds; each is rare and has its own cooldown. */
    public static void tickEvents(MinecraftServer s) {
        if (!PhoneSupport.active() || s.getTickCount() % 100 != 50) return;
        MomoConfig.Phone cfg = MomoConfig.get().phone;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            PhoneState.Player me = PhoneState.get(s).players.get(p.getUUID().toString());
            if (me == null || !me.revealed || !p.isAlive() || p.isSpectator() || !PhoneRules.canText(s, p)) continue;
            if (DIED.remove(p.getUUID()) && RNG.nextInt(100) < 20) { textFirst(p, "after_you_died", "phone:died", 6000); continue; }
            if (me.silent && s.overworld().getGameTime() - me.silentSince > 72000) net.lal.backrooms.momo.mind.Bonds.event(p, "silent_for_days", 1, 24000);
            if (PhoneReplies.where(p).contains(ReplyLogic.Place.BASEMENT)) { if (BASEMENT.add(p.getUUID())) PhoneSeasons.did(me, "basement"); }
            else BASEMENT.remove(p.getUUID());
            float hp = p.getHealth();
            if (hp <= 3 && RNG.nextInt(100) < 15) textFirst(p, "near_death", "phone:health", 6000);
            else if (hp <= 6 && RNG.nextInt(100) < 8) textFirst(p, "hurt", "phone:health", 6000);
            else if (cfg.lateNight && cfg.fourthWall.realtime && PhoneRules.inBackrooms(p)) {
                int h = java.time.LocalDateTime.now().getHour();
                if (h >= 1 && h <= 4 && RNG.nextInt(1000) < 3) textFirst(p, "late_at_night", "phone:late", 72000);
            }
            if (cfg.friendImpersonation && s.getPlayerList().getPlayerCount() > 1 && PhoneRules.inBackrooms(p) && RNG.nextDouble() < cfg.friendImpersonationChance * 5) {
                try {
                    if (MomoPhone.impersonate(p, me) != null) PhoneState.get(s).save();
                } catch (Exception e) {
                    net.lal.backrooms.BackroomsMod.LOGGER.debug("[momo phone] friend text failed: {}", e.toString());
                }
            }
        }
    }

    /** Texts the player from a section now, if her cooldown allows; stamps her mind's shared "rare" time. Returns whether a text went out. */
    public static boolean textFirst(ServerPlayer p, String section) {
        return textFirst(p, section, "phone", COOLDOWN);
    }

    public static boolean textFirst(ServerPlayer p, String section, String key, long cooldown) {
        return sendFirst(p, key, cooldown, () -> PhoneSlots.line(p, PhoneState.get(p.level().getServer()).of(p.getUUID()), section, PhoneSlots.mix(), false, false));
    }

    /** As above with the words chosen by whoever calls; they are only asked for once her cooldowns allow it. */
    static boolean sendFirst(ServerPlayer p, String key, long cooldown, java.util.function.Supplier<String> words) {
        if (PhoneRules.silent(p)) return false;
        MinecraftServer s = p.level().getServer();
        BehavioralMemory mem = BehavioralMemory.get(s);
        long now = s.overworld().getGameTime();
        PhoneState.Player me = PhoneState.get(s).of(p.getUUID());
        if (me.quietUntil > 0 || PhoneTyping.teasing(p) || PhoneCalls.ringing(p)) return false;
        if (mem.lastTime(p.getUUID(), key) != 0 && now - mem.lastTime(p.getUUID(), key) < cooldown) return false;
        if (!key.equals("phone") && mem.lastTime(p.getUUID(), "phone") != 0 && now - mem.lastTime(p.getUUID(), "phone") < 1200) return false;      // not right on top of another text
        MomoConfig.Phone cfg = MomoConfig.get().phone;
        if (me.revealed && PhoneRules.canText(s, p) && key.equals("phone")) {                       // of her own accord: now and then she only types, or rings
            String mood = PhoneReplies.moodOf(p.getUUID());
            double tease = cfg.typingTease ? cfg.typingTeaseChance * (mood.equals("watchful") || mood.equals("patient") ? 1.5 : 0.8) : 0;
            boolean did = false;
            if (RNG.nextDouble() < tease) { PhoneTyping.start(p); did = true; }
            else if (cfg.calls && RNG.nextDouble() < cfg.callChance) { PhoneCalls.later(p, 0, RNG.nextDouble() < cfg.voicemailChance); did = true; }
            if (did) {
                mem.stamp(p.getUUID(), key, now);
                mem.stamp(p.getUUID(), "rare", now);
                return true;
            }
        }
        if (me.revealed && me.herLast > me.theirLast && now - me.herLast > 12000) net.lal.backrooms.momo.mind.Bonds.event(p, "ignored_her", 1, 24000);
        String line = words.get();
        if (line == null) return false;
        String[] why = new String[1];
        String sent = PhoneSupport.text(p, line, why, false);
        if (sent == null) return false;
        if (me.revealed && RNG.nextInt(100) < 15) PhoneReplies.enqueueChain(p, 100);
        mem.stamp(p.getUUID(), key, now);
        mem.stamp(p.getUUID(), "phone", now);
        mem.stamp(p.getUUID(), "rare", now);
        return true;
    }
}
