package net.lal.backrooms.cassette;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Where a tape's contents come from: the burner's backend. Each source says whether it can take what was typed in, and prepares
 * the tape's record. A file from the cassettes folder is burned for real. A link to Spotify, YouTube or Apple Music is only stored
 * as the tape's source: nothing is downloaded or converted from those services (their content is protected, and that's theirs to
 * decide). Where the service has a public oEmbed endpoint the track's title is looked up; otherwise it comes from the link itself or
 * what the player typed. A new kind of source is one more entry in {@link #ALL}.
 */
public final class TapeSources {
    private TapeSources() {}

    public interface Source {
        /** The service's key (file, spotify, youtube, apple_music). */
        String service();

        boolean accepts(String input);

        /** Prepares the tape: title, artist, length, the file's hash. Completed off the server thread (lookups can take a moment). */
        CompletableFuture<Cassettes.Tape> prepare(String input, String typedTitle);
    }

    /** A file in the cassettes folder, by name. */
    public static final Source FILE = new Source() {
        public String service() { return "file"; }

        public boolean accepts(String input) {
            return CassetteLibrary.byName(input) != null;
        }

        public CompletableFuture<Cassettes.Tape> prepare(String input, String typedTitle) {
            CassetteLibrary.Entry e = CassetteLibrary.byName(input);
            if (e == null) return CompletableFuture.failedFuture(new IllegalArgumentException("cassette.backrooms.err.no_file"));
            String title = typedTitle.isBlank() ? e.name().replace('_', ' ') : typedTitle;
            String artist = "";
            int dash = title.indexOf(" - ");
            if (typedTitle.isBlank() && dash > 0) {                                     // "Artist - Title.ogg"
                artist = title.substring(0, dash).trim();
                title = title.substring(dash + 3).trim();
            }
            return CompletableFuture.completedFuture(new Cassettes.Tape(Cassettes.Tape.newId(), "file", "file", e.name() + "." + e.ext(), title, artist,
                    e.hash(), e.ext(), e.size(), e.seconds(), System.currentTimeMillis()));
        }
    };

    /** A link to a track on a music service: kept as the tape's label. */
    record Link(String service, Pattern pattern, String oembed) implements Source {
        public boolean accepts(String input) {
            return pattern.matcher(input.trim()).find();
        }

        public CompletableFuture<Cassettes.Tape> prepare(String input, String typedTitle) {
            String url = input.trim();
            CompletableFuture<String[]> meta = typedTitle.isBlank() && oembed != null ? lookUp(oembed, url) : CompletableFuture.completedFuture(null);
            return meta.exceptionally(t -> null).thenApply(m -> {
                String title = !typedTitle.isBlank() ? typedTitle : m != null && m[0] != null && !m[0].isBlank() ? m[0] : fromLink(url);
                String artist = m != null && m[1] != null ? m[1] : "";
                return new Cassettes.Tape(Cassettes.Tape.newId(), "link", service, url, title, artist, "", "", 0, 0, System.currentTimeMillis());
            });
        }
    }

    public static final List<Source> ALL = List.of(FILE,
            new Link("spotify", Pattern.compile("^https?://(open\\.)?spotify\\.com/(intl-[a-z]+/)?(track|album|playlist)/[A-Za-z0-9]+"), "https://open.spotify.com/oembed?url="),
            new Link("youtube", Pattern.compile("^https?://((www|m|music)\\.)?(youtube\\.com/(watch\\?v=|shorts/)|youtu\\.be/)[A-Za-z0-9_-]{6,}"), "https://www.youtube.com/oembed?format=json&url="),
            new Link("apple_music", Pattern.compile("^https?://music\\.apple\\.com/[a-z]{2}/(album|song|playlist)/"), null));

    /** The source that takes this input, or null. */
    public static Source sourceFor(String input) {
        if (input == null || input.isBlank()) return null;
        for (Source s : ALL) if (s.accepts(input)) return s;
        return null;
    }

    /** Test hook: no network lookups. */
    public static boolean offline;

    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).followRedirects(HttpClient.Redirect.NORMAL).build();

    /** A public oEmbed lookup: the track's title and its author, if the service gives them. */
    static CompletableFuture<String[]> lookUp(String endpoint, String url) {
        if (offline) return CompletableFuture.completedFuture(null);
        HttpRequest req = HttpRequest.newBuilder(URI.create(endpoint + java.net.URLEncoder.encode(url, java.nio.charset.StandardCharsets.UTF_8)))
                .timeout(Duration.ofSeconds(5)).header("User-Agent", "Minecraft mod (cassette burner)").GET().build();
        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() != 200) return null;
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            String title = o.has("title") ? o.get("title").getAsString() : null;
            String author = o.has("author_name") ? o.get("author_name").getAsString() : null;
            return new String[]{title, author};
        });
    }

    static final Pattern SLUG = Pattern.compile("/(album|song|playlist|track)/([^/?#]+)");

    /** Something to call it when the service can't be asked: the name in the link (Apple Music's), or the service and its id. */
    static String fromLink(String url) {
        Matcher m = SLUG.matcher(url);
        if (m.find() && m.group(2).matches(".*[a-z].*-.*")) {
            String[] w = m.group(2).split("-");
            StringBuilder sb = new StringBuilder();
            for (String s : w) if (!s.isEmpty()) sb.append(sb.isEmpty() ? "" : " ").append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
            return sb.toString();
        }
        String host = URI.create(url).getHost();
        return (host == null ? "Track" : host.toLowerCase(Locale.ROOT).replace("www.", "")) + (m.find(0) ? " " + m.group(2) : "");
    }
}
