package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeDreams;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Pipe Dreams' maze: everything can be reached, it has loops, its edges meet whichever side is built first, and the ways between the depths can be walked. */
public class PipeMazeClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    static final int S = Maze.S;

    static void shape(long seed) {
        Map<Maze.Kind, Integer> share = new EnumMap<>(Maze.Kind.class);
        int ends = 0, nodes = 0, loops = 0, ways = 0, stretches = 0;
        for (int d = 0; d < Maze.DEPTHS; d++) {
            int R = 6;
            Set<Long> open = new HashSet<>(), seen = new HashSet<>();
            for (int i = -R; i < R; i++) for (int j = -R; j < R; j++) {
                Maze.Plan p = Maze.of(seed, i, j, d);
                stretches++;
                if (p.down != null) ways++;
                loops += p.segs.size() - p.nodes.size() + 1;
                for (Maze.Node n : p.nodes) {
                    long links = p.segs.stream().filter(s -> s.alongX() ? s.line() == n.z && (s.from() == n.x || s.to() == n.x) : s.line() == n.x && (s.from() == n.z || s.to() == n.z)).count();
                    if (n.x > i * S && n.x < i * S + S - 1 && n.z > j * S && n.z < j * S + S - 1) { nodes++; if (links == 1) ends++; }
                }
                for (int z = 0; z < S; z++) for (int x = 0; x < S; x++) {
                    int c = p.at(i * S + x, j * S + z);
                    if (c == 0) continue;
                    open.add(BlockPos.asLong(i * S + x, 0, j * S + z));
                    share.merge(p.kindOf(c), 1, Integer::sum);
                }
                for (int k = 0; k < S; k++) {                                                                  // the edges, seen from both sides
                    Maze.Plan e = Maze.of(seed, i + 1, j, d), s = Maze.of(seed, i, j + 1, d);
                    int x = i * S + S, z = j * S + k, a = i * S + k, b = j * S + S;
                    check((p.at(x, z) != 0) == (e.at(x, z) != 0) && (p.at(x - 1, z) != 0) == (e.at(x - 1, z) != 0), "the edge along x doesn't meet at " + x + " " + z + ", depth " + d);
                    check((p.at(a, b) != 0) == (s.at(a, b) != 0) && (p.at(a, b - 1) != 0) == (s.at(a, b - 1) != 0), "the edge along z doesn't meet at " + a + " " + b + ", depth " + d);
                }
            }
            ArrayDeque<Long> q = new ArrayDeque<>();
            Maze.Node n = Maze.of(seed, 0, 0, d).nodes.getFirst();
            q.add(BlockPos.asLong(n.x, 0, n.z)); seen.add(q.peek());
            while (!q.isEmpty()) {
                BlockPos at = BlockPos.of(q.poll());
                for (int k = 0; k < 4; k++) {
                    long to = BlockPos.asLong(at.getX() + (k == 0 ? 1 : k == 1 ? -1 : 0), 0, at.getZ() + (k == 2 ? 1 : k == 3 ? -1 : 0));
                    if (open.contains(to) && seen.add(to)) q.add(to);
                }
            }
            int cut = 0;                                                                                         // (round the rim, a tunnel may only join up outside)
            for (long o : open) { BlockPos b = BlockPos.of(o); if (!seen.contains(o) && b.getX() >= (1 - R) * S && b.getX() < (R - 1) * S && b.getZ() >= (1 - R) * S && b.getZ() < (R - 1) * S) cut++; }
            check(cut == 0, cut + " blocks of tunnel can't be reached on depth " + d + ", seed " + seed);
        }
        double all = share.values().stream().mapToInt(a -> a).sum();
        StringBuilder b = new StringBuilder();
        for (var e : share.entrySet()) b.append(String.format(" %s %.0f%%", e.getKey(), 100 * e.getValue() / all));
        System.out.printf("[pipes] seed %d:%s; dead ends %.0f%% of crossings, %.1f loops and %.2f ways down a stretch%n", seed, b, 100. * ends / nodes, loops / (double) stretches, ways / (double) stretches);
        for (Maze.Kind k : Maze.Kind.values()) check(share.containsKey(k), "no " + k + " anywhere, seed " + seed);
        check(share.get(Maze.Kind.STEAM) == share.values().stream().mapToInt(a -> a).max().getAsInt(), "the steam tunnels aren't the most common");
        check(ends > nodes / 50 && loops > stretches, "no dead ends, or no loops");
    }

    /** The longest tunnels of a kind near the start, seen from one end, and as they are with a light on. */
    static void look(ClientGameTestContext ctx, TestServerContext server, Maze.Kind k) {
        for (int n = 0; n < 2; n++) {
            int N = n;
            server.runOnServer(s -> {
                ServerLevel L = PipeDreams.level(s);
                java.util.List<Object[]> all = new java.util.ArrayList<>();
                for (int i = -4; i < 4; i++) for (int j = -4; j < 4; j++) {
                    Maze.Plan p = Maze.of(L.getSeed(), i, j, 0);
                    for (Maze.Seg g : p.segs) if (g.kind() == k && Math.floorDiv(g.alongX() ? g.from() : g.line(), S) == i && Math.floorDiv(g.alongX() ? g.line() : g.from(), S) == j) all.add(new Object[]{g, g.to() - g.from()});
                }
                all.sort((a, b) -> (Integer) b[1] - (Integer) a[1]);
                Maze.Seg g = (Maze.Seg) all.get(Math.min(all.size() - 1, N * 3))[0];
                double at = g.from() + (k.special() ? 1.5 : 3.2), y = Maze.floorY(0);
                s.getPlayerList().getPlayers().getFirst().teleportTo(L, g.alongX() ? at : g.line() + .5, y, g.alongX() ? g.line() + .5 : at, Set.of(), g.alongX() ? -90 : 0, 2, false);
            });
            ctx.waitTicks(70);
            ctx.takeScreenshot("pipes_" + k.name().toLowerCase(java.util.Locale.ROOT) + "_" + n);
        }
        server.runCommand("effect give @p night_vision 5 0 true");
        ctx.waitTicks(15);
        ctx.takeScreenshot("pipes_" + k.name().toLowerCase(java.util.Locale.ROOT) + "_seen");
        ctx.waitTicks(110);
    }

    /** Whether somebody can stand with their feet here. */
    static boolean stand(ServerLevel L, BlockPos p) {
        BlockState at = L.getBlockState(p);
        if (at.getBlock() instanceof LadderBlock) return true;
        return at.getCollisionShape(L, p).isEmpty() && L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty() && !L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty();
    }

    /** Walks from one floor to the other over the real blocks: a step up or down at a time, or a ladder. */
    static boolean climbs(ServerLevel L, BlockPos from, BlockPos to) {
        ArrayDeque<BlockPos> q = new ArrayDeque<>(); Set<BlockPos> seen = new HashSet<>();
        q.add(from); seen.add(from);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (p.equals(to)) return true;
            boolean ladder = L.getBlockState(p).getBlock() instanceof LadderBlock;
            for (int dy = -1; dy <= 1; dy++) for (int k = 0; k < 5; k++) {
                BlockPos n = p.offset(k == 0 ? 1 : k == 1 ? -1 : 0, dy, k == 2 ? 1 : k == 3 ? -1 : 0);
                if (k == 4 && !ladder && !(L.getBlockState(n).getBlock() instanceof LadderBlock)) continue;
                if (n.distManhattan(from) > 40 || !stand(L, n)) continue;
                if (seen.add(n)) q.add(n);
            }
        }
        return false;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        long t = System.nanoTime();
        for (long seed : new long[]{1, 42, -7_777_777_777L, 9223372036854775807L}) shape(seed);
        System.out.printf("[pipes] %.0f ms for four seeds%n", (System.nanoTime() - t) / 1e6);
        TheEndClientTest.quiet();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode creative @p"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("execute as @p run backrooms go pipe_dreams");
            for (int k = 0; k < 400 && !server.computeOnServer(s -> PipeDreams.in(s.getPlayerList().getPlayers().getFirst().level())); k++) ctx.waitTick();
            check(server.computeOnServer(s -> PipeDreams.in(s.getPlayerList().getPlayers().getFirst().level())), "the command doesn't bring you here");
            ctx.waitTicks(60);
            for (Maze.Kind k : new Maze.Kind[]{Maze.Kind.STEAM, Maze.Kind.DARK, Maze.Kind.WARM, Maze.Kind.SQUEEZE, Maze.Kind.DIG, Maze.Kind.GARAGE}) look(ctx, server, k);
            // the blocks are what the plan says, and both kinds of way between depths can be climbed
            String wrong = server.computeOnServer(s -> {
                ServerLevel L = PipeDreams.level(s);
                int ladders = 0, stairs = 0;
                for (int i = 1; i < 40 && (ladders < 3 || stairs < 3); i++) for (int d = 0; d < Maze.DEPTHS - 1; d++) {
                    Maze.Way w = Maze.way(L.getSeed(), i % 7, i / 7, d);
                    if (w == null || (w.stairs() ? stairs : ladders) >= 3) continue;
                    BlockPos up = new BlockPos(w.x(), Maze.floorY(d), w.line()), down = new BlockPos(w.x(), Maze.floorY(d + 1), w.line());
                    if (!climbs(L, down, up)) return "no way up at " + down + (w.stairs() ? " (stairs)" : " (ladder)");
                    if (!climbs(L, up, down)) return "no way down at " + up + (w.stairs() ? " (stairs)" : " (ladder)");
                    if (w.stairs()) stairs++; else ladders++;
                }
                return ladders < 3 || stairs < 3 ? "only found " + ladders + " ladders and " + stairs + " stairs" : null;
            });
            check(wrong == null, wrong);
        }
    }
}
