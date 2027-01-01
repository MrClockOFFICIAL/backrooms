package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

/**
 * Under the town. Fourteen down, the utility tunnels: one under every avenue and three rings, with rooms off them. Under those the Works: a
 * long gallery with an axle in it below each avenue, three gear halls to a gallery, and in the middle the great shaft, with the mainspring at
 * the bottom of it. What turns down there is drawn by the client from {@link #machines}, and the same angles say what it hits.
 */
public final class TownWorks {
    private TownWorks() {}

    /** Where your feet are in the tunnels; on the catwalks; on the halls' floors; at the mainspring. */
    public static final int TUNNEL = 129, WALK = 82, FLOOR = 62, SPRING = 22;
    static final int[] RINGS = {150, 338, 526}, HALLS = {110, 290, 490}, ROOMS = {80, 190, 240, 390, 430, 570}, MANHOLES = {128, 212, 310, 415, 550};
    static final double HALL = 19.6, HUB = 26.5;
    static final int END = 606;
    /** Rooms off the tunnels. */
    static final int PUMP = 0, POWER = 1, SHOP = 2, BREAK = 3, STORE = 4, HIDING = 5;

    // ------------------------------------------------------------------ what is where, a column at a time

    /** A column seen from its avenue: {@code a} along it from the middle, {@code b} to its right going out. */
    static final class Col {
        final int x, z, k;
        final double f, a, b;
        Col(int x, int z) {
            this.x = x; this.z = z;
            double cx = x + .5, cz = z + .5;
            f = Math.hypot(cx, cz);
            k = TownPlan.hour(cx, cz);
            double t = Math.toRadians(k * 30);
            a = cx * Math.sin(t) - cz * Math.cos(t);
            b = cx * Math.cos(t) + cz * Math.sin(t);
        }
    }

    private static int side(TownPlan p, int k, int slot) { return p.unit(k, slot, 200) < .5 ? 1 : -1; }
    static int room(TownPlan p, int k, int slot) { return slot == 2 ? HIDING : (int) (p.unit(k, slot, 201) * 6); }

    /** The world column at so far along an avenue and so far to the right of it. */
    static BlockPos at(int k, double a, double b, int y) {
        double t = Math.toRadians(k * 30);
        return new BlockPos((int) Math.floor(a * Math.sin(t) + b * Math.cos(t)), y, (int) Math.floor(-a * Math.cos(t) + b * Math.sin(t)));
    }

    /** The compass direction nearest to "to the right of avenue {@code k}" (or its left). */
    static Direction right(int k, int side) {
        double t = Math.toRadians(k * 30);
        return Direction.getApproximateNearest(Math.cos(t) * side, 0, Math.sin(t) * side);
    }

    static Direction out(int k) {
        double t = Math.toRadians(k * 30);
        return Direction.getApproximateNearest(Math.sin(t), 0, -Math.cos(t));
    }

    /** 0 rock; else a kind of air: 1 tunnel, 2 room, 3 hall, 4 gallery, 5 the great shaft, 6 what the town dug for itself. */
    private static int air(TownPlan p, Deep e, Col c, int y) {
        if (y >= TUNNEL && y < TUNNEL + 4) {
            if (c.a >= 34 && c.a <= END && Math.abs(c.b) < 2.5) return 1;
            for (int r : RINGS) if (Math.abs(c.f - r) < 2.5) return 1;
            for (int r : HALLS) if (Math.abs(c.a - r) < 1.1 && c.b >= 2 && c.b < 5 || Math.abs(c.a - r) < 5.5 && c.b > 4.4 && c.b < HALL) return 2;
            for (int i = 0; i < ROOMS.length; i++) {
                double d = Math.abs(c.a - ROOMS[i]);
                if (d > 6) continue;
                double b = c.b * side(p, c.k, i);
                if (d < 1.1 && b >= 2 && b < 5 && y < TUNNEL + 3 || d < 5.5 && b > 4.4 && b < 13.4) return 2;
            }
        }
        if (y >= TownBurrow.FEET[2] && y < TownBurrow.FEET[2] + 4 && TownBurrow.second(c)) return TownBurrow.WAY + 2;
        if (y >= SPRING - 1 && y < 105) {
            if (c.f < HUB && y >= SPRING) return 5;
            if (y >= WALK && y < WALK + 7 && c.a > 24 && c.a <= END - 4 && Math.abs(c.b) < 3) return 4;
            if (y >= FLOOR && y < 104) for (int r : HALLS) {
                double d = Math.hypot(c.a - r, c.b);
                if (d < HALL && y < 104 - Math.max(0, d - 12) * .5) return 3;
            }
        }
        for (int[] q : e.dug) if (c.x >= q[0] && c.x <= q[3] && y >= q[1] && y <= q[4] && c.z >= q[2] && c.z <= q[5]) return 6;
        return 0;
    }

    // ------------------------------------------------------------------ what the town dug for itself: the shed's ladder, the Base's bunker, the Low Town's stair

    record Deep(List<int[]> dug, BlockPos shed, BlockPos base, BlockPos quay, int quayWay) {}
    private static final Map<Long, Deep> DEEP = new java.util.concurrent.ConcurrentHashMap<>();
    /** The bunker under the Base: its floor. */
    public static final int BUNKER = 113;

    static Deep deep(TownPlan p) {
        return DEEP.computeIfAbsent(p.seed, k -> {
            List<int[]> l = new ArrayList<>();
            BlockPos shed = null, base = null, quay = null;
            int qw = 1;
            for (Lot o : p.lots) {
                if (o.type() == Type.GARDEN_SHED && shed == null) shed = local(o, 1, 4);
                if (o.type() == Type.BUNKER && base == null) base = local(o, 0, o.type().d - 3);
            }
            if (shed != null) {                                                                    // along the grid to the tunnel under the IX's avenue, which is z = 0
                int s = shed.getZ() > 0 ? 1 : -1;
                l.add(new int[]{shed.getX(), TUNNEL, Math.min(s * 2, shed.getZ()), shed.getX() + 1, TUNNEL + 2, Math.max(s * 2, shed.getZ())});
            }
            if (base != null) {
                int x = base.getX(), z = base.getZ(), to = (int) Math.floor((x + .5) * Math.tan(Math.toRadians(30)));      // the X's avenue runs at z = x tan 30
                l.add(new int[]{x, TUNNEL, Math.min(to, z), x + 1, TUNNEL + 2, Math.max(to, z)});
                TownGate.dig(l, x, z);
                l.add(new int[]{x - 14, BUNKER, z + 3, x + 14, BUNKER + 4, z + 13});                         // those from before
                l.add(new int[]{x - 1, BUNKER, z + 2, x + 1, BUNKER + 2, z + 2});
                l.add(new int[]{x + 4, BUNKER, z - 13, x + 12, BUNKER + 4, z - 3});                          // behind glass
                l.add(new int[]{x + 7, BUNKER, z - 2, x + 9, BUNKER + 2, z - 2});
                l.add(new int[]{x - 12, BUNKER, z - 13, x - 4, BUNKER + 4, z - 3});                          // the hand
                l.add(new int[]{x - 9, BUNKER, z - 2, x - 7, BUNKER + 2, z - 2});
            }
            // the easy way down is in the Low Town: open ground for a stair, as near its avenue (x = 0, z growing) as there is any
            search:
            for (int w = 12; w < 110; w++) for (int z = 245; z < 588; z++) for (int s : new int[]{1, -1}) {
                int x0 = s > 0 ? w : -2 - w;
                boolean ok = true;
                for (int i = -2; i <= 17 && ok; i++) for (int x = x0 - 1; x <= x0 + 2 && ok; x++) {
                    byte g = p.ground(x, z + i);
                    if (g != TownPlan.FREE && g != TownPlan.PAVED && !(i < 0 && (g == TownPlan.WALK || g == TownPlan.PATH)) || p.wet(x, z + i)) ok = false;
                    for (TownPlan.Lamp q : p.lampsIn(x, z + i)) if (Math.abs(q.x() - x) < 2 && Math.abs(q.z() - z - i) < 2) ok = false;
                    for (TownPlan.Thing q : p.thingsIn(x, z + i)) if (Math.abs(q.x() - x) < 2 && Math.abs(q.z() - z - i) < 2) ok = false;
                }
                if (!ok) continue;
                quay = new BlockPos(x0, TownPlan.Y, z);
                qw = s;
                l.add(new int[]{s > 0 ? 2 : x0, TUNNEL, z + 15, s > 0 ? x0 + 1 : -3, TUNNEL + 2, z + 17});
                break search;
            }
            return new Deep(l, shed, base, quay, qw);
        });
    }

    /** A point of a building's own floor, on its middle line and so far in from the front, as a world column. */
    private static BlockPos local(Lot o, int u, int v) {
        Direction in = o.front().getOpposite(), e = o.front().getClockWise();
        int k = u - o.doorU();
        return new BlockPos(o.doorX() + in.getStepX() * (1 + v) + e.getStepX() * k, 0, o.doorZ() + in.getStepZ() * (1 + v) + e.getStepZ() * k);
    }

    // ------------------------------------------------------------------ into the chunks

    private static BlockState B(String n) { return TownCanvas.B(n); }
    private static BlockState T(String n) { return ClockBlocks.tunnel(n).defaultBlockState(); }

    private static final int W = 20;

    static void draw(TownCanvas d, TownPlan p, double near) {
        if (near > END + 12) return;
        Deep e = deep(p);
        Col[] c = new Col[W * W];                                                        // the chunk, the block round it that the canvas keeps, and one more
        for (int i = 0; i < W; i++) for (int j = 0; j < W; j++) c[i * W + j] = new Col(d.minX - 1 + i, d.minZ - 1 + j);
        int lo = SPRING - 2, hi = TUNNEL + 5;
        byte[][] v = new byte[W * W][hi - lo + 1];
        boolean any = false;
        for (int q = 0; q < c.length; q++) for (int y = lo; y <= hi; y++) { v[q][y - lo] = (byte) air(p, e, c[q], y); any |= v[q][y - lo] != 0; }
        TownBurrow u = TownBurrow.of(p);
        any |= u.dig(v, W, d.minX - 1, d.minZ - 1, lo);
        if (any) for (int i = 1; i < W - 1; i++) for (int j = 1; j < W - 1; j++) {
            int q = i * W + j;
            Col o = c[q];
            for (int y = lo; y <= hi; y++) {
                int k = v[q][y - lo];
                if (k != 0) { d.air(o.x, y, o.z); continue; }
                int up = y < hi ? v[q][y + 1 - lo] : 0, down = y > lo ? v[q][y - 1 - lo] : 0, beside = Math.max(Math.max(v[q - W][y - lo], v[q + W][y - lo]), Math.max(v[q - 1][y - lo], v[q + 1][y - lo]));
                if (up != 0) d.put(o.x, y, o.z, burrow(up, y) ? u.floor(o.x, y, o.z) : floor(p, o, y, up));
                else if (beside != 0) d.put(o.x, y, o.z, burrow(beside, y) ? u.wall(o.x, y, o.z) : wall(p, o, y, beside));
                else if (down != 0) d.put(o.x, y, o.z, burrow(down, y) ? u.ceiling(o.x, y, o.z) : down == 6 ? ceiling(p, o) : B("soot_brick"));
            }
        }
        if (any) for (int i = 1; i < W - 1; i++) for (int j = 1; j < W - 1; j++) walks(d, p, c[i * W + j]);
        fit(d, p, e);
        if (any) u.fit(d, v, W, d.minX - 1, d.minZ - 1, lo);
        TownGate.draw(d, p);
    }

    /** Whether this is the tunnels' air rather than the Works' or the Base's. */
    private static boolean burrow(int k, int y) { return k == 1 || k == 2 || k >= TownBurrow.WAY || k == 6 && y > 120; }

    private static BlockState floor(TownPlan p, Col c, int y, int k) {
        double u = p.unit(c.x, c.z, 202);
        if (k == 6) return B("concrete_floor");
        if (k == 5) return c.f > 18 ? B("gear_plate") : B("iron");
        if (k == 4) return B("gear_plate");
        return u < .06 ? B("tar") : u < .5 ? B("gear_plate") : B("iron");
    }

    private static BlockState wall(TownPlan p, Col c, int y, int k) {
        double u = p.unit(c.x * 7L + y, c.z, 203);
        if (k == 6) return B(y == BUNKER ? "army_concrete" : "breeze");
        if (y % 14 == 0) return B("iron");
        int rib = (int) Math.round(Math.toDegrees(Math.atan2(c.b, k == 5 ? c.a : c.a - hall(c.a))) / 30);
        double off = Math.abs(Math.toDegrees(Math.atan2(c.b, k == 5 ? c.a : c.a - hall(c.a))) - rib * 30);
        if (k == 3 && off < 2.4) return B("brass_dark");
        return B(u < .08 ? "gear_plate" : "soot_brick");
    }

    private static int hall(double a) { return a < 200 ? HALLS[0] : a < 390 ? HALLS[1] : HALLS[2]; }

    private static BlockState ceiling(TownPlan p, Col c) {
        if (Math.floorMod(c.x, 5) == 0 && Math.floorMod(c.z, 5) == 0) return p.unit(c.x, c.z, 204) < .16 ? T("light_dead") : ClockBlocks.TUNNEL_LIGHT.defaultBlockState();
        return B("army_concrete");
    }

    private static double off(double f) { double m = 99; for (int r : RINGS) m = Math.min(m, Math.abs(f - r)); return m; }

    /** Everywhere below that there's a reason to go. */
    static Map<String, BlockPos> places(TownPlan p) {
        Map<String, BlockPos> m = new java.util.TreeMap<>();
        for (int k = 0; k < 12; k++) {
            for (int i = 0; i < ROOMS.length; i++) m.put("room " + k + "/" + i + " kind " + room(p, k, i), at(k, ROOMS[i], side(p, k, i) * 7.6, TUNNEL));
            for (int i = 0; i < 3; i++) {
                m.put("machine room " + k + "/" + i, at(k, HALLS[i], 12, TUNNEL));
                m.put("hall walk " + k + "/" + i, at(k, HALLS[i] + 17, 0, WALK));
                m.put("hall walk back " + k + "/" + i, at(k, HALLS[i] - 17, 0, WALK));
                m.put("hall floor " + k + "/" + i, at(k, HALLS[i] - 14.5, -8, FLOOR));
            }
            m.put("gallery end " + k, at(k, 598, 0, WALK));
            m.put("tunnel end " + k, at(k, 600, 0, TUNNEL));
            m.put("ring tunnel " + k, BlockPos.containing(TownPlan.px(k + .5, 338), TUNNEL, TownPlan.pz(k + .5, 338)));
        }
        m.put("mainspring", new BlockPos(0, SPRING, -20));
        m.put("great walk", new BlockPos(24, WALK, 0));
        TownBurrow.of(p).places(m);
        BlockPos g = TownGate.base(p);
        if (g != null) {
            m.put("base portal", TownGate.ring(p).west(3));
            m.put("base lever", TownGate.lever(p).west());
            m.put("base generator", TownGate.generator(p).north());
            for (int i = 0; i < 3; i++) m.put("base breaker " + i, TownGate.breaker(p, i).below().relative(i == 1 ? Direction.NORTH : Direction.SOUTH));
        }
        Deep e = deep(p);
        if (e.shed != null) m.put("the shed's ladder", e.shed.atY(TUNNEL)); else m.put("NO shed", BlockPos.ZERO);
        if (e.quay != null) m.put("the Low Town's stair", new BlockPos(e.quay.getX(), TUNNEL, e.quay.getZ() + 16)); else m.put("NO stair in the Low Town", BlockPos.ZERO);
        if (e.base == null) m.put("NO bunker", BlockPos.ZERO);
        else { m.put("base corridor", new BlockPos(e.base.getX() + 5, BUNKER, e.base.getZ())); m.put("base glass", new BlockPos(e.base.getX() + 8, BUNKER, e.base.getZ() - 5)); m.put("base hand", new BlockPos(e.base.getX() - 8, BUNKER, e.base.getZ() - 5)); m.put("base rows", new BlockPos(e.base.getX() + 1, BUNKER, e.base.getZ() + 6)); }
        return m;
    }

    /** For a look at it: the bunker, the shed's ladder, the stair ({@code which} 0 to 2). */
    public static BlockPos deep(TownPlan p, int which) { Deep e = deep(p); return which == 0 ? e.base : which == 1 ? e.shed : e.quay; }

    /** Places to stand and look from down there, for pictures: x, y, z, and what to look at. */
    public static Map<String, double[]> views(TownPlan p) {
        Map<String, double[]> m = new java.util.LinkedHashMap<>();
        TownBurrow u = TownBurrow.of(p);
        m.put("t1_avenue", new double[]{TownPlan.px(2, 176), TUNNEL, TownPlan.pz(2, 176), TownPlan.px(2, 240), TUNNEL + 1, TownPlan.pz(2, 240)});
        m.put("t1_pipes", new double[]{TownPlan.px(3, 176), TUNNEL, TownPlan.pz(3, 176), TownPlan.px(3, 240), TUNNEL + 1, TownPlan.pz(3, 240)});
        m.put("t2_spoke", new double[]{TownPlan.px(.5, 300), 122, TownPlan.pz(.5, 300), TownPlan.px(.5, 360), 123, TownPlan.pz(.5, 360)});
        m.put("t2_ring", new double[]{TownPlan.px(4.2, 460), 122, TownPlan.pz(4.2, 460), TownPlan.px(4.28, 460), 123, TownPlan.pz(4.28, 460)});
        for (int l = 3; l <= 8; l++) {
            int q = l, y = TownBurrow.FEET[l];
            var runs = u.runs.stream().filter(r -> r.layer() == q && r.hi() - r.lo() > 18 && Math.hypot(r.at(), r.lo()) < 420 && java.util.Arrays.stream(HALLS).noneMatch(h -> Math.hypot(r.alongX() ? new Col(r.lo() + 2, r.at()).a - h : new Col(r.at(), r.lo() + 2).a - h, r.alongX() ? new Col(r.lo() + 2, r.at()).b : new Col(r.at(), r.lo() + 2).b) < 26)).sorted(java.util.Comparator.comparingInt(r -> r.lo() - r.hi())).limit(3).toList();
            for (int i = 0; i < runs.size(); i++) {
                var r = runs.get(i);
                m.put("t" + l + "_way" + i, r.alongX() ? new double[]{r.lo() + 2, y, r.at() + .5, r.hi(), y + 1, r.at() + .5} : new double[]{r.at() + .5, y, r.lo() + 2, r.at() + .5, y + 1, r.hi()});
            }
            java.util.Set<Integer> had = new java.util.HashSet<>();
            for (var r : u.rooms) if (r.layer() == l && had.add(r.kind())) m.put("t" + l + "_room" + r.kind(), new double[]{r.x() - r.hx() + 1.5, y, r.z() - r.hz() + 1.5, r.x() + r.hx(), y + 1.2, r.z() + r.hz()});
        }
        for (int l = 1; l < 8; l++) for (var s : u.stairs) if (s.layer() == l) {
            m.put("t" + l + "_stair_top", new double[]{s.x() - 4.3, s.top(), s.z() - 4.3, s.x() + 2.5, s.top() - 1, s.z() + 1});
            m.put("t" + l + "_stair_foot", new double[]{s.x() + 5.3, s.bottom(), s.z() + 5.3, s.x() - 1, s.bottom() + 2.4, s.z() - 1});
            break;
        }
        BlockPos b = TownGate.base(p);
        if (b != null) {
            double x = b.getX() + .5, y = b.getY(), z = b.getZ() + .5;
            m.put("g_corridor", new double[]{x + 6, y, z, x + 29, y + 1, z});
            m.put("g_generator", new double[]{x + 18, y, z + 4, x + 23, y + 1, z + 13});
            m.put("g_switches", new double[]{x + 18, y, z - 5, x + 24, y + 1, z - 13});
            m.put("g_arms", new double[]{x - 18, y, z + 4, x - 25, y + 1, z + 12});
            m.put("g_maps", new double[]{x - 18, y, z - 4, x - 25, y + 1, z - 12});
            m.put("g_hall", new double[]{x + 33.5, y - 3, z - 8, x + 46, y - .5, z});
            m.put("g_hall_far", new double[]{x + 31, y - 1, z, x + 46, y - .5, z});
        }
        return m;
    }

    // ------------------------------------------------------------------ the catwalks

    static boolean walk(double f, double a, double b) {
        if (f < HUB) return f >= 22.4;
        for (int r : HALLS) { double d = Math.hypot(a - r, b); if (d < HALL) return d >= 16.4 || Math.abs(b) < 1.55; }
        return false;
    }

    private static boolean walk(int x, int z) { Col c = new Col(x, z); return walk(c.f, c.a, c.b); }

    private static void walks(TownCanvas d, TownPlan p, Col c) {
        if (walk(c.f, c.a, c.b)) {
            d.put(c.x, WALK - 1, c.z, TownBlocks.get("catwalk"));
            boolean gate = c.f < HUB ? stairs(c) == WALK : false;
            for (int r : HALLS) if (Math.abs(Math.abs(c.a - r) - 7) < 1.2 && Math.abs(c.b) < 2) gate = true;               // where the wheels go through
            if (!gate) for (Direction o : Direction.Plane.HORIZONTAL) {
                Col n = new Col(c.x + o.getStepX(), c.z + o.getStepZ());
                if (walk(n.f, n.a, n.b) || Math.abs(n.b) < 3 && n.f > HUB && !inHall(n) || n.f >= HUB && c.f < HUB || inHall(c) && !inHall(n)) continue;
                d.put(c.x, WALK, c.z, TownBlocks.get("railing").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, o.getOpposite()));
                break;
            }
        }
        if (c.f >= 17.2 && c.f < 18.4) d.put(c.x, SPRING, c.z, B("brass_dark"));                       // the barrel the spring lies in
        // the long stair down the great shaft: once round, sixty down
        double h = stairs(c);
        if (h > SPRING && h <= WALK) {
            int y = (int) Math.floor(h);
            boolean half = h - y >= .5;
            d.put(c.x, y - (half ? 0 : 1), c.z, half ? TownCanvas.slab("iron", false) : B("iron"));
            if (c.f < 19.3 && h < WALK - 1) d.put(c.x, half ? y + 1 : y, c.z, TownBlocks.get("railing").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.getApproximateNearest(c.x + .5, 0, c.z + .5)));
        }
    }

    private static boolean inHall(Col c) { for (int r : HALLS) if (Math.hypot(c.a - r, c.b) < HALL) return true; return false; }

    /** The height you stand at on the great shaft's stair, or 0 off it: it leaves the walk just past the XII and goes down with the clock. */
    static double stairs(Col c) {
        if (c.f < 18.4 || c.f >= 22.4) return 0;
        double t = TownPlan.dial(c.x + .5, c.z + .5) / 12;
        return t < .02 ? WALK : t > .985 ? 0 : Math.floor((WALK - (t - .02) / .965 * (WALK - SPRING)) * 2) / 2;
    }

    // ------------------------------------------------------------------ ladders, doors and furniture

    /** The metal one where the soldiers and the tunnels have them, the brass one in the Works [BRIEF 31 Dec]. */
    private static BlockState ladder(boolean brass, Direction face) { return (brass ? TownBlocks.get("brass_ladder") : net.lal.backrooms.level0.HomeBlocks.METAL_LADDER).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face); }

    /** The last column out along {@code b} that is still inside {@code lim}: a ladder there has the wall behind it. */
    static BlockPos edge(int k, double a, int side, double lim) {
        Direction o = right(k, side);
        BlockPos best = at(k, a, side * (lim - 1), 0);
        for (double b = lim - 1.6; b < lim; b += .1) {
            BlockPos q = at(k, a, side * b, 0);
            Col c = new Col(q.getX(), q.getZ()), n = new Col(q.getX() + o.getStepX(), q.getZ() + o.getStepZ());
            if (c.b * side < lim && n.b * side >= lim && Math.hypot(c.a - a, c.b) < lim && Math.hypot(n.a - a, n.b) >= lim) best = q;
        }
        return best;
    }

    private static void rungs(TownCanvas d, BlockPos q, int y0, int y1, Direction face) { rungs(d, q, y0, y1, face, false); }
    private static void rungs(TownCanvas d, BlockPos q, int y0, int y1, Direction face, boolean brass) { if (d.in(q.getX(), q.getZ())) for (int y = y0; y <= y1; y++) d.put(q.getX(), y, q.getZ(), ladder(brass, face)); }

    private static BlockState hatch(Direction face) { return Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(BlockStateProperties.HORIZONTAL_FACING, face); }

    private static void fit(TownCanvas d, TownPlan p, Deep e) {
        for (int k = 0; k < 12; k++) {
            Direction out = out(k);
            for (int m = 0; m < MANHOLES.length; m++) {                                              // from the road down into the tunnel
                if (k == TownPlan.BASE && MANHOLES[m] > 440) continue;
                BlockPos q = edge(k, MANHOLES[m], 1, 2.5);
                if (!d.in(q.getX(), q.getZ())) continue;
                byte g = p.ground(q.getX(), q.getZ());
                if (g != TownPlan.ROAD && g != TownPlan.LINE || p.wet(q.getX(), q.getZ())) continue;
                Direction f = right(k, 1).getOpposite();
                rungs(d, q, TUNNEL, TownPlan.G - 1, f);
                d.put(q.getX(), TownPlan.G, q.getZ(), hatch(f));
            }
            for (int r : HALLS) {
                Direction f = right(k, 1).getOpposite();
                BlockPos q = edge(k, r, 1, HALL), w = edge(k, r, -1, HALL);
                rungs(d, q, WALK, TUNNEL - 1, f, true);                                                     // from the machine room to the catwalk
                rungs(d, w, FLOOR, WALK - 1, f.getOpposite(), true);                                        // and from the catwalk to the floor
                if (d.in(w.getX(), w.getZ())) d.air(w.getX(), WALK, w.getZ());
                hall(d, p, k, r);
                for (int i = 0; i < 8; i++) { int s = i % 2 == 0 ? 5 : -5, b = 7 + i / 2 * 3; put(d, k, r + s, b, TUNNEL, i % 4 == 1 ? T("crate") : i % 4 == 2 ? TownBlocks.any("fisher_mill_workbench").defaultBlockState() : null); }
                sheet(d, p, at(k, r + 3, 12, TUNNEL), .25);
            }
            for (int i = 0; i < ROOMS.length; i++) room(d, p, k, i, out);
            for (int a = 40; a < END; a += 16) {                                                      // what runs along the tunnels
                if (p.unit(k, a, 205) < .22) put(d, k, a + 3, p.unit(k, a, 206) < .5 ? 1.9 : -1.9, TUNNEL, T("crate"));
                sheet(d, p, at(k, a + 7, -1.6, TUNNEL), .05);
            }
            if (k % 3 == 0) for (int a = 33; a <= END; a++) for (int s : new int[]{-1, 1}) {
                BlockPos q = at(k, a + .5, s * 1.9, TUNNEL + 3);
                if (d.in(q.getX(), q.getZ()) && d.get(q.getX(), q.getY(), q.getZ()).isAir()) d.put(q.getX(), q.getY(), q.getZ(), B(s < 0 ? "duct_pipe" : "duct_pipes").setValue(ClockBlocks.PipeBlock.AXIS, out.getAxis()));
            }
            for (int a = 30; a < END - 4; a += 12) for (int s : new int[]{-1, 1}) lamp(d, k, a, s * 2.4, WALK + 3, right(k, -s));
            for (int i = 0, a = 39; a < END; a += 9, i++) lampAt(d, at(k, a, i % 2 == 0 ? 1.6 : -1.6, TUNNEL + 2), right(k, i % 2 == 0 ? -1 : 1), TownBurrow.lamp(1, p.unit(k, a, 204) < .06, right(k, i % 2 == 0 ? -1 : 1)));
            for (int r : HALLS) for (int s : new int[]{-4, 4}) lampAt(d, at(k, r + s, 9, TUNNEL + 2), out(k, s), TownBurrow.lamp(1, false, out(k, s)));
            for (int i = 0; i < ROOMS.length; i++) for (int s : new int[]{-4, 4}) lampAt(d, at(k, ROOMS[i] + s, side(p, k, i) * 7, TUNNEL + 2), out(k, s), TownBurrow.lamp(1, p.unit(k, i * 9L + s, 204) < .12, out(k, s)));
        }
        for (int r : RINGS) for (int i = 0, n = (int) (r * .7); i < n; i++) {
            double h = i * 12.0 / n;
            BlockPos q = BlockPos.containing(TownPlan.px(h, r), TUNNEL + 2, TownPlan.pz(h, r));
            Direction f = Direction.getApproximateNearest(q.getX(), 0, q.getZ());
            if (i % 2 == 0) f = f.getOpposite();
            if (d.in(q.getX(), q.getZ())) lampAt(d, q, f, TownBurrow.lamp(1, p.unit(r, i, 204) < .06, f));
        }
        for (int i = 0; i < 12; i++) for (int y : new int[]{WALK + 4, 66, 48, 30}) { BlockPos q = at(i, 25.4, 0, y); lampAt(d, q, out(i).getOpposite()); }
        base(d, p, e);
        if (e.shed != null) {
            BlockPos q = e.shed;
            Direction f = q.getZ() > 0 ? Direction.NORTH : Direction.SOUTH;
            rungs(d, q, TUNNEL, TownPlan.G - 1, f);
            if (d.in(q.getX(), q.getZ())) d.put(q.getX(), TownPlan.G, q.getZ(), hatch(f));
        }
        if (e.quay != null) quay(d, p, e);
    }

    private static void put(TownCanvas d, int k, double a, double b, int y, BlockState s) {
        BlockPos q = at(k, a, b, y);
        if (s != null && d.in(q.getX(), q.getZ()) && d.get(q.getX(), y, q.getZ()).isAir()) d.put(q.getX(), y, q.getZ(), s);
    }

    private static void sheet(TownCanvas d, TownPlan p, BlockPos q, double chance) {
        if (p.unit(q.getX(), q.getZ(), 207) < chance && d.in(q.getX(), q.getZ()) && d.get(q.getX(), q.getY(), q.getZ()).isAir() && TownCanvas.blocks(d.get(q.getX(), q.getY() - 1, q.getZ()))) d.put(q.getX(), q.getY(), q.getZ(), ClockBlocks.PAPER);
    }

    /** A lamp on the wall: the nearest free place to it that has the wall behind. */
    private static void lamp(TownCanvas d, int k, double a, double b, int y, Direction face) { lampAt(d, at(k, a, b, y), face); }

    /** Which way a wall at the end of a room, along its avenue, looks: back over the room. */
    private static Direction out(int k, int s) { return s > 0 ? out(k).getOpposite() : out(k); }

    private static void lampAt(TownCanvas d, BlockPos q, Direction face) { lampAt(d, q, face, TownBlocks.WALL_LAMP.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face)); }

    static void lampAt(TownCanvas d, BlockPos q, Direction face, BlockState lamp) {
        for (int i = 0; i < 5; i++) {
            BlockPos w = q.relative(face, -1);
            if (!d.in(q.getX(), q.getZ())) return;
            if (!d.in(w.getX(), w.getZ()) || TownCanvas.blocks(d.get(w.getX(), w.getY(), w.getZ()))) { if (d.get(q.getX(), q.getY(), q.getZ()).isAir()) d.put(q.getX(), q.getY(), q.getZ(), lamp); return; }
            q = w;
        }
    }

    private static void room(TownCanvas d, TownPlan p, int k, int slot, Direction out) {
        int s = side(p, k, slot), a = ROOMS[slot];
        if (!d.touches(at(k, a, s * 9, 0).getX() - 12, at(k, a, s * 9, 0).getZ() - 12, at(k, a, s * 9, 0).getX() + 12, at(k, a, s * 9, 0).getZ() + 12)) return;
        Direction in = right(k, -s);
        BlockState bench = TownBlocks.any("fisher_mill_workbench").defaultBlockState(), crate = T("crate"), locker = facing("of_locker", in);
        switch (room(p, k, slot)) {
            case PUMP -> {
                for (int i = -4; i <= 4; i++) put(d, k, a + i, s * 12.6, TUNNEL, i % 3 == 0 ? T("valve") : B("iron"));
                for (int i = -4; i <= 4; i += 2) { put(d, k, a + i, s * 12.6, TUNNEL + 1, T("wall_panel")); put(d, k, a + i, s * 12.6, TUNNEL + 2, B("iron")); }
                for (int i : new int[]{-3, 3}) for (int y = 0; y < 2; y++) put(d, k, a + i, s * 8.5, TUNNEL + y, y == 0 ? B("brass_dark") : B("iron"));
            }
            case POWER -> {
                for (int i = -3; i <= 3; i++) for (int y = 0; y < 3; y++) if (Math.abs(i) != 2) put(d, k, a + i, s * 11.4, TUNNEL + y, y == 1 ? T("wall_panel") : B("gear_plate"));
                for (int i = -4; i <= 4; i++) { BlockPos q = at(k, a + i, s * 9.5, TUNNEL - 1); if (d.in(q.getX(), q.getZ())) d.put(q.getX(), q.getY(), q.getZ(), T("floor_hazard")); }
            }
            case SHOP -> {
                for (int i = -4; i <= 4; i += 2) put(d, k, a + i, s * 12.6, TUNNEL, bench);
                for (int i = -3; i <= 3; i += 3) put(d, k, a + i, s * 12.6, TUNNEL + 2, facing("town_wall_gear", in));
                put(d, k, a + 4.4, s * 7, TUNNEL, crate);
                put(d, k, a + 4.4, s * 8.2, TUNNEL, crate);
                put(d, k, a + 4.4, s * 7, TUNNEL + 1, crate);
            }
            case BREAK -> {
                put(d, k, a - 2, s * 9, TUNNEL, facing("dream_desk", in));
                put(d, k, a - 2, s * 10.3, TUNNEL, facing("dream_chair", in));
                put(d, k, a + 3, s * 12.4, TUNNEL, facing("lh_armchair_brown", in));
                for (int i = -4; i <= 0; i++) put(d, k, a + i, s * 12.7, TUNNEL, locker);
                put(d, k, a + 4.4, s * 7, TUNNEL, facing("home_bench", in));
                sheet(d, p, at(k, a + 1, s * 8, TUNNEL), .7);
            }
            case STORE -> {
                for (int i = -4; i <= 4; i += 2) for (int b = 7; b <= 12; b += 2) for (int y = 0; y < 1 + (int) (p.unit(a + i, b * 13L + k, 208) * 3); y++) if (Math.abs(i) > 1 || b > 8) put(d, k, a + i, s * b, TUNNEL + y, crate);
            }
            default -> {                                                                              // somewhere to crouch
                for (int i = -4; i <= 4; i++) if (Math.abs(i) > 1) for (int y = 0; y < 2; y++) put(d, k, a + i, s * 9.5, TUNNEL + y, y == 0 || i % 2 == 0 ? crate : null);
                for (int i = 2; i <= 4; i++) put(d, k, a + i, s * 12.7, TUNNEL, locker);
                put(d, k, a - 3, s * 12.4, TUNNEL, facing("home_bench", in));
                sheet(d, p, at(k, a - 1, s * 11.5, TUNNEL), .6);
            }
        }
    }

    private static BlockState facing(String n, Direction f) {
        BlockState s = TownBlocks.any(n).defaultBlockState();
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, f) : s;
    }

    /** Whether somebody crouched here is hidden: the back of a hiding room. */
    static boolean hide(ServerLevel L, BlockPos b) {
        if (b.getY() < TUNNEL - 1 || b.getY() > TUNNEL + 3) return false;
        Col c = new Col(b.getX(), b.getZ());
        TownPlan p = TownPlan.of(L);
        for (int i = 0; i < ROOMS.length; i++) if (Math.abs(c.a - ROOMS[i]) < 5.5 && c.b * side(p, c.k, i) > 9 && c.b * side(p, c.k, i) < 13.4 && room(p, c.k, i) == HIDING) return true;
        return false;
    }

    /** A gear hall's fixed parts: pillars under the walk, weights on chains, oil, and what the men have left. */
    private static void hall(TownCanvas d, TownPlan p, int k, int r) {
        BlockPos m = at(k, r, 0, 0);
        if (!d.touches(m.getX() - 22, m.getZ() - 22, m.getX() + 22, m.getZ() + 22)) return;
        for (int i = 0; i < 12; i++) {
            double t = Math.toRadians(i * 30 + 15);
            BlockPos q = at(k, r + Math.cos(t) * 17.4, Math.sin(t) * 17.4, 0);
            if (d.in(q.getX(), q.getZ())) for (int y = FLOOR; y < WALK - 1; y++) d.put(q.getX(), y, q.getZ(), B(y == FLOOR || y == WALK - 2 ? "brass_dark" : "iron"));
            if (i % 2 == 0) { BlockPos l = at(k, r + Math.cos(t - .26) * 18.6, Math.sin(t - .26) * 18.6, 0); lampAt(d, l.atY(i % 4 == 0 ? WALK + 3 : FLOOR + 4), Direction.getApproximateNearest(m.getX() - l.getX(), 0, m.getZ() - l.getZ())); }
        }
        for (int i = 0; i < 3; i++) {                                                                 // counterweights
            double t = p.unit(k, r * 5L + i, 209) * 6.28, e = 13 + p.unit(k, r * 5L + i, 210) * 1.5;
            BlockPos q = at(k, r + Math.cos(t) * e, Math.sin(t) * e, 0);
            if (Math.abs(Math.sin(t) * e) < 3.5) continue;
            int y0 = FLOOR + 5 + (int) (p.unit(k, r * 5L + i, 211) * 16);
            for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) if (d.in(q.getX() + x, q.getZ() + z)) {
                for (int y = y0; y < y0 + 4; y++) d.put(q.getX() + x, y, q.getZ() + z, B(y == y0 ? "brass_dark" : "iron"));
                if (x == 0 && z == 0) for (int y = y0 + 4; y < 104 && d.get(q.getX(), y, q.getZ()).isAir(); y++) d.put(q.getX(), y, q.getZ(), Blocks.IRON_CHAIN);
            }
        }
        for (int i = 0; i < 5; i++) {
            double t = p.unit(k, r * 7L + i, 212) * 6.28;
            put(d, k, r + Math.cos(t) * 15.3, Math.sin(t) * 15.3, FLOOR, i % 2 == 0 ? T("crate") : TownBlocks.any("fisher_mill_workbench").defaultBlockState());
        }
        sheet(d, p, at(k, r + 14.5, 5, FLOOR), .5);
    }

    // ------------------------------------------------------------------ the Low Town's stair, and the bunker

    private static void quay(TownCanvas d, TownPlan p, Deep e) {
        int x0 = e.quay.getX(), z0 = e.quay.getZ();
        for (int x = x0; x <= x0 + 1; x++) for (int i = 0; i <= 17; i++) {
            int z = z0 + i, y = Math.max(TUNNEL, TownPlan.G - i);
            if (!d.in(x, z)) continue;
            for (int h = y; h < TownPlan.Y + 3; h++) if (i < 15 || h < TUNNEL + 3) d.air(x, h, z);
            if (i >= 15) { if (i < 18) for (int h = TUNNEL + 3; h < TownPlan.G; h++) d.put(x, h, z, B("soot_brick")); continue; }
            d.put(x, y - 1, z, B("soot_brick"));
            d.put(x, y, z, net.lal.backrooms.dreamworld.DreamCanvas.stairs(TownBlocks.get("basalt_stairs"), Direction.NORTH, false));
            boolean inner = e.quayWay > 0 ? x == x0 : x == x0 + 1;
            if (inner && i > 0) d.put(x, TownPlan.Y, z, TownBlocks.get("railing").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, e.quayWay > 0 ? Direction.EAST : Direction.WEST));
        }
        for (int s : new int[]{-1, 2}) for (int i = 0; i <= 15; i++) { int x = x0 + s; if (d.in(x, z0 + i)) for (int h = Math.max(TUNNEL, TownPlan.G - i); h < TownPlan.G; h++) d.put(x, h, z0 + i, B("soot_brick")); }
        for (int x = x0; x <= x0 + 1; x++) if (d.in(x, z0 + 15)) d.put(x, TownPlan.Y, z0 + 15, TownBlocks.get("railing").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        lampAt(d, new BlockPos(x0, TUNNEL + 4, z0 + 11), e.quayWay > 0 ? Direction.EAST : Direction.WEST);
    }

    private static void base(TownCanvas d, TownPlan p, Deep e) {
        if (e.base == null) return;
        int x = e.base.getX(), z = e.base.getZ(), to = (int) Math.floor((x + .5) * Math.tan(Math.toRadians(30)));
        if (!d.touches(x - 18, Math.min(to, z) - 18, x + 18, Math.max(to, z) + 18)) return;
        Direction f = to < z ? Direction.NORTH : Direction.SOUTH;
        rungs(d, e.base, BUNKER, TownPlan.G - 1, f);
        if (d.in(x, z)) d.put(x, TownPlan.G, z, hatch(f));
        // its foot stands in the corridor: something to lean on
        for (int y = BUNKER; y < BUNKER + 4; y++) if (d.in(x, z - f.getStepZ())) d.put(x, y, z - f.getStepZ(), B("army_concrete"));
        // the tunnel's end of it: a steel door that wants the Base's key
        int m = (to + z) / 2;
        for (int k = 0; k < 2; k++) if (d.in(x + k, m)) for (int h = 0; h < 3; h++) d.put(x + k, TUNNEL + h, m, k == 1 ? B("iron") : TownBlocks.get("door_steel").defaultBlockState().setValue(TownBlocks.Door.FACING, to < z ? Direction.SOUTH : Direction.NORTH)
                .setValue(TownBlocks.Door.THIRD, h).setValue(TownBlocks.Door.LOCKED, true));
        // glass across the one room, a plinth in the other
        for (int u = x + 4; u <= x + 12; u++) for (int y = BUNKER; y <= BUNKER + 4; y++) if (d.in(u, z - 8)) d.put(u, y, z - 8, u == x + 4 || u == x + 12 || y == BUNKER + 4 ? B("iron") : Blocks.GLASS.defaultBlockState());
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (d.in(x - 8 + a, z - 9 + b)) d.put(x - 8 + a, BUNKER, z - 9 + b, a == 0 && b == 0 ? B("brass_dark") : TownCanvas.slab("brass_dark", false));
        if (d.in(x - 8, z - 9)) d.put(x - 8, BUNKER + 1, z - 9, HAND);
        for (int i = 0; i < 9; i++) { int u = x - 12 + i * 3; for (int v : new int[]{z + 5, z + 8, z + 11}) if (d.in(u, v)) d.put(u, BUNKER - 1, v, B("brass_dark")); }
        for (int u = x - 12; u <= x - 4; u += 2) if (d.in(u, z - 13)) d.put(u, BUNKER, z - 13, facing("of_locker", Direction.SOUTH));
        sheet(d, p, new BlockPos(x - 5, BUNKER, z - 5), 1);
        sheet(d, p, new BlockPos(x + 5, BUNKER, z - 5), 1);
    }

    /** The town clock's lost second hand on its plinth, still trying to turn. Take it. */
    public static final Block HAND = net.lal.backrooms.BackroomsMod.register("town_second_hand_stand", HandBlock::new,
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().sound(net.minecraft.world.level.block.SoundType.METAL).strength(2, 6).noLootTable().noOcclusion().lightLevel(s -> 4));

    public static class HandBlock extends Block {
        public HandBlock(Properties p) { super(p); }
        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) { return Block.box(1, 0, 6, 15, 6, 10); }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, BlockPos p, net.minecraft.world.entity.player.Player by, net.minecraft.world.phys.BlockHitResult hit) {
            if (l instanceof ServerLevel L) {
                L.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(TownTalk.SECOND_HAND);
                if (!by.getInventory().add(st)) by.drop(st, false, null);
                L.playSound(null, p, ClockMen.TICK, SoundSource.BLOCKS, 1, .5f);
                if (L.dimension() == ClockDimension.KEY) { TownData.get(L).s.handOut = true; TownData.get(L).setDirty(); }
            }
            return InteractionResult.SUCCESS;
        }
        @Override
        public void animateTick(BlockState s, net.minecraft.world.level.Level l, BlockPos p, net.minecraft.util.RandomSource r) {
            if (r.nextInt(4) == 0) l.playLocalSound(p.getX() + .5, p.getY() + .3, p.getZ() + .5, ClockMen.TICK, SoundSource.BLOCKS, .5f, 1.6f, false);
        }
    }

    /** A shallow crate of odd parts, for whoever's passing: two or three of them go in a pocket. */
    public static final Block CRATE = net.lal.backrooms.BackroomsMod.register("town_parts_crate", CrateBlock::new,
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().sound(net.minecraft.world.level.block.SoundType.WOOD).strength(1, 3).noLootTable().noOcclusion());

    public static class CrateBlock extends Block {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty FULL = net.minecraft.world.level.block.state.properties.BooleanProperty.create("full");
        public CrateBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FULL, true).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)); }
        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) { b.add(FULL, BlockStateProperties.HORIZONTAL_FACING); }
        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) { return Block.box(1, 0, 1, 15, 7, 15); }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, BlockPos p, net.minecraft.world.entity.player.Player by, net.minecraft.world.phys.BlockHitResult hit) {
            if (!s.getValue(FULL)) return InteractionResult.PASS;
            if (l instanceof ServerLevel L) {
                L.setBlock(p, s.setValue(FULL, false), 3);
                net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(ClockRdd.PART, 2 + L.getRandom().nextInt(2));
                if (!by.getInventory().add(st)) by.drop(st, false, null);
                L.playSound(null, p, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, .8f, 1.3f);
                if (L.dimension() == ClockDimension.KEY && by instanceof net.minecraft.server.level.ServerPlayer q && !q.isCreative()) TownLaw.took(L, q);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Behind the Twelve: the end of the second hand's own axle, with nothing on it. The hand fits. */
    public static final Block SPINDLE = net.lal.backrooms.BackroomsMod.register("town_spindle", SpindleBlock::new,
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().sound(net.minecraft.world.level.block.SoundType.METAL).strength(6, 40).noLootTable().noOcclusion());

    public static class SpindleBlock extends Block {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty FITTED = net.minecraft.world.level.block.state.properties.BooleanProperty.create("fitted");
        public SpindleBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FITTED, false)); }
        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) { b.add(FITTED); }
        @Override
        protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack st, BlockState s, net.minecraft.world.level.Level l, BlockPos p, net.minecraft.world.entity.player.Player by, net.minecraft.world.InteractionHand h, net.minecraft.world.phys.BlockHitResult hit) {
            if (!st.is(TownTalk.SECOND_HAND) || s.getValue(FITTED)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (l instanceof ServerLevel L && L.dimension() == ClockDimension.KEY) { st.consume(1, by); mend(L, p); }
            return InteractionResult.SUCCESS;
        }
        @Override
        public void animateTick(BlockState s, net.minecraft.world.level.Level l, BlockPos p, net.minecraft.util.RandomSource r) {
            if (r.nextInt(3) == 0) l.playLocalSound(p.getX() + .5, p.getY() + .5, p.getZ() + .5, ClockMen.TICK, SoundSource.BLOCKS, s.getValue(FITTED) ? 1 : .35f, s.getValue(FITTED) ? 1 : .6f, false);
        }
    }

    /** The town clock has its second hand again: no thirteenth hour for seven nights. */
    static void mend(ServerLevel L, BlockPos p) {
        TownData d = TownData.get(L);
        d.s.mended = TownTime.day(L) + 8;                                                         // tonight's midnight begins tomorrow
        d.s.handOut = true;
        d.setDirty();
        L.setBlock(p, SPINDLE.defaultBlockState().setValue(SpindleBlock.FITTED, true), 3);
        ClockAudio.strike(L, false);
        for (net.minecraft.server.level.ServerPlayer q : L.players()) TownThirteen.tell(L, q);
    }

    /** After the seventh night the soldiers come up and take it back; the plinth and the axle are as the town's memory says whenever somebody can see them. */
    static void hand(ServerLevel L) {
        TownData d = TownData.get(L);
        if (d.s.mended >= 0 && TownTime.day(L) >= d.s.mended) {
            d.s.mended = -1;
            d.s.handOut = false;
            d.setDirty();
            for (net.minecraft.server.level.ServerPlayer q : L.players()) TownThirteen.tell(L, q);
        }
        BlockPos up = TownTower.SPINDLE, down = plinth(TownPlan.of(L));
        if (L.hasChunkAt(up)) {
            BlockState s = L.getBlockState(up);
            if (s.is(SPINDLE) && s.getValue(SpindleBlock.FITTED) != d.s.mended >= 0) L.setBlock(up, s.setValue(SpindleBlock.FITTED, d.s.mended >= 0), 3);
        }
        if (down != null && L.hasChunkAt(down)) {
            BlockState s = L.getBlockState(down);
            if (d.s.handOut ? s.is(HAND) : s.isAir()) L.setBlock(down, d.s.handOut ? Blocks.AIR.defaultBlockState() : HAND.defaultBlockState(), 3);
        }
    }

    /** Where the soldiers keep it: under the Base. */
    static BlockPos plinth(TownPlan p) { BlockPos b = deep(p).base; return b == null ? null : new BlockPos(b.getX() - 8, BUNKER + 1, b.getZ() - 9); }

    // ------------------------------------------------------------------ what turns

    /**
     * One wheel: its middle, the way its axle points ({@code yaw} in degrees round from north, or lying flat), the radius to the roots of the
     * teeth and to their tips, how many and how broad (of the gap from one to the next), and how many of the town's ticks it takes to go round (less than nothing: the other way).
     */
    public record Wheel(double x, double y, double z, float yaw, boolean flat, float root, float tip, int teeth, float broad, float turn, float thick, boolean hurts) {
        public double angle(double time) { return Mth.positiveModulo(time / turn, 1) * Math.PI * 2; }
    }

    private static final Map<Integer, List<Wheel>> WHEELS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The wheels of one hall: {@code k} its avenue, {@code i} which of the three. Twelve plans, one to an avenue, each in three sizes. */
    public static List<Wheel> hall(int k, int i) {
        return WHEELS.computeIfAbsent(k * 3 + i, q -> {
            List<Wheel> l = new ArrayList<>();
            int r = HALLS[i];
            float yaw = k * 30;
            // the two that come up through the walk: a tooth, a gap, a tooth. How long you have is the avenue's own
            int teeth = 4 + (k + i) % 4;
            float turn = (teeth * (16 + (k * 5 + i * 3) % 9)) * (k % 2 == 0 ? 1 : -1);
            for (int s : new int[]{-1, 1}) wheel(l, k, r + s * 7, 0, WALK - 9.4, yaw, false, 8.6f, 12.2f, teeth + (s > 0 ? k % 2 : 0), .36f, s * turn * (s > 0 && k % 2 == 1 ? 1.25f : 1), .8f, true);
            wheel(l, k, r, 0, WALK + 5.3, yaw, false, 1.75f, 2.25f, 12, .5f, 90f, .7f, false);                    // on the axle itself
            // big ones standing each side of it, along the avenue
            for (int s : new int[]{-1, 1}) {
                float big = 5.5f + (k * 7 + i * 5 + (s > 0 ? 3 : 0)) % 4;
                wheel(l, k, r + ((k + i) % 3 - 1) * 3, s * (6.5 + (k + s) % 2), WALK + (k % 3 - 1) * 3, yaw + 90, false, big, big + 1.1f, (int) (big * 3), .5f, s * 260f * big / 6, 1.1f, false);
                if ((k + i + (s > 0 ? 1 : 0)) % 2 == 0) wheel(l, k, r - ((k + i) % 3 - 1) * 3 + 5, s * 11.4, WALK + 9, yaw + 90, false, 3.4f, 4.3f, 12, .5f, -s * 150f, .8f, false);
            }
            // two lying on the floor, biting: that's no place to stand
            float one = 5 + k % 3, two = 3.6f + (k + i) % 3 * .8f;
            double t = Math.toRadians(k * 47 + i * 120), gap = one + two + 1.05;
            double ca = Math.cos(t) * 3, cb = Math.sin(t) * 3;
            wheel(l, k, r + ca - Math.cos(t) * gap / 2, cb - Math.sin(t) * gap / 2, FLOOR + .7, 0, true, one, one + 1, (int) (one * 3), .5f, 300f, 1.2f, true);
            wheel(l, k, r + ca + Math.cos(t) * gap / 2, cb + Math.sin(t) * gap / 2, FLOOR + .7, 0, true, two, two + 1, (int) (two * 3), .5f, -300f * two / one, 1.2f, true);
            return List.copyOf(l);
        });
    }

    private static void wheel(List<Wheel> l, int k, double a, double b, double y, float yaw, boolean flat, float root, float tip, int teeth, float broad, float turn, float thick, boolean hurts) {
        double t = Math.toRadians(k * 30);
        l.add(new Wheel(a * Math.sin(t) + b * Math.cos(t), y, -a * Math.cos(t) + b * Math.sin(t), yaw, flat, root, tip, teeth, broad, turn, thick, hurts));
    }

    /** Every wheel in reach of a place. */
    public static List<Wheel> machines(double x, double z, double reach) {
        List<Wheel> l = new ArrayList<>();
        for (int k = 0; k < 12; k++) for (int i = 0; i < 3; i++) {
            double t = Math.toRadians(k * 30);
            if (Math.hypot(HALLS[i] * Math.sin(t) - x, -HALLS[i] * Math.cos(t) - z) < reach + 22) l.addAll(hall(k, i));
        }
        return l;
    }

    /** The time the machines go by: the town's, and in the thirteenth hour, while that stands still, one of their own that runs far faster. */
    public static double time(double clock, int left, int whole) { return left < 0 ? clock : clock + (whole - left) * TownTime.perTick() * ClockConfig.get().worksRush; }

    /** Whether a wheel has hold of somebody standing there ({@code at} their feet). */
    public static boolean hits(Wheel w, double time, Vec3 at, double high) {
        double dx = at.x - w.x, dz = at.z - w.z, an = w.angle(time);
        if (w.flat) {
            if (at.y > w.y + w.thick / 2 + .4 || at.y + high < w.y - w.thick / 2) return false;
            double d = Math.hypot(dx, dz);
            return d < w.tip + .3;
        }
        double t = Math.toRadians(w.yaw), along = dx * Math.sin(t) - dz * Math.cos(t), side = dx * Math.cos(t) + dz * Math.sin(t);
        if (Math.abs(along) > w.thick / 2 + .3) return false;
        for (double h = .1; h < high; h += .3) {
            double up = at.y + h - w.y, d = Math.hypot(side, up);
            if (d > w.tip) continue;
            if (d < w.root) return true;
            double q = Mth.positiveModulo((Math.atan2(side, up) - an) / (Math.PI * 2) * w.teeth + w.broad / 2, 1);
            if (q < w.broad + .3 / d * w.teeth / (Math.PI * 2)) return true;
        }
        return false;
    }

    private static final Map<UUID, Long> hurt = new HashMap<>();
    private static List<ClockManEntity> kept = new ArrayList<>();

    static void stop() { hurt.clear(); kept.clear(); TownBurrow.stop(); }

    static void init() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {                             // the lids lift by hand
            if (!(world instanceof ServerLevel L) || L.dimension() != ClockDimension.KEY || hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;
            BlockState s = L.getBlockState(hit.getBlockPos());
            if (!s.is(Blocks.IRON_TRAPDOOR)) return InteractionResult.PASS;
            L.setBlock(hit.getBlockPos(), s.cycle(BlockStateProperties.OPEN), 3);
            L.playSound(null, hit.getBlockPos(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1, .7f);
            return InteractionResult.SUCCESS;
        });
    }

    static void tick(ServerLevel L) {
        if (L.getGameTime() % 40 == 7) hand(L);
        long now = L.getGameTime();
        if (now % 40 == 5) hurt.keySet().removeIf(u -> L.getPlayerByUUID(u) == null);
        TownPlan p = TownPlan.of(L);
        double time = time(TownCars.clock(L), TownThirteen.on(L) ? TownData.get(L).s.thirteenLeft : -1, TownThirteen.whole());
        for (ServerPlayer q : L.players()) {
            if (q.getY() < TownPlan.Y - 2 && now % 20 == 3) kept(L, p, q);
            if (q.isSpectator() || q.getY() > TownPlan.Y - 2) continue;
            boolean works = q.getY() < 110;
            TownBurrow.tick(L, q);
            if (works && !q.isCreative() && now - hurt.getOrDefault(q.getUUID(), -99L) > 20) for (Wheel w : machines(q.getX(), q.getZ(), 4)) {
                if (!w.hurts || !hits(w, time, q.position(), q.getBbHeight())) continue;
                if (!q.hurtServer(L, L.damageSources().cramming(), ClockConfig.get().worksDamage)) break;        // still coming in, or just been hit: it doesn't push for nothing
                hurt.put(q.getUUID(), now);
                L.playSound(null, q.blockPosition(), ClockAudio.CRUNCH, SoundSource.BLOCKS, 1.4f, .9f + L.getRandom().nextFloat() * .2f);
                Vec3 away = q.position().subtract(w.x, w.y, w.z).multiply(1, 0, 1);
                double t = Math.toRadians(w.yaw), s = Math.signum((q.getX() - w.x) * Math.sin(t) - (q.getZ() - w.z) * Math.cos(t));
                Vec3 push = w.flat ? away.normalize().scale(.9) : new Vec3(Math.sin(t) * (s == 0 ? 1 : s), 0, -Math.cos(t) * (s == 0 ? 1 : s)).scale(.6);       // back the way you came, not over the side
                q.setDeltaMovement(push.x, .25, push.z);
                q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(q));
                break;
            }
            if (works && !q.isCreative() && q.getY() < SPRING + 6 && Math.hypot(q.getX(), q.getZ()) < 15.5 && now - hurt.getOrDefault(q.getUUID(), -99L) > 20) {
                hurt.put(q.getUUID(), now);
                L.playSound(null, q.blockPosition(), ClockAudio.CRUNCH, SoundSource.BLOCKS, 1.4f, .7f);
                q.hurtServer(L, L.damageSources().cramming(), ClockConfig.get().worksDamage);
            }
            if (works && now % 60 == 7) {
                double f = TownPlan.far(q.getX(), q.getZ()), near = 1e9;
                for (Wheel w : machines(q.getX(), q.getZ(), 30)) near = Math.min(near, q.position().distanceTo(new Vec3(w.x, w.y, w.z)));
                if (near < 60) L.playSound(null, q.blockPosition(), ClockAudio.GEARS, SoundSource.AMBIENT, (float) Mth.clamp(1.3 - near / 60, .15, 1), TownThirteen.on(L) ? 1.6f : 1);
                if (f < 60) L.playSound(null, new BlockPos(0, SPRING + 8, 0), ClockAudio.SPRING, SoundSource.AMBIENT, 3, 1);
            }
            if (works && now % 30 == 11) { Wheel w = hall(TownPlan.hour(q.getX(), q.getZ()), 0).get(0); if (q.position().distanceTo(new Vec3(w.x, w.y, w.z)) < 70) L.playSound(null, BlockPos.containing(w.x, w.y + 9, w.z), ClockAudio.ESCAPE, SoundSource.AMBIENT, 1.5f, 1); }
            if (now % 100 == 13 && q.getY() > TownBurrow.FEET[3] - 2 && !TownThirteen.on(L)) crew(L, p, q);
        }
    }

    // ------------------------------------------------------------------ who is down there

    /** The maintenance men, and one in four a guard: a few at a time, walking the tunnels near you. */
    private static void crew(ServerLevel L, TownPlan p, ServerPlayer q) {
        int l = TownBurrow.layer(q.blockPosition().getY()), y = TownBurrow.FEET[l];
        BlockPos base = TownGate.base(p);
        if (l == 3 && base != null && Math.abs(q.getZ() - base.getZ()) < 16 && q.getX() > base.getX() - 30 && q.getX() < base.getX() + 55) return;                  // that's the soldiers' own
        if (TownLives.round(L, q, 60, c -> c.tunnel && Math.abs(c.getY() - y) < 3).size() >= 5 - l || TownLives.now == null) return;                          // fewer the further down
        for (int t = 0; t < 20; t++) {
            double a = L.getRandom().nextDouble() * Math.PI * 2, r = 20 + L.getRandom().nextInt(30);
            BlockPos b = BlockPos.containing(q.getX() + Math.cos(a) * r, y, q.getZ() + Math.sin(a) * r);
            Col c = new Col(b.getX(), b.getZ());
            if (l == 1 ? c.a < 40 || c.a > END - 2 || Math.abs(c.b) > 1.4 && off(c.f) > 1.4 : !TownBurrow.of(p).open(l, b.getX(), b.getZ()) || L.getBlockState(b.below()).isAir()) continue;
            if (!L.hasChunkAt(b) || !L.getBlockState(b).isAir() || TownLives.now.seen(Vec3.atBottomCenterOf(b).add(0, 1.2, 0), 60)) continue;
            ClockManEntity m = ClockMen.TYPE.create(L, EntitySpawnReason.EVENT);
            if (m == null) return;
            Occupation[] jobs = {Occupation.TECHNICIAN, Occupation.ELECTRICIAN, Occupation.PLUMBER, Occupation.SECURITY};
            m.tunnel = true;
            m.setJob(jobs[L.getRandom().nextInt(4)]);
            m.setPos(b.getX() + .5, b.getY(), b.getZ() + .5);
            L.addFreshEntity(m);
            return;
        }
    }

    private static final String[] BEFORE = {"Ansel Minutt", "Dora Tickner", "Old Fobb", "Prudence Quarter", "Lemuel Stopwell", "Ida Lately", "Hob Pendle", "Mercy Noone", "Tobit Hourly"};

    /** What is kept under the Base: rows of those from before, stood up and stopped, and one of the others behind glass. */
    private static void kept(ServerLevel L, TownPlan p, ServerPlayer q) {
        BlockPos b = deep(p).base;
        if (b == null) return;
        kept.removeIf(ClockManEntity::isRemoved);
        boolean close = q.blockPosition().closerThan(new BlockPos(b.getX(), BUNKER, b.getZ()), 48);
        if (!close) { if (L.getNearestPlayer(b.getX(), BUNKER, b.getZ(), 60, e -> true) == null) { kept.forEach(c -> c.discard()); kept.clear(); } return; }
        if (!L.hasChunksAt(b.getX() - 14, b.getZ() - 14, b.getX() + 14, b.getZ() + 14)) return;
        if (kept.isEmpty()) {
            for (int i = 0; i < 27; i++) {
                ClockManEntity c = still(L, b.getX() - 12 + i % 9 * 3 + .5, b.getZ() + 5 + i / 9 * 3 + .5, (int) (p.unit(i, 0, 213) * (1 << 23)));
                if (c == null) return;
                int y = 1 + (int) (p.unit(i, 1, 213) * 40);
                c.plate = BEFORE[i % 9].split(" ")[0] + " " + BEFORE[(i * 4 + i / 9) % 9].split(" ")[1] + ". Started in the year " + y + ". Stopped in the year " + (y + 20 + (int) (p.unit(i, 2, 213) * 60)) + ", at " + (1 + (int) (p.unit(i, 3, 213) * 12)) + " o'clock exactly.";
                c.setYRot(180);
                c.yBodyRot = c.yHeadRot = 180;
            }
            ClockManEntity c = still(L, b.getX() + 8.5, b.getZ() - 10.5, -1);
            if (c != null) { c.getAttribute(Attributes.SCALE).setBaseValue(1.24); c.setYRot(180); c.yBodyRot = c.yHeadRot = 180; }                      // its back to the glass
        }
        if (TownThirteen.on(L)) for (ClockManEntity c : kept) if (c.hourless()) {
            float to = (float) (Mth.atan2(q.getZ() - c.getZ(), q.getX() - c.getX()) * Mth.RAD_TO_DEG) - 90;
            c.setYRot(to);
            c.yBodyRot = c.yHeadRot = to;
        }
    }

    private static ClockManEntity still(ServerLevel L, double x, double z, int look) {
        ClockManEntity c = ClockMen.TYPE.create(L, EntitySpawnReason.EVENT);
        if (c == null) return null;
        c.setLook(look);
        c.setKind(look < 0 ? 1 : look % 3);
        c.setPos(x, BUNKER, z);
        c.setNoAi(true);
        c.setPermanentlyInvulnerable(true);
        c.setSilent(true);
        c.kept = true;
        c.act = ClockManEntity.STILL;
        L.addFreshEntity(c);
        kept.add(c);
        return c;
    }
}
