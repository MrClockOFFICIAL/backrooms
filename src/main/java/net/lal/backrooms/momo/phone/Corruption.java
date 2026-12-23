package net.lal.backrooms.momo.phone;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Pure Java: her messages come through broken, in three steps. Decided once, when a message is sent; what has been sent never changes. */
public final class Corruption {
    private Corruption() {}

    public static final int CLEAN = 0, MILD = 1, MEDIUM = 2, HEAVY = 3;
    private static final Map<Character, Character> LIKE = Map.of('o', '0', 'l', '1', 'e', '3', 'a', '@', 's', '5', 'i', '1', 't', '7');

    /** {@code name}: a name to put in place of one word (very low sanity only), or null. {@code voice}: a transcript, which goes to [inaudible] and [static]. */
    public static String apply(String text, int step, String name, boolean voice, Random r) {
        if (step <= CLEAN || text == null || text.isBlank()) return text;
        List<String> w = new ArrayList<>(List.of(text.split(" ")));
        int n = step == MILD ? 1 + r.nextInt(2) : step == MEDIUM ? 1 + r.nextInt(2) : 2 + r.nextInt(2);
        for (int i = 0; i < n; i++) letters(w, step, r);
        if (step >= MEDIUM && w.size() > 1) {
            int i = r.nextInt(w.size());
            if (r.nextBoolean() || w.size() < 4) w.add(i, w.get(i) + (step == HEAVY && r.nextBoolean() ? " " + w.get(i) : ""));      // you you you are
            else w.remove(i);
        }
        if (step >= HEAVY && w.size() > 3) {
            int i = r.nextInt(w.size() - 1);
            java.util.Collections.swap(w, i, i + 1);
            if (r.nextInt(3) == 0) while (w.size() > 3 && r.nextInt(4) != 0) w.removeLast();                                      // cut off
            else w.add(r.nextInt(w.size() + 1), "[static]");
        }
        if (voice) for (int i = 0; i < step; i++) w.add(1 + r.nextInt(w.size()), r.nextBoolean() ? "[inaudible]" : "[static]");
        if (name != null && !name.isBlank() && !w.isEmpty()) w.set(r.nextInt(w.size()), name);
        String out = String.join(" ", w).trim();
        if (step == MILD && r.nextInt(3) == 0 && w.size() > 2) {                                                                  // the odd missing space
            int i = r.nextInt(w.size() - 1);
            String a = w.get(i) + w.get(i + 1);
            List<String> x = new ArrayList<>(w);
            x.set(i, a);
            x.remove(i + 1);
            out = String.join(" ", x);
        }
        return out.isBlank() ? text : out;
    }

    private static void letters(List<String> w, int step, Random r) {
        for (int tries = 0; tries < 12; tries++) {
            int i = r.nextInt(w.size());
            String s = w.get(i);
            if (s.length() < 3 || s.startsWith("[") || s.startsWith("{") || !s.chars().allMatch(c -> Character.isLetter(c) || c == '\'')) continue;
            int k = 1 + r.nextInt(s.length() - 2);
            if (step >= MEDIUM && r.nextBoolean()) {
                for (int q = 0; q < s.length(); q++) {
                    Character to = LIKE.get(s.charAt((k + q) % s.length()));
                    if (to != null) { int at = (k + q) % s.length(); w.set(i, s.substring(0, at) + to + s.substring(at + 1)); return; }
                }
            }
            if (r.nextBoolean() && s.charAt(k) != s.charAt(k + 1)) w.set(i, s.substring(0, k) + s.charAt(k + 1) + s.charAt(k) + s.substring(k + 2));     // wehre
            else w.set(i, s.substring(0, k) + s.charAt(k) + s.charAt(k) + s.substring(k));                                                              // commming
            return;
        }
    }

    /** Which step, from the player's sanity (0 to 100), how far she is ({@code near} blocks; -1 when she is nowhere on their level) and whether she is on another level. */
    public static int step(double sanity, double near, boolean elsewhere, double[] sanityAt, double[] nearAt) {
        int bySanity = sanity < sanityAt[2] ? HEAVY : sanity < sanityAt[1] ? MEDIUM : sanity < sanityAt[0] ? MILD : CLEAN;
        int byHer = near >= 0 && near <= nearAt[1] ? HEAVY : near >= 0 && near <= nearAt[0] ? MEDIUM : elsewhere ? MILD : CLEAN;
        return Math.max(bySanity, byHer);
    }
}
