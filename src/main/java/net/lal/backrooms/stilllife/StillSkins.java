package net.lal.backrooms.stilllife;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.util.RandomSource;

/**
 * Whose skins there are to copy: the ones that come with the mod, and whatever is in this computer's own
 * {@code config/backrooms_still_life_skins/} (never part of the mod). A skin is named by where it comes from: {@code ship:name},
 * {@code local:name} or {@code player:uuid/name}.
 */
public final class StillSkins {
    private StillSkins() {}

    public static final String SHIP = "ship:", LOCAL = "local:", PLAYER = "player:";
    /** Who belongs where. */
    public enum Place { OFFICE, HALL, DESK, SPEAKERS, MIRROR, STAGE, CARPET, TAPE }

    public record Shipped(String name, boolean slim, Set<Place> places) {}

    private static Shipped s(String n, boolean slim, Place first, Place... more) { return new Shipped(n, slim, EnumSet.of(first, more)); }

    public static final List<Shipped> SHIPPED = List.of(
            s("office_shirt_tie", false, Place.OFFICE, Place.CARPET), s("office_blazer", true, Place.OFFICE, Place.CARPET), s("office_cardigan", true, Place.OFFICE, Place.CARPET),
            s("office_vest", false, Place.OFFICE), s("office_rolled_sleeves", false, Place.OFFICE), s("office_grey_suit", false, Place.OFFICE, Place.CARPET), s("office_blouse", true, Place.OFFICE),
            s("cleaner", false, Place.OFFICE, Place.HALL), s("security_guard", false, Place.OFFICE, Place.HALL), s("delivery_driver", false, Place.HALL, Place.OFFICE),
            s("maintenance", false, Place.HALL), s("sound_engineer", false, Place.DESK), s("sound_engineer_2", true, Place.DESK), s("musician", false, Place.SPEAKERS, Place.STAGE),
            s("musician_2", true, Place.SPEAKERS, Place.STAGE), s("dancer", true, Place.MIRROR), s("figure_in_black", false, Place.TAPE), s("pirate", false, Place.STAGE),
            s("old_man", false, Place.CARPET, Place.OFFICE), s("red_blazer", true, Place.OFFICE, Place.CARPET), s("white_top", true, Place.CARPET, Place.MIRROR),
            // the author's own four
            s("black_suit", false, Place.OFFICE, Place.CARPET, Place.HALL), s("red_grin", false, Place.OFFICE, Place.CARPET, Place.SPEAKERS), s("blank_eyes", false, Place.OFFICE, Place.HALL, Place.SPEAKERS),
            s("solid_black", false, Place.TAPE, Place.HALL));

    private static final Map<String, Path> FOLDER = new TreeMap<>();
    private static boolean looked;

    public static Path folder() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_still_life_skins"); }

    /** Looks in the folder again; returns what was no good, and why. */
    public static synchronized List<String> reload() {
        looked = true;
        FOLDER.clear();
        List<String> bad = new ArrayList<>();
        try {
            Files.createDirectories(folder());
            try (Stream<Path> all = Files.list(folder())) {
                for (Path f : all.sorted().toList()) {
                    String n = f.getFileName().toString();
                    if (!n.toLowerCase(Locale.ROOT).endsWith(".png")) continue;
                    try {
                        if (Files.size(f) > MAX || !isSkin(Files.readAllBytes(f))) { bad.add(n + " (not a 64x64 skin)"); continue; }
                        FOLDER.put(n.substring(0, n.length() - 4), f);
                    } catch (IOException e) { bad.add(n + " (" + e.getMessage() + ")"); }
                }
            }
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("Could not look in {}: {}", folder(), e.toString());
        }
        return bad;
    }

    public static synchronized List<String> local() {
        if (!looked) reload();
        return List.copyOf(FOLDER.keySet());
    }

    /** A folder skin's file as it is, for a client that asked; empty if there is none. */
    public static synchronized byte[] bytes(String id) {
        if (!looked) reload();
        Path f = id.startsWith(LOCAL) ? FOLDER.get(id.substring(LOCAL.length())) : null;
        try {
            byte[] b = f == null ? new byte[0] : Files.readAllBytes(f);
            return b.length <= MAX && isSkin(b) ? b : new byte[0];
        } catch (IOException e) { return new byte[0]; }
    }

    public static final int MAX = 64 * 1024;

    /** The header of a PNG that is 64 by 64 (or the old 64 by 32). */
    public static boolean isSkin(byte[] b) {
        if (b.length < 33 || (b[0] & 255) != 0x89 || b[1] != 'P' || b[2] != 'N' || b[3] != 'G') return false;
        int w = i(b, 16), h = i(b, 20);
        return w == 64 && (h == 64 || h == 32);
    }

    private static int i(byte[] b, int at) { return (b[at] & 255) << 24 | (b[at + 1] & 255) << 16 | (b[at + 2] & 255) << 8 | b[at + 3] & 255; }

    /** 0 look and see, 2 slim: a file called {@code slim_something} says so itself. */
    public static int mode(String id) {
        if (id.startsWith(LOCAL)) return id.startsWith("slim_", LOCAL.length()) ? 2 : 0;
        if (id.startsWith(SHIP)) for (Shipped s : SHIPPED) if (id.endsWith(":" + s.name)) return s.slim ? 2 : 1;
        return 0;
    }

    /** Somebody for a place. Folder skins go anywhere. */
    public static String pick(RandomSource r, Place at) {
        List<String> ids = new ArrayList<>();
        List<Double> w = new ArrayList<>();
        for (Shipped s : SHIPPED) if (s.places.contains(at)) { ids.add(SHIP + s.name); w.add(1.0); }
        double each = Math.max(0, StillLifeConfig.get().localSkinWeight);
        if (each > 0 && at != Place.TAPE) for (String n : local()) { ids.add(LOCAL + n); w.add(each); }
        double sum = 0;
        for (double d : w) sum += d;
        double x = r.nextDouble() * sum;
        for (int i = 0; i < ids.size(); i++) if ((x -= w.get(i)) < 0) return ids.get(i);
        return ids.getLast();
    }

    /** What somebody typed: a full id, or just a name from the folder or the mod. Null if there is no such skin. */
    public static String find(String n) {
        String bare = n.startsWith(SHIP) ? n.substring(SHIP.length()) : n.startsWith(LOCAL) ? n.substring(LOCAL.length()) : n;
        if (!n.startsWith(SHIP) && local().contains(bare)) return LOCAL + bare;
        if (!n.startsWith(LOCAL)) for (Shipped s : SHIPPED) if (s.name.equals(bare)) return SHIP + bare;
        return null;
    }

    /** The name people know it by: "office_blazer" is "office blazer". */
    public static String title(String id) {
        if (id.startsWith(PLAYER)) return id.substring(id.indexOf('/') + 1);
        String n = id.substring(id.indexOf(':') + 1);
        return (n.startsWith("slim_") ? n.substring(5) : n).replace('_', ' ');
    }
}
