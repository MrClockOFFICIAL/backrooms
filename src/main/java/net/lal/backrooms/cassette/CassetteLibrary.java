package net.lal.backrooms.cassette;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/**
 * The cassettes folder: audio files (.ogg, .mp3, .wav) put in {@code backrooms_cassettes} in the game folder (a server's own folder
 * in multiplayer) can be burned onto tapes. Files are known by their content hash, so a tape keeps playing what was burned onto it
 * even if the file is renamed, and players fetch each file from the server once and keep it.
 */
public final class CassetteLibrary {
    private CassetteLibrary() {}

    public static final String FOLDER = "backrooms_cassettes";
    /** The largest file that can be burned (it has to be sent to every player who hears it). */
    public static final long MAX_BYTES = 12L * 1024 * 1024;
    public static final List<String> EXTENSIONS = List.of("ogg", "mp3", "wav");

    /** A file in the folder. */
    public record Entry(String name, String ext, long size, String hash, int seconds, Path path) {}

    private static List<Entry> entries = List.of();
    private static long scanned = -1;
    private static final Map<String, Entry> BY_HASH = new HashMap<>();
    /** Test hook: another folder to use. */
    public static Path override;

    public static Path folder() {
        return override != null ? override : FabricLoader.getInstance().getGameDir().resolve(FOLDER);
    }

    public static void init() {
        try {
            Files.createDirectories(folder());
            Path readme = folder().resolve("README.txt");
            if (!Files.exists(readme)) Files.writeString(readme, """
                    Put audio files here (.ogg, .mp3 or .wav, up to 12 MB each) to burn them onto cassettes
                    at a Reality Displacement Device's research computer (the CASSETTE BURNER program).
                    In multiplayer this is the server's folder; players are sent the audio when they hear a tape.
                    """);
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("Couldn't set up the cassettes folder: {}", e.toString());
        }
    }

    /** What's in the folder (looked at again at most every five seconds). */
    public static synchronized List<Entry> list() {
        long now = System.currentTimeMillis();
        if (scanned >= 0 && now - scanned < 5000) return entries;
        scanned = now;
        List<Entry> out = new ArrayList<>();
        try (var files = Files.list(folder())) {
            for (Path p : files.sorted().toList()) {
                String n = p.getFileName().toString();
                int dot = n.lastIndexOf('.');
                if (dot < 0 || !Files.isRegularFile(p)) continue;
                String ext = n.substring(dot + 1).toLowerCase(Locale.ROOT);
                if (!EXTENSIONS.contains(ext)) continue;
                long size = Files.size(p);
                if (size > MAX_BYTES || size == 0) continue;
                Entry known = entries.stream().filter(e -> e.path.equals(p) && e.size == size).findFirst().orElse(null);
                ext = sniff(p, ext);                                                      // what it really is, whatever it's called
                Entry e = known != null ? known : new Entry(n.substring(0, dot), ext, size, hash(p), seconds(p, ext), p);
                out.add(e);
                BY_HASH.put(e.hash, e);
            }
        } catch (IOException ex) {
            BackroomsMod.LOGGER.warn("Couldn't read the cassettes folder: {}", ex.toString());
        }
        entries = List.copyOf(out);
        return entries;
    }

    public static Entry byName(String name) {
        for (Entry e : list()) if ((e.name + "." + e.ext).equals(name) || e.name.equals(name)) return e;
        return null;
    }

    public static synchronized Entry byHash(String hash) {
        list();
        return BY_HASH.get(hash);
    }

    /** Another folder's file (the Studio's own tapes), looked at the same way: what it really is, its hash and how long it runs. */
    public static Entry entry(Path p, String name, String ext, long size) {
        String real = sniff(p, ext);
        return new Entry(name, real, size, hash(p), seconds(p, real), p);
    }

    /** A file from somewhere else that players may ask for by its hash. */
    public static synchronized void know(Entry e) {
        BY_HASH.put(e.hash, e);
    }

    public static byte[] read(Entry e) throws IOException {
        return Files.readAllBytes(e.path);
    }

    /** The folder's files, for the burner's list. */
    public static void describe(CompoundTag t) {
        ListTag l = new ListTag();
        for (Entry e : list()) {
            CompoundTag c = new CompoundTag();
            c.putString("name", e.name);
            c.putString("ext", e.ext);
            c.putLong("size", e.size);
            c.putInt("seconds", e.seconds);
            l.add(c);
            if (l.size() >= 40) break;
        }
        t.put("library", l);
        t.putString("folder", folder().toAbsolutePath().normalize().toString());
    }

    static String hash(Path p) {
        try (InputStream in = Files.newInputStream(p)) {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            return HexFormat.of().formatHex(md.digest()).substring(0, 20);
        } catch (Exception e) {
            return "";
        }
    }

    // ---------------------------------------------------------------- how long a file runs (without playing it)

    /** An audio file's real format from its first bytes (an MP3 named .wav is still an MP3), or the name's if it can't tell. */
    public static String sniff(Path p, String fallback) {
        try (var in = Files.newInputStream(p)) {
            return sniff(in.readNBytes(4), fallback);
        } catch (IOException e) {
            return fallback;
        }
    }

    public static String sniff(byte[] b, String fallback) {
        if (b.length >= 4 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g' && b[3] == 'S') return "ogg";
        if (b.length >= 4 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F') return "wav";
        if (b.length >= 3 && b[0] == 'I' && b[1] == 'D' && b[2] == '3') return "mp3";
        if (b.length >= 2 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xE0) == 0xE0) return "mp3";
        return fallback;
    }

    static int seconds(Path p, String ext) {
        try {
            return switch (ext) {
                case "wav" -> {
                    var f = javax.sound.sampled.AudioSystem.getAudioFileFormat(p.toFile());
                    yield f.getFrameLength() > 0 ? (int) Math.round(f.getFrameLength() / f.getFormat().getFrameRate()) : 0;
                }
                case "ogg" -> oggSeconds(Files.readAllBytes(p));
                case "mp3" -> mp3Seconds(p);
                default -> 0;
            };
        } catch (Exception e) {
            return 0;
        }
    }

    /** Ogg Vorbis: the sample rate from the identification header, the length from the last page's granule position. */
    static int oggSeconds(byte[] b) {
        int id = indexOf(b, new byte[]{1, 'v', 'o', 'r', 'b', 'i', 's'}, 0);
        if (id < 0) return 0;
        ByteBuffer bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        int rate = bb.getInt(id + 7 + 4 + 1);
        long granule = -1;
        for (int i = b.length - 27; i >= 0 && i >= b.length - 131072; i--)
            if (b[i] == 'O' && b[i + 1] == 'g' && b[i + 2] == 'g' && b[i + 3] == 'S') {
                granule = bb.getLong(i + 6);
                break;
            }
        return rate > 0 && granule > 0 ? (int) Math.round((double) granule / rate) : 0;
    }

    static int mp3Seconds(Path p) throws Exception {
        try (InputStream in = new java.io.BufferedInputStream(Files.newInputStream(p))) {
            javazoom.jl.decoder.Bitstream bs = new javazoom.jl.decoder.Bitstream(in);
            double ms = 0;
            for (int i = 0; i < 200000; i++) {
                javazoom.jl.decoder.Header h = bs.readFrame();
                if (h == null) break;
                ms += h.ms_per_frame();
                bs.closeFrame();
            }
            return (int) Math.round(ms / 1000);
        }
    }

    static int indexOf(byte[] b, byte[] pat, int from) {
        outer:
        for (int i = from; i <= b.length - pat.length && i < 65536; i++) {
            for (int j = 0; j < pat.length; j++) if (b[i + j] != pat[j]) continue outer;
            return i;
        }
        return -1;
    }
}
