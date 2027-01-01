package net.lal.backrooms.potholes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.SupplyBoxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.lal.backrooms.potholes.plan.Lot;

/** What's inside the hollow obelisks: storeys, a ladder, and a strange room on each. Worked out whole the first time any of its chunks is asked for. */
public final class ObeliskRooms {
    private static final Map<Long, Canvas> done = new java.util.concurrent.ConcurrentHashMap<>();

    static void forget() { done.clear(); }

    static Direction side(Lot.Obelisk o) { return new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}[o.door()]; }

    /** Just outside its doorway: {x, z}. */
    public static int[] doorstep(Lot.Obelisk o) {
        Direction d = side(o);
        int mx = o.x0() + o.w() / 2, mz = o.z0() + o.d() / 2;
        return new int[]{d.getStepX() > 0 ? o.x0() + o.w() + 1 : d.getStepX() < 0 ? o.x0() - 2 : mx, d.getStepZ() > 0 ? o.z0() + o.d() + 1 : d.getStepZ() < 0 ? o.z0() - 2 : mz};
    }

    /** The inside of one (heights are over the road). */
    public static Canvas of(Lot lot, Lot.Obelisk o) {
        return done.computeIfAbsent(((long) o.x0() << 32) | (o.z0() & 0xffffffffL), k -> { Canvas c = new Canvas(); build(c, lot, o); return c; });
    }

    /** What of them is in a chunk, by place. */
    static Map<Long, BlockState> in(Lot lot, int x0, int z0) {
        Map<Long, BlockState> out = new HashMap<>();
        for (Lot.Obelisk o : lot.obelisks(x0 - 2, z0 - 2, x0 + 17, z0 + 17)) if (o.hollow())
            of(lot, o).blocks.forEach((k, s) -> {
                int x = Canvas.x(k), z = Canvas.z(k);
                if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16) out.put(BlockPos.asLong(x, Lot.ROAD + Canvas.y(k), z), s);
            });
        return out;
    }

    public static final class Canvas {
        public final Map<Long, BlockState> blocks = new HashMap<>();
        /** {centre x, floor dy (first air), centre z, kind, ceiling dy} for each storey. */
        public final List<int[]> rooms = new ArrayList<>();

        static long key(int x, int y, int z) {
            return ((long) (x & 0x3FFFFF) << 42) | ((long) (z & 0x3FFFFF) << 20) | (y & 0xFFFFF);
        }

        static int x(long k) {
            return (int) (k >> 42);                                                             // (signed: half of the lot is west of nought)
        }

        static int z(long k) {
            return (int) (k << 22 >> 42);
        }

        static int y(long k) {
            int y = (int) (k & 0xFFFFF);
            return y >= 0x80000 ? y - 0x100000 : y;
        }

        void set(int x, int y, int z, BlockState s) {
            blocks.put(key(x, y, z), s);
        }

        BlockState get(int x, int y, int z) {
            return blocks.getOrDefault(key(x, y, z), y > 0 ? Blocks.AIR.defaultBlockState() : BackroomsMod.POTHOLES_ASPHALT.defaultBlockState());
        }

    }

    /** One: a storey every six blocks, a ladder up through them all, and a strange room on each. */
    private static void build(Canvas cv, Lot lot, Lot.Obelisk o) {
        RandomSource r = RandomSource.create(lot.hash(o.x0(), o.z0(), 77));
        Direction door = side(o);
        BlockState inner = BackroomsMod.POTHOLES_OBELISK_INNER.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int cap = Math.max(1, (Math.min(o.w(), o.d()) + 1) / 2), top = Math.max(1, o.h() - cap) - 1;
        int x0 = o.x0() + 1, z0 = o.z0() + 1, x1 = o.x0() + o.w() - 2, z1 = o.z0() + o.d() - 2;
        for (int k = 1; k < top; k++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) cv.set(x, k, z, x == x0 || x == x1 || z == z0 || z == z1 ? inner : air);
        int ix0 = x0 + 1, iz0 = z0 + 1, ix1 = x1 - 1, iz1 = z1 - 1;
        Direction back = door.getOpposite();
        int lx = back == Direction.EAST ? ix1 : ix0, lz = back == Direction.SOUTH ? iz1 : iz0;

        Room room = new Room(cv, ix0, iz0, ix1, iz1, lx, lz, door, r);
        // the doorway, two wide and three high, through the lining and the stone
        int mx = o.x0() + o.w() / 2, mz = o.z0() + o.d() / 2;
        Direction side = door.getClockWise();
        boolean pos = door.getStepX() + door.getStepZ() > 0;
        for (int t = 0; t <= 2; t++) for (int q = 0; q <= 1; q++) for (int k = 1; k <= 3; k++) {
            int wx = door.getAxis() == Direction.Axis.X ? pos ? o.x0() + o.w() - 2 + t : o.x0() + 1 - t : mx, wz = door.getAxis() == Direction.Axis.X ? mz : pos ? o.z0() + o.d() - 2 + t : o.z0() + 1 - t;
            cv.set(wx + side.getStepX() * q, k, wz + side.getStepZ() * q, air);
        }
        for (int q = 0; q <= 1; q++) for (int t = 0; t <= 1; t++) {
            int fx = door.getAxis() == Direction.Axis.X ? pos ? ix1 : ix0 : mx + side.getStepX() * q, fz = door.getAxis() == Direction.Axis.X ? mz + side.getStepZ() * q : pos ? iz1 : iz0;
            room.door.add(Room.at(fx - door.getStepX() * t, fz - door.getStepZ() * t));
        }

        // what's on each storey
        int storeys = Math.max(1, (top - 4) / 6 + ((top - 4) % 6 > 0 ? 1 : 0));
        List<int[]> plan = new ArrayList<>();                                                   // {kind, how many storeys of the shaft it takes}
        int iw = ix1 - ix0 + 1, left = storeys - 1;                                             // (the top one is always a shrine)
        java.util.Set<Integer> had = new java.util.HashSet<>();
        boolean ground = true;
        while (left > 0) {
            int kind = -1;
            if (ground) kind = storeys == 2 && r.nextFloat() < CLASSIFIED_ENTRY ? ROOM_CLASSIFIED : r.nextFloat() < .45f ? ROOM_ENTRY : new int[]{ROOM_CAR, ROOM_SHELTER, ROOM_LAMPS, ROOM_COVERS, ROOM_RAIN}[r.nextInt(5)];
            else if (iw >= 7 && left >= 3 && !had.contains(ROOM_STAIR) && r.nextFloat() < .4f) kind = ROOM_STAIR;
            for (int t = 0; kind < 0 && t < 30; t++) {
                int k = MIDDLE[r.nextInt(MIDDLE.length)];
                if (!had.contains(k) || t > 20) kind = k;
            }
            had.add(kind);
            int n = kind == ROOM_STAIR ? 3 : 1;
            plan.add(new int[]{kind, n});
            left -= n;
            ground = false;
        }
        plan.add(new int[]{ROOM_SHRINE, 1});
        List<int[]> st = new ArrayList<>();
        int b = 1;
        for (int i = 0; i < plan.size(); i++) {
            int c = i == plan.size() - 1 ? top : (b - 1) + 6 * plan.get(i)[1];
            st.add(new int[]{b, c, plan.get(i)[0]});
            if (c < top) for (int x = ix0; x <= ix1; x++) for (int z = iz0; z <= iz1; z++) if (!(x == lx && z == lz)) cv.set(x, c, z, inner);
            b = c + 1;
        }
        int last = st.get(st.size() - 1)[0];
        BlockState ladder = BackroomsMod.POTHOLES_LADDER.defaultBlockState().setValue(LadderBlock.FACING, door);
        if (st.size() > 1) for (int k = 1; k <= last; k++) cv.set(lx, k, lz, ladder);
        for (int i = 0; i < st.size(); i++) {
            int[] q = st.get(i);
            room.build(q[2], q[0], q[1], i == 0);
            cv.rooms.add(new int[]{(ix0 + ix1) / 2, q[0], (iz0 + iz1) / 2, q[2], q[1], ix1 - ix0 + 1});
        }
        // a supply box at the bottom, by the ladder
        int[] by = back.getAxis() == Direction.Axis.X ? new int[]{lx, iz1} : new int[]{ix1, lz};
        if (cv.get(by[0], 1, by[1]).isAir()) cv.set(by[0], 1, by[1], BackroomsMod.SUPPLY_BOX.defaultBlockState().setValue(SupplyBoxBlock.FACING, door));
    }

    public static final int ROOM_ENTRY = 0, ROOM_SHRINE = 1, ROOM_GLYPHS = 2, ROOM_INVERTED = 3, ROOM_EMBERS = 4, ROOM_CLASSIFIED = 5, ROOM_STAIR = 6, ROOM_LAMPS = 7, ROOM_CAR = 8, ROOM_TINY = 9,
            ROOM_SAND = 10, ROOM_COVERS = 11, ROOM_RAIN = 12, ROOM_SHELTER = 13;
    public static final String[] ROOM_NAMES = {"entry", "shrine", "glyphs", "inverted", "embers", "classified", "stair", "lamps", "car", "tiny", "sand", "covers", "rain", "shelter"};
    private static final int[] MIDDLE = {ROOM_GLYPHS, ROOM_INVERTED, ROOM_EMBERS, ROOM_CLASSIFIED, ROOM_LAMPS, ROOM_CAR, ROOM_TINY, ROOM_SAND, ROOM_COVERS, ROOM_RAIN, ROOM_SHELTER};
    /** How often a short hollow obelisk's ground floor is the classified facility instead (taller ones can have it on any middle storey). */
    public static float CLASSIFIED_ENTRY = 0.3f;

    // ------------------------------------------------------------------ the stair that meets itself

    /** Climbing it past the second turn puts you a turn lower, where everything looks the same: up never ends. Down does, in a few steps. */
    public static void tick(net.minecraft.server.MinecraftServer server) {
        ServerLevel L = server.getLevel(PotholesData.DIMENSION);
        if (L == null) return;
        for (var p : L.players()) {
            if (p.getY() < Lot.ROAD + 14 || p.isSpectator() || p.getAbilities().flying) continue;
            Lot lot = Potholes.lot(L);
            int x = p.getBlockX(), z = p.getBlockZ();
            for (Lot.Obelisk o : lot.obelisks(x, z, x, z)) if (o.hollow()) for (int[] q : of(lot, o).rooms) {
                if (q[3] != ROOM_STAIR || Math.max(Math.abs(p.getX() - q[0] - .5), Math.abs(p.getZ() - q[2] - .5)) > 2.8) continue;
                double up = p.getY() - Lot.ROAD - q[1];
                if (up < 9 || up > q[4] - q[1]) continue;
                double fell = p.fallDistance;
                p.teleportTo(L, 0, -4, 0, java.util.EnumSet.allOf(net.minecraft.world.entity.Relative.class), 0, 0, false);    // [links: stays in the level]
                p.fallDistance = fell;
            }
        }
    }

    /** The rooms themselves, each between its floor (first air b) and its ceiling (c). */
    private static final class Room {
        final Canvas cv;
        final int ix0, iz0, ix1, iz1, lx, lz, cx, cz;
        final Direction front;
        final RandomSource r;
        final java.util.Set<Long> door = new java.util.HashSet<>();
        boolean ground;

        Room(Canvas cv, int ix0, int iz0, int ix1, int iz1, int lx, int lz, Direction front, RandomSource r) {
            this.cv = cv; this.ix0 = ix0; this.iz0 = iz0; this.ix1 = ix1; this.iz1 = iz1; this.lx = lx; this.lz = lz;
            this.front = front; this.r = r;
            cx = (ix0 + ix1) / 2; cz = (iz0 + iz1) / 2;
        }

        static long at(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }

        /** Not the ladder, nor right beside it, nor in the doorway. */
        boolean free(int x, int z) { return x >= ix0 && x <= ix1 && z >= iz0 && z <= iz1 && Math.abs(x - lx) + Math.abs(z - lz) > 1 && !(ground && door.contains(at(x, z))); }
        boolean ladder(int x, int z) { return x == lx && z == lz; }
        void set(int x, int y, int z, BlockState s) { cv.set(x, y, z, s); }

        interface Each { void at(int x, int z); }
        void each(Each f) { for (int x = ix0; x <= ix1; x++) for (int z = iz0; z <= iz1; z++) f.at(x, z); }

        void floor(int y, java.util.function.BiFunction<Integer, Integer, BlockState> what) { each((x, z) -> { if (!ladder(x, z)) set(x, y, z, what.apply(x, z)); }); }
        void light(int c) { set(cx, c, cz, BackroomsMod.POTHOLES_LAMP.defaultBlockState()); }

        /** The wall behind a cell at the edge, as the way it faces into the room; null in the middle. */
        Direction wall(int x, int z) { return x == ix0 ? Direction.EAST : x == ix1 ? Direction.WEST : z == iz0 ? Direction.SOUTH : z == iz1 ? Direction.NORTH : null; }

        void glyphs(int y0, int y1, float chance, boolean lines) {
            for (int y = y0; y <= y1; y++) {
                int row = r.nextInt(GlyphBlock.KINDS), Y = y;
                each((x, z) -> {
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int wx = x - d.getStepX(), wz = z - d.getStepZ();
                        if (ladder(x, z) || wx >= ix0 && wx <= ix1 && wz >= iz0 && wz <= iz1 || r.nextFloat() >= chance || !cv.get(x, Y, z).isAir() || ground && Y <= 3 && door.contains(at(x, z))) continue;
                        set(x, Y, z, BackroomsMod.OBELISK_GLYPH.defaultBlockState().setValue(GlyphBlock.FACING, d).setValue(GlyphBlock.GLYPH, lines ? Math.floorMod(row + (x + z) * 3, GlyphBlock.KINDS) : r.nextInt(GlyphBlock.KINDS)));
                        break;
                    }
                });
            }
        }

        BlockState reliquary() { return BackroomsMod.OBELISK_RELIQUARY.defaultBlockState().setValue(ReliquaryBlock.FACING, front); }

        /** Something several blocks across, as near the middle as it fits ({x, z, way}), or null. */
        int[] fit(int w, int l) {
            int[] best = null;
            double near = 1e9;
            for (int x = ix0; x <= ix1; x++) for (int z = iz0; z <= iz1; z++) for (int d = 0; d < 4; d++) {
                Direction f = Direction.from2DDataValue(d), a = f.getClockWise(), k = f.getOpposite();
                boolean ok = true;
                for (int i = 0; i < w && ok; i++) for (int j = 0; j < l; j++) if (!free(x + a.getStepX() * i + k.getStepX() * j, z + a.getStepZ() * i + k.getStepZ() * j)) { ok = false; break; }
                double far = Math.hypot(x + (a.getStepX() * (w - 1) + k.getStepX() * (l - 1)) / 2.0 - cx, z + (a.getStepZ() * (w - 1) + k.getStepZ() * (l - 1)) / 2.0 - cz) + (f == front ? 0 : .3);
                if (ok && far < near) { near = far; best = new int[]{x, z, d}; }
            }
            return best;
        }

        void build(int kind, int b, int c, boolean ground) {
            this.ground = ground;
            BlockState ember = BackroomsMod.OBELISK_EMBER.defaultBlockState(), inner = BackroomsMod.POTHOLES_OBELISK_INNER.defaultBlockState(), stone = BackroomsMod.POTHOLES_OBELISK.defaultBlockState();
            switch (kind) {
                case ROOM_ENTRY -> { light(c); glyphs(b + 3, c - 1, .4f, true); }
                case ROOM_SHRINE -> {                                                           // three steps up on every side to the casket, and an ember over each corner
                    light(c);
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                        if (ground && door.contains(at(cx + dx, cz + dz))) continue;
                        Direction in = dz == 1 ? Direction.NORTH : dz == -1 ? Direction.SOUTH : dx == 1 ? Direction.WEST : Direction.EAST;
                        set(cx + dx, b, cz + dz, dx == 0 && dz == 0 ? stone : dx != 0 && dz != 0 ? inner : LotBlocks.OBELISK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, in));
                    }
                    set(cx, b + 1, cz, reliquary());
                    for (int[] k : new int[][]{{ix0, iz0}, {ix0, iz1}, {ix1, iz0}, {ix1, iz1}}) if (free(k[0], k[1])) {
                        set(k[0], b, k[1], stone);
                        set(k[0], b + 1, k[1], stone);
                        set(k[0], b + 2, k[1], ember);
                    }
                    glyphs(b + 2, b + 3, .7f, true);
                }
                case ROOM_GLYPHS -> {
                    glyphs(b, c - 1, .88f, true);
                    if (r.nextFloat() < .3f) set(cx, b, cz, reliquary());
                }
                case ROOM_INVERTED -> {                                                         // the road is overhead, with a car parked on it, and a lamp standing down from it
                    floor(b - 1, (x, z) -> BackroomsMod.POTHOLES_ROOF.defaultBlockState());
                    boolean ns = front.getAxis() == Direction.Axis.Z;
                    each((x, z) -> { if (!ladder(x, z)) set(x, c, z, ((ns ? x == cx : z == cz) ? BackroomsMod.POTHOLES_ASPHALT_LINE : r.nextInt(3) == 0 ? BackroomsMod.POTHOLES_ASPHALT_CRACKED : BackroomsMod.POTHOLES_ASPHALT).defaultBlockState()); });
                    int[] car = ix1 - ix0 >= 6 ? fit(2, 4) : null;
                    if (car != null) car(car, c - 1, LotBlocks.Wreck.Pose.ROOF);
                    int hx = lx == ix0 ? ix1 : ix0, hz = lz == iz0 ? iz1 : iz0;
                    for (int y = c - 1; y > b + 1; y--) set(hx, y, hz, LotBlocks.POST.defaultBlockState());
                    set(hx, b + 1, hz, BackroomsMod.POTHOLES_LAMP.defaultBlockState());
                    glyphs(b, b + 1, .15f, false);
                }
                case ROOM_EMBERS -> {                                                           // a slow turn of them, going up round nothing
                    double a = r.nextFloat() * 6.28, R = (ix1 - ix0) / 2.0 - .3;
                    for (int n = 0; n < 14; n++, a += .62) {
                        int x = cx + (int) Math.round(Math.cos(a) * R), z = cz + (int) Math.round(Math.sin(a) * R), y = b + n * (c - b) / 14;
                        if (free(x, z) && cv.get(x, y, z).isAir()) set(x, y, z, ember);
                    }
                    glyphs(c - 1, c - 1, .5f, true);
                }
                case ROOM_CLASSIFIED -> classified(b, c);
                case ROOM_STAIR -> stair(b, c);
                case ROOM_LAMPS -> {                                                            // every street lamp that's missing from the road, stood close, heads in
                    floor(b - 1, (x, z) -> (r.nextInt(4) == 0 ? BackroomsMod.POTHOLES_ASPHALT_CRACKED : BackroomsMod.POTHOLES_ASPHALT_WORN).defaultBlockState());
                    each((x, z) -> {
                        if (!free(x, z) || Math.floorMod(x - cx, 2) != 0 || Math.floorMod(z - cz, 2) != 0) return;
                        int high = 3 + r.nextInt(2);
                        for (int y = 0; y < high; y++) set(x, b + y, z, LotBlocks.POST.defaultBlockState().setValue(LotBlocks.FOOT, y == 0));
                        set(x, b + high, z, LotBlocks.POST_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,
                                Math.abs(x - cx) > Math.abs(z - cz) ? x > cx ? Direction.WEST : Direction.EAST : z > cz ? Direction.NORTH : Direction.SOUTH).setValue(LotBlocks.LIT, r.nextInt(5) != 0));
                    });
                }
                case ROOM_CAR -> {                                                              // the doorway's two wide and the ladder's hole is one. It was never brought in
                    light(c);
                    floor(b - 1, (x, z) -> BackroomsMod.POTHOLES_CONCRETE_STAINED.defaultBlockState());
                    int[] car = fit(2, 4);
                    if (car != null) car(car, b, LotBlocks.Wreck.Pose.WHEELS); else glyphs(b, c - 1, .4f, true);
                }
                case ROOM_TINY -> {
                    each((x, z) -> {
                        if (!free(x, z)) return;
                        int k = x == cx && z == cz ? 4 : x == cx - 1 && z == cz + 1 ? 3 : Math.floorMod(x, 2) == 0 && Math.floorMod(z, 2) == 0 ? 2 : r.nextInt(3) == 0 ? 1 : 0;
                        set(x, b, z, LotBlocks.TINY.defaultBlockState().setValue(LotBlocks.Tiny.KIND, k).setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.from2DDataValue(r.nextInt(4))));
                        if (k == 2) for (int y = b + 1; y < c; y++) set(x, y, z, LotBlocks.TINY_PILLAR.defaultBlockState());
                    });
                    each((x, z) -> { if (!ladder(x, z)) set(x, c, z, BackroomsMod.POTHOLES_ROOF.defaultBlockState()); });
                }
                case ROOM_SAND -> {                                                             // to the ceiling, but for the ladder; something is buried in it
                    each((x, z) -> { if (!ladder(x, z)) for (int y = b; y < c; y++) if (Math.abs(x - lx) + Math.abs(z - lz) > 1 || y > b + 1) set(x, y, z, LotBlocks.DUST.defaultBlockState()); });
                    set(cx, b, cz, reliquary());
                    if (r.nextBoolean()) set(cx, b + 1, cz, ember);
                }
                case ROOM_COVERS -> {
                    floor(b - 1, (x, z) -> LotBlocks.COVER.defaultBlockState());
                    each((x, z) -> { if (!ladder(x, z)) set(x, c, z, x == cx && z == cz ? BackroomsMod.POTHOLES_LAMP.defaultBlockState() : LotBlocks.WALL_COVER.defaultBlockState().setValue(LotBlocks.WallCover.FACING, Direction.DOWN)); });
                    for (int y = b; y < c; y++) for (Direction d : Direction.Plane.HORIZONTAL) for (int i = 0; i <= ix1 - ix0; i++) {
                        int x = d == Direction.WEST ? ix1 + 1 : d == Direction.EAST ? ix0 - 1 : ix0 + i, z = d == Direction.NORTH ? iz1 + 1 : d == Direction.SOUTH ? iz0 - 1 : iz0 + i;
                        if (cv.get(x, y, z) == inner && !(ladder(x + d.getStepX(), z + d.getStepZ()) && d == front)) set(x, y, z, LotBlocks.WALL_COVER.defaultBlockState().setValue(LotBlocks.WallCover.FACING, d));
                    }
                    if (!ground) set(cx, b - 1, cz, reliquary());                               // (one is missing, and there's something down the hole)
                }
                case ROOM_RAIN -> {
                    each((x, z) -> { if (!ladder(x, z)) set(x, c, z, x == cx && z == cz ? BackroomsMod.POTHOLES_LAMP.defaultBlockState() : LotBlocks.DRIZZLE.defaultBlockState()); });
                    floor(b - 1, (x, z) -> (r.nextInt(3) == 0 ? BackroomsMod.POTHOLES_ASPHALT_PATCHED : BackroomsMod.POTHOLES_ASPHALT).defaultBlockState());
                    int hx = lx == ix0 ? ix1 : ix0, hz = lz == iz0 ? iz1 : iz0;
                    if (free(hx, hz)) set(hx, b, hz, LotBlocks.THINGS.get(Lot.What2.CONE).of(front, 0));
                }
                case ROOM_SHELTER -> {                                                          // nothing's wrong with it at all
                    light(c);
                    floor(b - 1, (x, z) -> LotBlocks.OLD_PAVEMENT.defaultBlockState());
                    int[] q = fit(4, 2);
                    if (q != null) {
                        Direction f = Direction.from2DDataValue(q[2]), a = f.getClockWise(), k = f.getOpposite();
                        for (int y = 0; y < 3; y++) for (int j = 0; j < 2; j++) for (int i = 0; i < 4; i++) {
                            int part = (y * 2 + j) * 4 + i;
                            if (LotBlocks.SHELTER.has(part)) set(q[0] + a.getStepX() * i + k.getStepX() * j, b + y, q[1] + a.getStepZ() * i + k.getStepZ() * j, LotBlocks.SHELTER.of(f, part));
                        }
                    }
                }
                default -> { }
            }
        }

        void car(int[] q, int y, LotBlocks.Wreck.Pose pose) {
            Direction f = Direction.from2DDataValue(q[2]), a = f.getClockWise(), k = f.getOpposite();
            BlockState s = LotBlocks.WRECKS.get(r.nextInt(4)).defaultBlockState().setValue(LotBlocks.Wreck.POSE, pose).setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, f);
            for (int j = 0; j < 4; j++) for (int i = 0; i < 2; i++)
                set(q[0] + a.getStepX() * i + k.getStepX() * j, y, q[1] + a.getStepZ() * i + k.getStepZ() * j, s.setValue(LotBlocks.Wreck.PART, (pose == LotBlocks.Wreck.Pose.ROOF ? 3 - j : j) * 2 + i));
        }

        /** Round a pillar of stone, one step up a side, four turns; every turn just like the last. */
        void stair(int b, int c) {
            BlockState tread = LotBlocks.OBELISK_TREAD.defaultBlockState(), lamp = BackroomsMod.POTHOLES_LAMP.defaultBlockState();
            for (int y = b; y < c; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                set(cx + dx, y, cz + dz, (y - b) % 4 == 2 && (dx == 0) != (dz == 0) ? lamp : BackroomsMod.POTHOLES_OBELISK_INNER.defaultBlockState());
            int[][] way = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}, corner = {{-2, -2}, {2, -2}, {2, 2}, {-2, 2}};
            for (int s = 0; s < 16; s++) {
                int k = s % 4, x = cx + corner[k][0], z = cz + corner[k][1], dx = way[k][0], dz = way[k][1];
                for (int i = 0; i < 4; i++) {
                    int y = b - 1 + s + (i > 2 ? 1 : 0);
                    if (i == 2) set(x + dx * i, b + s, z + dz * i, LotBlocks.OBELISK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.getNearest(dx, 0, dz, Direction.NORTH)));
                    if (y >= b && y < c) set(x + dx * i, y, z + dz * i, tread);
                }
            }
            if (free(ix1, iz1)) set(ix1, b, iz1, reliquary());
        }

        /**
         * The classified facility (the Reality Displacement Device's last research): a plated floor under working lights, containment units
         * with Reality Fragments behind reinforced glass, the advanced papers on their benches, a terminal still logged in, and a computer.
         */
        void classified(int b, int c) {
            floor(b - 1, (x, z) -> (x == ix0 || x == ix1 || z == iz0 || z == iz1 ? net.lal.backrooms.rdd.RddLab.HAZARD_PLATING : net.lal.backrooms.rdd.RddLab.PANEL).defaultBlockState());
            each((x, z) -> { if (!ladder(x, z)) set(x, c, z, (x == cx || z == cz ? net.lal.backrooms.rdd.RddLab.FOUNDATION_LIT : net.lal.backrooms.rdd.RddLab.PANEL_VENTED).defaultBlockState()); });
            var FACE = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
            List<int[]> wall = new ArrayList<>(), corners = new ArrayList<>();
            each((x, z) -> {
                Direction d = wall(x, z);
                if (d == null || !free(x, z)) return;
                (((x == ix0 || x == ix1) && (z == iz0 || z == iz1)) ? corners : wall).add(new int[]{x, z, d.get2DDataValue()});
            });
            for (int[] q : corners) {                                                           // glass-cased, in the corners
                set(q[0], b, q[1], net.lal.backrooms.rdd.RddResearch.CONTAINMENT.defaultBlockState().setValue(FACE, Direction.from2DDataValue(q[2])));
                for (int y = b + 1; y < c; y++) set(q[0], y, q[1], net.lal.backrooms.rdd.RddLab.GLASS.defaultBlockState());
            }
            java.util.Collections.shuffle(wall, new java.util.Random(r.nextLong()));
            BlockState[] kit = {
                    net.lal.backrooms.rdd.RddResearch.RESEARCH_COMPUTER.defaultBlockState(),
                    net.lal.backrooms.rdd.RddResearch.TERMINAL.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Terminal.DOC, 9 + r.nextInt(3)),
                    net.lal.backrooms.rdd.RddResearch.LAB_BENCH.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Bench.TIER, 3),
                    net.lal.backrooms.rdd.RddResearch.LAB_BENCH.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Bench.TIER, 3),
                    net.lal.backrooms.rdd.RddResearch.CONTAINMENT.defaultBlockState()};
            for (int i = 0; i < kit.length && i < wall.size(); i++) set(wall.get(i)[0], b, wall.get(i)[1], kit[i].setValue(FACE, Direction.from2DDataValue(wall.get(i)[2])));
            glyphs(c - 1, c - 1, .1f, false);
        }
    }

    private ObeliskRooms() {}
}
