package net.lal.backrooms.collective;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.mojang.serialization.MapCodec;

import net.lal.backrooms.collective.plan.Gen;
import net.lal.backrooms.collective.plan.Mat;
import net.lal.backrooms.collective.plan.Vox;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** Writes The Collective down, a chunk at a time, as {@link Gen} works it out. */
public final class CollectiveGen extends ChunkGenerator {
    public static final MapCodec<CollectiveGen> CODEC = BiomeSource.CODEC.fieldOf("biome_source").xmap(CollectiveGen::new, g -> g.biomeSource);
    private static volatile Gen gen;
    private static final Direction[] D = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static volatile BlockState[] states;

    public CollectiveGen(BiomeSource b) { super(b); }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    /** What works out the level for a world. */
    public static Gen of(long seed) {
        Gen g = gen;
        if (g == null || g.seed != seed) {
            CollectiveConfig c = CollectiveConfig.get();
            g = new Gen(seed, c.areas(), c.unsafeShare, c.wellShare);
            g.notes = c.noteChance;
            g.photoUnder = c.photoUnder;
            g.photoMain = c.photoMain;
            g.landmarks = c.landmarks;
            g.exits = c.exitChance;
            g.loops = c.loopChance;
            g.camps = c.campChance;
            if (told != null) told.accept(g);
            gen = g;
        }
        return g;
    }

    /** Tells a new one what has been built since, once the world it's for is open. */
    static volatile java.util.function.Consumer<Gen> told;

    /** The config was read again. */
    static void forget() { gen = null; }

    private static final java.util.Map<Integer, BlockState> things = new java.util.concurrent.ConcurrentHashMap<>();

    /** The same, at a height: wallpaper has its skirting along the floor and nowhere else (rooms are six apart when they're stacked). */
    static BlockState state(int code, int y) {
        BlockState s = state(code);
        return code < net.lal.backrooms.collective.plan.Things.FIRST && Mat.of(code) == Mat.PAPER_HOME && Math.floorMod(y - Gen.MAIN - 1, 6) != 0 ? s.setValue(net.lal.backrooms.home.HomeBlocks.Wall.ROW, 1) : s;
    }

    /** A code from the plan as a block. */
    public static BlockState state(int code) {
        if (code >= net.lal.backrooms.collective.plan.Things.FIRST) return things.computeIfAbsent(code, CollectiveThings::state);
        BlockState[] s = states;
        if (s == null) {
            s = new BlockState[Mat.values().length << 8];
            for (Mat m : Mat.values()) for (int d = 0; d < 256; d++) s[m.code(d)] = make(m, d);
            states = s;
        }
        return s[code];
    }

    private static BlockState make(Mat m, int d) {
        Direction to = D[d & 3];
        return switch (m) {
            case NONE -> Blocks.AIR.defaultBlockState();
            case CONCRETE -> CollectiveBlocks.CONCRETE.defaultBlockState();
            case BOARD -> CollectiveBlocks.CONCRETE_BOARD.defaultBlockState();
            case STAINED -> CollectiveBlocks.CONCRETE_STAINED.defaultBlockState();
            case CRACKED -> CollectiveBlocks.CONCRETE_CRACKED.defaultBlockState();
            case DAMP -> CollectiveBlocks.CONCRETE_DAMP.defaultBlockState();
            case DARK -> CollectiveBlocks.CONCRETE_DARK.defaultBlockState();
            case FLOOR -> CollectiveBlocks.FLOOR.defaultBlockState();
            case SLABS -> CollectiveBlocks.FLOOR_SLABS.defaultBlockState();
            case STAIRS -> CollectiveBlocks.STAIRS.defaultBlockState().setValue(StairBlock.FACING, to);
            case TILE -> CollectiveBlocks.TILE.defaultBlockState();
            case CHECKER -> CollectiveBlocks.CHECKER.defaultBlockState();
            case PLASTER -> CollectiveBlocks.PLASTER.defaultBlockState();
            case PLASTER_DARK -> CollectiveBlocks.PLASTER_DARK.defaultBlockState();
            case YELLOW -> CollectiveBlocks.YELLOW_PLASTER.defaultBlockState();
            case CEILING_TILE -> CollectiveBlocks.CEILING_TILE.defaultBlockState();
            case WINDOW -> CollectiveBlocks.WINDOW.defaultBlockState();
            case SKYLIGHT -> CollectiveBlocks.SKYLIGHT.defaultBlockState();
            case COFFER -> CollectiveBlocks.COFFER.defaultBlockState();
            case LEDGE -> on(CollectiveBlocks.LEDGE, to);
            case GRATING -> CollectiveBlocks.GRATING.defaultBlockState();
            case PARAPET -> on(CollectiveBlocks.PARAPET, to);
            case RAILING -> on((d & 4) != 0 ? CollectiveBlocks.RAILING_CORNER : CollectiveBlocks.RAILING, to);
            case FIN -> on(CollectiveBlocks.FIN, to);
            case PIPES -> on(CollectiveBlocks.PIPES, to);
            case CABLES -> on(CollectiveBlocks.CABLE_RUN, to);
            case BULKHEAD -> on(CollectiveBlocks.BULKHEAD_LIGHT, to);
            case EMERGENCY -> on(CollectiveBlocks.EMERGENCY_LIGHT, to);
            case PANEL -> on(CollectiveBlocks.PANEL, to);
            case VENT -> on(CollectiveBlocks.VENT, to);
            case RADIATOR -> on(CollectiveBlocks.RADIATOR, to);
            case STEEL_DOOR -> on(CollectiveBlocks.STEEL_DOOR, to);
            case STEEL_DOOR_TOP -> on(CollectiveBlocks.STEEL_DOOR_TOP, to);
            case DARK_DOOR -> on(CollectiveBlocks.DARK_DOOR, to);
            case BARRIER -> on(CollectiveBlocks.BARRIER, to);
            case BENCH -> on(CollectiveBlocks.BENCH, to);
            case BULB -> CollectiveBlocks.BULB.defaultBlockState().setValue(CollectiveBlocks.LIT, true).setValue(CollectiveBlocks.FAILING, (d & 1) != 0);
            case FLUORESCENT -> CollectiveBlocks.FLUORESCENT.defaultBlockState().setValue(CollectiveBlocks.LIT, true).setValue(CollectiveBlocks.FAILING, (d & 1) != 0);
            case STRIP -> CollectiveBlocks.STRIP_LIGHT.defaultBlockState().setValue(CollectiveBlocks.LIT, true).setValue(CollectiveBlocks.FAILING, (d & 1) != 0)
                    .setValue(CollectiveBlocks.StripLight.AXIS, (d & 2) != 0 ? Direction.Axis.Z : Direction.Axis.X);
            case DUCT -> CollectiveBlocks.DUCT.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, (d & 1) != 0 ? Direction.EAST : Direction.NORTH);
            case DEBRIS -> CollectiveBlocks.DEBRIS.defaultBlockState();
            case PUDDLE -> CollectiveBlocks.PUDDLE.defaultBlockState();
            case DRAIN -> CollectiveBlocks.DRAIN.defaultBlockState();
            case WATER -> Blocks.WATER.defaultBlockState();
            case PHOTO -> on(CollectiveBlocks.MOMO_PHOTO, to).setValue(CollectiveBlocks.PHOTO, Math.min(5, d >> 2));
            case NOTE -> on(CollectiveBlocks.SURVEY_NOTE, to).setValue(CollectiveBlocks.NOTE, d >> 2 & 15);
            case SIGN -> on(CollectiveBlocks.SIGN, to).setValue(CollectiveBlocks.CODE, d >> 2);
            case CHALK -> on(CollectiveBlocks.CHALK, to).setValue(CollectiveBlocks.WAY, d >> 2 & 3);
            case PLANT -> (d == 0 ? CollectiveBlocks.PLANT : d == 1 ? CollectiveBlocks.PLANT_MID : CollectiveBlocks.PLANT_TOP).defaultBlockState();
            case EXIT -> on(CollectiveBlocks.EXIT_DOOR, to);
            case EXIT_TOP -> on(CollectiveBlocks.EXIT_DOOR_TOP, to);
            case LOOP -> CollectiveBlocks.LOOP.defaultBlockState();
            case LADDER -> on(net.lal.backrooms.pools.PoolBlocks.LADDER, to);
            case WAY_UP -> CollectiveBlocks.WAY_UP.defaultBlockState();
            case COT -> on(CollectiveBlocks.COT, to);
            case LANTERN -> net.lal.backrooms.camp.CampGear.CAMP_LANTERN.defaultBlockState();
            case MAP -> on(CollectiveBlocks.MAP_BOARD, to);
            case STASH -> on(net.lal.backrooms.camp.CampGear.STASH, to);
            case PRESSED -> CollectiveBlocks.PRESSED.defaultBlockState();
            case DASH -> CollectiveBlocks.PEBBLEDASH.defaultBlockState();
            case STEEL -> CollectiveBlocks.STEEL_PLATE.defaultBlockState();
            case SLATS -> CollectiveBlocks.SLATS.defaultBlockState();
            case RUNNER -> CollectiveBlocks.RUNNER.defaultBlockState();
            case PANE -> CollectiveBlocks.FLAT_WINDOW.defaultBlockState();
            case PANE_LIT -> CollectiveBlocks.FLAT_WINDOW_LIT.defaultBlockState();
            case PAPER_HOME -> named("lh_wall");
            case CARPET_HOME -> named("lh_carpet_beige");
            case CEILING_HOME -> named("lh_ceiling");
            case PAPER_OFFICE -> named("office_wall_beige");
            case CARPET_OFFICE -> named("office_carpet_blue");
            case FIRST_DOOR -> net.lal.backrooms.home.HomeBlocks.DOOR_WHITE.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH)
                    .setValue(net.minecraft.world.level.block.DoorBlock.HALF, (d & 4) != 0 ? net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER : net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
            case LITTLE_ROOM -> CollectiveBlocks.LITTLE_ROOM.defaultBlockState().setValue(CollectiveBlocks.LittleRoom.FIRST, true);
            case THING -> Blocks.AIR.defaultBlockState();
            case GLOW -> Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, d & 15);
        };
    }

    private static BlockState named(String n) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", n)).defaultBlockState(); }

    /** Fixed to the side it's on, so looking the other way. */
    private static BlockState on(Block b, Direction side) { return b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side.getOpposite()); }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess c, Blender blender, RandomState random, StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> set) {
        int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ(), low = c.getMinY();
        Vox v = of(region.getSeed()).vox(x0, z0, x0 + 15, z0 + 15);
        BlockState rock = CollectiveBlocks.CONCRETE.defaultBlockState();
        for (int s = 0; s < c.getSections().length; s++) {
            int y0 = low + s * 16;
            if (y0 >= Vox.HIGH) break;
            LevelChunkSection q = c.getSections()[s];
            q.acquire();
            try {
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 16; y++) {
                    int r = v.result(x0 + x, Math.max(Vox.LOW, y0 + y), z0 + z);                   // (below the plan, the void and what stands in it just go on down)
                    if (r == 0 || y0 + y >= Vox.HIGH) continue;
                    q.setBlockState(x, y, z, r < 0 ? rock : state(r, y), false);
                }
            } finally {
                q.release();
            }
        }
        Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(c);
    }

    /** What a chunk is made of, for whoever only wants to look (the map): good until this thread asks for the next. By x and z in the chunk, and height. */
    public static net.lal.backrooms.panel.map.MapSource.Blocks look(long seed, int cx, int cz) {
        int x0 = cx * 16, z0 = cz * 16;
        Vox v = of(seed).vox(x0, z0, x0 + 15, z0 + 15);
        BlockState rock = CollectiveBlocks.CONCRETE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        return (x, y, z) -> { int r = y >= Vox.HIGH ? 0 : v.result(x0 + x, Math.max(Vox.LOW, y), z0 + z); return r == 0 ? air : r < 0 ? rock : state(r, y); };
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion r) {}

    @Override
    public int getGenDepth() { return 384; }

    @Override
    public int getSeaLevel() { return -64; }

    @Override
    public int getMinY() { return -64; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor h, RandomState r) { return Gen.MAIN + 1; }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] s = new BlockState[384];
        java.util.Arrays.fill(s, Blocks.AIR.defaultBlockState());
        java.util.Arrays.fill(s, 0, Gen.MAIN + 65, CollectiveBlocks.CONCRETE.defaultBlockState());
        return new NoiseColumn(-64, s);
    }

    @Override
    public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos at, SamplerContext c) {}
}
