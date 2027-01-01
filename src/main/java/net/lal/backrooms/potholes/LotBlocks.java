package net.lal.backrooms.potholes;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

/** The redone Potholes' own blocks (tools/make_potholes_remodel.py draws them); the road's older ones are in {@link BackroomsMod}. */
public final class LotBlocks {
    public static final BooleanProperty FOOT = BooleanProperty.create("foot"), LIT = BlockStateProperties.LIT, OPEN = BlockStateProperties.OPEN;

    private static Block stone(String name, MapColor c) { return register(name, Block::new, indestructible(c, SoundType.STONE)); }

    public static final Block EARTH = register("potholes_earth", Block::new, indestructible(MapColor.DIRT, SoundType.GRAVEL));
    public static final Block DRAIN_WALL = stone("potholes_drain_wall", MapColor.STONE);
    public static final Block DRAIN_FLOOR = stone("potholes_drain_floor", MapColor.STONE);
    public static final Block CAVE = register("potholes_cave", Block::new, indestructible(MapColor.DIRT, SoundType.GRAVEL));
    public static final Block OLD_ROAD = stone("potholes_old_road", MapColor.COLOR_GRAY);
    public static final Block OLD_LINE = stone("potholes_old_line", MapColor.COLOR_GRAY);
    public static final Block OLD_PAVEMENT = stone("potholes_old_pavement", MapColor.STONE);
    /** The road under water, half as thick, so the water stands knee deep on it. */
    public static final Block WET_ROAD = register("potholes_wet_road", SlabBlock::new, indestructible(MapColor.COLOR_BLACK, SoundType.STONE));
    /** The lid of a ladder shaft: it lifts from above and from below. */
    public static final Block COVER = register("potholes_cover", Cover::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block POST = register("potholes_post", p -> new Post(p, 3), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block POST_LAMP = register("potholes_post_lamp", Head::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(LIT) ? 13 : 0));
    public static final Block OLD_POST = register("potholes_old_post", p -> new Post(p, 2), indestructible(MapColor.COLOR_BLACK, SoundType.METAL).noOcclusion());
    public static final Block OLD_LAMP = register("potholes_old_lamp", p -> new Post(p, 5), indestructible(MapColor.COLOR_YELLOW, SoundType.GLASS).noOcclusion().lightLevel(s -> 13));

    public static final Block BRICK = stone("potholes_brick", MapColor.TERRACOTTA_RED);
    public static final Block BOARD = register("potholes_boards", Block::new, indestructible(MapColor.WOOD, SoundType.WOOD));

    /** The roadworks' things (tools/make_potholes_things.py). */
    public static final java.util.Map<net.lal.backrooms.potholes.plan.Lot.What2, Big> THINGS = new java.util.EnumMap<>(net.lal.backrooms.potholes.plan.Lot.What2.class);
    static {
        for (var w : net.lal.backrooms.potholes.plan.Lot.What2.values()) if (w != net.lal.backrooms.potholes.plan.Lot.What2.WRECK && w != net.lal.backrooms.potholes.plan.Lot.What2.POST) THINGS.put(w, big("potholes_" + w.name().toLowerCase(java.util.Locale.ROOT), w.w, w.h, w.l));
    }
    public static final Big SHELTER = big("potholes_shelter", 4, 3, 2);
    public static final Block POST_DOWN = register("potholes_post_down", Down::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(Down.PIECE) == 2 ? 13 : 0));
    public static final java.util.List<Block> WRECKS = java.util.stream.Stream.of("red", "blue", "white", "black").map(c -> register("potholes_wreck_" + c, Wreck::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion())).toList();

    /** The hollow obelisks' rooms (tools/make_potholes_rooms.py). */
    public static final Block OBELISK_STAIRS = register("potholes_obelisk_stairs", p -> new BackroomsMod.IndestructibleStairBlock(BackroomsMod.POTHOLES_OBELISK_INNER.defaultBlockState(), p), indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block OBELISK_TREAD = stone("potholes_obelisk_tread", MapColor.COLOR_GRAY);
    /** Sand that can be dug, though not much else here can. */
    public static final Block DUST = register("potholes_dust", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(SoundType.SAND).strength(.5f).noLootTable());
    public static final Block WALL_COVER = register("potholes_wall_cover", WallCover::new, indestructible(MapColor.METAL, SoundType.METAL));
    public static final Block DRIZZLE = register("potholes_drizzle", Drizzle::new, indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    /** The whole lot, a pixel to a block. */
    public static final Block TINY = register("potholes_tiny_lot", Tiny::new, indestructible(MapColor.COLOR_BLACK, SoundType.STONE).noOcclusion().lightLevel(s -> s.getValue(Tiny.KIND) == 1 ? 8 : s.getValue(Tiny.KIND) == 4 ? 4 : 0));
    public static final Block TINY_PILLAR = register("potholes_tiny_pillar", p -> new Post(p, 2), indestructible(MapColor.STONE, SoundType.STONE).noOcclusion());
    /** The Folded Road Cone, set down. */
    public static final Block SET_CONE = register("potholes_set_cone", SetCone::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(SoundType.WOOL).strength(.4f).noOcclusion().lightLevel(s -> 3));

    private static Big big(String name, int w, int h, int l) {
        double[][] shapes = LotShapes.of(name);
        IntegerProperty part = IntegerProperty.create("part", 0, Math.max(1, w * h * l - 1));
        BlockBehaviour.Properties p = indestructible(MapColor.METAL, name.contains("cone") ? SoundType.WOOL : SoundType.METAL).noOcclusion().lightLevel(s -> name.endsWith("tower") && s.getValue(part) == 3 ? 13 : name.endsWith("barrier") ? 6 : 0);
        return (Big) register(name, q -> new Big(q, w, h, l, shapes) { @Override protected IntegerProperty part() { return part; } }, p);
    }

    /** For the creative tab. */
    public static final java.util.List<Block> ALL = java.util.List.of(EARTH, DRAIN_WALL, DRAIN_FLOOR, CAVE, OLD_ROAD, OLD_LINE, OLD_PAVEMENT, WET_ROAD, BRICK, BOARD, COVER, POST, POST_LAMP, OLD_POST, OLD_LAMP);
    public static java.util.List<Block> tab() {
        java.util.List<Block> out = new java.util.ArrayList<>(ALL);
        out.addAll(THINGS.values());
        out.addAll(java.util.List.of(SHELTER, OBELISK_STAIRS, OBELISK_TREAD, DUST, WALL_COVER, DRIZZLE, TINY, TINY_PILLAR));
        out.addAll(WRECKS);
        return out;
    }

    /** Something several blocks across, each block a part of it: part = (y * length + z) * width + x, x across, z from its front back. */
    public abstract static class Big extends HorizontalDirectionalBlock {
        public final int w, h, l;
        private final VoxelShape[][] shapes = new VoxelShape[4][];

        protected Big(BlockBehaviour.Properties p, int w, int h, int l, double[][] boxes) {
            super(p);
            this.w = w; this.h = h; this.l = l;
            for (int d = 0; d < 4; d++) {
                shapes[d] = new VoxelShape[boxes.length];
                for (int i = 0; i < boxes.length; i++) {
                    double[] b = boxes[i];
                    double x0 = b == null ? 0 : b[0], z0 = b == null ? 0 : b[2], x1 = b == null ? 0 : b[3], z1 = b == null ? 0 : b[5];
                    for (int t = 0; t < d; t++) { double a = 16 - z1, c = 16 - z0; z0 = x0; z1 = x1; x0 = a; x1 = c; }
                    shapes[d][i] = b == null || x1 - x0 < .1 || z1 - z0 < .1 || b[4] - b[1] < .1 ? Shapes.empty() : Block.box(x0, b[1], z0, x1, b[4], z1);
                }
            }
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(part(), 0));
        }

        protected abstract IntegerProperty part();
        /** Whether any of it is in that part. */
        public boolean has(int part) { return part < shapes[0].length && !shapes[0][part].isEmpty(); }
        public BlockState of(Direction facing, int part) { return defaultBlockState().setValue(FACING, facing).setValue(part(), part); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, part()); }

        /** Set down with its front toward you. */
        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
            Direction f = c.getHorizontalDirection().getOpposite();
            for (int[] q : cells(c.getClickedPos(), f)) if (!c.getLevel().getBlockState(new BlockPos(q[0], q[1], q[2])).canBeReplaced()) return null;
            return of(f, 0);
        }

        private java.util.List<int[]> cells(BlockPos at, Direction f) {
            java.util.List<int[]> out = new java.util.ArrayList<>();
            Direction r = f.getClockWise(), k = f.getOpposite();
            for (int y = 0; y < h; y++) for (int j = 0; j < l; j++) for (int i = 0; i < w; i++) { BlockPos q = at.above(y).relative(r, i).relative(k, j); out.add(new int[]{q.getX(), q.getY(), q.getZ(), (y * l + j) * w + i}); }
            return out;
        }

        @Override
        public void setPlacedBy(Level level, BlockPos at, BlockState s, net.minecraft.world.entity.LivingEntity by, net.minecraft.world.item.ItemStack stack) {
            if (!level.isClientSide()) for (int[] q : cells(at, s.getValue(FACING))) if (q[3] > 0 && has(q[3])) level.setBlock(new BlockPos(q[0], q[1], q[2]), of(s.getValue(FACING), q[3]), Block.UPDATE_ALL);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return shapes[s.getValue(FACING).getOpposite().get2DDataValue()][Math.min(s.getValue(part()), shapes[0].length - 1)]; }
    }

    /** A cover let into a wall or a ceiling, where no shaft could be. */
    public static class WallCover extends Block {
        public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

        public WallCover(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

        /** Knock on it. */
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L) L.playSound(null, at, SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, .7f, .5f);
            return InteractionResult.SUCCESS;
        }
    }

    /** Roof with rain coming out of it. */
    public static class Drizzle extends Block {
        public Drizzle(BlockBehaviour.Properties p) { super(p); }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos at, net.minecraft.util.RandomSource r) {
            for (int n = 0; n < 5; n++) l.addParticle(net.minecraft.core.particles.ParticleTypes.FALLING_WATER, at.getX() + r.nextDouble(), at.getY() - .05, at.getZ() + r.nextDouble(), 0, 0, 0);
            if (r.nextInt(5) == 0) l.playLocalSound(at.getX() + .5, at.getY() - 3, at.getZ() + .5, SoundEvents.WEATHER_RAIN, SoundSource.BLOCKS, .16f, .9f + r.nextFloat() * .2f, false);
        }
    }

    /** A block of the little lot: 0 road, 1 a lamp, 2 a pillar's foot, 3 a giant hole, 4 an obelisk with its door open. */
    public static class Tiny extends HorizontalDirectionalBlock {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 4);

        public Tiny(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, KIND); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return Block.box(0, 0, 0, 16, 3, 16); }
    }

    public static class SetCone extends Block {
        public SetCone(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return Block.box(2.5, 0, 2.5, 13.5, 15, 13.5); }

        /** Folds away again. */
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L) {
                L.removeBlock(at, false);
                p.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(ObeliskItems.FOLDED_CONE), net.minecraft.util.Prediction.SERVER_ONLY);
                L.playSound(null, at, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, .8f, 1.3f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** One of the cars that went down with the road: on its wheels, on its roof, or stood on its nose. */
    public static class Wreck extends net.lal.backrooms.level94.VehicleBlock {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);
        public enum Pose implements net.minecraft.util.StringRepresentable {
            WHEELS, ROOF, NOSE;
            @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
        }
        public static final EnumProperty<Pose> POSE = EnumProperty.create("pose", Pose.class);

        public Wreck(BlockBehaviour.Properties p) {
            super(p, 2, 4);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(POSE, Pose.WHEELS));
        }

        @Override
        protected IntegerProperty part() { return PART; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PART, POSE); }
    }

    /** A street lamp lying where it fell, a piece to a block; it faces the way its top points. Pieces: post, foot, head still lit, head gone dark. */
    public static class Down extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, 3);

        public Down(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PIECE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PIECE); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return s.getValue(FACING).getAxis() == Direction.Axis.X ? Block.box(0, 0, 5, 16, 10, 11) : Block.box(5, 0, 0, 11, 10, 16); }
    }

    /** Something upright and thin; the bottom one of a post has its foot. */
    public static class Post extends Block {
        private final VoxelShape shape;

        public Post(BlockBehaviour.Properties p, int half) {
            super(p);
            shape = Block.box(8 - half, 0, 8 - half, 8 + half, 16, 8 + half);
            registerDefaultState(stateDefinition.any().setValue(FOOT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FOOT); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return shape; }
    }

    /** The head of a street lamp, leaning out the way it faces. */
    public static class Head extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 11, 11);

        public Head(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection()); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return SHAPE; }
    }

    /** A square cover over a ladder. Lift it and there's nothing over the shaft; it stays as you left it. */
    public static class Cover extends Block {
        private static final VoxelShape SHUT = Block.box(0, 13, 0, 16, 16, 16),
                RIM = Shapes.join(SHUT, Block.box(1.5, 0, 1.5, 14.5, 16, 14.5), net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST);

        public Cover(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OPEN); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return s.getValue(OPEN) ? RIM : SHUT; }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos at, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel L) {
                L.setBlock(at, s.cycle(OPEN), Block.UPDATE_ALL);
                L.playSound(null, at, s.getValue(OPEN) ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1, .6f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static void init() {}

    private LotBlocks() {}
}
