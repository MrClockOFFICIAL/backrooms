package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.mojang.serialization.MapCodec;

import net.lal.backrooms.clock.TownPlan.Lamp;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Thing;
import net.lal.backrooms.level94.MotionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Writes the clock town down, a chunk at a time, as {@link TownPlan} says. */
public final class TownGen extends ChunkGenerator {
    public static final MapCodec<TownGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(TownGen::new, g -> g.biomeSource);
    private static final ThreadLocal<TownCanvas> CANVAS = ThreadLocal.withInitial(TownCanvas::new);
    private static final int G = TownPlan.G, Y = TownPlan.Y;

    public TownGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> set) {
        TownCanvas d = CANVAS.get();
        draw(d, TownPlan.of(region.getSeed()), c.getPos().getMinBlockX(), c.getPos().getMinBlockZ());
        for (int s = 0; s < c.getSections().length; s++) {
            LevelChunkSection q = c.getSections()[s];
            q.acquire();
            try {
                d.into(q, s * 16);
            } finally {
                q.release();
            }
        }
        Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(c);
    }

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(long seed, int cx, int cz) {
        TownCanvas d = CANVAS.get();
        int x0 = cx * 16, z0 = cz * 16;
        draw(d, TownPlan.of(seed), x0, z0);
        return (x, y, z) -> d.get(x0 + x, y, z0 + z);
    }

    private static BlockState B(String n) { return TownCanvas.B(n); }

    static void draw(TownCanvas d, TownPlan p, int x0, int z0) {
        d.chunk(x0, z0);
        d.plan = p;
        double near = Math.max(0, TownPlan.far(Math.max(0, Math.max(x0, -x0 - 16)), Math.max(0, Math.max(z0, -z0 - 16)))), far = near + 24;
        if (far > TownPlan.WALL_OUT - 20) {
            TownLand.draw(d, p);
        }
        if (near < TownPlan.WALL_OUT + 6) {
            ground(d, p);
            if (far > TownPlan.WALL - 24) rim(d, p);
            things(d, p);
            for (Lot l : lots(d, p)) TownBuildings.draw(d, l);
            TownTower.draw(d);
            TownWorks.draw(d, p, near);
            papers(d, p);
        }
        for (int x = d.minX; x <= d.maxX; x++) for (int z = d.minZ; z <= d.maxZ; z++) d.put(x, 0, z, Blocks.BEDROCK);
        d.connect();
    }

    /** A loose sheet or none in a chunk: on the floor of some room, never on a step or in a doorway. */
    private static void papers(TownCanvas d, TownPlan p) {
        long k = p.hash(d.minX + 1, d.minZ + 1, 211);
        if (Math.floorMod(k, 100) >= 35) return;
        for (int i = 0; i < 24; i++) {
            long h = p.hash(d.minX + 1, d.minZ + 1, 212 + i);
            int x = d.minX + 2 + (int) Math.floorMod(h, 14), z = d.minZ + 2 + (int) Math.floorMod(h >> 8, 14), y = Y + (Math.floorMod(h >> 16, 3) == 0 ? 5 : 0);
            boolean in = false;
            for (Lot l : p.lotsIn(x, z)) in |= !l.type().yard() && l.y() == Y && x > l.x0() && x < l.x1() && z > l.z0() && z < l.z1();
            if (!in || !d.get(x, y, z).isAir() || !d.get(x, y + 1, z).isAir() || !d.get(x, y - 1, z).isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) continue;
            boolean roof = false;
            for (int q = 2; q < 14 && !roof; q++) roof = !d.get(x, y + q, z).isAir();
            if (!roof) continue;
            d.put(x, y, z, ClockBlocks.PAPER.defaultBlockState());
            return;
        }
    }

    private static final java.util.Map<Long, TownCanvas> SEEN = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(16, .75f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Long, TownCanvas> e) { return size() > 12; }
    });

    /** What the town has there of its own, whatever has been done to it since. */
    static BlockState at(net.minecraft.server.level.ServerLevel L, BlockPos b) {
        int x0 = b.getX() & ~15, z0 = b.getZ() & ~15;
        TownCanvas d = SEEN.computeIfAbsent(net.minecraft.world.level.ChunkPos.pack(x0 >> 4, z0 >> 4) ^ L.getSeed(), k -> { TownCanvas c = new TownCanvas(); draw(c, TownPlan.of(L), x0, z0); return c; });
        return b.getY() < 0 || b.getY() >= 320 ? Blocks.AIR.defaultBlockState() : d.get(b.getX(), b.getY(), b.getZ());
    }

    /** The buildings this chunk has any part of, in the order they were laid out. */
    static List<Lot> lots(TownCanvas d, TownPlan p) {
        Set<Lot> s = new LinkedHashSet<>();
        for (int x : new int[]{d.minX, d.maxX}) for (int z : new int[]{d.minZ, d.maxZ}) s.addAll(p.lotsIn(x, z));
        List<Lot> a = new ArrayList<>();
        for (Lot l : s) if (d.touches(l.x0() - 4 - l.type().side, l.z0() - 4 - l.type().side, l.x1() + 4 + l.type().side, l.z1() + 4 + l.type().side) || l.type().back > 4 && d.touches(l.x0() - 16, l.z0() - 16, l.x1() + 16, l.z1() + 16)) a.add(l);
        a.sort(Comparator.comparingInt(Lot::id));
        return a;
    }

    // ------------------------------------------------------------------ the ground

    private static void ground(TownCanvas d, TownPlan p) {
        BlockState stone = B("bed_stone"), earth = B("earth");
        for (int x = d.minX; x <= d.maxX; x++)
            for (int z = d.minZ; z <= d.maxZ; z++) {
                double far = TownPlan.far(x + .5, z + .5);
                if (far >= TownPlan.WALL_OUT) continue;
                byte g = p.ground(x, z);
                boolean wet = p.wet(x, z);
                for (int y = 1; y < G; y++) d.put(x, y, z, y < G - 4 ? stone : earth);
                if (wet) {
                    boolean pond = g == TownPlan.WATER && TownPlan.hour(x + .5, z + .5) == TownPlan.PARKS;
                    int top = pond ? G - 1 : G - 2;
                    d.put(x, G - 5, z, B("path"));
                    for (int y = G - 4; y <= top; y++) d.put(x, y, z, Blocks.WATER);
                    for (int y = top + 1; y < G; y++) d.air(x, y, z);
                    if (g == TownPlan.WATER) { d.air(x, G, z); continue; }
                    if (g == TownPlan.RIM) continue;
                }
                BlockState s = switch (g) {
                    case TownPlan.ROAD -> B("road");
                    case TownPlan.LINE -> B("road_line");
                    case TownPlan.KERB -> B(TownPlan.hour(x, z) == TownPlan.LOW_TOWN ? "cobbles" : "kerb");
                    case TownPlan.WALK, TownPlan.GATEWAY -> B(TownPlan.hour(x, z) == TownPlan.LOW_TOWN ? "cobbles" : "flags");
                    case TownPlan.PAVED -> paved(p, x, z, far);
                    case TownPlan.PATH -> B("path");
                    case TownPlan.COURT -> B(TownPlan.hour(x, z) == TownPlan.BASE ? "road" : "path");
                    case TownPlan.WATER -> B("path");
                    case TownPlan.HOUSE -> B("concrete_floor");
                    case TownPlan.RIM -> B("ashlar");
                    default -> TownPlan.hour(x, z) == TownPlan.UNFINISHED && TownLand.wave(p, x, z, 19, 60) > .42 ? earth : TownPlan.hour(x, z) == TownPlan.LOW_TOWN && far < 600 ? B("cobbles") : TownLand.turf(p, x, z, 8);
                };
                if (g == TownPlan.ROAD && TownPlan.hour(x, z) == TownPlan.LOW_TOWN && Math.abs(x + .5) > TownPlan.AVENUE && far > 243) s = B("cobbles");
                d.put(x, G, z, s);
                double u = p.unit(x, z, 61);
                if ((g == TownPlan.FREE || g == TownPlan.YARD) && s.getBlock() == MotionBlocks.TURF) {
                    int h = TownPlan.hour(x, z);
                    if (u < (h == TownPlan.PARKS ? .16 : .04)) d.put(x, Y, z, TownBlocks.get("wild_grass"));
                    else if (u < (h == TownPlan.PARKS ? .24 : .06) && TownLand.wave(p, x, z, 12, 62) > .5) d.put(x, Y, z, TownBlocks.get("field_flowers"));
                }
                if (g == TownPlan.FENCE) fence(d, p, x, z);
                // a rail along the canal
                if (g == TownPlan.WALK && !wet && !doorstep(p, x, z)) for (Direction o : Direction.Plane.HORIZONTAL) if (p.ground(x + o.getStepX(), z + o.getStepZ()) == TownPlan.WATER) { d.put(x, Y, z, TownBlocks.get("railing").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, o.getOpposite())); break; }
                if (wet && g != TownPlan.WATER && g != TownPlan.RIM && !doorstep(p, x, z)) for (Direction o : Direction.Plane.HORIZONTAL) if (p.ground(x + o.getStepX(), z + o.getStepZ()) == TownPlan.WATER) { d.put(x, Y, z, B("ashlar")); break; }
            }
        // the canal's sides
        for (int x = d.minX; x <= d.maxX; x++) for (int z = d.minZ; z <= d.maxZ; z++) {
            if (p.wet(x, z) || TownPlan.hour(x + .5, z + .5) != TownPlan.LOW_TOWN) continue;
            for (Direction o : Direction.Plane.HORIZONTAL) if (p.wet(x + o.getStepX(), z + o.getStepZ())) { for (int y = G - 5; y < G; y++) d.put(x, y, z, B("soot_brick")); break; }
        }
    }

    private static boolean doorstep(TownPlan p, int x, int z) {
        for (Direction o : Direction.Plane.HORIZONTAL) {
            Lot l = p.ground(x + o.getStepX(), z + o.getStepZ()) == TownPlan.HOUSE ? p.lot(x + o.getStepX(), z + o.getStepZ()) : null;
            if (l != null && l.doorX() == x && l.doorZ() == z) return true;
        }
        return false;
    }

    /** The plaza is a dial: rays for the hours, dots for the minutes. The market square is plain setts with a line of dark ones. */
    private static BlockState paved(TownPlan p, int x, int z, double far) {
        if (far >= TownPlan.PLAZA) return B((x + z) % 9 == 0 ? "setts_dark" : "setts");
        double a = TownPlan.dial(x + .5, z + .5), h = Math.abs((a + .5) % 1 - .5) * Math.toRadians(30) * far, m = Math.abs((a * 5 + .5) % 1 - .5) * Math.toRadians(6) * far;
        if (Math.abs(far - 61) < .8 || Math.abs(far - 44) < .6) return B("brass_dark");
        if (far > 46 && far < 59 && h < (((int) (a + .5)) % 3 == 0 ? 2 : 1.1)) return B("numeral");
        if (far > 56 && far < 59 && m < .6) return B("setts_dark");
        if (far < 18) return B("limestone");
        return B(far < 44 && h < .7 ? "setts_dark" : "setts");
    }

    private static void fence(TownCanvas d, TownPlan p, int x, int z) {
        if (TownPlan.hour(x + .5, z + .5) == TownPlan.BASE) {
            // sheet steel and wire, posts of concrete
            boolean post = Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0 || Math.floorMod(x * 3 + z * 5, 11) == 0;
            for (int y = 0; y < 4; y++) d.put(x, Y + y, z, post ? B("army_concrete") : y == 0 ? B("army_concrete") : Blocks.IRON_BARS.defaultBlockState());
            d.put(x, Y + 4, z, TownCanvas.slab("iron", false));
        } else {
            for (int y = 0; y < 3; y++) d.put(x, Y + y, z, B("villa"));
            d.put(x, Y + 3, z, TownCanvas.slab("limestone", false));
        }
    }

    // ------------------------------------------------------------------ the rim

    static final int RIM_TOP = 44, NUMERAL_FOOT = 12, NUMERAL_HIGH = 26;

    /** Whether the hour's numeral has ink here: {@code t} along the wall from its middle (to the reader's right), {@code v} up from its foot, 0 to 1 of its height. */
    static boolean ink(String s, double t, double v) {
        double w = 0;
        for (char c : s.toCharArray()) w += wide(c);
        double x = -w / 2;
        for (char c : s.toCharArray()) {
            double q = t - x, e = wide(c), m = e / 2;
            if (q >= 0 && q < e) {
                boolean serif = v < .06 || v > .94;
                double lean = (v - .5) * (e - 5);
                if (c == 'I' && Math.abs(q - m) < (serif ? 3 : 1.7)) return true;
                if (c == 'X' && (Math.abs(q - m - lean) < 1.9 || Math.abs(q - m + lean) < 1.2 || serif && Math.abs(Math.abs(q - m) - Math.abs(lean)) < 2.4)) return true;
                if (c == 'V') {
                    double l = v * (e / 2 - 2.5);
                    if (Math.abs(q - m + l) < 1.9 || Math.abs(q - m - l) < 1.2 || v > .94 && Math.abs(Math.abs(q - m) - l) < 2.4) return true;
                }
            }
            x += e;
        }
        return false;
    }

    private static double wide(char c) { return c == 'I' ? 6.4 : c == 'V' ? 16 : 17; }

    /** The wall round the town is a clock's bezel: stone, brass, a mark for every minute, and the hours in iron thirty blocks up over each avenue. */
    private static void rim(TownCanvas d, TownPlan p) {
        for (int x = d.minX; x <= d.maxX; x++)
            for (int z = d.minZ; z <= d.maxZ; z++) {
                double far = TownPlan.far(x + .5, z + .5);
                if (far < TownPlan.WALL - 2 || far >= TownPlan.WALL_OUT) continue;
                double dial = TownPlan.dial(x + .5, z + .5), off = (dial + .5) % 1 - .5, t = Math.sin(Math.toRadians(off * 30)) * far;
                int h = TownPlan.hour(x + .5, z + .5);
                double min = ((dial * 5 + .5) % 1 - .5) * Math.toRadians(6) * far;
                if (far < TownPlan.WALL) {                                                  // the minutes stand out from the wall, and a step runs round its foot
                    if (Math.abs(min) < 1.6 && Math.abs(t) > 9 && far >= TownPlan.WALL - 1) for (int y = 0; y < RIM_TOP - 4; y++) d.put(x, Y + y, z, B(y < 2 || y > RIM_TOP - 7 ? "limestone" : "ashlar"));
                    if (Math.abs(min) < 1.6 && Math.abs(t) > 9 && far >= TownPlan.WALL - 1) d.put(x, Y + RIM_TOP - 4, z, B("brass"));
                    continue;
                }
                boolean gate = p.ground(x, z) == TownPlan.GATEWAY;
                boolean face = far < TownPlan.WALL + 1.5, back = far > TownPlan.WALL_OUT - 1.5;
                boolean wet = p.wet(x, z);
                for (int y = 0; y < RIM_TOP; y++) {
                    if (gate && y < 10 - Math.max(0, Math.abs(t) - 3.5)) continue;
                    BlockState s = y < 2 ? B("basalt") : y == RIM_TOP - 1 || y == RIM_TOP - 6 || y == NUMERAL_FOOT - 3 ? B("limestone") : y == RIM_TOP - 3 || y == NUMERAL_FOOT - 2 ? B("brass") : B(y > NUMERAL_FOOT - 2 && y < RIM_TOP - 3 ? "enamel" : "ashlar");
                    if (!face && !back) s = B("bed_stone");
                    if (back && s.is(TownBlocks.get("enamel"))) s = B("ashlar");
                    d.put(x, Y + y, z, s);
                }
                if (face && Math.abs(t) < 30) for (int y = 0; y < NUMERAL_HIGH; y++) if (ink(TownPlan.NUMERAL[h], t, (y + .5) / NUMERAL_HIGH)) d.put(x, Y + NUMERAL_FOOT + y, z, B("numeral"));
                // the walk along the top
                d.put(x, Y + RIM_TOP, z, B("flags"));
                if (far < TownPlan.WALL + 1 || far > TownPlan.WALL_OUT - 1) d.put(x, Y + RIM_TOP + 1, z, B("limestone"));
                if (gate) {
                    d.put(x, G, z, B("road"));
                    boolean bars = Math.abs(far - 620) < .75;
                    if (bars) for (int y = 0; y < 10 - Math.max(0, Math.abs(t) - 3.5); y++) d.put(x, Y + y, z, TownBlocks.GATE.defaultBlockState().setValue(TownBlocks.Gate.AXIS, h % 6 == 0 ? Direction.Axis.X : Direction.Axis.Z));
                }
                if (wet) { for (int y = G - 4; y <= G - 2; y++) d.put(x, y, z, Blocks.WATER); d.air(x, G - 1, z); d.air(x, G, z); d.air(x, Y, z); if (Math.abs(far - 616) < .8) for (int y = G - 4; y <= Y; y++) if (y > G - 2) d.put(x, y, z, Blocks.IRON_BARS); }
            }
    }

    // ------------------------------------------------------------------ what stands about

    /** Kinds as in {@link TownPlan.Thing}. */
    static void tree(TownCanvas d, int x, int y, int z, int kind, long seed) {
        if (!d.touches(x - 5, z - 5, x + 5, z + 5)) return;
        java.util.Random r = new java.util.Random(seed);
        BlockState leaf = (r.nextInt(4) == 0 ? MotionBlocks.LEAVES_PALE : MotionBlocks.LEAVES).defaultBlockState();
        int trunk = kind == 0 ? 4 : kind == 1 ? 5 : kind == 2 ? 6 : kind == 3 ? 2 : 2;
        double w = kind == 0 ? 2.1 : kind == 1 ? 2.8 : kind == 2 ? 4 : kind == 3 ? 3 : 1.9, h = kind == 3 ? 9 : kind == 4 ? 9 : w * 2;
        for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) for (int k = 0; k <= h + 1; k++) {
            double e = Math.sqrt(a * a + b * b) + (Math.floorMod(seed + a * 31L + b * 17L + k * 57L, 7)) * .12;
            double q = kind == 3 ? w * (1 - k / h) * (k % 3 == 2 ? .7 : 1) + .2 : kind == 4 ? w * Math.sin(Math.PI * Math.min(1, (k + 1) / (h + 1))) + .2 : Math.sqrt(Math.max(0, w * w - (k - w) * (k - w) * 1.05));
            if (q > .75 && e <= q) d.putIfAir(x + a, y + trunk + k, z + b, leaf);
        }
        for (int k = 0; k < trunk + (kind == 3 ? 5 : kind == 4 ? 4 : 2); k++) d.put(x, y + k, z, MotionBlocks.TRUNK);
    }

    private static void things(TownCanvas d, TownPlan p) {
        Set<Thing> ts = new LinkedHashSet<>();
        Set<Lamp> ls = new LinkedHashSet<>();
        for (int x : new int[]{d.minX, d.maxX}) for (int z : new int[]{d.minZ, d.maxZ}) { ts.addAll(p.thingsIn(x, z)); ls.addAll(p.lampsIn(x, z)); }
        List<Thing> all = new ArrayList<>(ts);
        all.sort(Comparator.<Thing>comparingInt(t -> t.x()).thenComparingInt(t -> t.z()));
        for (Thing t : all) {
            int x = t.x(), z = t.z();
            TownCanvas.Frame f = d.frame(x, Y, z, t.face());
            switch (t.kind()) {
                case 0, 1, 2, 3, 4 -> {
                    tree(d, x, Y, z, t.kind(), t.seed());
                    byte g = p.ground(x, z);
                    if (g == TownPlan.WALK || g == TownPlan.PAVED) d.put(x, G, z, B("earth"));
                }
                case 10 -> f.prop("home_bench", 0, 0, 0, Direction.NORTH);
                case 11 -> f.prop("studio_dustbin", 0, 0, 0, Direction.NORTH);
                case 12 -> f.prop("studio_letter_box", 0, 0, 0, Direction.NORTH);
                case 13 -> {
                    // a stop: a pole with a clock on it, and a bench
                    for (int k = 0; k < 3; k++) f.prop("dream_pole", 0, k, 0, Direction.NORTH);
                    f.set(0, 3, 0, "brass_dark");
                    f.town("clock", 0, 3, -1, Direction.NORTH);
                    f.town("clock", 0, 3, 1, Direction.SOUTH);
                    f.prop("home_bench", 2, 0, 0, Direction.NORTH);
                }
                case 14 -> {
                    for (int k = 0; k < 3; k++) f.prop("dream_pole", 0, k, 0, Direction.NORTH);
                    f.set(0, 3, 0, "brass_dark");
                    for (Direction o : Direction.Plane.HORIZONTAL) d.put(x + o.getStepX(), Y + 3, z + o.getStepZ(), TownBlocks.NUMBER.defaultBlockState().setValue(TownBlocks.Number.FACING, o).setValue(TownBlocks.Number.HOUR, t.hour()));
                }
                case 16 -> TownHalls.stall(f, 0, 0, (int) Math.floorMod(t.seed(), 4), 0, new String[]{"red", "green", "blue", "gold"}[(int) Math.floorMod(t.seed() >> 4, 4)]);
                default -> {}
            }
        }
        for (Lamp l : ls) for (int k = 0; k < 4; k++) d.put(l.x(), Y + k, l.z(), TownBlocks.LAMP.defaultBlockState().setValue(TownBlocks.Lamp.KIND, l.kind()).setValue(TownBlocks.Lamp.PART, k == 0 ? 0 : k == 3 ? 2 : 1));
    }

    // ------------------------------------------------------------------ the rest of it

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return TownCanvas.HIGH; }

    @Override
    public int getSeaLevel() { return 0; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) { return Y; }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] s = new BlockState[TownCanvas.HIGH];
        java.util.Arrays.fill(s, Blocks.AIR.defaultBlockState());
        java.util.Arrays.fill(s, 0, Y, B("bed_stone"));
        return new NoiseColumn(0, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
