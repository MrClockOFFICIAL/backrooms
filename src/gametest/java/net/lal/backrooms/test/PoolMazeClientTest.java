package net.lal.backrooms.test;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolBuilder.Col;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.PoolMaze;
import net.lal.backrooms.pools.PoolMaze.Kind;
import net.lal.backrooms.pools.PoolMaze.Space;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Poolrooms as a maze: over many regions it is all joined up, with the wanted exits, dead ends and loops; in a world, every space can be walked or swum to and back from, no
 * water leaks, few lines of sight are long; the open regions have two or three ways in; ground from the older layouts is left as it was, with a way across the seam; a plan is the
 * same after a restart and a changed config; and building a cell is about as quick as it was.
 */
public class PoolMazeClientTest implements FabricClientGameTest {
    private static final int D = PoolBuilder.WALK[PoolBuilder.MAIN], NW = Integer.MIN_VALUE;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        shape();
        PoolConfig.get().layout = "v3";
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p water_breathing 99999 0 true");
            Poolrooms.pauseBuilding = true;
            System.out.println("[pmaze] " + server.computeOnServer(s -> old(s.getLevel(Poolrooms.KEY))));
            System.out.println("[pmaze] " + server.computeOnServer(s -> region(s.getLevel(Poolrooms.KEY), 0, 0)));
            System.out.println("[pmaze] " + server.computeOnServer(s -> open(s.getLevel(Poolrooms.KEY))));
            photos(ctx, sp, server);
        } finally {
            PoolConfig.get().layout = "v3";
            PoolConfig.get().maze.exits = 3;
            Poolrooms.pauseBuilding = false;
        }
    }

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    // ------------------------------------------------------------------ the plan alone

    private static void shape() {
        int n = 60, rooms = 0, exits = 0, dead = 0, branches = 0, extra = 0, links = 0, sight = 0;
        Map<Kind, Integer> kinds = new EnumMap<>(Kind.class);
        for (int k = 0; k < n; k++) {
            PoolMaze m = new PoolMaze(5000L + k * 71, k % 7 - 3, k % 5 - 2, new PoolMaze.Params(), Kind.values()[Kind.POOL.ordinal() + k % 10], k % 2 == 0 ? Kind.values()[Kind.LOCKER_LABYRINTH.ordinal() + k / 2 % 20] : null,
                    k % 3 == 0 ? List.of(new PoolMaze.Fixed(Kind.WELL, 8, 10, 3, 3)) : List.of(), null, List.of(), (x, z) -> false);
            check(m.connected(), "a region is not all joined up:\n" + m.map());
            for (Space s : m.spaces) {
                rooms++;
                exits += s.degree;
                kinds.merge(s.kind, 1, Integer::sum);
                check(s.degree >= 1, "a room with no way in: " + s.kind + "\n" + m.map());
            }
            dead += m.deadBranches;
            branches += m.branches;
            extra += m.extra;
            links += m.links;
            sight = Math.max(sight, m.longestSight);
        }
        double e = exits / (double) rooms, d = dead / (double) branches, l = extra / (double) links;
        System.out.println(String.format(Locale.ROOT, "[pmaze] %d regions, %d rooms: %.2f ways out each, dead ends %.3f, loops %.3f, longest straight view %d; %s", n, rooms, e, d, l, sight, kinds));
        check(e >= 1.4 && e <= 3, "ways out per room: " + e);
        check(d >= 0.18 && d <= 0.32, "dead ends: " + d);
        check(l >= 0.08 && l <= 0.22, "loops: " + l);
        check(sight <= 32, "a straight view of " + sight);
    }

    // ------------------------------------------------------------------ one region in the world

    private static String region(ServerLevel L, int rx, int rz) {
        long t = System.nanoTime();
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) Poolrooms.ensure(L, rx * 2 + i, rz * 2 + j, 0);
        double ms = (System.nanoTime() - t) / 4e6;
        PoolConfig.get().layout = "v2";
        t = System.nanoTime();
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) Poolrooms.ensure(L, 60 + i, 60 + j, 0);
        double was = (System.nanoTime() - t) / 4e6;
        PoolConfig.get().layout = "v3";
        PoolBuilder b = Poolrooms.builder(L);
        PoolMaze m = b.mazeOf(rx, rz);
        System.out.println(m.map());
        picture(b, rx, rz, "maze_plan");
        String walk = walk(L, b, m, rx, rz);
        // the same after a restart, and with another config
        Col[][] c = columns(b, rx, rz);
        PoolConfig.get().maze.exits = 1;
        Poolrooms.clear();
        PoolBuilder b2 = Poolrooms.builder(L);
        Col[][] c2 = columns(b2, rx, rz);
        for (int x = 0; x < 128; x++) for (int z = 0; z < 128; z++)
            check(c[x][z].kind == c2[x][z].kind && c[x][z].floor == c2[x][z].floor && c[x][z].ceil == c2[x][z].ceil, "the plan changed after a restart at " + x + " " + z);
        PoolConfig.get().maze.exits = 3;
        return walk + "; " + sight(L, b2, m, rx, rz) + String.format(Locale.ROOT, "; %.0f ms a cell (the open floor: %.0f)", ms, was);
    }

    private static Col[][] columns(PoolBuilder b, int rx, int rz) {
        Col[][] c = new Col[128][128];
        for (int x = 0; x < 128; x++) for (int z = 0; z < 128; z++) c[x][z] = b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z);
        return c;
    }

    private static String walk(ServerLevel L, PoolBuilder b, PoolMaze m, int rx, int rz) {
        Col[][] c = columns(b, rx, rz);
        int open = 0, stairs = 0, wet = 0, deep = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 128; x++) for (int z = 0; z < 128; z++) {
            Col a = c[x][z];
            if (a.kind != Col.OPEN) continue;
            open++;
            if (a.step != null) stairs++;
            int wx = rx * 128 + x, wz = rz * 128 + z;
            if (!a.noFloor) check(!L.getBlockState(p.set(wx, a.floor, wz)).isAir(), "no floor at " + p);
            if (!a.noCeil) check(!L.getBlockState(p.set(wx, a.ceil, wz)).isAir(), "no ceiling at " + p);
            if (a.water == NW) continue;
            wet++;
            if (a.water - a.floor >= 2) deep++;
            int top = a.noCeil ? a.water : Math.min(a.water, a.ceil - 1);                      // (an underwater tunnel is full to its ceiling, below the water line)
            for (int y = Math.max(a.floor + 1, top - 2); y <= top; y++) {
                BlockState s = L.getBlockState(p.set(wx, y, wz));
                check(!s.getFluidState().isEmpty(), "no water at " + wx + " " + y + " " + wz + ": " + s);
                for (Direction d : Direction.Plane.HORIZONTAL) check(!L.getBlockState(p.set(wx + d.getStepX(), y, wz + d.getStepZ())).isAir(), "water leaks at " + wx + " " + y + " " + wz + " to the " + d + ", " + at(m, x, z));
            }
        }
        return "region " + rx + "," + rz + ": " + open + " open columns (" + stairs + " steps, " + wet + " wet, " + deep + " to swim), " + reach(L, b, m, rx, rz);
    }

    /** Every room and passage can be got to from the first one and left again, in the real blocks; every special stretch both ways, or one way only if it is meant to be. */
    static String reach(ServerLevel L, PoolBuilder b, PoolMaze m, int rx, int rz) {
        PoolWalk w = new PoolWalk(L, rx, rz);
        Space first = m.spaces.getFirst();
        int start = -1;
        for (int x = first.a * 4 + 1; x < (first.a + first.w) * 4 && start < 0; x++) for (int z = first.b * 4 + 1; z < (first.b + first.d) * 4 && start < 0; z++) if (b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z).kind == Col.OPEN) start = w.stand(x, z);
        check(start >= 0, "nowhere to stand in the first room");
        java.util.BitSet out = w.flood(start, false), back = w.flood(start, true);
        java.util.BitSet both = (java.util.BitSet) out.clone(), stuck = (java.util.BitSet) out.clone();
        both.and(back);
        stuck.andNot(back);
        StringBuilder bad = new StringBuilder();
        for (Space s : m.spaces) {
            boolean in = false;
            for (int x = s.a * 4 + 1; x < (s.a + s.w) * 4; x++) for (int z = s.b * 4 + 1; z < (s.b + s.d) * 4; z++) in |= PoolWalk.any(both, x, z);
            if (!in) bad.append(" ").append(s.kind).append(" at ").append(s.a * 4).append(",").append(s.b * 4);
        }
        for (int a = 0; a < 32; a++) for (int q = 0; q < 32; q++) if (m.owner[a][q] == PoolMaze.HALL) {
            boolean in = false;
            for (int x = 1; x < 4; x++) for (int z = 1; z < 4; z++) in |= PoolWalk.any(both, a * 4 + x, q * 4 + z);
            if (!in && bad.length() < 900) for (int x = a * 4 - 7; x < a * 4 + 12; x++) {               // what is round it: from above, x down the page
                bad.append("\n  ").append(x).append(" ");
                for (int z = q * 4 - 14; z < q * 4 + 18; z++) bad.append(x < 0 || z < 0 || x > 127 || z > 127 ? ' ' : PoolWalk.any(both, x, z) ? 'b' : PoolWalk.any(out, x, z) ? 'o' : PoolWalk.any(back, x, z) ? 'k' : w.stand(x, z) >= 0 ? '?'
                        : b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z).kind == Col.OPEN ? 'x' : '#');
            }
            if (!in) bad.append(" passage ").append(a * 4).append(",").append(q * 4).append(m.run[a][q] > 0 ? m.runs.get(m.run[a][q] - 1).way().toString() : "");
        }
        check(bad.isEmpty(), "cannot be got to and left again in region " + rx + "," + rz + ":" + bad + "\n" + m.map());
        Map<PoolMaze.Way, Integer> ways = new EnumMap<>(PoolMaze.Way.class);
        int breath = 0;
        for (PoolMaze.Run q : m.runs) {
            int len = q.n() * 4;
            java.util.function.IntPredicate mine = c -> {
                int x = c / 128, z = c % 128, i = q.alongX() ? x - q.a() * 4 : z - q.b() * 4, t = q.alongX() ? z - q.b() * 4 : x - q.a() * 4;
                return i >= -1 && i <= len + 1 && t >= 1 && t <= 3;
            };
            int one = -1, two = -1;
            for (int t = 1; t <= 3; t++) {
                if (one < 0) one = q.alongX() ? w.stand(q.a() * 4, q.b() * 4 + t) : w.stand(q.a() * 4 + t, q.b() * 4);
                if (two < 0) two = q.alongX() ? w.stand(q.a() * 4 + len + 1, q.b() * 4 + t) : w.stand(q.a() * 4 + t, q.b() * 4 + len + 1);
            }
            String at = q.way() + " at " + q.a() * 4 + "," + q.b() * 4 + " of region " + rx + "," + rz;
            check(one >= 0 && two >= 0, "nowhere to stand at an end of " + at);
            boolean there = w.flood(one, false, mine).get(two), here = w.flood(two, false, mine).get(one);
            if (q.way().oneWay()) check(q.flip() ? here && !there : there && !here, at + " is not one-way: " + there + " " + here + (q.flip() ? " (flipped)" : ""));
            else check(there && here, at + " cannot be gone through: " + there + " " + here);
            ways.merge(q.way(), 1, Integer::sum);
            if (q.way() == PoolMaze.Way.SWIM || q.way() == PoolMaze.Way.CULVERT) {
                int run = 0;
                for (int i = 0; i < len; i++) {
                    int x = q.a() * 4 + (q.alongX() ? i : 2), z = q.b() * 4 + (q.alongX() ? 2 : i);
                    run = w.air(x, D, z) ? 0 : run + 1;
                    breath = Math.max(breath, run);
                }
            }
        }
        check(breath <= 20, "a swim of " + breath + " blocks without air");
        check(stuck.cardinality() < 60, stuck.cardinality() + " spots to be stuck in, the first at " + stuck.nextSetBit(0) / PoolWalk.H / 128 + "," + stuck.nextSetBit(0) / PoolWalk.H % 128);
        return "all " + m.spaces.size() + " rooms and every passage reached and left again (" + both.cardinality() + " spots, " + stuck.cardinality() + " to be stuck in); stretches " + ways + ", longest swim without air " + breath + "; " + objects(L, b, rx, rz);
    }

    /** Everything that was put down is there, on a wall that is there or a floor that is there, and wet where it is under water. */
    static String objects(ServerLevel L, PoolBuilder b, int rx, int rz) {
        var t = b.thingsOf(rx, rz);
        for (var e : t.all().entrySet()) {
            BlockState s = L.getBlockState(e.getKey());
            check(s.is(e.getValue().getBlock()), "at " + e.getKey() + " there is " + s + ", not " + e.getValue());
        }
        Map<String, Integer> n = new java.util.TreeMap<>();
        for (var p : t.placed) {
            var spec = net.lal.backrooms.pools.PoolProps.spec(p.name());
            n.merge(spec.group(), 1, Integer::sum);
            for (int k = 0; k < spec.parts().size(); k++) {
                var q = spec.parts().get(k);
                BlockPos at = p.at().offset(net.lal.backrooms.studio.StudioProps.offset(q, p.facing()));
                BlockState s = L.getBlockState(at);
                String what = p.name() + " at " + at + ": " + s;
                check(s.is(net.lal.backrooms.pools.PoolProps.get(p.name())) && !s.getShape(L, at).isEmpty(), "not whole: " + what);
                Col c = b.column(PoolBuilder.MAIN, at.getX(), at.getZ());
                if (p.forced()) continue;
                check(s.getFluidState().isEmpty() == (at.getY() > c.water), "wet or dry the wrong way: " + what);
                if (spec.group().startsWith("wall")) check(L.getBlockState(at.relative(p.facing().getOpposite())).isCollisionShapeFullBlock(L, at.relative(p.facing().getOpposite())), "no wall behind " + what);
                if (!spec.group().equals("wall") && !spec.group().equals("float") && q.y() == 0) check(L.getBlockState(at.below()).isCollisionShapeFullBlock(L, at.below()), "no floor under " + what);
            }
        }
        return t.placed.size() + " objects " + n + ", scenes " + t.scenes.stream().map(s -> s.substring(0, s.indexOf('@'))).toList();
    }

    private static String at(PoolMaze m, int x, int z) {
        int o = m.owner[x >> 2][z >> 2];
        return "(" + (o >= 0 ? m.spaces.get(o).kind : "passage") + ")";
    }

    /** Lines of sight, in the world, from the passages and ordinary rooms: how many are long. */
    private static String sight(ServerLevel L, PoolBuilder b, PoolMaze m, int rx, int rz) {
        Random r = new Random(4);
        ServerPlayer p = L.getServer().getPlayerList().getPlayers().getFirst();
        int n = 0, over = 0, far = 0;
        List<Double> all = new ArrayList<>();
        while (n < 3000) {
            int x = r.nextInt(128), z = r.nextInt(128), o = m.owner[x >> 2][z >> 2];
            Col c = b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z);
            if (c.kind != Col.OPEN || o >= 0 && (m.spaces.get(o).kind == Kind.HALL || m.spaces.get(o).kind == Kind.GREAT)) continue;
            double a = r.nextInt(3) == 0 ? r.nextInt(4) * Math.PI / 2 : r.nextDouble() * Math.PI * 2;
            Vec3 eye = new Vec3(rx * 128 + x + 0.5, D + 1.62, rz * 128 + z + 0.5), to = eye.add(Math.cos(a) * 100, 0, Math.sin(a) * 100);
            var hit = L.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            double d = hit.getLocation().distanceTo(eye);
            if (Math.abs(hit.getLocation().x - rx * 128 - 64) > 64 || Math.abs(hit.getLocation().z - rz * 128 - 64) > 64) continue;       // (out into ground not built yet)
            n++;
            all.add(d);
            if (d > 28) over++;
            if (d > 32) far++;
        }
        all.sort(null);
        check(over * 100 <= n, over + " of " + n + " lines of sight are over 28 blocks");
        return String.format(Locale.ROOT, "of %d lines of sight half are under %.1f blocks and 99 in 100 under %.1f; %d over 28, %d over 32", n, all.get(n / 2), all.get(n * 99 / 100), over, far);
    }

    // ------------------------------------------------------------------ open regions, and older ground

    private static String open(ServerLevel L) {
        PoolBuilder b = Poolrooms.builder(L);
        int n = 0, open = 0;
        int[] near = null;
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            n++;
            if (b.mazeOf(x, z) != null) continue;
            open++;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if ((i | j) != 0) check(b.mazeOf(x + i, z + j) != null, "two open regions touch at " + x + " " + z);
            if (near == null || Math.abs(x) + Math.abs(z) < Math.abs(near[0]) + Math.abs(near[1])) near = new int[]{x, z};
            int doors = 0;
            for (int t = 0; t < 128; t++) for (int side = 0; side < 4; side++) {               // counted on both sides of its walls
                int wx = x * 128 + (side == 0 ? 0 : side == 1 ? 127 : t), wz = z * 128 + (side == 2 ? 0 : side == 3 ? 127 : t);
                int ox = wx + PoolMaze.DX[side] * (side == 1 ? 1 : 0), oz = wz + PoolMaze.DZ[side] * (side == 3 ? 1 : 0);
                if (b.column(PoolBuilder.MAIN, wx, wz).kind == Col.OPEN && b.column(PoolBuilder.MAIN, ox, oz).kind == Col.OPEN
                        && b.column(PoolBuilder.MAIN, ox + (side == 0 ? -1 : side == 1 ? 1 : 0), oz + (side == 2 ? -1 : side == 3 ? 1 : 0)).kind == Col.OPEN) doors++;
            }
            check(doors >= 2 && doors <= 9, "an open region with " + doors + " columns of doorway at " + x + " " + z);
        }
        check(open > n / 14 && open < n / 6, open + " of " + n + " regions are open");
        return open + " of " + n + " regions are one open space, none touching, each with two or three ways in; the nearest at " + Arrays.toString(near);
    }

    private static String old(ServerLevel L) {
        PoolConfig.get().layout = "v1";
        Poolrooms.ensure(L, 20, 20, 0);
        PoolConfig.get().layout = "v2";
        Poolrooms.ensure(L, 21, 20, 0);                                                      // (the region next door has one old cell, this one two)
        Poolrooms.ensure(L, 22, 21, 0);
        long[] before = {hash(L, 20, 20), hash(L, 21, 20), hash(L, 22, 21)};
        PoolConfig.get().layout = "v3";
        for (int i = 18; i <= 23; i++) for (int j = 18; j <= 22; j++) Poolrooms.ensure(L, i, j, 0);
        check(hash(L, 20, 20) == before[0], "the maze changed a cell of the old five levels");
        check(hash(L, 21, 20) == before[1] && hash(L, 22, 21) == before[2], "the maze changed a cell of the open floor");
        PoolBuilder b = Poolrooms.builder(L);
        // every side of an old cell that meets the maze: a wall with one or two ways through
        int seams = 0, ways = 0, shut = 0;
        for (int[] q : new int[][]{{20, 20, 0}, {21, 20, PoolBuilder.MAIN}, {22, 21, PoolBuilder.MAIN}})
            for (int side = 0; side < 4; side++) {
                int i = q[0] + PoolMaze.DX[side], j = q[1] + PoolMaze.DZ[side];
                if (i == 20 && j == 20 || i == 21 && j == 20 || i == 22 && j == 21) continue;
                int through = 0;
                for (int t = 0; t < 64; t++) {
                    int x = side == 0 ? q[0] * 64 : side == 1 ? q[0] * 64 + 63 : q[0] * 64 + t, z = side == 2 ? q[1] * 64 : side == 3 ? q[1] * 64 + 63 : q[1] * 64 + t;
                    Col mine = b.column(PoolBuilder.MAIN, x + PoolMaze.DX[side], z + PoolMaze.DZ[side]);
                    if (mine.kind != Col.OPEN) continue;
                    check(mine.water == NW || mine.water < D, "water at a seam");
                    BlockPos at = new BlockPos(x, D, z);
                    if (L.getBlockState(at).isAir() || !L.getBlockState(at).getFluidState().isEmpty()) through++;
                }
                seams++;
                check(through <= 8, "a seam is open for " + through + " blocks");
                if (through > 0) ways++; else shut++;
            }
        check(ways >= seams / 2, "only " + ways + " of " + seams + " seams have a way through");
        String walk = walk(L, b, b.mazeOf(9, 10) == null ? null : b.mazeOf(9, 9), 9, 9);
        return "older cells unchanged; " + ways + " of " + seams + " seams have a way through, " + shut + " are plain wall; " + walk;
    }

    private static long hash(ServerLevel L, int i, int j) {
        long h = 1125899906842597L;
        for (int x = i * 64; x < i * 64 + 64; x++) for (int z = j * 64; z < j * 64 + 64; z++) for (int y = 100; y <= 200; y++) h = 31 * h + L.getBlockState(new BlockPos(x, y, z)).hashCode();
        return h;
    }

    // ------------------------------------------------------------------ pictures

    /** The region from above, a floor plan: white deck, blue water (darker is deeper), black walls. */
    private static void picture(PoolBuilder b, int rx, int rz, String name) {
        int k = 6;
        BufferedImage im = new BufferedImage(128 * k, 128 * k, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 128; x++) for (int z = 0; z < 128; z++) {
            Col c = b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z);
            int rgb = c.kind != Col.OPEN ? 0x26323A : c.water != NW ? new int[]{0xA9DCE3, 0x7CC4D2, 0x4FA3BC, 0x2F7F9F, 0x1C5B7E}[Math.min(4, c.water - c.floor - 1 < 0 ? 0 : c.water - c.floor - 1)]
                    : c.step != null ? 0xD8C9A4 : c.floor > D - 1 ? 0xE9DFC6 : c.floor < D - 1 ? 0xC9CFCB : 0xF7F5EE;
            for (int i = 0; i < k; i++) for (int j = 0; j < k; j++) im.setRGB(x * k + i, z * k + j, rgb);
        }
        try {
            java.nio.file.Files.createDirectories(Path.of("screenshots/pr"));
            javax.imageio.ImageIO.write(im, "png", Path.of("screenshots/pr/" + name + ".png").toFile());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void photos(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        Map<String, double[]> at = server.computeOnServer(s -> {
            ServerLevel L = s.getLevel(Poolrooms.KEY);
            PoolBuilder b = Poolrooms.builder(L);
            Map<String, double[]> out = new java.util.TreeMap<>();
            for (int rx = -2; rx <= 2; rx++) for (int rz = -2; rz <= 2; rz++) {
                PoolMaze m = b.mazeOf(rx, rz);
                if (m == null) continue;
                for (Space q : m.spaces) {
                    String n = "maze_" + q.kind.name().toLowerCase(Locale.ROOT);
                    if (out.containsKey(n)) continue;
                    double[] v = view(b, rx, rz, q.a * 4 + 1, q.b * 4 + 1, q.wide(), q.deep());
                    if (v != null) out.put(n, v);
                }
                for (PoolMaze.Run q : m.runs) {
                    int i = q.flip() ? q.n() * 4 + 1 : -1;
                    out.putIfAbsent("way_" + q.way().name().toLowerCase(Locale.ROOT), new double[]{rx * 128 + q.a() * 4 + (q.alongX() ? i + 0.5 : 2.5), D, rz * 128 + q.b() * 4 + (q.alongX() ? 2.5 : i + 0.5),
                            q.alongX() ? q.flip() ? 90 : -90 : q.flip() ? 180 : 0, 14});
                }
                if (rx == 0 && rz == 0) {
                    int k = 0;
                    Random r = new Random(3);
                    for (int t = 0; t < 4000 && k < 6; t++) {
                        int a = r.nextInt(30) + 1, c = r.nextInt(30) + 1;
                        if (m.owner[a][c] != PoolMaze.HALL) continue;
                        for (int side = 0; side < 4 && k < 6; side++) {
                            if (m.get(a, c, side) != PoolMaze.OPEN || m.get(a + PoolMaze.DX[side], c + PoolMaze.DZ[side], side) != PoolMaze.OPEN) continue;
                            out.put("maze_passage" + k++, new double[]{a * 4 + 2.5 - PoolMaze.DX[side], D, c * 4 + 2.5 - PoolMaze.DZ[side], new int[]{90, -90, 180, 0}[side], 12});
                            break;
                        }
                    }
                }
            }
            return out;
        });
        for (var e : at.entrySet()) {
            double[] v = e.getValue();
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                int i = PoolBuilder.cellOf(v[0]), j = PoolBuilder.cellOf(v[2]);
                for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
                    double ex = Math.max(0, Math.abs(v[0] - (i + di) * 64 - 32) - 32), ez = Math.max(0, Math.abs(v[2] - (j + dj) * 64 - 32) - 32);
                    if (ex < 26 && ez < 26) Poolrooms.ensure(L, i + di, j + dj, 0);
                }
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                p.teleportTo(L, v[0], v[1], v[2], java.util.Set.of(), (float) v[3], (float) v[4], false);
            });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot(TestScreenshotOptions.of(e.getKey()).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
        }
    }

    /** Just inside a corner of a room, looking across it. */
    private static double[] view(PoolBuilder b, int rx, int rz, int x0, int z0, int w, int d) {
        for (int k = 0; k < 4; k++) for (int in = 0; in < 3; in++) {
            int x = rx * 128 + ((k & 1) == 0 ? x0 + in : x0 + w - 1 - in), z = rz * 128 + ((k & 2) == 0 ? z0 + in : z0 + d - 1 - in);
            Col c = b.column(PoolBuilder.MAIN, x, z);
            if (c.kind != Col.OPEN || c.ceil - c.floor < 3) continue;
            double tx = rx * 128 + x0 + w / 2.0 - x - 0.5, tz = rz * 128 + z0 + d / 2.0 - z - 0.5;
            return new double[]{x + 0.5, Math.max(D, c.floor + 1), z + 0.5, Math.toDegrees(Math.atan2(-tx, tz)), 12};
        }
        return null;
    }
}
