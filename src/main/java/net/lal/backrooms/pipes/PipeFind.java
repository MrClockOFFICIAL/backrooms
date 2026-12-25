package net.lal.backrooms.pipes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.lal.backrooms.level1.Level1Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** What each kind of place in Pipe Dreams is called, and where the nearest one is. */
public final class PipeFind {
    private PipeFind() {}

    public static final String NAME = "Pipe Dreams";
    public static final List<String> THINGS = List.of("steam_tunnel", "dark_run", "warm_passage", "squeeze", "dig", "flooded_garage", "lower_garage", "boiler_room", "pump_room", "valve_room", "meter_room", "store_room", "break_room",
            "bare_room", "ladder", "stairs", "fisher_mill_entrance", "way_back");

    static String name(Maze.Kind k) {
        return switch (k) { case STEAM -> "steam tunnel"; case DARK -> "dark run"; case WARM -> "warm passage"; case SQUEEZE -> "squeeze"; case DIG -> "dig"; case GARAGE -> "flooded garage"; };
    }

    static String name(Rooms.What w) {
        return switch (w) { case BOILER -> "boiler room"; case PUMP -> "pump room"; case VALVES -> "valve room"; case METERS -> "meter room"; case STORE -> "store room"; case BREAK -> "break room"; case BARE -> "bare room"; case MILL -> "fisher mill entrance"; };
    }

    /** For /backrooms where. */
    public static String where(ServerLevel L, BlockPos at) {
        int d = Maze.depthAt(at.getY());
        Maze.Plan p = Maze.at(L.getSeed(), at.getX(), at.getZ(), d);
        int c = p.at(at.getX(), at.getZ());
        String s = "";
        for (Rooms.Room r : p.rooms) if (r.u(at.getX()) >= 0 && r.u(at.getX()) <= 4 && r.v(at.getZ()) >= 0 && r.v(at.getZ()) <= 3) s = ", " + name(r.what());
        if (s.isEmpty() && c != 0) s = ", " + (p.kindOf(c) == Maze.Kind.GARAGE && at.getY() < Maze.floorY(d) - 1 ? "lower garage" : name(p.kindOf(c)));
        return NAME + s + ", depth " + (d + 1) + " of " + Maze.DEPTHS + (Dangers.out(L, at) ? ", power out" : "");
    }

    /** The nearest of a kind of place, nearest first. */
    public static List<BlockPos> locate(ServerLevel L, String thing, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        if (thing.equals("way_back")) return new ArrayList<>(List.of(PipeDreams.start(L)));
        long seed = L.getSeed(), until = System.nanoTime() + 1_800_000_000L;
        int ci = Math.floorDiv(from.getX(), Maze.S), cj = Math.floorDiv(from.getZ(), Maze.S);
        for (int q = 0; q <= 40 && System.nanoTime() < until; q++) {
            for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                if (Math.max(Math.abs(a), Math.abs(b)) == q) for (int d = 0; d < Maze.DEPTHS; d++) in(Maze.of(seed, ci + a, cj + b, d), thing, out);
            }
            if (!out.isEmpty() && q > 0) break;
        }
        out.sort(Comparator.comparingDouble(o -> o.distSqr(from)));
        return out;
    }

    private static void in(Maze.Plan p, String thing, List<BlockPos> out) {
        int y = Maze.floorY(p.d);
        if (thing.equals("ladder") || thing.equals("stairs")) {
            if (p.down != null && p.down.stairs() == thing.equals("stairs")) out.add(new BlockPos(p.down.x(), y, p.down.line()));
            return;
        }
        String n = thing.replace('_', ' ');
        for (Rooms.Room r : p.rooms) if (name(r.what()).equals(n)) out.add(r.middle(p.d));
        for (Maze.Seg s : p.segs) {
            if (!name(s.kind()).equals(thing.equals("lower_garage") ? "flooded garage" : n)) continue;
            int e = (s.alongX() ? p.i : p.j) * Maze.S, g = (s.alongX() ? p.j : p.i) * Maze.S, lo = Math.max(s.from() + 1, e), hi = Math.min(s.to() - 1, e + Maze.S - 1), m = (lo + hi) / 2;      // (a tunnel runs on into the next stretch: only this one's part)
            if (hi - lo < 4) continue;
            if (thing.equals("lower_garage")) { int[] w = Places.well(p); if (w != null) out.add(new BlockPos(w[0], y - 5, w[1])); continue; }
            for (int k = 0; k < 8; k++) {                                                                        // (somewhere along it where you can stand)
                int t = m + (k + 1) / 2 * (k % 2 == 0 ? 1 : -1);
                for (int o = 0; o <= s.kind().half; o++) {
                    BlockPos at = s.alongX() ? new BlockPos(t, y, s.line() + o) : new BlockPos(s.line() + o, y, t);
                    if (t < lo || t > hi || s.line() < g || s.line() + o >= g + Maze.S || !PipeDreams.at(p, at.getX(), y, at.getZ()).isAir() || !PipeDreams.at(p, at.getX(), y + 1, at.getZ()).isAir()) continue;
                    out.add(at);
                    k = 99;
                    break;
                }
            }
        }
    }

    /** The Pipe Areas in the Parking Lot, nearest first: in front of the tunnel's mouth. */
    public static List<BlockPos> areas(ServerLevel G, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        int ri = Math.floorDiv(from.getX(), Level1Builder.CELL * 3), rj = Math.floorDiv(from.getZ(), Level1Builder.CELL * 3);
        for (int q = 0; q <= 30; q++) {
            for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) if (Math.max(Math.abs(a), Math.abs(b)) == q && net.lal.backrooms.level1.Level1.builder(G).pipes(ri + a, rj + b)) out.add(PipeArea.front(PipeArea.spot(G.getSeed(), ri + a, rj + b)));
            if (!out.isEmpty() && q > 2) break;
        }
        out.sort(Comparator.comparingDouble(o -> o.distSqr(from)));
        return out;
    }
}
