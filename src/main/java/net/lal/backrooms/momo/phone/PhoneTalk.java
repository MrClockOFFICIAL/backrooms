package net.lal.backrooms.momo.phone;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.Bonds;
import net.minecraft.server.level.ServerPlayer;

/** What a text means to her: how it moves what she thinks of the player ({@link Bonds}), what it opens up as a subject, and the answers that need more than a situation from the first bank. */
final class PhoneTalk {
    private PhoneTalk() {}

    private static final Random RNG = new Random();

    /** Whether she is close by (kindness counts for less then, and calm for more). */
    static boolean close(ServerPlayer p) {
        return !p.level().getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(16), m -> m.isAlive()).isEmpty();
    }

    /** What the text does to her view of them. */
    static void felt(ServerPlayer p, PhoneState.Player me, Sentiment.Feel f, long now) {
        boolean near = close(p);
        Bonds.event(p, "texted", 1, 200);
        if (me.herLast > 0 && now - me.herLast < 1200 && me.theirLast < me.herLast) Bonds.event(p, "quick_reply", 1, 600);
        if (f.kind() > 0) {
            if (near) me.kindNear++;
            else me.kindFar++;
            if (fearKind(me, near)) Bonds.event(p, "kind_only_when_close", 1, 100);
            else Bonds.event(p, "kind_text", Math.min(2, 0.75 + 0.25 * f.kind()), 100);
        }
        if (f.cruel() > 0) {
            Bonds.event(p, f.atHer() ? "swore_at_her" : "cruel_text", 1, 0);
            if (++me.cruelRun >= 5) { me.cruelRun = 0; Bonds.event(p, "stream_of_insults"); }
        } else if (f.kind() > 0) me.cruelRun = 0;
        else if (me.cruelRun > 0 && RNG.nextInt(3) == 0) me.cruelRun--;
        if (f.fearful() > 0) Bonds.event(p, "fearful_text", 1, 200);
        if (f.bold() > 0) Bonds.event(p, "bold_text", 1, 200);
        else if (near && f.fearful() == 0 && f.cruel() == 0) Bonds.event(p, "calm_when_close", 1, 200);
        if (f.sorry() && f.cruel() == 0 && !near) {                                                // meant: she isn't standing there
            Bonds b = Bonds.get(p.level().getServer());
            if (Bonds.on() && b.grudge(p.getUUID(), now) > 0 && now - b.stamp(p.getUUID(), "apologised") >= 1200) {
                b.stamp(p.getUUID(), "apologised", now);
                b.appease(p.getUUID(), MomoConfig.get().relationship.grudgeApology, "said sorry", now);
            }
        }
    }

    /** Kind now that she's close, and hardly ever otherwise. */
    static boolean fearKind(PhoneState.Player me, boolean near) {
        return near && me.kindNear > 2 * me.kindFar + 1;
    }

    // ---------------------------------------------------------------- answering

    /** A line that this text in particular calls for, or null (then the first bank's situations and her mood answer it). Also opens the subjects it names. */
    static String answer(ServerPlayer p, PhoneState.Player me, Sentiment.Feel f, ReplyLogic.Reading r, String text, long now) {
        MomoConfig.Relationship c = MomoConfig.get().relationship;
        List<Topics.Hit> hits = c.mentions ? Topics.find(text, true) : List.of();
        String s = Words.squash(text);
        for (Topics.Hit h : hits) PhoneSlots.open(me, h.topic().id());
        String cat = c.mentions ? Topics.category(text) : null;
        if (cat != null) PhoneSlots.open(me, cat);
        int stance = Topics.stance(text);
        boolean phonk = false;
        Map<Topics.Hit, Integer> before = new java.util.HashMap<>();
        for (Topics.Hit h : hits) {
            before.put(h, me.stance.getOrDefault(h.topic().id(), 0));
            if (stance != 0) me.stance.put(h.topic().id(), stance);
            if (h.topic().id().equals("j34")) {
                phonk = true;
                Bonds.event(p, stance > 0 ? "likes_phonk" : "phonk_mentioned", 1, 200);
            }
        }

        String l = question(p, me, s);                                                             // asked something about herself, or the two of them
        if (l != null) return l;
        if (me.askedAt > 0) {                                                                      // she had asked them something
            boolean fresh = System.currentTimeMillis() - me.askedAt < 600000;
            String key = me.asked;
            if (fresh && !text.contains("?") && f.cruel() == 0 && s.split(" ").length <= 12 && !s.isEmpty()) {
                me.askedAt = 0;
                if (key.startsWith("gift")) return liked(p, me, text, key.substring(4));
                String a = told(s, key);
                if (!key.isEmpty() && !a.isEmpty()) me.answers.put(key, a);
                Bonds.event(p, "answered_her", 1, 600);
                if (RNG.nextInt(100) < 60 && (l = PhoneSlots.from(p, me, "b8", Map.of())) != null) return l;
            } else if (!fresh) me.askedAt = 0;
        }
        if (phonk && stance > 0 && (l = PhoneSlots.from(p, me, "j34b", Map.of(), "j34")) != null) return l;
        Topics.Hit h = Topics.strongest(hits);
        if (h != null && (phonk || RNG.nextDouble() < c.mentionReactionChance)) {
            if (phonk) h = Topics.strongest(hits.stream().filter(x -> x.topic().id().equals("j34")).toList());
            Map<String, String> said = Map.of("topic", h.said());
            if (!phonk && before.get(h) > 0 && RNG.nextInt(100) < 30 && (l = PhoneSlots.from(p, me, "w" + (1 + typeRow(p)), said, "asked")) != null) return l;      // they told her before that they like it
            if ((l = PhoneSlots.from(p, me, h.topic().id(), said, h.topic().id())) != null) return l;
        }
        if (cat != null) {
            String fav = switch (cat) { case "music" -> "o3"; case "game" -> RNG.nextInt(3) == 0 ? "l26" : "o8"; case "show" -> RNG.nextInt(3) == 0 ? "m36" : "o10"; default -> null; };
            if (fav != null && RNG.nextInt(2) == 0 && (l = PhoneSlots.from(p, me, fav, Map.of())) != null) return l;
            List<Topics.Topic> liked = new ArrayList<>();
            for (Topics.Topic t : Topics.all().values()) if (t.category().equals(cat) && t.opinion().equals("love")) liked.add(t);
            if (!liked.isEmpty() && (l = PhoneSlots.from(p, me, liked.get(RNG.nextInt(liked.size())).id(), Map.of())) != null) return l;
        }
        String asked = hits.isEmpty() && c.mentions ? Topics.askedAbout(text) : null;
        if (asked != null && r.section() == null) {                                                 // something she has never heard of
            String from = s.contains("listen to") || PhoneSlots.isOpen(me, "music") ? "j43" : RNG.nextInt(2) == 0 ? "k" : "ad";
            if ((l = PhoneSlots.from(p, me, from, Map.of("topic", asked), "asked")) != null) return l;
        }

        boolean near = close(p), grudge = Bonds.on() && Bonds.get(p.level().getServer()).grudge(p.getUUID(), now) > 0;
        if (grudge && f.sorry() && (l = PhoneSlots.from(p, me, "f2", Map.of())) != null) return l;
        if (f.sorry() && f.cruel() == 0 && (l = PhoneSlots.from(p, me, "s14", Map.of())) != null) return l;
        if (grudge && RNG.nextInt(5) == 0 && (l = PhoneSlots.from(p, me, "f1", Map.of())) != null) return l;
        String b = f.mixed() ? "b4" : f.bold() > 0 ? RNG.nextBoolean() ? "b5" : "s20" : f.cruel() > 0 ? "b2" : f.kind() > 0 && !f.sorry() ? fearKind(me, near) ? "b3" : "b1" : null;
        if (b != null && RNG.nextInt(100) < (f.mixed() ? 80 : 45) && (l = PhoneSlots.from(p, me, b, Map.of())) != null) return l;
        if (r.section() == null && f.kind() + f.cruel() + f.fearful() + f.bold() == 0 && !f.sorry()) {
            if ((l = subject(p, me, 35)) != null) return l;
            if (!me.answers.isEmpty() && RNG.nextInt(100) < 5 && (l = callback(p, me, s)) != null) return l;
            String first = Bonds.get(p.level().getServer()).of(p.getUUID()).firstGift;
            if (!first.isEmpty() && RNG.nextInt(100) < 4 && (l = PhoneSlots.pickRaw(p, me, "e4", java.util.Set.of(), x -> !x.text().contains("almond water") || first.equals("almond water"))) != null) return l;
            if (RNG.nextInt(100) < 8 && (l = ask(p, me)) != null) return l;
        }
        return null;
    }

    private static int typeRow(ServerPlayer p) {
        return switch (Bonds.type(p)) { case PET -> 1; case RIVAL -> 2; case PREY -> 3; case OBSESSION -> 4; case ENEMY -> 5; default -> 0; };
    }

    /** More about something they brought up a moment ago. */
    static String subject(ServerPlayer p, PhoneState.Player me, int percent) {
        if (me.open == null || me.open.isEmpty() || RNG.nextInt(100) >= percent) return null;
        List<String> t = new ArrayList<>(me.open.keySet());
        t.removeIf(x -> !PhoneSlots.isOpen(me, x) || Topics.get(x) == null);
        return t.isEmpty() ? null : PhoneSlots.from(p, me, t.get(RNG.nextInt(t.size())), Map.of());
    }

    private static final Pattern FAVOURITE = Pattern.compile("\\b(?:your|ur) (?:most |least )?favou?rite (\\w+)");

    /** Questions about her, and about the two of them. */
    private static String question(ServerPlayer p, PhoneState.Player me, String s) {
        if (s.matches(".*\\b(least favou?rite|what do (you|u) hate|hate (the )?most|worst thing)\\b.*")) {
            if (PhoneSlots.isOpen(me, "music") || PhoneSlots.isOpen(me, "j34") || s.contains("least favo")) PhoneSlots.open(me, "j34");      // of everything, phonk comes first
            return PhoneSlots.from(p, me, "o14", Map.of());
        }
        var m = FAVOURITE.matcher(s);
        if (m.find()) {
            String o = switch (m.group(1)) {
                case "color", "colour" -> "o1"; case "food", "snack", "meal" -> "o2"; case "song", "music", "artist", "rapper", "album" -> "o3"; case "place", "level", "room" -> "o4";
                case "person", "player", "human" -> "o5"; case "time" -> "o6"; case "animal", "pet" -> "o7"; case "game" -> "o8"; case "word" -> "o9"; case "movie", "film", "show" -> "o10";
                case "smell" -> "o11"; case "sound", "noise" -> "o12"; case "holiday" -> "o13"; default -> null; };
            if (o != null) return PhoneSlots.from(p, me, o, Map.of());
        }
        String q = asks(s, "where are you", "where r u", "where are u", "where u at", "where you at") ? "s2"
                : asks(s, "how are you", "how r u", "how are u", "hru", "how you doing", "hows it going") ? "s13"
                : asks(s, "what do you want", "what do u want", "wdyw") ? "s7"
                : asks(s, "what are you doing", "what r u doing", "what are u doing", "wyd", "what you doing") ? "s17"
                : asks(s, "can i trust you", "can i trust u", "should i trust you") ? "s18"
                : asks(s, "let me go", "let me out") ? "s19"
                : asks(s, "what are we", "are we friends", "are you my friend", "r we friends") ? "ab1"
                : asks(s, "do you like me", "do u like me", "do you love me", "do u love me", "do you hate me") ? "ab2"
                : asks(s, "are you going to kill me", "are you gonna kill me", "r u gonna kill me", "will you kill me") ? "ab3"
                : asks(s, "why do you treat me", "why are you so mean", "why are you mean", "why are you nice", "why do you hate me", "why are you like this") ? "ab4" : null;
        return q == null ? null : PhoneSlots.from(p, me, q, Map.of());
    }

    private static boolean asks(String s, String... any) {
        for (String a : any) if (Words.find(s, a, false) >= 0) return true;
        return false;
    }

    // ---------------------------------------------------------------- her questions, and what she keeps of the answers

    /** What each of her questions is about: only light things are kept (a colour, a food, a song, a pet's name); of the rest she just notices that they answered. */
    private static String keyOf(String q) {
        return q.contains("favorite color") ? "color" : q.contains("favorite food") ? "food" : q.contains("favorite song") ? "song" : q.contains("have a pet") ? "pet" : "";
    }

    static String ask(ServerPlayer p, PhoneState.Player me) {
        String l = null;
        for (int i = 0; i < 6 && l == null; i++) {
            l = PhoneSlots.from(p, me, RNG.nextInt(3) == 0 ? "u2" : "u1", Map.of());
            if (l != null && (me.answers.containsKey(keyOf(l)) || private_(l))) l = null;
        }
        if (l == null) return null;
        me.asked = keyOf(l);
        me.askedAt = System.currentTimeMillis();
        return l;
    }

    /** Questions about people in their real life: in her bank, but she doesn't ask them by herself. */
    private static boolean private_(String q) {
        return q.contains("brothers or sisters") || q.contains("best friend") || q.contains("never told anyone") || q.contains("worst thing you") || q.contains("bring one person") || q.contains("get home");
    }

    /** The answer itself out of "my favorite color is blue", "its blue", "a dog called max". */
    static String told(String s, String key) {
        String a = s.replaceAll("^(uh+|um+|hm+|well|idk|i think|probably|maybe) ", "").replaceAll("^(my |the )?(favou?rite )?(color|colour|food|song|pet|dog|cat)?s? ?(name )?(is|are) ", "")
                .replaceAll("^(its|it is|thats|i like|i love|i really like|yes|yeah|yea|yep) ", "").replaceAll("^(its|it is|i have|a|an) ", "").trim();
        if (key.equals("pet")) {
            var m = Pattern.compile("(?:called|named|name is|names) (\\w+)").matcher(s);
            if (m.find()) return m.group(1);
            if (a.split(" ").length > 2) return "";
        }
        return a.isEmpty() || a.length() > 24 || a.matches("(no|nope|nah|idk|none|nothing|what|why|yes|yeah|i dont.*|dont.*|not .*)") ? "" : a;
    }

    /** Something they told her, turned back on them. A song only when they have just named it again. */
    static String callback(ServerPlayer p, PhoneState.Player me, String s) {
        List<String> keys = new ArrayList<>(me.answers.keySet());
        java.util.Collections.shuffle(keys, RNG);
        LineBank.Section u3 = LineBank.get().section("u3");
        if (u3 == null) return null;
        for (String k : keys) {
            String a = me.answers.get(k);
            if (k.equals("song") && !s.contains(a)) continue;
            boolean pop = false;
            for (Topics.Hit h : Topics.find(a, false)) if (h.topic().pop() && !PhoneSlots.isOpen(me, h.topic().id())) pop = true;
            if (pop) continue;
            String mark = switch (k) { case "color" -> "favorite color is"; case "song" -> "i played it in the walls"; case "pet" -> "your pet is called"; default -> "last time do you still"; };
            for (LineBank.Line l : u3.lines()) if (l.text().contains(mark) && me.used.add("u3|" + a + "|" + mark)) return LineBank.fill(l.text(), Map.of("answer", a));
        }
        return null;
    }

    /** Their answer to "did you like it": {@code id} says whether the gift was a real one. */
    private static String liked(ServerPlayer p, PhoneState.Player me, String text, String id) {
        boolean no = Sentiment.has(text, "disliked_it"), yes = !no && Sentiment.has(text, "liked_it");
        if (!yes && !no) return null;
        Bonds.event(p, yes ? "liked_her_gift" : "disliked_her_gift");
        String want = yes ? "yay" : "didnt like";
        LineBank.Section h8 = LineBank.get().section("h8");
        boolean sharp = RNG.nextInt(2) == 0;
        for (LineBank.Line l : h8.lines()) if (sharp ? l.kind() == 'X' && l.text().startsWith(yes ? "good" : "ungrateful") : l.text().contains(want)) return l.text();
        return null;
    }
}
