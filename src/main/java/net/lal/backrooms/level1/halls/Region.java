package net.lal.backrooms.level1.halls;

import static net.lal.backrooms.level1.halls.Halls.HIGH;
import static net.lal.backrooms.level1.halls.Halls.LOW;
import static net.lal.backrooms.level1.halls.Halls.SIZE;
import static net.lal.backrooms.level1.halls.Halls.TOP;
import static net.lal.backrooms.level1.halls.Halls.Y0;
import static net.lal.backrooms.level1.halls.Halls.floorY;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.Level1Decor;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One region of the Halls, 144 blocks square and all eight floors, worked out whole before any of it's built: what's plain first, then what isn't, the ways up
 * and down, the walls round it and the ways through them; and last, whatever can't be got to is opened up. It asks nothing of the world, so it can be done
 * beforehand on another thread, and is always the same for the same {@link Spec}.
 */
public final class Region {
    /**
     * What a region is: worked out from the seed alone, but for which of its cells, and the ones all round it (5 x 5, from one before its corner), were built before
     * there was any of this, and are left alone; and where the mouth of Pipe Dreams is, if there's one (x, z, x, z and the floor), which is built by {@link net.lal.backrooms.pipes.PipeArea};
     * whether the regions to its west and north are the Gild Sector's (two storeys high: no ways through on their upper floors); what each of its nine cells is; and the settlements in it and round about.
     */
    public record Spec(long seed, int ri, int rj, Halls.Sector sector, List<Boolean> old, List<Integer> mouth, boolean gildWest, boolean gildNorth, List<Halls.Sector> cells, List<Bases.Base> near) {
        public Spec(long seed, int ri, int rj, Halls.Sector sector, List<Boolean> old, List<Integer> mouth, boolean gildWest, boolean gildNorth, List<Halls.Sector> cells) { this(seed, ri, rj, sector, old, mouth, gildWest, gildNorth, cells, List.of()); }
        /** All of it new. */
        public static Spec fresh(long seed, int ri, int rj, Halls.Sector sector) { return new Spec(seed, ri, rj, sector, java.util.Collections.nCopies(25, false), List.of(), false, false, java.util.Collections.nCopies(9, sector)); }
    }

    /** A place from which a picture is matched: where the eye is, where it looks (yaw, pitch), and how wide it sees. */
    public record Shot(String of, double x, double y, double z, float yaw, float pitch, int fov) {}

    public final Spec spec;
    /** The world's coordinates of its corner. */
    public final int x0, z0;
    public final Map<String, List<BlockPos>> marks = new TreeMap<>();
    /** The ways into the Corridors. */
    public final List<Ways.Way> ways = new ArrayList<>();
    public final List<Shot> shots = new ArrayList<>();
    /** Things that are only put there once the rest is (cars): where, which way, and which. */
    public record Late(BlockPos at, Direction facing, int kind) {}
    public final List<Late> late = new ArrayList<>();
    final Motif[] motifs = new Motif[Halls.FLOORS];
    /** Which gap between pillars its stairwells are in. */
    public final int stair;
    /** How many ways had to be opened to join up what the motifs left cut off. */
    public int opened;

    private final char[] at = new char[SIZE * SIZE * HIGH];
    private final List<BlockState> palette = new ArrayList<>();
    private final Map<BlockState, Character> index = new IdentityHashMap<>();
    /** Columns (by floor) no wall may be opened in: stairwells, ramps. */
    private final boolean[] fixed = new boolean[SIZE * SIZE * Halls.FLOORS];
    /** Where nothing else may be put (by floor). */
    final boolean[] taken = new boolean[SIZE * SIZE * Halls.FLOORS];

    public Region(Spec s) {
        spec = s;
        x0 = s.ri * SIZE;
        z0 = s.rj * SIZE;
        palette.add(Blocks.AIR.defaultBlockState());
        index.put(palette.getFirst(), (char) 0);
        stair = gap(s.seed, s.ri, s.rj, !s.mouth.isEmpty());
        for (int f = LOW; f <= TOP; f++) motifs[f - LOW] = new Motif(s.seed, s.ri >> 1, s.rj >> 1, f, stair, s.sector);
        plain();
        round();
        if (!s.mouth.isEmpty()) { List<Integer> m = s.mouth; room(m.get(0), m.get(1), m.get(2), m.get(3), m.get(4)); take(m.get(0), m.get(1), m.get(2), m.get(3), m.get(4), false); }
        for (int q = 0; q < 9; q++) if (!old(x0 + q % 3 * Halls.CELL, z0 + q / 3 * Halls.CELL)) Cells.place(this, q % 3, q / 3, s.cells.get(q));
        for (int v = Math.ceilDiv(z0, Motif.D); (v + 1) * Motif.D <= z0 + SIZE + 20; v++) for (int u = 0; u < 3; u++) stairwell(x0 + u * 48 + stair * 8 + 1, v * Motif.D + 13);
        for (BlockPos p : List.copyOf(marks.getOrDefault("stairs", List.of()))) if (p.getY() == floorY(LOW)) Lifts.place(this, p.getX() - 2, p.getZ() + 2);
        Camp.place(this);
        if (s.old.contains(true)) lone();
        Pieces.place(this);
        Camp.cloths(this);
        seal();
        for (int f = LOW; f <= TOP; f++) if (!motif(f).upper) join(f);
        sweep();
        water();
        lamps();
    }

    /** Cells with old ground all round them, where none of the region's stairwells happened to fit, get one of their own: there's no other way to the floors old ground hasn't got. */
    private void lone() {
        boolean[] seen = new boolean[9];
        for (int q = 0; q < 9; q++) {
            if (seen[q] || old(x0 + q % 3 * Halls.CELL, z0 + q / 3 * Halls.CELL)) continue;
            List<Integer> group = new ArrayList<>(List.of(q));
            seen[q] = true;
            for (int k = 0; k < group.size(); k++) for (Direction d : Direction.Plane.HORIZONTAL) {
                int i = group.get(k) % 3 + d.getStepX(), j = group.get(k) / 3 + d.getStepZ();
                if (i < 0 || j < 0 || i > 2 || j > 2 || seen[j * 3 + i] || old(x0 + i * Halls.CELL, z0 + j * Halls.CELL)) continue;
                seen[j * 3 + i] = true;
                group.add(j * 3 + i);
            }
            java.util.function.BooleanSupplier has = () -> marks.getOrDefault("stairs", List.of()).stream().anyMatch(p -> group.contains((p.getX() - x0) / Halls.CELL + (p.getZ() - z0) / Halls.CELL * 3));
            for (int c : group) for (int sz = Math.ceilDiv(z0 + c / 3 * Halls.CELL, 20) * 20 + 13; sz + 8 < z0 + (c / 3 + 1) * Halls.CELL && !has.getAsBoolean(); sz += 20)
                for (int k = 1; k < 4 && !has.getAsBoolean(); k++) stairwell(x0 + c % 3 * Halls.CELL + k * 8 + 1, sz);
        }
    }

    /** Which gap between pillars a region's stairwells are in. */
    static int gap(long seed, int ri, int rj, boolean mouth) { return mouth || ri >> 1 == 0 && rj >> 1 == 0 ? 0 : (int) Math.floorMod(Halls.hash(seed, ri >> 1, rj >> 1, 500), 5L); }

    /** Every light that's on, for the ones who put them out. */
    public final List<BlockPos> lamps = new ArrayList<>();

    private void lamps() {
        for (int y = Y0; y < Y0 + HIGH; y++) for (int z = z0; z < z0 + SIZE; z++) for (int x = x0; x < x0 + SIZE; x++) {
            BlockState s = get(x, y, z);
            if (s.hasProperty(HallBlocks.LIT) && s.getValue(HallBlocks.LIT)) lamps.add(new BlockPos(x, y, z));
        }
    }

    // ------------------------------------------------------------------ its blocks, in the world's coordinates

    boolean in(int x, int z) { return x >= x0 && z >= z0 && x < x0 + SIZE && z < z0 + SIZE; }
    private int at(int x, int y, int z) { return ((y - Y0) * SIZE + z - z0) * SIZE + x - x0; }
    private int flat(int x, int z, int f) { return ((f - LOW) * SIZE + z - z0) * SIZE + x - x0; }

    public BlockState get(int x, int y, int z) { return !in(x, z) || y < Y0 || y >= Y0 + HIGH ? palette.getFirst() : palette.get(at[at(x, y, z)]); }

    void set(int x, int y, int z, BlockState s) {
        if (!in(x, z) || y < Y0 || y >= Y0 + HIGH) return;
        if (s == null) s = palette.getFirst();
        Character c = index.get(s);
        if (c == null) { c = (char) palette.size(); palette.add(s); index.put(s, c); }
        at[at(x, y, z)] = c;
    }

    void clear(int x, int y, int z) { set(x, y, z, null); }
    void clear(int x0, int y0, int z0, int x1, int y1, int z1) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = y0; y <= y1; y++) clear(x, y, z); }
    boolean air(int x, int y, int z) { return get(x, y, z).isAir(); }
    void mark(String what, int x, int y, int z) { marks.computeIfAbsent(what, k -> new ArrayList<>()).add(new BlockPos(x, y, z)); }
    void take(int x0, int z0, int x1, int z1, int f, boolean fix) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (in(x, z)) { taken[flat(x, z, f)] = true; if (fix) fixed[flat(x, z, f)] = true; } }
    boolean free(int x0, int z0, int x1, int z1, int f) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (!in(x, z) || taken[flat(x, z, f)] || old(x, z)) return false; return true; }
    boolean old(int x, int z) { return spec.old.get(Math.floorDiv(x - x0, Halls.CELL) + 1 + (Math.floorDiv(z - z0, Halls.CELL) + 1) * 5); }
    /** Whether there's no stairwell or the like in a stretch of floor. */
    boolean loose(int xa, int za, int xb, int zb, int f) { for (int x = xa; x <= xb; x++) for (int z = za; z <= zb; z++) if (!in(x, z) || fixed[flat(x, z, f)] || old(x, z)) return false; return true; }
    boolean taken(int x, int z, int f) { return taken[flat(x, z, f)]; }
    boolean fixed(int x, int z, int f) { return fixed[flat(x, z, f)]; }
    Motif motif(int f) { return motifs[f - LOW]; }
    /** The same for all of the two by two regions that are made to one pattern: {@link Drift} can only take you where it looks as it did. */
    Random same(int... v) { int[] a = Arrays.copyOf(new int[]{spec.ri >> 1, spec.rj >> 1}, 2 + v.length); System.arraycopy(v, 0, a, 2, v.length); return Halls.dice(spec.seed, a); }
    Random dice(int... v) { int[] a = Arrays.copyOf(new int[]{spec.ri, spec.rj}, 2 + v.length); System.arraycopy(v, 0, a, 2, v.length); return Halls.dice(spec.seed, a); }

    /** A wall from one place to another along x or z, floor to ceiling, looking different every few blocks. */
    void wall(int x0, int z0, int x1, int z1, int f, Block b, Random r) {
        boolean alongX = z0 == z1;
        int v = 0, y = floorY(f);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (((alongX ? x : z) & 3) == 0 || x == x0 && z == z0) v = r.nextInt(4);
            if (get(x, y, z).is(HallBlocks.PILLAR)) continue;
            for (int up = 0; up < 5; up++) set(x, y + up, z, Halls.wall(b, x, z, up, alongX, v));
        }
    }

    // ------------------------------------------------------------------ what's plain, and the walls round it

    private void plain() {
        for (int z = z0; z < z0 + SIZE; z++) for (int x = x0; x < x0 + SIZE; x++) {
            int t = Math.floorMod(z, Motif.D) / 4 * (Motif.W / 4) + Math.floorMod(x, Motif.W) / 4;
            Block roof = spec.sector == Halls.Sector.GOTHIC ? HallBlocks.VAULT_WALL : HallBlocks.CEILING, floor = spec.sector == Halls.Sector.GOTHIC ? HallBlocks.VAULT_FLOOR : spec.sector == Halls.Sector.GILD ? HallBlocks.GILD_FLOOR : HallBlocks.FLOOR;
            set(x, Y0, z, Halls.flat(HallBlocks.CEILING, x, z, 0));
            set(x, floorY(TOP + 1) - 1, z, Halls.flat(spec.sector == Halls.Sector.GILD ? HallBlocks.GILD_FLOOR : roof, x, z, motif(TOP).roof[t]));
            set(x, floorY(TOP + 1), z, Halls.flat(HallBlocks.CEILING, x, z, 0));
            for (int f = LOW; f <= TOP; f++) {
                Motif m = motif(f);
                set(x, floorY(f) - 1, z, m.upper ? motif(f - 1).get(x, 5, z) : Halls.flat(floor, x, z, m.floor[t]));
                for (int up = 0; up < Motif.H; up++) { BlockState s = m.get(x, up, z); if (s != null) set(x, floorY(f) + up, z, s); }
            }
        }
    }

    /** Where the ways through a region's west (or north) wall are on a floor: the same whichever side asks. */
    static int[] gates(long seed, int ri, int rj, boolean west, int f) {
        Random r = Halls.dice(seed, ri, rj, f, west ? 502 : 503);
        int from = (west ? rj : ri) * SIZE, n = 2 + r.nextInt(2);
        int[] g = new int[n];
        for (int k = 0; k < n; k++) {
            int span = SIZE / n, q = from + k * span + 6 + r.nextInt(span - 16);
            if (west) q = Math.floorDiv(q, 20) * 20 + 8; else q = Math.floorDiv(q, 8) * 8 + 3;                // (into an aisle, or between two pillars)
            g[k] = Math.clamp(q, from + 3, from + SIZE - 8);
            if (west && Math.floorMod(g[k], 20) < 2) g[k] += 3;
        }
        return g;
    }

    /** The walls on its west and north sides (the ones on the other two belong to the next regions), and room in front of every way through. */
    private void round() {
        for (int f = LOW; f <= TOP; f++) {
            Random r = dice(f, 504);
            Block b = motif(f).wall;
            wall(x0, z0, x0, z0 + SIZE - 1, f, b, r);
            wall(x0, z0, x0 + SIZE - 1, z0, f, b, r);
            for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) {                                              // and against old ground
                int a = x0 + i * Halls.CELL, c = z0 + j * Halls.CELL, e = a + Halls.CELL - 1, d = c + Halls.CELL - 1;
                if (old(a, c)) continue;
                if (old(a - 1, c)) wall(a, c, a, d, f, b, r);
                if (old(e + 1, c)) wall(e, c, e, d, f, b, r);
                if (old(a, c - 1)) wall(a, c, e, c, f, b, r);
                if (old(a, d + 1)) wall(a, d, e, d, f, b, r);
            }
            boolean up = (f - LOW & 1) == 1, mine = motif(f).upper;
            if (!mine && !(up && spec.gildWest)) for (int g : gates(spec.seed, spec.ri, spec.rj, true, f)) gate(x0, g, f, true);
            if (!mine && !(up && spec.gildNorth)) for (int g : gates(spec.seed, spec.ri, spec.rj, false, f)) gate(g, z0, f, false);
            if (mine) continue;
            for (int g : gates(spec.seed, spec.ri + 1, spec.rj, true, f)) room(x0 + SIZE - 4, g, x0 + SIZE - 1, g + 3, f);
            for (int g : gates(spec.seed, spec.ri, spec.rj + 1, false, f)) room(g, z0 + SIZE - 4, g + 3, z0 + SIZE - 1, f);
        }
    }

    private void gate(int x, int z, int f, boolean west) {
        int y = floorY(f);
        if (west) { room(x, z, x + 4, z + 3, f); for (int q = -1; q <= 4; q++) lintel(x, y + 4, z + q, false); }
        else { room(x, z, x + 3, z + 4, f); for (int q = -1; q <= 4; q++) lintel(x + q, y + 4, z, true); }
        mark("gate", west ? x : x + 1, y, west ? z + 1 : z);
    }

    private void lintel(int x, int y, int z, boolean alongX) { set(x, y, z, Halls.wall(HallBlocks.CONCRETE, x, z, 3, alongX, 0)); }

    /** Clears a bit of floor: pillars stay. */
    private void room(int xa, int za, int xb, int zb, int f) {
        for (int x = xa; x <= xb; x++) for (int z = za; z <= zb; z++) {
            if (!in(x, z) || get(x, floorY(f), z).is(HallBlocks.PILLAR)) continue;
            for (int up = 0; up < 5; up++) if (!(get(x, floorY(f) + up, z).getBlock() instanceof HallBlocks.Overhead) && !(up > 2 && get(x, floorY(f) + up, z).is(HallBlocks.VAULT))) clear(x, floorY(f) + up, z);
            taken[flat(x, z, f)] = true;
        }
    }

    // ------------------------------------------------------------------ the stairwells

    /**
     * Up and down through all eight floors: {@code wx} is its west wall, {@code z0} its first step. Two flights, a landing between; open on its north side on
     * every floor. The door on its east side, on some of them, goes back up to where you came from.
     */
    private void stairwell(int wx, int sz) {
        if (sz - 4 < z0 || sz + 7 >= z0 + SIZE) return;
        for (int f = LOW; f <= TOP; f++) for (int x = wx - 1; x <= wx + 11; x++) for (int z = sz - 3; z <= sz + 7; z++) if (!in(x, z) || old(x, z) || taken[flat(x, z, f)] && !spec.mouth.isEmpty() && f == spec.mouth.get(4)) return;
        int cx = Math.floorDiv(wx, Halls.CELL), cz = Math.floorDiv(sz, Halls.CELL);
        boolean door = cx == 0 && cz == 0 || Halls.unit(spec.seed, cx, cz, 505) < .25;
        Random r = same(506);
        for (int f = LOW; f <= TOP; f++) {
            int y = floorY(f);
            Halls.Sector here = spec.cells.get(Math.floorDiv(wx - x0, Halls.CELL) + 3 * Math.floorDiv(sz - z0, Halls.CELL));
            Block b = here == Halls.Sector.FABLED ? Level1Blocks.OCHRE_WALL : motif(f).wall;
            if (motif(f).upper) balcony(wx, sz, f);
            clear(wx, y, sz - 3, wx + 10, y + 3, sz + 6);
            clear(wx, y + 4, sz - 1, wx + 7, y + 4, sz + 6);
            wall(wx, sz, wx, sz + 6, f, b, r);
            wall(wx + 7, sz, wx + 7, sz + 6, f, b, r);
            wall(wx, sz + 6, wx + 7, sz + 6, f, b, r);
            wall(wx + 3, sz, wx + 3, sz + 2, f, b, r);
            set(wx + 3, y + 2, sz - 1, Halls.letter(f, Direction.NORTH, false));
            set(wx, y + 2, sz - 1, Halls.tube(Direction.NORTH, true));
            set(wx + 7, y + 2, sz - 1, Halls.tube(Direction.NORTH, r.nextDouble() >= Halls.dead(f)));
            take(wx - 1, sz - 3, wx + 10, sz + 6, f, false);
            take(wx, sz, wx + 7, sz + 6, f, true);
            mark("stairs", wx + 2, y, sz - 2);
            if (door) {
                set(wx + 8, y, sz + 3, Level1Blocks.STAIR_DOOR.defaultBlockState().setValue(DecorBlock.FACING, Direction.EAST));
                set(wx + 8, y + 3, sz + 5, (Math.floorMod(Halls.hash(spec.seed, spec.ri >> 1, spec.rj >> 1, 507), 3L) == 0 ? Level1Blocks.GLYPH_LEFT : Level1Blocks.EXIT_LEFT).defaultBlockState().setValue(DecorBlock.FACING, Direction.EAST));
                mark("door", wx + 8, y, sz + 3);
            }
        }
        BlockState solid = HallBlocks.SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SLAB_TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE);
        for (int f = LOW; f < TOP; f++) {
            int y = floorY(f);
            for (int k = 0; k < 3; k++) for (int x = wx + 1; x <= wx + 2; x++) { for (int d = 0; d < k; d++) set(x, y + d, sz + k, solid); set(x, y + k, sz + k, step(Direction.SOUTH)); }
            for (int x = wx + 1; x <= wx + 6; x++) for (int z = sz + 3; z <= sz + 5; z++) for (int up = 0; up <= 2; up++) set(x, y + up, z, solid);
            for (int x = wx + 4; x <= wx + 6; x++) {
                set(x, y + 3, sz + 2, step(Direction.NORTH));
                set(x, y + 4, sz + 1, step(Direction.NORTH));
                set(x, y + 5, sz, step(Direction.NORTH));
                for (int z = sz + 1; z <= sz + 3; z++) clear(x, y + 5, z);
            }
            set(wx + 3, y + 4, sz + 5, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
        }
    }

    /** Where a stairwell passes the upper half of a hall two storeys high: a landing all round it, with a rail. */
    private void balcony(int wx, int sz, int f) {
        int y = floorY(f), xa = wx - 2, xb = wx + 10, za = sz - 4, zb = sz + 7;
        for (int x = xa; x <= xb; x++) for (int z = za; z <= zb; z++) {
            if (!in(x, z)) continue;
            set(x, y - 1, z, Halls.flat(HallBlocks.GILD_FLOOR, x, z, 0));
            for (int up = 0; up < 5; up++) clear(x, y + up, z);
            Direction d = z == za ? Direction.NORTH : z == zb ? Direction.SOUTH : x == xa ? Direction.WEST : x == xb ? Direction.EAST : null;
            if (d != null) set(x, y, z, Halls.facing(HallBlocks.RAIL, d));
        }
    }

    static BlockState step(Direction up) { return HallBlocks.STAIRS.defaultBlockState().setValue(StairBlock.FACING, up); }

    // ------------------------------------------------------------------ joining up what's cut off

    /** Whether you can stand here, on the floor itself. */
    boolean stand(int x, int z, int f) { int y = floorY(f); return Halls.tall(get(x, y, z)) <= .5 && Halls.tall(get(x, y + 1, z)) == 0 && Halls.tall(get(x, y - 1, z)) >= 1; }

    /** The one step that makes a way through a wall: three wide if it can be, three high. */
    void open(int x, int z, boolean alongX, int f) {
        for (int q = -1; q <= 1; q++) {
            int ax = alongX ? x + q : x, az = alongX ? z : z + q;
            if (!in(ax, az) || fixed[flat(ax, az, f)] || !Halls.isWall(get(ax, floorY(f), az))) continue;
            for (int up = 0; up < 3; up++) clear(ax, floorY(f) + up, az);
        }
        opened++;
    }

    /** Every part of a floor that's bigger than a nook is joined to the rest, through the thinnest wall between them. */
    private void join(int f) {
        int N = SIZE * SIZE;
        for (int guard = 0; guard < 80; guard++) {
            int[] part = new int[N];
            List<Integer> size = new ArrayList<>(List.of(0));
            for (int s = 0; s < N; s++) {
                if (part[s] != 0 || !stand(x0 + s % SIZE, z0 + s / SIZE, f) || old(x0 + s % SIZE, z0 + s / SIZE)) continue;
                int n = size.size(), c = 0;
                var q = new ArrayDeque<Integer>(List.of(s));
                part[s] = n;
                while (!q.isEmpty()) {
                    int p = q.poll();
                    c++;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int x = p % SIZE + d.getStepX(), z = p / SIZE + d.getStepZ();
                        if (x < 0 || z < 0 || x >= SIZE || z >= SIZE || part[z * SIZE + x] != 0 || old(x0 + x, z0 + z) || !stand(x0 + x, z0 + z, f)) continue;
                        part[z * SIZE + x] = n;
                        q.add(z * SIZE + x);
                    }
                }
                size.add(c);
            }
            // out from the biggest part through walls, to the nearest other; if it can't get to any (there's old ground between), from the next biggest
            int[] from = new int[N];
            int hit = -1;
            List<Integer> order = new ArrayList<>();
            for (int n = 1; n < size.size(); n++) if (size.get(n) >= 6) order.add(n);
            order.sort((p, q) -> size.get(q) - size.get(p));
            if (order.size() < 2) return;
            for (int main : order) {
            Arrays.fill(from, -2);
            var q = new ArrayDeque<Integer>();
            for (int s = 0; s < N; s++) if (part[s] == main) { from[s] = -1; q.add(s); }
            while (!q.isEmpty() && hit < 0) {
                int p = q.poll();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int x = p % SIZE + d.getStepX(), z = p / SIZE + d.getStepZ(), o = z * SIZE + x;
                    if (x < 0 || z < 0 || x >= SIZE || z >= SIZE || from[o] != -2 || old(x0 + x, z0 + z)) continue;
                    if (part[o] != 0 && size.get(part[o]) >= 6) { from[o] = p; hit = o; break; }
                    if (part[o] == 0 && (fixed[flat(x0 + x, z0 + z, f)] || !Halls.isWall(get(x0 + x, floorY(f), z0 + z)))) continue;
                    from[o] = p;
                    q.add(o);
                }
            }
            if (hit >= 0) break;
            }
            if (hit < 0) return;
            for (int p = from[hit], o = hit; p >= 0; o = p, p = from[p]) if (part[p] == 0) open(x0 + p % SIZE, z0 + p / SIZE, Math.abs(o - p) != 1, f);
        }
    }

    static boolean hung(BlockState s) { return s.is(HallBlocks.UPRIGHT_TUBE) || s.is(HallBlocks.LETTER) || s.is(HallBlocks.NUMBER) || s.is(HallBlocks.HOSE_REEL) || s.is(HallBlocks.PIPE_DROP) || Level1Decor.FITTINGS.contains(s.getBlock()); }

    /** Where old ground begins there's a wall, whatever was put there since (the way through is made when it's built). */
    private void seal() {
        for (int f = LOW; f <= TOP; f++) for (int z = z0; z < z0 + SIZE; z++) for (int x = x0; x < x0 + SIZE; x++) {
            if (old(x, z)) continue;
            boolean we = old(x - 1, z) || old(x + 1, z), ns = old(x, z - 1) || old(x, z + 1);
            if (!we && !ns) continue;
            for (int up = 0; up < 5; up++) if (!Halls.isWall(get(x, floorY(f) + up, z)) && !get(x, floorY(f) + up, z).is(HallBlocks.PILLAR)) set(x, floorY(f) + up, z, Halls.wall(HallBlocks.CONCRETE, x, z, up, ns, 1));
            fixed[flat(x, z, f)] = true;
        }
    }

    /** Takes away what hung on a wall that's been opened since. */
    private void sweep() {
        for (int f = LOW; f <= TOP; f++) for (int up = 0; up < 5; up++) for (int z = z0; z < z0 + SIZE; z++) for (int x = x0; x < x0 + SIZE; x++) {
            BlockState s = get(x, floorY(f) + up, z);
            if (s.isAir() || !hung(s)) continue;
            Direction d = s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING).getOpposite();
            if (in(x + d.getStepX(), z + d.getStepZ()) && Halls.tall(get(x + d.getStepX(), floorY(f) + up, z + d.getStepZ())) < 1) clear(x, floorY(f) + up, z);
        }
    }

    // ------------------------------------------------------------------ water, last of all

    private boolean puddle(int x, int z, int f) { return in(x, z) ? get(x, floorY(f), z).is(HallBlocks.WATER) : motif(f).wet[Motif.i(x, z)]; }

    void pour(int x, int z, int f) { if (in(x, z) && air(x, floorY(f), z) && Halls.tall(get(x, floorY(f) - 1, z)) >= 1 && !fixed[flat(x, z, f)]) set(x, floorY(f), z, HallBlocks.WATER.defaultBlockState()); }

    private void water() {
        for (int f = LOW; f <= TOP; f++) {
            Motif m = motif(f);
            for (int z = z0; z < z0 + SIZE; z++) for (int x = x0; x < x0 + SIZE; x++) if (m.wet[Motif.i(x, z)] && !taken[flat(x, z, f)]) pour(x, z, f);
            int y = floorY(f);
            for (int z = z0; z < z0 + SIZE; z++) for (int x = x0; x < x0 + SIZE; x++) {
                if (!get(x, y, z).is(HallBlocks.WATER)) continue;
                int shine = 0;
                for (int q = 0; q <= 5 && shine == 0; q++) for (Direction d : Direction.Plane.HORIZONTAL) {        // a tube that looks this way, near enough to be mirrored
                    BlockState s = get(x - q * d.getStepX(), y + 2, z - q * d.getStepZ());
                    if (q <= 3 && s.is(HallBlocks.UPRIGHT_TUBE) && s.getValue(HallBlocks.LIT) && s.getValue(HallBlocks.FACING) == d) shine = d.getAxis() == Direction.Axis.Z ? 1 : 2;
                }
                set(x, y, z, HallBlocks.WATER.defaultBlockState().setValue(HallBlocks.NORTH, puddle(x, z - 1, f)).setValue(HallBlocks.SOUTH, puddle(x, z + 1, f)).setValue(HallBlocks.EAST, puddle(x + 1, z, f))
                        .setValue(HallBlocks.WEST, puddle(x - 1, z, f)).setValue(HallBlocks.SHINE, shine));
            }
        }
    }
}
