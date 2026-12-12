package net.lal.backrooms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.OosnaDen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * What {@code /backrooms locate} looks for beyond the teleporter blocks: named places (Momo's den, the way into each level, and the
 * secret ones, typed only), and a seek-ahead for Level 0 that builds sections outward, a few ticks apart, until a crawl hole turns up.
 * A named place is always answered: from where it is, or, for one that isn't built yet, from where it will be.
 */
public final class Locator {
    private Locator() {}

    /** A place: which dimension, where, and what it is (and {@code built}: whether it exists yet). */
    public record Place(ResourceKey<Level> dim, BlockPos pos, String what, boolean built) {}

    /** The words anyone may use (and are suggested). */
    public static final List<String> PUBLIC = List.of("momo_den", "level0", "fisher_mill", "motion", "parking_lot", "potholes", "poolrooms");
    /** Typed only: never suggested, never in the help (these are secret places). */
    public static final List<String> SECRET = List.of("oosna", "oosna_entrance");

    public static boolean isPlace(String w) {
        return PUBLIC.contains(w) || SECRET.contains(w);
    }

    /** Where a named place is, nearest {@code from} first; empty only if this world can't have it (no Lattice, say). */
    public static List<Place> find(MinecraftServer server, String word, ResourceKey<Level> dim, BlockPos from) {
        List<Place> out = new ArrayList<>();
        switch (word) {
            case "oosna" -> {
                ServerLevel L = Lattice.level(server);
                if (L != null) out.add(new Place(Lattice.KEY, OosnaDen.doorSpot(L.getSeed()), "the door of the den", true));
            }
            case "oosna_entrance" -> {
                ServerLevel L = Lattice.level(server);
                if (L != null) out.add(new Place(Lattice.KEY, OosnaDen.entrance(L.getSeed()), "the way into the den", true));
            }
            case "momo_den" -> {
                ServerLevel fm = server.getLevel(BackroomsDims.FISHER_MILL);
                if (fm != null) for (BlockPos min : FisherMills.get(fm).mins()) out.add(new Place(BackroomsDims.FISHER_MILL, FisherMillGenerator.denDoorFrom(min), "the door of Momo's den, in the basement", true));
                if (out.isEmpty())
                    out.add(new Place(BackroomsDims.FISHER_MILL, new BlockPos(0, 40, 0), "the first Fisher Mill, where Momo's den will be: not built yet (crawl into one)", false));
            }
            default -> {
                List<net.minecraft.world.level.block.Block> only = switch (word) {
                    case "level0" -> Teleporters.KINDS.get("generator");
                    case "fisher_mill" -> Teleporters.KINDS.get("crawl_hole");
                    case "motion", "parking_lot" -> Teleporters.KINDS.get("door");
                    case "potholes" -> Teleporters.KINDS.get("manhole");
                    default -> Teleporters.KINDS.get("sewer_grate");
                };
                ServerLevel here = server.getLevel(dim);
                if (here != null)
                    for (Teleporters.Found f : Teleporters.find(here, from, only)) out.add(new Place(dim, f.pos(), f.what(), true));
            }
        }
        out.sort(java.util.Comparator.comparingDouble(p -> p.dim() == dim ? p.pos().distSqr(from) : Double.MAX_VALUE));
        return out;
    }

    /** Recorded crawl holes in a dimension (anywhere in it, loaded or not), as Found entries. */
    public static List<Teleporters.Found> recordedCrawlHoles(MinecraftServer server, ResourceKey<Level> dim) {
        List<Teleporters.Found> out = new ArrayList<>();
        for (Landmarks.At a : Landmarks.get(server).all("crawl_hole"))
            if (a.dimension().equals(dim.identifier().toString()))
                out.add(new Teleporters.Found(a.pos(), BackroomsMod.CRAWL_HOLE, "a crawl hole into the Fisher Mill"));
        return out;
    }

    // ---- seek-ahead in Level 0 ----

    private static final int MAX_TILES = 400;
    private static final int GAP = 6;                                  // ticks between sections built
    private static final Map<UUID, Seek> SEEKS = new HashMap<>();

    private static final class Seek {
        final int tx0, tz0, f, k;
        final int before;
        int n;
        int[] cur;
        long next;
        Seek(int tx0, int tz0, int f, int k, int before) { this.tx0 = tx0; this.tz0 = tz0; this.f = f; this.k = k; this.before = before; }
    }

    /** Start (or restart) a seek for this player in Level 0. False if it can't (not in Level 0 on a built section). */
    public static boolean startSeek(ServerPlayer p) {
        ServerLevel L0 = Level0Dimension.level(p.level().getServer());
        if (L0 == null || p.level() != L0) return false;
        int tx = Math.floorDiv(p.getBlockX(), BackroomsGenerator.TILE), tz = Math.floorDiv(p.getBlockZ(), BackroomsGenerator.TILE);
        BackroomsTiles tiles = BackroomsTiles.get(L0);
        Integer f = tiles.floorY(tx, tz);
        if (f == null) return false;
        int k = tiles.isV2(tx, tz) && !tiles.isV3(tx, tz) ? Math.max(0, BackroomsGenerator.floorOf(f, p.getY())) : 0;
        SEEKS.put(p.getUUID(), new Seek(tx, tz, f, k, Landmarks.get(L0.getServer()).all("crawl_hole").size()));
        return true;
    }

    /** The n-th tile of a square spiral around the origin tile. */
    private static int[] spiral(int n) {
        if (n == 0) return new int[]{0, 0};
        int r = (int) Math.ceil((Math.sqrt(n + 1) - 1) / 2);
        int side = 2 * r, base = (2 * r - 1) * (2 * r - 1), i = n - base;
        int s = i / side, o = i % side;
        return switch (s) {
            case 0 -> new int[]{r, -r + 1 + o};
            case 1 -> new int[]{r - 1 - o, r};
            case 2 -> new int[]{-r, r - 1 - o};
            default -> new int[]{-r + 1 + o, -r};
        };
    }

    /** Every tick: builds the next section outward for each seeking player, and answers when a crawl hole appears. */
    public static void tick(MinecraftServer server) {
        if (SEEKS.isEmpty()) return;
        ServerLevel L0 = Level0Dimension.level(server);
        var it = SEEKS.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Seek s = e.getValue();
            if (p == null || L0 == null || p.level() != L0) { it.remove(); continue; }
            if (L0.getGameTime() < s.next) continue;
            List<Landmarks.At> now = Landmarks.get(server).all("crawl_hole");
            if (now.size() > s.before) {
                BlockPos best = null;
                for (Landmarks.At a : now.subList(s.before, now.size()))
                    if (best == null || a.pos().distSqr(p.blockPosition()) < best.distSqr(p.blockPosition())) best = a.pos();
                String at = best.getX() + " " + best.getY() + " " + best.getZ();
                p.sendSystemMessage(Component.literal("Found one, built ahead for you: a crawl hole into the Fisher Mill, " + net.lal.backrooms.potholes.ObeliskItems.describe(p.blockPosition(), best) + " [" + at + "]")
                        .withStyle(ChatFormatting.GOLD));
                it.remove();
                continue;
            }
            if (s.n >= MAX_TILES) {
                p.sendSystemMessage(Component.literal("Still no crawl hole after " + MAX_TILES + " sections. Run it again to keep going.").withStyle(ChatFormatting.GRAY));
                it.remove();
                continue;
            }
            BackroomsTiles tiles = BackroomsTiles.get(L0);
            // the next section out that isn't built yet (one floor per step), skipping what's there
            boolean built = false;
            while (s.n < MAX_TILES && !built) {
                if (s.cur == null) s.cur = spiral(s.n);
                int tx = s.tx0 + s.cur[0], tz = s.tz0 + s.cur[1];
                if (tiles.has(tx, tz) && !tiles.isNew(tx, tz)) { s.n++; s.cur = null; continue; }        // an old section: left as it was
                if (tiles.isNew(tx, tz) && tiles.hasFloor(tx, tz, tiles.floorY(tx, tz) + (tiles.isV3(tx, tz) ? 0 : s.k) * net.lal.backrooms.level0.L0Config.PITCH)) { s.n++; s.cur = null; continue; }
                if (!Level0Dimension.chunksReady(L0, tx, tz)) break;                                    // loading first; try again next time
                BackroomsGenerator.generateFloor(L0, tx, tz, s.k, s.f, null, L0.getRandom());
                s.n++;
                s.cur = null;
                built = true;
            }
            s.next = L0.getGameTime() + GAP;
        }
    }

    public static void clear() {
        SEEKS.clear();
    }
}
