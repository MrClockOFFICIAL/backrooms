package net.lal.backrooms.momo.phone;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Pure Java: how a text feels to her, from the word lists in {@code data/backrooms/momo_phone/sentiment.json}. A text can be several things at once. */
public final class Sentiment {
    private Sentiment() {}

    /** Counts of what the text held. {@code atHer}: swearing at her, not just near her. */
    public record Feel(int kind, int cruel, boolean atHer, boolean swears, int fearful, int bold, boolean sorry, boolean goodnight) {
        public boolean mixed() {
            return kind > 0 && cruel > 0;
        }
    }

    private static Map<String, List<String>> lists;

    static synchronized Map<String, List<String>> lists() {
        if (lists != null) return lists;
        Map<String, List<String>> m = new HashMap<>();
        try (InputStream in = Sentiment.class.getResourceAsStream("/data/backrooms/momo_phone/sentiment.json")) {
            JsonObject o = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
            for (var e : o.entrySet()) if (e.getValue().isJsonArray()) {
                List<String> l = new ArrayList<>();
                for (JsonElement x : e.getValue().getAsJsonArray()) l.add(e.getKey().endsWith("symbols") ? x.getAsString() : Words.squash(x.getAsString()));
                m.put(e.getKey(), l);
            }
        } catch (Exception e) {
            net.lal.backrooms.BackroomsMod.LOGGER.warn("[momo phone] could not read sentiment.json: {}", e.toString());
        }
        return lists = m;
    }

    static List<String> list(String name) {
        return lists().getOrDefault(name, List.of());
    }

    public static boolean has(String raw, String list) {
        String s = Words.squash(raw);
        for (String w : list(list)) if (Words.find(s, w, true) >= 0) return true;
        return false;
    }

    /** {@code sheSaidFreak}: "freak" is no insult once she has used the word herself. */
    public static Feel read(String raw, boolean sheSaidFreak) {
        String s = Words.squash(raw), low = raw == null ? "" : raw.toLowerCase(Locale.ROOT);
        boolean always = false;
        for (String w : list("always_at_her")) if (Words.find(s, w, false) >= 0) always = true;
        int kind = 0, cruel = 0, fear = 0, bold = 0;
        for (String w : list("kind")) {
            int at = Words.find(s, w, true);
            if (at < 0 || Words.negated(s, at)) continue;
            if (w.equals("please") && Words.find(s, "please stop", false) >= 0) continue;
            if (w.equals("nice") && !Words.near(s, at, list("about_her"), 4)) continue;
            kind++;
        }
        for (String w : list("kind_symbols")) if (low.contains(w)) kind++;
        for (String w : list("cruel")) {
            int at = Words.find(s, w, true);
            if (at < 0 || Words.negated(s, at) || w.equals("freak") && sheSaidFreak) continue;
            boolean her = always || list("always_at_her").contains(w) || Words.near(s, at, list("about_her"), 4);
            boolean other = false;
            for (String o : list("about_other")) if (Words.find(s, o, false) >= 0) other = true;
            if (her && !(other && !always && !Words.after(s, at, w, list("about_her")))) cruel++;                 // "i hate this place" is not about her, "i hate you" is
            else if (!her && !other && s.split(" ").length <= 2) cruel++;                                          // "ugly", on its own
        }
        boolean swears = false;
        for (String w : list("swears")) if (Words.find(s, w, false) >= 0) swears = true;
        if (always && cruel == 0) cruel = 1;
        for (String w : list("fearful")) if (Words.find(s, w, true) >= 0) fear++;
        for (String w : list("bold")) if (Words.find(s, w, true) >= 0) bold++;
        if (bold > 0) fear = 0;                                                                                     // "im not scared" is not fear
        return new Feel(kind, cruel, always, swears, fear, bold, has(raw, "sorry"), has(raw, "goodnight"));
    }
}
