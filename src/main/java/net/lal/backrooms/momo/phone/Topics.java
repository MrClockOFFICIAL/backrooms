package net.lal.backrooms.momo.phone;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Pure Java: the things from the world above she has an opinion about ({@code topics.json}, made by tools/make_momo_lines.py), and finding them in a text. Her opinions never change. */
public final class Topics {
    private Topics() {}

    public record Alias(String text, List<String> near) {}
    public record Topic(String id, String name, String category, String opinion, boolean pop, List<Alias> aliases) {
        /** How strongly she feels about it. */
        int strength() {
            return switch (opinion) { case "hate" -> 5; case "love" -> 4; case "dislike" -> 3; case "like" -> 2; default -> 1; };
        }
    }
    /** A topic in a text, by the name the player used for it. */
    public record Hit(Topic topic, String said, int at) {}

    private static Map<String, Topic> all;

    public static synchronized Map<String, Topic> all() {
        if (all != null) return all;
        Map<String, Topic> m = new LinkedHashMap<>();
        try (InputStream in = Topics.class.getResourceAsStream("/data/backrooms/momo_phone/topics.json")) {
            for (JsonElement e : new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class).getAsJsonArray("topics")) {
                JsonObject o = e.getAsJsonObject();
                List<Alias> al = new ArrayList<>();
                for (JsonElement a : o.getAsJsonArray("aliases")) {
                    JsonObject ao = a.getAsJsonObject();
                    List<String> near = new ArrayList<>();
                    if (ao.has("near")) for (JsonElement n : ao.getAsJsonArray("near")) near.add(n.getAsString());
                    al.add(new Alias(ao.get("a").getAsString(), near));
                }
                m.put(o.get("id").getAsString(), new Topic(o.get("id").getAsString(), o.get("name").getAsString(), o.get("category").getAsString(), o.get("opinion").getAsString(), o.get("pop").getAsBoolean(), al));
            }
        } catch (Exception e) {
            net.lal.backrooms.BackroomsMod.LOGGER.warn("[momo phone] could not read topics.json: {}", e.toString());
        }
        return all = m;
    }

    public static Topic get(String id) {
        return all().get(id);
    }

    /** Every topic the text names. {@code loose}: long names may be one letter off (reading a player); exact for checking her own lines. */
    public static List<Hit> find(String raw, boolean loose) {
        String s = Words.squash(raw);
        List<Hit> out = new ArrayList<>();
        for (Topic t : all().values()) {
            Hit best = null;
            for (Alias a : t.aliases) {
                int at = Words.find(s, a.text, false);
                if (at < 0 && loose) at = Words.find(s, a.text, true);
                if (at < 0) continue;
                if (!a.near.isEmpty()) {
                    boolean ok = false;
                    for (String n : a.near) if (Words.find(s, n, false) >= 0) { ok = true; break; }
                    if (!ok) continue;
                }
                if (best == null || a.text.length() > best.said.length()) best = new Hit(t, a.text, at);
            }
            if (best != null) out.add(best);
        }
        return out;
    }

    /** The one she answers about: what she feels strongest about; of equals, a pop-culture one before an everyday one, then the first. */
    public static Hit strongest(List<Hit> hits) {
        Hit b = null;
        for (Hit h : hits) if (b == null || rank(h) > rank(b) || rank(h) == rank(b) && h.at < b.at) b = h;
        return b;
    }

    private static int rank(Hit h) {
        return h.topic.strength() + (h.topic.pop ? 10 : 0);
    }

    private static final Pattern MUSIC = Pattern.compile("\\b(what (kind of |type of )?(music|songs?|artists?|rappers?|bands?)|favou?rite (music|songs?|artists?|rappers?|bands?|singers?|albums?)|you listen to|do you like (music|rap|songs))\\b"),
            GAMES = Pattern.compile("\\b(what (video ?)?games|other games|favou?rite (video ?)?games?|do you play|you play (any )?games)\\b"),
            SHOWS = Pattern.compile("\\b(what (movies?|shows?|films?|anime|cartoons?)|favou?rite (movies?|shows?|films?|animes?|cartoons?)|do you (watch|like) (movies|films|shows|tv|anime))\\b"),
            MEMES = Pattern.compile("\\b((know|like|favou?rite) (any )?memes?)\\b");

    /** Which kind of thing the text asks her about ("what music do you like"), or null. */
    public static String category(String raw) {
        String s = Words.squash(raw);
        return MUSIC.matcher(s).find() ? "music" : GAMES.matcher(s).find() ? "game" : SHOWS.matcher(s).find() ? "show" : MEMES.matcher(s).find() ? "meme" : null;
    }

    private static final Pattern OPINION = Pattern.compile("\\b(?:do (?:you|u) (?:like|know|listen to|watch|play)|have (?:you|u) (?:heard of|seen|played|watched|heard)|what do (?:you|u) think (?:of|about)|(?:you|u) (?:heard of|know)|ever heard of|thoughts on)\\s+(.{2,40})$");

    /** What a "do you like X" text asks about, when it asks at all (whether or not she knows it); null otherwise. */
    public static String askedAbout(String raw) {
        Matcher m = OPINION.matcher(Words.squash(raw));
        if (!m.find()) return null;
        String x = m.group(1).replaceAll("^(the|a|an|any|my) ", "").trim();
        return x.isEmpty() || x.matches("(me|it|that|this|him|her|them|us|what|where|who|why|how|if|you|being|to|when)\\b.*") ? null : x;
    }

    private static final Pattern LIKES = Pattern.compile("\\b(i|we|im|ive been|been) (really |just |also |do |fucking |kinda )*(like|love|loved|listen|listening|play|playing|watch|watching|into|obsessed|fan)\\b|\\b(is|are) (so )?(good|goated|the best|fire|my favou?rite|great|awesome|amazing|cool)\\b|\\bmy favou?rite\\b"),
            DISLIKES = Pattern.compile("\\b(i|we) (really |do )*(hate|dislike|dont like|cant stand)\\b|\\b(is|are) (so )?(bad|trash|mid|ass|terrible|the worst|overrated|garbage|annoying)\\b");

    /** What the player says of it themselves: 1 likes, -1 dislikes, 0 nothing. */
    public static int stance(String raw) {
        String s = Words.squash(raw);
        return DISLIKES.matcher(s).find() ? -1 : LIKES.matcher(s).find() ? 1 : 0;
    }
}
