package net.lal.backrooms.clock;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.lal.backrooms.level94.MotionBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Beyond the rim: hedged fields, woods, rivers and lakes for ever, four roads that run straight out from the gates, and now and then a farm. */
public final class TownLand {
    private TownLand() {}

    static final int WATER = TownPlan.G - 2;
    /** One farm at most to each square of so many blocks. */
    static final int FARM = 288, FIELD = 76;
    static final int BARLEY = 0, CABBAGE = 1, PLOUGH = 2, PASTURE = 3, MEADOW = 4, WOOD = 5;

    static double wave(TownPlan p, double x, double z, double s, int salt) {
        double fx = x / s, fz = z / s;
        long ix = (long) Math.floor(fx), iz = (long) Math.floor(fz);
        double u = fx - ix, v = fz - iz;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        double a = p.unit(ix, iz, salt), b = p.unit(ix + 1, iz, salt), c = p.unit(ix, iz + 1, salt), e = p.unit(ix + 1, iz + 1, salt);
        return (a + (b - a) * u) * (1 - v) + (c + (e - c) * u) * v;
    }

    private static double step(double a, double b, double q) {
        double t = Math.max(0, Math.min(1, (q - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** How far off the nearest of the four roads: they run along the axes, out from the gates. */
    static double road(double x, double z) { return Math.min(Math.abs(x), Math.abs(z)); }

    /** The rivers: 0 in the middle of one, 1 well away. */
    private static double river(TownPlan p, double x, double z) { return Math.abs(wave(p, x, z, 420, 20) + .35 * wave(p, x, z, 130, 21) - .675) * 420 / 26; }

    /** Where the ground is: the first height you could stand at, in eighths of a block. */
    static double height(TownPlan p, double x, double z) {
        double far = TownPlan.far(x, z), out = step(TownPlan.WALL_OUT + 14, 900, far);
        if (out <= 0) return TownPlan.Y;
        double h = open(p, x, z);
        // the roads cut through the hills and cross the water level
        double rd = road(x, z);
        if (rd < 46) {
            boolean ns = Math.abs(x) < Math.abs(z);
            double mid = Math.max(TownPlan.Y, open(p, ns ? 0 : x, ns ? z : 0));
            h += (mid - h) * (1 - step(7, 46, rd));
        }
        Lot farm = farm(p, x, z);
        if (farm != null) {
            double d = Math.max(Math.abs(x - farm.cx()), Math.abs(z - farm.cz()));
            h += (farm.y() - h) * (1 - step(30, 62, d));
        }
        return TownPlan.Y + (h - TownPlan.Y) * out;
    }

    private static double open(TownPlan p, double x, double z) {
        double hill = wave(p, x, z, 330, 22) * 34 + wave(p, x, z, 120, 23) * 13 + wave(p, x, z, 44, 24) * 3 - 17, r = river(p, x, z);
        double lake = wave(p, x, z, 260, 25);
        hill = TownPlan.Y + Math.max(1, hill + 3);
        double bank = step(.9, 6, r);
        hill = (WATER - 4) + (hill - WATER + 4) * bank;
        if (lake > .74) hill += (WATER - 5 - hill) * step(.74, .84, lake);
        return hill;
    }

    private static final Map<Long, Map<Long, Lot>> FARMS = new ConcurrentHashMap<>();
    private static final Lot NONE = new Lot(0, Type.COTTAGE, 0, 0, 0, 0, 0, Direction.NORTH, 0, 0, 0, 0, 0, 0);

    /** The farm whose square this is, or null: a house, a barn over the yard from it. */
    static Lot farm(TownPlan p, double x, double z) {
        long cx = Math.floorDiv((long) Math.floor(x), (long) FARM), cz = Math.floorDiv((long) Math.floor(z), (long) FARM);
        Lot l = FARMS.computeIfAbsent(p.seed, k -> new ConcurrentHashMap<>()).computeIfAbsent(cx << 32 ^ cz & 0xffffffffL, k -> make(p, cx, cz));
        return l == NONE ? null : l;
    }

    private static Lot make(TownPlan p, long cx, long cz) {
        if (p.unit(cx, cz, 30) > .45) return NONE;
        int x = (int) (cx * FARM + 70 + p.unit(cx, cz, 31) * (FARM - 140)), z = (int) (cz * FARM + 70 + p.unit(cx, cz, 32) * (FARM - 140));
        if (TownPlan.far(x, z) < 860 || road(x, z) < 70) return NONE;
        double low = 999, high = 0;
        for (int a = -40; a <= 40; a += 20) for (int b = -40; b <= 40; b += 20) {
            double h = open(p, x + a, z + b);
            low = Math.min(low, h);
            high = Math.max(high, h);
        }
        if (low < WATER + 2 || high - low > 14) return NONE;
        int y = (int) Math.round((low + high) / 2);
        Direction f = Direction.from2DDataValue((int) (p.unit(cx, cz, 33) * 4));
        boolean ns = f.getAxis() == Direction.Axis.Z;
        int hw = Type.COTTAGE.w / 2, d = Type.COTTAGE.d;
        int bx = x - f.getStepX() * (d - 1), bz = z - f.getStepZ() * (d - 1);
        return new Lot(-1, Type.COTTAGE, TownPlan.PARKS, Math.min(x, bx) - (ns ? hw : 0), Math.min(z, bz) - (ns ? 0 : hw), Math.max(x, bx) + (ns ? hw : 0), Math.max(z, bz) + (ns ? 0 : hw), f,
                x + f.getStepX(), z + f.getStepZ(), 0, p.hash(cx, cz, 34), 0, y);
    }

    static boolean near(TownPlan p, int x0, int z0, int x1, int z1, java.util.function.Consumer<Lot> to) {
        boolean any = false;
        for (long cx = Math.floorDiv(x0 - 60, FARM); cx <= Math.floorDiv(x1 + 60, FARM); cx++) for (long cz = Math.floorDiv(z0 - 60, FARM); cz <= Math.floorDiv(z1 + 60, FARM); cz++) {
            Lot l = farm(p, cx * FARM + 1, cz * FARM + 1);
            if (l == null || l.cx() < x0 - 60 || l.cx() > x1 + 60 || l.cz() < z0 - 60 || l.cz() > z1 + 60) continue;
            any = true;
            to.accept(l);
        }
        return any;
    }

    static int field(TownPlan p, int x, int z) {
        long cx = Math.floorDiv(x + (int) (wave(p, x, z, 90, 40) * 30), FIELD), cz = Math.floorDiv(z + (int) (wave(p, x, z, 90, 41) * 30), FIELD);
        double u = p.unit(cx, cz, 42);
        return u < .2 ? BARLEY : u < .3 ? CABBAGE : u < .42 ? PLOUGH : u < .72 ? PASTURE : u < .84 ? MEADOW : WOOD;
    }

    private static boolean edge(TownPlan p, int x, int z) {
        int a = x + (int) (wave(p, x, z, 90, 40) * 30), b = z + (int) (wave(p, x, z, 90, 41) * 30);
        return Math.floorMod(a, FIELD) == 0 || Math.floorMod(b, FIELD) == 0;
    }

    static boolean wood(TownPlan p, int x, int z) { return field(p, x, z) == WOOD || wave(p, x, z, 240, 43) > .66; }

    static BlockState turf(TownPlan p, int x, int z, int layers) {
        int tone = (int) Math.max(0, Math.min(3, wave(p, x, z, 34, 44) * 2.6 + p.unit(x, z, 45) * .8 - .4));
        return MotionBlocks.TURF.defaultBlockState().setValue(MotionBlocks.Turf.TONE, tone).setValue(MotionBlocks.Layer.LAYERS, layers);
    }

    static void draw(TownCanvas d, TownPlan p) {
        double[][] h = new double[20][20];
        for (int i = 0; i < 20; i++) for (int j = 0; j < 20; j++) h[i][j] = height(p, d.minX - 1 + i + .5, d.minZ - 1 + j + .5);
        BlockState earth = TownCanvas.B("earth"), stone = TownCanvas.B("bed_stone");
        for (int x = d.minX; x <= d.maxX; x++) for (int z = d.minZ; z <= d.maxZ; z++) {
            if (TownPlan.far(x + .5, z + .5) < TownPlan.WALL_OUT) continue;
            int i = x - d.minX + 1, j = z - d.minZ + 1;
            double here = h[i][j], rd = road(x + .5, z + .5);
            int full = (int) Math.floor(here), part = (int) Math.round((here - full) * 8);
            if (part == 8) { full++; part = 0; }
            for (int y = 1; y < full; y++) d.put(x, y, z, y < full - 4 ? stone : earth);
            boolean wet = full <= WATER, road = rd < 5;
            if (road) {
                int y = Math.max(full, WATER + 2);
                if (wet) { water(d, x, z, full); if (rd > 4) d.put(x, y, z, TownCanvas.B("ashlar")); }
                d.put(x, y - 1, z, TownCanvas.B(rd > 4 ? wet ? "ashlar" : "path" : rd < .8 && Math.floorMod(Math.abs(x) < Math.abs(z) ? z : x, 6) < 3 ? "road_line" : "road"));
                continue;
            }
            if (wet) { water(d, x, z, full); continue; }
            Lot f = farm(p, x, z);
            int yard = f == null ? 99 : Math.max(Math.abs(x - f.cx()), Math.abs(z - f.cz()));
            int field = yard < 34 ? PASTURE : field(p, x, z);
            boolean slope = Math.abs(h[i + 1][j] - h[i - 1][j]) + Math.abs(h[i][j + 1] - h[i][j - 1]) > 1.6, edge = rd > 9 && yard > 24 && here > WATER + 2.2 && edge(p, x, z);
            if (yard < 34 || rd < 12 || slope && field < PASTURE) field = PASTURE;
            BlockState top = field < PASTURE ? TownCanvas.B("plough") : turf(p, x, z, 8);
            if (field < PASTURE) part = 0;
            if (here < WATER + 1.2) { top = TownCanvas.B("path"); part = 0; }
            d.put(x, full - 1, z, top);
            if (part > 0) d.put(x, full, z, turf(p, x, z, part));
            int y = part > 0 ? full + 1 : full;
            double u = p.unit(x, z, 46);
            if (edge) {
                boolean gap = wave(p, x, z, 17, 47) > .72;
                if (!gap) { d.put(x, full, z, TownCanvas.B("hedge")); if (u < .3) d.put(x, full + 1, z, TownCanvas.B("hedge")); }
            } else if (field == BARLEY) { if (Math.floorMod(x + z, 9) > 0 || u > .3) d.put(x, y, z, TownBlocks.get("barley")); }
            else if (field == CABBAGE) { if (Math.floorMod(x, 2) == 0) d.put(x, y, z, TownBlocks.get("cabbage")); }
            else if (part == 0) {
                if (field == MEADOW && u < .28) d.put(x, y, z, TownBlocks.get("field_flowers"));
                else if (u < (field == PASTURE ? .07 : .25)) d.put(x, y, z, TownBlocks.get("wild_grass"));
            }
        }
        for (int gx = Math.floorDiv(d.minX - 6, 7); gx <= Math.floorDiv(d.maxX + 6, 7); gx++) for (int gz = Math.floorDiv(d.minZ - 6, 7); gz <= Math.floorDiv(d.maxZ + 6, 7); gz++) {
            int x = gx * 7 + (int) (p.unit(gx, gz, 48) * 6), z = gz * 7 + (int) (p.unit(gx, gz, 49) * 6);
            if (TownPlan.far(x, z) < TownPlan.WALL_OUT + 12 || road(x, z) < 11) continue;
            boolean wood = wood(p, x, z), lone = !wood && field(p, x, z) >= PASTURE;
            if (!wood && !(lone && p.unit(gx, gz, 50) < .06)) continue;
            Lot f = farm(p, x, z);
            if (f != null && Math.max(Math.abs(x - f.cx()), Math.abs(z - f.cz())) < 38) continue;
            double here = height(p, x + .5, z + .5);
            if (here < WATER + 2) continue;
            TownGen.tree(d, x, (int) Math.floor(here), z, lone ? 2 : p.unit(gx, gz, 51) < .3 ? 3 : (int) (p.unit(gx, gz, 52) * 3), p.hash(gx, gz, 53));
        }
        near(p, d.minX, d.minZ, d.maxX, d.maxZ, l -> {
            TownBuildings.draw(d, l);
            barn(d, l);
        });
    }

    private static void water(TownCanvas d, int x, int z, int full) {
        d.put(x, full - 1, z, TownCanvas.B("path"));
        for (int y = full; y <= WATER; y++) d.put(x, y, z, Blocks.WATER);
    }

    private static void barn(TownCanvas c, Lot l) {
        Direction side = l.front().getClockWise();
        TownCanvas.Frame f = c.frame(l.cx() + side.getStepX() * 24, l.y(), l.cz() + side.getStepZ() * 24, side.getOpposite());
        int hw = 7, d = 17;
        f.box(-hw, -2, 0, hw, -1, d - 1, "earth");
        f.walls(-hw, 0, 0, hw, 6, d - 1, TownCanvas.B("barn_boards"));
        for (int k = 0; k <= hw; k++) for (int v = -1; v <= d; v++) {
            if (k == hw) { f.set(0, 7 + k, v, "wood_shingle"); continue; }
            f.stairs(-hw + k, 7 + k, v, "wood_shingle", Direction.EAST, false);
            f.stairs(hw - k, 7 + k, v, "wood_shingle", Direction.WEST, false);
            if (v == 0 || v == d - 1) f.box(-hw + k + 1, 7 + k, v, hw - k - 1, 7 + k, v, "barn_boards");
        }
        f.clear(-2, 0, 0, 2, 4, 0);
        f.town("clock", 0, 6, -1, Direction.NORTH);
        for (int v = 3; v < d - 2; v += 3) for (int m : new int[]{-5, 5}) f.box(m, 0, v, m, v % 2, v + 1, Blocks.HAY_BLOCK.defaultBlockState());
        f.prop("home_wagon_wheel", 3, 0, d - 2, Direction.NORTH);
        f.ceilingLamp(0, 6, 8);
        f.set(0, 7, 8, "dark_boards");
        for (int k = -10; k <= 10; k++) if (Math.abs(k) > 2) f.set(k, 0, -9, TownBlocks.any("l94_picket_fence").defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS, f.dir(Direction.EAST).getAxis()));
    }
}
