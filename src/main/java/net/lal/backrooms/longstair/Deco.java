package net.lal.backrooms.longstair;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What is on the stairs, decided by the steps' numbers and nothing else: the landings, and what's on them. It's put in as people come near, a quarter turn at
 * a time, and taken out again when the shaft becomes another stretch of the staircase.
 */
public final class Deco {
    /** Steps in a quarter turn, and how many quarters either way are kept right round everybody. */
    public static final int QUARTER = 18, AROUND = 13;
    /** One quarter in this many has a landing. */
    public static final int LANDING = 11;

    private static final class Quarter {
        final Num at;
        final LongArrayList put = new LongArrayList();

        Quarter(Num at) { this.at = at; }
    }

    private final Columns.Column c;
    private final Map<Integer, Quarter> done = new TreeMap<>();

    Deco(Columns.Column c) { this.c = c; }

    void around(ServerLevel L, double y) { around(L, y, c.base); }

    /** The same for a number the shaft's going to have: what's on the stretch somebody is about to be moved to is there before they are. */
    void around(ServerLevel L, double y, Num base) {
        int q = Math.floorDiv(LongStair.under(y), QUARTER);
        for (int k = q - AROUND; k <= q + AROUND; k++) one(L, k, base);
    }

    private void one(ServerLevel L, int q, Num base) {
        if (c.id == Columns.UP && q < 0 || c.id == Columns.DOWN && q >= 0) {                // the other half of the Starting Room's shaft
            Columns.Column o = Columns.Data.get(L).column(c.id == Columns.UP ? Columns.DOWN : Columns.UP);
            if (base.equals(Num.ZERO) && o.base.equals(Num.ZERO)) o.deco.one(L, q, o.base);
            return;
        }
        int y = q * 9;
        if (y < LongStair.MIN_Y + 16 || y > LongStair.MIN_Y + LongStair.HIGH - 32) return;
        Num at = base.plus((long) q * QUARTER);
        Quarter was = done.get(q);
        if (was != null && was.at.equals(at)) return;
        if (was != null) clear(L, was);
        Quarter now = new Quarter(at);
        done.put(q, now);
        build(L, q, now);
        Columns.Data.get(L).setDirty();
    }

    private void clear(ServerLevel L, Quarter q) {
        for (long l : q.put) {
            BlockPos p = BlockPos.of(l);
            BlockState s = LongStair.at(p.getX(), p.getY(), p.getZ());
            L.setBlock(p, s == null ? Blocks.AIR.defaultBlockState() : s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** Whether there's a landing beside the first step of the quarter with that number. */
    public static boolean landing(long seed, Num at) {
        if (at.lap() == 0 && at.n() > -2 * QUARTER && at.n() < 2 * LongStair.ROOM_H + 40) return false;           // (not in the Starting Room)
        return at.compareTo(Num.TOP) < 0 && Math.floorMod(at.hash(seed, 1), LANDING) == 0;
    }

    /** Whether that step has crumbled away: never near the Starting Room, never two together, and never beside a landing. */
    public static boolean crumbled(long seed, Num at) {
        int one = StairConfig.get().crumbled, j = at.inTurn() % QUARTER;
        return one > 0 && j >= 2 && j < QUARTER - 1 && Math.abs((double) at.n()) > 10_000 && Math.floorMod(at.hash(seed, 6), one) == 0 && Math.floorMod(at.plus(-1).hash(seed, 6), one) != 0;
    }

    /** What the lift on that landing is: 0 there is none, 1 it works, 2 it's dead. */
    public static int lift(long seed, Num at) {
        StairConfig g = StairConfig.get();
        if (g.landingLifts <= 0 || !landing(seed, at) || Math.floorMod(at.hash(seed, 2), g.landingLifts) != 0) return 0;
        return g.deadLifts > 0 && Math.floorMod(at.hash(seed, 3), g.deadLifts) == 0 ? 2 : 1;
    }

    /** The lift of a quarter of this shaft. */
    StairLifts.Cab cab(int q, boolean dead) { return new StairLifts.Cab(place(q, 23, 0, 0), out(q), dead); }

    /** Where what's put on a quarter is noted, to be taken away again. */
    interface Putting {
        void at(BlockPos p, BlockState s);

        /** Something there has been changed already. */
        void was(BlockPos p);
    }

    private void build(ServerLevel L, int q, Quarter into) {
        long seed = L.getSeed();
        Putting put = new Putting() {
            @Override
            public void at(BlockPos p, BlockState s) { lay(L, into, p, s); }

            @Override
            public void was(BlockPos p) { into.put.add(p.asLong()); }
        };
        if (into.at.lap() >= 0 && Ends.top(into.at)) { Ends.build(L, c, q, into.at, put); return; }
        if (into.at.lap() < 0) Ends.broken(L, c, q, into.at, put);
        for (int j = 2; j < QUARTER - 1; j++) if (crumbled(seed, into.at.plus(j))) for (BlockPos p : Restless.set(L, c, q * QUARTER + j, false)) into.put.add(p.asLong());
        if (Climate.weather(into.at) == Climate.Weather.ICE) ice(L, q, into);
        int j = step(seed, into.at);
        if (j >= 0) left(L, q, j, into);
        if (!landing(seed, into.at)) return;
        // a wide slab outside the first step of the quarter, level with it: 6 out and 7 along
        for (int a = 17; a <= 22; a++) for (int b = -3; b <= 3; b++) put(L, into, q, a, -1, b, StairBlocks.FLOOR.defaultBlockState());
        int lift = lift(seed, into.at);
        if (lift == 0) {
            if (door(seed, into.at)) doorway(L, q, into);
            else if (camp(seed, into.at)) camp(L, q, into);
            return;
        }
        StairLifts.Cab cab = cab(q, lift == 2);
        for (int o = -1; o <= 4; o++) for (int a = -2; a <= 2; a++) for (int u = -1; u <= 4; u++) {
            BlockState s = StairLifts.piece(o, u, a, cab.in(), cab.dead());
            if (s == null || s.isAir()) continue;
            BlockPos p = cab.at(o, u, a);
            L.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            into.put.add(p.asLong());
        }
    }

    // ------------------------------------------------------------------ what people have left, and the doors

    private static RandomSource random(long seed, Num at, int salt) { return RandomSource.create(at.hash(seed, salt)); }

    private static String key(Num at) { return at.lap() + ":" + at.n(); }

    private boolean away(ServerLevel L, Num at) { return Columns.Data.get(L).gone.contains(key(at)); }

    /** Whether the landing at that quarter has a door on it: rarer the further out. */
    public static boolean door(long seed, Num at) {
        int one = StairConfig.get().doors;
        return one > 0 && landing(seed, at) && lift(seed, at) == 0 && Math.floorMod(at.hash(seed, 11), (int) Math.round(one * (1 + 3 * at.depth()))) == 0;
    }

    /** The nearest door to a place on the stairs (or to the lower end of them), or null: for /backrooms locate. */
    public static Num nearestDoor(ServerLevel L, Columns.Column c, double y) {
        Num n = c == null ? new Num(0, 2000) : c.number(y);
        n = n.plus(-(n.inTurn() % QUARTER));
        for (int k = 0; k < 20_000; k++) for (int s : new int[]{1, -1}) {
            Num at = n.plus((long) s * k * QUARTER);
            if (at.lap() == n.lap() && door(L.getSeed(), at) && !Columns.Data.get(L).gone.contains(key(at))) return at;
        }
        return null;
    }

    /** Whether it has what's left of a camp: more of them further out. */
    public static boolean camp(long seed, Num at) {
        int one = StairConfig.get().camps;
        return one > 0 && landing(seed, at) && lift(seed, at) == 0 && !door(seed, at) && Math.floorMod(at.hash(seed, 12), Math.max(1, (int) Math.round(one / (1 + at.depth())))) == 0;
    }

    /** Which step of that quarter has something lying on it, or -1: more of them further out. */
    public static int step(long seed, Num at) {
        int one = StairConfig.get().remains;
        if (one <= 0 || at.lap() == 0 && Math.abs((double) at.n()) < 2 * LongStair.ROOM_H + 60 || Math.floorMod(at.hash(seed, 13), Math.max(1, (int) Math.round(one / (1 + 3 * at.depth())))) != 0) return -1;
        int j = 4 + 2 * (int) Math.floorMod(at.hash(seed, 14), 6);
        return crumbled(seed, at.plus(j)) ? -1 : j;
    }

    /** What the weather has done to it: frosted in the cold, scorched in the heat, and now and then nothing at all, as if it had been put down a minute ago. */
    private static int wear(Num at, RandomSource r) {
        double t = Climate.degrees(at, false, 0);
        return r.nextInt(5) == 0 ? 0 : t < -15 ? 1 : t > 120 ? 2 : 0;
    }

    private BlockState worn(Block b, Direction d, int wear) { return Doors.facing(b, d).setValue(RemainBlocks.WEAR, wear); }

    private BlockState pack(ServerLevel L, Num at, Direction d, int wear) { return worn(RemainBlocks.PACK, d, wear).setValue(RemainBlocks.Pack.OPEN, away(L, at)); }

    /** Ice on about one step in five, for as far as the storm goes. */
    private void ice(ServerLevel L, int q, Quarter into) {
        int lying = step(L.getSeed(), into.at);
        for (int j = 0; j < QUARTER; j += 2) {
            Num at = into.at.plus(j);
            if (j == lying || Math.floorMod(at.hash(L.getSeed(), 26), 5) > 1 || crumbled(L.getSeed(), at)) continue;
            int k = q * QUARTER + j;
            double a = Math.toRadians((k + .5) * 5);
            for (double out : new double[]{14.6, 15.6, 16.6}) {
                BlockPos p = BlockPos.containing(c.x() + Math.cos(a) * out, k / 2., c.z() + Math.sin(a) * out);
                if (!L.getBlockState(p).isAir()) continue;
                L.setBlock(p, worn(RemainBlocks.ICE, Direction.from2DDataValue((int) Math.floorMod(at.hash(L.getSeed(), 27) + (long) out, 4L)), 1), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                into.put.add(p.asLong());
            }
        }
    }

    /** Something on a step, out of the way. */
    private void left(ServerLevel L, int q, int j, Quarter into) {
        Num at = into.at.plus(j);
        RandomSource r = random(L.getSeed(), at, 15);
        int k = q * QUARTER + j, wear = wear(at, r);
        double a = Math.toRadians((k + .5) * 5);
        Direction along = Direction.getApproximateNearest(-Math.sin(a), 0, Math.cos(a)), in = Direction.getApproximateNearest(-Math.cos(a), 0, -Math.sin(a));
        BlockState s = switch (r.nextInt(9)) {
            case 0, 1 -> worn(RemainBlocks.BONES_LIE, in, wear);
            case 2, 3 -> worn(RemainBlocks.ASH, along, wear);
            case 4, 5 -> pack(L, into.at, in, wear);
            case 6 -> worn(RemainBlocks.ROPE, along, wear);
            case 7 -> worn(RemainBlocks.GEAR, along, wear);
            default -> worn(RemainBlocks.DRONE, along, wear);
        };
        for (double out : new double[]{16.2, 15.5, 14.8}) {
            BlockPos p = BlockPos.containing(c.x() + Math.cos(a) * out, k / 2., c.z() + Math.sin(a) * out);
            if (!L.getBlockState(p).isAir()) continue;
            L.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            into.put.add(p.asLong());
            return;
        }
    }

    /** What's left of a camp on a landing: somebody's bedroll, a stove that's gone out, what they carried; and sometimes them. */
    private void camp(ServerLevel L, int q, Quarter into) {
        RandomSource r = random(L.getSeed(), into.at, 16);
        Direction in = out(q).getOpposite(), side = out(q).getClockWise();
        int wear = wear(into.at, r), s = r.nextBoolean() ? 1 : -1;
        BlockPos foot = place(q, 21, 0, 0);
        BlockState bag = net.lal.backrooms.camp.CampGear.SLEEPING_BAG.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractBedBlock.FACING, side);
        lay(L, into, foot, bag.setValue(net.minecraft.world.level.block.AbstractBedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        lay(L, into, foot.relative(side), bag.setValue(net.minecraft.world.level.block.AbstractBedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        put(L, into, q, 19, 0, s, net.lal.backrooms.camp.CampGear.CAN_STOVE.defaultBlockState());
        put(L, into, q, 21, 0, 3, pack(L, into.at, in, wear));
        for (int k = 0; k < 4; k++) for (int b = -1; b <= 0; b++) if (r.nextInt(5) > k) put(L, into, q, 22, k, b * 2 - 1, StairBlocks.PILLAR.defaultBlockState());       // a stump of pillar to sit against
        if (r.nextInt(5) < 3) put(L, into, q, 21, 0, -3, worn(RemainBlocks.BONES_SIT, in, wear));
        else put(L, into, q, 20, 0, -2, worn(RemainBlocks.ASH, in, wear));
        put(L, into, q, 18, 0, -2 * s, worn(r.nextBoolean() ? RemainBlocks.ROPE : RemainBlocks.GEAR, side, wear));
        if (r.nextInt(3) == 0) put(L, into, q, 19, 0, 3, net.lal.backrooms.camp.CampGear.CAMP_LANTERN.defaultBlockState());
    }

    private void lay(ServerLevel L, Quarter into, BlockPos p, BlockState s) {
        L.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        into.put.add(p.asLong());
    }

    /** A door standing by itself on a landing, or in a piece of wall that has nothing behind it. */
    private void doorway(ServerLevel L, int q, Quarter into) {
        if (away(L, into.at)) return;
        RandomSource r = random(L.getSeed(), into.at, 17);
        if (r.nextInt(3) == 0) for (int b = -2; b <= 2; b++) for (int k = 0; k < 4 - (Math.abs(b) == 2 ? r.nextInt(2) : 0); k++) if (b != 0 || k > 1) put(L, into, q, 20, k, b, (r.nextInt(3) == 0 ? StairBlocks.WALL_STAINED : StairBlocks.WALL).defaultBlockState());
        BlockState[] d = Doors.pair(out(q).getOpposite(), r.nextInt(4));
        put(L, into, q, 20, 0, 0, d[0]);
        put(L, into, q, 20, 1, 0, d[1]);
    }

    /** The doors near somebody at a height. */
    void doors(ServerLevel L, double y, List<BlockPos> to) {
        int q = Math.floorDiv(LongStair.under(y), QUARTER);
        long seed = L.getSeed();
        for (int k = q - 3; k <= q + 3; k++) { Quarter w = done.get(k); if (w != null && door(seed, w.at)) to.add(place(k, 20, 0, 0)); }
    }

    private Num quarter(BlockPos p) { Quarter w = done.get(Math.floorDiv(p.getY(), 9)); return w == null ? null : w.at; }

    /** A pack has been emptied: it stays so. */
    static void looted(ServerLevel L, BlockPos p) { gone(L, p, false); }

    /** Somebody has gone through a door: there isn't one there any more. */
    static void gone(ServerLevel L, BlockPos p) { gone(L, p, true); }

    private static void gone(ServerLevel L, BlockPos p, boolean take) {
        Columns.Column c = Columns.at(L, p.getX(), p.getY(), p.getZ());
        Num at = c == null || !L.getBlockState(p).is(take ? RemainBlocks.DOOR : RemainBlocks.PACK) ? null : c.deco.quarter(p);
        if (at == null) return;
        Columns.Data d = Columns.Data.get(L);
        d.gone.add(key(at));
        d.setDirty();
        if (take) for (BlockPos q : new BlockPos[]{p, p.above()}) L.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Sets a block by its place in the quarter: out from the middle, up from the first step's top, and along (the way the stairs climb). */
    private void put(ServerLevel L, Quarter into, int q, int out, int up, int along, BlockState s) {
        BlockPos p = place(q, out, up, along);
        L.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        into.put.add(p.asLong());
    }

    public BlockPos place(int q, int out, int up, int along) {
        int x = out, z = along;
        for (int k = Math.floorMod(q, 4); k > 0; k--) { int o = x; x = -z - 1; z = o; }
        return new BlockPos(c.x() + x, q * 9 + up, c.z() + z);
    }

    /** Which way is outward in a quarter. */
    public static Direction out(int q) { return switch (Math.floorMod(q, 4)) { case 0 -> Direction.EAST; case 1 -> Direction.SOUTH; case 2 -> Direction.WEST; default -> Direction.NORTH; }; }

    // ------------------------------------------------------------------ kept

    void save(List<String> out) {
        done.forEach((k, q) -> {
            StringBuilder s = new StringBuilder("d|" + c.id + "|" + k + "|" + q.at.lap() + "|" + q.at.n() + "|");
            for (int i = 0; i < q.put.size(); i++) s.append(i == 0 ? "" : ",").append(q.put.getLong(i));
            out.add(s.toString());
        });
    }

    void load(String[] p) {
        Quarter q = new Quarter(new Num(Integer.parseInt(p[3]), Long.parseLong(p[4])));
        if (p.length > 5 && !p[5].isEmpty()) for (String s : p[5].split(",")) q.put.add(Long.parseLong(s));
        done.put(Integer.parseInt(p[2]), q);
    }
}
