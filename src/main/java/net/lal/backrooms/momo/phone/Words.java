package net.lal.backrooms.momo.phone;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Pure Java: whole-word matching that forgives case, punctuation and one wrong letter in a long word. */
public final class Words {
    private Words() {}

    /** Lowercase letters, digits and single spaces; "don't" becomes "dont", "beyoncé" "beyonce". */
    public static String squash(String raw) {
        if (raw == null) return "";
        String s = Normalizer.normalize(raw.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace("'", "").replace("’", "");
        return s.replaceAll("[^a-z0-9 ]+", " ").replaceAll(" +", " ").trim();
    }

    /** Where (which word) the phrase starts in the squashed text, or -1. {@code loose}: a word of six letters or more may be one letter off. */
    public static int find(String s, String phrase, boolean loose) {
        if (s.isEmpty() || phrase.isEmpty()) return -1;
        String[] t = s.split(" "), p = phrase.split(" ");
        for (int i = 0; i + p.length <= t.length; i++) {
            boolean ok = true;
            for (int k = 0; k < p.length && ok; k++) ok = t[i + k].equals(p[k]) || loose && p[k].length() >= 6 && t[i + k].length() >= 5 && oneOff(t[i + k], p[k]);
            if (ok) return i;
        }
        return -1;
    }

    /** One letter wrong, missing, extra, or two swapped. The first letter has to be right, and a plain plural is not a mistake. */
    static boolean oneOff(String a, String b) {
        if (a.charAt(0) != b.charAt(0) || Math.abs(a.length() - b.length()) > 1) return false;
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) i++;
        String x = a.substring(i), y = b.substring(i);
        if (x.length() == y.length()) {
            if (x.length() < 1 || x.substring(1).equals(y.substring(1))) return true;
            return x.length() >= 2 && x.charAt(0) == y.charAt(1) && x.charAt(1) == y.charAt(0) && x.substring(2).equals(y.substring(2));
        }
        return x.length() > y.length() ? x.substring(1).equals(y) : y.substring(1).equals(x);
    }

    /** Whether one of these words is within {@code far} words of the one at {@code at}. */
    static boolean near(String s, int at, List<String> words, int far) {
        String[] t = s.split(" ");
        for (int i = Math.max(0, at - far); i < Math.min(t.length, at + far + 1); i++) if (words.contains(t[i])) return true;
        return false;
    }

    /** Whether one of these words comes straight after the phrase at {@code at} ("hate you", "hate momo"). */
    static boolean after(String s, int at, String phrase, List<String> words) {
        String[] t = s.split(" ");
        int i = at + phrase.split(" ").length;
        return i < t.length && words.contains(t[i]) || at > 0 && words.contains(t[at - 1]) && !t[at - 1].equals("your") && !t[at - 1].equals("ur");
    }

    /** "not", "never" or "dont" just before it. */
    static boolean negated(String s, int at) {
        String[] t = s.split(" ");
        for (int i = Math.max(0, at - 2); i < at; i++) if (t[i].equals("not") || t[i].equals("never") || t[i].equals("dont") || t[i].equals("arent") || t[i].equals("isnt")) return true;
        return false;
    }
}
