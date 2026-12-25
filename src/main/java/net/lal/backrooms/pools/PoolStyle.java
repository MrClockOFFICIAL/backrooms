package net.lal.backrooms.pools;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Deep Poolrooms' new look (20-21 Dec redesign, stage 3): the main tile and its accent palettes (with stairs and slabs), true-curve
 * pieces (round columns, curved walls, curved coping and slab edges), real slopes, fake skylights, patches of sunlight and a beam of
 * light, and a rippling tile that fakes caustics. The art is made by {@code tools/make_pools3.py}; none of it breaks in survival.
 */
public final class PoolStyle {
    private PoolStyle() {}

    public static void init() {}

    // ------------------------------------------------------------------------------------------------ tiles
    /** The materials, in the order {@code make_pools3.py} makes them. */
    public static final Map<String, Block> MATERIALS = new LinkedHashMap<>();
    public static final List<Block> ALL = new ArrayList<>();

    private static Block mat(String name, MapColor c) {
        Block b = register(name, Block::new, indestructible(c, SoundType.STONE));
        MATERIALS.put(name, b);
        ALL.add(b);
        return b;
    }

    public static final Block TILE = mat("pt_tile", MapColor.SNOW), STAINED = mat("pt_tile_stained", MapColor.SNOW), CRACKED = mat("pt_tile_cracked", MapColor.SNOW),
            LARGE = mat("pt_tile_large", MapColor.SNOW), POOL_FLOOR = mat("pt_pool_floor", MapColor.SNOW), COPING = mat("pt_coping", MapColor.SNOW),
            CREAM = mat("pt_acc_cream", MapColor.SAND), MINT = mat("pt_acc_mint", MapColor.COLOR_LIGHT_GREEN), GREY = mat("pt_acc_grey", MapColor.COLOR_LIGHT_GRAY),
            GREEN = mat("pt_acc_green", MapColor.COLOR_GREEN);
    /** The caustic tile: the same tile with a net of light that ripples (an animated texture). */
    public static final Block RIPPLE = mat("pt_tile_ripple", MapColor.SNOW);

    /** A floor tile with a faint reddish patch in it. */
    public static final Block FADED = register("pt_tile_faded", Block::new, indestructible(MapColor.SNOW, SoundType.STONE));
    /** Thick greenish glass, for a floor. */
    public static final Block GLASS = register("pt_glass", p -> new net.minecraft.world.level.block.TransparentBlock(p) {}, indestructible(MapColor.COLOR_LIGHT_GREEN, SoundType.GLASS).noOcclusion());
    /** A painted steel pipe, along any axis. */
    public static final Block PIPE = register("pt_pipe", Pipe::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());

    public static class Pipe extends net.minecraft.world.level.block.RotatedPillarBlock {
        private static final VoxelShape X = Block.box(0, 4, 4, 16, 12, 12), Y = Block.box(4, 0, 4, 12, 16, 12), Z = Block.box(4, 4, 0, 12, 12, 16);

        public Pipe(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return switch (s.getValue(AXIS)) {
                case X -> X;
                case Y -> Y;
                default -> Z;
            };
        }
    }

    static {
        ALL.addAll(List.of(FADED, GLASS, PIPE));
    }

    /** Tile stairs whose treads are thin slabs of coping with a small lip over the riser: the terraces' steps. */
    public static final Block LIPPED_STAIRS = register("pt_lipped_stairs", p -> new BackroomsMod.IndestructibleStairBlock(TILE.defaultBlockState(), p), indestructible(MapColor.SNOW, SoundType.STONE));

    private static final Map<Block, Block> STAIRS = new LinkedHashMap<>(), SLABS = new LinkedHashMap<>();

    static {
        for (var e : new ArrayList<>(MATERIALS.entrySet())) {
            if (e.getValue() == RIPPLE) continue;
            Block m = e.getValue();
            MapColor c = m.defaultMapColor();
            Block st = register(e.getKey() + "_stairs", p -> new BackroomsMod.IndestructibleStairBlock(m.defaultBlockState(), p), indestructible(c, SoundType.STONE));
            Block sl = register(e.getKey() + "_slab", SlabBlock::new, indestructible(c, SoundType.STONE));
            STAIRS.put(m, st);
            SLABS.put(m, sl);
            ALL.add(st);
            ALL.add(sl);
        }
        ALL.add(LIPPED_STAIRS);
    }

    public static Block stairs(Block material) {
        return STAIRS.get(material);
    }

    public static Block slab(Block material) {
        return SLABS.get(material);
    }

    // ------------------------------------------------------------------------------------------------ plan shapes
    /**
     * A piece whose outline, seen from above, has a curve (a circle stepped a pixel at a time for the hitbox, drawn true in the model),
     * extruded {@code h} pixels. In its canonical orientation (facing north) x runs east and z south. Same table as make_pools3.py.
     */
    public enum Plan {
        COLUMN_SLIM("column_slim", 16, false, new double[]{8, 8, 3, 1, 0}, 0, 0, 16, 16),
        COLUMN("column", 16, false, new double[]{8, 8, 5, 1, 0}, 0, 0, 16, 16),
        COLUMN_FAT("column_fat", 16, false, new double[]{8, 8, 7.5, 1, 0}, 0, 0, 16, 16),
        CURVE_OUT("curve_out", 16, true, new double[]{0, 0, 16, 1, 0}, 0, 0, 16, 16),
        CURVE_IN("curve_in", 16, true, new double[]{16, 16, 16, 0, 0}, 0, 0, 16, 16),
        CURVE_OUT_SMALL("curve_out_small", 16, true, new double[]{0, 0, 8, 1, 0}, 0, 0, 16, 16),
        CURVE_IN_SMALL("curve_in_small", 16, true, new double[]{8, 8, 8, 0, 0}, 0, 0, 8, 8),
        ROUND_EDGE("round_edge", 16, true, new double[]{8, 8, 8, 1, 1}, 0, 0, 16, 16),
        COPING_OUT("coping_out", 6, true, new double[]{0, 0, 16, 1, 0}, 0, 0, 16, 16),
        COPING_IN("coping_in", 6, true, new double[]{16, 16, 16, 0, 0}, 0, 0, 16, 16),
        SLAB_OUT("slab_out", 8, true, new double[]{0, 0, 16, 1, 0}, 0, 0, 16, 16),
        SLAB_IN("slab_in", 8, true, new double[]{16, 16, 16, 0, 0}, 0, 0, 16, 16),
        /** Thin vertical slabs: a 4-pixel panel standing in the middle of the block, running east-west or north-south (a partition, a mullion). */
        PANEL_X("panel_x", 16, false, new double[]{8, 8, 100, 1, 0}, 0, 6, 16, 10),
        PANEL_Z("panel_z", 16, false, new double[]{8, 8, 100, 1, 0}, 6, 0, 10, 16),
        /** The same thin slabs in coping stone: a vault's ribs. */
        RIB_X("rib_x", 16, false, new double[]{8, 8, 100, 1, 0}, 0, 6, 16, 10),
        RIB_Z("rib_z", 16, false, new double[]{8, 8, 100, 1, 0}, 6, 0, 10, 16);

        public final String id;
        public final int height;
        public final boolean facing;
        private final double cx, cz, r;
        private final boolean inside, southEastOnly;
        private final int x0, z0, x1, z1;

        Plan(String id, int height, boolean facing, double[] c, int x0, int z0, int x1, int z1) {
            this.id = id;
            this.height = height;
            this.facing = facing;
            this.cx = c[0];
            this.cz = c[1];
            this.r = c[2];
            this.inside = c[3] > 0;
            this.southEastOnly = c[4] > 0;
            this.x0 = x0;
            this.z0 = z0;
            this.x1 = x1;
            this.z1 = z1;
        }

        boolean solid(int x, int z) {
            double px = x + 0.5, pz = z + 0.5;
            if (px < x0 || px > x1 || pz < z0 || pz > z1) return false;
            if (southEastOnly && !(px > cx && pz > cz)) return true;
            double d = Math.hypot(px - cx, pz - cz);
            return inside ? d <= r : d >= r;
        }

        /** The hitbox facing north: rows of solid pixels merged into boxes. */
        VoxelShape north() {
            VoxelShape v = Shapes.empty();
            for (int z = 0; z < 16; z++) {
                int x = 0;
                while (x < 16) {
                    if (!solid(x, z)) { x++; continue; }
                    int s = x;
                    while (x < 16 && solid(x, z)) x++;
                    v = Shapes.or(v, Block.box(s, 0, z, x, height, z + 1));
                }
            }
            return v.optimize();
        }
    }

    /** Turns a shape a quarter turn clockwise (seen from above) {@code k} times. */
    static VoxelShape turned(VoxelShape s, int k) {
        for (int i = 0; i < k; i++) {
            VoxelShape[] out = {Shapes.empty()};
            s.forAllBoxes((x0, y0, z0, x1, y1, z1) -> out[0] = Shapes.or(out[0], Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1)));
            s = out[0].optimize();
        }
        return s;
    }

    private static int quarter(Direction d) {
        return switch (d) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            default -> 3;
        };
    }

    /** A column, or a curved piece that faces (its corner toward the facing side's left). */
    public static class PlanBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
        public final Plan plan;
        private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        public PlanBlock(BlockBehaviour.Properties p, Plan plan) {
            super(p);
            this.plan = plan;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
            VoxelShape base = plan.north();
            for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, plan.facing ? turned(base, quarter(d)) : base);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, WATERLOGGED);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes.get(s.getValue(FACING));
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()).setValue(WATERLOGGED, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(Fluids.WATER));
        }

        @Override
        protected FluidState getFluidState(BlockState s) {
            return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
        }
    }

    // ------------------------------------------------------------------------------------------------ slopes
    /** A real slope: rises toward its facing, {@code rise} pixels over the block (the ceiling ones hang from the top). */
    public static class SlopeBlock extends HorizontalDirectionalBlock {
        private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        public SlopeBlock(BlockBehaviour.Properties p, double rise, boolean ceiling) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.EAST));
            VoxelShape east = Shapes.empty();
            for (int i = 0; i < 16; i++) {
                int top = Math.max(1, (int) Math.ceil(rise * (i + 1) / 16 - 1e-9));
                east = Shapes.or(east, ceiling ? Block.box(i, 16 - top, 0, i + 1, 16, 16) : Block.box(i, 0, 0, i + 1, top, 16));
            }
            east = east.optimize();
            // canonical: rises toward east; the others are quarter turns clockwise
            for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, turned(east, (quarter(d) + 3) % 4));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes.get(s.getValue(FACING));
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        }
    }

    /** A slope of slippery plastic: whoever stands on it is carried down it (unless sneaking). */
    public static class SlideBlock extends SlopeBlock {
        public SlideBlock(BlockBehaviour.Properties p) {
            super(p, 16, false);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.Entity e) {
            e.resetFallDistance();
            if (e.isShiftKeyDown()) return;
            Direction down = state.getValue(FACING).getOpposite();
            var v = e.getDeltaMovement();
            double along = v.x * down.getStepX() + v.z * down.getStepZ(), push = Math.min(0.13, Math.max(0, 0.6 - along));
            e.setDeltaMovement(v.x + down.getStepX() * push, Math.min(v.y, -0.35), v.z + down.getStepZ() * push);
        }
    }

    public static final Block SLIDE = register("pt_slide", SlideBlock::new, indestructible(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE).noOcclusion().friction(0.98f));

    // ------------------------------------------------------------------------------------------------ light
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction> FACE = BlockStateProperties.FACING;

    /** A tile block with a glowing opening on one face (the facing): a fake skylight. Nothing to see, nothing to reach, only soft white light. */
    public static class Sky extends Block {
        public Sky(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACE, Direction.DOWN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACE, ctx.getNearestLookingDirection().getOpposite());
        }
    }

    /** A flat sheet of light laid on a surface: you walk through it. */
    public static class Patch extends Block {
        public Patch(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACE, Direction.UP));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACE);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState s) {
            return true;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACE, ctx.getClickedFace());
        }
    }

    /** A faint shaft of light, with a few drifting motes of dust where it is bright. */
    public static class Beam extends Block {
        public Beam(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState s) {
            return true;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(14) == 0)
                level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.2 + r.nextDouble() * 0.6, pos.getY() + r.nextDouble(), pos.getZ() + 0.2 + r.nextDouble() * 0.6,
                        (r.nextDouble() - 0.5) * 0.004, -0.004, (r.nextDouble() - 0.5) * 0.004);
        }
    }

    public static final List<Block> SKY = new ArrayList<>(), PATCHES = new ArrayList<>(), SHAPES = new ArrayList<>();
    public static final Map<Plan, Block> PLANS = new EnumMap<>(Plan.class);
    public static final Map<String, Block> SLOPES = new LinkedHashMap<>();
    public static final Block BEAM;

    static {
        for (Plan pl : Plan.values()) {
            MapColor c = MapColor.SNOW;
            Block b = register("pt_" + pl.id, p -> new PlanBlock(p, pl), indestructible(c, SoundType.STONE).noOcclusion());
            PLANS.put(pl, b);
            SHAPES.add(b);
        }
        double wedge = 16 * Math.tan(Math.toRadians(22.5));
        for (Object[] s : new Object[][]{{"ramp", 16.0, false}, {"ramp_ceiling", 16.0, true}, {"wedge", wedge, false}, {"wedge_ceiling", wedge, true}}) {
            Block b = register("pt_" + s[0], p -> new SlopeBlock(p, (Double) s[1], (Boolean) s[2]), indestructible(MapColor.SNOW, SoundType.STONE).noOcclusion());
            SLOPES.put((String) s[0], b);
            SHAPES.add(b);
        }
        for (String k : new String[]{"square", "slit", "strip", "round", "arch"}) {
            Block b = register("pt_sky_" + k, Sky::new, indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15).emissiveRendering(s -> true));
            SKY.add(b);
        }
        for (String k : new String[]{"square", "slit", "round", "arch"})
            PATCHES.add(register("pt_patch_" + k, Patch::new, indestructible(MapColor.SNOW, SoundType.GLASS).noOcclusion().noCollision()));
        BEAM = register("pt_beam", Beam::new, indestructible(MapColor.SNOW, SoundType.GLASS).noOcclusion().noCollision());
        ALL.addAll(SHAPES);
        ALL.addAll(SKY);
        ALL.addAll(PATCHES);
        ALL.add(BEAM);
        ALL.add(SLIDE);
    }

    public static Block plan(Plan p) {
        return PLANS.get(p);
    }

    /** Whether it is a whole block of tile, which a lamp may take the place of. */
    static boolean fullTile(BlockState s) {
        return s.is(TILE) || s.is(POOL_FLOOR) || s.is(LARGE) || s.is(STAINED) || s.is(CRACKED) || s.is(CREAM) || s.is(BackroomsMod.POOL_TILE) || s.is(BackroomsMod.DARK_POOL_TILE);
    }
}
