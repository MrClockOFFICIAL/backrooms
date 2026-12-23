package net.lal.backrooms.momo.phone;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Pure Java: how she reads what a player texts her (forgiving keyword matching) and how long each mood waits. No game or phone-mod classes. */
public final class ReplyLogic {
    private ReplyLogic() {}

    /** A place the player names (or a direction). {@code key} is what the game compares it to. */
    public enum Place { LEVEL0, POOLS, PARKING, BASEMENT, MILL, DEN, STUDIO, MOTION, LEFT, RIGHT, UP, DOWN }

    public record Reading(String section, Place place, boolean swears, boolean insult, boolean silent) {}

    private static final Pattern NON_TEXT = Pattern.compile("[^a-z0-9 ']");

    /** Lowercase, punctuation out, spaces squeezed: what the matching and the echo work on. */
    public static String clean(String raw) {
        if (raw == null) return "";
        String s = NON_TEXT.matcher(raw.toLowerCase(Locale.ROOT)).replaceAll(" ").replaceAll("\\s+", " ").trim();
        return s.length() > 120 ? s.substring(0, 120).trim() : s;
    }

    private static boolean has(String s, String... words) {
        String p = " " + s + " ";
        for (String w : words) if (p.contains(" " + w + " ")) return true;
        return false;
    }

    private static boolean stem(String s, String... stems) {
        for (String w : stems) if (s.contains(w)) return true;
        return false;
    }

    /** The place the text names, or null. Forgiving: "poolrooms", "pool", "the pools". */
    public static Place place(String c) {
        if (stem(c, "pool")) return Place.POOLS;
        if (stem(c, "parking", "carpark", "car park")) return Place.PARKING;
        if (stem(c, "basement")) return Place.BASEMENT;
        if (stem(c, "fisher", "mill")) return Place.MILL;
        if (stem(c, "studio", "suburb")) return Place.STUDIO;
        if (has(c, "motion") || stem(c, "dreamed", "dreamworld")) return Place.MOTION;
        if (stem(c, "your den", "ur den", "the den", " den")) return Place.DEN;
        if (stem(c, "level 0", "level0", "level zero", "yellow", "main floor")) return Place.LEVEL0;
        if (has(c, "left")) return Place.LEFT;
        if (has(c, "right")) return Place.RIGHT;
        if (has(c, "up", "upstairs")) return Place.UP;
        if (has(c, "down", "downstairs")) return Place.DOWN;
        return null;
    }

    /** Which section of her bank answers this text. The first match wins; null means "her mood's general lines". */
    public static Reading read(String raw) {
        String c = clean(raw);
        Place pl = place(c);
        boolean swears = stem(c, "fuck", "shit", "bitch", "bastard", "asshole", "cunt");
        boolean insult = swears || has(c, "stupid", "ugly", "idiot", "freak", "monster", "hate") || stem(c, "kill you", "ill kill", "i will kill", "die");
        String sec = null;
        if (c.isEmpty()) sec = "numbers_or_nonsense";
        else if (stem(c, "too hood")) sec = "too_hood";
        else if (stem(c, "momoling", "den")) sec = has(c, "den", "momolings", "momoling") ? "her_den" : null;
        if (sec == null && stem(c, "picture", "painting", "photo of you", "poster", "frame")) sec = "her_pictures";
        if (sec == null && swears) sec = "when_you_swear_at_her";
        if (sec == null && insult) sec = "insults_and_threats";
        if (sec == null && stem(c, "sorry", "please", "stop", "leave me alone", "dont hurt", "dont kill", "spare")) sec = stem(c, "leave me alone") ? "leave_me_alone" : stem(c, "stop") ? "stop_go_away" : "begging";
        if (sec == null && stem(c, "who are you", "who r u", "who is this", "whos this")) sec = "who_are_you";
        if (sec == null && stem(c, "what are you", "what r u")) sec = "what_are_you";
        if (sec == null && stem(c, "are you real", "r u real")) sec = "are_you_real";
        if (sec == null && stem(c, "get out", "way out", "exit", "escape")) sec = "how_do_i_get_out";
        if (sec == null && stem(c, "help")) sec = "help_me";
        if (sec == null && stem(c, "are you there", "hello?", "anyone")) sec = "are_you_there_hello";
        if (sec == null && stem(c, "your name")) sec = "do_you_have_a_name";
        if (sec == null && stem(c, "kill me", "going to kill", "gonna kill")) sec = "are_you_going_to_kill";
        if (sec == null && stem(c, "love you", "i love", "date", "kiss", "cute", "pretty")) sec = "love_and_flirting";
        if (sec == null && stem(c, "nice", "good girl", "thank")) sec = stem(c, "thank") ? "thanks_thank_you" : "compliments";
        if (sec == null && stem(c, "goodnight", "good night", "bye", "gtg")) sec = "goodnight_bye";
        if (sec == null && stem(c, "wtf", "omg", "what the hell")) sec = "wtf_omg_what_the_hell";
        if (sec == null && stem(c, "lol", "haha", "lmao")) sec = "lol_haha";
        if (sec == null && has(c, "hi", "hello", "hey", "yo", "sup")) sec = "hi_hello_hey";
        if (sec == null && has(c, "ok", "k", "okay")) sec = "ok_k";
        if (sec == null && has(c, "what", "huh")) sec = "what_huh";
        if (sec == null && has(c, "yes", "yeah", "yep")) sec = "yes";
        if (sec == null && has(c, "no", "nope")) sec = "no";
        if (sec == null && (stem(c, "idk", "dont know", "i dont know"))) sec = "idk_i_dont_know";
        if (sec == null && c.matches("[0-9 ]+")) sec = "numbers_or_nonsense";
        boolean silent = insult && !swears;                                              // a cold threat may get nothing
        return new Reading(sec, pl, swears, insult, silent);
    }

    /** The moods she writes in (the general lines of a mood come from the section of the same name). */
    public static final List<String> MOODS = List.of("watchful", "curious", "deceptive", "aggressive", "patient", "detached", "investigative");

    /** A reply delay range in game ticks for the mood: aggressive almost at once, patient minutes later, detached much later. */
    public static int[] delay(String mood) {
        return switch (mood) {
            case "aggressive" -> new int[]{10, 60};
            case "watchful" -> new int[]{60, 240};
            case "curious" -> new int[]{100, 400};
            case "deceptive" -> new int[]{120, 500};
            case "investigative" -> new int[]{200, 600};
            case "patient" -> new int[]{2400, 6000};
            case "detached" -> new int[]{3600, 12000};
            default -> new int[]{100, 400};
        };
    }

    /** Her echo: the player's own words, sometimes word by word, sometimes slightly changed. */
    public static String echo(String raw, java.util.Random rng) {
        String c = clean(raw);
        if (c.isEmpty()) return "";
        List<String> w = new ArrayList<>(List.of(c.split(" ")));
        int mode = rng.nextInt(4);
        if (mode == 0 || w.size() < 2) return c;                                         // as written
        if (mode == 1) return String.join(" ", w.subList(w.size() / 2, w.size()));      // the tail
        if (mode == 2) { int i = rng.nextInt(w.size()); w.set(i, w.get(i) + " " + w.get(i)); return String.join(" ", w); }
        return w.get(w.size() - 1) + "?";
    }
}
