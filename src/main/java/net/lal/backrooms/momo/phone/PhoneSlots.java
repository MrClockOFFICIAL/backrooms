package net.lal.backrooms.momo.phone;

import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.Bonds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

/**
 * Picking a line for one player and filling it in: the slots the game can fill, what the player is to her now (relationship lines), which subjects they have
 * brought up (she never does), and which sections of the second bank go with a situation of the first. A line needing a slot that can't be filled is never used.
 */
final class PhoneSlots {
    private PhoneSlots() {}

    private static final Random RNG = new Random();

    static Map<String, String> of(ServerPlayer p) {
        Map<String, String> m = new HashMap<>();
        m.put("name", LineBank.misspell(p.getGameProfile().name().toLowerCase(), RNG));
        MomoConfig.Phone c = MomoConfig.get().phone;
        if (c.fourthWall.realtime) {                                                           // the real clock of the machine the world runs on (the server's)
            LocalDateTime now = LocalDateTime.now();
            int h = now.getHour();
            m.put("realtime", (h % 12 == 0 ? 12 : h % 12) + ":" + String.format("%02d", now.getMinute()) + (h < 12 ? " am" : " pm"));
            m.put("weekday", now.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH).toLowerCase());
        }
        int deaths = p.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
        if (deaths > 0) m.put("deaths", deaths == 1 ? "once" : deaths + " times");
        ServerPlayer o = other(p), f = Bonds.favourite(p.level().getServer(), true);
        if (o != null) m.put("other", o.getGameProfile().name().toLowerCase(Locale.ROOT));
        if (f != null) m.put("fav", f == p ? "you" : f.getGameProfile().name().toLowerCase(Locale.ROOT));
        return m;
    }

    /** Another player she might talk about: the nearest on this level, else anyone here; null when they are alone. */
    static ServerPlayer other(ServerPlayer p) {
        ServerPlayer best = null;
        double at = Double.MAX_VALUE;
        for (ServerPlayer o : p.level().getServer().getPlayerList().getPlayers()) {
            if (o == p || o.isSpectator()) continue;
            double d = o.level() == p.level() ? o.distanceToSqr(p) : 1e12;
            if (best == null || d < at) { best = o; at = d; }
        }
        return best;
    }

    // ---------------------------------------------------------------- subjects they have brought up

    /** They brought this up: she may talk about it for a while. */
    static void open(PhoneState.Player me, String topic) {
        MomoConfig.Relationship c = MomoConfig.get().relationship;
        if (me.open == null) me.open = new HashMap<>();
        me.open.put(topic, new long[]{System.currentTimeMillis() + (long) (c.topicOpenMinutes * 60000), c.topicOpenMessages});
    }

    static boolean isOpen(PhoneState.Player me, String topic) {
        if (me.open == null || me.open.isEmpty()) return false;
        long[] o = me.open.get(topic);
        if (o != null && o[0] > System.currentTimeMillis() && o[1] > 0) return true;
        Topics.Topic t = Topics.get(topic);                                                    // "what music do you like" opens all her music
        return t != null && !topic.equals(t.category()) && me.open.containsKey(t.category()) && isOpen(me, t.category());
    }

    /** One of her messages has gone: every open subject has one fewer left. */
    static void spend(PhoneState.Player me) {
        if (me.open == null) return;
        long now = System.currentTimeMillis();
        me.open.values().forEach(o -> o[1]--);
        me.open.values().removeIf(o -> o[1] <= 0 || o[0] <= now);
    }

    static LineBank.Audience audience(ServerPlayer p, PhoneState.Player me) {
        return new LineBank.Audience(Bonds.type(p).id(), t -> isOpen(me, t));
    }

    private static boolean may(ServerPlayer p, LineBank.Line l) {
        return switch (l.condition()) {
            case "multiplayer" -> other(p) != null;
            case "named players only" -> MomoConfig.get().phone.namedPlayers && LineBank.get().named(p.getGameProfile().name());
            default -> false;
        };
    }

    // ---------------------------------------------------------------- which sections go together

    /** For each situation of the first bank, what the second bank and the rest of the first have for it. */
    static final Map<String, List<String>> MORE = new LinkedHashMap<>();

    private static void more(String section, String... with) {
        MORE.put(section, List.of(with));
    }

    static {
        more("hi_hello_hey", "s1", "a1", "a6", "a9", "a12", "a15", "a18");
        more("leave_me_alone", "s3");
        more("love_and_flirting", "s4");
        more("begging", "s6", "begging_and_bargaining");
        more("who_are_you", "s8", "r42");
        more("help_me", "s9");
        more("lol_haha", "s10");
        more("goodnight_bye", "s11", "a4", "her_goodbyes");
        more("are_you_real", "s12");
        more("when_you_swear_at_her", "s15");
        more("thanks_thank_you", "s16");
        more("do_you_have_a_name", "r42");
        more("can_we_be_friends_do", "ab1");
        more("are_you_going_to_kill", "ab3");
        more("hurt", "q9", "hurt_146");
        more("near_death", "q9", "near_death_149");
        more("after_you_died", "q3", "after_death");
        more("you_escaped", "q4", "escaped", "a11");
        more("hiding_and_crouching", "q5");
        more("sleeping_in_a_sleeping_bag", "q1", "y9");
        more("in_the_overworld", "q7", "x9", "in_the_overworld_145");
        more("noclipping_and_changing_levels", "q6");
        more("her_den", "q11", "x8", "her_pictures_and_den");
        more("the_bacteria", "q12", "the_bacteria_160");
        more("with_friends_nearby", "q13");
        more("using_the_phone_a_lot", "q14", "b6");
        more("the_exit_door", "q15");
        more("too_hood", "y1", "too_hood_152");
        more("reading_papers_and_diaries", "y4");
        more("her_pictures", "y5");
        more("security_cameras_and_the_research", "y6");
        more("the_rdd_and_the_way", "y7");
        more("drinking_and_eating", "y10", "q10");
        more("after_you_block_her", "y12");
        more("level_0_the_main_floor", "x1", "level_0");
        more("the_abandoned_studio", "x2", "the_studio_and_water_damage");
        more("the_basement", "x3", "the_basement_158");
        more("water_damage", "x4", "the_studio_and_water_damage");
        more("the_deep_poolrooms", "x5", "deep_poolrooms");
        more("the_parking_lot", "x6", "the_parking_lot_157");
        more("level_0_stockrooms_offices_and", "x7");
        more("ignored", "ignored_150", "b7");
        more("copying_you", "copying_you_151");
        more("first_contact", "first_contact_144");
        more("out_of_nowhere", "v", "p9", "p10", "p11", "p15", "p16", "p20", "a5", "a7", "a10", "a13", "a16", "a19", "a21", "ab5");
        // the moods, with their fresh lines
        more("watchful", "watchful_112", "p3", "p16");
        more("curious", "curious_113", "p2", "p1", "p20");
        more("deceptive", "deceptive_114", "p6", "p14", "p17");
        more("aggressive", "aggressive_115", "p8", "p12", "p19", "a20");
        more("patient", "patient_116", "p4", "p15");
        more("detached", "detached_117", "p5", "p9", "p10", "p11");
        more("investigative", "investigative_118", "p7", "p3");
    }

    /** The lines about nothing in particular for each type. */
    private static final Map<String, String[]> BY_TYPE = Map.of(
            "stranger", new String[]{"aa1", "a21"}, "friend", new String[]{"aa2", "a5", "p13"}, "pet", new String[]{"aa3", "a7", "a8", "p13"}, "rival", new String[]{"aa4", "a10"},
            "prey", new String[]{"aa5", "a13", "a14"}, "obsession", new String[]{"aa6", "a16"}, "enemy", new String[]{"aa7", "a19", "a20"});

    private static LineBank.Line pick(ServerPlayer p, PhoneState.Player me, String section, LineBank.Mix mix, boolean conditional, boolean command, Map<String, String> slots) {
        LineBank.Audience who = command ? new LineBank.Audience(Bonds.type(p).id(), t -> true) : audience(p, me);
        LineBank bank = LineBank.get();
        LineBank.Line l = bank.pick(section, mix, RNG, me.used, x -> command || conditional || may(p, x), PhoneSupport::switchOn, slots.keySet(), who);
        // a command may ask for a section that is all for another type
        return l == null && command ? bank.pick(section, mix, RNG, me.used, x -> true, PhoneSupport::switchOn, slots.keySet(), new LineBank.Audience(null, t -> true)) : l;
    }

    /** One line from a section for this player, filled in; null if there is none. {@code conditional}: whether lines with a stated condition may be used. */
    static String line(ServerPlayer p, PhoneState.Player me, String section, LineBank.Mix mix, boolean conditional, boolean command) {
        MomoConfig.Phone cfg = MomoConfig.get().phone;
        if (!command && cfg.readChats && !me.privacy && me.revealed && RNG.nextDouble() < cfg.readChatsChance) {
            try {
                String q = MomoPhone.quote(p, me);
                if (q != null) return q;
            } catch (Exception e) {
                net.lal.backrooms.BackroomsMod.LOGGER.debug("[momo phone] could not read chats: {}", e.toString());
            }
        }
        Map<String, String> slots = of(p);
        if (!command && cfg.namedPlayers && RNG.nextInt(6) == 0) {                                // the approved lines for exactly these usernames, about 1 in 6
            LineBank.Line n = LineBank.get().pickNamed(p.getGameProfile().name(), RNG, me.used, slots.keySet(), audience(p, me));
            if (n != null) return keep(LineBank.fill(n.text(), slots));
        }
        if (command) {
            LineBank.Line l = pick(p, me, section, mix, conditional, true, slots);
            return l == null ? null : filled(l, slots);
        }
        // the situation's own lines, or the ones of the second bank that go with it (more often once the player is something to her); a mood's lines, or her lines for that kind of player
        List<String> from = new ArrayList<>(MORE.getOrDefault(section, List.of()));
        String type = Bonds.type(p).id();
        java.util.Collections.shuffle(from, RNG);
        if (ReplyLogic.MOODS.contains(section) || section.equals("out_of_nowhere")) {
            String[] t = BY_TYPE.get(type);
            if (RNG.nextInt(100) < 35) from.addFirst(t[RNG.nextInt(t.length)]);
            else if (RNG.nextInt(100) < 12) from.addFirst("v");
            else if (RNG.nextInt(100) < 40) from.addFirst(section);
        } else if (RNG.nextInt(100) >= (type.equals("stranger") ? 40 : 70)) from.addFirst(section);
        from.add(section);
        for (String s : from) {
            LineBank.Line l = pick(p, me, s, mix, conditional, false, slots);
            if (l != null) return filled(l, slots);
        }
        return null;
    }

    /** A line from exactly one section, with extra slots ({topic}, {answer}, {gift}); null if it has none for this player. {@code about}: what its topic lines count as open for. */
    static String from(ServerPlayer p, PhoneState.Player me, String section, Map<String, String> extra, String... about) {
        Map<String, String> slots = of(p);
        slots.putAll(extra);
        List<String> ok = List.of(about);
        LineBank.Line l = LineBank.get().pick(section, mix(), RNG, me.used, x -> may(p, x), PhoneSupport::switchOn, slots.keySet(), new LineBank.Audience(Bonds.type(p).id(), t -> ok.contains(t) || isOpen(me, t)));
        return l == null ? null : filled(l, slots);
    }

    /** As above but unfilled, and only a line that passes {@code ok}. */
    static String pickRaw(ServerPlayer p, PhoneState.Player me, String section, java.util.Set<String> slots, java.util.function.Predicate<LineBank.Line> ok) {
        LineBank.Line l = LineBank.get().pick(section, mix(), RNG, me.used, x -> may(p, x) && ok.test(x), PhoneSupport::switchOn, slots, audience(p, me));
        return l == null ? null : l.text();
    }

    private static String filled(LineBank.Line l, Map<String, String> slots) {
        String s = LineBank.fill(l.text(), slots);
        return LineBank.get().isCustom(l.text()) || l.text().contains("6996") ? keep(s) : s;
    }

    static LineBank.Mix mix() {
        MomoConfig.Phone c = MomoConfig.get().phone;
        return new LineBank.Mix(c.mixShort, c.mixOdd, c.mixSharp);
    }

    // ---------------------------------------------------------------- messages that come through broken

    /** Lines that always arrive as they were written: the ones for named players, a player's own file, and one of hers. */
    private static final java.util.LinkedHashSet<String> KEEP = new java.util.LinkedHashSet<>();

    static synchronized String keep(String line) {
        KEEP.add(line);
        if (KEEP.size() > 200) KEEP.removeFirst();
        return line;
    }

    /** Which step her messages to this player break in right now. */
    static int step(ServerPlayer p) {
        MomoConfig.Phone c = MomoConfig.get().phone;
        double near = -1;
        boolean elsewhere = !PhoneRules.inBackrooms(p);
        for (MomoEntity m : p.level().getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(64))) near = near < 0 ? m.distanceTo(p) : Math.min(near, m.distanceTo(p));
        if (near < 0 && !elsewhere) for (ServerLevel L : p.level().getServer().getAllLevels()) {
            if (L == p.level() || L.players().isEmpty()) continue;
            if (!L.getEntities(net.lal.backrooms.momo.MomoEntities.MOMO, e -> e.isAlive()).isEmpty()) { elsewhere = true; break; }      // she's on another level, after somebody else
        }
        return Corruption.step(net.lal.backrooms.sanity.Sanity.get(p), near, elsewhere, c.corruptionSanity, c.corruptionNear);
    }

    static synchronized String corrupt(ServerPlayer p, PhoneState.Player me, String line, boolean voice) {
        MomoConfig.Phone c = MomoConfig.get().phone;
        if (!c.corruption || KEEP.contains(line) || line.contains("6996")) return line;
        int step = step(p);
        if (step == Corruption.CLEAN) return line;
        String name = null;
        if (c.corruptionName && net.lal.backrooms.sanity.Sanity.get(p) < c.corruptionNameSanity && RNG.nextInt(3) == 0) {
            name = p.getGameProfile().name().toLowerCase(Locale.ROOT);
            if (c.readChats && !me.privacy && RNG.nextInt(3) == 0) try {
                Map<String, Integer> n = new HashMap<>();
                for (MomoPhone.Quote q : MomoPhone.quotes(p, me)) n.merge(q.friend(), 1, Integer::sum);
                name = n.entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> e.getKey().toLowerCase(Locale.ROOT)).orElse(name);
            } catch (Exception ignored) {
            }
        }
        return Corruption.apply(line, step, name, voice, RNG);
    }
}
