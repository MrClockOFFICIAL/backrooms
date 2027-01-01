package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

import net.lal.backrooms.clock.TownPlan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Goes over a whole town without a world: draws every chunk inside the rim, then asks whether anything was impossible to draw, whether every
 * bed, seat and workplace can be walked to from the plaza, and whether any building lets the sky in through its walls or roof.
 */
public final class TownCheck {
    private TownCheck() {}

    static final int LOW = TownPlan.G - 6, HIGH = 76, R = 648, N = 2 * R;
    /** What a block is to somebody walking (bits 0 to 4: its top in sixteenths; 31 a door) and to the weather (bit 5: shut). */
    private static final int DOOR = 31, SHUT = 32, SLIM = 64, RUNG = 128;

    public static final class Report {
        public final List<String> broken = new ArrayList<>(), closed = new ArrayList<>(), blind = new ArrayList<>(), unreached = new ArrayList<>(), leaks = new ArrayList<>();
        public final Map<String, Integer> counts = new TreeMap<>();
        public int marks, drawn;
    }

    private static int classify(BlockState s) {
        if (s.isAir()) return 0;
        if (s.getBlock() instanceof net.minecraft.world.level.block.LadderBlock) return RUNG;
        if (s.getBlock() instanceof TownBlocks.Door || s.getBlock() instanceof TownBlocks.Gate) return DOOR | SHUT;
        VoxelShape c = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        boolean shut = s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || n.contains("window") || n.endsWith("_stairs") || n.contains("glass");
        if (c.isEmpty()) return shut ? SHUT : 0;
        var b = c.bounds();
        int top = (int) Math.min(30, Math.ceil(b.maxY * 16));
        // something flat against a wall leaves room to pass
        boolean slim = b.getXsize() < .3 && (b.minX > .69 || b.maxX < .31) || b.getZsize() < .3 && (b.minZ > .69 || b.maxZ < .31);
        if (n.endsWith("_stairs")) top = 8;
        return top | (shut ? SHUT : 0) | (slim ? SLIM : 0);
    }

    private static int at(int x, int y, int z) { return ((x + R) * N + z + R) * HIGH + y - LOW; }

    public static Report run(long seed) {
        TownPlan p = TownPlan.of(seed);
        Report o = new Report();
        Map<Integer, List<TownCanvas.Mark>> marks = new TreeMap<>();
        TownCanvas rec = new TownCanvas();
        rec.plan = p;
        for (Lot l : p.lots) {
            rec.marks = new ArrayList<>();
            try {
                TownBuildings.draw(rec, l);
            } catch (RuntimeException e) {
                StackTraceElement[] t = e.getStackTrace();
                o.broken.add(l.type() + " " + e + " " + java.util.Arrays.stream(t).filter(q -> q.getClassName().contains(".Town")).limit(4).map(q -> q.getMethodName() + ":" + q.getLineNumber()).toList());
            }
            marks.put(l.id(), rec.marks);
            for (TownCanvas.Mark m : rec.marks) o.counts.merge(m.kind() + " " + m.tag(), 1, Integer::sum);
            o.marks += rec.marks.size();
        }
        byte[] w = new byte[N * N * HIGH];
        Map<BlockState, Integer> known = new ConcurrentHashMap<>();
        List<String> dark = java.util.Collections.synchronizedList(new ArrayList<>());
        List<String> bad = java.util.Collections.synchronizedList(new ArrayList<>());
        IntStream.range(0, N / 16).parallel().forEach(i -> {
            TownCanvas d = new TownCanvas();
            Map<BlockState, Integer> mine = new IdentityHashMap<>();
            for (int j = 0; j < N / 16; j++) {
                int x0 = i * 16 - R + 8 - 16, z0 = j * 16 - R + 8 - 16;
                x0 = Math.floorDiv(x0, 16) * 16;
                z0 = Math.floorDiv(z0, 16) * 16;
                if (Math.hypot(x0 + 8, z0 + 8) > TownPlan.WALL_OUT + 12) continue;
                try {
                    TownGen.draw(d, p, x0, z0);
                } catch (RuntimeException e) {
                    bad.add("chunk " + x0 + " " + z0 + " " + e);
                    continue;
                }
                for (int x = Math.max(-R, x0); x < Math.min(R, x0 + 16); x++) for (int z = Math.max(-R, z0); z < Math.min(R, z0 + 16); z++) for (int y = 0; y < HIGH; y++) {
                    BlockState s = d.get(x, LOW + y, z);
                    Integer k = mine.get(s);
                    if (k == null) mine.put(s, k = known.computeIfAbsent(s, TownCheck::classify));
                    w[((x + R) * N + z + R) * HIGH + y] = (byte) (int) k;
                    // a window with something solid right behind or before it can't be seen through
                    if ((k & SHUT) != 0 && s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING) && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("window")) {
                        net.minecraft.core.Direction f = s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
                        for (int q = -1; q <= 1; q += 2) if (TownCanvas.blocks(d.get(x + f.getStepX() * q, LOW + y, z + f.getStepZ() * q)) && (p.lot(x, z) == null || p.lot(x, z).type() != TownPlan.Type.BUSES && p.lot(x, z).type() != TownPlan.Type.MOTOR_POOL)) dark.add(  // (a bus or a lorry has seats behind its windows)
                                (p.lot(x, z) == null ? "NO_LOT" : p.lot(x, z).type().name()) + " window " + (q < 0 ? "from inside " : "from outside ") + x + " " + (LOW + y) + " " + z + " " + d.get(x + f.getStepX() * q, LOW + y, z + f.getStepZ() * q).getBlock());
                    }
                }
            }
        });
        o.broken.addAll(bad.stream().limit(20).toList());
        o.drawn = known.size();
        java.util.BitSet walk = walk(w), sky = sky(w);
        o.blind.addAll(dark);
        for (Lot l : p.lots) if (!l.type().yard()) {
            // in at the door and about: some floor inside the walls that you can get to
            int in = 0;
            for (int x = l.x0() + 1; x < l.x1(); x++) for (int z = l.z0() + 1; z < l.z1(); z++) if (walk.get(at(x, l.y(), z)) || walk.get(at(x, l.y() + 1, z))) in++;
            if (in < 6) o.closed.add(l.type() + "#" + l.id() + " hours " + l.hour() + " " + in + " cells");
        }
        for (Lot l : p.lots) {
            boolean said = false, wet = false;
            for (TownCanvas.Mark m : marks.get(l.id())) {
                BlockPos b = m.at();
                if (b.getY() < LOW + 1 || b.getY() >= LOW + HIGH - 3) continue;
                boolean ok = false;
                for (int dx = -1; dx <= 1 && !ok; dx++) for (int dz = -1; dz <= 1 && !ok; dz++) for (int dy = -1; dy <= 1 && !ok; dy++) if (dx == 0 || dz == 0) ok = walk.get(at(b.getX() + dx, b.getY() + dy, b.getZ() + dz));
                if (!ok) { o.unreached.add(l.type() + "#" + l.id() + " hours " + l.hour() + " " + m.kind() + ":" + m.tag() + " " + local(l, b) + (m.kind() == TownCanvas.DOOR ? " outside it " + front(p, w, l) : "")); said = true; }
                boolean inside = b.getX() > l.x0() && b.getX() < l.x1() && b.getZ() > l.z0() && b.getZ() < l.z1();
                if (inside && shut(l.type()) && !wet && m.kind() <= TownCanvas.WORK && sky.get(at(b.getX(), b.getY() + 1, b.getZ()))) { wet = true; o.leaks.add(l.type() + "#" + l.id() + " hours " + l.hour() + " " + local(l, b) + " by " + hole(l, w, b)); }
            }
        }
        return o;
    }

    /** Down below: from the street through every manhole and hatch, and back up, a player's height at a time and never dropping: what can't be got to. */
    public static List<String> under(long seed) {
        TownPlan p = TownPlan.of(seed);
        final int lo = TownWorks.SPRING - 3, high = TownPlan.Y + 4 - lo;
        java.util.BitSet full = new java.util.BitSet(N * N * high), rung = new java.util.BitSet();
        Map<Integer, Integer> rails = new ConcurrentHashMap<>();
        List<String> bad = java.util.Collections.synchronizedList(new ArrayList<>());
        java.util.stream.IntStream.range(-41, 41).parallel().forEach(cx -> {
            TownCanvas d = new TownCanvas();
            for (int cz = -41; cz < 41; cz++) {
                if (Math.hypot(cx * 16 + 8, cz * 16 + 8) > TownPlan.WALL_OUT + 12) continue;
                try { TownGen.draw(d, p, cx * 16, cz * 16); } catch (RuntimeException e) { bad.add("chunk " + cx * 16 + " " + cz * 16 + " " + e + " " + e.getStackTrace()[0]); continue; }
                java.util.BitSet f = new java.util.BitSet(), r = new java.util.BitSet();
                for (int x = Math.max(-R, cx * 16); x < Math.min(R, cx * 16 + 16); x++) for (int z = Math.max(-R, cz * 16); z < Math.min(R, cz * 16 + 16); z++) for (int y = 0; y < high; y++) {
                    BlockState s = d.get(x, lo + y, z);
                    if (s.isAir()) continue;
                    int i = ((x + R) * N + z + R) * high + y;
                    if (s.getBlock() instanceof net.minecraft.world.level.block.LadderBlock || s.is(net.minecraft.world.level.block.Blocks.IRON_TRAPDOOR)) r.set(i);
                    else if (s.is(TownBlocks.get("railing"))) rails.put(i, s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING).getOpposite().get2DDataValue());
                    else if (!(s.getBlock() instanceof TownBlocks.Door) && !s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) f.set(i);
                }
                synchronized (full) { full.or(f); rung.or(r); }
            }
        });
        java.util.function.IntPredicate room = i -> i % high < high - 1 && !full.get(i) && !full.get(i + 1), stand = i -> i % high > 0 && room.test(i) && (full.get(i - 1) || rung.get(i) || rung.get(i - 1));
        java.util.BitSet seen = new java.util.BitSet();
        java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
        int start = ((0 + R) * N - 596 + R) * high + TownPlan.Y - lo;
        seen.set(start);
        q.add(start);
        while (!q.isEmpty()) {
            int i = q.poll();
            if ((rung.get(i) || rung.get(i - 1)) && stand.test(i + 1) && !seen.get(i + 1)) { seen.set(i + 1); q.add(i + 1); }
            if (i % high > 1 && stand.test(i - 1) && !seen.get(i - 1)) { seen.set(i - 1); q.add(i - 1); }
            for (net.minecraft.core.Direction o : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                Integer mine = rails.get(i);
                if (mine != null && mine == o.get2DDataValue()) continue;
                int to = i + (o.getStepX() * N + o.getStepZ()) * high;
                if (to < high || to >= (long) N * N * high - high) continue;
                for (int dy = 1; dy >= -1; dy--) {
                    int j = to + dy;
                    Integer his = rails.get(j);
                    if (!stand.test(j) || seen.get(j) || his != null && his == o.getOpposite().get2DDataValue() || dy == 1 && full.get(i + 2) || dy == -1 && full.get(to + 1)) continue;
                    seen.set(j);
                    q.add(j);
                }
            }
        }
        java.util.function.Function<BlockPos, Boolean> got = b -> { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 1; y++) if (seen.get(((b.getX() + x + R) * N + b.getZ() + z + R) * high + b.getY() + y - lo)) return true; return false; };
        Map<String, BlockPos> want = TownWorks.places(p);
        want.forEach((n, b) -> { if (!got.apply(b)) bad.add(n + " at " + b.toShortString()); });
        if (System.getenv("CLOCK_WHY") != null) want.forEach((n, b) -> {                               // a map of what is round a place that can't be got to
            if (got.apply(b) || !n.startsWith("tunnel") && !n.startsWith("stair") && !n.startsWith("deep")) return;
            StringBuilder m = new StringBuilder("WHY " + n + "\n");
            for (int z = -14; z <= 14; z++) { for (int x = -24; x <= 24; x++) { int i = ((b.getX() + x + R) * N + b.getZ() + z + R) * high + b.getY() - lo; m.append(seen.get(i) ? '*' : full.get(i) ? full.get(i + 1) ? '#' : 'o' : !full.get(i - 1) ? '_' : full.get(i + 1) ? '-' : '.'); } m.append('\n'); }
            System.out.println(m);
        });
        bad.sort(null);
        bad.add(0, want.size() + " places below, " + seen.cardinality() + " cells walked");
        return bad;
    }

    /** What is in the six cells you'd come from, for a door nobody can get to. */
    private static String front(TownPlan p, byte[] w, Lot l) {
        StringBuilder s = new StringBuilder();
        for (int k = 0; k < 6; k++) {
            int x = l.doorX() + l.front().getStepX() * k, z = l.doorZ() + l.front().getStepZ() * k;
            s.append(p.ground(x, z)).append(':');
            for (int y = 0; y < 3; y++) s.append(w[at(x, l.y() + y, z)] & 255).append(y < 2 ? "/" : " ");
        }
        return s.toString();
    }

    /** Types with walls all round and doors to close: not the yards, nor the halls with bays that stand open. */
    static boolean shut(TownPlan.Type t) {
        return !t.yard() && switch (t) {
            case MARKET_HALL, FIRE, BUSES, MOTOR_POOL, CLOCK_WORKS, FACTORY, WAREHOUSE, SHELL, FRAME, WATCHTOWER -> false;
            default -> true;
        };
    }

    /** A place in a building's own directions. */
    static String local(Lot l, BlockPos b) {
        net.minecraft.core.Direction in = l.front().getOpposite(), right = l.front().getClockWise();
        int x0 = l.doorX() + in.getStepX() - right.getStepX() * l.doorU(), z0 = l.doorZ() + in.getStepZ() - right.getStepZ() * l.doorU(), dx = b.getX() - x0, dz = b.getZ() - z0;
        return "(" + (dx * right.getStepX() + dz * right.getStepZ()) + "," + (b.getY() - l.y()) + "," + (dx * in.getStepX() + dz * in.getStepZ()) + ")";
    }

    /** From a wet place indoors, where the way out goes through the building's edge. */
    private static String hole(Lot l, byte[] w, BlockPos from) {
        var seen = new java.util.HashSet<BlockPos>();
        var q = new java.util.ArrayDeque<BlockPos>();
        q.add(from.above());
        while (!q.isEmpty()) {
            BlockPos b = q.poll();
            if (!seen.add(b)) continue;
            if (b.getX() <= l.x0() || b.getX() >= l.x1() || b.getZ() <= l.z0() || b.getZ() >= l.z1() || b.getY() > l.y() + 45) return local(l, b);
            for (var f : net.minecraft.core.Direction.values()) {
                BlockPos n = b.relative(f);
                if (n.getY() >= LOW && n.getY() < LOW + HIGH && (w[at(n.getX(), n.getY(), n.getZ())] & SHUT) == 0) q.add(n);
            }
        }
        return "?";
    }

    private static boolean clear(int c) { return (c & 31) == 0 || (c & 31) == DOOR || (c & SLIM) != 0; }

    /** Everywhere somebody three blocks tall can walk to from the plaza, through doors, a block up or down at a time. */
    private static java.util.BitSet walk(byte[] w) {
        java.util.BitSet seen = new java.util.BitSet(w.length);
        int[] q = new int[1 << 24];
        int h = 0, t = 0;
        int s = at(30, TownPlan.Y, 3);
        q[t++] = s;
        seen.set(s);
        int[] d = {HIGH, -HIGH, N * HIGH, -N * HIGH};
        while (h != t) {
            int i = q[h++ & q.length - 1];
            if ((w[i] & RUNG) != 0) for (int e = -1; e <= 1; e += 2) if ((w[i + e] & RUNG) != 0 && !seen.get(i + e)) { seen.set(i + e); q[t++ & q.length - 1] = i + e; }
            for (int e : d) for (int up = -1; up <= 1; up++) {
                int n = i + e + up;
                if (n < 1 || n + 3 >= w.length || seen.get(n)) continue;
                int y = n % HIGH;
                if (y < 1 || y > HIGH - 5) continue;
                int c = w[n] & 255, b = w[n - 1] & 255, k = c & 31;
                boolean stand = k > 0 && k <= 9 || clear(c) && (b & 31) >= 14 && (b & 31) <= 16 || (c & RUNG) != 0;
                if (!stand || !clear(w[n + 1] & 255) || !clear(w[n + 2] & 255)) continue;
                if (up == 1 && !clear(w[i + 3] & 255) || up == -1 && !clear(w[n + 3] & 255)) continue;
                seen.set(n);
                q[t++ & q.length - 1] = n;
            }
        }
        return seen;
    }

    private static java.util.BitSet sky(byte[] w) {
        java.util.BitSet seen = new java.util.BitSet(w.length);
        int[] q = new int[1 << 25];
        int h = 0, t = 0;
        for (int i = HIGH - 1; i < w.length; i += HIGH) if ((w[i] & SHUT) == 0) { seen.set(i); q[t++ & q.length - 1] = i; }
        int[] d = {HIGH, -HIGH, N * HIGH, -N * HIGH, 1, -1};
        while (h != t) {
            int i = q[h++ & q.length - 1], y = i % HIGH;
            for (int e : d) {
                if (e == 1 && y == HIGH - 1 || e == -1 && y == 0) continue;
                int n = i + e;
                if (n < 0 || n >= w.length || seen.get(n) || (w[n] & SHUT) != 0) continue;
                seen.set(n);
                q[t++ & q.length - 1] = n;
            }
        }
        return seen;
    }
}
