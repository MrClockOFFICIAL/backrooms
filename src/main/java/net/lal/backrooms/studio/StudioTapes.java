package net.lal.backrooms.studio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.cassette.CassetteLibrary;
import net.lal.backrooms.cassette.Cassettes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The cassettes that lie about in the Studio: on desks, on the floor of the control rooms and the booths, and inside cabinets, cases, boxes and shelves. Each is one of the
 * mod's own songs, or one of the player's own files from {@code config/backrooms_studio_tapes/}. Those files are only ever read from that folder, on that one machine (a
 * server sends them to its players the way it sends burned tapes); nothing in it is part of the mod
 * (a private build can bring some along: {@link #PACKED}).
 */
public final class StudioTapes {
    private StudioTapes() {}

    /** The largest file of your own that can be used (it has to be sent to every player who hears it). */
    public static final long MAX_BYTES = 32L * 1024 * 1024;

    /** One of the player's own files: what it is, and what its label says. */
    public record Local(CassetteLibrary.Entry file, String title, String artist) {}

    /** What a look through the folder found: the tapes, and the files that can't be used, each with why. */
    public record Found(List<Local> tapes, List<String> skipped) {}

    private static volatile Found found = new Found(List.of(), List.of());
    /** Test hook: another folder to use. */
    public static volatile Path override;

    public static Path folder() {
        return override != null ? override : FabricLoader.getInstance().getConfigDir().resolve("backrooms_studio_tapes");
    }

    public static Found found() {
        return found;
    }

    /** How many times the folder has been looked through: the creative tab is made again after each. */
    public static volatile int looks;

    /** Looks through the folder again, off the server's thread. */
    public static CompletableFuture<Found> reload() {
        return CompletableFuture.supplyAsync(StudioTapes::scan, net.minecraft.util.Util.ioPool()).thenApply(f -> { found = f; looks++; return f; });
    }

    /** A tape of each of the player's own files, for the creative tab: the same one each time it is asked for. */
    public static List<ItemStack> shelf() {
        List<ItemStack> out = new ArrayList<>();
        for (Local l : found.tapes()) out.add(tape(l, java.util.UUID.nameUUIDFromBytes(("shelf " + l.file().hash()).getBytes(StandardCharsets.UTF_8)).toString().substring(0, 8).toUpperCase(Locale.ROOT)));
        return out;
    }

    private static Found scan() {
        List<Local> tapes = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        try {
            Files.createDirectories(folder());
            Path readme = folder().resolve("README.txt");
            if (!Files.exists(readme)) Files.writeString(readme, """
                    Your own music, to be found on cassettes: put .mp3, .ogg or .wav files here (up to 32 MB each), then
                    use /backrooms tapes reload, or start the game again. The title and artist come from the file's tags,
                    or from its name: "Artist - Title.mp3".
                    This folder is for your own copy of the game. On a server, its players are sent the music as they hear it.
                    """);
            if (override == null) unpack();
            List<Path> all;
            try (var s = Files.list(folder())) { all = s.filter(Files::isRegularFile).sorted().toList(); }
            for (Path p : all) {
                String n = p.getFileName().toString();
                int dot = n.lastIndexOf('.');
                if (n.startsWith(".") || dot <= 0 || n.equals("README.txt")) continue;
                String ext = n.substring(dot + 1).toLowerCase(Locale.ROOT), name = n.substring(0, dot);
                long size = Files.size(p);
                if (List.of("m4a", "aac", "flac", "opus", "wma").contains(ext)) { skipped.add(n + ": the game can't play ." + ext + " files, save it as .mp3 or .ogg"); continue; }
                if (!CassetteLibrary.EXTENSIONS.contains(ext)) continue;
                if (size == 0) { skipped.add(n + ": empty"); continue; }
                if (size > MAX_BYTES) { skipped.add(n + ": larger than 32 MB"); continue; }
                CassetteLibrary.Entry e = CassetteLibrary.entry(p, name, ext, size);
                if (e.hash().isEmpty() || e.seconds() <= 0) { skipped.add(n + ": can't be read as " + ext); continue; }
                CassetteLibrary.know(e);
                String[] tag = tags(p, e.ext());
                String title = tag[0], artist = tag[1];
                int dash = name.indexOf(" - ");
                if (title.isEmpty()) title = (dash > 0 ? name.substring(dash + 3) : name.replace('_', ' ')).trim();
                if (artist.isEmpty() && dash > 0) artist = name.substring(0, dash).trim();
                tapes.add(new Local(e, clip(title), clip(artist)));
            }
        } catch (IOException ex) {
            BackroomsMod.LOGGER.warn("Couldn't read the Studio's tapes folder: {}", ex.toString());
        }
        return new Found(List.copyOf(tapes), List.copyOf(skipped));
    }

    /** The folder in the jar that a private build's own music is in (gradle's -PprivateTapes=folder). The public mod has none. */
    public static final String PACKED = "backrooms_private_tapes";

    /** A private build brings its music with it: each file is put in the folder if it isn't there. */
    private static void unpack() throws IOException {
        Path in = FabricLoader.getInstance().getModContainer("backrooms").flatMap(m -> m.findPath(PACKED)).orElse(null);
        if (in == null) return;
        List<Path> all;
        try (var s = Files.list(in)) { all = s.filter(Files::isRegularFile).toList(); }
        for (Path p : all) {
            Path to = folder().resolve(p.getFileName().toString());
            if (Files.exists(to)) continue;
            Path part = folder().resolve("." + p.getFileName() + ".part");
            Files.copy(p, part, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.move(part, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String clip(String s) {
        return s.length() > 100 ? s.substring(0, 100) : s;
    }

    // ------------------------------------------------------------------ what a file says it is

    /** {title, artist} from an audio file's own tags ("" where it doesn't say). */
    public static String[] tags(Path p, String ext) {
        String[] out = {"", ""};
        try (var in = Files.newInputStream(p)) {
            byte[] b = in.readNBytes(512 * 1024);
            switch (ext) {
                case "mp3" -> id3(b, out);
                case "ogg" -> vorbis(b, out);
                case "wav" -> riff(b, out);
                default -> {}
            }
        } catch (Exception e) {
            BackroomsMod.LOGGER.debug("No tags in {}: {}", p, e.toString());                           // a damaged tag is as good as none
        }
        out[0] = out[0].trim();
        out[1] = out[1].trim();
        return out;
    }

    private static void id3(byte[] b, String[] out) {
        if (b.length < 10 || b[0] != 'I' || b[1] != 'D' || b[2] != '3') return;
        int v = b[3], end = Math.min(b.length, 10 + sync(b, 6)), at = 10;
        if ((b[5] & 0x40) != 0) at += v >= 4 ? sync(b, 10) : 4 + be(b, 10, 4);                          // the extended header
        int id = v == 2 ? 3 : 4, head = v == 2 ? 6 : 10;
        while (at + head < end && b[at] != 0) {
            String f = new String(b, at, id, StandardCharsets.ISO_8859_1);
            int n = v == 2 ? be(b, at + 3, 3) : v >= 4 ? sync(b, at + 4) : be(b, at + 4, 4);
            if (n <= 0 || at + head + n > end) return;
            int which = f.equals("TIT2") || f.equals("TT2") ? 0 : f.equals("TPE1") || f.equals("TP1") ? 1 : -1;
            if (which >= 0) {
                var cs = switch (b[at + head]) { case 1 -> StandardCharsets.UTF_16; case 2 -> StandardCharsets.UTF_16BE; case 3 -> StandardCharsets.UTF_8; default -> StandardCharsets.ISO_8859_1; };
                String s = new String(b, at + head + 1, n - 1, cs);
                int nul = s.indexOf('\0');
                out[which] = nul < 0 ? s : nul == 0 ? "" : v >= 4 && nul < s.length() - 1 ? s.substring(0, s.length()).replaceAll("\0+$", "").replace("\0", ", ") : s.substring(0, nul);
            }
            at += head + n;
        }
    }

    private static void vorbis(byte[] b, String[] out) {
        byte[] head = {3, 'v', 'o', 'r', 'b', 'i', 's'};
        int at = -1;
        outer:
        for (int i = 0; i < b.length - head.length; i++) {
            for (int k = 0; k < head.length; k++) if (b[i + k] != head[k]) continue outer;
            at = i + head.length;
            break;
        }
        if (at < 0) return;
        at += 4 + le(b, at);
        int n = le(b, at);
        at += 4;
        for (int k = 0; k < n && k < 200; k++) {
            int len = le(b, at);
            if (len < 0 || at + 4 + len > b.length) return;
            String s = new String(b, at + 4, len, StandardCharsets.UTF_8);
            at += 4 + len;
            int eq = s.indexOf('=');
            if (eq < 0) continue;
            int which = s.substring(0, eq).equalsIgnoreCase("title") ? 0 : s.substring(0, eq).equalsIgnoreCase("artist") ? 1 : -1;
            if (which >= 0) out[which] = out[which].isEmpty() ? s.substring(eq + 1) : out[which] + ", " + s.substring(eq + 1);
        }
    }

    private static void riff(byte[] b, String[] out) {
        for (int at = 12; at + 8 < b.length; ) {
            int n = le(b, at + 4);
            if (n < 0) return;
            if (b[at] == 'L' && b[at + 1] == 'I' && b[at + 2] == 'S' && b[at + 3] == 'T' && at + 12 <= b.length && b[at + 8] == 'I' && b[at + 9] == 'N')
                for (int q = at + 12; q + 8 < Math.min(b.length, at + 8 + n); ) {
                    String f = new String(b, q, 4, StandardCharsets.ISO_8859_1);
                    int m = le(b, q + 4);
                    if (m < 0 || q + 8 + m > b.length) return;
                    int which = f.equals("INAM") ? 0 : f.equals("IART") ? 1 : -1;
                    if (which >= 0) out[which] = new String(b, q + 8, m, StandardCharsets.UTF_8).replaceAll("\0+$", "");
                    q += 8 + m + (m & 1);
                }
            if ((long) at + 8 + n + (n & 1) > b.length) return;
            at += 8 + n + (n & 1);
        }
    }

    private static int sync(byte[] b, int at) {
        return (b[at] & 127) << 21 | (b[at + 1] & 127) << 14 | (b[at + 2] & 127) << 7 | b[at + 3] & 127;
    }

    private static int be(byte[] b, int at, int n) {
        int v = 0;
        for (int k = 0; k < n; k++) v = v << 8 | b[at + k] & 255;
        return v;
    }

    private static int le(byte[] b, int at) {
        return b[at] & 255 | (b[at + 1] & 255) << 8 | (b[at + 2] & 255) << 16 | (b[at + 3] & 255) << 24;
    }

    // ------------------------------------------------------------------ finding them

    /** One tape found in this many that has one of the mod's songs is one of the very rare ones (about their share of the tapes in containers elsewhere). */
    private static final int RARE = 40;

    /** A tape from the pool. */
    public static ItemStack roll(RandomSource r) {
        List<Local> mine = found.tapes();
        double w = Math.max(0, StudioConfig.get().localTapeWeight);
        if (!mine.isEmpty() && r.nextDouble() * (1 + w) < w) return tape(mine.get(r.nextInt(mine.size())));
        return r.nextInt(RARE) == 0 ? Cassettes.tapeOnly(r.nextInt(Cassettes.tapeOnlyCount())) : Cassettes.song(r);
    }

    /** What comes out of a wall of cassette decks: the very rare ones are much likelier there, one in {@link #COPIED}. */
    private static final int COPIED = 8;

    public static ItemStack copied(RandomSource r) {
        return r.nextInt(COPIED) == 0 ? Cassettes.tapeOnly(r.nextInt(Cassettes.tapeOnlyCount())) : roll(r);
    }

    public static ItemStack tape(Local l) {
        return tape(l, Cassettes.Tape.newId());
    }

    private static ItemStack tape(Local l, String id) {
        CassetteLibrary.Entry e = l.file();
        return Cassettes.burned(new Cassettes.Tape(id, "file", "found", e.name() + "." + e.ext(), l.title(), l.artist(), e.hash(), e.ext(), e.size(), e.seconds(), 0));
    }

    static void give(ServerPlayer p, ItemStack st) {
        if (!p.getInventory().add(st)) p.spawnAtLocation(p.level(), st);
    }

    /** A tape that lies in the open is picked up. */
    static void take(ServerLevel L, BlockPos pos, ServerPlayer p) {
        L.removeBlock(pos, false);
        L.playSound(null, pos, net.lal.backrooms.cassette.TapeNet.EJECT, SoundSource.BLOCKS, 0.5f, 1.1f);
        give(p, roll(L.getRandom()));
    }

    /** A sheet of paper on the floor: most have nothing on them. */
    static void sheet(ServerLevel L, BlockPos pos, ServerPlayer p) {
        L.removeBlock(pos, false);
        L.playSound(null, pos, net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.6f, 1f);
        List<ItemStack> out = new ArrayList<>();
        if (Studio.in(L, pos.getY()) && L.getRandom().nextInt(4) == 0) net.lal.backrooms.rdd.Lore.pick(net.lal.backrooms.rdd.Lore.STUDIO, L.getRandom(), out);
        if (out.isEmpty()) out.add(new ItemStack(Items.PAPER));
        for (ItemStack st : out) give(p, st);
    }

    /** Whether what stands at a place has a tape in it still, and it is taken now. Once each: a thing looked through stays empty. */
    static boolean search(ServerLevel L, BlockPos first, ServerPlayer p) {
        if (StudioRegions.room(L, first) == null) return false;                                       // only what the Studio itself put there
        Studio.Data d = Studio.Data.get(L);
        String key = "tape|" + first.getX() + "|" + first.getY() + "|" + first.getZ();
        int odds = StudioConfig.get().tapeOdds;
        if (odds <= 0 || d.hasKey(key)) return false;
        RandomSource r = RandomSource.create(L.getSeed() ^ first.asLong() * 0x9E3779B97F4A7C15L);
        r.nextInt();
        boolean shelf = L.getBlockState(first).is(StudioProps.get("tape_shelf_1")) || L.getBlockState(first).is(StudioProps.get("tape_shelf_2"));
        boolean deck = L.getBlockState(first).is(StudioProps.get("deck_wall_1")) || L.getBlockState(first).is(StudioProps.get("deck_wall_2"));
        if (r.nextInt(shelf ? odds * 8 : deck ? odds * 3 : odds) != 0) return false;                  // (an archive has shelves and shelves of them)
        d.addKey(key);
        L.playSound(null, first, net.lal.backrooms.cassette.TapeNet.EJECT, SoundSource.BLOCKS, 0.5f, 1.1f);
        give(p, deck ? copied(L.getRandom()) : roll(L.getRandom()));
        p.sendOverlayMessage(Component.literal(deck ? "One of them has finished. It gives you the tape." : "A cassette, right at the back."));
        return true;
    }

    /** The objects something can be in. */
    static boolean holds(String name) {
        return name.equals("studio_rack_full") || name.equals("studio_flight_case") || name.equals("studio_flight_cases") || name.equals("studio_box") || name.startsWith("studio_tape_shelf") || name.startsWith("studio_deck_wall");
    }
}
