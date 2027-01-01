package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import net.lal.backrooms.Strata;
import net.lal.backrooms.layers.Shaft;
import net.minecraft.server.level.ServerLevel;

/**
 * The Studio's three levels [ANSWER 23 Dec: "Worse the deeper you go"]: the top one clean and lit, the middle one the Studio there always was (ground built before the levels is
 * all in it, and is left as it is), the bottom one broken and mostly dark. Each is a maze of its own, 32 blocks over the next [DEFAULT]. What joins them, the stairwells and the
 * Rigging's ladders, is decided for a region of all three at once and written down, so whichever level is built first the others agree.
 */
public final class StudioLevels {
    private StudioLevels() {}

    public static final int BOTTOM = 0, MIDDLE = 1, TOP = 2, COUNT = 3, GAP = 32;

    /** The y of a level's floor blocks. */
    public static int floor(int level) {
        return Strata.STUDIO_FLOOR + (level - MIDDLE) * GAP;
    }

    /** The level a height is in: from two under its floor to three under the next one's. (What is under the bottom level's floor, or over the top one, counts as them.) */
    public static int of(double y) {
        return y >= floor(TOP) + StudioRender.LOW ? TOP : y >= floor(MIDDLE) + StudioRender.LOW ? MIDDLE : BOTTOM;
    }

    /** The heights a level's air is painted over. */
    static int airFrom(int level) {
        return level == BOTTOM ? Strata.BASEMENT_TOP : (floor(level) + StudioRender.LOW) & ~3;
    }

    static int airTo(int level) {
        return level == TOP ? Strata.STUDIO_TOP : airFrom(level + 1);
    }

    /** The middle level's plans are the ones the Studio always had. */
    static long seed(ServerLevel L, int level) {
        long s = L.getSeed() ^ 0x57D10L;
        return level == MIDDLE ? s : StudioMaze.mix(s, level, 0x1E7E1L, 0x57D10L);
    }

    /**
     * What joins the levels in a region: the cells (i * 4 + j) with a stairwell from the middle level down ({@code down}) and up ({@code up}); and the cell over which the bottom
     * level's Rigging has a ladder on to the middle one, and the middle level's on to the top one, or -1.
     */
    public record Links(List<Integer> down, List<Integer> up, int[] ladder) {
        String save() {
            return join(down) + ";" + join(up) + ";" + ladder[0] + "," + ladder[1];
        }

        static Links load(String s) {
            String[] q = s.split(";", -1), l = q[2].split(",");
            return new Links(cells(q[0]), cells(q[1]), new int[]{Integer.parseInt(l[0]), Integer.parseInt(l[1])});
        }

        private static String join(List<Integer> l) {
            return l.stream().map(String::valueOf).collect(Collectors.joining(","));
        }

        private static List<Integer> cells(String s) {
            List<Integer> out = new ArrayList<>();
            for (String q : s.split(",")) if (!q.isEmpty()) out.add(Integer.parseInt(q));
            return out;
        }

        /** The stairwells that open on a level. */
        public List<Integer> stairs(int level) {
            if (level != MIDDLE) return level == BOTTOM ? down : up;
            List<Integer> out = new ArrayList<>(down);
            out.addAll(up);
            return out;
        }

        /** The cell where a ladder comes up through this level's floor, or -1. */
        public int hatch(int level) {
            return level == BOTTOM ? -1 : ladder[level - 1];
        }
    }

    /** Whether a region has the Rigging over a level. */
    static boolean rigging(ServerLevel L, int level, int rx, int rz) {
        int every = StudioConfig.get().rigging;
        return every > 0 && Math.floorMod(StudioMaze.mix(seed(L, level), rx, rz, 0x216616L) >>> 5, every) == 0;
    }

    /** Decided once for each region, by whichever level is planned first. Ground already planned has nothing new in it, so there it is only the older stairwells that join them. */
    public static Links links(ServerLevel L, int rx, int rz) { return links(L, rx, rz, true); }

    /** @param write whether it's to be so from now on (not for whoever only looks) */
    static Links links(ServerLevel L, int rx, int rz, boolean write) {
        Studio.Data d = Studio.Data.get(L);
        String name = "p|v|" + rx + "|" + rz, was = d.find(name);
        if (was != null) return Links.load(was);
        boolean before = d.find(StudioRegions.planName(MIDDLE, rx, rz)) != null;
        List<Integer> free = new ArrayList<>();
        for (int c = 0; c < 16; c++) {
            int i = rx * 4 + c / 4, j = rz * 4 + c % 4;
            if (before || d.has(i, j) || through(L, i, j, Shaft.SALT_SB) || through(L, i, j, Shaft.SALT_LS)) continue;
            free.add(c);
        }
        java.util.Collections.shuffle(free, new java.util.Random(StudioMaze.mix(L.getSeed(), rx, rz, 0x1ADDE2L)));
        java.util.Random r = new java.util.Random(StudioMaze.mix(L.getSeed(), rx, rz, 0x1ADDE3L));
        List<Integer> down = new ArrayList<>(), up = new ArrayList<>();
        int[] ladder = {-1, -1};
        for (int n = 1 + r.nextInt(2); n > 0 && !free.isEmpty(); n--) down.add(free.removeFirst());
        for (int n = 1 + r.nextInt(2); n > 0 && !free.isEmpty(); n--) up.add(free.removeFirst());
        for (int level = 0; level < 2; level++) if (rigging(L, level, rx, rz) && !free.isEmpty()) ladder[level] = free.removeFirst();
        Links l = new Links(down, up, ladder);
        if (write) d.write(name, l.save());
        return l;
    }

    /** Whether one of the long stairwells stands in the middle of a cell: SALT_SB, from the middle level down to the Basement (through the bottom one), or SALT_LS, up to Level 0 (through the top one). */
    static boolean through(ServerLevel L, int i, int j, long salt) {
        int cell = StudioBuilder.CELL, cx = i * cell + cell / 2, cz = j * cell + cell / 2;
        int tx = Math.floorDiv(cx, net.lal.backrooms.BackroomsGenerator.TILE), tz = Math.floorDiv(cz, net.lal.backrooms.BackroomsGenerator.TILE);
        int[] c = Shaft.cellCenter(L.getSeed(), tx, tz, salt);
        return c[0] == cx && c[1] == cz && (salt != Shaft.SALT_LS || StudioLinks.hasLevel0Stair(L.getSeed(), tx, tz));
    }
}
